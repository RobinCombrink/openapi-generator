package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@SuppressWarnings({"rawtypes", "unchecked"})
final class Directions {

    private final OpenAPI openAPI;
    private final Schemas schemas;
    private final Map<String, Set<String>> references = new LinkedHashMap<>();

    Directions(OpenAPI openAPI, Schemas schemas) {
        this.openAPI = openAPI;
        this.schemas = schemas;
    }

    void split() {
        preferMultipartForFiles();
        separateFileForms();
        schemas.components().forEach((key, schema) -> references.put(key, referencesOf(key, schema)));
        Set<String> sent = reached(sentSchemas());
        Set<String> received = reached(receivedSchemas());
        Set<String> both = new LinkedHashSet<>(sent);
        both.retainAll(received);
        Map<String, String> requestKeys = new LinkedHashMap<>();
        splitKeys(both).forEach(key -> requestKeys.put(key, freeRequestKey(key)));
        requestKeys.forEach((key, requestKey) -> schemas.components().put(requestKey, requestOf(key, requestKeys)));
        requestKeys.forEach((key, requestKey) -> {
            keepOnly(schemas.components().get(key), property -> !isWriteOnly(property), true);
            keepOnly(schemas.components().get(requestKey), property -> !isReadOnly(property), true);
        });
        relax(sent, received, requestKeys.keySet());
        contentsSent().forEach(content -> rename(content, requestKeys));
        parameters().filter(parameter -> parameter.getSchema() != null)
                .forEach(parameter -> parameter.setSchema(renamed(parameter.getSchema(), requestKeys)));
        parameters().filter(parameter -> parameter.getContent() != null)
                .forEach(parameter -> rename(parameter.getContent(), requestKeys));
        markPatched();
    }

    private void relax(Set<String> sent, Set<String> received, Set<String> split) {
        for (String key : schemas.components().keySet()) {
            if (split.contains(key)) {
                continue;
            }
            Schema<?> schema = schemas.components().get(key);
            if (sent.contains(key) && !received.contains(key)) {
                keepOnly(schema, property -> !isReadOnly(property), false);
            } else if (received.contains(key) && !sent.contains(key)) {
                keepOnly(schema, property -> !isWriteOnly(property), false);
            }
        }
    }

    private void keepOnly(Schema<?> schema, Predicate<Schema<?>> isKept, boolean removes) {
        if (!Schemas.hasProperties(schema)) {
            return;
        }
        Map<String, Schema> properties = new LinkedHashMap<>((Map) schema.getProperties());
        Set<String> dropped = properties.entrySet().stream()
                .filter(property -> !isKept.test(property.getValue()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
        if (dropped.isEmpty()) {
            return;
        }
        if (removes) {
            properties.keySet().removeAll(dropped);
            ((Schema) schema).setProperties(properties);
        }
        if (schema.getRequired() != null) {
            List<String> required = schema.getRequired().stream().filter(name -> !dropped.contains(name)).collect(Collectors.toList());
            schema.setRequired(null);
            if (!required.isEmpty()) {
                schema.setRequired(required);
            }
        }
    }

    private boolean isReadOnly(Schema<?> property) {
        return Boolean.TRUE.equals(property.getReadOnly()) || Boolean.TRUE.equals(schemas.target(property).getReadOnly());
    }

    private boolean isWriteOnly(Schema<?> property) {
        return Boolean.TRUE.equals(property.getWriteOnly()) || Boolean.TRUE.equals(schemas.target(property).getWriteOnly());
    }

    private String freeRequestKey(String key) {
        Set<String> taken = schemas.components().keySet().stream().map(Directions::comparable).collect(Collectors.toSet());
        String free = key + "_request";
        for (int number = 1; taken.contains(comparable(free)); number++) {
            free = key + "_request_" + number;
        }
        return free;
    }

    private static String comparable(String key) {
        return AsciiWords.of(key).replaceAll("[^A-Za-z0-9]", "").toLowerCase(java.util.Locale.ROOT);
    }

    private Schema<?> requestOf(String key, Map<String, String> requestKeys) {
        Schema<?> schema = schemas.components().get(key);
        Schema<?> request = SchemaCopy.of(schema, child -> renamed(child, requestKeys));
        String name = Schemas.extension(schema, Schemas.NAME);
        if (name != null) {
            Schemas.extend(request, Schemas.NAME, name + requestKeys.get(key).substring(key.length()));
        }
        String parent = Schemas.extension(schema, Schemas.EXTENDS);
        if (parent != null) {
            Schemas.extend(request, Schemas.EXTENDS, requestKeys.getOrDefault(parent, parent));
        }
        if (Schemas.extension(schema, Schemas.TAG_NAME) == null) {
            Schemas.extend(request, Schemas.TAG_NAME, key);
        }
        Schemas.extend(schema, Schemas.REQUEST, requestKeys.get(key));
        if (!Schemas.mapping(request).isEmpty()) {
            request.getDiscriminator().getMapping().replaceAll((value, target) -> {
                String requestKey = requestKeys.get(Schemas.keyOf(target));
                return requestKey == null ? target : Schemas.referTo(requestKey).get$ref();
            });
        }
        return request;
    }

    private static void rename(Content content, Map<String, String> requestKeys) {
        content.values().stream()
                .filter(mediaType -> mediaType.getSchema() != null)
                .forEach(mediaType -> mediaType.setSchema(renamed(mediaType.getSchema(), requestKeys)));
    }

    private static Schema<?> renamed(Schema<?> schema, Map<String, String> requestKeys) {
        Schema<?> copy = SchemaCopy.of(schema, child -> renamed(child, requestKeys));
        String key = Schemas.keyOf(schema);
        if (requestKeys.containsKey(key)) {
            copy.set$ref(Schemas.referTo(requestKeys.get(key)).get$ref());
        }
        String wrapper = Schemas.extension(schema, Schemas.WRAPPER);
        if (wrapper != null) {
            requestKeys.entrySet().stream()
                    .filter(entry -> wrapper.startsWith(entry.getKey() + "_"))
                    .max((one, other) -> one.getKey().length() - other.getKey().length())
                    .ifPresent(entry -> renameWrapper(copy, wrapper, entry));
        }
        return copy;
    }

    private static void renameWrapper(Schema<?> member, String wrapper, Map.Entry<String, String> union) {
        String suffix = wrapper.substring(union.getKey().length());
        Schemas.extend(member, Schemas.WRAPPER, union.getValue() + suffix);
        String name = Schemas.extension(member, Schemas.NAME);
        if (name != null) {
            Schemas.extend(member, Schemas.NAME, name + "_request");
        }
    }

    private Set<String> splitKeys(Set<String> both) {
        Set<String> split = both.stream()
                .filter(key -> Schemas.ownProperties(schemas.components().get(key)).values().stream()
                        .anyMatch(property -> isReadOnly(property) || isWriteOnly(property)))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        boolean hasGrown = !split.isEmpty();
        while (hasGrown) {
            hasGrown = split.addAll(both.stream()
                    .filter(key -> references.get(key).stream().anyMatch(split::contains))
                    .collect(Collectors.toList()));
        }
        return split;
    }

    private Set<String> referencesOf(String key, Schema<?> schema) {
        Set<String> found = new LinkedHashSet<>();
        visit(schema, inner -> {
            String target = Schemas.keyOf(inner);
            if (target != null) {
                found.add(target);
            }
        });
        String parent = Schemas.extension(schema, Schemas.EXTENDS);
        if (parent != null) {
            found.add(parent);
        }
        if (schemas.isInFamily(key)) {
            schemas.components().forEach((child, other) -> {
                if (Schemas.hasPart(other, key)) {
                    found.add(child);
                }
            });
        }
        return found;
    }

    static void visit(Schema<?> schema, Consumer<Schema<?>> visitor) {
        if (schema == null) {
            return;
        }
        visitor.accept(schema);
        children(schema).forEach(child -> visit(child, visitor));
    }

    private static List<Schema<?>> children(Schema schema) {
        List<Schema<?>> children = new ArrayList<>();
        addAll(children, schema.getAllOf());
        addAll(children, schema.getOneOf());
        addAll(children, schema.getAnyOf());
        addAll(children, schema.getPrefixItems());
        addAll(children, schema.getProperties() == null ? null : schema.getProperties().values());
        addAll(children, schema.getPatternProperties() == null ? null : schema.getPatternProperties().values());
        if (schema.getItems() != null) {
            children.add(schema.getItems());
        }
        if (schema.getAdditionalProperties() instanceof Schema) {
            children.add((Schema<?>) schema.getAdditionalProperties());
        }
        if (schema.getPropertyNames() != null) {
            children.add(schema.getPropertyNames());
        }
        return children;
    }

    private static void addAll(List<Schema<?>> children, Collection<?> group) {
        if (group != null) {
            group.forEach(child -> children.add((Schema<?>) child));
        }
    }

    private Set<String> reached(List<Schema<?>> roots) {
        Set<String> reached = new LinkedHashSet<>();
        List<String> waiting = new ArrayList<>();
        roots.forEach(root -> visit(root, inner -> {
            if (Schemas.keyOf(inner) != null) {
                waiting.add(Schemas.keyOf(inner));
            }
        }));
        while (!waiting.isEmpty()) {
            String key = waiting.remove(waiting.size() - 1);
            Set<String> next = references.get(key);
            if (next != null && reached.add(key)) {
                waiting.addAll(next);
            }
        }
        return reached;
    }

    private List<Content> contentsSent() {
        List<RequestBody> bodies = new ArrayList<>();
        if (openAPI.getComponents().getRequestBodies() != null) {
            bodies.addAll(openAPI.getComponents().getRequestBodies().values());
        }
        Operations.all(openAPI).stream()
                .map(entry -> entry.getOperation().getRequestBody())
                .filter(body -> body != null && body.getContent() != null)
                .forEach(bodies::add);
        return bodies.stream().map(RequestBody::getContent).filter(content -> content != null).collect(Collectors.toList());
    }

    private java.util.stream.Stream<Parameter> parameters() {
        List<Parameter> parameters = new ArrayList<>();
        if (openAPI.getComponents().getParameters() != null) {
            parameters.addAll(openAPI.getComponents().getParameters().values());
        }
        Operations.all(openAPI).stream()
                .map(entry -> entry.getOperation().getParameters())
                .filter(group -> group != null)
                .forEach(parameters::addAll);
        return parameters.stream();
    }

    private List<Schema<?>> sentSchemas() {
        List<Schema<?>> roots = new ArrayList<>();
        contentsSent().forEach(content -> roots.addAll(schemasOf(content)));
        parameters().forEach(parameter -> {
            roots.add(parameter.getSchema());
            roots.addAll(schemasOf(parameter.getContent()));
        });
        return roots;
    }

    private List<Schema<?>> receivedSchemas() {
        List<Schema<?>> roots = new ArrayList<>();
        if (openAPI.getComponents().getResponses() != null) {
            openAPI.getComponents().getResponses().values().forEach(response -> roots.addAll(schemasOf(response.getContent())));
        }
        for (Operations.Entry entry : Operations.all(openAPI)) {
            Operation operation = entry.getOperation();
            if (operation.getResponses() != null) {
                for (ApiResponse response : operation.getResponses().values()) {
                    roots.addAll(schemasOf(response.getContent()));
                }
            }
        }
        Received.all(openAPI).forEach(message -> {
            if (message.getOperation().getRequestBody() != null) {
                roots.addAll(schemasOf(message.getOperation().getRequestBody().getContent()));
            }
        });
        return roots;
    }

    private static List<Schema<?>> schemasOf(Content content) {
        List<Schema<?>> found = new ArrayList<>();
        if (content != null) {
            content.values().stream()
                    .filter(mediaType -> mediaType != null && mediaType.getSchema() != null)
                    .forEach(mediaType -> found.add(mediaType.getSchema()));
        }
        return found;
    }

    private void markPatched() {
        references.clear();
        schemas.components().forEach((key, schema) -> references.put(key, referencesOf(key, schema)));
        List<Schema<?>> roots = new ArrayList<>();
        for (Operations.Entry entry : Operations.all(openAPI)) {
            RequestBody body = Resolver.of(openAPI).requestBody(entry.getOperation().getRequestBody());
            if (!entry.getMethod().equals("PATCH") || body == null || body.getContent() == null) {
                continue;
            }
            body.getContent().forEach((name, mediaType) -> {
                if (MediaTypes.isJson(name) && mediaType.getSchema() != null) {
                    roots.add(mediaType.getSchema());
                }
            });
        }
        reached(roots).forEach(key -> Schemas.extend(schemas.components().get(key), Schemas.PATCHED, true));
    }

    private void preferMultipartForFiles() {
        for (Content content : contentsSent()) {
            content.entrySet().stream()
                    .filter(entry -> isMultipart(entry.getKey()) && holdsFile(entry.getValue()))
                    .findFirst()
                    .ifPresent(multipart -> content.entrySet().removeIf(entry -> entry != multipart
                            && !entry.getKey().equals(multipart.getKey())
                            && entry.getValue().getSchema() != null
                            && entry.getValue().getSchema().equals(multipart.getValue().getSchema())));
        }
    }

    private static boolean isMultipart(String mediaType) {
        return MediaTypes.bare(mediaType).equals("multipart/form-data");
    }

    private boolean holdsFile(MediaType mediaType) {
        return mediaType.getSchema() != null && schemas.classKey(mediaType.getSchema()) != null
                && schemas.properties(mediaType.getSchema()).values().stream().anyMatch(this::isFile);
    }

    private boolean isFile(Schema<?> property) {
        Schema<?> resolved = schemas.resolved(property);
        boolean isList = resolved.getItems() != null && MediaTypes.isBinary(schemas.resolved(resolved.getItems()));
        return MediaTypes.isBinary(resolved) || isList;
    }

    private void separateFileForms() {
        schemas.components().forEach((key, schema) -> references.put(key, referencesOf(key, schema)));
        List<MediaType> forms = new ArrayList<>();
        List<Schema<?>> others = new ArrayList<>(receivedSchemas());
        for (Content content : contentsSent()) {
            content.forEach((name, mediaType) -> {
                if (isMultipart(name) && holdsFile(mediaType)) {
                    forms.add(mediaType);
                } else if (mediaType.getSchema() != null) {
                    others.add(mediaType.getSchema());
                }
            });
        }
        Set<String> usedElsewhere = reached(others);
        Set<String> done = new HashSet<>();
        for (MediaType form : forms) {
            String key = schemas.classKey(form.getSchema());
            if (!usedElsewhere.contains(key)) {
                Schemas.extend(schemas.components().get(key), Schemas.FILES, true);
                continue;
            }
            String formKey = key + "_form";
            if (done.add(key)) {
                Schema<?> copy = SchemaCopy.of(schemas.components().get(key));
                Schemas.extend(copy, Schemas.FILES, true);
                schemas.components().put(formKey, copy);
            }
            form.setSchema(Schemas.referTo(formKey));
        }
        references.clear();
    }
}
