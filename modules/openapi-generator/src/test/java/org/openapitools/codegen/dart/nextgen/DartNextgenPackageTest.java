package org.openapitools.codegen.dart.nextgen;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.core.util.Json;
import org.openapitools.codegen.CodegenConstants;
import org.openapitools.codegen.SpecValidationException;
import org.openapitools.codegen.config.GlobalSettings;
import org.openapitools.codegen.languages.dartnextgen.RawPart;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;

public class DartNextgenPackageTest {

    private static final String HEAD = "openapi: 3.1.0\ninfo: {title: Test, version: 1.0.0}";
    private static final String[] MISSING_SCHEMA = {
            HEAD,
            "paths:",
            "  /beds: {get: {tags: [beds], operationId: getBed, responses: {'200': {description: One, "
                    + "content: {application/json: {schema: {$ref: '#/components/schemas/Bed'}}}}}}}",
    };

    @AfterMethod
    public void resetSettings() {
        GlobalSettings.reset();
    }

    private static GeneratedPackage withoutValidation(String feature) {
        return GeneratedPackage.of(feature, configurator -> configurator.setValidateSpec(false));
    }

    @Test
    public void saysInADocCommentWhyAPartIsRaw() {
        // given
        GeneratedPackage generated = withoutValidation("raw-parts");

        // when
        String leaf = generated.getFiles().get("lib/src/model/leaf.dart");

        // then
        List<RawPart> leafParts = generated.getDocument().getRawParts().stream()
                .filter(part -> part.getLocation().startsWith("Leaf."))
                .collect(Collectors.toList());
        assertThat(leafParts).isNotEmpty().allSatisfy(part -> assertThat(leaf).contains("/// " + part.getNote()));
    }

    @Test
    public void stopsAtADocumentThatBreaksTheSpecification() {
        // given
        String[] document = MISSING_SCHEMA;

        // when
        Throwable refusal = catchThrowable(() -> GeneratedPackage.from(document));

        // then
        assertThat(refusal).isInstanceOf(SpecValidationException.class).hasStackTraceContaining("Bed");
    }

    @Test
    public void leavesABrokenPartRawWhereValidationIsSkipped() {
        // given
        String[] document = MISSING_SCHEMA;

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                configurator -> configurator.setValidateSpec(false), document);

        // then
        assertThat(generated.getFiles().get("lib/src/api/beds_api.dart")).contains("ApiCall<Object?> getBed(");
        assertThat(generated.getDocument().getRawParts())
                .extracting(RawPart::getForm, RawPart::getReason, RawPart::getDetails)
                .containsExactly(tuple(RawPart.Form.JSON_AS_IT_STANDS, RawPart.Reason.MISSING_SCHEMA, List.of("#/components/schemas/Bed")));
    }

    @Test
    public void differsBetweenItsClientsOnlyWhereTheClientIsUsed() throws IOException {
        // given
        List<String> features;
        try (Stream<Path> documents = Files.list(Path.of("src/test/resources/3_1/dart-nextgen"))) {
            features = documents.map(document -> document.getFileName().toString().replace(".yaml", ""))
                    .collect(Collectors.toList());
        }
        assertThat(features).contains("operations", "security");

        for (String feature : features) {
            // when
            Map<String, String> http = withoutValidation(feature).getFiles();
            Map<String, String> dio = GeneratedPackage.of(feature,
                    configurator -> configurator.setValidateSpec(false).setLibrary("dio")).getFiles();
            List<String> different = http.keySet().stream()
                    .filter(path -> !http.get(path).equals(dio.get(path)))
                    .collect(Collectors.toList());

            // then
            assertThat(dio).containsOnlyKeys(http.keySet());
            assertThat(different).containsExactlyInAnyOrder(
                    "README.md", "lib/src/runtime/api_client.dart", "pubspec.yaml", "test/client_for.dart");
        }
    }

    @Test
    public void leavesOutThePagesOfModelsWhereAsked() {
        // given
        Map<String, String> files = GeneratedPackage.of("limits").getFiles();

        // when
        Map<String, String> without = GeneratedPackage.of("limits", configurator ->
                configurator.addGlobalProperty(CodegenConstants.MODEL_DOCS, "false")).getFiles();

        // then
        assertThat(files).containsKeys("doc/Seed.md", "doc/SeedsApi.md");
        assertThat(without).containsKey("doc/SeedsApi.md").doesNotContainKey("doc/Seed.md");
    }

    @Test
    public void escapesBracketsInADescriptionThatAreNoLink() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    Bed: {type: object, description: 'A value [1-5], see [the guide](https://example.com/guide).', properties: {row: {type: integer}}}",
        };

        // when
        String bed = GeneratedPackage.from(document).getFiles().get("lib/src/model/bed.dart");

        // then
        assertThat(bed).contains("/// A value \\[1-5\\], see [the guide](https://example.com/guide).");
    }

    @Test
    public void namesTheOperationALinkLeadsTo() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("response-headers");

        // when
        String api = generated.getFiles().get("lib/src/api/users_api.dart");

        // then
        assertThat(api).contains("[UsersApi.getUserAddress]").contains("Where the user lives.");
    }

    @Test
    public void warnsOfRoundingBesideALargeWholeNumber() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components: {schemas: {Bed: {type: object, properties: {seeds: {type: integer, format: int64}}}}}",
        };

        // when
        String bed = GeneratedPackage.from(document).getFiles().get("lib/src/model/bed.dart");

        // then
        assertThat(bed).contains("/// Rounded beyond 2^53 where an app is compiled to JavaScript.");
    }

    @Test
    public void importsNothingOnlyOnePlatformHas() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("multipart");

        // when
        Map<String, String> library = generated.getFiles().entrySet().stream()
                .filter(file -> file.getKey().startsWith("lib/"))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        // then
        assertThat(library).containsKeys("lib/src/runtime/api_client.dart", "lib/src/runtime/upload_file.dart");
        assertThat(library).allSatisfy((path, source) -> assertThat(source).doesNotContain("dart:io", "dart:js", "dart:html"));
    }

    @Test
    public void sendsNothingToAWebhook() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("webhooks");

        // when
        String everything = generated.getFiles().entrySet().stream()
                .filter(file -> file.getKey().startsWith("lib/src/api/"))
                .map(Map.Entry::getValue)
                .collect(Collectors.joining());

        // then
        assertThat(everything).contains("subscribe(").doesNotContain("orderPaid(");
        assertThat(generated.getFiles()).containsKey("lib/src/model/order_paid.dart");
    }

    @Test
    public void namesTheOperationALinkReachesByItsPlaceInTheDocument() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /beds/{id}/rows:",
                "    parameters: [{name: id, in: path, required: true, schema: {type: string}}]",
                "    get: {tags: [rows], operationId: listRows, responses: {'204': {description: None}}}",
                "  /beds:",
                "    post:",
                "      tags: [beds]",
                "      operationId: addBed",
                "      responses:",
                "        '204':",
                "          description: Added",
                "          links:",
                "            rows: {operationRef: '#/paths/~1beds~1%7Bid%7D~1rows/get'}",
                "            guide: {operationRef: 'https://example.com/guide.yaml#/paths/~1guide/get'}",
        };

        // when
        String api = GeneratedPackage.from(document).getFiles().get("lib/src/api/beds_api.dart");

        // then
        assertThat(api).contains("Leads to [RowsApi.listRows].")
                .contains("Leads to `https://example.com/guide.yaml#/paths/~1guide/get`.");
    }

    @Test
    public void writesThePubspecItsOptionsDescribe() {
        // given
        Map<String, Object> options = Map.of(
                "pubName", "garden",
                "pubVersion", "1.2.3",
                "pubDescription", "A client of the garden",
                "pubHomepage", "https://example.com",
                "pubRepository", "https://example.com/garden.git",
                "pubPublishTo", "none");

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                configurator -> configurator.setAdditionalProperties(options), HEAD, "paths: {}");

        // then
        Map<String, Object> pubspec = new org.yaml.snakeyaml.Yaml().load(generated.getFiles().get("pubspec.yaml"));
        assertThat(pubspec).containsEntry("name", "garden")
                .containsEntry("version", "1.2.3")
                .containsEntry("description", "A client of the garden")
                .containsEntry("homepage", "https://example.com")
                .containsEntry("repository", "https://example.com/garden.git")
                .containsEntry("publish_to", "none");
        assertThat(generated.getFiles()).containsKey("lib/garden.dart");
    }

    @Test
    public void writesAPubspecWhoseTextsHoldAnApostrophe() {
        // given
        String description = "The shop's client\nfor its staff";

        // when
        GeneratedPackage generated = GeneratedPackage.from(configurator -> configurator
                .addAdditionalProperty("pubDescription", description)
                .addAdditionalProperty("pubHomepage", "https://example.com/shop's"), HEAD, "paths: {}");

        // then
        Map<String, Object> pubspec = new org.yaml.snakeyaml.Yaml().load(generated.getFiles().get("pubspec.yaml"));
        assertThat(pubspec).containsEntry("description", "The shop's client for its staff")
                .containsEntry("homepage", "https://example.com/shop's")
                .containsEntry("version", "1.0.0")
                .doesNotContainKey("publish_to");
    }

    @Test
    public void printsTheDartModelOfEveryFeatureAsDebugModelsDoes() throws IOException {
        // given
        List<String> features;
        try (Stream<Path> documents = Files.list(Path.of("src/test/resources/3_1/dart-nextgen"))) {
            features = documents.map(document -> document.getFileName().toString().replace(".yaml", "")).sorted().collect(Collectors.toList());
        }

        for (String feature : features) {
            GeneratedPackage generated = GeneratedPackage.of(feature, configurator -> configurator.setValidateSpec(false));

            // when
            String printed = Json.mapper().writeValueAsString(generated.getDocument());

            // then
            assertThat(printed).as(feature).contains("\"models\"");
        }
    }

    @Test
    public void printsTheTypeANullableFieldHoldsWhenNotNull() throws IOException {
        // given
        GeneratedPackage generated = GeneratedPackage.from(HEAD, "paths: {}",
                "components: {schemas: {Bed: {type: object, properties: {label: {type: [string, 'null']}}}}}");

        // when
        JsonNode printed = Json.mapper().readTree(Json.mapper().writeValueAsString(generated.object("Bed")));

        // then
        JsonNode type = printed.path("fields").path(0).path("type");
        assertThat(type.path("source").asText()).isEqualTo("String?");
        assertThat(type.path("nonNull").path("source").asText()).isEqualTo("String");
        assertThat(type.path("nonNull").has("nonNull")).isFalse();
    }
}
