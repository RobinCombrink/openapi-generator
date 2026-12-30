package org.openapitools.codegen.languages;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.servers.Server;
import org.apache.commons.lang3.StringUtils;
import org.openapitools.codegen.CliOption;
import org.openapitools.codegen.CodegenConstants;
import org.openapitools.codegen.CodegenModel;
import org.openapitools.codegen.CodegenOperation;
import org.openapitools.codegen.SupportingFile;
import org.openapitools.codegen.config.GlobalSettings;
import org.openapitools.codegen.languages.dartnextgen.AsciiWords;
import org.openapitools.codegen.languages.dartnextgen.DartApi;
import org.openapitools.codegen.languages.dartnextgen.DartDocument;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.openapitools.codegen.languages.dartnextgen.DartNames;
import org.openapitools.codegen.languages.dartnextgen.DartNextgenNormalizer;
import org.openapitools.codegen.languages.dartnextgen.DartOperation;
import org.openapitools.codegen.languages.dartnextgen.DartOptions;
import org.openapitools.codegen.languages.dartnextgen.RawPart;
import org.openapitools.codegen.languages.dartnextgen.ReservedNames;
import org.openapitools.codegen.meta.GeneratorMetadata;
import org.openapitools.codegen.meta.Stability;
import org.openapitools.codegen.meta.features.GlobalFeature;
import org.openapitools.codegen.meta.features.ParameterFeature;
import org.openapitools.codegen.meta.features.SchemaSupportFeature;
import org.openapitools.codegen.meta.features.SecurityFeature;
import org.openapitools.codegen.model.ModelMap;
import org.openapitools.codegen.model.ModelsMap;
import org.openapitools.codegen.model.OperationsMap;
import org.openapitools.codegen.utils.ModelUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.openapitools.codegen.utils.CamelizeOption.LOWERCASE_FIRST_LETTER;
import static org.openapitools.codegen.utils.StringUtils.camelize;
import static org.openapitools.codegen.utils.StringUtils.underscore;

public class DartNextgenClientCodegen extends AbstractDartCodegen implements DartNames {

    public static final String HTTP_LIBRARY = "http";
    public static final String DIO_LIBRARY = "dio";
    public static final String ONE_OF_UNKNOWN_DEFAULT_CASE = "oneOfUnknownDefaultCase";
    public static final String USE_EXTENSION_TYPES = "useExtensionTypes";
    public static final String USE_ONE_OF_FOR_ANY_OF = "useOneOfForAnyOf";

    private static final String OPERATION = "x-dart-operation";
    private static final String DOCUMENT = "document";
    private static final String API = "dartApi";
    private static final String MODEL = "x-dart-model";
    private static final String AUTHOR = "author";
    private static final String PUBSPEC = "pubspec";
    private static final String SOURCE_PATH = "sourcePath";
    private static final List<String> SHOWN_ONLY_WHERE_GIVEN = List.of(PUB_LIBRARY, PUB_AUTHOR, PUB_AUTHOR_EMAIL);

    private final Logger LOGGER = LoggerFactory.getLogger(DartNextgenClientCodegen.class);

    private final Map<String, String> defaultTypeMapping;
    private final Set<String> usedImports = new LinkedHashSet<>();
    private Map<String, String> givenNames = Map.of();
    private boolean usesOptional = true;
    private boolean usesOptionalInPatchOnly = true;
    private boolean usesExtensionTypes;
    private boolean treatsAnyOfAsOneOf;
    private boolean hasUnknownMembers;
    private boolean refusesUnstatedProperties;
    private DartDocument document;

    public DartNextgenClientCodegen() {
        super();
        modifyFeatureSet(features -> features
                .includeGlobalFeatures(GlobalFeature.Callbacks, GlobalFeature.LinkObjects, GlobalFeature.ParameterStyling,
                        GlobalFeature.MultiServer, GlobalFeature.ParameterizedServer)
                .includeSchemaSupportFeatures(SchemaSupportFeature.Simple, SchemaSupportFeature.Composite,
                        SchemaSupportFeature.Polymorphism, SchemaSupportFeature.Union, SchemaSupportFeature.allOf,
                        SchemaSupportFeature.anyOf, SchemaSupportFeature.oneOf)
                .includeSecurityFeatures(EnumSet.allOf(SecurityFeature.class).toArray(new SecurityFeature[0]))
                .includeParameterFeatures(ParameterFeature.Cookie));
        generatorMetadata = GeneratorMetadata.newBuilder(generatorMetadata).stability(Stability.BETA).build();
        outputFolder = "generated-code/dart-nextgen";
        embeddedTemplateDir = templateDir = "dart-nextgen";
        defaultTypeMapping = new HashMap<>(typeMapping);

        supportedLibraries.put(HTTP_LIBRARY, "Sends through any package:http Client");
        supportedLibraries.put(DIO_LIBRARY, "Sends through the app's own Dio");
        CliOption libraryOption = new CliOption(CodegenConstants.LIBRARY, "The HTTP client requests go through");
        libraryOption.setEnum(supportedLibraries);
        libraryOption.setDefault(HTTP_LIBRARY);
        removeOption(CodegenConstants.LEGACY_DISCRIMINATOR_BEHAVIOR);
        cliOptions.add(libraryOption);
        setLibrary(HTTP_LIBRARY);
        updateOption(USE_OPTIONAL, "true");
        updateOption(PATCH_ONLY, "true");
        updateOption(CodegenConstants.SORT_MODEL_PROPERTIES_BY_REQUIRED_FLAG, "false");
        cliOptions.stream()
                .filter(option -> option.getOpt().equals(CodegenConstants.DISALLOW_ADDITIONAL_PROPERTIES_IF_NOT_PRESENT))
                .forEach(option -> option.setEnum(null));
        updateOption(CodegenConstants.DISALLOW_ADDITIONAL_PROPERTIES_IF_NOT_PRESENT, "false");
        describe(CodegenConstants.DISALLOW_ADDITIONAL_PROPERTIES_IF_NOT_PRESENT,
                "Refuse JSON with a property its schema does not name, where the schema does not state additionalProperties. "
                        + "An app then stops reading an object as soon as the server adds a property to it");
        SHOWN_ONLY_WHERE_GIVEN.forEach(name -> updateOption(name, null));
        describe(PUB_LIBRARY, "Name in the library directive of the package's main file");
        describe(PUB_AUTHOR, "Author named in the generated README");
        describe(PUB_AUTHOR_EMAIL, "Email address of the author in the generated README");
        addSwitch(ONE_OF_UNKNOWN_DEFAULT_CASE,
                "Read a oneOf value no member has as an unknown member that holds the JSON", false);
        addSwitch(USE_EXTENSION_TYPES, "Generate an extension type for each named string, number and boolean", false);
        addSwitch(USE_ONE_OF_FOR_ANY_OF, "Treat an anyOf of objects that could overlap as a oneOf", false);
    }

    private void describe(String name, String description) {
        cliOptions.stream().filter(option -> option.getOpt().equals(name)).forEach(option -> option.setDescription(description));
    }

    @Override
    public String getName() {
        return "dart-nextgen";
    }

    @Override
    public String getHelp() {
        return "Generates a Dart client library with sealed classes, typed failures and no build step.";
    }

    @Override
    public void processOpts() {
        usesOptional = isOn(USE_OPTIONAL, true);
        usesOptionalInPatchOnly = usesOptional && isOn(PATCH_ONLY, true);
        usesExtensionTypes = isOn(USE_EXTENSION_TYPES, false);
        treatsAnyOfAsOneOf = isOn(USE_ONE_OF_FOR_ANY_OF, false);
        hasUnknownMembers = isOn(ONE_OF_UNKNOWN_DEFAULT_CASE, false);
        refusesUnstatedProperties = isOn(CodegenConstants.DISALLOW_ADDITIONAL_PROPERTIES_IF_NOT_PRESENT, false);
        additionalProperties.put(USE_OPTIONAL, usesOptional);
        additionalProperties.put(PATCH_ONLY, usesOptionalInPatchOnly);
        Set<String> notGiven = SHOWN_ONLY_WHERE_GIVEN.stream()
                .filter(name -> !additionalProperties.containsKey(name))
                .collect(Collectors.toSet());
        super.processOpts();
        additionalProperties.keySet().removeAll(notGiven);
        String author = authorOf(additionalProperties.get(PUB_AUTHOR), additionalProperties.get(PUB_AUTHOR_EMAIL));
        if (!author.isEmpty()) {
            additionalProperties.put(AUTHOR, author);
        }
        additionalProperties.put(PUBSPEC, Stream.of(PUB_NAME, PUB_VERSION, PUB_DESCRIPTION, PUB_HOMEPAGE, PUB_REPOSITORY, PUB_PUBLISH_TO)
                .filter(name -> additionalProperties.get(name) != null)
                .collect(Collectors.toMap(name -> name, name -> yamlLiteral(additionalProperties.get(name).toString()))));
        additionalProperties.put(SOURCE_PATH, sourceFolder.isEmpty() ? "" : sourceFolder.replace(File.separatorChar, '/') + "/");
        useOptional = false;
        patchOnly = false;

        openapiNormalizer.put("NORMALIZER_CLASS", DartNextgenNormalizer.class.getName());
        openapiNormalizer.put(DartNextgenNormalizer.USE_ONE_OF_FOR_ANY_OF, String.valueOf(treatsAnyOfAsOneOf));
        if (GlobalSettings.getProperty(CodegenConstants.SKIP_FORM_MODEL) == null) {
            GlobalSettings.setProperty(CodegenConstants.SKIP_FORM_MODEL, "false");
        }
        additionalProperties.put(getLibrary(), true);
        addSupportingFiles();
    }

    private static String yamlLiteral(String text) {
        return "'" + text.strip().replaceAll("\\s*\\R\\s*", " ").replace("'", "''") + "'";
    }

    private static String authorOf(Object name, Object email) {
        String address = email == null ? null : "<" + email + ">";
        return Stream.of(name, address).filter(Objects::nonNull).map(Object::toString).collect(Collectors.joining(" "));
    }

    private boolean isOn(String name, boolean byDefault) {
        Object value = additionalProperties.get(name);
        return value == null ? byDefault : Boolean.parseBoolean(value.toString());
    }

    private void addSupportingFiles() {
        String source = libPath + sourceFolder;
        String runtime = source + File.separator + "runtime";
        supportingFiles.add(new SupportingFile("pubspec.mustache", "", "pubspec.yaml"));
        supportingFiles.add(new SupportingFile("analysis_options.mustache", "", "analysis_options.yaml"));
        supportingFiles.add(new SupportingFile("gitignore.mustache", "", ".gitignore"));
        supportingFiles.add(new SupportingFile("README.mustache", "", "README.md"));
        supportingFiles.add(new SupportingFile("library.mustache", libPath, pubName + ".dart"));
        supportingFiles.add(new SupportingFile("models.mustache", source, "models.dart"));
        supportingFiles.add(new SupportingFile("credentials.mustache", source, "credentials.dart"));
        supportingFiles.add(new SupportingFile("server.mustache", source, "server.dart"));
        supportingFiles.add(new SupportingFile("api_client.mustache", runtime, "api_client.dart"));
        supportingFiles.add(new SupportingFile("client_for_test.mustache", "test", "client_for.dart"));
        Stream.of("api_call", "api_exception", "api_headers", "api_request", "credential", "json", "limits", "optional",
                        "parameters", "runtime", "server_addresses", "upload_file")
                .forEach(file -> supportingFiles.add(
                        new SupportingFile("runtime/" + file + ".mustache", runtime, file + ".dart")));
    }

    @Override
    public void preprocessOpenAPI(OpenAPI openAPI) {
        super.preprocessOpenAPI(openAPI);
        DartDocument.prepare(openAPI, treatsAnyOfAsOneOf);
        DartOptions options = new DartOptions();
        options.setEnumUnknownDefaultCaseName(Boolean.TRUE.equals(enumUnknownDefaultCase) ? enumUnknownDefaultCaseName : null);
        options.setOneOfUnknownDefaultCase(hasUnknownMembers);
        options.setUseExtensionTypes(usesExtensionTypes);
        options.setUseOptional(usesOptional);
        options.setPatchOnly(usesOptionalInPatchOnly);
        options.setUseEnumExtension(useEnumExtension);
        options.setSortParamsByRequiredFlag(Boolean.TRUE.equals(sortParamsByRequiredFlag));
        options.setSortModelPropertiesByRequiredFlag(Boolean.TRUE.equals(sortModelPropertiesByRequiredFlag));
        options.setEnsureUniqueParams(Boolean.TRUE.equals(ensureUniqueParams));
        options.setPrependFormOrBodyParameters(Boolean.TRUE.equals(prependFormOrBodyParameters));
        options.setDisallowAdditionalPropertiesIfNotPresent(refusesUnstatedProperties);
        document = new DartDocument(openAPI, this, options, usedImports);
        additionalProperties.put(DOCUMENT, document);
        openAPI.setWebhooks(null);
        openAPI.getComponents().setSecuritySchemes(null);
        document.getNumberedKeys().forEach((key, name) -> LOGGER.warn(
                "Nothing in the document names {}, so it is numbered and may change with the document. "
                        + "Name it with --model-name-mappings {}=YourName.", name, key));
        document.getLeftOut().forEach(member -> LOGGER.warn("{}, since no JSON fits it.", member));
        document.getUnsentHeaders().forEach(LOGGER::warn);
        document.getServers().getUnlistedDefaults().forEach(LOGGER::warn);
        if (!document.getServers().isListed()) {
            supportingFiles.removeIf(file -> file.getTemplateFile().equals("server.mustache"));
        }
        document.getModelKeys().stream()
                .filter(key -> isSkippedByCore(openAPI, openAPI.getComponents().getSchemas().get(key)))
                .forEach(key -> openAPI.getComponents().getSchemas().put(key, standInFor(key)));
    }

    private static boolean isSkippedByCore(OpenAPI openAPI, Schema<?> schema) {
        boolean isInternal = schema.getExtensions() != null && Boolean.TRUE.equals(schema.getExtensions().get(CodegenConstants.X_INTERNAL));
        return isInternal || ModelUtils.isFreeFormObject(schema, openAPI)
                || ModelUtils.isMapSchema(schema) || ModelUtils.isArraySchema(schema);
    }

    private static Schema<?> standInFor(String key) {
        return new ObjectSchema().name(key).addProperty("value", new ObjectSchema());
    }

    @Override
    public ModelsMap postProcessModels(ModelsMap models) {
        return models;
    }

    @Override
    public Map<String, ModelsMap> postProcessAllModels(Map<String, ModelsMap> allModels) {
        Map<String, ModelsMap> processed = super.postProcessAllModels(allModels);
        Map<String, DartModel> missing = document.getModels().stream()
                .collect(Collectors.toMap(DartModel::getName, model -> model, (one, other) -> one, LinkedHashMap::new));
        processed.forEach((key, models) -> {
            DartModel model = missing.remove(toModelName(key));
            models.getModels().stream().map(ModelMap::getModel).forEach(codegen -> {
                codegen.isAlias = model == null;
                if (model != null) {
                    codegen.vendorExtensions.put(MODEL, model);
                }
            });
        });
        boolean isPartial = StringUtils.isNotEmpty(GlobalSettings.getProperty(CodegenConstants.MODELS));
        if (!isPartial && !missing.isEmpty()) {
            throw new IllegalStateException("No class was generated for " + String.join(", ", missing.keySet()) + ".");
        }
        return processed;
    }

    @Override
    public CodegenModel fromModel(String name, Schema schema) {
        CodegenModel model = super.fromModel(name, schema);
        model.isAlias = document != null && document.modelFor(name) == null;
        return model;
    }

    @Override
    public CodegenOperation fromOperation(String path, String httpMethod, Operation operation, List<Server> servers) {
        CodegenOperation codegenOperation = super.fromOperation(path, httpMethod, operation, servers);
        DartOperation dartOperation = document.operationFor(operation);
        if (dartOperation != null) {
            codegenOperation.vendorExtensions.put(OPERATION, dartOperation);
        }
        return codegenOperation;
    }

    @Override
    public OperationsMap postProcessOperationsWithModels(OperationsMap operations, List<ModelMap> allModels) {
        List<DartOperation> grouped = operations.getOperations().getOperation().stream()
                .map(operation -> (DartOperation) operation.vendorExtensions.get(OPERATION))
                .filter(operation -> operation != null)
                .collect(Collectors.toList());
        String name = operations.getOperations().getClassname();
        DartApi api = document.apiFor(name, underscore(name), grouped);
        operations.put(API, api);
        return operations;
    }

    @Override
    public void postProcess() {
        super.postProcess();
        List<RawPart> rawParts = document == null ? List.of() : document.getRawParts();
        if (!rawParts.isEmpty()) {
            LOGGER.warn("The generator has no form for {} part(s) of the document, and left them raw:", rawParts.size());
            rawParts.forEach(part -> LOGGER.warn("- {}", part.getWarning()));
        }
    }

    @Override
    public void useGivenNames(Map<String, String> namesByKey) {
        givenNames = new LinkedHashMap<>(namesByKey);
    }

    @Override
    public String toModelImport(String name) {
        return null;
    }

    @Override
    public Map<String, String> toModelImportMap(String name) {
        return Map.of();
    }

    @Override
    public String toModelName(String key) {
        if (modelNameMapping.containsKey(key)) {
            return modelNameMapping.get(key);
        }
        String name = givenNames.getOrDefault(key, key);
        String prefix = StringUtils.isEmpty(modelNamePrefix) ? "" : modelNamePrefix + "_";
        String suffix = StringUtils.isEmpty(modelNameSuffix) ? "" : "_" + modelNameSuffix;
        return asClassName(prefix + name + suffix);
    }

    private String asClassName(String name) {
        String words = name.replaceAll("[^\\p{L}\\p{N}_]+", "_");
        String spelled = words.matches("_*") ? spellOut(name) : AsciiWords.of(words);
        String camelized = camelize(sanitizeName(spelled));
        String valid = camelized.matches("^\\d.*") ? "Model" + camelized : camelized;
        return ReservedNames.isClass(valid) ? valid + "_" : valid;
    }

    @Override
    public String toVarName(String name) {
        return nameMapping.containsKey(name) ? nameMapping.get(name) : asMember(name, ReservedNames::isMember);
    }

    @Override
    public String toParamName(String name) {
        return parameterNameMapping.containsKey(name)
                ? parameterNameMapping.get(name)
                : asMember(name, ReservedNames::isParameter);
    }

    @Override
    public String toEnumVarName(String value, String datatype) {
        if (enumNameMapping.containsKey(value)) {
            return enumNameMapping.get(value);
        }
        if (value.isEmpty()) {
            return "empty";
        }
        boolean isNumber = !"String".equals(datatype) && value.matches("^-?\\d.*");
        String word = isNumber ? "number" + (value.startsWith("-") ? "_negative" : "") + value.replace("-", "") : value;
        return asMember(word, ReservedNames::isEnumValue);
    }

    private String asMember(String name, java.util.function.Predicate<String> isReserved) {
        boolean isAllCapitals = name.matches("^[A-Z0-9_ -]+$");
        String lowered = isAllCapitals ? name.toLowerCase(java.util.Locale.ROOT) : name;
        boolean hasLetters = lowered.matches(".*[\\p{L}\\p{N}].*");
        String spelled = hasLetters
                ? AsciiWords.of(lowered.replaceAll("[^\\p{L}\\p{N}]+", "_").replaceAll("^_|_$", ""))
                : spellOut(lowered);
        String sanitized = sanitizeName(spelled);
        String camelized = camelize(sanitized, LOWERCASE_FIRST_LETTER);
        String valid = camelized.matches("^\\d.*") ? "n" + camelized : camelized;
        return isReserved.test(valid) ? valid + "_" : valid;
    }

    private String spellOut(String symbols) {
        return symbols.codePoints()
                .mapToObj(symbol -> specialCharReplacements.getOrDefault(Character.toString(symbol), AsciiWords.numbered(symbol)))
                .collect(Collectors.joining("_"));
    }

    @Override
    public String toOperationId(String operationId) {
        return operationIdNameMapping.containsKey(operationId)
                ? operationIdNameMapping.get(operationId)
                : asMember(operationId, ReservedNames::isMember);
    }

    @Override
    public String sanitizeTag(String tag) {
        return super.sanitizeTag(AsciiWords.of(tag));
    }

    @Override
    public String modelName(String key) {
        return toModelName(key);
    }

    @Override
    public String modelFileName(String key) {
        return toModelFilename(key);
    }

    @Override
    public String className(String name) {
        return modelNameMapping.containsKey(name) ? modelNameMapping.get(name) : asClassName(name);
    }

    @Override
    public String fieldName(String property) {
        return toVarName(property);
    }

    @Override
    public String headerName(String header) {
        return nameMapping.containsKey(header) ? nameMapping.get(header) : asMember(header, ReservedNames::isHeader);
    }

    @Override
    public String enumValueName(String value, boolean isText) {
        return toEnumVarName(value, isText ? "String" : "num");
    }

    @Override
    public String operationName(String operationId) {
        return toOperationId(operationId);
    }

    @Override
    public String parameterName(String name) {
        return toParamName(name);
    }

    @Override
    public String apiName(String tag) {
        return toApiName(sanitizeTag(tag));
    }

    @Override
    public String apiFileName(String tag) {
        return toApiFilename(sanitizeTag(tag));
    }

    @Override
    public boolean isMapped(String key) {
        return modelNameMapping.containsKey(key);
    }

    @Override
    public String mappedType(Schema<?> schema) {
        String type = schema.getTypes() == null
                ? String.valueOf(schema.getType())
                : schema.getTypes().stream().filter(name -> !name.equals("null")).findFirst().orElse("string");
        String format = String.valueOf(schema.getFormat());
        List<String> candidates = List.of(type + "+" + format, format, coreNameOf(type, format));
        return candidates.stream()
                .filter(name -> typeMapping.containsKey(name) && !typeMapping.get(name).equals(defaultTypeMapping.get(name)))
                .findFirst()
                .map(name -> imported(typeMapping.get(name)))
                .orElse(null);
    }

    private static String coreNameOf(String type, String format) {
        Map<String, String> names = Map.of(
                "date-time", "DateTime", "byte", "ByteArray", "uuid", "UUID", "uri", "URI",
                "int32", "integer", "int64", "long", "number", "decimal");
        return names.getOrDefault(format, format.equals("null") ? type : "");
    }

    @Override
    public String mappedSchema(String key) {
        if (schemaMapping.containsKey(key)) {
            return imported(schemaMapping.get(key));
        }
        String mapped = typeMapping.get(key);
        return mapped != null && importMapping.containsKey(mapped) ? imported(mapped) : null;
    }

    private String imported(String type) {
        String location = importMapping.get(type);
        if (location != null) {
            usedImports.add(location);
        }
        return type;
    }
}
