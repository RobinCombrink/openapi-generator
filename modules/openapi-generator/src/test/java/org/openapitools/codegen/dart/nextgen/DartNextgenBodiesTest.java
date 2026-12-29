package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.testng.annotations.Test;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenBodiesTest {

    private static final String BEDS_API = "lib/src/api/beds_api.dart";
    private static final String[] SAVE_BED = {
            "openapi: 3.1.0",
            "info: {title: Test, version: 1.0.0}",
            "paths:",
            "  /beds:",
            "    post:",
            "      tags: [beds]",
            "      operationId: saveBed",
            "      responses: {'204': {description: Saved}}",
    };

    private static GeneratedPackage saving(String... content) {
        return GeneratedPackage.from(Stream.of(
                Stream.of(SAVE_BED),
                Stream.of("      requestBody:", "        required: true", "        content:"),
                Stream.of(content).map(line -> "          " + line)
        ).flatMap(lines -> lines).toArray(String[]::new));
    }

    @Test
    public void givesOneClassToASchemaRepeatedForEachMediaType() {
        // given
        String schema = "{schema: {type: object, properties: {place: {type: object, properties: {row: {type: integer}}}}}}";

        // when
        GeneratedPackage generated = saving("application/json: " + schema, "application/x-www-form-urlencoded: " + schema);

        // then
        assertThat(generated.getDocument().getModels()).extracting(DartModel::getName)
                .containsExactlyInAnyOrder("SaveBedRequest", "SaveBedRequestPlace");
        assertThat(generated.getFiles().get(BEDS_API)).doesNotContain("saveBedAsForm");
    }

    @Test
    public void givesOneClassToAWebhookRepeatedForEachMediaType() {
        // given
        String schema = "{schema: {type: object, properties: {row: {type: integer}}}}";

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "webhooks:",
                "  bedMade:",
                "    post:",
                "      requestBody:",
                "        content: {application/json: " + schema + ", application/scim+json: " + schema + "}",
                "      responses: {'204': {description: Seen}}");

        // then
        assertThat(generated.getDocument().getModels()).extracting(DartModel::getName).containsExactly("BedMade");
        assertThat(generated.model("BedMade").getDoc()).containsExactly("/// Sent by the webhook `bedMade`.");
    }
}
