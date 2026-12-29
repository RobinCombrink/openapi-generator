package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

public class DartNextgenModelTest {

    private static final String HEAD = "openapi: 3.1.0\ninfo: {title: Test, version: 1.0.0}";

    private static List<String> patternsOf(DartModel union) {
        return union.getCases().stream().map(DartModel.Case::getPattern).collect(Collectors.toList());
    }

    private static List<String> subjectsOf(DartModel union) {
        return union.getCases().stream().map(DartModel.Case::getSubject).collect(Collectors.toList());
    }

    private static Map<String, String> fieldsOf(DartModel model) {
        return model.getFields().stream()
                .collect(Collectors.toMap(DartField::getName, field -> field.getType().getSource()));
    }

    @Test
    public void readsAMemberByItsDeclaredDiscriminator() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        DartModel reminder = generated.model("Reminder");

        // then
        assertThat(subjectsOf(reminder)).containsOnly("object['kind']");
        assertThat(reminder.getCases()).noneMatch(DartModel.Case::isTried);
        assertThat(generated.model("Mail").getInterfaces()).contains("Reminder");
    }

    @Test
    public void readsAMemberByAValueEachFixes() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        DartModel watering = generated.model("Watering");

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
        DartModel textOrMail = generated.model("TextOrMail");

        // then
        assertThat(patternsOf(textOrMail)).anyMatch(pattern -> pattern.contains("String"));
        assertThat(textOrMail.getCases()).noneMatch(DartModel.Case::isTried);
    }

    @Test
    public void triesEachMemberWhereNothingTellsThemApart() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        DartModel place = generated.model("Place");

        // then
        assertThat(place.getCases()).anyMatch(DartModel.Case::isTried);
    }

    @Test
    public void takesTheFieldsOfAnObjectAMemberOnlyWraps() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("one-of");

        // when
        DartModel fixed = generated.model("GoalFixed");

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
        Map<String, String> holder = fieldsOf(generated.model("Holder"));

        // then
        assertThat(holder).containsEntry("mail", "Mail?");
        assertThat(generated.getDocument().getModels()).extracting(DartModel::getName).noneMatch(name -> name.contains("HolderMail"));
    }

    @Test
    public void givesAnAnyOfOneSchemaAndNullTheSchemasOwnType() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("any-of");

        // when
        Map<String, String> member = fieldsOf(generated.model("Member"));

        // then
        assertThat(member).containsEntry("mailbox", "Mailbox?");
    }

    @Test
    public void givesListedValuesBesideAnyTextThePlainTextType() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("any-of");

        // when
        Map<String, String> member = fieldsOf(generated.model("Member"));

        // then
        assertThat(member).containsEntry("plan", "String?");
    }

    @Test
    public void givesAnyOfOverlappingObjectsAViewForEach() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("any-of");

        // when
        DartModel contact = generated.model("Contact");

        // then
        assertThat(contact.isViews()).isTrue();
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
        Map<String, String> read = fieldsOf(generated.model("User"));
        Map<String, String> sent = fieldsOf(generated.model("UserRequest"));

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
        DartModel weight = GeneratedPackage.from(document).model("Weight");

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
        DartModel bed = GeneratedPackage.from(document).model("Bed");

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
        assertThat(fieldsOf(generated.model("Plant"))).containsEntry("planted", "Day?");
        assertThat(generated.getFiles().get("lib/src/runtime/runtime.dart")).contains("export 'package:days/days.dart';");
    }
}
