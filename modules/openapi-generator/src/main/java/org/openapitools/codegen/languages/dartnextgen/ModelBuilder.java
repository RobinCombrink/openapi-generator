package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.media.Schema;
import org.openapitools.codegen.CodegenConstants;
import org.openapitools.codegen.model.EnumVarMap;
import org.openapitools.codegen.utils.EnumUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@SuppressWarnings({"rawtypes", "unchecked"})
final class ModelBuilder {

    private static final String LARGE_NUMBER_NOTE =
            "Rounded beyond 2^53 where an app is compiled to JavaScript.";

    private static final Map<String, DartType> TYPES_OF_THE_LANGUAGE = Map.of(
            "String", DartType.STRING, "int", DartType.INT, "num", DartType.NUM, "double", DartType.DOUBLE,
            "bool", DartType.BOOL, "DateTime", DartType.DATE_TIME, "Object", DartType.JSON, "Object?", DartType.JSON);

    private final Schemas schemas;
    private final DartNames names;
    private final DartOptions options;
    private final RawParts rawParts;
    private final Limits limits;
    private final UnstatedLimits unstatedLimits;
    private final Map<String, List<DartField>> plainFields = new HashMap<>();
    private final Map<String, List<String>> interfaces = new HashMap<>();
    private final Map<String, Boolean> conversions = new HashMap<>();
    private final Map<String, List<String>> unionsByMember = new HashMap<>();

    ModelBuilder(Schemas schemas, DartNames names, DartOptions options, RawParts rawParts) {
        this.schemas = schemas;
        this.names = names;
        this.options = options;
        this.rawParts = rawParts;
        this.limits = new Limits(schemas);
        this.unstatedLimits = new UnstatedLimits(schemas);
        schemas.components().keySet().stream()
                .filter(key -> kindOf(key) == Schemas.Kind.UNION)
                .forEach(key -> schemas.members(component(key)).stream()
                        .filter(member -> !isWrapped(member))
                        .forEach(member -> unionsByMember.computeIfAbsent(schemas.classKey(member), any -> new ArrayList<>()).add(key)));
    }

    Map<String, DartModel> buildAll() {
        Map<String, DartModel> models = new LinkedHashMap<>();
        for (String key : schemas.components().keySet()) {
            if (names.mappedSchema(key) != null) {
                continue;
            }
            if (hasClass(key)) {
                models.put(key, build(key));
            } else if (isExtensionType(key)) {
                models.put(key, buildExtensionType(key));
            }
        }
        return models;
    }

    private Schema<?> component(String key) {
        return schemas.components().get(key);
    }

    private Schemas.Kind kindOf(String key) {
        Schema<?> schema = component(key);
        return schema == null || schema.get$ref() != null ? Schemas.Kind.ALIAS : schemas.kind(schema);
    }

    boolean hasClass(String key) {
        return kindOf(key).hasClass();
    }

    private static boolean isWrapped(Schema<?> member) {
        return Schemas.extension(member, Schemas.WRAPPER) != null;
    }

    private DartModel build(String key) {
        switch (kindOf(key)) {
            case ENUM:
                return buildEnum(key);
            case UNION:
                return buildUnion(key);
            case VIEWS:
                return buildViews(key);
            default:
                return buildObject(key);
        }
    }

    private <M extends DartModel> M start(String key, M model) {
        Schema<?> schema = component(key);
        List<String> notes = new ArrayList<>();
        notes.add(schema.getDescription());
        notes.addAll(Notes.of(schema));
        notes.addAll(Notes.given(schema));
        model.setKey(key);
        model.setName(names.modelName(key));
        model.setFileName(names.modelFileName(key));
        model.setDoc(DartSource.paragraphs(notes));
        model.setDeprecated(Boolean.TRUE.equals(schema.getDeprecated()));
        model.setNumbered(Boolean.TRUE.equals(Schemas.extension(schema, Schemas.NUMBERED)));
        model.setLimits(List.of());
        return model;
    }

    private boolean isExtensionType(String key) {
        if (!options.isUseExtensionTypes()) {
            return false;
        }
        Schemas.Kind kind = kindOf(key);
        return Set.of(Schemas.Kind.STRING, Schemas.Kind.INTEGER, Schemas.Kind.NUMBER, Schemas.Kind.BOOLEAN).contains(kind)
                && !MediaTypes.isBinary(component(key));
    }

    private DartExtensionType buildExtensionType(String key) {
        DartExtensionType model = start(key, new DartExtensionType());
        model.setValueType(scalarOf(component(key), key, false));
        return model;
    }

    DartType typeOf(Schema<?> schema, String location) {
        return typeOf(schema, location, false);
    }

    private DartType typeOf(Schema<?> schema, String location, boolean isInFileForm) {
        DartType type = nonNullTypeOf(schema, location, isInFileForm);
        return schemas.isNullable(schema) ? DartType.nullable(type) : type;
    }

    private DartType nonNullTypeOf(Schema<?> schema, String location, boolean isInFileForm) {
        String named = nameFor(schema);
        if (named != null) {
            DartType held = heldBy(schema);
            return held == null ? DartType.named(named) : DartType.namedOver(named, held);
        }
        Schema<?> resolved = schemas.resolved(schema);
        switch (schemas.kind(resolved)) {
            case ANY:
                return DartType.JSON;
            case LIST:
                Schema<?> items = Schemas.itemsOf(resolved);
                DartType item = items == null ? DartType.JSON : typeOf(items, location, isInFileForm);
                return Boolean.TRUE.equals(resolved.getUniqueItems()) ? DartType.setOf(item) : DartType.listOf(item);
            case TUPLE:
                return tupleOf(resolved, location);
            case MAP:
                return mapOf(resolved, location);
            case RAW:
                rawParts.add(rawPartOf(location, resolved));
                return DartType.JSON;
            default:
                return scalarOf(resolved, location, isInFileForm);
        }
    }

    static RawPart rawPartOf(String location, Schema<?> schema) {
        RawPart.Form form = RawPart.Form.JSON_AS_IT_STANDS;
        if (schema.get$dynamicRef() != null) {
            return new RawPart(location, form, RawPart.Reason.DYNAMIC_REFERENCE);
        }
        if (schema.get$ref() != null) {
            return new RawPart(location, form, RawPart.Reason.MISSING_SCHEMA, List.of(schema.get$ref()));
        }
        return new RawPart(location, form, Schemas.parts(schema).isEmpty() ? RawPart.Reason.UNKNOWN_TYPE : RawPart.Reason.UNCOMBINABLE_ALL_OF);
    }

    private String nameFor(Schema<?> schema) {
        String key = namedKey(schema);
        if (key == null) {
            return null;
        }
        return names.mappedSchema(key) == null ? names.modelName(key) : names.mappedSchema(key);
    }

    private DartType heldBy(Schema<?> schema) {
        String key = namedKey(schema);
        boolean isHolder = key != null && names.mappedSchema(key) == null && isExtensionType(key);
        return isHolder ? scalarOf(component(key), key, false) : null;
    }

    private String namedKey(Schema<?> schema) {
        Schema<?> current = schema;
        for (int depth = 0; depth < 50; depth++) {
            String key = Schemas.keyOf(current);
            if (key == null && schemas.kind(current) != Schemas.Kind.ALIAS) {
                return null;
            }
            if (key == null) {
                current = schemas.aliased(current);
                continue;
            }
            Schema<?> target = component(key);
            if (names.mappedSchema(key) != null || target != null && (hasClass(key) || isExtensionType(key))) {
                return key;
            }
            if (target == null) {
                return null;
            }
            current = target;
        }
        return null;
    }

    private DartType tupleOf(Schema<?> schema, String location) {
        List<Schema> prefix = (List) schema.getPrefixItems();
        int required = schema.getMinItems() == null ? 0 : Math.min(schema.getMinItems(), prefix.size());
        if (schema.getMinItems() == null) {
            required = prefix.size();
        }
        List<DartType> positions = new ArrayList<>();
        for (int index = 0; index < prefix.size(); index++) {
            positions.add(typeOf(prefix.get(index), location));
        }
        return DartType.tupleOf(positions, required);
    }

    private DartType mapOf(Schema<?> schema, String location) {
        DartType value = additionalType(schema, location);
        Schema<?> keys = schema.getPropertyNames();
        String key = keys == null ? null : schemas.classKey(keys);
        boolean isListed = key != null && kindOf(key) == Schemas.Kind.ENUM && Schemas.types(component(key)).equals(Set.of("string"));
        DartType values = value == null ? DartType.JSON : value;
        return isListed ? DartType.mapOf(DartType.named(names.modelName(key)), values) : DartType.mapOf(values);
    }

    private DartType additionalType(Schema<?> schema, String location) {
        Object additional = schemas.additional(schema);
        Map<String, Schema> patterns = schemas.resolved(schema).getPatternProperties();
        Set<DartType> types = new LinkedHashSet<>();
        if (additional instanceof Schema && !Schemas.isFalse(additional)) {
            types.add(Schemas.isTrue(additional) ? DartType.JSON : typeOf((Schema<?>) additional, location));
        } else if (Schemas.isTrue(additional)) {
            types.add(DartType.JSON);
        }
        if (patterns != null) {
            patterns.values().forEach(pattern -> types.add(typeOf(pattern, location)));
        }
        if (types.isEmpty()) {
            return null;
        }
        return types.size() == 1 ? types.iterator().next() : DartType.JSON;
    }

    private DartType mappedType(Schema<?> schema) {
        String mapped = names.mappedType(schema);
        if (mapped == null) {
            return null;
        }
        boolean isDay = "date".equals(schema.getFormat());
        DartType known = mapped.equals("DateTime") && isDay ? DartType.DATE : TYPES_OF_THE_LANGUAGE.get(mapped);
        return known == null ? DartType.named(mapped) : known;
    }

    private DartType scalarOf(Schema<?> schema, String location, boolean isInFileForm) {
        if (isInFileForm && MediaTypes.isBinary(schema)) {
            return DartType.FILE;
        }
        DartType mapped = mappedType(schema);
        if (mapped != null) {
            return mapped;
        }
        String format = schema.getFormat() == null ? "" : schema.getFormat();
        Set<String> types = Schemas.types(schema);
        if (types.contains("boolean")) {
            return DartType.BOOL;
        }
        if (types.contains("number")) {
            return format.equals("float") || format.equals("double") ? DartType.DOUBLE : DartType.NUM;
        }
        if (types.contains("integer")) {
            return DartType.INT;
        }
        if (Set.of("base64", "base64url").contains(String.valueOf(schema.getContentEncoding())) || format.equals("byte")) {
            return DartType.BYTES;
        }
        switch (format) {
            case "date":
                return DartType.DATE;
            case "date-time":
                return DartType.DATE_TIME;
            default:
                return DartType.STRING;
        }
    }

    private DartEnum buildEnum(String key) {
        Schema<?> schema = component(key);
        List<Map<String, String>> described = describedValues(schema);
        List<Object> listed = described.isEmpty() ? schemas.listedValues(schema) : valuesOf(described, schema);
        boolean isText = listed.stream().anyMatch(value -> !(value instanceof Number));
        List<String> given = described.isEmpty()
                ? Schemas.besideValues(schema, textList(schema, CodegenConstants.X_ENUM_VARNAMES))
                : textsOf(described, EnumVarMap.ENUM_NAME);
        List<String> descriptions = described.isEmpty()
                ? Schemas.besideValues(schema, textList(schema, CodegenConstants.X_ENUM_DESCRIPTIONS))
                : textsOf(described, EnumVarMap.ENUM_DESCRIPTION);
        List<DartModel.Entry> values = new ArrayList<>();
        NameRegistry registry = NameRegistry.ofMembers();
        for (int index = 0; index < listed.size(); index++) {
            String text = DartSource.textOf(listed.get(index));
            boolean isNamed = index < given.size() && !given.get(index).isEmpty();
            String name = isNamed ? names.enumValueName(given.get(index), true) : names.enumValueName(text, isText);
            registry.claim(name, "value " + text + " of " + key, "--enum-name-mappings '" + text + "=otherName'");
            String literal = isText ? DartSource.literal(text) : DartSource.jsonLiteral(listed.get(index));
            List<String> doc = index < descriptions.size() ? DartSource.docLines(descriptions.get(index)) : List.of();
            values.add(new DartModel.Entry(name, literal, doc));
        }
        registry.refuseClashes();
        DartEnum model = start(key, new DartEnum());
        model.setValueType(isText ? DartType.STRING : isWhole(listed) ? DartType.INT : DartType.NUM);
        model.setExpected(listed.stream().map(DartSource::textOf).collect(Collectors.joining(", ", "one of ", "")));
        model.setValues(values);
        if (options.getEnumUnknownDefaultCaseName() != null) {
            String unknown = isText ? options.getEnumUnknownDefaultCaseName() : "11184809";
            model.setUnknownValue(new DartModel.Entry(names.enumValueName(unknown, isText), isText ? DartSource.literal(unknown) : unknown));
        }
        return model;
    }

    private List<Map<String, String>> describedValues(Schema<?> schema) {
        List<Map<String, Object>> stated = options.isUseEnumExtension()
                ? Schemas.extension(schema, EnumUtils.BUNGIE_X_ENUM_VALUES)
                : null;
        if (stated == null) {
            return List.of();
        }
        List<Map<String, String>> described = EnumUtils.getBungieEnumValues(stated);
        boolean isNumbered = described.stream().allMatch(value -> value.get(EnumVarMap.ENUM_VALUE) != null);
        if (!isNumbered) {
            return List.of();
        }
        Set<String> values = valuesOf(described, schema).stream().map(ModelBuilder::comparable).collect(Collectors.toSet());
        return schemas.listedValues(schema).stream().map(ModelBuilder::comparable).allMatch(values::contains) ? described : List.of();
    }

    private static String comparable(Object value) {
        return value instanceof Number
                ? new java.math.BigDecimal(value.toString()).stripTrailingZeros().toPlainString()
                : DartSource.textOf(value);
    }

    private List<Object> valuesOf(List<Map<String, String>> described, Schema<?> schema) {
        boolean isNumber = schemas.listedValues(schema).stream().allMatch(Number.class::isInstance);
        return described.stream()
                .map(value -> value.get(EnumVarMap.ENUM_VALUE))
                .map(value -> isNumber ? (Object) new java.math.BigDecimal(value) : value)
                .collect(Collectors.toList());
    }

    private static List<String> textsOf(List<Map<String, String>> described, String key) {
        return described.stream().map(value -> Objects.toString(value.get(key), "")).collect(Collectors.toList());
    }

    private static boolean isWhole(List<Object> values) {
        return values.stream().allMatch(value -> value instanceof Number
                && DartSource.isInt(new java.math.BigDecimal(value.toString())));
    }

    private static List<String> textList(Schema<?> schema, String extension) {
        Object list = Schemas.extension(schema, extension);
        return list instanceof Collection
                ? ((Collection<?>) list).stream().map(String::valueOf).collect(Collectors.toList())
                : List.of();
    }

    private List<DartField> plainFieldsOf(String key) {
        List<DartField> known = plainFields.get(key);
        if (known != null) {
            return known;
        }
        plainFields.put(key, List.of());
        List<DartField> fields = collectFields(key);
        plainFields.put(key, fields);
        return fields;
    }

    private String parentOf(String key) {
        String union = Schemas.extension(component(key), Schemas.EXTENDS);
        return union == null ? schemas.familyParentOf(key) : union;
    }

    private String rootOf(String key) {
        String root = null;
        for (String current = key; current != null; current = schemas.familyParentOf(current)) {
            if (schemas.isFamilyParent(current)) {
                root = current;
            }
        }
        return root;
    }

    private List<DartField> collectFields(String key) {
        Schema<?> schema = component(key);
        if (kindOf(key) == Schemas.Kind.UNION && schemas.members(schema).stream().anyMatch(ModelBuilder::isWrapped)) {
            return List.of();
        }
        Map<String, DartField> fields = new LinkedHashMap<>();
        String parent = parentOf(key);
        if (parent != null) {
            for (DartField field : plainFieldsOf(parent)) {
                DartField inherited = field.clone();
                inherited.setInherited(true);
                fields.put(inherited.getName(), inherited);
            }
        }
        String root = kindOf(key) == Schemas.Kind.UNION ? null : rootOf(key);
        String kind = root == null ? null : component(root).getDiscriminator().getPropertyName();
        if (kind != null && parent == null) {
            fields.put(names.fieldName(kind), kindField(kind, schemas.properties(schema).get(kind)));
        }
        Map<String, Object> tags = tagsOf(key);
        Set<String> required = schemas.required(schema);
        boolean isUnionBase = kindOf(key) == Schemas.Kind.UNION;
        String sharedTag = isUnionBase ? new Selection(schemas, schema).getTag() : null;
        NameRegistry registry = NameRegistry.ofMembers();
        schemas.properties(schema).forEach((property, value) -> {
            if (property.equals(kind) || tags.containsKey(property) || property.equals(sharedTag)) {
                return;
            }
            DartField field = fieldOf(key, property, value, required.contains(property));
            registry.claim(field.getName(), key + "." + property, "--name-mappings " + property + "=otherName");
            fields.putIfAbsent(field.getName(), field);
        });
        registry.refuseClashes();
        DartField keeper = keeperOf(key);
        if (keeper != null) {
            fields.putIfAbsent(keeper.getName(), keeper);
        }
        return new ArrayList<>(fields.values());
    }

    private DartField keeperOf(String key) {
        Schema<?> schema = component(key);
        DartType value = additionalType(schema, key + ".additionalProperties");
        if (value == null) {
            return null;
        }
        DartField keeper = new DartField();
        keeper.setName("additionalProperties");
        keeper.setType(DartType.mapOf(value));
        keeper.setPresence(Presence.keepingOthers(value.getDecoder()));
        keeper.setDoc(List.of("/// The properties the document does not name."));
        return keeper;
    }

    private DartField kindField(String property, Schema<?> declared) {
        DartField field = new DartField();
        field.setName(names.fieldName(property));
        field.setKey(property);
        field.setType(DartType.STRING);
        field.setPresence(Presence.required());
        field.setDoc(DartSource.paragraphs(java.util.Arrays.asList(
                declared == null ? null : declared.getDescription(), "What the server calls this kind.")));
        return field;
    }

    private Map<String, Object> tagsOf(String key) {
        Map<String, Object> tags = Schemas.extension(component(key), Schemas.TAGS);
        return tags == null ? Map.of() : tags;
    }

    private DartField fieldOf(String key, String property, Schema<?> schema, boolean isRequired) {
        String location = key + "." + property;
        Schema<?> owner = component(key);
        boolean isInFileForm = Boolean.TRUE.equals(Schemas.extension(owner, Schemas.FILES));
        boolean isNullable = schemas.isNullable(schema);
        DartType type = nonNullTypeOf(schema, location, isInFileForm);
        Object fixed = isRequired ? schemas.fixedValue(schema) : null;
        List<String> notes = new ArrayList<>();
        notes.add(schema.getDescription() == null ? schemas.resolved(schema).getDescription() : schema.getDescription());
        if (fixed != null) {
            type = fixedTypeOf(schemas.resolved(schema), location);
            notes.add("Always `" + DartSource.textOf(fixed) + "`.");
        }
        notes.addAll(notesOf(schema, type, location));
        Schema<?> part = schema.getItems() == null ? schema : schema.getItems();
        RawPart.Form form = Schemas.extension(part, Schemas.RAW_FORM);
        if (form != null) {
            notes.add(rawParts.add(MediaTypes.unwritten(location, form,
                    Schemas.extension(part, Schemas.RAW_MEDIA_TYPE), Schemas.extension(part, Schemas.RAW_FORMAT))));
        }
        boolean isPatched = !options.isPatchOnly() || Boolean.TRUE.equals(Schemas.extension(owner, Schemas.PATCHED));
        boolean isOptional = !isRequired && isNullable && options.isUseOptional() && isPatched && !isInFileForm;
        Object stated = schemas.assumedValue(schema);
        String defaultValue = isRequired || isNullable || stated == null ? null : defaultOf(schema, type, stated);
        if (stated != null && defaultValue == null) {
            notes.add("The server assumes `" + textOfDefault(stated) + "` where this is left out.");
        }
        boolean allowsNull = isNullable || !isRequired && defaultValue == null;
        DartField field = new DartField();
        field.setName(names.fieldName(property));
        field.setKey(property);
        field.setType(allowsNull ? DartType.nullable(type) : type);
        field.setPresence(isRequired ? alwaysPresent(type, fixed) : presentAtTimes(defaultValue, isNullable, isOptional));
        field.setDeprecated(Boolean.TRUE.equals(schema.getDeprecated()));
        field.setDoc(DartSource.paragraphs(notes));
        return field;
    }

    private DartType fixedTypeOf(Schema<?> schema, String location) {
        DartType type = scalarOf(schema, location, false);
        return Set.of(DartType.DATE, DartType.DATE_TIME, DartType.BYTES).contains(type) ? DartType.STRING : type;
    }

    private static Presence alwaysPresent(DartType type, Object fixed) {
        return fixed == null ? Presence.required() : Presence.fixed(fixedLiteral(type, fixed));
    }

    private static Presence presentAtTimes(String defaultValue, boolean isNullable, boolean isOptional) {
        if (isOptional) {
            return Presence.optional();
        }
        return defaultValue == null ? Presence.omittable(isNullable) : Presence.defaulted(defaultValue);
    }

    private static String textOfDefault(Object value) {
        return value instanceof Collection || value instanceof Map || value instanceof com.fasterxml.jackson.databind.JsonNode
                ? DartSource.jsonLiteral(value).replace("<Object?>", "").replace("<String, Object?>", "")
                : DartSource.textOf(value);
    }

    private static String fixedLiteral(DartType type, Object value) {
        return type.equals(DartType.DOUBLE) && Schemas.typeOf(value).equals("integer")
                ? new java.math.BigDecimal(value.toString()).toBigInteger() + ".0"
                : DartSource.jsonLiteral(value);
    }

    private List<String> notesOf(Schema<?> schema, DartType type, String location) {
        List<String> notes = new ArrayList<>();
        Schema<?> resolved = schemas.resolved(schema);
        if (schemas.classKey(schema) == null) {
            notes.addAll(Notes.of(resolved));
        }
        if ("int64".equals(resolved.getFormat()) && type.equals(DartType.INT)) {
            notes.add(LARGE_NUMBER_NOTE);
        }
        if (schemas.kind(resolved) == Schemas.Kind.RAW) {
            notes.add(rawPartOf(location, resolved).getNote());
        }
        return notes;
    }

    private String defaultOf(Schema<?> schema, DartType type, Object stated) {
        Schema<?> resolved = schemas.resolved(schema);
        String text = DartSource.textOf(stated);
        switch (schemas.kind(resolved)) {
            case ENUM:
                String key = schemas.classKey(schema);
                List<String> literals = List.of(DartSource.literal(text), text, DartSource.jsonLiteral(stated));
                return key == null ? null : buildEnum(key).getValues().stream()
                        .filter(value -> literals.contains(value.getValue()))
                        .map(value -> names.modelName(key) + "." + value.getName())
                        .findFirst()
                        .orElse(null);
            case BOOLEAN:
            case INTEGER:
            case NUMBER:
            case STRING:
                return scalarDefault(schema, type, text);
            case LIST:
                return stated instanceof Collection || stated instanceof com.fasterxml.jackson.databind.node.ArrayNode
                        ? decodedDefault(Schemas.itemsOf(resolved), type, stated)
                        : null;
            default:
                return null;
        }
    }

    private String scalarDefault(Schema<?> schema, DartType type, String text) {
        DartType held = heldBy(schema);
        String literal = literalOf(held == null ? type : held, text);
        if (literal != null) {
            return held == null ? literal : "const " + type.getSource() + "(" + literal + ")";
        }
        return isDate(held == null ? type : held, text) ? type.getDecoder() + "(" + DartSource.literal(text) + ")" : null;
    }

    private static String literalOf(DartType type, String text) {
        if (type.equals(DartType.STRING)) {
            return DartSource.literal(text);
        }
        if (type.equals(DartType.BOOL)) {
            return text.equals("true") || text.equals("false") ? text : null;
        }
        boolean isNumber = type.equals(DartType.INT) || type.equals(DartType.NUM) || type.equals(DartType.DOUBLE);
        if (!isNumber || !text.matches("-?\\d+(\\.\\d+)?")) {
            return null;
        }
        if (type.equals(DartType.INT)) {
            return DartSource.isInt(new java.math.BigDecimal(text)) ? DartSource.number(new java.math.BigDecimal(text)) : null;
        }
        if (text.contains(".")) {
            return text;
        }
        return type.equals(DartType.DOUBLE) ? text + ".0" : DartSource.number(new java.math.BigDecimal(text));
    }

    private static boolean isDate(DartType type, String text) {
        return type.equals(DartType.DATE) && text.matches("\\d{4}-\\d{2}-\\d{2}")
                || type.equals(DartType.DATE_TIME) && text.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}.*");
    }

    private String decodedDefault(Schema<?> item, DartType type, Object stated) {
        String literal = DartSource.jsonLiteral(stated);
        if (literal.equals("<Object?>[]")) {
            return type.getSource().startsWith("Set") ? "const {}" : "const []";
        }
        boolean areScalars = item != null && schemas.classKey(item) == null
                && Set.of(Schemas.Kind.STRING, Schemas.Kind.INTEGER, Schemas.Kind.NUMBER, Schemas.Kind.BOOLEAN).contains(schemas.resolvedKind(item));
        return areScalars ? type.getDecoder() + "(const " + literal + ")" : null;
    }

    private List<String> interfacesOf(String key) {
        List<String> known = interfaces.get(key);
        if (known != null) {
            return known;
        }
        String parent = parentOf(key);
        Set<String> found = new LinkedHashSet<>();
        for (Schema<?> part : Schemas.parts(component(key))) {
            String partKey = schemas.classKey(part);
            if (partKey != null && !partKey.equals(parent) && !partKey.equals(key) && kindOf(partKey).isObjectClass() && fits(key, partKey)) {
                found.add(partKey);
            }
        }
        for (String union : unionsByMember.getOrDefault(key, List.of())) {
            if (!union.equals(parent)) {
                found.add(union);
            }
        }
        interfaces.put(key, new ArrayList<>(found));
        return interfaces.get(key);
    }

    private boolean fits(String key, String part) {
        Map<String, DartField> mine = plainFieldsOf(key).stream().collect(Collectors.toMap(DartField::getName, field -> field));
        return plainFieldsOf(part).stream().allMatch(field -> {
            DartField own = mine.get(field.getName());
            return own != null
                    && own.hasDefault() == field.hasDefault()
                    && own.isOptional() == field.isOptional()
                    && (own.getType().equals(field.getType()) || DartType.nullable(own.getType()).equals(field.getType()));
        });
    }

    private Set<String> supertypesOf(String key) {
        Set<String> found = new LinkedHashSet<>();
        collectSupertypes(key, found);
        found.remove(key);
        return found;
    }

    private void collectSupertypes(String key, Set<String> found) {
        List<String> direct = new ArrayList<>(interfacesOf(key));
        if (parentOf(key) != null) {
            direct.add(parentOf(key));
        }
        direct.stream().filter(found::add).forEach(next -> collectSupertypes(next, found));
    }

    private Set<String> subtypesOf(String key) {
        return schemas.components().keySet().stream()
                .filter(other -> !other.equals(key) && hasClass(other) && kindOf(other) != Schemas.Kind.ENUM)
                .filter(other -> supertypesOf(other).contains(key))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private List<DartField> fieldsOf(String key) {
        Set<String> supertypes = supertypesOf(key);
        List<DartField> fields = new ArrayList<>();
        for (DartField field : plainFieldsOf(key)) {
            List<DartField> above = supertypes.stream()
                    .flatMap(other -> visibleFieldsOf(other).stream())
                    .filter(other -> other.getName().equals(field.getName()))
                    .collect(Collectors.toList());
            DartField placed = field.clone();
            placed.setOverriding(!above.isEmpty() && !field.isInherited());
            placed.setWidenedCopy(!field.getType().isNullable() && above.stream().anyMatch(other -> !other.isOptional() && other.getType().isNullable()));
            fields.add(placed);
        }
        if (options.isSortModelPropertiesByRequiredFlag()) {
            fields.sort(Comparator.comparing(field -> !field.isRequired()));
        }
        return fields;
    }

    private List<DartField> visibleFieldsOf(String key) {
        if (kindOf(key) != Schemas.Kind.UNION) {
            return plainFieldsOf(key);
        }
        List<DartField> fields = new ArrayList<>(plainFieldsOf(key));
        fields.addAll(commonFieldsOf(key));
        return fields;
    }

    private List<DartField> commonFieldsOf(String key) {
        List<Schema<?>> members = schemas.members(component(key));
        if (members.stream().anyMatch(ModelBuilder::isWrapped)) {
            return List.of();
        }
        List<List<DartField>> groups = new ArrayList<>();
        for (Schema<?> member : members) {
            String memberKey = schemas.classKey(member);
            if (memberKey == null || memberKey.equals(key)) {
                return List.of();
            }
            groups.add(visibleFieldsOf(memberKey));
        }
        Set<String> own = plainFieldsOf(key).stream().map(DartField::getName).collect(Collectors.toSet());
        return groups.get(0).stream()
                .filter(field -> field.isRequired() && !field.isKeepingOthers() && !own.contains(field.getName()))
                .filter(field -> groups.stream().allMatch(group -> group.stream().anyMatch(other -> other.isRequired()
                        && other.getName().equals(field.getName())
                        && Objects.equals(other.getKey(), field.getKey())
                        && other.getType().equals(field.getType()))))
                .map(ModelBuilder::sharedFieldOf)
                .collect(Collectors.toList());
    }

    private static DartField sharedFieldOf(DartField field) {
        DartField shared = field.clone();
        shared.setInherited(false);
        shared.setPresence(Presence.required());
        return shared;
    }

    private DartObject buildObject(String key) {
        Schema<?> schema = component(key);
        String parent = parentOf(key);
        String root = rootOf(key);
        boolean isInFamily = root != null;
        List<DartField> fields = fieldsOf(key);
        DartField kindField = isInFamily ? fields.get(0) : null;
        String ownKind = isInFamily ? ownKindOf(key, root) : null;
        Set<String> supertypes = supertypesOf(key);
        Set<String> objectsAbove = supertypes.stream().filter(other -> kindOf(other).isObjectClass()).collect(Collectors.toSet());
        Set<String> copiedAbove = objectsAbove.stream()
                .flatMap(other -> copiedFieldsOf(other).stream())
                .map(DartField::getName)
                .collect(Collectors.toSet());
        List<DartField> copied = fields.stream()
                .filter(field -> field != kindField && !isKindBelow(key, field) && (!field.isFixed() || copiedAbove.contains(field.getName())))
                .collect(Collectors.toList());
        List<DartModel.Entry> constants = tagsOf(key).entrySet().stream()
                .filter(tag -> kindField == null || !tag.getKey().equals(kindField.getKey()))
                .map(tag -> new DartModel.Entry(DartSource.literal(tag.getKey()), DartSource.jsonLiteral(tag.getValue())))
                .collect(Collectors.toList());
        DartType kept = additionalType(schema, key + ".additionalProperties");
        boolean refusesOthers = options.isDisallowAdditionalPropertiesIfNotPresent() && unstatedLimits.refuseOthers(key);
        String wrappedIn = literalOf(Schemas.extension(schema, Schemas.WRAPPED_IN));
        DartObject model = start(key, new DartObject());
        model.setSuperclass(parent == null ? null : names.modelName(parent));
        model.setInterfaces(interfacesOf(key).stream().map(names::modelName).collect(Collectors.toList()));
        model.setFields(fields);
        model.setCopied(copied);
        model.setOverridingCopy(!copiedAbove.isEmpty());
        model.setOverridingJson(!supertypes.isEmpty());
        model.setConstants(constants);
        model.setKindField(kindField);
        model.setOwnKind(ownKind == null ? null : DartSource.literal(ownKind));
        model.setKinds(isInFamily ? kindsBelow(key, root) : List.of());
        model.setPublicConstructor(!isInFamily || ownKind != null);
        model.setPrivateConstructor(isInFamily || fields.stream().anyMatch(DartField::isFixed));
        model.setSuperPrivate(isInFamily && parent != null);
        model.setClosed(kept == null && (refusesOthers || Schemas.isFalse(schema.getAdditionalProperties())));
        model.setAloneAround(options.isDisallowAdditionalPropertiesIfNotPresent() ? wrappedIn : null);
        model.setWrappedIn(wrappedIn);
        model.setExtended(!subtypesOf(key).isEmpty());
        model.setLimits(limitsOf(key, fields));
        addConversion(key, fields, model);
        return model;
    }

    private static String literalOf(String text) {
        return text == null ? null : DartSource.literal(text);
    }

    private List<DartField> copiedFieldsOf(String key) {
        return plainFieldsOf(key).stream()
                .filter(field -> !field.isFixed() && !field.getName().equals(kindNameOf(key)) && !isKindBelow(key, field))
                .collect(Collectors.toList());
    }

    private String kindNameOf(String key) {
        String root = rootOf(key);
        return root == null ? null : names.fieldName(component(root).getDiscriminator().getPropertyName());
    }

    private boolean isKindBelow(String key, DartField field) {
        return subtypesOf(key).stream().anyMatch(below -> field.getName().equals(kindNameOf(below)));
    }

    private List<DartModel.Entry> limitsOf(String key, List<DartField> fields) {
        Map<String, Schema<?>> properties = schemas.properties(component(key));
        return fields.stream()
                .filter(field -> field.getKey() != null && properties.containsKey(field.getKey()))
                .flatMap(field -> limits.of(field.getName(), properties.get(field.getKey())).stream())
                .collect(Collectors.toList());
    }

    private List<String> kindValues(String key, String root) {
        Set<String> values = new LinkedHashSet<>();
        for (String current = schemas.familyParentOf(key); current != null; current = schemas.familyParentOf(current)) {
            values.addAll(mappedTo(key, current));
        }
        values.addAll(mappedTo(key, key));
        if (!key.equals(root)) {
            String name = Schemas.extension(component(key), Schemas.TAG_NAME);
            values.add(name == null ? key : name);
        }
        return new ArrayList<>(values);
    }

    private List<String> mappedTo(String key, String parent) {
        return Schemas.mapping(component(parent)).entrySet().stream()
                .filter(entry -> Schemas.keyOf(entry.getValue()).equals(key))
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private String ownKindOf(String key, String root) {
        List<String> values = kindValues(key, root);
        return values.isEmpty() ? null : values.get(0);
    }

    private List<DartModel.Entry> kindsBelow(String key, String root) {
        Set<String> taken = new LinkedHashSet<>();
        List<DartModel.Entry> kinds = new ArrayList<>();
        for (String child : schemas.components().keySet()) {
            if (child.equals(key) || !descendsFrom(child, key)) {
                continue;
            }
            List<String> values = kindValues(child, root).stream().filter(taken::add).collect(Collectors.toList());
            if (!values.isEmpty()) {
                kinds.add(new DartModel.Entry(names.modelName(child), pattern(values)));
            }
        }
        return kinds;
    }

    private boolean descendsFrom(String child, String key) {
        for (String current = schemas.familyParentOf(child); current != null; current = schemas.familyParentOf(current)) {
            if (current.equals(key)) {
                return true;
            }
        }
        return false;
    }

    private static String pattern(Collection<?> values) {
        return values.stream().map(DartSource::jsonLiteral).map(DartSource::patternOf).collect(Collectors.joining(" || "));
    }

    private String requestKeyOf(String key) {
        return Schemas.extension(component(key), Schemas.REQUEST);
    }

    private boolean isConvertible(String key) {
        Boolean known = conversions.get(key);
        if (known != null) {
            return known;
        }
        conversions.put(key, true);
        boolean isConvertible = findConvertible(key);
        conversions.put(key, isConvertible);
        return isConvertible;
    }

    private boolean findConvertible(String key) {
        String request = requestKeyOf(key);
        if (request == null) {
            return false;
        }
        Set<String> related = new LinkedHashSet<>(supertypesOf(key));
        related.addAll(subtypesOf(key));
        boolean isAlone = related.stream().noneMatch(other -> requestKeyOf(other) != null);
        if (kindOf(key) == Schemas.Kind.UNION) {
            return schemas.members(component(key)).stream().allMatch(member -> !isWrapped(member)
                    && requestKeyOf(schemas.classKey(member)) != null
                    && kindOf(schemas.classKey(member)).isObjectClass()
                    && missingIn(schemas.classKey(member)).isEmpty()
                    && hasConvertibleParts(schemas.classKey(member)));
        }
        boolean agrees = isAlone || missingIn(key).isEmpty() && related.stream()
                .filter(other -> requestKeyOf(other) != null)
                .allMatch(other -> kindOf(other) == Schemas.Kind.UNION || missingIn(other).isEmpty());
        boolean isObject = kindOf(key).isObjectClass();
        return isObject && agrees && hasConvertibleParts(key) && keepsSupertypes(key, request);
    }

    private boolean keepsSupertypes(String key, String request) {
        Set<String> requestSupertypes = supertypesOf(request);
        return supertypesOf(key).stream()
                .map(this::requestKeyOf)
                .filter(Objects::nonNull)
                .allMatch(requestSupertypes::contains);
    }

    private boolean hasConvertibleParts(String key) {
        Schema<?> schema = component(key);
        List<Schema<?>> held = new ArrayList<>(schemas.properties(schema).values());
        Object additional = schemas.additional(schema);
        if (additional instanceof Schema) {
            held.add((Schema<?>) additional);
        }
        Map<String, Schema> patterns = schemas.resolved(schema).getPatternProperties();
        if (patterns != null) {
            patterns.values().forEach(held::add);
        }
        Set<String> parts = new LinkedHashSet<>();
        held.forEach(value -> Schemas.visit(value, inner -> {
            String part = Schemas.keyOf(inner) == null ? null : schemas.classKey(inner);
            if (part != null && requestKeyOf(part) != null) {
                parts.add(part);
            }
        }));
        return parts.stream().allMatch(part -> isConvertible(part) && missingIn(part).isEmpty());
    }

    private List<DartField> missingIn(String key) {
        if (kindOf(key) == Schemas.Kind.UNION) {
            return List.of();
        }
        Set<String> held = plainFieldsOf(key).stream().map(DartField::getName).collect(Collectors.toSet());
        return plainFieldsOf(requestKeyOf(key)).stream()
                .filter(field -> field.isRequired() && !field.isFixed() && !held.contains(field.getName()))
                .collect(Collectors.toList());
    }

    private Map<String, String> requestNames() {
        Map<String, String> requestNames = new HashMap<>();
        schemas.components().keySet().stream()
                .filter(key -> requestKeyOf(key) != null)
                .forEach(key -> requestNames.put(names.modelName(key), names.modelName(requestKeyOf(key))));
        return requestNames;
    }

    private void addConversion(String key, List<DartField> fields, DartObject model) {
        if (!isConvertible(key)) {
            return;
        }
        String request = requestKeyOf(key);
        Map<String, String> requestNames = requestNames();
        Map<String, DartField> mine = fields.stream().collect(Collectors.toMap(DartField::getName, field -> field));
        List<DartField> sent = plainFieldsOf(request);
        boolean isPrivate = sent.stream().anyMatch(DartField::isFixed) || rootOf(request) != null;
        List<String> arguments = new ArrayList<>();
        for (DartField field : sent) {
            DartField own = mine.get(field.getName());
            if (own != null) {
                arguments.add(field.getName() + ": " + converted(own, field, requestNames));
            } else if (field.isFixed()) {
                arguments.add(field.getFixedArgument());
            } else if (field.isRequired()) {
                arguments.add(field.getArgument());
            }
        }
        model.setRequestName(names.modelName(request) + (isPrivate ? "._" : ""));
        model.setRequestParameters(missingIn(key).stream().map(DartField::getParameter).collect(Collectors.toList()));
        model.setRequestArguments(arguments);
        model.setOverridingRequest(supertypesOf(key).stream().anyMatch(this::isConvertible));
    }

    private static String converted(DartField own, DartField sent, Map<String, String> requestNames) {
        String value = own.getStored();
        if (!sent.isOptional() || own.isOptional()) {
            return own.isRequired() || !own.hasDefault()
                    ? own.getType().toRequest(value, requestNames)
                    : value;
        }
        return "switch (" + value + ") { null => const Absent(), final present => Present("
                + own.getType().getNonNull().toRequest("present", requestNames) + ") }";
    }

    private DartUnion buildUnion(String key) {
        Schema<?> schema = component(key);
        Selection selection = new Selection(schemas, schema);
        String name = names.modelName(key);
        List<DartUnion.Wrapper> wrappers = selection.getMembers().stream()
                .filter(ModelBuilder::isWrapped)
                .map(member -> wrapperOf(member, key))
                .collect(Collectors.toList());
        String unknown = options.isOneOfUnknownDefaultCase() && hasTellingValues(selection)
                ? names.modelName(key + "_unknown")
                : null;
        Map<String, List<Schema<?>>> membersByType = new LinkedHashMap<>();
        for (Schema<?> member : selection.getMembers()) {
            selection.jsonTypes(member).forEach(type -> membersByType.computeIfAbsent(type, any -> new ArrayList<>()).add(member));
        }
        List<DartUnion.Case> cases = membersByType.entrySet().stream()
                .map(entry -> caseOf(name, entry.getKey(), entry.getValue(), selection))
                .collect(Collectors.toList());
        DartUnion model = start(key, new DartUnion());
        model.setInterfaces(interfacesOf(key).stream().map(names::modelName).collect(Collectors.toList()));
        model.setSuperclass(parentOf(key) == null ? null : names.modelName(parentOf(key)));
        model.setFields(fieldsOf(key));
        model.setCommon(commonFieldsOf(key));
        model.setCases(cases);
        model.setWrappers(wrappers);
        model.setUnknownMember(unknown);
        model.setConstructed(isExtended(key));
        model.setSuperPrivate(parentOf(key) != null && rootOf(key) != null);
        model.setMemberClasses(selection.getMembers().stream().map(this::memberName).collect(Collectors.toList()));
        model.setExpected(membersByType.keySet().stream().map(ModelBuilder::wordFor).collect(Collectors.joining(" or ")));
        model.setOverridingJson(!supertypesOf(key).isEmpty());
        model.setWrittenAsObject(supertypesOf(key).stream().anyMatch(other -> kindOf(other).isObjectClass()));
        model.setLimits(limitsOf(key, plainFieldsOf(key)));
        if (isConvertible(key)) {
            model.setRequestName(names.modelName(requestKeyOf(key)));
            model.setOverridingRequest(supertypesOf(key).stream().anyMatch(this::isConvertible));
        }
        return model;
    }

    private boolean isExtended(String key) {
        return schemas.components().keySet().stream().anyMatch(other -> key.equals(parentOf(other)));
    }

    private static boolean hasTellingValues(Selection selection) {
        return selection.getTag() != null
                || selection.getMembers().stream().allMatch(member -> !selection.fixedScalars(member).isEmpty());
    }

    private DartUnion.Wrapper wrapperOf(Schema<?> member, String key) {
        boolean isFixed = Schemas.keyOf(member) == null && schemas.fixedValue(member) != null;
        DartUnion.Wrapper wrapper = new DartUnion.Wrapper();
        wrapper.setName(names.modelName(Schemas.extension(member, Schemas.WRAPPER)));
        wrapper.setKey(Schemas.extension(member, Schemas.WRAPPER));
        wrapper.setType(isFixed ? scalarOf(member, key, false) : nonNullTypeOf(member, key, false));
        wrapper.setLiteral(isFixed ? DartSource.jsonLiteral(schemas.fixedValue(member)) : null);
        wrapper.setNumbered(Boolean.TRUE.equals(Schemas.extension(member, Schemas.NUMBERED)));
        return wrapper;
    }

    private String memberName(Schema<?> member) {
        return names.modelName(isWrapped(member) ? Schemas.extension(member, Schemas.WRAPPER) : schemas.classKey(member));
    }

    private DartUnion.Case caseOf(String union, String type, List<Schema<?>> members, Selection selection) {
        String pattern = patternFor(type);
        boolean isTagged = type.equals("object") && selection.getTag() != null;
        boolean areFixed = !type.equals("object") && members.stream().noneMatch(member -> selection.fixedScalars(member).isEmpty());
        if (isTagged || areFixed && areDistinct(members, selection)) {
            List<DartModel.Entry> values = new ArrayList<>();
            List<Object> known = new ArrayList<>();
            for (Schema<?> member : members) {
                List<Object> accepted = isTagged ? selection.acceptedValuesOf(member) : selection.fixedScalars(member);
                values.add(new DartModel.Entry(memberName(member) + ".fromJson(json)", pattern(accepted)));
                known.addAll(isTagged ? selection.valuesOf(member) : accepted);
            }
            String expected = known.stream().map(DartSource::textOf).collect(Collectors.joining(", ", "one of ", ""));
            return isTagged
                    ? DartUnion.Case.toldApart("final Map<String, Object?> object", "object[" + DartSource.literal(selection.getTag()) + "]",
                    DartSource.literal(union + "." + selection.getTag()), values, DartSource.literal(expected), unlistedPattern(known))
                    : DartUnion.Case.toldApart(pattern, "json", DartSource.literal(union), values, DartSource.literal(expected), unlistedPattern(known));
        }
        if (members.size() == 1) {
            return DartUnion.Case.decodedBy(pattern, memberName(members.get(0)) + ".fromJson(json)");
        }
        String decoders = members.stream()
                .map(member -> DartSource.literal(memberName(member)) + ": " + memberName(member) + ".fromJson")
                .collect(Collectors.joining(", ", "{", "}"));
        String match = "onlyMatch<" + union + ">(" + DartSource.literal(union) + ", json, " + decoders + ")";
        return DartUnion.Case.triedWith(pattern, match);
    }

    private static String unlistedPattern(List<Object> known) {
        boolean areText = known.stream().allMatch(value -> Schemas.typeOf(value).equals("string"));
        if (areText) {
            return "final String tag";
        }
        boolean areTruths = known.stream().allMatch(value -> value instanceof Boolean);
        return areTruths ? "final bool tag" : "final num tag";
    }

    private static boolean areDistinct(List<Schema<?>> members, Selection selection) {
        List<Object> all = members.stream().flatMap(member -> selection.fixedScalars(member).stream()).collect(Collectors.toList());
        return new LinkedHashSet<>(all).size() == all.size();
    }

    private static String patternFor(String type) {
        switch (type) {
            case "string":
                return "String()";
            case "number":
                return "num()";
            case "boolean":
                return "bool()";
            case "array":
                return "List()";
            default:
                return "Map()";
        }
    }

    private static String wordFor(String type) {
        switch (type) {
            case "string":
                return "a string";
            case "number":
                return "a number";
            case "boolean":
                return "true or false";
            case "array":
                return "a list";
            default:
                return "an object";
        }
    }

    private DartViews buildViews(String key) {
        Schema<?> schema = component(key);
        List<DartField> views = new ArrayList<>();
        NameRegistry registry = NameRegistry.ofMembers();
        List<DartField> fields = fieldsOf(key);
        fields.forEach(field -> registry.claim(field.getName(), key + "." + field.getKey(), "--name-mappings " + field.getKey() + "=otherName"));
        for (Schema<?> member : schemas.members(schema)) {
            String memberKey = schemas.classKey(member);
            String memberName = memberKey == null ? "map" : names.modelName(memberKey);
            String union = names.modelName(key);
            boolean isPrefixed = memberKey != null && memberKey.startsWith(key + "_") && memberName.startsWith(union) && memberName.length() > union.length();
            String view = names.fieldName(isPrefixed ? memberName.substring(union.length()) : memberName);
            view = Set.of("json", "reader").contains(view) ? view + "_" : view;
            registry.claim(view, "schema " + memberKey + " in " + key, "--model-name-mappings " + memberKey + "=OtherName");
            DartField viewField = new DartField();
            viewField.setName(view);
            viewField.setKey(view);
            viewField.setType(DartType.nullable(nonNullTypeOf(member, key, false)));
            viewField.setPresence(Presence.omittable(false));
            viewField.setDoc(List.of());
            views.add(viewField);
        }
        registry.refuseClashes();
        Set<String> supertypes = supertypesOf(key);
        DartViews model = start(key, new DartViews());
        model.setSuperclass(parentOf(key) == null ? null : names.modelName(parentOf(key)));
        model.setInterfaces(interfacesOf(key).stream().map(names::modelName).collect(Collectors.toList()));
        model.setFields(fields);
        model.setMemberViews(views);
        model.setOverridingJson(!supertypes.isEmpty());
        model.setLimits(limitsOf(key, fields));
        return model;
    }
}
