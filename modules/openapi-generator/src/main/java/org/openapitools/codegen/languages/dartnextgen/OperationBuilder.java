package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.links.Link;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.Encoding;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.servers.Server;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.openapitools.codegen.utils.ModelUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class OperationBuilder {

    private static final Set<String> HEADERS_SET_ELSEWHERE = Set.of("accept", "content-type", "authorization");
    private static final Set<String> HEADERS_OF_A_PART = Set.of("content-type", "content-disposition");
    private static final String ABORT_TRIGGER = "abortTrigger";
    private static final DartType RECEIVED_BODY = DartType.named("ReceivedBody");
    private static final String BYTES_DECODER = "bytesBody";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^}]+)}");

    private final OpenAPI openAPI;
    private final Schemas schemas;
    private final ModelBuilder models;
    private final DartNames names;
    private final DartOptions options;
    private final RawParts rawParts;
    private final DartCredentials credentials;
    private final Examples examples;
    private final Limits limits;
    @Getter(AccessLevel.PACKAGE)
    private final Set<String> unsentHeaders = new LinkedHashSet<>();

    OperationBuilder(OpenAPI openAPI, ModelBuilder models, DartNames names, DartOptions options, RawParts rawParts,
                     DartCredentials credentials, Examples examples) {
        this.openAPI = openAPI;
        this.schemas = new Schemas(openAPI);
        this.models = models;
        this.names = names;
        this.options = options;
        this.rawParts = rawParts;
        this.credentials = credentials;
        this.examples = examples;
        this.limits = new Limits(schemas);
    }

    @RequiredArgsConstructor
    private static final class Variant {
        private final String mediaType;
        private final Schema<?> schema;
        private final Map<String, Encoding> encoding;
    }

    @RequiredArgsConstructor
    private static final class ReadBody {
        private final DartType type;
        private final String decoder;
        private final boolean isJson;
        private final boolean isStreamed;
        private final String note;
    }

    @RequiredArgsConstructor
    private static final class ReadAnswer {
        private final DartType type;
        private final boolean isStreamed;
        private final boolean isJson;
        private final List<DartOperation.Decoder> decoders;
        private final DartOperation.Outcome outcome;
        private final List<String> notes;

        private String returnType() {
            return isStreamed ? "ApiDownload" : "ApiCall<" + type.getSource() + ">";
        }
    }

    @RequiredArgsConstructor
    private static final class Failure {
        private final DartOperation.Answer answer;
        private final String decoder;

        private DartOperation.Decoder decoded() {
            return new DartOperation.Decoder(statusLiteral(answer.getStatus()),
                    "(answer) => " + answer.getName() + "(answer.rawResponse, " + decoder + "(answer))");
        }
    }

    private enum Place {
        PATH("simple", Set.of("simple", "label", "matrix")),
        QUERY("form", Set.of("form", "spaceDelimited", "pipeDelimited", "deepObject")),
        HEADER("simple", Set.of("simple")),
        COOKIE("form", Set.of("form")),
        BODY(null, Set.of());

        private final String defaultStyle;
        private final Set<String> styles;

        Place(String defaultStyle, Set<String> styles) {
            this.defaultStyle = defaultStyle;
            this.styles = styles;
        }

        private static Place of(Parameter parameter) {
            return valueOf(parameter.getIn().toUpperCase(Locale.ROOT));
        }

        private String shown() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    @Setter(AccessLevel.PACKAGE)
    private static final class Argument {
        private String name;
        private String declaration;
        private Place place;
        private boolean required;
        private String key;
        private String expression;
        private List<String> doc;
        private DartType type;

        private boolean isPositional() {
            return place == Place.PATH || place == Place.BODY && required;
        }
    }

    DartOperation build(Operations.Entry entry) {
        Operation operation = entry.getOperation();
        String id = names.operationName(operation.getOperationId());
        List<Argument> arguments = argumentsOf(entry, id);
        Map<String, ApiResponse> responses = new LinkedHashMap<>();
        if (operation.getResponses() != null) {
            operation.getResponses().forEach((status, response) -> responses.put(status, ModelUtils.getReferencedApiResponse(openAPI, response)));
        }
        List<String> successes = responses.keySet().stream().filter(Statuses::isSuccess).collect(Collectors.toList());
        if (successes.isEmpty() && responses.containsKey("default")) {
            successes = List.of("default");
        }
        Map<String, String> formNames = new LinkedHashMap<>();
        Map<String, Map<String, Variant>> answers = new LinkedHashMap<>();
        for (String status : successes) {
            answers.put(status, variantsOf(responses.get(status).getContent(), formNames));
        }
        RequestBody body = ModelUtils.getReferencedRequestBody(openAPI, operation.getRequestBody());
        Map<String, Variant> bodies = variantsOf(body == null ? null : body.getContent(), formNames);
        Set<String> forms = new LinkedHashSet<>(List.of(""));
        forms.addAll(bodies.keySet());
        answers.values().forEach(offered -> forms.addAll(offered.keySet()));

        List<Failure> failures = failuresOf(responses, id);
        boolean failsInBytes = failures.stream().anyMatch(failure -> failure.decoder.equals(BYTES_DECODER));
        List<DartOperation.Outcome> outcomes = new ArrayList<>();
        List<DartOperation.Method> methods = new ArrayList<>();
        List<DartModel.Entry> parameterLimits = limitsOf(operation, arguments);
        for (String form : forms) {
            String name = form.isEmpty() ? id : id + "As" + form;
            Argument sent = bodies.isEmpty() ? null : bodyArgument(bodies.getOrDefault(form, bodies.get("")), body, arguments, entry);
            List<Argument> all = withBody(arguments, sent);
            Map<String, Variant> chosen = new LinkedHashMap<>();
            answers.forEach((status, offered) -> chosen.put(status, offered.getOrDefault(form, offered.get(""))));
            ReadAnswer answer = readAnswer(name, chosen, id);
            if (answer.outcome != null) {
                outcomes.add(answer.outcome);
            }
            DartOperation.Method method = new DartOperation.Method();
            method.setName(name);
            method.setExample(exampleOf(all));
            method.setRows(rowsOf(all));
            method.setAnswers(answerRows(responses, id));
            method.setPositional(positional(all));
            method.setNamed(named(all));
            method.setBody(sent == null ? null : sent.expression);
            method.setDownload(answer.isStreamed);
            method.setAnsweredInJson(answer.isJson && !failsInBytes);
            method.setAnswerType(answer.type.getSource());
            method.setReturnType(answer.returnType());
            method.setSuccesses(answer.decoders);
            method.setFailures(failures.stream().map(Failure::decoded).collect(Collectors.toList()));
            describeRequest(method, arguments, entry, chosen, responses);
            describe(method, entry, arguments, responses, answer.notes, sent == null ? describedAs(body) : sent.doc);
            methods.add(method);
        }
        List<DartOperation.Answer> failed = failures.stream().map(failure -> failure.answer).collect(Collectors.toList());
        DartOperation built = new DartOperation();
        built.setId(id);
        built.setKey(operation.getOperationId());
        built.setTags(operation.getTags() == null || operation.getTags().isEmpty() ? List.of("default") : operation.getTags());
        built.setMethods(methods);
        built.setFailures(failed.isEmpty() ? null : outcomeOf(names.className(id + "_exception"), failed));
        built.setSuccesses(outcomes);
        built.setRequirement(credentials.requirementOf(operation.getSecurity() == null ? openAPI.getSecurity() : operation.getSecurity()));
        built.setLimitsName(names.className(id + "_limits"));
        built.setLimits(parameterLimits);
        return built;
    }

    private static DartOperation.Outcome outcomeOf(String name, List<DartOperation.Answer> answers) {
        Set<DartType> bodies = answers.stream().map(DartOperation.Answer::getBody).collect(Collectors.toCollection(LinkedHashSet::new));
        DartOperation.Outcome outcome = new DartOperation.Outcome();
        outcome.setOutcomeName(name);
        outcome.setAnswers(answers);
        outcome.setSharedBody(bodies.size() == 1 ? bodies.iterator().next() : null);
        return outcome;
    }

    private static Map<String, Variant> variantsOf(Content content, Map<String, String> formNames) {
        Map<String, Variant> variants = new LinkedHashMap<>();
        if (content == null || content.isEmpty()) {
            return variants;
        }
        Map.Entry<String, MediaType> plain = MediaTypes.preferred(content);
        variants.put("", variantOf(plain));
        boolean hasPlainJson = MediaTypes.bare(plain.getKey()).equals("application/json");
        for (Map.Entry<String, MediaType> entry : content.entrySet()) {
            boolean isSame = entry.getKey().equals(plain.getKey());
            boolean isAnotherJson = !hasPlainJson && MediaTypes.isJson(entry.getKey());
            boolean isSameSchema = java.util.Objects.equals(schemaOf(entry.getValue()), schemaOf(plain.getValue()));
            if (!isSame && (isAnotherJson || !isSameSchema)) {
                String form = formNames.computeIfAbsent(MediaTypes.bare(entry.getKey()), mediaType -> formName(mediaType, formNames.values()));
                String free = form;
                for (int number = 2; variants.containsKey(free); number++) {
                    free = form + number;
                }
                variants.put(free, variantOf(entry));
            }
        }
        return variants;
    }

    private static Schema<?> schemaOf(MediaType mediaType) {
        return mediaType == null ? null : mediaType.getSchema();
    }

    private static Variant variantOf(Map.Entry<String, MediaType> entry) {
        MediaType mediaType = entry.getValue();
        return new Variant(entry.getKey(), schemaOf(mediaType), mediaType == null ? null : mediaType.getEncoding());
    }

    private static String formName(String mediaType, Collection<String> taken) {
        String last = mediaType.contains("/vnd.") ? "x/" + mediaType.substring(mediaType.lastIndexOf('.') + 1) : mediaType;
        String name = org.openapitools.codegen.utils.StringUtils.camelize(MediaTypes.nameOf(last));
        return taken.contains(name) ? org.openapitools.codegen.utils.StringUtils.camelize(MediaTypes.nameOf(mediaType)) : name;
    }

    private ReadBody read(Variant variant, String location) {
        MediaTypes.Format format = MediaTypes.formatOf(variant.mediaType, variant.schema, schemas);
        switch (format) {
            case JSON:
                DartType type = variant.schema == null ? DartType.JSON : models.typeOf(variant.schema, location);
                return new ReadBody(type, "jsonBody(" + type.getDecoder() + ")", true, false, rawNote("The answer", variant.schema, location));
            case TEXT:
                return new ReadBody(DartType.STRING, "textBody", false, false,
                        MediaTypes.isWithoutClass(variant.mediaType, variant.schema, schemas)
                                ? rawParts.add(new RawPart(location, RawPart.Form.TEXT_AS_IT_ARRIVES,
                                RawPart.Reason.CLASSES_NOT_READ_FROM_TEXT, List.of(MediaTypes.bare(variant.mediaType))))
                                : null);
            case XML:
                return new ReadBody(DartType.STRING, "textBody", false, false,
                        rawParts.add(new RawPart(location, RawPart.Form.XML_AS_TEXT, RawPart.Reason.CLASSES_NOT_READ_FROM_XML)));
            case BYTES:
                return new ReadBody(DartType.BYTES, BYTES_DECODER, false, true, null);
            case EVENTS:
                return new ReadBody(DartType.BYTES, BYTES_DECODER, false, true, rawParts.add(new RawPart(location,
                        RawPart.Form.BYTES_AS_THEY_ARRIVE, RawPart.Reason.UNDESCRIBED_EVENTS, List.of(variant.mediaType))));
            default:
                return new ReadBody(DartType.BYTES, BYTES_DECODER, false, true, rawParts.add(new RawPart(location,
                        RawPart.Form.BYTES_AS_THEY_ARRIVE, RawPart.Reason.MEDIA_TYPE_NOT_READ, List.of(variant.mediaType))));
        }
    }

    private ReadAnswer readAnswer(String name, Map<String, Variant> chosen, String id) {
        Map<String, ReadBody> bodies = new LinkedHashMap<>();
        chosen.forEach((status, variant) -> bodies.put(status, variant == null ? null : read(variant, id + " " + status + " answer")));
        List<ReadBody> present = bodies.values().stream().filter(Objects::nonNull).collect(Collectors.toList());
        List<String> notes = present.stream().map(body -> body.note).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        boolean isJson = present.stream().noneMatch(body -> body.decoder.equals(BYTES_DECODER)) && present.stream().anyMatch(body -> body.isJson);
        if (present.isEmpty()) {
            return new ReadAnswer(DartType.named("void"), false, isJson, List.of(new DartOperation.Decoder("'2XX'", "noBody")), null, notes);
        }
        Set<DartType> types = present.stream().map(body -> body.type).collect(Collectors.toSet());
        long empty = bodies.values().stream().filter(body -> body == null).count();
        DartType only = present.get(0).type;
        if (types.size() == 1 && empty == 0) {
            return new ReadAnswer(only, present.stream().allMatch(body -> body.isStreamed), isJson, decodersOf(bodies), null, notes);
        }
        if (types.size() == 1 && empty == 1 && !only.isNullable()) {
            String emptyStatus = bodies.entrySet().stream().filter(body -> body.getValue() == null).findFirst().orElseThrow().getKey();
            notes.add("Gives `null` where the answer is `" + emptyStatus + "`.");
            return new ReadAnswer(DartType.nullable(only), false, isJson, decodersOf(bodies), null, notes);
        }
        String base = names.className(name + "_success");
        List<DartOperation.Answer> answers = new ArrayList<>();
        List<DartOperation.Decoder> decoders = new ArrayList<>();
        bodies.forEach((status, body) -> {
            String phrase = status.equalsIgnoreCase("2XX") ? "OtherSuccess" : Statuses.nameOf(status);
            String answer = names.className(name + "_" + phrase);
            answers.add(new DartOperation.Answer(answer, status, body == null ? null : body.type, List.of("/// Status `" + status + "`.")));
            decoders.add(new DartOperation.Decoder(statusLiteral(status), body == null
                    ? "(_) => const " + answer + "()"
                    : "(answer) => " + answer + "(" + body.decoder + "(answer))"));
        });
        return new ReadAnswer(DartType.named(base), false, isJson, decoders, outcomeOf(base, answers), notes);
    }

    private static List<DartOperation.Decoder> decodersOf(Map<String, ReadBody> bodies) {
        String anySuccess = statusLiteral("2XX");
        Map<String, String> decoders = new LinkedHashMap<>();
        bodies.forEach((status, body) -> decoders.put(statusLiteral(status), body == null ? "(_) => null" : body.decoder));
        bodies.values().stream().filter(Objects::nonNull).findFirst()
                .ifPresent(body -> decoders.putIfAbsent(anySuccess, body.decoder));
        String other = decoders.get(anySuccess);
        return decoders.entrySet().stream()
                .filter(decoder -> decoder.getKey().equals(anySuccess) || !decoder.getValue().equals(other))
                .map(decoder -> new DartOperation.Decoder(decoder.getKey(), decoder.getValue()))
                .collect(Collectors.toList());
    }

    private static String statusLiteral(String status) {
        return DartSource.literal(status.equals("default") ? status : status.toUpperCase(Locale.ROOT));
    }

    private List<Failure> failuresOf(Map<String, ApiResponse> responses, String id) {
        List<Failure> failures = new ArrayList<>();
        responses.forEach((status, response) -> {
            if (Statuses.isSuccess(status) || Statuses.isInformation(status)) {
                return;
            }
            Content content = response.getContent();
            ReadBody body = content == null || content.isEmpty()
                    ? null
                    : read(variantOf(MediaTypes.preferred(content)), id + " " + status + " answer");
            List<String> notes = new ArrayList<>();
            notes.add("Status `" + status + "`" + (response.getDescription() == null || response.getDescription().isBlank()
                    ? "." : ": " + response.getDescription().strip()));
            if (Statuses.isRedirect(status)) {
                notes.add("The HTTP client usually follows a redirect unseen, and this is thrown only where it does not.");
            }
            if (body != null) {
                notes.add(body.note);
            }
            DartOperation.Answer answer = new DartOperation.Answer(names.className(id + "_" + Statuses.nameOf(status)), status,
                    body == null ? RECEIVED_BODY : body.type, DartSource.paragraphs(notes));
            failures.add(new Failure(answer, body == null ? "receivedBody" : body.decoder));
        });
        return failures;
    }

    private static List<String> given(List<String> notes) {
        return notes.stream().filter(note -> note != null && !note.isBlank()).map(String::strip).collect(Collectors.toList());
    }

    private String rawNote(String subject, Schema<?> schema, String location) {
        boolean isRaw = schema != null && models.typeOf(schema, location).equals(DartType.JSON) && schemas.resolvedKind(schema) == Schemas.Kind.RAW;
        return isRaw ? ModelBuilder.rawPartOf(location, schemas.resolved(schema)).noteAbout(subject) : null;
    }

    private static List<String> describedAs(RequestBody body) {
        return body == null || body.getDescription() == null ? List.of() : given(List.of(body.getDescription()));
    }

    private Argument bodyArgument(Variant variant, RequestBody body, List<Argument> others, Operations.Entry entry) {
        List<String> notes = new ArrayList<>(describedAs(body));
        String location = entry.getOperation().getOperationId() + " body";
        String name = others.stream().anyMatch(argument -> argument.name.equals("body")) ? "body_" : "body";
        MediaTypes.Format format = MediaTypes.formatOf(variant.mediaType, variant.schema, schemas);
        DartType type = sentType(format, variant, location, notes);
        if (format == MediaTypes.Format.MULTIPART) {
            List<String> unsent = headersNotSent(variant);
            unsent.forEach(note -> unsentHeaders.add(location + ": " + note));
            notes.addAll(unsent);
        }
        boolean isRequired = Boolean.TRUE.equals(body.getRequired());
        Argument argument = new Argument();
        argument.setName(name);
        argument.setPlace(Place.BODY);
        argument.setRequired(isRequired);
        argument.setDeclaration((isRequired ? type : DartType.nullable(type)).getSource() + " " + name);
        argument.setExpression(isRequired
                ? sent(format, variant, type, name)
                : "switch (" + name + ") { null => null, final sent => " + sent(format, variant, type.getNonNull(), "sent") + " }");
        argument.setType(type);
        argument.setDoc(given(notes));
        return argument;
    }

    private List<Argument> withBody(List<Argument> arguments, Argument body) {
        if (body == null) {
            return arguments;
        }
        List<Argument> all = new ArrayList<>(arguments);
        all.add(options.isPrependFormOrBodyParameters() ? 0 : all.size(), body);
        return all;
    }

    private static List<String> positional(List<Argument> arguments) {
        return arguments.stream().filter(Argument::isPositional).map(argument -> argument.declaration).collect(Collectors.toList());
    }

    private List<String> named(List<Argument> arguments) {
        List<Argument> unordered = arguments.stream().filter(argument -> !argument.isPositional()).collect(Collectors.toList());
        List<Argument> ordered = options.isSortParamsByRequiredFlag() ? requiredFirst(unordered) : unordered;
        List<String> named = ordered.stream().map(argument -> argument.declaration).collect(Collectors.toList());
        named.add("Future<void>? " + ABORT_TRIGGER);
        return named;
    }

    private static List<Argument> requiredFirst(List<Argument> arguments) {
        return arguments.stream().sorted(Comparator.comparing(argument -> !argument.required)).collect(Collectors.toList());
    }

    private String exampleOf(List<Argument> arguments) {
        List<String> values = new ArrayList<>();
        for (Argument argument : arguments) {
            if (!argument.required) {
                continue;
            }
            String value = argument.place == Place.PATH ? examples.withAValue(argument.type) : examples.of(argument.type);
            if (value == null) {
                return null;
            }
            values.add(argument.isPositional() ? value : argument.name + ": " + value);
        }
        return String.join(", ", values);
    }

    private static List<DartOperation.Row> rowsOf(List<Argument> arguments) {
        return arguments.stream()
                .map(argument -> new DartOperation.Row(argument.name, argument.type.getSource(), inTable(
                        (argument.required ? "" : "Optional. ") + String.join(" ", argument.doc))))
                .collect(Collectors.toList());
    }

    private static String inTable(String text) {
        return text.replaceAll("\\s+", " ").replace("|", "\\|").trim();
    }

    private List<DartOperation.Row> answerRows(Map<String, ApiResponse> responses, String id) {
        return responses.entrySet().stream()
                .filter(entry -> !Statuses.isInformation(entry.getKey()))
                .map(entry -> {
                    Content content = entry.getValue().getContent();
                    ReadBody read = content == null || content.isEmpty()
                            ? null
                            : read(variantOf(MediaTypes.preferred(content)), id + " " + entry.getKey() + " answer");
                    String description = entry.getValue().getDescription() == null ? "" : entry.getValue().getDescription();
                    return new DartOperation.Row(entry.getKey(), read == null ? null : read.type.getSource(), inTable(description));
                })
                .collect(Collectors.toList());
    }

    private DartType sentType(MediaTypes.Format format, Variant variant, String location, List<String> notes) {
        switch (format) {
            case JSON:
                notes.add(rawNote("This", variant.schema, location));
                return variant.schema == null ? DartType.JSON : models.typeOf(variant.schema, location);
            case FORM:
            case MULTIPART:
                DartType type = variant.schema == null ? DartType.JSON : models.typeOf(variant.schema, location);
                return type.equals(DartType.JSON) ? DartType.mapOf(DartType.JSON) : type;
            case TEXT:
                if (MediaTypes.isWithoutClass(variant.mediaType, variant.schema, schemas)) {
                    notes.add(rawParts.add(MediaTypes.unwritten(location, RawPart.Form.STRING_SENT_AS_GIVEN, variant.mediaType, format)));
                }
                return DartType.STRING;
            case XML:
                notes.add(rawParts.add(MediaTypes.unwritten(location, RawPart.Form.STRING_SENT_AS_GIVEN, variant.mediaType, format)));
                return DartType.STRING;
            case BYTES:
                return DartType.FILE;
            default:
                notes.add(rawParts.add(MediaTypes.unwritten(location, RawPart.Form.UPLOAD_FILE_SENT_AS_GIVEN, variant.mediaType, format)));
                return DartType.FILE;
        }
    }

    private String sent(MediaTypes.Format format, Variant variant, DartType type, String value) {
        String mediaType = DartSource.literal(variant.mediaType);
        switch (format) {
            case JSON:
                String json = MediaTypes.isRange(variant.mediaType) ? "'application/json'" : mediaType;
                return "JsonBody(" + type.encode(value) + ", " + json + ")";
            case FORM:
                return "FormBody(formFields(" + type.encode(value) + writers(variant.encoding, name -> false) + "))";
            case MULTIPART:
                return "MultipartBody(formParts(" + type.encode(value) + contentTypes(variant) + writers(withoutReserved(variant.encoding), isFileIn(variant)) + "))";
            case TEXT:
            case XML:
                String text = MediaTypes.isRange(variant.mediaType) ? "text/plain" : variant.mediaType;
                return "TextBody(" + value + ", " + DartSource.literal(MediaTypes.inUtf8(text)) + ")";
            default:
                return "FileBody(" + value + (MediaTypes.isRange(variant.mediaType) ? "" : ", contentType: " + mediaType) + ")";
        }
    }

    private static List<String> headersNotSent(Variant variant) {
        List<String> notes = new ArrayList<>();
        if (variant.encoding == null) {
            return notes;
        }
        variant.encoding.forEach((part, encoding) -> {
            List<String> unsent = encoding.getHeaders() == null ? List.of() : encoding.getHeaders().keySet().stream()
                    .filter(header -> !HEADERS_OF_A_PART.contains(header.toLowerCase(Locale.ROOT)))
                    .map(header -> "`" + header + "`")
                    .collect(Collectors.toList());
            if (!unsent.isEmpty()) {
                notes.add("The part `" + part + "` is sent without " + String.join(", ", unsent)
                        + ", since RFC 7578 allows no such header in a form.");
            }
        });
        return notes;
    }

    private static String contentTypes(Variant variant) {
        if (variant.encoding == null) {
            return "";
        }
        String entries = variant.encoding.entrySet().stream()
                .filter(entry -> MediaTypes.isOne(entry.getValue().getContentType()))
                .map(entry -> DartSource.literal(entry.getKey()) + ": " + DartSource.literal(entry.getValue().getContentType()))
                .collect(Collectors.joining(", "));
        return entries.isEmpty() ? "" : ", contentTypes: const {" + entries + "}";
    }

    private Predicate<String> isFileIn(Variant variant) {
        Map<String, Schema<?>> properties = variant.schema == null ? Map.of() : schemas.properties(variant.schema);
        return name -> properties.containsKey(name) && MediaTypes.isFile(properties.get(name), schemas);
    }

    private static Map<String, Encoding> withoutReserved(Map<String, Encoding> encodings) {
        if (encodings == null) {
            return null;
        }
        Map<String, Encoding> kept = new LinkedHashMap<>();
        encodings.forEach((name, encoding) -> kept.put(name, new Encoding().contentType(encoding.getContentType())
                .headers(encoding.getHeaders()).style(encoding.getStyle()).explode(encoding.getExplode())));
        return kept;
    }

    private static String writers(Map<String, Encoding> encodings, Predicate<String> isFile) {
        if (encodings == null) {
            return "";
        }
        String entries = encodings.entrySet().stream()
                .filter(entry -> isStyled(entry.getValue()) && !isFile.test(entry.getKey()))
                .map(entry -> DartSource.literal(entry.getKey()) + ": (name, json) => queryParameter(name, json" + styleOf(entry.getValue()) + ")")
                .collect(Collectors.joining(", "));
        return entries.isEmpty() ? "" : ", writers: {" + entries + "}";
    }

    private static boolean isUnlikeWhatTheParserFillsIn(Encoding encoding) {
        return encoding.getStyle() != null && encoding.getStyle() != Encoding.StyleEnum.FORM
                || Boolean.FALSE.equals(encoding.getExplode())
                || Boolean.TRUE.equals(encoding.getAllowReserved());
    }

    static boolean isStyled(Encoding encoding) {
        boolean isOnlyStyled = encoding.getContentType() == null && encoding.getHeaders() == null;
        return isUnlikeWhatTheParserFillsIn(encoding) || isOnlyStyled && (encoding.getStyle() != null || encoding.getExplode() != null);
    }

    private static String styleOf(Encoding encoding) {
        String style = encoding.getStyle() == null ? "form" : encoding.getStyle().toString();
        return styleArguments(style, encoding.getExplode(), false);
    }

    private static String styleArguments(String style, Boolean explode, Boolean allowReserved) {
        boolean isExploded = explode == null ? style.equals("form") : explode;
        return (style.equals("form") ? "" : ", style: ParameterStyle." + style)
                + (isExploded ? "" : ", explode: false")
                + (Boolean.TRUE.equals(allowReserved) ? ", allowReserved: true" : "");
    }

    private void describeRequest(DartOperation.Method method, List<Argument> arguments, Operations.Entry entry,
                                 Map<String, Variant> chosen, Map<String, ApiResponse> responses) {
        Map<String, String> pathValues = arguments.stream().filter(argument -> argument.place == Place.PATH)
                .collect(Collectors.toMap(argument -> argument.key, argument -> argument.expression));
        Set<String> accepted = new LinkedHashSet<>();
        chosen.values().stream().filter(variant -> variant != null).forEach(variant -> accepted.add(variant.mediaType));
        responses.forEach((status, response) -> {
            if (!Statuses.isSuccess(status) && response.getContent() != null && !response.getContent().isEmpty()) {
                accepted.add(MediaTypes.preferred(response.getContent()).getKey());
            }
        });
        Server own = serverOf(entry);
        method.setShownPath(entry.getPath());
        method.setSummary(entry.getOperation().getSummary() == null ? "" : inTable(entry.getOperation().getSummary()));
        method.setHttpMethod(DartSource.literal(entry.getMethod()));
        method.setPath(pathSource(entry.getPath(), pathValues));
        method.setServer(own == null ? null : DartSource.literal(DartServers.filled(own)));
        method.setQuery(expressions(arguments, Place.QUERY));
        method.setHeaders(expressions(arguments, Place.HEADER));
        method.setCookies(expressions(arguments, Place.COOKIE));
        method.setAccept(accepted.isEmpty() ? null : DartSource.literal(String.join(", ", accepted)));
    }

    private Server serverOf(Operations.Entry entry) {
        List<Server> own = entry.getOperation().getServers() == null || entry.getOperation().getServers().isEmpty()
                ? entry.getPathItem().getServers()
                : entry.getOperation().getServers();
        boolean isOwn = own != null && !own.isEmpty() && !own.equals(openAPI.getServers()) && DartServers.isAbsolute(own.get(0));
        return isOwn ? own.get(0) : null;
    }

    private static List<String> expressions(List<Argument> arguments, Place place) {
        return arguments.stream().filter(argument -> argument.place == place)
                .map(argument -> argument.expression).collect(Collectors.toList());
    }

    private static String pathSource(String path, Map<String, String> values) {
        StringBuilder source = new StringBuilder("'");
        Matcher matcher = PLACEHOLDER.matcher(path);
        int end = 0;
        while (matcher.find()) {
            source.append(escaped(path.substring(end, matcher.start())));
            source.append("${").append(values.get(matcher.group(1))).append("}");
            end = matcher.end();
        }
        return source.append(escaped(path.substring(end))).append("'").toString();
    }

    private static String escaped(String text) {
        String literal = DartSource.literal(text);
        return literal.substring(1, literal.length() - 1);
    }

    private List<Parameter> parametersOf(Operation operation) {
        return operation.getParameters() == null
                ? List.of()
                : operation.getParameters().stream()
                .map(parameter -> ModelUtils.getReferencedParameter(openAPI, parameter))
                .filter(parameter -> parameter.getIn() != null)
                .filter(parameter -> !parameter.getIn().equals("header")
                        || !HEADERS_SET_ELSEWHERE.contains(parameter.getName().toLowerCase(Locale.ROOT)))
                .collect(Collectors.toList());
    }

    private List<DartModel.Entry> limitsOf(Operation operation, List<Argument> arguments) {
        return parametersOf(operation).stream()
                .filter(parameter -> parameter.getSchema() != null)
                .flatMap(parameter -> arguments.stream()
                        .filter(argument -> argument.place == Place.of(parameter) && argument.key.equals(parameter.getName()))
                        .flatMap(argument -> limits.of(argument.name, parameter.getSchema()).stream()))
                .collect(Collectors.toList());
    }

    private List<Argument> argumentsOf(Operations.Entry entry, String id) {
        List<Parameter> parameters = new ArrayList<>(parametersOf(entry.getOperation()));
        List<String> placeholders = new ArrayList<>();
        Matcher matcher = PLACEHOLDER.matcher(entry.getPath());
        while (matcher.find()) {
            placeholders.add(matcher.group(1));
        }
        for (String placeholder : placeholders) {
            if (parameters.stream().noneMatch(parameter -> isPath(parameter) && parameter.getName().equals(placeholder))) {
                parameters.add(new Parameter().name(placeholder).in("path").required(true)
                        .schema(new io.swagger.v3.oas.models.media.StringSchema()));
            }
        }
        parameters.removeIf(parameter -> isPath(parameter) && !placeholders.contains(parameter.getName()));
        parameters.sort(Comparator.comparingInt(parameter -> isPath(parameter) ? placeholders.indexOf(parameter.getName()) : placeholders.size()));
        Set<String> taken = new LinkedHashSet<>(Set.of(ABORT_TRIGGER));
        NameRegistry registry = NameRegistry.ofMembers();
        registry.claim(ABORT_TRIGGER, "the abort trigger of " + id, "");
        List<Argument> arguments = new ArrayList<>();
        for (Parameter parameter : parameters) {
            String plain = names.parameterName(parameter.getName());
            boolean isPrefixed = options.isEnsureUniqueParams() && taken.contains(plain);
            String name = isPrefixed ? names.parameterName(parameter.getIn() + "_" + parameter.getName()) : plain;
            taken.add(name);
            registry.claim(name, parameter.getIn() + " parameter " + parameter.getName() + " of " + id, options.isEnsureUniqueParams()
                    ? "--parameter-name-mappings " + parameter.getName() + "=otherName"
                    : "ensureUniqueParams=true");
            arguments.add(argumentOf(parameter, name, id));
        }
        registry.refuseClashes();
        return arguments;
    }

    private static boolean isPath(Parameter parameter) {
        return "path".equals(parameter.getIn());
    }

    private Argument argumentOf(Parameter parameter, String name, String id) {
        Place place = Place.of(parameter);
        String location = id + " " + place.shown() + " parameter " + parameter.getName();
        String style = parameter.getStyle() == null ? place.defaultStyle : parameter.getStyle().toString();
        List<String> notes = new ArrayList<>();
        notes.add(parameter.getDescription());
        boolean isJson = parameter.getContent() != null && !parameter.getContent().isEmpty();
        Schema<?> schema = isJson ? parameter.getContent().values().iterator().next().getSchema() : parameter.getSchema();
        RawPart raw = isJson ? contentPartOf(location, parameter) : rawPartOf(location, schema, place, style, parameter.getExplode());
        DartType type = schema == null ? DartType.JSON : models.typeOf(schema, location);
        if (raw != null) {
            notes.add(rawParts.add(raw));
            type = DartType.STRING;
        } else {
            notes.add(rawNote("This", schema, location));
        }
        if (schema != null && schemas.assumedValue(schema) != null) {
            notes.add("The server assumes `" + DartSource.textOf(schemas.assumedValue(schema)) + "` where this is left out.");
        }
        if (place == Place.QUERY && Boolean.TRUE.equals(parameter.getAllowReserved())) {
            notes.add("`&` and `#` in it change the address unless the app escapes them, and a server may read `+` as a space.");
        }
        if (place == Place.COOKIE) {
            notes.add("A browser ignores a cookie set by code.");
        }
        boolean isRequired = Boolean.TRUE.equals(parameter.getRequired()) || place == Place.PATH;
        DartType declared = isRequired ? type : DartType.nullable(type);
        String deprecated = Boolean.TRUE.equals(parameter.getDeprecated()) ? DartField.DEPRECATED + " " : "";
        Argument argument = new Argument();
        argument.setName(name);
        argument.setKey(parameter.getName());
        argument.setPlace(place);
        argument.setRequired(isRequired);
        argument.setDeclaration(deprecated + (isRequired && place != Place.PATH ? "required " : "") + declared.getSource() + " " + name);
        argument.setExpression(written(parameter, place, raw == null ? style : place.defaultStyle, declared.encode(name), isJson && raw == null, raw != null));
        argument.setType(type);
        argument.setDoc(given(notes));
        return argument;
    }

    private static RawPart contentPartOf(String location, Parameter parameter) {
        String mediaType = parameter.getContent().keySet().iterator().next();
        return MediaTypes.isJson(mediaType)
                ? null
                : new RawPart(location, RawPart.Form.STRING_SENT_AS_GIVEN, RawPart.Reason.MEDIA_TYPE_IN_A_PARAMETER, List.of(mediaType));
    }

    private static String written(Parameter parameter, Place place, String style, String value, boolean isJson, boolean isRaw) {
        String literal = DartSource.literal(parameter.getName());
        String sent = isJson ? "jsonText(" + value + ")" : value;
        Boolean explode = isJson || isRaw ? null : parameter.getExplode();
        switch (place) {
            case PATH:
                return "pathParameter(" + literal + ", " + sent
                        + (style.equals("simple") ? "" : ", style: ParameterStyle." + style)
                        + (Boolean.TRUE.equals(explode) ? ", explode: true" : "") + ")";
            case HEADER:
                return "...headerParameter(" + literal + ", " + sent + (Boolean.TRUE.equals(explode) ? ", explode: true" : "") + ")";
            case COOKIE:
                return "...cookieParameter(" + literal + ", " + sent + (Boolean.FALSE.equals(explode) ? ", explode: false" : "") + ")";
            default:
                return "...queryParameter(" + literal + ", " + sent + styleArguments(style, explode, parameter.getAllowReserved()) + ")";
        }
    }

    private RawPart rawPartOf(String location, Schema<?> schema, Place place, String style, Boolean explode) {
        RawPart.Form form = RawPart.Form.STRING_SENT_AS_GIVEN;
        if (!place.styles.contains(style)) {
            return new RawPart(location, form, RawPart.Reason.UNDEFINED_STYLE, List.of(style, place.shown()));
        }
        if (schema == null) {
            return null;
        }
        boolean isStructured = isStructured(schema);
        boolean isSeparated = style.equals("spaceDelimited") || style.equals("pipeDelimited");
        if (isSeparated && (!isStructured || Boolean.TRUE.equals(explode))) {
            return new RawPart(location, form, RawPart.Reason.UNDEFINED_DELIMITED_STYLE, List.of(style));
        }
        if (style.equals("deepObject") && !isStructured) {
            return new RawPart(location, form, RawPart.Reason.DEEP_OBJECT_OF_A_SINGLE_VALUE);
        }
        boolean hasRoomForBrackets = place == Place.QUERY && (style.equals("deepObject") || style.equals("form") && !Boolean.FALSE.equals(explode));
        return !hasRoomForBrackets && isNested(schema)
                ? new RawPart(location, form, RawPart.Reason.NESTED_VALUE)
                : null;
    }

    private boolean isStructured(Schema<?> schema) {
        return new Selection(schemas, schema).jsonTypes(schema).stream().anyMatch(type -> type.equals("object") || type.equals("array"))
                || schemas.resolvedKind(schema) == Schemas.Kind.ANY;
    }

    private boolean isNested(Schema<?> schema) {
        Schema<?> resolved = schemas.resolved(schema);
        List<Schema<?>> inner = new ArrayList<>(schemas.properties(resolved).values());
        if (resolved.getItems() != null) {
            inner.add(resolved.getItems());
        }
        if (resolved.getAdditionalProperties() instanceof Schema) {
            inner.add((Schema<?>) resolved.getAdditionalProperties());
        }
        if (!Schemas.choices(resolved).isEmpty() && Schemas.parts(resolved).isEmpty()) {
            return schemas.members(resolved).stream().anyMatch(this::isNested);
        }
        return inner.stream().filter(part -> schemas.resolvedKind(part) != Schemas.Kind.ANY).anyMatch(this::isStructured);
    }

    private void describe(DartOperation.Method method, Operations.Entry entry, List<Argument> arguments,
                          Map<String, ApiResponse> responses, List<String> notes, List<String> bodyNotes) {
        Operation operation = entry.getOperation();
        List<String> all = new ArrayList<>();
        all.add(operation.getSummary());
        all.add(java.util.Objects.equals(operation.getDescription(), operation.getSummary()) ? null : operation.getDescription());
        all.addAll(notes);
        List<String> lines = new ArrayList<>(DartSource.paragraphs(all));
        List<String> pageDoc = new ArrayList<>(lines);
        for (Argument argument : arguments) {
            if (!argument.doc.isEmpty()) {
                addParagraph(lines, "/// [" + argument.name + "]: ", argument.doc);
            }
        }
        if (!bodyNotes.isEmpty()) {
            addParagraph(lines, "/// The body: ", bodyNotes);
        }
        List<String> last = new ArrayList<>();
        Server own = serverOf(entry);
        if (own != null) {
            last.add("Has a server of its own, `" + DartServers.filled(own) + "`.");
        }
        last.addAll(headerNotes(responses));
        last.addAll(callbackNotes(operation));
        List<String> links = linkNotes(responses);
        for (List<String> page : List.of(lines, pageDoc)) {
            addAll(page, DartSource.paragraphs(last));
            addAll(page, links);
        }
        method.setDoc(lines);
        method.setPageDoc(pageDoc);
        method.setDeprecated(Boolean.TRUE.equals(operation.getDeprecated()));
    }

    private static void addAll(List<String> lines, Collection<String> added) {
        if (!added.isEmpty() && !lines.isEmpty()) {
            lines.add("///");
        }
        lines.addAll(added);
    }

    private static void addParagraph(List<String> lines, String start, List<String> notes) {
        List<String> text = DartSource.docLines(String.join(" ", notes));
        List<String> paragraph = new ArrayList<>(text);
        paragraph.set(0, start + text.get(0).replaceFirst("^/// ?", ""));
        addAll(lines, paragraph);
    }

    private static List<String> headerNotes(Map<String, ApiResponse> responses) {
        return responses.entrySet().stream()
                .filter(entry -> entry.getValue().getHeaders() != null && !entry.getValue().getHeaders().isEmpty())
                .map(entry -> "The `" + entry.getKey() + "` answer has the headers "
                        + entry.getValue().getHeaders().keySet().stream().map(name -> "`" + name + "`").collect(Collectors.joining(", ")) + ".")
                .collect(Collectors.toList());
    }

    private List<String> callbackNotes(Operation operation) {
        return Received.callbacksOf(openAPI, operation).stream()
                .map(message -> "The service answers later with the callback `" + message.getName() + "`"
                        + bodyOf(message) + ", sent to `" + message.getExpression() + "`.")
                .collect(Collectors.toList());
    }

    private String bodyOf(Received.Message message) {
        RequestBody body = ModelUtils.getReferencedRequestBody(openAPI, message.getOperation().getRequestBody());
        if (body == null || body.getContent() == null || body.getContent().isEmpty()) {
            return "";
        }
        Schema<?> schema = MediaTypes.preferred(body.getContent()).getValue().getSchema();
        return schema == null ? "" : ", a `" + models.typeOf(schema, "callback " + message.getName()).getSource() + "`";
    }

    private List<String> linkNotes(Map<String, ApiResponse> responses) {
        List<String> lines = new ArrayList<>();
        responses.values().stream().filter(response -> response.getLinks() != null).forEach(response -> response.getLinks().values().forEach(shared -> {
            Link link = referencedLink(shared);
            String id = link.getOperationId() == null ? operationIdAt(link.getOperationRef()) : link.getOperationId();
            String target = id == null
                    ? "`" + link.getOperationRef() + "`"
                    : "[" + names.apiName(apiOf(id)) + "." + names.operationName(id) + "]";
            List<String> passed = new ArrayList<>();
            if (link.getParameters() != null) {
                link.getParameters().forEach((name, value) -> passed.add("`" + name + "` from `" + value + "`"));
            }
            if (link.getRequestBody() != null) {
                passed.add("its body from `" + link.getRequestBody() + "`");
            }
            String values = passed.isEmpty() ? "" : ", with " + String.join(" and ", passed);
            String description = link.getDescription() == null ? "" : " " + String.join(" ", DartSource.docLines(link.getDescription()))
                    .replace("/// ", "");
            lines.add("/// Leads to " + target + values + "." + description);
        }));
        return lines;
    }

    private Link referencedLink(Link link) {
        boolean isShared = link.get$ref() != null && openAPI.getComponents() != null && openAPI.getComponents().getLinks() != null;
        return isShared
                ? openAPI.getComponents().getLinks().getOrDefault(ModelUtils.getSimpleRef(link.get$ref()), link)
                : link;
    }

    private String operationIdAt(String reference) {
        if (reference == null) {
            return null;
        }
        String place = Schemas.unescape(reference);
        return Operations.all(openAPI).stream()
                .filter(entry -> place.equals("#/paths/" + entry.getPath() + "/" + entry.getMethod().toLowerCase(Locale.ROOT)))
                .map(entry -> entry.getOperation().getOperationId())
                .findFirst()
                .orElse(null);
    }

    private String apiOf(String operationId) {
        return Operations.all(openAPI).stream()
                .map(Operations.Entry::getOperation)
                .filter(operation -> operationId.equals(operation.getOperationId()))
                .map(operation -> operation.getTags() == null || operation.getTags().isEmpty() ? "default" : operation.getTags().get(0))
                .findFirst()
                .orElse("default");
    }
}
