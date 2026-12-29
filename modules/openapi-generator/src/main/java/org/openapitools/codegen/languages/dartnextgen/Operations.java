package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

final class Operations {

    private Operations() {
    }

    @Getter
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    static final class Entry {
        private final String path;
        private final String method;
        private final Operation operation;
        private final PathItem pathItem;
    }

    static List<Entry> all(OpenAPI openAPI) {
        List<Entry> entries = new ArrayList<>();
        if (openAPI.getPaths() != null) {
            openAPI.getPaths().forEach((path, item) -> entries.addAll(of(path, item)));
        }
        return entries;
    }

    static List<Entry> of(String path, PathItem item) {
        List<Entry> entries = new ArrayList<>();
        item.readOperationsMap().forEach((method, operation) ->
                entries.add(new Entry(path, method.name(), operation, item)));
        return entries;
    }
}
