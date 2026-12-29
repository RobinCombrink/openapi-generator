package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.openapitools.codegen.utils.ModelUtils.hasProperties;

@SuppressWarnings({"rawtypes", "unchecked"})
final class Preparation {

    private final OpenAPI openAPI;
    private final boolean treatsAnyOfAsOneOf;
    private final Schemas schemas;
    private final Set<String> prepared = new HashSet<>();
    private final Set<String> leftOut = new LinkedHashSet<>();

    Preparation(OpenAPI openAPI, boolean treatsAnyOfAsOneOf) {
        this.openAPI = openAPI;
        this.treatsAnyOfAsOneOf = treatsAnyOfAsOneOf;
        this.schemas = new Schemas(openAPI);
    }

    void run() {
        PreparationOutcome.of(openAPI).orElseGet(this::prepareOnce).leftOutOrThrow();
    }

    private PreparationOutcome prepareOnce() {
        PreparationOutcome outcome = outcomeOfPreparing();
        outcome.keepOn(openAPI);
        return outcome;
    }

    private PreparationOutcome outcomeOfPreparing() {
        try {
            prepare();
            return PreparationOutcome.prepared(leftOut);
        } catch (RuntimeException exception) {
            return PreparationOutcome.refused(exception);
        }
    }

    private void prepare() {
        if (openAPI.getComponents() == null) {
            openAPI.setComponents(new Components());
        }
        openAPI.getComponents().setSchemas(openAPI.getComponents().getSchemas() == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(openAPI.getComponents().getSchemas()));
        new Separation(openAPI).run();
        linkMembersThatNameTheirUnion();
        new ArrayList<>(schemas.components().keySet()).forEach(this::prepareComponent);
        prepareSharedParts();
        Operations.all(openAPI).forEach(this::prepareOperation);
        prepareReceived();
    }

    private void prepareComponent(String key) {
        if (!prepared.add(key)) {
            return;
        }
        Schema<?> schema = schemas.components().get(key);
        if (schema == null || schema.get$ref() != null) {
            return;
        }
        String name = Schemas.extension(schema, Schemas.NAME);
        Schema<?> shaped = shape(schema, key, name);
        schemas.components().put(key, shaped);
        if (shaped.get$ref() == null) {
            descend(shaped, key, name, true);
        }
    }

    private void linkMembersThatNameTheirUnion() {
        for (Map.Entry<String, Schema> entry : new ArrayList<>(schemas.components().entrySet())) {
            Schema<?> union = entry.getValue();
            if (Schemas.choices(union).isEmpty() || Schemas.isRuleAboutFields(union)) {
                continue;
            }
            List<String> members = Schemas.choices(union).stream()
                    .map(Schemas::keyOf)
                    .filter(key -> key != null && schemas.components().get(key) != null)
                    .filter(key -> Schemas.hasPart(schemas.components().get(key), entry.getKey()))
                    .collect(Collectors.toList());
            if (members.isEmpty()) {
                continue;
            }
            descendProperties(union, entry.getKey(), null, schemas.required(union));
            members.forEach(member -> inheritFrom(union, entry.getKey(), schemas.components().get(member)));
        }
    }

    private void inheritFrom(Schema<?> union, String unionKey, Schema<?> member) {
        List<Schema> parts = new ArrayList<>();
        for (Schema<?> part : Schemas.parts(member)) {
            if (!unionKey.equals(Schemas.keyOf(part))) {
                parts.add(part);
                continue;
            }
            parts.addAll((List) Schemas.parts(union));
            Schema<?> base = baseOf(union);
            if (base != null) {
                parts.add(base);
            }
        }
        member.setAllOf(parts);
        if (Schemas.extension(member, Schemas.EXTENDS) == null) {
            Schemas.extend(member, Schemas.EXTENDS, unionKey);
        }
    }

    private Schema<?> baseOf(Schema<?> union) {
        if (!hasProperties(union) && union.getAdditionalProperties() == null) {
            return null;
        }
        Schema base = new JsonSchema();
        base.setTypes(schemas.isOnlyForObjects(union) ? new LinkedHashSet<>(Set.of("object")) : null);
        base.setProperties(union.getProperties() == null ? null : new LinkedHashMap<>(union.getProperties()));
        base.setRequired(union.getRequired());
        base.setAdditionalProperties(union.getAdditionalProperties());
        return base;
    }

    private Schema<?> hoist(Schema<?> schema, String key, String name) {
        if (schema == null || schema.get$ref() != null) {
            return schema;
        }
        Schema<?> shaped = shape(schema, key, name);
        if (shaped.get$ref() != null) {
            return shaped;
        }
        if (!schemas.kind(shaped).hasClass()) {
            descend(shaped, key, name, false);
            return shaped;
        }
        String freeKey = freeKey(key);
        Schema<?> component = withoutUsage(shaped);
        schemas.components().put(freeKey, component);
        prepared.add(freeKey);
        Schemas.extend(component, Schemas.HOISTED, true);
        if (name != null) {
            Schemas.extend(component, Schemas.NAME, name);
        }
        descend(component, freeKey, name, true);
        return usageOf(shaped, freeKey);
    }

    private String freeKey(String key) {
        String free = key;
        for (int number = 1; schemas.components().containsKey(free); number++) {
            free = key + "_" + number;
        }
        return free;
    }

    private static Schema<?> withoutUsage(Schema<?> schema) {
        Schema<?> component = SchemaCopy.of(schema);
        component.setDeprecated(null);
        component.setReadOnly(null);
        component.setWriteOnly(null);
        component.setDefault(null);
        return component;
    }

    private static Schema<?> usageOf(Schema<?> schema, String key) {
        Schema reference = Schemas.referTo(key);
        reference.setDescription(schema.getDescription());
        reference.setDeprecated(schema.getDeprecated());
        reference.setReadOnly(schema.getReadOnly());
        reference.setWriteOnly(schema.getWriteOnly());
        reference.setDefault(schema.getDefault());
        return reference;
    }

    private Schema<?> shape(Schema<?> schema, String key, String name) {
        Schema<?> shaped = spellOutTypes(unwrapOnlyChoice(leaveOutWhatIsNoObject(mergeParts(schema), key)));
        if (shaped.get$ref() != null || Schemas.choices(shaped).isEmpty() || Schemas.isRuleAboutFields(shaped)) {
            return shaped;
        }
        shaped = mergeLists(shaped);
        if (shaped.getAnyOf() != null && treatsAnyOfAsOneOf && schemas.kind(shaped) == Schemas.Kind.VIEWS) {
            shaped = SchemaCopy.of(shaped);
            ((Schema) shaped).setOneOf(shaped.getAnyOf());
            shaped.setAnyOf(null);
        }
        return separateOverlappingObjects(shaped, key, name);
    }

    private Schema<?> leaveOutWhatIsNoObject(Schema<?> schema, String key) {
        boolean isChoice = !Schemas.choices(schema).isEmpty() && !Schemas.isRuleAboutFields(schema);
        if (!isChoice || !hasFields(schema) || !schemas.isOnlyForObjects(schema)) {
            return schema;
        }
        Selection selection = new Selection(schemas, schema);
        List<Schema<?>> noObjects = schemas.members(schema).stream()
                .filter(member -> !selection.jsonTypes(member).isEmpty() && !selection.jsonTypes(member).contains("object"))
                .collect(Collectors.toList());
        if (noObjects.isEmpty()) {
            return schema;
        }
        noObjects.forEach(member -> noteLeftOut(key, Schemas.keyOf(member) == null
                ? "a member of type " + String.join(" or ", Schemas.types(member))
                : "the member " + Schemas.keyOf(member)));
        List<Schema> kept = Schemas.choices(schema).stream()
                .filter(member -> noObjects.stream().noneMatch(other -> other == member))
                .collect(Collectors.toList());
        boolean hasObject = kept.stream().anyMatch(member -> !Schemas.isNullType(member));
        Schema copy = withChoices(schema, hasObject ? kept : List.of(), schema.getOneOf() != null && !schema.getOneOf().isEmpty());
        copy.setNullable(schemas.isNullable(schema) ? true : null);
        return copy;
    }

    private void noteLeftOut(String key, String member) {
        leftOut.add(key + " takes only objects, so " + member + " is left out");
    }

    private static boolean hasFields(Schema<?> schema) {
        return hasProperties(schema) || !Schemas.parts(schema).isEmpty();
    }

    private Schema<?> mergeParts(Schema<?> schema) {
        if (Schemas.parts(schema).isEmpty() || isContradictory(schema)) {
            return schema;
        }
        Schema merged = SchemaCopy.of(schema);
        merged.setAllOf(new ArrayList<>());
        Map<String, Schema> own = new LinkedHashMap<>();
        for (Schema<?> part : Schemas.parts(schema)) {
            mergePart(part, merged, own);
        }
        if (schema.getProperties() != null) {
            schema.getProperties().forEach((name, property) -> Schemas.declare((Map) own, name, property));
        }
        merged.setProperties(own.isEmpty() ? null : own);
        joinChoices(merged);
        if (merged.getAllOf().isEmpty()) {
            merged.setAllOf(null);
        }
        return merged;
    }

    private void joinChoices(Schema merged) {
        boolean isOverlapping = !merged.getAllOf().isEmpty() && !Schemas.choices(merged).isEmpty()
                && !treatsAnyOfAsOneOf && schemas.kind(merged) == Schemas.Kind.VIEWS;
        if (!isOverlapping) {
            return;
        }
        List<Schema> parts = new ArrayList<>(merged.getAllOf());
        parts.stream().map(part -> Schemas.keyOf((Schema<?>) part)).filter(Objects::nonNull).forEach(this::prepareComponent);
        Schema exclusive = parts.stream().filter(part -> schemas.resolvedKind(part) == Schemas.Kind.UNION).findFirst().orElse(null);
        if (exclusive != null) {
            boolean isHeldByAPart = parts.stream().anyMatch(part -> merged.getAnyOf().equals(schemas.resolved(part).getAnyOf()));
            parts.remove(exclusive);
            if (!isHeldByAPart) {
                parts.add(choiceOf(merged.getAnyOf(), false));
            }
            takeOver(merged, schemas.resolved(exclusive));
            merged.setAllOf(parts);
            return;
        }
        List<Schema> members = new ArrayList<>(merged.getAnyOf());
        for (Schema part : new ArrayList<>(parts)) {
            if (schemas.resolvedKind(part) != Schemas.Kind.VIEWS) {
                continue;
            }
            Schema<?> other = schemas.resolved(part);
            other.getAnyOf().stream().filter(member -> !members.contains(member)).forEach(members::add);
            if (!hasFields(other)) {
                parts.remove(part);
            }
        }
        merged.setAnyOf(members);
        merged.setAllOf(parts);
    }

    private static void takeOver(Schema merged, Schema<?> choice) {
        merged.setOneOf((List) choice.getOneOf());
        merged.setAnyOf((List) choice.getAnyOf());
        merged.setDiscriminator(choice.getDiscriminator());
    }

    private static boolean isContradictory(Schema<?> schema) {
        Set<String> common = null;
        for (Schema<?> part : Schemas.parts(schema)) {
            Set<String> types = new LinkedHashSet<>(Schemas.types(part));
            if (part.get$ref() != null || types.isEmpty()) {
                continue;
            }
            if (types.contains("number")) {
                types.add("integer");
            }
            if (common == null) {
                common = types;
            }
            common.retainAll(types);
        }
        return common != null && common.isEmpty();
    }

    private void mergePart(Schema<?> part, Schema merged, Map<String, Schema> own) {
        if (part.get$ref() != null) {
            mergeReference(part, merged);
            return;
        }
        Schema<?> inline = mergeParts(part);
        Schemas.parts(inline).forEach(inner -> merged.getAllOf().add(inner));
        if (inline.getProperties() != null) {
            inline.getProperties().forEach((name, property) -> Schemas.declare((Map) own, name, property));
        }
        takeRules(inline, merged);
    }

    private void mergeReference(Schema<?> part, Schema merged) {
        Schema<?> target = schemas.target(part);
        boolean isUnion = target.get$ref() == null && !Schemas.choices(target).isEmpty()
                && !Schemas.isRuleAboutFields(target)
                && (Schemas.choices(merged).isEmpty() || Schemas.isRuleAboutFields(merged))
                && schemas.members(target).size() > 1;
        if (!isUnion) {
            merged.getAllOf().add(part);
            return;
        }
        prepareComponent(schemas.classKey(part) == null ? Schemas.keyOf(part) : schemas.classKey(part));
        Schema<?> choice = schemas.target(part);
        takeChoice(choice, merged);
        if (hasFields(choice) && schemas.kind(choice) == Schemas.Kind.VIEWS) {
            merged.getAllOf().add(part);
        }
    }

    private static void takeChoice(Schema<?> from, Schema merged) {
        if (Schemas.choices(from).isEmpty()) {
            return;
        }
        boolean isRule = Schemas.isRuleAboutFields(from);
        boolean isFree = Schemas.choices(merged).isEmpty() || Schemas.isRuleAboutFields(merged) && !isRule;
        if (isFree) {
            addNotes(merged, Notes.ofFields(merged));
            takeOver(merged, from);
        } else if (isRule) {
            addNotes(merged, Notes.ofFields(from));
        } else {
            Schema choice = new JsonSchema();
            takeOver(choice, from);
            merged.getAllOf().add(choice);
        }
    }

    private static void addNotes(Schema<?> schema, List<String> added) {
        if (!added.isEmpty()) {
            List<String> notes = new ArrayList<>(Notes.given(schema));
            notes.addAll(added);
            Schemas.extend(schema, Schemas.NOTES, notes);
        }
    }

    private static void takeRules(Schema<?> part, Schema merged) {
        if (part.getRequired() != null) {
            Set<String> required = new LinkedHashSet<>(part.getRequired());
            if (merged.getRequired() != null) {
                required.addAll(merged.getRequired());
            }
            merged.setRequired(new ArrayList<>(required));
        }
        if (merged.getAdditionalProperties() == null && !Schemas.isFalse(part.getAdditionalProperties())) {
            merged.setAdditionalProperties(part.getAdditionalProperties());
        }
        if (merged.getDescription() == null) {
            merged.setDescription(part.getDescription());
        }
        takeChoice(part, merged);
        addNotes(merged, Notes.given(part));
        if (merged.getTypes() == null && merged.getType() == null) {
            merged.setTypes(part.getTypes());
            merged.setType(part.getType());
        }
        if (Boolean.TRUE.equals(part.getNullable())) {
            merged.setNullable(true);
        }
        if (Boolean.TRUE.equals(part.getDeprecated())) {
            merged.setDeprecated(true);
        }
        if (Boolean.TRUE.equals(part.getReadOnly())) {
            merged.setReadOnly(true);
        }
        if (Boolean.TRUE.equals(part.getWriteOnly())) {
            merged.setWriteOnly(true);
        }
        if (merged.getMinimum() == null) {
            merged.setMinimum(part.getMinimum());
            merged.setExclusiveMinimum(part.getExclusiveMinimum());
        }
        if (merged.getMaximum() == null) {
            merged.setMaximum(part.getMaximum());
            merged.setExclusiveMaximum(part.getExclusiveMaximum());
        }
        Schema given = part;
        take(merged, given, Schema::getFormat, Schema::setFormat);
        take(merged, given, Schema::getEnum, Schema::setEnum);
        take(merged, given, Schema::getConst, Schema::setConst);
        take(merged, given, Schema::getDefault, Schema::setDefault);
        take(merged, given, Schema::getPattern, Schema::setPattern);
        take(merged, given, Schema::getMinLength, Schema::setMinLength);
        take(merged, given, Schema::getMaxLength, Schema::setMaxLength);
        take(merged, given, Schema::getExclusiveMinimumValue, Schema::setExclusiveMinimumValue);
        take(merged, given, Schema::getExclusiveMaximumValue, Schema::setExclusiveMaximumValue);
        take(merged, given, Schema::getMultipleOf, Schema::setMultipleOf);
        take(merged, given, Schema::getItems, Schema::setItems);
        take(merged, given, Schema::getPrefixItems, Schema::setPrefixItems);
        take(merged, given, Schema::getMinItems, Schema::setMinItems);
        take(merged, given, Schema::getMaxItems, Schema::setMaxItems);
        take(merged, given, Schema::getUniqueItems, Schema::setUniqueItems);
        take(merged, given, Schema::getContains, Schema::setContains);
        take(merged, given, Schema::getMinContains, Schema::setMinContains);
        take(merged, given, Schema::getMaxContains, Schema::setMaxContains);
        take(merged, given, Schema::getUnevaluatedItems, Schema::setUnevaluatedItems);
        take(merged, given, Schema::getMinProperties, Schema::setMinProperties);
        take(merged, given, Schema::getMaxProperties, Schema::setMaxProperties);
        take(merged, given, Schema::getPropertyNames, Schema::setPropertyNames);
        takePatterns(part, merged);
        take(merged, given, Schema::getUnevaluatedProperties, Schema::setUnevaluatedProperties);
        take(merged, given, Schema::getContentEncoding, Schema::setContentEncoding);
        take(merged, given, Schema::getContentMediaType, Schema::setContentMediaType);
        take(merged, given, Schema::getContentSchema, Schema::setContentSchema);
        take(merged, given, Schema::getDependentRequired, Schema::setDependentRequired);
        take(merged, given, Schema::getDependentSchemas, Schema::setDependentSchemas);
        take(merged, given, Schema::getNot, Schema::setNot);
        take(merged, given, Schema::getIf, Schema::setIf);
        take(merged, given, Schema::getThen, Schema::setThen);
        take(merged, given, Schema::getElse, Schema::setElse);
    }

    private static void takePatterns(Schema<?> part, Schema merged) {
        if (part.getPatternProperties() == null) {
            return;
        }
        Map<String, Schema> patterns = new LinkedHashMap<>();
        if (merged.getPatternProperties() != null) {
            patterns.putAll(merged.getPatternProperties());
        }
        part.getPatternProperties().forEach((pattern, value) -> Schemas.declare((Map) patterns, pattern, value));
        merged.setPatternProperties(patterns);
    }

    private static <T> void take(Schema merged, Schema part, Function<Schema, T> read, BiConsumer<Schema, T> write) {
        if (read.apply(merged) == null) {
            write.accept(merged, read.apply(part));
        }
    }

    private Schema<?> unwrapOnlyChoice(Schema<?> schema) {
        List<Schema<?>> choices = Schemas.choices(schema);
        if (choices.isEmpty() || Schemas.isRuleAboutFields(schema)) {
            return schema;
        }
        List<Schema<?>> members = choices.stream().filter(member -> !Schemas.isNullType(member)).collect(Collectors.toList());
        if (members.size() != 1) {
            return schema;
        }
        Schema<?> member = members.get(0);
        boolean isNullable = members.size() < choices.size() || schemas.isNullable(schema);
        if (hasFields(schema)) {
            Schema combined = SchemaCopy.of(schema);
            combined.setOneOf(null);
            combined.setAnyOf(null);
            combined.setNullable(isNullable ? true : null);
            List<Schema> parts = new ArrayList<>((List) Schemas.parts(schema));
            parts.add(member);
            combined.setAllOf(parts);
            return mergeParts(combined);
        }
        if (member.get$ref() != null) {
            return schema;
        }
        Schema single = SchemaCopy.of(mergeParts(member));
        single.setNullable(isNullable ? Boolean.TRUE : single.getNullable());
        single.setDescription(schema.getDescription() == null ? member.getDescription() : schema.getDescription());
        single.setDeprecated(schema.getDeprecated());
        single.setReadOnly(schema.getReadOnly());
        single.setWriteOnly(schema.getWriteOnly());
        single.setDefault(schema.getDefault() == null ? member.getDefault() : schema.getDefault());
        return unwrapOnlyChoice(single);
    }

    private Schema<?> spellOutTypes(Schema<?> schema) {
        Set<String> types = Schemas.types(schema);
        boolean isList = schema.get$ref() == null && types.size() > 1 && Schemas.choices(schema).isEmpty()
                && Schemas.parts(schema).isEmpty() && !types.equals(Set.of("integer", "number"));
        if (!isList) {
            return schema;
        }
        Set<String> distinct = new LinkedHashSet<>(types);
        if (distinct.contains("number")) {
            distinct.remove("integer");
        }
        Schema union = new JsonSchema();
        Schema narrowed = SchemaCopy.of(schema);
        narrowed.setTypes(distinct);
        narrowed.setType(null);
        union.setOneOf(new ArrayList<>(schemas.members(narrowed)));
        union.setNullable(schemas.isNullable(schema) ? true : null);
        union.setDescription(schema.getDescription());
        union.setDeprecated(schema.getDeprecated());
        union.setReadOnly(schema.getReadOnly());
        union.setWriteOnly(schema.getWriteOnly());
        union.setDefault(schema.getDefault());
        union.setExtensions(schema.getExtensions());
        return union;
    }

    private Schema<?> mergeLists(Schema<?> schema) {
        List<Schema<?>> members = Schemas.choices(schema);
        List<Schema<?>> lists = members.stream()
                .filter(member -> schemas.resolvedKind(member) == Schemas.Kind.LIST)
                .collect(Collectors.toList());
        if (lists.size() < 2) {
            return schema;
        }
        List<Schema> items = lists.stream()
                .map(list -> (Schema) Schemas.itemsOf(schemas.resolved(list)))
                .distinct()
                .collect(Collectors.toList());
        boolean isOneOf = schema.getOneOf() != null && !schema.getOneOf().isEmpty();
        Schema merged = new JsonSchema();
        merged.setTypes(new LinkedHashSet<>(Set.of("array")));
        merged.setItems(items.size() == 1 ? items.get(0) : items.contains(null) ? null : choiceOf(items, isOneOf));
        if (lists.size() == members.stream().filter(member -> !Schemas.isNullType(member)).count()) {
            merged.setNullable(schemas.isNullable(schema) ? true : null);
            merged.setDescription(schema.getDescription());
            merged.setDeprecated(schema.getDeprecated());
            merged.setReadOnly(schema.getReadOnly());
            merged.setWriteOnly(schema.getWriteOnly());
            merged.setExtensions(schema.getExtensions());
            return merged;
        }
        List<Schema> others = new ArrayList<>((List) members);
        int place = others.indexOf(lists.get(0));
        others.removeIf(member -> lists.stream().anyMatch(list -> list == member));
        others.add(Math.min(place, others.size()), merged);
        return withChoices(schema, others, isOneOf);
    }

    private static Schema choiceOf(List<Schema> members, boolean isOneOf) {
        return withChoices(new JsonSchema(), members, isOneOf);
    }

    private static Schema withChoices(Schema<?> schema, List<Schema> members, boolean isOneOf) {
        Schema copy = SchemaCopy.of(schema);
        copy.setOneOf(isOneOf ? members : null);
        copy.setAnyOf(isOneOf ? null : members);
        return copy;
    }

    private Schema<?> separateOverlappingObjects(Schema<?> schema, String key, String name) {
        if (schema.getAnyOf() == null || schemas.kind(schema) != Schemas.Kind.UNION) {
            return schema;
        }
        Selection selection = new Selection(schemas, schema);
        boolean isMixed = selection.getObjects().size() < selection.getMembers().size();
        if (!isMixed || treatsAnyOfAsOneOf) {
            return schema;
        }
        Schema objects = choiceOf(new ArrayList<>(selection.getObjects()), false);
        objects.setAllOf(schema.getAllOf());
        objects.setProperties(schema.getProperties());
        objects.setRequired(schema.getRequired());
        objects.setAdditionalProperties(schema.getAdditionalProperties());
        if (schemas.kind(objects) != Schemas.Kind.VIEWS) {
            return schema;
        }
        List<Schema> members = new ArrayList<>((List) Schemas.choices(schema));
        int place = members.indexOf(selection.getObjects().get(0));
        members.removeIf(member -> selection.getObjects().stream().anyMatch(object -> object == member));
        members.add(Math.min(place, members.size()), hoist(objects, key + "_object", suffixed(name, "object")));
        Schema mixed = withChoices(schema, members, false);
        mixed.setAllOf(null);
        mixed.setProperties(null);
        mixed.setRequired(null);
        mixed.setAdditionalProperties(null);
        return mixed;
    }

    private static String suffixed(String name, String suffix) {
        return name == null ? null : name + "_" + suffix;
    }

    private void descend(Schema<?> schema, String key, String name, boolean isComponent) {
        Set<String> required = schemas.required(schema);
        descendProperties(schema, key, name, required);
        Schemas.Kind kind = schemas.kind(schema);
        boolean isUnion = kind == Schemas.Kind.UNION || kind == Schemas.Kind.VIEWS;
        if (!isUnion) {
            descendContainers(schema, key, name, isComponent);
            if (!Schemas.isRuleAboutFields(schema) && kind == Schemas.Kind.ALIAS) {
                descendAlias(schema, key, name, isComponent);
            }
            return;
        }
        if (hasFields(schema) && kind == Schemas.Kind.UNION) {
            giveMembersTheFields(schema, key, name);
        } else {
            nameMembers(schema, key, name);
        }
    }

    private void descendAlias(Schema<?> schema, String key, String name, boolean isComponent) {
        List<Schema<?>> choices = Schemas.choices(schema);
        for (int index = 0; index < choices.size(); index++) {
            if (!Schemas.isNullType(choices.get(index))) {
                ((List) choices).set(index, hoist(choices.get(index), isComponent ? key + "_value" : key, name));
            }
        }
    }

    private void descendProperties(Schema<?> schema, String key, String name, Set<String> required) {
        if (!hasProperties(schema)) {
            return;
        }
        Map<String, Schema> properties = (Map) schema.getProperties();
        for (Map.Entry<String, Schema> property : new ArrayList<>(properties.entrySet())) {
            Schema<?> value = property.getValue();
            boolean isFixed = required.contains(property.getKey()) && schemas.fixedValue(value) != null;
            if (!isFixed) {
                String part = "_" + property.getKey();
                properties.put(property.getKey(), hoist(listOnlyValue(value), key + part, name == null ? null : name + part));
            }
        }
    }

    private static Schema<?> listOnlyValue(Schema<?> schema) {
        boolean isListable = schema.get$ref() == null && schema.getConst() != null
                && Set.of("string", "integer", "number").contains(Schemas.typeOf(schema.getConst()));
        if (!isListable) {
            return schema;
        }
        Schema listed = SchemaCopy.of(schema);
        listed.setEnum(new ArrayList<>(List.of(schema.getConst())));
        listed.setConst(null);
        return listed;
    }

    private void descendContainers(Schema<?> schema, String key, String name, boolean isComponent) {
        boolean isObject = hasProperties(schema) || !Schemas.parts(schema).isEmpty();
        String value = isObject ? "_additionalProperties" : isComponent ? "_value" : "";
        String item = isComponent ? "_item" : "";
        if (schema.getAdditionalProperties() instanceof Schema) {
            schema.setAdditionalProperties(hoist((Schema<?>) schema.getAdditionalProperties(), key + value, name == null ? null : name + value));
        }
        if (schema.getPropertyNames() != null) {
            schema.setPropertyNames(hoist(schema.getPropertyNames(), key + "_key", suffixed(name, "key")));
        }
        if (schema.getPatternProperties() != null) {
            schema.getPatternProperties().replaceAll((pattern, inner) -> hoist(inner, key + value, name == null ? null : name + value));
        }
        if (schema.getItems() != null) {
            schema.setItems((Schema) hoist(schema.getItems(), key + item, name == null ? null : name + item));
        }
        if (schema.getPrefixItems() != null) {
            List<Schema> positions = (List) new ArrayList<>(schema.getPrefixItems());
            for (int index = 0; index < positions.size(); index++) {
                String position = "_item" + (index + 1);
                positions.set(index, hoist(positions.get(index), key + position, name == null ? null : name + position));
            }
            schema.setPrefixItems((List) positions);
        }
    }

    private void setMembers(Schema<?> union, List<Schema> members) {
        if (union.getOneOf() != null && !union.getOneOf().isEmpty()) {
            ((Schema) union).setOneOf(members);
        } else {
            ((Schema) union).setAnyOf(members);
        }
    }

    private void nameMembers(Schema<?> union, String key, String name) {
        MemberNames names = new MemberNames(schemas, union, key, name);
        List<Schema> members = new ArrayList<>();
        for (Schema<?> member : schemas.members(union)) {
            members.add(nameMember(member, names.of(member)));
        }
        if (schemas.isNullable(union)) {
            union.setNullable(true);
        }
        setMembers(union, members);
    }

    private Schema<?> nameMember(Schema<?> member, MemberNames.Name name) {
        Schemas.Kind kind = schemas.kind(member);
        if (member.get$ref() != null) {
            boolean isWrapped = schemas.classKey(member) == null || schemas.resolvedKind(member) == Schemas.Kind.ENUM;
            if (isWrapped) {
                Schemas.extend(member, Schemas.WRAPPER, name.key);
                Schemas.extend(member, Schemas.NAME, name.given);
            }
            return member;
        }
        boolean isFixed = kind != Schemas.Kind.OBJECT && schemas.fixedValue(member) != null;
        if (isFixed || !kind.hasClass() || kind == Schemas.Kind.ENUM) {
            Schema<?> content = isFixed
                    ? member
                    : hoist(member, name.key + "_value", (name.given == null ? name.key : name.given) + "_value");
            Schemas.extend(content, Schemas.WRAPPER, name.key);
            Schemas.extend(content, Schemas.NAME, name.given);
            Schemas.extend(content, Schemas.NUMBERED, name.given == null);
            return content;
        }
        Schema<?> reference = hoist(unwrapOnlyObject(member), name.key, name.given);
        if (name.given == null) {
            Schemas.extend(schemas.target(reference), Schemas.NUMBERED, true);
        }
        return reference;
    }

    private Schema<?> unwrapOnlyObject(Schema<?> member) {
        boolean isWrapper = schemas.kind(member) == Schemas.Kind.OBJECT && member.getProperties().size() == 1
                && member.getAdditionalProperties() == null;
        if (!isWrapper) {
            return member;
        }
        Map.Entry<String, Schema> only = member.getProperties().entrySet().iterator().next();
        Schema<?> content = only.getValue();
        boolean isUnnamedObject = content.get$ref() == null && schemas.kind(content) == Schemas.Kind.OBJECT
                && schemas.required(member).contains(only.getKey()) && !schemas.isNullable(content);
        if (!isUnnamedObject) {
            return member;
        }
        Schema<?> unwrapped = SchemaCopy.of(content);
        unwrapped.setDescription(member.getDescription() == null ? content.getDescription() : member.getDescription());
        Schemas.extend(unwrapped, Schemas.WRAPPED_IN, only.getKey());
        return unwrapped;
    }

    private void giveMembersTheFields(Schema<?> union, String key, String name) {
        MemberNames names = new MemberNames(schemas, union, key, name);
        Selection selection = new Selection(schemas, union);
        Schema<?> base = baseOf(union);
        List<Schema> members = new ArrayList<>();
        Map<String, String> renamed = new LinkedHashMap<>();
        for (Schema<?> member : schemas.members(union)) {
            String memberKey = Schemas.keyOf(member);
            if (memberKey != null && key.equals(Schemas.extension(schemas.target(member), Schemas.EXTENDS))) {
                members.add(member);
                continue;
            }
            MemberNames.Name memberName = names.of(member);
            if (!selection.jsonTypes(member).contains("object")) {
                members.add(nameMember(SchemaCopy.of(member), memberName));
                continue;
            }
            Schema combined = new JsonSchema();
            List<Schema> parts = new ArrayList<>((List) Schemas.parts(union));
            if (base != null) {
                parts.add(base);
            }
            parts.add(member);
            combined.setAllOf(parts);
            Schemas.extend(combined, Schemas.EXTENDS, key);
            if (memberKey != null) {
                Schemas.extend(combined, Schemas.TAG_NAME, tagNameOf(memberKey));
            }
            Schema<?> reference = hoist(combined, memberName.key, memberName.given);
            if (memberKey != null) {
                renamed.put(memberKey, reference.get$ref());
            } else if (memberName.given == null) {
                Schemas.extend(schemas.target(reference), Schemas.NUMBERED, true);
            }
            members.add(reference);
        }
        if (!Schemas.mapping(union).isEmpty()) {
            union.setDiscriminator(new io.swagger.v3.oas.models.media.Discriminator()
                    .propertyName(union.getDiscriminator().getPropertyName())
                    .mapping(new LinkedHashMap<>(union.getDiscriminator().getMapping())));
            union.getDiscriminator().getMapping().replaceAll((value, target) -> renamed.getOrDefault(Schemas.keyOf(target), target));
        }
        if (schemas.isNullable(union)) {
            union.setNullable(true);
        }
        setMembers(union, members);
    }

    private String tagNameOf(String key) {
        String tagName = Schemas.extension(schemas.target(Schemas.referTo(key)), Schemas.TAG_NAME);
        return tagName == null ? key : tagName;
    }

    private void prepareSharedParts() {
        Components components = openAPI.getComponents();
        if (components.getRequestBodies() != null) {
            components.getRequestBodies().forEach((key, body) -> prepareBody(body, withRole(key, "request")));
        }
        if (components.getResponses() != null) {
            components.getResponses().forEach((key, response) -> prepareContent(response.getContent(), withRole(key, "response")));
        }
        if (components.getParameters() != null) {
            components.getParameters().forEach((key, parameter) -> prepareParameter(parameter, withRole(key, "parameter")));
        }
    }

    private static String withRole(String key, String role) {
        return key.toLowerCase(Locale.ROOT).endsWith(role) ? key : key + "_" + role;
    }

    private void prepareOperation(Operations.Entry entry) {
        Operation operation = entry.getOperation();
        if (operation.getOperationId() == null || operation.getOperationId().isBlank()) {
            operation.setOperationId(derivedOperationId(entry.getPath(), entry.getMethod()));
        }
        String id = operation.getOperationId();
        if (operation.getParameters() != null) {
            operation.getParameters().forEach(parameter -> prepareParameter(parameter, id + "_" + parameter.getName()));
        }
        prepareBody(operation.getRequestBody(), id + "_request");
        prepareResponses(operation.getResponses(), id);
    }

    static String derivedOperationId(String path, String method) {
        String words = Arrays.stream(AsciiWords.of(path + "/" + method.toLowerCase(Locale.ROOT)).split("[^A-Za-z0-9]+"))
                .filter(word -> !word.isEmpty())
                .map(StringUtils::capitalize)
                .collect(Collectors.joining());
        return org.openapitools.codegen.utils.StringUtils.camelize(path.equals("/") ? "root" + words : words, org.openapitools.codegen.utils.CamelizeOption.LOWERCASE_FIRST_LETTER);
    }

    private void prepareResponses(ApiResponses responses, String id) {
        if (responses == null) {
            return;
        }
        long successes = responses.keySet().stream().filter(Statuses::isSuccess).count();
        responses.forEach((status, response) -> {
            boolean isOnlySuccess = successes == 1 && Statuses.isSuccess(status) || successes == 0 && status.equals("default");
            String role = isOnlySuccess ? "" : "_" + Statuses.nameOf(status);
            if (response.get$ref() == null) {
                prepareContent(response.getContent(), id + role + "_response");
            }
        });
    }

    private void prepareBody(RequestBody body, String key) {
        if (body != null && body.get$ref() == null) {
            preferMultipartForFiles(body.getContent());
            leaveFieldsRaw(body.getContent());
            prepareContent(body.getContent(), key);
        }
    }

    private void preferMultipartForFiles(Content content) {
        if (content == null) {
            return;
        }
        content.entrySet().stream()
                .filter(entry -> MediaTypes.isUpload(entry.getKey(), entry.getValue().getSchema(), schemas))
                .findFirst()
                .ifPresent(upload -> content.entrySet().removeIf(entry -> !entry.getKey().equals(upload.getKey())
                        && upload.getValue().getSchema().equals(entry.getValue().getSchema())));
    }

    private void leaveFieldsRaw(Content content) {
        if (content == null) {
            return;
        }
        content.forEach((name, form) -> {
            boolean isMultipart = MediaTypes.isMultipartForm(name);
            boolean isForm = isMultipart || MediaTypes.isUrlEncodedForm(name);
            if (!isForm || form.getSchema() == null || form.getEncoding() == null) {
                return;
            }
            Map<String, Schema> raw = rawFieldsOf(form, isMultipart);
            if (raw.isEmpty()) {
                return;
            }
            Schema<?> shared = schemas.target(form.getSchema());
            String key = schemas.classKey(form.getSchema());
            Schema own = SchemaCopy.of(shared);
            if (own.getExtensions() != null) {
                own.getExtensions().keySet().removeIf(mark -> ((String) mark).startsWith("x-dart-") && !mark.equals(Schemas.NOTES));
            }
            if (key != null) {
                Schemas.extend(own, Schemas.TAG_NAME, tagNameOf(key));
            }
            Map<String, Schema> properties = own.getProperties() == null ? new LinkedHashMap<>() : own.getProperties();
            properties.putAll(raw);
            own.setProperties(properties);
            form.setSchema(own);
        });
    }

    private Map<String, Schema> rawFieldsOf(MediaType form, boolean isMultipart) {
        Map<String, Schema<?>> properties = schemas.properties(form.getSchema());
        Map<String, Schema> raw = new LinkedHashMap<>();
        form.getEncoding().forEach((name, encoding) -> {
            boolean isLabelled = properties.containsKey(name) && MediaTypes.isOne(encoding.getContentType())
                    && !MediaTypes.isJson(encoding.getContentType()) && !OperationBuilder.isStyled(encoding);
            Schema<?> field = isLabelled ? rawField(properties.get(name), encoding.getContentType(), isMultipart) : null;
            if (field != null) {
                raw.put(name, field);
            }
        });
        return raw;
    }

    private Schema<?> rawField(Schema<?> field, String mediaType, boolean isMultipart) {
        Schema<?> resolved = schemas.resolved(field);
        Schema<?> items = Schemas.itemsOf(resolved);
        if (items != null) {
            Schema<?> item = rawField(items, mediaType, isMultipart);
            if (item == null) {
                return null;
            }
            Schema list = SchemaCopy.of(resolved);
            list.setItems(item);
            useAs(field, resolved, list);
            return list;
        }
        boolean isWritable = !new Selection(schemas, field).jsonTypes(field).contains("object") && schemas.kind(resolved) != Schemas.Kind.TUPLE;
        if (isWritable) {
            return null;
        }
        MediaTypes.Format format = MediaTypes.formatOf(mediaType, field, schemas);
        boolean isFile = isMultipart && format != MediaTypes.Format.XML && format != MediaTypes.Format.TEXT;
        Schema raw = new JsonSchema();
        raw.setTypes(new LinkedHashSet<>(Set.of("string")));
        raw.setFormat(isFile ? "binary" : null);
        useAs(field, resolved, raw);
        Schemas.extend(raw, Schemas.RAW_FORM, isFile ? RawPart.Form.UPLOAD_FILE_SENT_AS_GIVEN : RawPart.Form.STRING_SENT_AS_GIVEN);
        Schemas.extend(raw, Schemas.RAW_MEDIA_TYPE, mediaType);
        Schemas.extend(raw, Schemas.RAW_FORMAT, format);
        return raw;
    }

    private void useAs(Schema<?> field, Schema<?> resolved, Schema raw) {
        raw.setNullable(schemas.isNullable(field) ? true : null);
        raw.setDescription(field.getDescription() == null ? resolved.getDescription() : field.getDescription());
        raw.setDeprecated(field.getDeprecated());
        raw.setReadOnly(Schemas.either(field, resolved, Schema::getReadOnly));
        raw.setWriteOnly(Schemas.either(field, resolved, Schema::getWriteOnly));
    }

    private void prepareParameter(Parameter parameter, String key) {
        if (parameter.get$ref() != null) {
            return;
        }
        if (parameter.getSchema() != null) {
            parameter.setSchema(hoist(parameter.getSchema(), key, null));
        }
        prepareContent(parameter.getContent(), key);
    }

    private void prepareContent(Content content, String key) {
        prepareContent(content, key, null);
    }

    private void prepareContent(Content content, String key, String name) {
        if (content == null || content.isEmpty()) {
            return;
        }
        Map.Entry<String, MediaType> preferred = MediaTypes.preferred(content);
        Schema<?> original = preferred.getValue().getSchema();
        Set<String> sharing = content.entrySet().stream()
                .filter(entry -> entry.getValue() != null && Objects.equals(entry.getValue().getSchema(), original))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
        Schema<?> replacement = hoist(original, key, name);
        content.forEach((offered, mediaType) -> {
            if (mediaType != null && mediaType.getSchema() != null) {
                String form = "_as_" + MediaTypes.nameOf(offered);
                mediaType.setSchema(sharing.contains(offered)
                        ? replacement
                        : hoist(mediaType.getSchema(), key + form, name == null ? null : name + form));
            }
        });
    }

    private void prepareReceived() {
        for (Received.Message message : Received.all(openAPI)) {
            RequestBody body = message.getOperation().getRequestBody();
            if (body != null && body.get$ref() == null) {
                prepareContent(body.getContent(), message.getKey(), message.getName());
            }
        }
    }
}
