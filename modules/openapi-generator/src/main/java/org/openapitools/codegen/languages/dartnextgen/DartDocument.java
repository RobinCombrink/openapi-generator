package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.tags.Tag;
import lombok.Getter;
import org.openapitools.codegen.CodegenConstants;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class DartDocument {

    @Getter
    public static final class ApiFile {
        private final String name;
        private final String fileName;

        private ApiFile(String name, String fileName) {
            this.name = name;
            this.fileName = fileName;
        }
    }

    private final OpenAPI openAPI;
    private final Schemas schemas;
    private final DartNames names;
    private final Map<String, DartModel> modelsByKey;
    private final Map<Operation, DartOperation> operations = new IdentityHashMap<>();
    private final Map<DartOperation, String> homes = new IdentityHashMap<>();
    private final Map<String, String> numbered = new LinkedHashMap<>();
    private final RawParts rawParts = new RawParts();
    @Getter
    private final Set<String> unsentHeaders;
    @Getter
    private final DartCredentials credentials;
    @Getter
    private final DartServers servers;
    @Getter
    private final List<DartHeaders.DocumentedHeader> headers;
    @Getter
    private final List<ApiFile> apis;
    @Getter
    private final Set<String> imports;
    @Getter
    private final List<DartApi> dartApis = new ArrayList<>();

    public static void prepare(OpenAPI openAPI, boolean treatsAnyOfAsOneOf) {
        new Preparation(openAPI, treatsAnyOfAsOneOf).run();
        Schemas schemas = new Schemas(openAPI);
        new TagValues(schemas).assign();
        new Directions(openAPI, schemas).split();
        Received.describeBodies(openAPI, schemas);
    }

    public DartDocument(OpenAPI openAPI, DartNames names, DartOptions options, Set<String> imports) {
        this.openAPI = openAPI;
        this.schemas = new Schemas(openAPI);
        this.names = names;
        this.imports = imports;
        names.useGivenNames(givenNames());
        ModelBuilder models = new ModelBuilder(schemas, names, options, rawParts);
        this.modelsByKey = models.buildAll();
        Examples examples = new Examples(modelsByKey.values());
        modelsByKey.replaceAll((key, model) -> examples.withExample(model));
        this.credentials = new DartCredentials(openAPI, names::className, rawParts);
        this.servers = new DartServers(openAPI.getServers(), names);
        this.headers = new DartHeaders(openAPI).getters(names);
        OperationBuilder builder = new OperationBuilder(openAPI, models, names, options, rawParts, credentials, examples);
        Map<String, ApiFile> files = new LinkedHashMap<>();
        for (Operations.Entry entry : Operations.all(openAPI)) {
            if (isInternal(entry.getOperation())) {
                continue;
            }
            DartOperation operation = builder.build(entry);
            operations.put(entry.getOperation(), operation);
            homes.put(operation, names.apiFileName(operation.getTags().get(0)));
            operation.getTags().forEach(tag ->
                    files.putIfAbsent(names.apiFileName(tag), new ApiFile(names.apiName(tag), names.apiFileName(tag))));
        }
        this.unsentHeaders = builder.getUnsentHeaders();
        this.apis = new ArrayList<>(files.values());
        claimNames();
    }

    private static boolean isInternal(Operation operation) {
        return operation.getExtensions() != null && Boolean.TRUE.equals(operation.getExtensions().get(CodegenConstants.X_INTERNAL));
    }

    private Map<String, String> givenNames() {
        Map<String, String> given = new LinkedHashMap<>();
        schemas.components().forEach((key, component) -> {
            String name = Schemas.extension(component, Schemas.NAME);
            if (name != null) {
                given.put(key, name);
            }
            Schemas.visit(component, inner -> {
                String wrapper = Schemas.extension(inner, Schemas.WRAPPER);
                String wrapperName = Schemas.extension(inner, Schemas.NAME);
                if (wrapper != null && wrapperName != null) {
                    given.put(wrapper, wrapperName);
                }
            });
        });
        Set<String> derivedKeys = new LinkedHashSet<>(given.keySet());
        schemas.components().forEach((key, component) -> {
            if (Schemas.extension(component, Schemas.HOISTED) != null) {
                derivedKeys.add(key);
            }
        });
        Map<String, String> renamed = new LinkedHashMap<>(given);
        derivedKeys.forEach(key -> renamed.put(key, afterMappedParent(key, given)));
        return renamed;
    }

    private String afterMappedParent(String key, Map<String, String> given) {
        String name = given.getOrDefault(key, key);
        for (int end = key.lastIndexOf('_'); end > 0; end = key.lastIndexOf('_', end - 1)) {
            String parent = key.substring(0, end);
            String parentName = given.getOrDefault(parent, parent);
            if (names.isMapped(parent) && name.startsWith(parentName + "_")) {
                return names.modelName(parent) + name.substring(parentName.length());
            }
        }
        return name;
    }

    private void claimNames() {
        NameRegistry registry = NameRegistry.ofFiles();
        modelsByKey.forEach((key, model) -> {
            boolean isFree = claimModel(registry, model.getName(), key, model.isNumbered());
            if (model instanceof DartUnion) {
                claimMembers(registry, (DartUnion) model);
            }
            if (isFree && model.isLimited()) {
                registry.claim(model.getLimitsName(), "the limits of " + key, "--model-name-mappings " + key + "=OtherName");
            }
        });
        apis.forEach(api -> {
            registry.claim(api.getName(), "tag of " + api.getName(), "--api-name-suffix");
            registry.claim("Anonymous" + api.getName(), "tag of " + api.getName(), "--api-name-suffix");
        });
        String mapping = "--model-name-mappings";
        credentials.getSchemes().forEach(scheme -> registry.claim(scheme.getName(), "security scheme " + scheme.getKey(),
                mapping + " " + scheme.getKey() + "=OtherName"));
        operations.values().stream().distinct().forEach(operation -> {
            List<DartOperation.Outcome> outcomes = new ArrayList<>(operation.getSuccesses());
            if (operation.getFailures() != null) {
                outcomes.add(operation.getFailures());
            }
            outcomes.forEach(outcome -> {
                registry.claim(outcome.getOutcomeName(), "an answer of " + operation.getId(), mappingOf(operation));
                outcome.getAnswers().forEach(answer ->
                        registry.claim(answer.getName(), "status " + answer.getStatus() + " of " + operation.getId(), mappingOf(operation)));
            });
            if (operation.isLimited()) {
                registry.claim(operation.getLimitsName(), "the limits of " + operation.getId(), mappingOf(operation));
            }
        });
        registry.refuseClashes();
    }

    private void claimMembers(NameRegistry registry, DartUnion union) {
        union.getWrappers().forEach(wrapper -> claimModel(registry, wrapper.getName(), wrapper.getKey(), wrapper.isNumbered()));
        if (union.getUnknownMember() != null) {
            claimModel(registry, union.getUnknownMember(), union.getKey() + "_unknown", false);
        }
    }

    private static String mappingOf(DartOperation operation) {
        return "--operation-id-name-mappings " + operation.getKey() + "=otherName";
    }

    private boolean claimModel(NameRegistry registry, String name, String key, boolean isNumbered) {
        boolean isFree = registry.claim(name, "schema " + key, "--model-name-mappings " + key + "=OtherName");
        if (isNumbered && !names.isMapped(key)) {
            numbered.put(key, name);
        }
        return isFree;
    }

    public String getInfoDescription() {
        return openAPI.getInfo() == null ? null : openAPI.getInfo().getDescription();
    }

    public String getExampleAddress() {
        return servers.isListed()
                ? "Server." + servers.getAddresses().get(0).getName() + ".uri"
                : "Uri.parse('https://api.example.com')";
    }

    public DartApi getReadmeApi() {
        return dartApis.stream().filter(api -> api.getFirstMethod() != null).findFirst().orElse(null);
    }

    public Map<String, String> getNumberedKeys() {
        return numbered;
    }

    public Set<String> getLeftOut() {
        return PreparationOutcome.of(openAPI).map(PreparationOutcome::leftOutOrThrow).orElse(Set.of());
    }

    public boolean hasModels() {
        return !modelsByKey.isEmpty();
    }

    public List<String> getRawParts() {
        return rawParts.getAll();
    }

    public DartModel modelFor(String key) {
        return modelsByKey.get(key);
    }

    public Set<String> getModelKeys() {
        return modelsByKey.keySet();
    }

    public List<DartModel> getModels() {
        return new ArrayList<>(modelsByKey.values());
    }

    public DartOperation operationFor(Operation operation) {
        return operations.get(operation);
    }

    public DartApi apiFor(String name, String fileName, List<DartOperation> grouped) {
        String description = openAPI.getTags() == null ? null : openAPI.getTags().stream()
                .filter(tag -> tag.getName() != null && names.apiFileName(tag.getName()).equals(fileName))
                .map(Tag::getDescription)
                .filter(text -> text != null)
                .findFirst()
                .orElse(null);
        NameRegistry registry = NameRegistry.ofMembers();
        grouped.forEach(operation -> operation.getMethods().forEach(method -> registry.claim(
                method.getName(),
                method.getShownMethod() + " " + method.getShownPath(),
                mappingOf(operation))));
        registry.refuseClashes();
        DartApi api = new ApiBuilder(credentials).build(name, fileName, DartSource.paragraphs(
                java.util.Collections.singletonList(description)), grouped, homes);
        dartApis.add(api);
        return api;
    }

    public List<String> getDocumentAddresses() {
        Set<String> addresses = new LinkedHashSet<>(servers.getDocumentAddresses());
        return addresses.stream().map(DartSource::literal).collect(Collectors.toList());
    }

    public List<String> getClientDoc() {
        List<String> notes = new ArrayList<>();
        if (servers.isListed()) {
            notes.add("The addresses the document lists are in `Server`.");
        }
        servers.getRelative().stream()
                .filter(address -> address != null && !address.equals("/"))
                .forEach(address -> notes.add("The document gives the address `" + address + "`, relative to where the document is."));
        if (notes.isEmpty()) {
            notes.add("The document gives no address.");
        }
        List<String> lines = new ArrayList<>(List.of("///"));
        lines.addAll(DartSource.paragraphs(notes));
        return lines;
    }

}
