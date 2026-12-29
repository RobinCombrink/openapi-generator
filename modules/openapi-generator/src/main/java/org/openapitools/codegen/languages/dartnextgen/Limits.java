package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.media.Schema;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RequiredArgsConstructor
final class Limits {

    private static final BigDecimal LARGEST_EXACT = new BigDecimal("9007199254740992");

    private final Schemas schemas;

    List<DartModel.Entry> of(String name, Schema<?> schema) {
        List<DartModel.Entry> entries = new ArrayList<>();
        collect(entries, name, schema, 0);
        return entries;
    }

    private void collect(List<DartModel.Entry> entries, String name, Schema<?> schema, int depth) {
        Schema<?> resolved = schemas.resolved(schema);
        String source = sourceOf(resolved);
        if (source != null) {
            entries.add(new DartModel.Entry(name, source));
        }
        if (depth > 5) {
            return;
        }
        Schemas.Kind kind = schemas.kind(resolved);
        if (kind == Schemas.Kind.LIST && Schemas.itemsOf(resolved) != null) {
            collect(entries, name + "Item", Schemas.itemsOf(resolved), depth + 1);
        }
        if (kind == Schemas.Kind.MAP && resolved.getAdditionalProperties() instanceof Schema) {
            collect(entries, name + "Value", (Schema<?>) resolved.getAdditionalProperties(), depth + 1);
        }
    }

    private String sourceOf(Schema<?> schema) {
        Map<String, String> limits = new LinkedHashMap<>();
        switch (schemas.kind(schema)) {
            case STRING:
                put(limits, "minLength", schema.getMinLength());
                put(limits, "maxLength", schema.getMaxLength());
                if (schema.getPattern() != null) {
                    limits.put("pattern", DartSource.literal(schema.getPattern()));
                }
                return source("TextLimits", limits);
            case INTEGER:
            case NUMBER:
                boolean isAboveMinimum = Boolean.TRUE.equals(schema.getExclusiveMinimum());
                boolean isBelowMaximum = Boolean.TRUE.equals(schema.getExclusiveMaximum());
                put(limits, isAboveMinimum ? "exclusiveMinimum" : "minimum", schema.getMinimum());
                put(limits, "exclusiveMinimum", schema.getExclusiveMinimumValue());
                put(limits, isBelowMaximum ? "exclusiveMaximum" : "maximum", schema.getMaximum());
                put(limits, "exclusiveMaximum", schema.getExclusiveMaximumValue());
                put(limits, "multipleOf", schema.getMultipleOf());
                return source("NumberLimits", limits);
            case LIST:
            case TUPLE:
                put(limits, "minItems", schema.getMinItems());
                put(limits, "maxItems", schema.getMaxItems());
                return source("ItemLimits", limits);
            case MAP:
                put(limits, "minProperties", schema.getMinProperties());
                put(limits, "maxProperties", schema.getMaxProperties());
                return source("PropertyLimits", limits);
            default:
                return null;
        }
    }

    private static void put(Map<String, String> limits, String name, Integer value) {
        if (value != null) {
            limits.put(name, value.toString());
        }
    }

    private static void put(Map<String, String> limits, String name, BigDecimal value) {
        if (value != null) {
            limits.put(name, number(value));
        }
    }

    static String number(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() > 0) {
            return stripped.toPlainString();
        }
        boolean isExact = stripped.abs().compareTo(LARGEST_EXACT) <= 0;
        return stripped.toPlainString() + (isExact ? "" : ".0");
    }

    private static String source(String type, Map<String, String> limits) {
        return limits.isEmpty()
                ? null
                : type + limits.entrySet().stream()
                .map(limit -> limit.getKey() + ": " + limit.getValue())
                .collect(Collectors.joining(", ", "(", ")"));
    }
}
