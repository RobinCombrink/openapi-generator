package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@SuppressWarnings({"rawtypes", "unchecked"})
final class TagValues {

    private final Schemas schemas;
    private final Map<String, Map<String, Set<Object>>> valuesByClass = new LinkedHashMap<>();

    TagValues(Schemas schemas) {
        this.schemas = schemas;
    }

    void assign() {
        for (Schema<?> union : new ArrayList<>(schemas.components().values())) {
            if (union.get$ref() != null || Schemas.choices(union).isEmpty() || schemas.kind(union) != Schemas.Kind.UNION) {
                continue;
            }
            Selection selection = new Selection(schemas, union);
            if (selection.getTag() != null) {
                selection.getObjects().forEach(member -> assign(member, selection.getTag(), selection.valuesOf(member), 0));
            }
        }
        valuesByClass.forEach(this::keep);
    }

    private void assign(Schema<?> member, String tag, List<Object> values, int depth) {
        String key = schemas.classKey(member);
        if (key == null || depth > 20) {
            return;
        }
        Schema<?> schema = schemas.components().get(key);
        if (schemas.kind(schema) == Schemas.Kind.UNION) {
            Selection inner = new Selection(schemas, schema);
            if (!tag.equals(inner.getTag())) {
                inner.getObjects().forEach(leaf -> assign(leaf, tag, values, depth + 1));
            }
            return;
        }
        valuesByClass.computeIfAbsent(key, any -> new LinkedHashMap<>())
                .computeIfAbsent(tag, any -> new LinkedHashSet<>())
                .addAll(values);
    }

    private void keep(String key, Map<String, Set<Object>> valuesByTag) {
        Schema<?> schema = schemas.components().get(key);
        Map<String, Object> written = new LinkedHashMap<>();
        valuesByTag.forEach((tag, values) -> {
            if (values.size() == 1) {
                written.put(tag, values.iterator().next());
            } else {
                limitTo(schema, key, tag, values);
            }
        });
        Schemas.extend(schema, Schemas.TAGS, written);
    }

    private void limitTo(Schema<?> schema, String key, String tag, Set<Object> values) {
        Schema<?> declared = schemas.properties(schema).get(tag);
        boolean isListed = declared != null && new LinkedHashSet<>(schemas.listedValues(schemas.resolved(declared))).equals(values);
        Map<String, Schema> properties = schema.getProperties() == null ? new LinkedHashMap<>() : (Map) schema.getProperties();
        if (!isListed) {
            Schema listed = new JsonSchema();
            listed.setTypes(new LinkedHashSet<>(Set.of(Schemas.typeOf(values.iterator().next()))));
            listed.setEnum(new ArrayList<>(values));
            String enumKey = key + "_" + tag + "_value";
            String name = Schemas.extension(schema, Schemas.NAME);
            Schemas.extend(listed, Schemas.NAME, (name == null ? key : name) + "_" + tag);
            schemas.components().put(enumKey, listed);
            properties.put(tag, Schemas.referTo(enumKey));
            schema.setProperties((Map) properties);
        }
        Set<String> required = new LinkedHashSet<>(schema.getRequired() == null ? List.of() : schema.getRequired());
        required.add(tag);
        schema.setRequired(new ArrayList<>(required));
    }
}
