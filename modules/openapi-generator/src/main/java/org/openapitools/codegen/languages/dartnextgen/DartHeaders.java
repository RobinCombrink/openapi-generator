package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.openapitools.codegen.utils.ModelUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class DartHeaders {

    @Getter
    @RequiredArgsConstructor
    public static final class DocumentedHeader {
        private final String name;
        private final String type;
        private final String read;
        private final List<String> doc;
    }

    private static final class Found {
        private final String name;
        private final Set<Schemas.Kind> kinds = new LinkedHashSet<>();
        private String description;

        private Found(String name) {
            this.name = name;
        }
    }

    private final Map<String, Found> headers = new LinkedHashMap<>();
    private final Schemas schemas;
    private final OpenAPI openAPI;

    DartHeaders(OpenAPI openAPI) {
        this.schemas = new Schemas(openAPI);
        this.openAPI = openAPI;
        Operations.all(openAPI).stream()
                .filter(entry -> entry.getOperation().getResponses() != null)
                .flatMap(entry -> entry.getOperation().getResponses().values().stream())
                .map(response -> ModelUtils.getReferencedApiResponse(openAPI, response))
                .forEach(this::collect);
    }

    private void collect(ApiResponse response) {
        if (response.getHeaders() == null) {
            return;
        }
        response.getHeaders().forEach((name, shared) -> {
            Header header = ModelUtils.getReferencedHeader(openAPI, shared);
            Found found = headers.computeIfAbsent(name.toLowerCase(Locale.ROOT), any -> new Found(name));
            Schema<?> schema = header.getSchema();
            found.kinds.add(schema == null ? Schemas.Kind.STRING : schemas.resolvedKind(schema));
            found.description = found.description == null ? header.getDescription() : found.description;
        });
    }

    List<DocumentedHeader> getters(DartNames names) {
        NameRegistry registry = NameRegistry.ofMembers();
        List<DocumentedHeader> getters = new ArrayList<>();
        headers.forEach((key, found) -> {
            String name = names.headerName(found.name);
            registry.claim(name, "header " + found.name, "--name-mappings " + found.name + "=otherName");
            String text = "_all[" + DartSource.literal(key) + "]";
            DartType type = typeOf(found.kinds);
            List<String> notes = new ArrayList<>();
            notes.add("The header `" + found.name + "`.");
            notes.add(found.description);
            getters.add(new DocumentedHeader(name, type.getSource(), readerOf(type, text), ModelBuilder.paragraphs(notes)));
        });
        registry.refuseClashes();
        return getters;
    }

    private static DartType typeOf(Set<Schemas.Kind> kinds) {
        if (kinds.equals(Set.of(Schemas.Kind.INTEGER))) {
            return DartType.INT;
        }
        if (Set.of(Schemas.Kind.INTEGER, Schemas.Kind.NUMBER).containsAll(kinds)) {
            return DartType.NUM;
        }
        return kinds.equals(Set.of(Schemas.Kind.BOOLEAN)) ? DartType.BOOL : DartType.STRING;
    }

    private static String readerOf(DartType type, String text) {
        return type.equals(DartType.STRING) ? text : type.getSource() + ".tryParse(" + text + " ?? '')";
    }

}
