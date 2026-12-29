package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.testng.annotations.Test;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenAllOfTest {

    private static final String[] HEAD = {
            "openapi: 3.1.0",
            "info: {title: Test, version: 1.0.0}",
            "paths: {}",
            "components:",
            "  schemas:",
    };

    private static DartModel bedOf(String... schemas) {
        return GeneratedPackage.from(Stream.concat(Stream.of(HEAD), Stream.of(schemas).map(schema -> "    " + schema))
                .toArray(String[]::new)).model("Bed");
    }

    @Test
    public void keepsTheTypeOfAPropertyALaterPartOnlyDescribes() {
        // given
        String described = "Bed: {allOf: [{type: object, properties: {row: {type: integer}}}, "
                + "{properties: {row: {description: The row}}}]}";
        String describedBeside = "Bed: {allOf: [{type: object, properties: {row: {type: integer}}}], "
                + "properties: {row: {description: The row}}}";

        for (String bed : new String[]{described, describedBeside}) {
            // when
            DartModel model = bedOf(bed);

            // then
            assertThat(model.getFields()).extracting(field -> field.getType().getSource()).containsExactly("int?");
        }
    }
}
