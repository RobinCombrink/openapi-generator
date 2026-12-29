package org.openapitools.codegen.languages.dartnextgen;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.models.SpecVersion;
import io.swagger.v3.oas.models.media.Schema;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@SuppressWarnings({"rawtypes", "unchecked"})
final class Notes {

    private Notes() {
    }

    static List<String> of(Schema<?> schema) {
        List<String> notes = new ArrayList<>(ofFields(schema));
        if (schema.getContains() != null) {
            notes.add("The list must contain an item like " + code(schema.getContains()) + ", which is not checked.");
        }
        if (schema.getDependentRequired() != null) {
            schema.getDependentRequired().forEach((property, needed) ->
                    notes.add("Where `" + property + "` is set, " + quoted((List<String>) needed) + " must be set too, which is not checked."));
        }
        keyword(notes, "if", schema.getIf());
        keyword(notes, "then", schema.getThen());
        keyword(notes, "else", schema.getElse());
        keyword(notes, "not", schema.getNot());
        keyword(notes, "unevaluatedItems", schema.getUnevaluatedItems());
        keyword(notes, "unevaluatedProperties", schema.getUnevaluatedProperties());
        keyword(notes, "contentSchema", schema.getContentSchema());
        if (schema.getDependentSchemas() != null) {
            schema.getDependentSchemas().forEach((property, rule) -> keyword(notes, "dependentSchemas` of `" + property, (Schema<?>) rule));
        }
        return notes;
    }

    static List<String> ofFields(Schema<?> schema) {
        return Schemas.isRuleAboutFields(schema) ? List.of(ruleAboutFields(schema)) : List.of();
    }

    static List<String> given(Schema<?> schema) {
        List<String> given = Schemas.extension(schema, Schemas.NOTES);
        return given == null ? List.of() : given;
    }

    private static void keyword(List<String> notes, String name, Schema<?> rule) {
        if (rule != null) {
            notes.add("The document also states `" + name + "`: " + code(rule) + ", which is not checked.");
        }
    }

    private static String code(Schema<?> rule) {
        ObjectMapper mapper = rule.getSpecVersion() == SpecVersion.V31 ? Json31.mapper() : Json.mapper();
        return "`" + mapper.convertValue(rule, com.fasterxml.jackson.databind.JsonNode.class).toString().replace("`", "'") + "`";
    }

    private static String ruleAboutFields(Schema<?> schema) {
        boolean isOneOf = schema.getOneOf() != null && !schema.getOneOf().isEmpty();
        String groups = Schemas.choices(schema).stream()
                .map(choice -> quoted((List<String>) choice.getRequired()))
                .collect(Collectors.joining(", or "));
        return (isOneOf ? "Exactly one of these must be set: " : "At least one of these must be set: ") + groups + ".";
    }

    private static String quoted(List<String> names) {
        return names.stream().map(name -> "`" + name + "`").collect(Collectors.joining(" and "));
    }
}
