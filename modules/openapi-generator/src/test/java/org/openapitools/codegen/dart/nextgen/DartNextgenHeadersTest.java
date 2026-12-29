package org.openapitools.codegen.dart.nextgen;

import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenHeadersTest {

    private static String headersOf(String one, String other) {
        return GeneratedPackage.from(
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds:",
                "    get:",
                "      operationId: getBed",
                "      responses:",
                "        '200': {description: One, headers: {X-Left: {schema: {type: " + one + "}}}}",
                "        '404': {description: None, headers: {X-Left: {schema: {type: " + other + "}}}}"
        ).getFiles().get("lib/src/runtime/api_headers.dart");
    }

    @Test
    public void readsAHeaderDescribedAsAnIntegerAndAsANumberAsANum() {
        // given
        String one = "integer";
        String other = "number";

        // when
        String headers = headersOf(one, other);

        // then
        assertThat(headers).contains("num? get xLeft");
    }

    @Test
    public void readsAHeaderAlwaysDescribedAsAnIntegerAsAnInt() {
        // given
        String integer = "integer";

        // when
        String headers = headersOf(integer, integer);

        // then
        assertThat(headers).contains("int? get xLeft");
    }
}
