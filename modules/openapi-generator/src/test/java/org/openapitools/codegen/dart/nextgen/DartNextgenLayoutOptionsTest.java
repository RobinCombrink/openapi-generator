package org.openapitools.codegen.dart.nextgen;

import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

public class DartNextgenLayoutOptionsTest {

    private static final String LIBRARY = "lib/openapi.dart";
    private static final String BEDS_API = "lib/src/api/beds_api.dart";
    private static final String[] BEDS = {
            "openapi: 3.1.0",
            "info: {title: Test, version: 1.0.0}",
            "paths:",
            "  /beds/{id}:",
            "    put:",
            "      tags: [beds]",
            "      operationId: saveBed",
            "      parameters:",
            "        - {name: id, in: path, required: true, schema: {type: string}}",
            "        - {name: note, in: query, schema: {type: string}}",
            "        - {name: id, in: header, required: true, schema: {type: string}}",
            "      requestBody: {required: true, content: {application/json: {schema: {$ref: '#/components/schemas/Bed'}}}}",
            "      responses: {'204': {description: Saved}}",
            "components:",
            "  schemas:",
            "    Bed: {type: object, required: [row], properties: {note: {type: string}, row: {type: integer}}}",
    };
    private static final String[] SOILS = {
            "openapi: 3.1.0",
            "info: {title: Test, version: 1.0.0}",
            "paths: {}",
            "components:",
            "  schemas:",
            "    Soil:",
            "      type: integer",
            "      enum: [0, 1]",
            "      x-enum-values:",
            "        - {numericValue: '1', identifier: Clay, description: Holds water}",
            "        - {numericValue: '0', identifier: Sand}",
    };

    private static GeneratedPackage bedsWith(String option, Object value) {
        return GeneratedPackage.from(configurator -> configurator.addAdditionalProperty(option, value), BEDS);
    }

    private static String saveBedIn(GeneratedPackage generated) {
        String api = generated.getFiles().get(BEDS_API);
        int start = api.indexOf("saveBed(");
        return api.substring(start, api.indexOf("=>", start)).replaceAll("\\s+", " ");
    }

    private static List<String> namesIn(GeneratedPackage generated, String model) {
        return generated.object(model).getFields().stream().map(field -> field.getName()).collect(Collectors.toList());
    }

    @Test
    public void namesTheLibraryOnlyWhereAsked() {
        // given
        String name = "garden.api";

        // when
        String unnamed = GeneratedPackage.from(BEDS).getFiles().get(LIBRARY);
        String named = bedsWith("pubLibrary", name).getFiles().get(LIBRARY);

        // then
        assertThat(unnamed).doesNotContain("library ");
        assertThat(named).contains("library garden.api;");
    }

    @Test
    public void namesTheAuthorInTheReadmeOnlyWhereGiven() {
        // given
        Map<String, Object> author = Map.of("pubAuthor", "Fern Moss", "pubAuthorEmail", "fern@example.com");

        // when
        String without = GeneratedPackage.from(BEDS).getFiles().get("README.md");
        String with = GeneratedPackage.from(configurator -> configurator.setAdditionalProperties(author), BEDS)
                .getFiles().get("README.md");

        // then
        assertThat(without).doesNotContain("## Author");
        assertThat(with).contains("## Author").contains("Fern Moss <fern@example.com>");
    }

    @Test
    public void putsTheSourceWhereAsked() {
        // given
        String folder = "src/generated";

        // when
        Map<String, String> files = bedsWith("sourceFolder", folder).getFiles();

        // then
        assertThat(files).containsKeys("lib/src/generated/models.dart", "lib/src/generated/api/beds_api.dart",
                "lib/src/generated/model/bed.dart", "lib/src/generated/runtime/json.dart");
        assertThat(files).doesNotContainKey("lib/src/models.dart");
        assertThat(files.get(LIBRARY)).contains("export 'src/generated/models.dart';").doesNotContain("'src/models.dart'");
    }

    @Test
    public void namesEnumValuesByTheirIdentifiersWhereAsked() {
        // given
        String option = "useEnumExtension";

        // when
        String plain = GeneratedPackage.from(SOILS).getFiles().get("lib/src/model/soil.dart");
        String named = GeneratedPackage.from(configurator -> configurator.addAdditionalProperty(option, true), SOILS)
                .getFiles().get("lib/src/model/soil.dart");

        // then
        assertThat(plain).contains("number0(0)").contains("number1(1)");
        assertThat(named).contains("sand(0)").contains("clay(1)").contains("/// Holds water");
    }

    @Test
    public void asksForRequiredParametersFirstUnlessToldOtherwise() {
        // given
        String option = "sortParamsByRequiredFlag";

        // when
        String sorted = saveBedIn(GeneratedPackage.from(BEDS));
        String unsorted = saveBedIn(bedsWith(option, false));

        // then
        assertThat(sorted).containsSubsequence("required String headerId", "String? note");
        assertThat(unsorted).containsSubsequence("String? note", "required String headerId");
    }

    @Test
    public void putsRequiredPropertiesFirstWhereAsked() {
        // given
        String option = "sortModelPropertiesByRequiredFlag";

        // when
        List<String> listed = namesIn(GeneratedPackage.from(BEDS), "Bed");
        List<String> sorted = namesIn(bedsWith(option, true), "Bed");

        // then
        assertThat(listed).containsExactly("note", "row");
        assertThat(sorted).containsExactly("row", "note");
    }

    @Test
    public void namesASecondParameterOfOneNameAfterItsPlace() {
        // given
        String[] document = BEDS;

        // when
        String saveBed = saveBedIn(GeneratedPackage.from(document));

        // then
        assertThat(saveBed).contains("(String id, Bed body, {").contains("required String headerId");
    }

    @Test
    public void refusesParametersOfOneNameWhereToldNotToRenameThem() {
        // given
        String option = "ensureUniqueParams";

        // when
        Throwable refusal = catchThrowable(() -> bedsWith(option, false));

        // then
        assertThat(refusal).hasStackTraceContaining("path parameter id of saveBed")
                .hasStackTraceContaining("header parameter id of saveBed");
    }

    @Test
    public void refusesAParameterWhoseNewNameIsTakenToo() {
        // given
        String[] document = {
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds/{id}:",
                "    get:",
                "      tags: [beds]",
                "      operationId: getBed",
                "      parameters:",
                "        - {name: id, in: path, required: true, schema: {type: string}}",
                "        - {name: headerId, in: query, schema: {type: string}}",
                "        - {name: id, in: header, schema: {type: string}}",
                "      responses: {'204': {description: None}}",
        };

        // when
        Throwable refusal = catchThrowable(() -> GeneratedPackage.from(document));

        // then
        assertThat(refusal).hasStackTraceContaining("are named headerId in Dart");
    }

    @Test
    public void asksForTheBodyFirstWhereAsked() {
        // given
        String option = "prependFormOrBodyParameters";

        // when
        String saveBed = saveBedIn(bedsWith(option, true));

        // then
        assertThat(saveBed).contains("(Bed body, String id, {");
    }

    @Test
    public void readsEveryValueOfAnEnumThatDescribesOnlySome() {
        // given
        String[] document = {
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths: {}",
                "components:",
                "  schemas:",
                "    Soil:",
                "      type: integer",
                "      enum: [0, 1]",
                "      x-enum-values: [{numericValue: '1', identifier: Clay}]",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                configurator -> configurator.addAdditionalProperty("useEnumExtension", true), document);

        // then
        assertThat(generated.enumeration("Soil").getValues()).extracting(value -> value.getValue()).containsExactly("0", "1");
    }

    @Test
    public void givesTheLimitsOfTwoParametersOfOneNameTheNamesOfTheArguments() {
        // given
        String[] document = {
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds/{id}:",
                "    get:",
                "      tags: [beds]",
                "      operationId: getBed",
                "      parameters:",
                "        - {name: id, in: path, required: true, schema: {type: string, maxLength: 5}}",
                "        - {name: id, in: query, schema: {type: string, maxLength: 9}}",
                "      responses: {'204': {description: None}}",
        };

        // when
        String api = GeneratedPackage.from(document).getFiles().get(BEDS_API);

        // then
        assertThat(api).contains("static const id = TextLimits(maxLength: 5);")
                .contains("static const queryId = TextLimits(maxLength: 9);");
    }
}
