package org.openapitools.codegen.languages.dartnextgen;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
@Setter(AccessLevel.PACKAGE)
public final class DartApi {

    @Getter
    @RequiredArgsConstructor
    public static final class Held {
        private final String type;
        private final String name;
        private final boolean optional;
        private final String example;

        Held(String type, String name) {
            this(type, name, false, null);
        }

        public String getSource() {
            return type + (optional ? "?" : "");
        }
    }

    @Getter
    @Setter(AccessLevel.PACKAGE)
    public static final class ApiClass {
        private String name;
        private String parent;
        private List<String> doc;
        private List<Held> credentials;
        private List<DartOperation.Method> methods;

        public String getExampleArguments() {
            return credentials.stream()
                    .filter(held -> !held.isOptional())
                    .map(held -> ", " + held.getExample())
                    .collect(Collectors.joining());
        }

        public String getParameters() {
            String client = parent == null ? "this._client" : "super._client";
            Stream<String> required = credentials.stream().filter(held -> !held.isOptional()).map(held -> "this._" + held.getName());
            String optional = credentials.stream()
                    .filter(Held::isOptional)
                    .map(held -> "this._" + held.getName())
                    .collect(Collectors.joining(", "));
            String positional = Stream.concat(Stream.of(client), required).collect(Collectors.joining(", "));
            return optional.isEmpty() ? positional : positional + ", [" + optional + "]";
        }
    }

    private String name;
    private String fileName;
    private List<ApiClass> classes;
    private List<DartOperation> operations;
    private List<DartOperation> owned;
    private List<String> imports;

    public DartOperation.Method getFirstMethod() {
        return getMethods().stream().filter(DartOperation.Method::isExampled).findFirst().orElse(null);
    }

    public ApiClass getFullClass() {
        return classes.get(classes.size() - 1);
    }

    public List<DartOperation.Method> getMethods() {
        return operations.stream().flatMap(operation -> operation.getMethods().stream()).collect(Collectors.toList());
    }
}
