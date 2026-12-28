package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.media.Schema;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

final class Selection {

    private final Schemas schemas;
    private final Schema<?> union;
    private final List<Schema<?>> members;
    private final List<Schema<?>> objects;
    private final String tag;
    private final Map<Schema<?>, List<Object>> tagValues = new IdentityHashMap<>();

    Selection(Schemas schemas, Schema<?> union) {
        this.schemas = schemas;
        this.union = union;
        this.members = schemas.members(union);
        this.objects = members.stream()
                .filter(member -> jsonTypes(member).contains("object"))
                .collect(Collectors.toList());
        this.tag = findTag();
    }

    List<Schema<?>> getMembers() {
        return members;
    }

    List<Schema<?>> getObjects() {
        return objects;
    }

    String getTag() {
        return tag;
    }

    boolean isDeclared() {
        return union.getDiscriminator() != null && union.getDiscriminator().getPropertyName() != null
                && union.getDiscriminator().getPropertyName().equals(tag);
    }

    List<Object> valuesOf(Schema<?> member) {
        return tagValues.getOrDefault(member, List.of());
    }

    List<Object> acceptedValuesOf(Schema<?> member) {
        Set<Object> accepted = new LinkedHashSet<>(valuesOf(member));
        if (isDeclared()) {
            String name = tagNameOf(member);
            boolean isTaken = name != null && tagValues.entrySet().stream()
                    .anyMatch(entry -> entry.getKey() != member && entry.getValue().contains(name));
            if (name != null && !isTaken) {
                accepted.add(name);
            }
        }
        return new ArrayList<>(accepted);
    }

    boolean isOverlapping() {
        return objects.size() > 1 && objects.size() == members.size() && tag == null && objects.stream().allMatch(this::isView);
    }

    private boolean isView(Schema<?> member) {
        Schemas.Kind kind = schemas.resolvedKind(member);
        return jsonTypes(member).equals(Set.of("object")) && (kind.hasClass() || kind == Schemas.Kind.MAP);
    }

    Set<String> jsonTypes(Schema<?> member) {
        return jsonTypes(member, 0);
    }

    private Set<String> jsonTypes(Schema<?> member, int depth) {
        Schema<?> resolved = schemas.resolved(member);
        if (depth > 20 || resolved.get$ref() != null) {
            return Set.of("object");
        }
        boolean isObject = !Schemas.parts(resolved).isEmpty() || Schemas.isRuleAboutFields(resolved);
        if (isObject && schemas.kind(resolved) != Schemas.Kind.UNION) {
            return Set.of("object");
        }
        if (!Schemas.choices(resolved).isEmpty()) {
            return schemas.members(resolved).stream()
                    .flatMap(inner -> jsonTypes(inner, depth + 1).stream())
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
        return Schemas.types(resolved).stream()
                .map(type -> type.equals("integer") ? "number" : type)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String findTag() {
        if (objects.size() < 2) {
            return null;
        }
        String declared = union.getDiscriminator() == null ? null : union.getDiscriminator().getPropertyName();
        if (declared != null && readDeclaredValues(declared)) {
            return declared;
        }
        Set<String> candidates = new LinkedHashSet<>(schemas.required(objects.get(0)));
        candidates.addAll(schemas.properties(objects.get(0)).keySet());
        for (String candidate : candidates) {
            Map<Schema<?>, List<Object>> values = new IdentityHashMap<>();
            objects.forEach(member -> values.put(member, fixedValues(member, candidate, 0)));
            List<Object> all = values.values().stream().flatMap(List::stream).collect(Collectors.toList());
            boolean isEachFixed = values.values().stream().noneMatch(List::isEmpty);
            if (isEachFixed && new LinkedHashSet<>(all).size() == all.size()) {
                tagValues.putAll(values);
                return candidate;
            }
        }
        return null;
    }

    private boolean readDeclaredValues(String property) {
        List<Object> listed = objects.stream()
                .flatMap(member -> fixedValues(member, property, 0).stream())
                .collect(Collectors.toList());
        boolean isEachListedOnce = new LinkedHashSet<>(listed).size() == listed.size();
        for (Schema<?> member : objects) {
            String key = Schemas.keyOf(member);
            List<Object> mapped = Schemas.mapping(union).entrySet().stream()
                    .filter(entry -> Schemas.keyOf(entry.getValue()).equals(key))
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            if (mapped.isEmpty() && (isEachListedOnce || tagNameOf(member) == null)) {
                mapped = new ArrayList<>(fixedValues(member, property, 0));
            }
            if (mapped.isEmpty() && tagNameOf(member) != null) {
                mapped = List.of(tagNameOf(member));
            }
            if (mapped.isEmpty()) {
                tagValues.clear();
                return false;
            }
            tagValues.put(member, mapped);
        }
        return true;
    }

    private String tagNameOf(Schema<?> member) {
        String key = Schemas.keyOf(member);
        if (key == null) {
            return null;
        }
        Schema<?> target = schemas.components().get(key);
        String name = target == null ? null : Schemas.extension(target, Schemas.TAG_NAME);
        return name == null ? key : name;
    }

    private List<Object> fixedValues(Schema<?> member, String property, int depth) {
        Schema<?> resolved = schemas.resolved(member);
        if (depth > 20 || Schemas.extension(resolved, Schemas.WRAPPED_IN) != null) {
            return List.of();
        }
        if (Schemas.parts(resolved).isEmpty() && !Schemas.choices(resolved).isEmpty()
                && !Schemas.isRuleAboutFields(resolved)) {
            List<Object> all = new ArrayList<>();
            for (Schema<?> inner : schemas.members(resolved)) {
                List<Object> values = fixedValues(inner, property, depth + 1);
                if (values.isEmpty()) {
                    return List.of();
                }
                all.addAll(values);
            }
            return all;
        }
        Schema<?> schema = schemas.properties(resolved).get(property);
        return schema == null || !schemas.required(resolved).contains(property) || schemas.isNullable(schema)
                ? List.of()
                : scalarValues(schema);
    }

    private List<Object> scalarValues(Schema<?> schema) {
        List<Object> values = schemas.listedValues(schemas.resolved(schema));
        boolean areScalar = values.stream().allMatch(value -> Set.of("string", "integer", "boolean").contains(Schemas.typeOf(value)));
        return areScalar ? values : List.of();
    }

    List<Object> fixedScalars(Schema<?> member) {
        Schema<?> resolved = schemas.resolved(member);
        return jsonTypes(member).equals(Set.of("object")) ? Collections.emptyList() : scalarValues(resolved);
    }
}
