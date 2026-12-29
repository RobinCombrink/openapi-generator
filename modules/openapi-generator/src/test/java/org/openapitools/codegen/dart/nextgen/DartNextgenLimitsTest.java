package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.testng.annotations.Test;

import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenLimitsTest {

    private static Map<String, String> limitsOf(String version, String properties) {
        return GeneratedPackage.from(
                        "openapi: " + version,
                        "info: {title: Test, version: 1.0.0}",
                        "paths: {}",
                        "components: {schemas: {Bed: {type: object, properties: " + properties + "}}}")
                .model("Bed").getLimits().stream()
                .collect(Collectors.toMap(DartModel.Entry::getName, DartModel.Entry::getValue));
    }

    @Test
    public void readsALimitThatOpenApi30SaysIsExclusive() {
        // given
        String properties = "{above: {type: integer, minimum: 1, exclusiveMinimum: true}, below: {type: integer, maximum: 9, exclusiveMaximum: true}, "
                + "between: {type: integer, minimum: 1, exclusiveMinimum: false, maximum: 9, exclusiveMaximum: false}}";

        // when
        Map<String, String> limits = limitsOf("3.0.3", properties);

        // then
        assertThat(limits)
                .containsEntry("above", "NumberLimits(exclusiveMinimum: 1)")
                .containsEntry("below", "NumberLimits(exclusiveMaximum: 9)")
                .containsEntry("between", "NumberLimits(minimum: 1, maximum: 9)");
    }

    @Test
    public void givesTheLimitsOfTheItemsOfAList() {
        // given
        String properties = "{names: {type: array, maxItems: 3, items: {type: string, maxLength: 5}}}";

        // when
        Map<String, String> limits = limitsOf("3.1.0", properties);

        // then
        assertThat(limits)
                .containsEntry("names", "ItemLimits(maxItems: 3)")
                .containsEntry("namesItem", "TextLimits(maxLength: 5)");
    }

    @Test
    public void givesTheLimitsOfTheValuesOfAMap() {
        // given
        String properties = "{sizes: {type: object, maxProperties: 3, additionalProperties: {type: integer, minimum: 2}}}";

        // when
        Map<String, String> limits = limitsOf("3.1.0", properties);

        // then
        assertThat(limits)
                .containsEntry("sizes", "PropertyLimits(maxProperties: 3)")
                .containsEntry("sizesValue", "NumberLimits(minimum: 2)");
    }
}
