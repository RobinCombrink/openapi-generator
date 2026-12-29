package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.openapitools.codegen.languages.dartnextgen.DartObject;
import org.openapitools.codegen.languages.dartnextgen.RawPart;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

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
    public void givesEachVendorMediaTypeAMethodOfItsOwn() {
        // given
        String[] content = {
                "application/json: {schema: {type: string}}",
                "application/vnd.acme.a.v1+json: {schema: {type: integer}}",
                "application/vnd.acme.b.v1+json: {schema: {type: boolean}}",
                "text/plain; version=1: {schema: {type: string, format: date}}",
                "text/plain; version=2: {schema: {type: string, format: uuid}}",
        };

        // when
        String api = saving(content).getFiles().get(BEDS_API);

        // then
        assertThat(api).contains("saveBed(String body, {", "saveBedAsV1Json(int body, {", "saveBedAsVndAcmeBV1Json(bool body, {",
                "saveBedAsPlain(String body, {", "saveBedAsPlain2(String body, {");
    }

    @Test
    public void labelsATextWithTheEncodingItIsSentIn() {
        // given
        String schema = ": {schema: {type: string}}";

        // when
        String latin = saving("text/plain; charset=iso-8859-1; format=flowed" + schema).getFiles().get(BEDS_API);
        String unlabelled = saving("text/csv" + schema).getFiles().get(BEDS_API);
        String labelled = saving("text/plain;charset=UTF-8" + schema).getFiles().get(BEDS_API);

        // then
        assertThat(latin).contains("TextBody(body, 'text/plain; format=flowed; charset=utf-8')");
        assertThat(unlabelled).contains("TextBody(body, 'text/csv; charset=utf-8')");
        assertThat(labelled).contains("TextBody(body, 'text/plain;charset=UTF-8')");
    }

    @Test
    public void sendsAFileWithAStyleAsAFile() {
        // given
        String form = "multipart/form-data: {schema: {type: object, properties: {photo: {type: string, format: binary}, "
                + "more: {type: array, items: {type: string, format: binary}}, tags: {type: array, items: {type: string}}}}, "
                + "encoding: {photo: {style: form}, more: {style: form, explode: false}, tags: {style: form, explode: false}}}";

        // when
        String api = saving(form).getFiles().get(BEDS_API);

        // then
        assertThat(api).contains("writers: {'tags': (name, json) => queryParameter(name, json, explode: false)}");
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

    @Test
    public void leavesAFieldRawWhoseMediaTypeNoClassIsWrittenAs() {
        // given
        String form = "{schema: {$ref: '#/components/schemas/Bed'}, encoding: {place: {contentType: application/xml}, "
                + "sheet: {contentType: application/yaml}, rows: {contentType: text/plain}, note: {contentType: application/json}}}";

        // when
        GeneratedPackage generated = GeneratedPackage.from(Stream.concat(Stream.of(SAVE_BED), Stream.of(
                "      requestBody: {required: true, content: {application/json: {schema: {$ref: '#/components/schemas/Bed'}}, "
                        + "multipart/form-data: " + form + "}}",
                "components:",
                "  schemas:",
                "    Bed: {type: object, properties: {place: {$ref: '#/components/schemas/Place'}, sheet: {$ref: '#/components/schemas/Place'}, "
                        + "rows: {type: array, items: {$ref: '#/components/schemas/Place'}}, note: {$ref: '#/components/schemas/Place'}}}",
                "    Place: {type: object, properties: {row: {type: integer}}}"
        )).toArray(String[]::new));

        // then
        assertThat(typesOf(generated.object("Bed"))).containsExactly("Place?", "Place?", "List<Place>?", "Place?");
        assertThat(typesOf(generated.object("SaveBedRequestAsMultipart"))).containsExactly("String?", "UploadFile?", "List<String>?", "Place?");
        assertThat(generated.getDocument().getRawParts())
                .extracting(RawPart::getLocation, RawPart::getForm, RawPart::getReason, RawPart::getDetails)
                .containsExactlyInAnyOrder(
                        tuple("saveBed_request_as_multipart.place", RawPart.Form.STRING_SENT_AS_GIVEN,
                                RawPart.Reason.CLASSES_NOT_WRITTEN_AS_XML, List.of()),
                        tuple("saveBed_request_as_multipart.sheet", RawPart.Form.UPLOAD_FILE_SENT_AS_GIVEN,
                                RawPart.Reason.MEDIA_TYPE_NOT_WRITTEN, List.of("application/yaml")),
                        tuple("saveBed_request_as_multipart.rows", RawPart.Form.STRING_SENT_AS_GIVEN,
                                RawPart.Reason.CLASSES_NOT_WRITTEN_AS_TEXT, List.of("text/plain")));
    }

    private static GeneratedPackage savingInAForm(String content, String... schemas) {
        return GeneratedPackage.from(Stream.of(
                Stream.of(SAVE_BED),
                Stream.of("      requestBody: {required: true, content: {" + content + "}}", "components:", "  schemas:"),
                Stream.of(schemas).map(schema -> "    " + schema)
        ).flatMap(lines -> lines).toArray(String[]::new));
    }

    @Test
    public void keepsTheTagOfAChildSentWithARawField() {
        // given
        String bed = "Bed: {type: object, required: [kind], discriminator: {propertyName: kind}, properties: {kind: {type: string}}}";
        String raised = "Raised: {allOf: [{$ref: '#/components/schemas/Bed'}, "
                + "{type: object, properties: {place: {type: object, properties: {row: {type: integer}}}}}]}";
        String form = "multipart/form-data: {schema: {$ref: '#/components/schemas/Raised'}, encoding: {place: {contentType: application/xml}}}";

        // when
        GeneratedPackage generated = savingInAForm(form, bed, raised);

        // then
        assertThat(generated.getFiles().get("lib/src/model/save_bed_request.dart")).contains("kind: 'Raised'");
        assertThat(generated.getFiles().get("lib/src/model/bed.dart")).doesNotContain("saveBed_request");
    }

    @Test
    public void sendsAFileOnlyAsMultipartWhereAnotherFieldIsRaw() {
        // given
        String bed = "Bed: {type: object, properties: {photo: {type: string, format: binary}, "
                + "place: {type: object, properties: {row: {type: integer}}}}}";
        String schema = "schema: {$ref: '#/components/schemas/Bed'}";

        // when
        String api = savingInAForm("application/x-www-form-urlencoded: {" + schema + "}, "
                + "multipart/form-data: {" + schema + ", encoding: {place: {contentType: application/xml}}}", bed).getFiles().get(BEDS_API);

        // then
        assertThat(api).contains(" saveBed(").contains("MultipartBody(").doesNotContain("saveBedAs").doesNotContain("FormBody(formFields");
    }

    @Test
    public void keepsWhatAFieldSaysOfARawList() {
        // given
        String rows = "Rows: {type: array, items: {type: object, properties: {row: {type: integer}}}}";
        String form = "multipart/form-data: {schema: {type: object, required: [rows], properties: {rows: {description: The rows., deprecated: true, "
                + "oneOf: [{type: 'null'}, {$ref: '#/components/schemas/Rows'}]}}}, encoding: {rows: {contentType: text/csv}}}";

        // when
        DartObject request = savingInAForm(form, rows).object("SaveBedRequest");

        // then
        assertThat(typesOf(request)).containsExactly("List<String>?");
        assertThat(request.getFields().get(0).isDeprecated()).isTrue();
        assertThat(request.getFields().get(0).getDoc()).contains("/// The rows.");
    }

    private static Stream<String> typesOf(DartObject model) {
        return model.getFields().stream().map(field -> field.getType().getSource());
    }

    @Test
    public void namesTheHeadersOfAPartThatAreNotSent() {
        // given
        String form = "multipart/form-data: {schema: {type: object, properties: {photo: {type: string}, note: {type: string}}}, "
                + "encoding: {photo: {contentType: image/png, headers: {X-Row: {schema: {type: integer}}, X-Column: {schema: {type: integer}}, "
                + "Content-Type: {schema: {type: string}}}}, note: {headers: {content-type: {schema: {type: string}}}}}}";
        String note = "The part `photo` is sent without `X-Row`, `X-Column`, since RFC 7578 allows no such header in a form.";

        // when
        GeneratedPackage generated = saving(form);

        // then
        assertThat(generated.getFiles().get(BEDS_API)).contains("/// The body: " + note).contains("contentTypes: const {'photo': 'image/png'}");
        assertThat(generated.getWarnings()).containsOnlyOnce("saveBed body: " + note).noneMatch(warning -> warning.contains("`note`"));
        assertThat(generated.getDocument().getRawParts()).isEmpty();
    }

    @Test
    public void saysWhatChangesTheAddressOfAParameterThatAllowsReserved() {
        // given
        String[] document = {
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds:",
                "    get:",
                "      tags: [beds]",
                "      operationId: listBeds",
                "      parameters:",
                "        - {name: site, in: query, allowReserved: true, schema: {type: string}}",
                "        - {name: note, in: query, schema: {type: string}}",
                "      responses: {'204': {description: Done}}",
        };

        // when
        String api = GeneratedPackage.from(document).getFiles().get(BEDS_API);

        // then
        assertThat(api).containsOnlyOnce("/// [site]: `&` and `#` in it change the address unless the app escapes them, "
                + "and a server may read `+` as a space.");
    }

    @Test
    public void ignoresAllowReservedInAFormWithFiles() {
        // given
        String form = "multipart/form-data: {schema: {type: object, properties: {photo: {type: string, format: binary}, "
                + "place: {type: object, properties: {row: {type: integer}}}}}, encoding: {place: {allowReserved: true, contentType: application/json}}}";

        // when
        String api = saving(form).getFiles().get(BEDS_API);

        // then
        assertThat(api).contains("contentTypes: const {'place': 'application/json'}").doesNotContain("writers:");
    }

    @Test
    public void namesWhereARawAnswerIsOnce() {
        // given
        String[] document = {
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds:",
                "    get:",
                "      tags: [beds]",
                "      operationId: getBed",
                "      responses: {'200': {description: Bed, content: {application/json: {schema: {type: strange}}}}}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(document);

        // then
        assertThat(generated.getDocument().getRawParts()).singleElement().satisfies(part -> {
            assertThat(part.getLocation()).startsWith("getBed ");
            assertThat(part.getForm()).isEqualTo(RawPart.Form.JSON_AS_IT_STANDS);
            assertThat(part.getReason()).isEqualTo(RawPart.Reason.UNKNOWN_TYPE);
        });
    }
}
