package org.openapitools.codegen.languages.dartnextgen;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
final class ApiBuilder {

    private final DartCredentials credentials;

    DartApi build(String name, String fileName, List<String> doc, List<DartOperation> operations, Map<DartOperation, String> homes) {
        List<Requirement.Slot> required = new ArrayList<>();
        operations.stream().filter(operation -> operation.getRequirement().isPrivate())
                .flatMap(operation -> operation.getRequirement().getRequired().stream())
                .sorted(Comparator.comparingInt(slot -> slot.getAlternatives().size()))
                .forEach(slot -> {
                    if (required.stream().noneMatch(slot::accepts)) {
                        required.add(slot);
                    }
                });
        List<Requirement.Slot> optional = new ArrayList<>();
        operations.stream().flatMap(operation -> operation.getRequirement().getOptional().stream())
                .filter(slot -> required.stream().noneMatch(slot::accepts))
                .filter(slot -> !optional.contains(slot))
                .forEach(optional::add);
        required.sort(Comparator.comparingInt(credentials::placeOf));
        optional.sort(Comparator.comparingInt(credentials::placeOf));

        boolean hasPrivate = operations.stream().anyMatch(operation -> operation.getRequirement().isPrivate());
        List<DartOperation> open = operations.stream()
                .filter(operation -> !operation.getRequirement().isPrivate()).collect(Collectors.toList());
        List<DartApi.ApiClass> classes = new ArrayList<>();
        String anonymous = hasPrivate && !open.isEmpty() ? "Anonymous" + name : null;
        if (anonymous != null) {
            classes.add(DartApi.ApiClass.builder()
                    .name(anonymous)
                    .doc(doc)
                    .credentials(List.of())
                    .methods(methodsOf(open, List.of(), List.of(), false))
                    .build());
        }
        List<DartOperation> full = anonymous == null ? operations : operations.stream()
                .filter(operation -> !operation.getRequirement().isAnonymous()).collect(Collectors.toList());
        List<DartApi.Held> held = new ArrayList<>();
        required.forEach(slot -> held.add(heldFor(slot, false)));
        optional.forEach(slot -> held.add(heldFor(slot, true)));
        List<DartOperation.Method> methods = new ArrayList<>();
        for (DartOperation operation : full) {
            boolean isOverriding = anonymous != null && !operation.getRequirement().isPrivate();
            methods.addAll(methodsOf(List.of(operation), required, optional, isOverriding));
        }
        classes.add(DartApi.ApiClass.builder().name(name).parent(anonymous).doc(doc).credentials(held).methods(methods).build());

        Set<String> imports = new LinkedHashSet<>();
        operations.stream().map(homes::get).filter(home -> !home.equals(fileName)).forEach(imports::add);
        return DartApi.builder()
                .name(name)
                .fileName(fileName)
                .classes(classes)
                .operations(operations)
                .owned(operations.stream().filter(operation -> homes.get(operation).equals(fileName)).collect(Collectors.toList()))
                .imports(new ArrayList<>(imports))
                .build();
    }

    private DartApi.Held heldFor(Requirement.Slot slot, boolean isOptional) {
        String type = credentials.typeOf(slot);
        return new DartApi.Held(type, StringUtils.uncapitalize(type), isOptional, credentials.exampleOf(slot));
    }

    private List<DartOperation.Method> methodsOf(List<DartOperation> operations, List<Requirement.Slot> required,
                                                 List<Requirement.Slot> optional, boolean isOverriding) {
        List<DartOperation.Method> methods = new ArrayList<>();
        for (DartOperation operation : operations) {
            List<String> sent = new ArrayList<>();
            List<Requirement.Slot> needed = new ArrayList<>(operation.getRequirement().getRequired());
            needed.addAll(operation.getRequirement().getOptional());
            for (Requirement.Slot slot : needed) {
                required.stream().filter(slot::accepts).findFirst().ifPresentOrElse(
                        held -> sent.add("_" + StringUtils.uncapitalize(credentials.typeOf(held))),
                        () -> optional.stream().filter(slot::equals).findFirst()
                                .ifPresent(held -> sent.add("?_" + StringUtils.uncapitalize(credentials.typeOf(held)))));
            }
            Map<String, List<String>> scopes = operation.getRequirement().getScopes();
            String scopeSource = scopes.isEmpty() || sent.isEmpty() ? null : scopes.entrySet().stream()
                    .map(entry -> DartSource.literal(entry.getKey()) + ": ["
                            + entry.getValue().stream().map(DartSource::literal).collect(Collectors.joining(", ")) + "]")
                    .collect(Collectors.joining(", ", "const {", "}"));
            operation.getMethods().forEach(method -> methods.add(method.toBuilder()
                    .credentials(sent).scopes(scopeSource).overriding(isOverriding).build()));
        }
        return methods;
    }
}
