package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.openapitools.codegen.utils.ModelUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class DartHeaders {

    @Getter
    @RequiredArgsConstructor
    public static final class DocumentedHeader {
        private final String name;
        private final String type;
        private final String read;
        private final List<String> doc;
    }

    @RequiredArgsConstructor
    private static final class Found {
        private final String name;
        private final Schemas.Kind kind;
        private final String description;
    }

    private final Map<String, List<Found>> headers;
    private final Schemas schemas;

    DartHeaders(OpenAPI openAPI) {
        this.schemas = new Schemas(openAPI);
        this.headers = Operations.all(openAPI).stream()
                .filter(entry -> entry.getOperation().getResponses() != null)
                .flatMap(entry -> entry.getOperation().getResponses().values().stream())
                .map(response -> ModelUtils.getReferencedApiResponse(openAPI, response))
                .filter(response -> response.getHeaders() != null)
                .flatMap(response -> response.getHeaders().entrySet().stream())
                .map(entry -> foundIn(entry.getKey(), ModelUtils.getReferencedHeader(openAPI, entry.getValue())))
                .collect(Collectors.groupingBy(found -> found.name.toLowerCase(Locale.ROOT), LinkedHashMap::new, Collectors.toList()));
    }

    private Found foundIn(String name, Header header) {
        Schema<?> schema = header.getSchema();
        return new Found(name, schema == null ? Schemas.Kind.STRING : schemas.resolvedKind(schema), header.getDescription());
    }

    List<DocumentedHeader> getters(DartNames names) {
        NameRegistry registry = NameRegistry.ofMembers();
        List<DocumentedHeader> getters = new ArrayList<>();
        headers.forEach((key, found) -> {
            String header = found.get(0).name;
            String name = names.headerName(header);
            registry.claim(name, "header " + header, "--name-mappings " + header + "=otherName");
            String text = "_all[" + DartSource.literal(key) + "]";
            DartType type = typeOf(found.stream().map(one -> one.kind).collect(Collectors.toSet()));
            List<String> notes = new ArrayList<>();
            notes.add("The header `" + header + "`.");
            found.stream().map(one -> one.description).filter(Objects::nonNull).findFirst().ifPresent(notes::add);
            getters.add(new DocumentedHeader(name, type.getSource(), readerOf(type, text), DartSource.paragraphs(notes)));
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
