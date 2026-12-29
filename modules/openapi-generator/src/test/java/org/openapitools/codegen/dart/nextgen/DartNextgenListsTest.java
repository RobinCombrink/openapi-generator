package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenListsTest {

    private static DartModel bedWith(String property) {
        return GeneratedPackage.from(
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths: {}",
                "components: {schemas: {Bed: {type: object, properties: {rows: " + property + "}}}}").model("Bed");
    }

    @Test
    public void readsAnythingFromAListWhoseFirstPositionsDifferFromTheRest() {
        // given
        String rows = "{type: array, prefixItems: [{type: string}], items: {type: integer}}";

        // when
        DartModel bed = bedWith(rows);

        // then
        assertThat(bed.getFields()).extracting(field -> field.getType().getSource()).containsExactly("List<Object?>?");
    }

    @Test
    public void readsAnythingFromAChoiceOfAListOfAnything() {
        // given
        String rows = "{oneOf: [{type: array}, {type: array, items: {type: integer}}]}";

        // when
        DartModel bed = bedWith(rows);

        // then
        assertThat(bed.getFields()).extracting(field -> field.getType().getSource()).containsExactly("List<Object?>?");
    }
}
