package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.openapitools.codegen.languages.dartnextgen.DartObject;
import org.openapitools.codegen.languages.dartnextgen.DartOperation;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenDocCommentsTest {

    private static final String HEAD = "openapi: 3.1.0\ninfo: {title: Test, version: 1.0.0}";

    private static String docOf(List<String> lines) {
        return lines.stream().map(line -> line.replaceFirst("^/// ?", "")).collect(Collectors.joining(" "));
    }

    private static DartOperation.Method firstMethodOf(String... document) {
        return GeneratedPackage.from(document).getDocument().getDartApis().get(0).getMethods().get(0);
    }

    private static DartObject bedOf(String schema) {
        return GeneratedPackage.from(HEAD, "paths: {}", "components: {schemas: {Bed: " + schema + "}}").object("Bed");
    }

    private static String docOfField(DartObject model, String name) {
        return model.getFields().stream()
                .filter(field -> field.getName().equals(name))
                .map(DartField::getDoc)
                .map(DartNextgenDocCommentsTest::docOf)
                .findFirst().orElseThrow();
    }

    @Test
    public void saysWhichStatusGivesNull() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /beds:",
                "    get:",
                "      operationId: getBed",
                "      responses:",
                "        '200': {description: One, content: {application/json: {schema: {type: string}}}}",
                "        '204': {description: None}",
        };

        // when
        DartOperation.Method method = firstMethodOf(document);

        // then
        assertThat(method.getAnswerType()).isEqualTo("String?");
        assertThat(docOf(method.getDoc())).contains("Gives `null` where the answer is `204`.");
    }

    @Test
    public void saysThatABrowserIgnoresACookie() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /beds:",
                "    get:",
                "      operationId: getBed",
                "      parameters:",
                "        - {name: theme, in: cookie, schema: {type: string}}",
                "        - {name: colour, in: query, schema: {type: string}}",
                "      responses: {'204': {description: None}}",
        };

        // when
        DartOperation.Method method = firstMethodOf(document);

        // then
        assertThat(docOf(method.getDoc())).contains("[theme]: A browser ignores a cookie").doesNotContain("[colour]");
    }

    @Test
    public void tellsABrowserAppHowItsCookieCredentialIsSent() {
        // given
        String[] document = {
                HEAD,
                "paths: {/beds: {get: {operationId: getBed, security: [{session: []}], responses: {'204': {description: None}}}}}",
                "components: {securitySchemes: {session: {type: apiKey, in: cookie, name: session}}}",
        };

        // when
        String credentials = GeneratedPackage.from(document).getFiles().get("lib/src/credentials.dart");

        // then
        assertThat(credentials).contains("/// A browser ignores a cookie set by code. There, use `addedByHttpClient`")
                .contains("an HTTP client that sends credentials, and the browser sends the cookie it holds.");
    }

    @Test
    public void namesTheValuesALinkPasses() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("response-headers");

        // when
        DartOperation.Method method = generated.getDocument().getDartApis().get(0).getMethods().stream()
                .filter(any -> any.getName().equals("getUser")).findFirst().orElseThrow();

        // then
        assertThat(docOf(method.getDoc())).contains("with `userId` from `$response.body#/uuid`");
    }

    @Test
    public void namesTheBodyALinkPasses() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /beds:",
                "    post:",
                "      operationId: addBed",
                "      responses:",
                "        '204':",
                "          description: None",
                "          links:",
                "            rename: {operationId: renameBed, parameters: {id: $response.header.Id}, requestBody: $request.body#/name}",
                "            clear: {operationId: renameBed, requestBody: nameless}",
                "  /names:",
                "    put:",
                "      operationId: renameBed",
                "      responses: {'204': {description: None}}",
        };

        // when
        DartOperation.Method method = firstMethodOf(document);

        // then
        assertThat(docOf(method.getDoc()))
                .contains("with `id` from `$response.header.Id` and its body from `$request.body#/name`")
                .contains("with its body from `nameless`");
    }

    @Test
    public void saysWhichCallbackTheServiceSendsAndWhere() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /plots:",
                "    post:",
                "      operationId: addPlot",
                "      responses: {'204': {description: None}}",
                "      callbacks:",
                "        finished:",
                "          '{$request.body#/url}':",
                "            post:",
                "              requestBody: {content: {application/json: {schema: {type: object, properties: {hours: {type: integer}}}}}}",
                "              responses: {'204': {description: Heard}}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(document);
        DartOperation.Method method = generated.getDocument().getDartApis().get(0).getMethods().get(0);

        // then
        assertThat(docOf(method.getDoc())).contains("callback `finished`, a `Finished`, sent to `{$request.body#/url}`");
        assertThat(generated.object("Finished").getFields()).extracting(DartField::getName).containsExactly("hours");
    }

    @Test
    public void saysWhichWebhookAClassArrivesWith() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("webhooks");

        // when
        DartModel orderPaid = generated.model("OrderPaid");

        // then
        assertThat(docOf(orderPaid.getDoc())).contains("webhook `orderPaid`");
    }

    @Test
    public void saysTheDefaultOfAFieldThatMayBeNull() {
        // given
        String schema = "{type: object, properties: {title: {type: [string, 'null'], default: none}}}";

        // when
        DartObject bed = bedOf(schema);

        // then
        assertThat(bed.getFields().get(0).getDefaultValue()).isNull();
        assertThat(docOfField(bed, "title")).contains("The server assumes `none` where this is left out.");
    }

    @Test
    public void saysWhichItemAListMustContain() {
        // given
        String schema = "{type: object, properties: {seeds: {type: array, items: {type: string}, contains: {const: oak}}}}";

        // when
        DartObject bed = bedOf(schema);

        // then
        assertThat(docOfField(bed, "seeds")).contains("must contain an item like `{\"const\":\"oak\"}`, which is not checked");
    }

    @Test
    public void saysWhichPropertiesDependOnAnother() {
        // given
        String schema = "{type: object, properties: {kind: {type: string}, row: {type: integer}}, "
                + "dependentRequired: {kind: [row]}, dependentSchemas: {row: {required: [kind]}}}";

        // when
        DartObject bed = bedOf(schema);

        // then
        assertThat(docOf(bed.getDoc()))
                .contains("Where `kind` is set, `row` must be set too, which is not checked.")
                .contains("`dependentSchemas` of `row`: `{\"required\":[\"kind\"]}`, which is not checked.");
    }

    @Test
    public void saysWhatIsStatedOfUnevaluatedProperties() {
        // given
        String schema = "{type: object, properties: {kind: {type: string}}, unevaluatedProperties: {type: string}}";

        // when
        DartObject bed = bedOf(schema);

        // then
        assertThat(docOf(bed.getDoc())).contains("`unevaluatedProperties`: `{\"type\":\"string\"}`, which is not checked.");
    }
}
