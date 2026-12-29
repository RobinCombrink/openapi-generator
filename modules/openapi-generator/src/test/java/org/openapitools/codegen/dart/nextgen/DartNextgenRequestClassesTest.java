package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.config.CodegenConfigurator;
import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartOperation;
import org.testng.annotations.Test;

import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenRequestClassesTest {

    private static final String SPLIT = "{type: object, required: [name], properties: {id: {type: string, readOnly: true}, name: {type: string}}}";

    private static GeneratedPackage savingAUser(String... schemas) {
        return savingAUser(configurator -> {
        }, schemas);
    }

    private static GeneratedPackage savingAUser(Consumer<CodegenConfigurator> configure, String... schemas) {
        return GeneratedPackage.from(configure, Stream.concat(Stream.of(
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /users:",
                "    post:",
                "      operationId: saveUser",
                "      requestBody: {required: true, content: {application/json: {schema: {$ref: '#/components/schemas/User'}}}}",
                "      responses: {'200': {description: One, content: {application/json: {schema: {$ref: '#/components/schemas/User'}}}}}",
                "components:",
                "  schemas:"
        ), Stream.of(schemas).map(schema -> "    " + schema)).toArray(String[]::new));
    }

    @Test
    public void turnsAnAnswerIntoARequestWhereNothingDeeperIsMissing() {
        // given
        String user = "User: " + SPLIT;

        // when
        GeneratedPackage generated = savingAUser(user);

        // then
        assertThat(generated.getFiles().get("lib/src/model/user.dart")).contains("UserRequest toRequest(");
    }

    @Test
    public void turnsNoAnswerIntoARequestWhereSomethingDeeperIsNeverAnswered() {
        // given
        String user = "User: {type: object, properties: {home: {$ref: '#/components/schemas/Home'}}}";
        String home = "Home: {type: object, required: [code], properties: {code: {type: string, writeOnly: true}, seen: {type: string, readOnly: true}}}";

        // when
        GeneratedPackage generated = savingAUser(user, home);

        // then
        assertThat(generated.model("UserRequest")).isNotNull();
        assertThat(generated.getFiles().get("lib/src/model/user.dart")).doesNotContain("toRequest(");
        assertThat(generated.getFiles().get("lib/src/model/home.dart")).contains("HomeRequest toRequest(");
    }

    @Test
    public void turnsNoAnswerIntoARequestWhereAnotherPropertyLacksSomething() {
        // given
        String home = "Home: {type: object, required: [code], properties: {code: {type: string, writeOnly: true}, seen: {type: string, readOnly: true}}}";
        String additional = "User: {type: object, properties: {name: {type: string}}, additionalProperties: {$ref: '#/components/schemas/Home'}}";
        String patterned = "User: {type: object, properties: {name: {type: string}}, patternProperties: {'^at': {$ref: '#/components/schemas/Home'}}}";

        for (String user : new String[]{additional, patterned}) {
            // when
            GeneratedPackage generated = savingAUser(user, home);

            // then
            assertThat(generated.model("UserRequest")).isNotNull();
            assertThat(generated.getFiles().get("lib/src/model/user.dart")).doesNotContain("toRequest(");
        }
    }

    @Test
    public void turnsAnUnknownMemberIntoARequestOfItsJson() {
        // given
        String user = "User: {oneOf: [{$ref: '#/components/schemas/Guest'}, {$ref: '#/components/schemas/Owner'}], discriminator: {propertyName: kind}}";
        String guest = "Guest: {type: object, required: [kind], properties: {kind: {type: string, const: guest}, id: {type: string, readOnly: true}}}";
        String owner = "Owner: {type: object, required: [kind], properties: {kind: {type: string, const: owner}, id: {type: string, readOnly: true}}}";

        // when
        GeneratedPackage generated = savingAUser(
                configurator -> configurator.addAdditionalProperty("oneOfUnknownDefaultCase", "true"), user, guest, owner);

        // then
        assertThat(generated.getFiles().get("lib/src/model/user.dart")).contains("UserRequest toRequest() => UserRequest.fromJson(json);");
    }

    @Test
    public void separatesWhatALaterPartOnlyMarks() {
        // given
        String user = "User: {allOf: [{type: object, required: [password, id], properties: "
                + "{password: {type: string}, id: {type: integer}, name: {type: string}}}, "
                + "{type: object, properties: {password: {writeOnly: true}, id: {readOnly: true}, name: {deprecated: true, default: Rose}}}]}";

        // when
        GeneratedPackage generated = savingAUser(user);

        // then
        assertThat(generated.object("User").getFields()).extracting(DartField::getName).containsExactly("id", "name");
        assertThat(generated.object("User").getFields()).extracting(field -> field.getType().getSource()).containsExactly("int", "String");
        assertThat(generated.object("User").getFields()).extracting(DartField::isDeprecated).containsExactly(false, true);
        assertThat(generated.object("User").getFields()).extracting(DartField::getDefaultValue).containsExactly(null, "'Rose'");
        assertThat(generated.object("UserRequest").getFields()).extracting(DartField::getName).containsExactly("password", "name");
    }

    @Test
    public void leavesTheNameOfARequestToTheSchemaThatHasIt() {
        // given
        String user = "User: " + SPLIT;
        String other = "UserRequest: {type: object, properties: {reason: {type: string}}}";

        // when
        GeneratedPackage generated = savingAUser(user, other);
        DartOperation.Method method = generated.getDocument().getDartApis().get(0).getMethods().get(0);

        // then
        assertThat(generated.object("UserRequest").getFields()).extracting(DartField::getName).containsExactly("reason");
        assertThat(generated.object("UserRequest1").getFields()).extracting(DartField::getName).containsExactly("name");
        assertThat(method.getPositional()).containsExactly("UserRequest1 body");
    }

    @Test
    public void givesAFormInAPatchPlainFields() {
        // given
        String schema = "{type: object, properties: {title: {type: [string, 'null']}}}";

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds:",
                "    patch:",
                "      operationId: renameBed",
                "      requestBody: {required: true, content: {application/json: {schema: " + schema + "}, "
                        + "application/x-www-form-urlencoded: {schema: " + schema.replace("title", "name") + "}}}",
                "      responses: {'204': {description: None}}");

        // then
        assertThat(generated.object("RenameBedRequest").getFields()).extracting(DartField::isOptional).containsExactly(true);
        assertThat(generated.object("RenameBedRequestAsForm").getFields()).extracting(DartField::isOptional).containsExactly(false);
    }

    @Test
    public void marksWhatTheDocumentMarksAsDeprecated() {
        // given
        GeneratedPackage generated = GeneratedPackage.from(
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds:",
                "    get:",
                "      tags: [beds]",
                "      operationId: getBed",
                "      deprecated: true",
                "      parameters:",
                "        - {name: colour, in: query, deprecated: true, schema: {type: string}}",
                "        - {name: row, in: query, schema: {type: integer}}",
                "      responses: {'204': {description: None}}",
                "    delete: {tags: [beds], operationId: dropBed, responses: {'204': {description: None}}}",
                "components:",
                "  schemas:",
                "    Old: {type: object, deprecated: true, properties: {row: {type: integer}}}",
                "    New: {type: object, properties: {row: {type: integer}}}");

        // when
        String api = generated.getFiles().get("lib/src/api/beds_api.dart");

        // then
        assertThat(api)
                .containsPattern("@Deprecated\\('[^']+'\\)\\s+ApiCall<void> getBed\\(")
                .containsPattern("@Deprecated\\('[^']+'\\) String\\? colour,")
                .doesNotContainPattern("@Deprecated\\('[^']+'\\) int\\? row,")
                .doesNotContainPattern("@Deprecated\\('[^']+'\\)\\s+ApiCall<void> dropBed\\(");
        assertThat(generated.getFiles().get("lib/src/model/old.dart")).containsPattern("@Deprecated\\('[^']+'\\)\\s+final class Old ");
        assertThat(generated.getFiles().get("lib/src/model/new.dart")).doesNotContain("@Deprecated");
    }
}
