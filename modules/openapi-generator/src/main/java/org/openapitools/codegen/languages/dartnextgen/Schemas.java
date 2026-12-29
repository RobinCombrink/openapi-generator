package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Discriminator;
import io.swagger.v3.oas.models.media.Schema;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.openapitools.codegen.utils.ModelUtils.hasProperties;

@SuppressWarnings({"rawtypes", "unchecked"})
final class Schemas {

    enum Kind {
        ANY, STRING, BOOLEAN, INTEGER, NUMBER, ENUM, OBJECT, MAP, LIST, TUPLE, UNION, VIEWS, COMBINED, ALIAS, RAW;

        boolean hasClass() {
            return this == ENUM || this == OBJECT || this == UNION || this == VIEWS || this == COMBINED;
        }

        boolean isObjectClass() {
            return this == OBJECT || this == COMBINED;
        }
    }

    static final String PREPARED = "x-dart-prepared";
    static final String NAME = "x-dart-name";
    static final String WRAPPER = "x-dart-wrapper";
    static final String WRAPPED_IN = "x-dart-wrapped-in";
    static final String EXTENDS = "x-dart-extends";
    static final String TAG_NAME = "x-dart-tag-name";
    static final String TAGS = "x-dart-tags";
    static final String REQUEST = "x-dart-request";
    static final String PATCHED = "x-dart-patched";
    static final String FILES = "x-dart-files";
    static final String NOTES = "x-dart-notes";
    static final String HOISTED = "x-dart-hoisted";
    static final String NUMBERED = "x-dart-numbered";
    static final String RAW_FORM = "x-dart-raw-form";
    static final String RAW_MEDIA_TYPE = "x-dart-raw-media-type";
    static final String RAW_FORMAT = "x-dart-raw-format";

    private static final String PREFIX = "#/components/schemas/";

    private final OpenAPI openAPI;
    private final Set<Schema<?>> underWay = Collections.newSetFromMap(new IdentityHashMap<>());

    Schemas(OpenAPI openAPI) {
        this.openAPI = openAPI;
    }

    Map<String, Schema> components() {
        return openAPI.getComponents().getSchemas();
    }

    static String keyOf(Schema<?> schema) {
        String ref = schema.get$ref();
        return ref != null && ref.startsWith(PREFIX) ? unescape(ref.substring(PREFIX.length())) : null;
    }

    static String keyOf(String refOrName) {
        return refOrName.startsWith(PREFIX) ? unescape(refOrName.substring(PREFIX.length())) : refOrName;
    }

    static String unescape(String pointer) {
        return java.net.URLDecoder.decode(pointer.replace("+", "%2B"), java.nio.charset.StandardCharsets.UTF_8)
                .replace("~1", "/").replace("~0", "~");
    }

    static Schema<?> referTo(String key) {
        return new Schema<>().$ref(PREFIX + key.replace("~", "~0").replace("/", "~1"));
    }

    Schema<?> target(Schema<?> schema) {
        String key = keyOf(schema);
        Schema<?> target = key == null ? null : components().get(key);
        return target == null || target == schema ? schema : target.get$ref() == null ? target : target(target);
    }

    boolean isMissing(Schema<?> schema) {
        return schema.get$ref() != null && target(schema).get$ref() != null;
    }

    static Set<String> types(Schema<?> schema) {
        Set<String> types = new LinkedHashSet<>();
        if (schema.getTypes() != null) {
            types.addAll(schema.getTypes());
        } else if (schema.getType() != null) {
            types.add(schema.getType());
        }
        types.remove("null");
        if (!types.isEmpty()) {
            return types;
        }
        if (hasObjectKeywords(schema)) {
            return Set.of("object");
        }
        if (schema.getItems() != null || schema.getPrefixItems() != null) {
            return Set.of("array");
        }
        return values(schema).stream().map(Schemas::typeOf).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static boolean hasObjectKeywords(Schema<?> schema) {
        return hasProperties(schema)
                || schema.getAdditionalProperties() != null
                || schema.getPatternProperties() != null
                || schema.getPropertyNames() != null;
    }

    static String typeOf(Object value) {
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof Integer || value instanceof Long || value instanceof java.math.BigInteger) {
            return "integer";
        }
        if (value instanceof Number) {
            return new BigDecimal(value.toString()).stripTrailingZeros().scale() <= 0 ? "integer" : "number";
        }
        if (value instanceof Map) {
            return "object";
        }
        return value instanceof Collection ? "array" : "string";
    }

    static void visit(Schema<?> schema, Consumer<Schema<?>> visitor) {
        if (schema == null) {
            return;
        }
        visitor.accept(schema);
        children(schema).forEach(child -> visit(child, visitor));
    }

    private static List<Schema<?>> children(Schema schema) {
        List<Schema<?>> children = new ArrayList<>();
        addAll(children, schema.getAllOf());
        addAll(children, schema.getOneOf());
        addAll(children, schema.getAnyOf());
        addAll(children, schema.getPrefixItems());
        addAll(children, schema.getProperties() == null ? null : schema.getProperties().values());
        addAll(children, schema.getPatternProperties() == null ? null : schema.getPatternProperties().values());
        if (schema.getItems() != null) {
            children.add(schema.getItems());
        }
        if (schema.getAdditionalProperties() instanceof Schema) {
            children.add((Schema<?>) schema.getAdditionalProperties());
        }
        if (schema.getPropertyNames() != null) {
            children.add(schema.getPropertyNames());
        }
        return children;
    }

    private static void addAll(List<Schema<?>> children, Collection<?> group) {
        if (group != null) {
            group.forEach(child -> children.add((Schema<?>) child));
        }
    }

    static boolean isNullType(Schema<?> schema) {
        if (schema.get$ref() != null) {
            return false;
        }
        Set<String> types = schema.getTypes();
        boolean isOnlyNull = types != null && types.equals(Set.of("null")) || "null".equals(schema.getType());
        boolean listsOnlyNull = schema.getEnum() != null && !schema.getEnum().isEmpty()
                && schema.getEnum().stream().allMatch(Schemas::isNull);
        return isOnlyNull || listsOnlyNull;
    }

    private static boolean isNull(Object value) {
        return value == null || value.getClass().getSimpleName().equals("NullNode");
    }

    boolean isNullable(Schema<?> schema) {
        if (Boolean.TRUE.equals(schema.getNullable())
                || schema.getTypes() != null && schema.getTypes().contains("null")
                || schema.getEnum() != null && schema.getEnum().stream().anyMatch(Schemas::isNull)) {
            return true;
        }
        if (schema.get$ref() != null) {
            Schema<?> target = target(schema);
            return target.get$ref() == null && isNullable(target);
        }
        if (choices(schema).stream().anyMatch(member -> isNullType(member) || isNullable(member))) {
            return true;
        }
        List<Schema<?>> parts = parts(schema);
        return !parts.isEmpty() && parts.stream().allMatch(this::isNullable);
    }

    static List<Schema<?>> choices(Schema<?> schema) {
        List<Schema> choices = schema.getOneOf() != null && !schema.getOneOf().isEmpty() ? schema.getOneOf() : schema.getAnyOf();
        return choices == null ? List.of() : (List) choices;
    }

    static List<Object> values(Schema<?> schema) {
        if (schema.getConst() != null) {
            return List.of(schema.getConst());
        }
        return schema.getEnum() == null
                ? List.of()
                : schema.getEnum().stream().filter(value -> !isNull(value)).distinct().collect(Collectors.toList());
    }

    static <T> List<T> besideValues(Schema<?> schema, List<T> stated) {
        List<?> listed = schema.getEnum();
        if (listed == null || listed.size() != stated.size()) {
            return stated;
        }
        Set<Object> seen = new LinkedHashSet<>();
        List<T> kept = new ArrayList<>();
        for (int index = 0; index < listed.size(); index++) {
            if (!isNull(listed.get(index)) && seen.add(listed.get(index))) {
                kept.add(stated.get(index));
            }
        }
        return kept;
    }

    Object assumedValue(Schema<?> schema) {
        return schema.getDefault() == null ? resolved(schema).getDefault() : schema.getDefault();
    }

    List<Schema<?>> members(Schema<?> schema) {
        Set<String> named = new LinkedHashSet<>();
        List<Schema<?>> choices = choices(schema).stream()
                .filter(member -> !isNullType(member))
                .filter(member -> member.get$ref() == null || named.add(member.get$ref()))
                .collect(Collectors.toList());
        if (!choices.isEmpty()) {
            return choices;
        }
        return types(schema).stream().map(type -> ofType(schema, type)).collect(Collectors.toList());
    }

    private static Schema<?> ofType(Schema<?> schema, String type) {
        Schema<?> single = new io.swagger.v3.oas.models.media.JsonSchema();
        single.setTypes(new LinkedHashSet<>(Set.of(type)));
        switch (type) {
            case "object":
                single.setProperties((Map) schema.getProperties());
                single.setRequired(schema.getRequired());
                single.setAdditionalProperties(schema.getAdditionalProperties());
                break;
            case "array":
                single.setItems((Schema) itemsOf(schema));
                break;
            default:
                single.setFormat(schema.getFormat());
                List values = values(schema).stream()
                        .filter(value -> typeOf(value).equals(type))
                        .collect(Collectors.toList());
                if (!values.isEmpty()) {
                    ((Schema) single).setEnum(values);
                }
        }
        return single;
    }

    static List<Schema<?>> parts(Schema<?> schema) {
        return schema.getAllOf() == null ? List.of() : (List) schema.getAllOf();
    }

    static boolean saysNothing(Schema<?> schema) {
        return schema.get$ref() == null
                && types(schema).isEmpty()
                && choices(schema).isEmpty()
                && parts(schema).isEmpty()
                && schema.getRequired() == null
                && schema.get$dynamicRef() == null
                && schema.getDiscriminator() == null
                && schema.getBooleanSchemaValue() == null;
    }

    static boolean onlyRequires(Schema<?> schema) {
        return schema.get$ref() == null
                && schema.getRequired() != null
                && !hasProperties(schema)
                && choices(schema).isEmpty()
                && parts(schema).isEmpty()
                && schema.getAdditionalProperties() == null
                && schema.getType() == null
                && (schema.getTypes() == null || schema.getTypes().equals(Set.of("object")));
    }

    static boolean isRuleAboutFields(Schema<?> schema) {
        List<Schema<?>> choices = choices(schema);
        return !choices.isEmpty() && choices.stream().allMatch(Schemas::onlyRequires);
    }

    Kind kind(Schema<?> schema) {
        if (schema.get$ref() != null) {
            Schema<?> target = target(schema);
            return target.get$ref() == null ? kind(target) : Kind.RAW;
        }
        if (schema.get$dynamicRef() != null) {
            return Kind.RAW;
        }
        if (!underWay.add(schema)) {
            return Kind.RAW;
        }
        try {
            return kindOfContent(schema);
        } finally {
            underWay.remove(schema);
        }
    }

    private Kind kindOfContent(Schema<?> schema) {
        if (!parts(schema).isEmpty()) {
            Kind choice = choices(schema).isEmpty() || isRuleAboutFields(schema) ? null : kindOfChoice(schema);
            return choice == Kind.UNION || choice == Kind.VIEWS ? choice : kindOfAllOf(schema);
        }
        if (!choices(schema).isEmpty() && !isRuleAboutFields(schema)) {
            return kindOfChoice(schema);
        }
        Set<String> types = types(schema);
        if (types.size() > 1) {
            return types.equals(Set.of("integer", "number")) ? Kind.NUMBER : Kind.UNION;
        }
        if (types.isEmpty()) {
            return isRuleAboutFields(schema) || schema.getRequired() != null ? Kind.MAP : Kind.ANY;
        }
        return kindOfType(schema, types.iterator().next());
    }

    private Kind kindOfType(Schema<?> schema, String type) {
        List<Object> values = values(schema);
        boolean isListed = !values.isEmpty() && schema.getConst() == null;
        switch (type) {
            case "object":
                return hasProperties(schema) ? Kind.OBJECT : Kind.MAP;
            case "array":
                return schema.getPrefixItems() != null && !schema.getPrefixItems().isEmpty() && !hasItemSchema(schema)
                        ? Kind.TUPLE
                        : Kind.LIST;
            case "boolean":
                return Kind.BOOLEAN;
            case "integer":
                return isListed ? Kind.ENUM : Kind.INTEGER;
            case "number":
                return isListed ? Kind.ENUM : Kind.NUMBER;
            case "string":
                return isListed ? Kind.ENUM : Kind.STRING;
            default:
                return Kind.RAW;
        }
    }

    static Schema<?> itemsOf(Schema<?> schema) {
        boolean isEachOther = schema.getPrefixItems() != null && !schema.getPrefixItems().isEmpty();
        return isEachOther ? null : schema.getItems();
    }

    static boolean hasItemSchema(Schema<?> schema) {
        return schema.getItems() != null && schema.getItems().getBooleanSchemaValue() == null && !saysNothing(schema.getItems());
    }

    private Kind kindOfAllOf(Schema<?> schema) {
        List<Schema<?>> parts = meaningfulParts(schema);
        if (parts.isEmpty()) {
            return hasProperties(schema) ? Kind.OBJECT : Kind.ANY;
        }
        if (parts.size() == 1 && !hasProperties(schema) && schema.getRequired() == null && choices(schema).isEmpty()) {
            return isKindOfFamily(schema, parts.get(0)) ? Kind.COMBINED : Kind.ALIAS;
        }
        List<Kind> kinds = parts.stream().map(this::resolvedKind).collect(Collectors.toList());
        if (kinds.stream().allMatch(kind -> kind.isObjectClass() || kind == Kind.MAP || kind == Kind.ANY)) {
            return kinds.stream().anyMatch(Kind::isObjectClass) || hasProperties(schema) ? Kind.COMBINED : Kind.MAP;
        }
        boolean isOneScalar = kinds.stream().filter(kind -> kind != Kind.ANY).distinct().count() == 1
                && kinds.stream().noneMatch(kind -> kind == Kind.UNION || kind == Kind.VIEWS);
        return isOneScalar ? Kind.ALIAS : Kind.RAW;
    }

    private boolean isKindOfFamily(Schema<?> schema, Schema<?> part) {
        String parent = keyOf(part);
        return parent != null
                && isInFamily(parent)
                && components().values().stream().anyMatch(component -> component == schema);
    }

    List<Schema<?>> meaningfulParts(Schema<?> schema) {
        return parts(schema).stream().filter(part -> !saysNothing(part)).collect(Collectors.toList());
    }

    Schema<?> aliased(Schema<?> schema) {
        List<Schema<?>> parts = meaningfulParts(schema);
        if (!parts.isEmpty()) {
            return parts.stream().filter(part -> resolvedKind(part) != Kind.ANY).findFirst().orElse(parts.get(0));
        }
        return members(schema).get(0);
    }

    Kind resolvedKind(Schema<?> schema) {
        return kind(resolved(schema));
    }

    Schema<?> resolved(Schema<?> schema) {
        Schema<?> target = target(schema);
        for (int depth = 0; depth < 50 && target.get$ref() == null && kind(target) == Kind.ALIAS; depth++) {
            target = target(aliased(target));
        }
        return target;
    }

    private Kind kindOfChoice(Schema<?> schema) {
        List<Schema<?>> members = members(schema);
        boolean isAnyOf = schema.getOneOf() == null || schema.getOneOf().isEmpty();
        if (members.isEmpty()) {
            return Kind.ANY;
        }
        if (members.size() == 1 && !hasProperties(schema)) {
            return Kind.ALIAS;
        }
        List<Schema<?>> resolved = members.stream().map(this::resolved).collect(Collectors.toList());
        if (resolved.stream().anyMatch(member -> kind(member) == Kind.ANY || kind(member) == Kind.RAW)) {
            return Kind.ANY;
        }
        if (!isAnyOf) {
            return Kind.UNION;
        }
        if (resolved.stream().allMatch(member -> types(member).equals(Set.of("string")) && choices(member).isEmpty())) {
            return resolved.stream().noneMatch(member -> values(member).isEmpty()) ? Kind.ENUM : Kind.STRING;
        }
        if (resolved.stream().map(this::kind).allMatch(kind -> kind == Kind.INTEGER || kind == Kind.NUMBER)) {
            return Kind.NUMBER;
        }
        return new Selection(this, schema).isOverlapping() ? Kind.VIEWS : Kind.UNION;
    }

    boolean isOnlyForObjects(Schema<?> schema) {
        return isOnlyForObjects(schema, 0);
    }

    private boolean isOnlyForObjects(Schema<?> schema, int depth) {
        Schema<?> target = target(schema);
        Set<String> types = new LinkedHashSet<>();
        if (target.getTypes() != null) {
            types.addAll(target.getTypes());
        } else if (target.getType() != null) {
            types.add(target.getType());
        }
        types.remove("null");
        return types.equals(Set.of("object"))
                || depth < 50 && parts(target).stream().anyMatch(part -> isOnlyForObjects(part, depth + 1));
    }

    List<Object> listedValues(Schema<?> schema) {
        return choices(schema).isEmpty()
                ? values(schema)
                : members(schema).stream()
                .flatMap(member -> listedValues(resolved(member)).stream())
                .distinct()
                .collect(Collectors.toList());
    }

    Object fixedValue(Schema<?> schema) {
        Schema<?> resolved = resolved(schema);
        List<Object> values = values(resolved);
        return resolved.get$ref() == null && values.size() == 1 && !isNullable(schema)
                && !(values.get(0) instanceof Map) && !(values.get(0) instanceof Collection)
                ? values.get(0)
                : null;
    }

    Map<String, Schema<?>> properties(Schema<?> schema) {
        return properties(schema, new LinkedHashSet<>());
    }

    private Map<String, Schema<?>> properties(Schema<?> schema, Set<Schema<?>> seen) {
        Schema<?> target = resolved(schema);
        Map<String, Schema<?>> properties = new LinkedHashMap<>();
        if (seen.stream().anyMatch(earlier -> earlier == target)) {
            return properties;
        }
        Set<Schema<?>> path = new LinkedHashSet<>(seen);
        path.add(target);
        parts(target).forEach(part -> properties(part, path).forEach((name, property) -> declare(properties, name, property)));
        ownProperties(target).forEach((name, property) -> declare(properties, name, property));
        return properties;
    }

    static void declare(Map<String, Schema<?>> properties, String name, Schema<?> schema) {
        boolean isRestated = properties.containsKey(name) && saysNothing(schema);
        properties.put(name, isRestated ? annotated(properties.get(name), schema) : schema);
    }

    private static Schema<?> annotated(Schema<?> known, Schema restated) {
        Schema annotated = SchemaCopy.of(known);
        annotated.setDescription(restated.getDescription() == null ? known.getDescription() : restated.getDescription());
        annotated.setDefault(restated.getDefault() == null ? known.getDefault() : restated.getDefault());
        annotated.setDeprecated(either(known, restated, Schema::getDeprecated));
        annotated.setReadOnly(either(known, restated, Schema::getReadOnly));
        annotated.setWriteOnly(either(known, restated, Schema::getWriteOnly));
        return annotated;
    }

    static Boolean either(Schema<?> one, Schema<?> other, Function<Schema<?>, Boolean> mark) {
        return Boolean.TRUE.equals(mark.apply(one)) || Boolean.TRUE.equals(mark.apply(other)) ? true : null;
    }

    static Map<String, Schema<?>> ownProperties(Schema<?> schema) {
        return hasProperties(schema) ? (Map) schema.getProperties() : Map.of();
    }

    Set<String> required(Schema<?> schema) {
        return required(schema, new ArrayList<>());
    }

    private Set<String> required(Schema<?> schema, List<Schema<?>> seen) {
        Schema<?> target = resolved(schema);
        Set<String> required = new LinkedHashSet<>();
        if (seen.stream().anyMatch(earlier -> earlier == target)) {
            return required;
        }
        List<Schema<?>> path = new ArrayList<>(seen);
        path.add(target);
        parts(target).forEach(part -> required.addAll(required(part, path)));
        if (target.getRequired() != null) {
            required.addAll(target.getRequired());
        }
        return required;
    }

    Object additional(Schema<?> schema) {
        Schema<?> target = resolved(schema);
        Object inherited = parts(target).stream()
                .filter(part -> keyOf(part) != null && isInFamily(keyOf(part)))
                .map(this::additional)
                .filter(additional -> additional != null && !isFalse(additional))
                .findFirst()
                .orElse(null);
        if (inherited != null) {
            return inherited;
        }
        if (target.getAdditionalProperties() != null) {
            return target.getAdditionalProperties();
        }
        return parts(target).stream()
                .map(this::additional)
                .filter(Objects::nonNull)
                .filter(additional -> !isFalse(additional))
                .findFirst()
                .orElse(null);
    }

    static boolean isFalse(Object additional) {
        return Boolean.FALSE.equals(additional)
                || additional instanceof Schema && Boolean.FALSE.equals(((Schema<?>) additional).getBooleanSchemaValue());
    }

    static boolean isTrue(Object additional) {
        return Boolean.TRUE.equals(additional)
                || additional instanceof Schema && Boolean.TRUE.equals(((Schema<?>) additional).getBooleanSchemaValue());
    }

    boolean isFamilyParent(String key) {
        Schema<?> schema = components().get(key);
        return schema != null
                && schema.getDiscriminator() != null
                && schema.getDiscriminator().getPropertyName() != null
                && choices(schema).isEmpty()
                && kind(schema).isObjectClass()
                && components().values().stream().anyMatch(other -> hasPart(other, key));
    }

    String familyParentOf(String key) {
        return familyParentOf(key, 0);
    }

    private String familyParentOf(String key, int depth) {
        Schema<?> schema = components().get(key);
        if (schema == null || depth > 50) {
            return null;
        }
        return parts(schema).stream()
                .map(Schemas::keyOf)
                .filter(part -> part != null && !part.equals(key))
                .filter(part -> isFamilyParent(part) || familyParentOf(part, depth + 1) != null)
                .findFirst()
                .orElse(null);
    }

    boolean isInFamily(String key) {
        return isFamilyParent(key) || familyParentOf(key) != null;
    }

    static boolean hasPart(Schema<?> schema, String key) {
        return parts(schema).stream().anyMatch(part -> key.equals(keyOf(part)));
    }

    static Map<String, String> mapping(Schema<?> schema) {
        Discriminator discriminator = schema.getDiscriminator();
        return discriminator == null || discriminator.getMapping() == null ? Map.of() : discriminator.getMapping();
    }

    static void extend(Schema<?> schema, String name, Object value) {
        if (schema.getExtensions() == null) {
            schema.setExtensions(new LinkedHashMap<>());
        }
        schema.getExtensions().put(name, value);
    }

    String classKey(Schema<?> schema) {
        Schema<?> current = schema;
        for (int depth = 0; depth < 50; depth++) {
            String key = keyOf(current);
            if (key == null && kind(current) != Kind.ALIAS) {
                return null;
            }
            if (key == null) {
                current = aliased(current);
                continue;
            }
            Schema<?> target = components().get(key);
            if (target == null) {
                return null;
            }
            if (target.get$ref() == null && kind(target).hasClass()) {
                return key;
            }
            current = target;
        }
        return null;
    }

    static <T> T extension(Schema<?> schema, String name) {
        return schema.getExtensions() == null ? null : (T) schema.getExtensions().get(name);
    }
}
