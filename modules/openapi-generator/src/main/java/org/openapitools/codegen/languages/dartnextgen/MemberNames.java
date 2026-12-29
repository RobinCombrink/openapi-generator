package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.media.Schema;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

final class MemberNames {

    @RequiredArgsConstructor
    static final class Name {
        final String key;
        final String given;
    }

    private final Schemas schemas;
    private final Selection selection;
    private final String unionName;
    private final Map<Schema<?>, Name> names = new IdentityHashMap<>();

    MemberNames(Schemas schemas, Schema<?> union, String unionKey, String givenUnionName) {
        this.schemas = schemas;
        this.selection = new Selection(schemas, union);
        this.unionName = givenUnionName == null ? unionKey : givenUnionName;
        String choice = union.getOneOf() != null && !union.getOneOf().isEmpty() ? "_oneOf" : "_anyOf";
        Map<Schema<?>, String> derived = new IdentityHashMap<>();
        selection.getMembers().forEach(member -> derived.put(member, derive(member)));
        Map<String, Integer> uses = new HashMap<>();
        derived.values().stream().filter(name -> name != null).forEach(name -> uses.merge(comparable(name), 1, Integer::sum));
        int number = 0;
        for (Schema<?> member : selection.getMembers()) {
            String name = derived.get(member);
            String given = name != null && uses.get(comparable(name)) == 1 ? name : null;
            String refKey = Schemas.keyOf(member);
            if (refKey != null) {
                names.put(member, new Name(unionKey + "_" + refKey, given == null ? unionName + "_" + refKey : given));
                continue;
            }
            names.put(member, new Name(unionKey + choice + (number == 0 ? "" : "_" + number), given));
            number++;
        }
    }

    Name of(Schema<?> member) {
        return names.get(member);
    }

    private static String comparable(String name) {
        return AsciiWords.of(name).replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
    }

    private String derive(Schema<?> member) {
        String key = Schemas.keyOf(member);
        if (key != null) {
            return unionName + "_" + key;
        }
        if (member.getTitle() != null && !member.getTitle().isBlank()) {
            return member.getTitle();
        }
        List<Object> values = selection.valuesOf(member);
        if (values.size() == 1) {
            return unionName + "_" + words(values.get(0));
        }
        if (!selection.jsonTypes(member).contains("object")) {
            List<Object> fixed = selection.fixedScalars(member);
            return unionName + "_" + (fixed.size() == 1 ? words(fixed.get(0)) : typeName(member));
        }
        return schemas.resolvedKind(member) == Schemas.Kind.MAP ? unionName + "_map" : nameByProperty(member);
    }

    private static String words(Object value) {
        String text = String.valueOf(value);
        return Schemas.typeOf(value).equals("integer") ? "number" + text.replace("-", "Negative") : text;
    }

    private String typeName(Schema<?> member) {
        switch (schemas.resolvedKind(member)) {
            case BOOLEAN:
                return "boolean";
            case INTEGER:
                return "integer";
            case NUMBER:
                return "number";
            case LIST:
            case TUPLE:
                return "list";
            case ENUM:
                return Schemas.types(schemas.resolved(member)).contains("string") ? "string" : "number";
            default:
                return "string";
        }
    }

    private String nameByProperty(Schema<?> member) {
        List<Schema<?>> others = selection.getObjects().stream().filter(other -> other != member).collect(Collectors.toList());
        return schemas.required(member).stream()
                .filter(property -> others.stream().noneMatch(other -> schemas.properties(other).containsKey(property)))
                .findFirst()
                .map(property -> unionName + "_" + property)
                .orElse(null);
    }
}
