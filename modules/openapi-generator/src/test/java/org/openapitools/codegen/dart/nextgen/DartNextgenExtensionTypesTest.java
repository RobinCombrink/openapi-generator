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
}
