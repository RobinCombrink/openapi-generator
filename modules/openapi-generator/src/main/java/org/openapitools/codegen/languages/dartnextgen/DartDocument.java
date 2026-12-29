package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.tags.Tag;
import lombok.Getter;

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
        examples.describeAll();
        this.credentials = new DartCredentials(openAPI, names::className, rawParts);
        this.servers = new DartServers(openAPI.getServers(), names);
        this.headers = new DartHeaders(openAPI).getters(names);
        OperationBuilder builder = new OperationBuilder(openAPI, models, names, rawParts, credentials, examples);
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
        this.apis = new ArrayList<>(files.values());
        claimNames();
    }

    private static boolean isInternal(Operation operation) {
        return operation.getExtensions() != null && Boolean.TRUE.equals(operation.getExtensions().get("x-internal"));
    }

    private Map<String, String> givenNames() {
        Map<String, String> given = new LinkedHashMap<>();
        schemas.components().forEach((key, component) -> {
            String name = Schemas.extension(component, Schemas.NAME);
            if (name != null) {
                given.put(key, name);
            }
            Directions.visit(component, inner -> {
                String wrapper = Schemas.extension(inner, Schemas.WRAPPER);
                String wrapperName = Schemas.extension(inner, Schemas.NAME);
                if (wrapper != null && wrapperName != null) {
                    given.put(wrapper, wrapperName);
                }
            });
        });
        return given;
    }

    private void claimNames() {
        NameRegistry registry = new NameRegistry();
        modelsByKey.forEach((key, model) -> {
            claimModel(registry, model.getName(), key, model.isNumbered());
            if (model.getWrappers() != null) {
                model.getWrappers().forEach(wrapper -> claimModel(registry, wrapper.getName(), wrapper.getKey(), wrapper.isNumbered()));
            }
            if (model.getUnknownMember() != null) {
                claimModel(registry, model.getUnknownMember(), key + "_unknown", false);
            }
            if (model.isLimited()) {
                registry.claim(model.getName() + "Limits", "the limits of " + key, "--model-name-mappings " + key + "=OtherName");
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
                registry.claim(outcome.getOutcomeName(), "an answer of " + operation.getId(), "--operation-id-name-mappings");
                outcome.getAnswers().forEach(answer ->
                        registry.claim(answer.getName(), "status " + answer.getStatus() + " of " + operation.getId(), "--operation-id-name-mappings"));
            });
            if (operation.isLimited()) {
                registry.claim(operation.getLimitsName(), "the limits of " + operation.getId(), "--operation-id-name-mappings");
            }
        });
    }

    private void claimModel(NameRegistry registry, String name, String key, boolean isNumbered) {
        registry.claim(name, "schema " + key, "--model-name-mappings " + key + "=OtherName");
        if (isNumbered && !names.isMapped(key)) {
            numbered.put(key, name);
        }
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
        NameRegistry registry = new NameRegistry();
        grouped.stream().flatMap(operation -> operation.getMethods().stream()).forEach(method ->
                registry.claim(method.getName(), method.getHttpMethod() + " " + method.getPath(), "--operation-id-name-mappings"));
        DartApi api = new ApiBuilder(credentials).build(name, fileName, ModelBuilder.paragraphs(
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
        lines.addAll(ModelBuilder.paragraphs(notes));
        return lines;
    }

}
