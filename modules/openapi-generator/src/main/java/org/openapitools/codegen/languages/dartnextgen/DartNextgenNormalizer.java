package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.OpenAPI;
import org.openapitools.codegen.OpenAPINormalizer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DartNextgenNormalizer extends OpenAPINormalizer {

    public static final String USE_ONE_OF_FOR_ANY_OF = "USE_ONE_OF_FOR_ANY_OF";

    private static final List<String> RULES_THAT_LOSE_SHAPES = List.of(
            "SIMPLIFY_ONEOF_ANYOF", "SIMPLIFY_BOOLEAN_ENUM", "SIMPLIFY_ONEOF_ANYOF_ENUM",
            "REFACTOR_ALLOF_WITH_PROPERTIES_ONLY");
    private static final Set<String> NOT_CHOSEN_BY_THE_USER = Set.of(
            "NORMALIZER_CLASS", "NORMALIZE_31SPEC", USE_ONE_OF_FOR_ANY_OF);

    private final boolean treatsAnyOfAsOneOf;
    private final boolean hasChosenRules;

    public DartNextgenNormalizer(OpenAPI openAPI, Map<String, String> inputRules) {
        super(openAPI, inputRules);
        this.treatsAnyOfAsOneOf = Boolean.parseBoolean(inputRules.get(USE_ONE_OF_FOR_ANY_OF));
        this.hasChosenRules = inputRules.keySet().stream().anyMatch(rule -> !NOT_CHOSEN_BY_THE_USER.contains(rule));
    }

    @Override
    public void processRules(Map<String, String> inputRules) {
        Map<String, String> rules = new HashMap<>(inputRules);
        RULES_THAT_LOSE_SHAPES.forEach(rule -> rules.putIfAbsent(rule, "false"));
        rules.put("NORMALIZE_31SPEC", "false");
        rules.remove(USE_ONE_OF_FOR_ANY_OF);
        super.processRules(rules);
    }

    @Override
    protected void normalize() {
        if (hasChosenRules) {
            super.normalize();
        }
        new Preparation(openAPI, treatsAnyOfAsOneOf).run();
    }
}
