package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenExtensionTypesTest {

    private static final String[] HEAD = {
            "openapi: 3.1.0",
            "info: {title: Test, version: 1.0.0}",
            "paths: {}",
            "components:",
            "  schemas:",
    };

    private static GeneratedPackage withExtensionTypes(String... schemas) {
        String[] document = Stream.concat(Stream.of(HEAD), Stream.of(schemas).map(schema -> "    " + schema)).toArray(String[]::new);
        return GeneratedPackage.from(configurator -> configurator.addAdditionalProperty("useExtensionTypes", true), document);
    }

    @Test
    public void comparesTheBytesAnExtensionTypeHolds() {
        // given
        String print = "Thumbprint: {type: string, contentEncoding: base64}";
        String photo = "Photo: {type: object, properties: {print: {$ref: '#/components/schemas/Thumbprint'}}}";

        // when
        String source = withExtensionTypes(print, photo).getFiles().get("lib/src/model/photo.dart");

        // then
        assertThat(source).contains("deepEquality.equals(other.print, print)").contains("deepEquality.hash(print)");
    }

    @Test
    public void readsADefaultIntoTheValueAnExtensionTypeHolds() {
        // given
        String day = "Day: {type: string, format: date}";
        String rows = "Rows: {type: integer}";
        String bed = "Bed: {type: object, properties: {"
                + "day: {allOf: [{$ref: '#/components/schemas/Day'}], default: '2024-01-30'}, "
                + "rows: {allOf: [{$ref: '#/components/schemas/Rows'}], default: 3}}}";

        // when
        List<String> defaults = withExtensionTypes(day, rows, bed).object("Bed").getFields().stream()
                .map(DartField::getDefaultValue).collect(Collectors.toList());

        // then
        assertThat(defaults).containsExactly("Day.fromJson('2024-01-30')", "const Rows(3)");
    }
}
