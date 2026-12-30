package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.openapitools.codegen.languages.dartnextgen.DartObject;
import org.openapitools.codegen.languages.dartnextgen.DartUnion;
import org.openapitools.codegen.languages.dartnextgen.DartViews;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

public class DartNextgenModelTest {

    private static final String HEAD = "openapi: 3.1.0\ninfo: {title: Test, version: 1.0.0}";

    private static List<String> patternsOf(DartUnion union) {
        return union.getCases().stream().map(DartUnion.Case::getPattern).collect(Collectors.toList());
    }

    private static List<String> subjectsOf(DartUnion union) {
        return union.getCases().stream().map(DartUnion.Case::getSubject).collect(Collectors.toList());
    }

    private static Map<String, String> fieldsOf(DartObject model) {
        return model.getFields().stream()
                .collect(Collectors.toMap(DartField::getName, field -> field.getType().getSource()));
    }

    @Test
    public void readsAMemberByItsDeclaredDiscriminator() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        DartUnion reminder = generated.union("Reminder");

        // then
        assertThat(subjectsOf(reminder)).containsOnly("object['kind']");
        assertThat(reminder.getCases()).noneMatch(DartUnion.Case::isTried);
        assertThat(generated.object("Mail").getInterfaces()).contains("Reminder");
    }

    @Test
    public void readsAMemberByAValueEachFixes() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        DartUnion watering = generated.union("Watering");

        // then
        assertThat(subjectsOf(watering)).containsOnly("object['state']");
        assertThat(watering.getMemberClasses())
                .containsExactly("WateringPlanned", "WateringRunning", "WateringDone");
        assertThat(watering.getCommon()).extracting(DartField::getName).containsExactly("message");
    }

    @Test
    public void readsAMemberByItsKindOfJson() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        DartUnion textOrMail = generated.union("TextOrMail");

        // then
        assertThat(patternsOf(textOrMail)).anyMatch(pattern -> pattern.contains("String"));
        assertThat(textOrMail.getCases()).noneMatch(DartUnion.Case::isTried);
    }

    @Test
    public void triesEachMemberWhereNothingTellsThemApart() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        DartUnion place = generated.union("Place");

        // then
        assertThat(place.getCases()).anyMatch(DartUnion.Case::isTried);
    }

    @Test
    public void takesTheFieldsOfAnObjectAMemberOnlyWraps() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        DartObject fixed = generated.object("GoalFixed");

        // then
        assertThat(fieldsOf(fixed)).containsOnlyKeys("low", "high");
        assertThat(fixed.getWrappedIn()).contains("fixed");
    }

    @Test
    public void numbersAMemberNothingNamesAndSaysHowToNameIt() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        Map<String, String> numbered = generated.getDocument().getNumberedKeys();

        // then
        assertThat(numbered).containsValues("UnnamedOneOf", "UnnamedOneOf1").hasSize(2);
        assertThat(numbered.keySet()).allSatisfy(key -> assertThat(generated.getWarnings())
                .anyMatch(warning -> warning.contains("--model-name-mappings " + key + "=")));
    }

    @Test
    public void namesANumberedMemberByItsMapping() {
        // given
        String key = GeneratedPackage.of("one-of").getDocument().getNumberedKeys().keySet().iterator().next();

        // when
        GeneratedPackage mapped = GeneratedPackage.of("one-of",
                configurator -> configurator.setModelNameMappings(Map.of(key, "Counted")));

        // then
        assertThat(mapped.model("Counted")).isNotNull();
        assertThat(mapped.getDocument().getNumberedKeys()).hasSize(1);
    }

    @Test
    public void givesAOneOfOneSchemaAndNullTheSchemasOwnType() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        Map<String, String> holder = fieldsOf(generated.object("Holder"));

        // then
        assertThat(holder).containsEntry("mail", "Mail?");
        assertThat(generated.getDocument().getModels()).extracting(DartModel::getName).noneMatch(name -> name.contains("HolderMail"));
    }

    @Test
    public void givesAnAnyOfOneSchemaAndNullTheSchemasOwnType() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("any-of");

        // when
        Map<String, String> member = fieldsOf(generated.object("Member"));

        // then
        assertThat(member).containsEntry("mailbox", "Mailbox?");
    }

    @Test
    public void givesListedValuesBesideAnyTextThePlainTextType() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("any-of");

        // when
        Map<String, String> member = fieldsOf(generated.object("Member"));

        // then
        assertThat(member).containsEntry("plan", "String?");
    }

    @Test
    public void givesAnyOfOverlappingObjectsAViewForEach() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("any-of");

        // when
        DartViews contact = generated.views("Contact");

        // then
        assertThat(contact.getMemberViews()).extracting(DartField::getName).containsExactly("mailbox", "line");
    }

    @Test
    public void makesAnAnyOfWithADiscriminatorAUnion() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("any-of");

        // when
        DartModel tagged = generated.model("Tagged");

        // then
        assertThat(tagged.isUnion()).isTrue();
    }

    @Test
    public void makesAnAnyOfTextAndObjectsAUnion() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("any-of");

        // when
        DartModel textOrContact = generated.model("TextOrContact");

        // then
        assertThat(textOrContact.isUnion()).isTrue();
    }

    @Test
    public void treatsAnyOfAsOneOfWhereAsked() {
        // given
        String option = "useOneOfForAnyOf";

        // when
        GeneratedPackage generated = GeneratedPackage.of("any-of",
                configurator -> configurator.addAdditionalProperty(option, true));

        // then
        assertThat(generated.model("Contact").isUnion()).isTrue();
    }

    @Test
    public void splitsAClassOnlyWhereItsDirectionsDiffer() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("directions");

        // when
        Map<String, String> read = fieldsOf(generated.object("User"));
        Map<String, String> sent = fieldsOf(generated.object("UserRequest"));

        // then
        assertThat(read).containsKey("id").doesNotContainKey("password");
        assertThat(sent).containsKey("password").doesNotContainKey("id");
        assertThat(GeneratedPackage.of("models").getDocument().getModels()).extracting(DartModel::getName)
                .noneMatch(name -> name.endsWith("Request"));
    }

    @Test
    public void keepsEqualSchemasInDifferentPlacesApart() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    Shed: {type: object, properties: {door: {type: object, properties: {width: {type: integer}}}}}",
                "    Barn: {type: object, properties: {door: {type: object, properties: {width: {type: integer}}}}}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(document);

        // then
        assertThat(generated.getDocument().getModels()).extracting(DartModel::getName)
                .containsExactlyInAnyOrder("Shed", "ShedDoor", "Barn", "BarnDoor");
    }

    @Test
    public void refusesClashingNamesNamingTheMappingThatSettlesEach() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    garden_bed: {type: object, properties: {row: {type: integer}}}",
                "    GardenBed: {type: object, properties: {row: {type: integer}}}",
        };

        // when
        Throwable refusal = catchThrowable(() -> GeneratedPackage.from(document));

        // then
        assertThat(refusal).hasStackTraceContaining("--model-name-mappings GardenBed=");
    }

    @Test
    public void settlesAClashByTheMappingItNames() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    garden_bed: {type: object, properties: {row: {type: integer}}}",
                "    GardenBed: {type: object, properties: {row: {type: integer}}}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                configurator -> configurator.setModelNameMappings(Map.of("GardenBed", "Plot")), document);

        // then
        assertThat(generated.getDocument().getModels()).extracting(DartModel::getName)
                .containsExactlyInAnyOrder("GardenBed", "Plot");
    }

    @Test
    public void refusesOperationsWhoseMethodsShareAName() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /beds: {get: {tags: [beds], operationId: list-beds, responses: {'204': {description: None}}}}",
                "  /plots: {get: {tags: [beds], operationId: list_beds, responses: {'204': {description: None}}}}",
        };

        // when
        Throwable refusal = catchThrowable(() -> GeneratedPackage.from(document));

        // then
        assertThat(refusal).hasStackTraceContaining("--operation-id-name-mappings list_beds=");
    }

    @Test
    public void readsAMemberByItsOwnNameWhereEachListsTheSameTags() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    Weight: {oneOf: [{$ref: '#/components/schemas/tons'}, {$ref: '#/components/schemas/kilos'}], discriminator: {propertyName: unit}}",
                "    tons: {type: object, required: [unit], properties: {unit: {type: string, enum: [tons, kilos]}}}",
                "    kilos: {type: object, required: [unit], properties: {unit: {type: string, enum: [tons, kilos]}}}",
        };

        // when
        DartUnion weight = GeneratedPackage.from(document).union("Weight");

        // then
        assertThat(weight.getCases().get(0).getValues()).extracting(DartModel.Entry::getValue)
                .containsExactly("'tons'", "'kilos'");
    }

    @Test
    public void ignoresAPartThatLeadsBackToItsOwnSchema() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    Bed: {allOf: [{$ref: '#/components/schemas/Bed'}, {type: object, properties: {row: {type: integer}}}]}",
        };

        // when
        DartObject bed = GeneratedPackage.from(document).object("Bed");

        // then
        assertThat(fieldsOf(bed)).containsOnlyKeys("row");
    }

    @Test
    public void numbersARepeatedOperationIdWhereValidationIsSkipped() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /beds: {get: {tags: [beds], operationId: list, responses: {'204': {description: None}}}}",
                "  /plots: {get: {tags: [beds], operationId: list, responses: {'204': {description: None}}}}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(configurator -> configurator.setValidateSpec(false), document);

        // then
        assertThat(generated.getFiles().get("lib/src/api/beds_api.dart")).contains(" list({").contains(" list0({");
    }

    @Test
    public void givesAPatchBodyOptionalFieldsHoweverDeep() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("models");

        // when
        String patch = generated.getFiles().get("lib/src/model/care_patch.dart");

        // then
        assertThat(patch).contains("final Optional<num?> litres;");
        assertThat(generated.getFiles().get("lib/src/model/plant.dart")).contains("final String? note;");
    }

    @Test
    public void readsTypesByTheAppsTypeMapping() {
        // given
        Map<String, String> types = Map.of("date", "Day");
        Map<String, String> imports = Map.of("Day", "package:days/days.dart");

        // when
        GeneratedPackage generated = GeneratedPackage.of("models",
                configurator -> configurator.setTypeMappings(types).setImportMappings(imports));

        // then
        assertThat(fieldsOf(generated.object("Plant"))).containsEntry("planted", "Day?");
        assertThat(generated.getFiles().get("lib/src/runtime/runtime.dart")).contains("export 'package:days/days.dart';");
        assertThat(generated.getFiles().get("test/plant_test.dart").lines().filter(line -> line.startsWith("import ")))
                .containsExactly("import 'dart:convert';", "import 'dart:typed_data';", "import 'package:openapi/openapi.dart';",
                        "import 'package:test/test.dart';", "import 'package:days/days.dart';");
    }

    @Test
    public void importsTheAppsTypeInTheTestOfAnOperationTakingIt() {
        // given
        String[] document = {HEAD,
                "paths: {/plants: {get: {operationId: plants, parameters: [{name: planted, in: query, required: true, schema: {type: string, format: date}}], responses: {'204': {description: Listed}}}}}"};

        // when
        GeneratedPackage generated = GeneratedPackage.from(configurator -> configurator
                .addTypeMapping("date", "Day").addImportMapping("Day", "package:days/days.dart"), document);

        // then
        String test = generated.getFiles().entrySet().stream().filter(file -> file.getKey().endsWith("_api_test.dart"))
                .map(Map.Entry::getValue).findFirst().orElseThrow();
        assertThat(test).contains("import 'package:days/days.dart';");
    }
}
