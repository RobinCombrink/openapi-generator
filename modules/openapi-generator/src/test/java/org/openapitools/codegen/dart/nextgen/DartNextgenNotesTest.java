package org.openapitools.codegen.dart.nextgen;

import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenNotesTest {

    private static String bedOf(String version, String schema) {
        return GeneratedPackage.from(
                "openapi: " + version,
                "info: {title: Test, version: 1.0.0}",
                "paths: {}",
                "components: {schemas: {Bed: " + schema + "}}").getFiles().get("lib/src/model/bed.dart");
    }

    @Test
    public void quotesARuleItDoesNotCheckAsTheDocumentHasIt() {
        // given
        String properties = "{type: object, properties: {kind: {type: string}, row: {type: integer}}, ";

        // when
        String ruled = bedOf("3.1.0", properties
                + "if: {properties: {kind: {const: raised}}}, then: {properties: {row: {type: integer}}}, else: {properties: {row: false}}}");
        String forbidden = bedOf("3.0.3", properties + "not: {type: object, required: [row]}}");

        // then
        assertThat(ruled)
                .contains("`if`: `{\"properties\":{\"kind\":{\"const\":\"raised\"}}}`")
                .contains("`then`: `{\"properties\":{\"row\":{\"type\":\"integer\"}}}`")
                .contains("`else`: `{\"properties\":{\"row\":false}}`");
        assertThat(forbidden).contains("`not`: `{\"required\":[\"row\"],\"type\":\"object\"}`");
    }
}
