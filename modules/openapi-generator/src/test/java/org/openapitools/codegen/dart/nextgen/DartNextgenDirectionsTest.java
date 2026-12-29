package org.openapitools.codegen.dart.nextgen;

import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenDirectionsTest {

    private static final String HEAD = "openapi: 3.1.0\ninfo: {title: Test, version: 1.0.0}";
    private static final String BED = "    Bed: {type: object, required: [id], properties: "
            + "{id: {type: string, readOnly: true}, name: {type: string}}}";

    @Test
    public void sendsEachPositionOfAListInItsRequestForm() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /pairs:",
                "    put:",
                "      tags: [beds]",
                "      operationId: savePair",
                "      requestBody: {required: true, content: {application/json: {schema: {$ref: '#/components/schemas/Pair'}}}}",
                "      responses: {'200': {description: Saved, content: {application/json: {schema: {$ref: '#/components/schemas/Pair'}}}}}",
                "components:",
                "  schemas:",
                "    Pair: {type: object, required: [beds], properties: {beds: {type: array, minItems: 1, prefixItems: "
                        + "[{$ref: '#/components/schemas/Bed'}, {$ref: '#/components/schemas/Bed'}]}}}",
                BED,
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(document);

        // then
        assertThat(generated.getFiles().get("lib/src/model/pair.dart"))
                .contains("beds: (beds.$1.toRequest(), beds.$2?.toRequest())");
        assertThat(generated.getFiles().get("lib/src/model/pair_request.dart"))
                .contains("final (BedRequest, BedRequest?) beds;");
    }

    @Test
    public void sendsAParameterDescribedAsJsonInItsRequestForm() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /beds:",
                "    get:",
                "      tags: [beds]",
                "      operationId: findBeds",
                "      parameters: [{name: like, in: query, content: {application/json: {schema: {$ref: '#/components/schemas/Bed'}}}}]",
                "      responses: {'200': {description: One, content: {application/json: {schema: {$ref: '#/components/schemas/Bed'}}}}}",
                "components:",
                "  schemas:",
                BED,
        };

        // when
        String api = GeneratedPackage.from(document).getFiles().get("lib/src/api/beds_api.dart");

        // then
        assertThat(api).contains("ApiCall<Bed> findBeds(").contains("BedRequest? like");
    }
}
