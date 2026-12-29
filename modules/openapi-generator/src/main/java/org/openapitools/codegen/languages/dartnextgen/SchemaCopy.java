package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.media.Discriminator;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

@SuppressWarnings({"rawtypes", "unchecked"})
final class SchemaCopy {

    private SchemaCopy() {
    }

    static Schema<?> of(Schema<?> source) {
        return of(source, UnaryOperator.identity());
    }

    static Schema<?> deep(Schema<?> source) {
        return of(source, SchemaCopy::deep);
    }

    static Schema<?> of(Schema<?> source, UnaryOperator<Schema<?>> child) {
        Schema copy = new JsonSchema();
        copyRules(source, copy);
        copyMarks(source, copy);
        copyChildren(source, copy, child);
        return copy;
    }

    private static void copyRules(Schema source, Schema copy) {
        copy.set$ref(source.get$ref());
        copy.set$dynamicRef(source.get$dynamicRef());
        copy.setType(source.getType());
        copy.setTypes(source.getTypes());
        copy.setFormat(source.getFormat());
        copy.setEnum(source.getEnum() == null ? null : new ArrayList<>(source.getEnum()));
        copy.setConst(source.getConst());
        copy.setNullable(source.getNullable());
        copy.setRequired(source.getRequired() == null ? null : new ArrayList<>(source.getRequired()));
        copy.setMinLength(source.getMinLength());
        copy.setMaxLength(source.getMaxLength());
        copy.setPattern(source.getPattern());
        copy.setMinimum(source.getMinimum());
        copy.setMaximum(source.getMaximum());
        copy.setExclusiveMinimum(source.getExclusiveMinimum());
        copy.setExclusiveMaximum(source.getExclusiveMaximum());
        copy.setExclusiveMinimumValue(source.getExclusiveMinimumValue());
        copy.setExclusiveMaximumValue(source.getExclusiveMaximumValue());
        copy.setMultipleOf(source.getMultipleOf());
        copy.setMinItems(source.getMinItems());
        copy.setMaxItems(source.getMaxItems());
        copy.setUniqueItems(source.getUniqueItems());
        copy.setMinProperties(source.getMinProperties());
        copy.setMaxProperties(source.getMaxProperties());
        copy.setMinContains(source.getMinContains());
        copy.setMaxContains(source.getMaxContains());
        copy.setContentEncoding(source.getContentEncoding());
        copy.setContentMediaType(source.getContentMediaType());
        copy.setDependentRequired(source.getDependentRequired());
        copy.setBooleanSchemaValue(source.getBooleanSchemaValue());
    }

    private static void copyMarks(Schema source, Schema copy) {
        copy.setName(source.getName());
        copy.setTitle(source.getTitle());
        copy.setDescription(source.getDescription());
        copy.setDefault(source.getDefault());
        copy.setReadOnly(source.getReadOnly());
        copy.setWriteOnly(source.getWriteOnly());
        copy.setDeprecated(source.getDeprecated());
        if (source.getExampleSetFlag()) {
            copy.setExample(source.getExample());
        }
        copy.setExamples(source.getExamples());
        copy.setExternalDocs(source.getExternalDocs());
        copy.setXml(source.getXml());
        copy.setExtensions(source.getExtensions() == null ? null : new LinkedHashMap<>(source.getExtensions()));
    }

    private static void copyChildren(Schema source, Schema copy, UnaryOperator<Schema<?>> child) {
        copy.setProperties(mapped(source.getProperties(), child));
        copy.setPatternProperties(mapped(source.getPatternProperties(), child));
        copy.setAllOf(listed(source.getAllOf(), child));
        copy.setAnyOf(listed(source.getAnyOf(), child));
        copy.setOneOf(listed(source.getOneOf(), child));
        copy.setPrefixItems(listed(source.getPrefixItems(), child));
        copy.setItems(source.getItems() == null ? null : child.apply(source.getItems()));
        copy.setPropertyNames(source.getPropertyNames() == null ? null : child.apply(source.getPropertyNames()));
        copy.setAdditionalProperties(source.getAdditionalProperties() instanceof Schema
                ? child.apply((Schema<?>) source.getAdditionalProperties())
                : source.getAdditionalProperties());
        copy.setNot(source.getNot());
        copy.setIf(source.getIf());
        copy.setThen(source.getThen());
        copy.setElse(source.getElse());
        copy.setContains(source.getContains());
        copy.setContentSchema(source.getContentSchema());
        copy.setDependentSchemas(source.getDependentSchemas());
        copy.setUnevaluatedItems(source.getUnevaluatedItems());
        copy.setUnevaluatedProperties(source.getUnevaluatedProperties());
        copy.setDiscriminator(copyOf(source.getDiscriminator()));
    }

    private static Discriminator copyOf(Discriminator source) {
        return source == null
                ? null
                : new Discriminator().propertyName(source.getPropertyName())
                .mapping(source.getMapping() == null ? null : new LinkedHashMap<>(source.getMapping()));
    }

    private static Map<String, Schema> mapped(Map<String, Schema> source, UnaryOperator<Schema<?>> child) {
        if (source == null) {
            return null;
        }
        Map<String, Schema> copy = new LinkedHashMap<>();
        source.forEach((name, schema) -> copy.put(name, child.apply(schema)));
        return copy;
    }

    private static List<Schema> listed(List<Schema> source, UnaryOperator<Schema<?>> child) {
        if (source == null) {
            return null;
        }
        List<Schema> copy = new ArrayList<>();
        source.forEach(schema -> copy.add(child.apply(schema)));
        return copy;
    }
}
