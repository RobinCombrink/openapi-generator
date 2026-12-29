package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartEnum;
import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.openapitools.codegen.languages.dartnextgen.DartObject;
import org.openapitools.codegen.languages.dartnextgen.DartSource;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenStatedValuesTest {

    private static String[] documentOf(String version, String... schemas) {
        Stream<String> head = Stream.of(
                "openapi: " + version, "info: {title: Test, version: 1.0.0}", "paths: {}", "components:", "  schemas:");
        return Stream.concat(head, Stream.of(schemas).map(schema -> "    " + schema)).toArray(String[]::new);
    }

    @Test
    public void keepsTheDayOfADateWhereverTheGeneratorRuns() {
        // given
        LocalDate stated = LocalDate.of(2024, 1, 15);

        for (String name : new String[]{"Asia/Tokyo", "UTC", "America/New_York"}) {
            // when
            ZoneId zone = ZoneId.of(name);
            String day = DartSource.dayOf(Date.from(stated.atStartOfDay(zone).toInstant()), zone);

            // then
            assertThat(day).isEqualTo("2024-01-15");
        }
    }

    @Test
    public void writesTheDayTheDocumentLists() {
        // given
        String[] document = documentOf("3.0.3", "Day: {type: string, format: date, enum: ['2024-01-15']}");

        // when
        DartEnum day = GeneratedPackage.from(document).enumeration("Day");

        // then
        assertThat(day.getValues()).extracting(DartModel.Entry::getValue).containsExactly("'2024-01-15'");
    }

    @Test
    public void saysTheDefaultOfAParameterThatListsItsValues() {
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
                "        - {name: soil, in: query, schema: {type: string, enum: [clay, sand], default: sand}}",
                "      responses: {'204': {description: Done}}",
        };

        // when
        String api = GeneratedPackage.from(document).getFiles().get("lib/src/api/beds_api.dart");

        // then
        assertThat(api).containsOnlyOnce("/// [soil]: The server assumes `sand` where this is left out.");
    }

    @Test
    public void keepsTheSecondsOfATimeThatHasNone() {
        // given
        String[] document = documentOf("3.0.3", "Moment: {type: string, format: date-time, enum: ['2024-01-15T10:00:00Z']}");

        // when
        DartEnum moment = GeneratedPackage.from(document).enumeration("Moment");

        // then
        assertThat(moment.getValues()).extracting(DartModel.Entry::getValue).containsExactly("'2024-01-15T10:00:00Z'");
    }

    @Test
    public void writesALargeWholeNumberAsASumOfNumbersADoubleHolds() {
        // given
        String[] document = documentOf("3.1.0",
                "Seed: {type: integer, enum: [9007199254740992, 9007199254740993, 9223372036854775807, -9007199254740993, -9223372036854775808]}",
                "Bed: {type: object, properties: {rows: {type: array, items: {type: integer}, default: [9007199254740993]}, "
                        + "seed: {type: integer, enum: [5, 9007199254740993], default: 9007199254740993}}}");

        // when
        GeneratedPackage generated = GeneratedPackage.from(document);

        // then
        assertThat(generated.enumeration("Seed").getValues()).extracting(DartModel.Entry::getValue).containsExactly(
                "9007199254740992", "9007199254740992 + 1", "9223372036854774784 + 1023", "-9007199254740992 - 1", "-9223372036854775808");
        assertThat(generated.object("Bed").getFields()).extracting(DartField::getDefaultValue).containsExactly(
                "listOf(decodeInt)(const <Object?>[9007199254740992 + 1])", "BedSeed.number9007199254740993");
    }

    @Test
    public void matchesALargeWholeNumberWithAConstantPattern() {
        // given
        String[] document = documentOf("3.1.0", "Seed: {type: integer, enum: [5, 9007199254740993]}");

        // when
        DartEnum seed = GeneratedPackage.from(document).enumeration("Seed");

        // then
        assertThat(seed.getValues()).extracting(DartModel.Entry::getPattern).containsExactly("5", "const (9007199254740992 + 1)");
    }

    @Test
    public void readsAWholeNumberNoIntHoldsAsANum() {
        // given
        String[] document = documentOf("3.1.0", "Seed: {type: integer, enum: [18446744073709551615]}");

        // when
        DartEnum seed = GeneratedPackage.from(document).enumeration("Seed");

        // then
        assertThat(seed.getValueType().getSource()).isEqualTo("num");
        assertThat(seed.getValues()).extracting(DartModel.Entry::getValue).containsExactly("18446744073709551615.0");
    }

    @Test
    public void keepsAFixedDateTimeOrBase64AsItsText() {
        // given
        String[] document = documentOf("3.1.0",
                "Opening: {type: object, required: [day, until, at, seal, shed, rows], properties: {"
                        + "day: {type: string, format: date, const: '2024-03-01'}, "
                        + "until: {type: string, format: date, const: 'further notice'}, "
                        + "at: {type: string, format: date-time, const: '2024-03-01T08:00:00Z'}, "
                        + "seal: {type: string, format: byte, const: 'AQI='}, "
                        + "shed: {type: string, format: uuid, const: 'north'}, rows: {type: number, const: 2}}}");

        // when
        DartObject opening = GeneratedPackage.from(
                configurator -> configurator.addTypeMapping("uuid", "ShedId"), document).object("Opening");

        // then
        assertThat(opening.getFixed()).extracting(DartField::getFixedArgument).containsExactly(
                "day: '2024-03-01'", "until: 'further notice'", "at: '2024-03-01T08:00:00Z'",
                "seal: 'AQI='", "shed: ShedId.fromJson('north')", "rows: 2");
        assertThat(opening.getFixed()).extracting(field -> field.getType().getSource())
                .containsExactly("String", "String", "String", "String", "ShedId", "num");
    }

    @Test
    public void leavesConstOutOnlyWhereTheAppsOwnTypeReadsAFixedValue() {
        // given
        String[] document = documentOf("3.1.0",
                "Named: {type: object, required: [kind], properties: {kind: {type: string, const: rose}}}",
                "Opened: {type: object, required: [day], properties: {day: {type: string, format: date, const: '2024-03-01'}}}",
                "Shed: {type: object, required: [kind, id], discriminator: {propertyName: kind}, "
                        + "properties: {kind: {type: string}, id: {type: string, format: uuid, const: north}}}",
                "Barn: {allOf: [{$ref: '#/components/schemas/Shed'}, {type: object, properties: {size: {type: integer}}}]}");

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                configurator -> configurator.addTypeMapping("uuid", "ShedId"), document);

        // then
        assertThat(generated.object("Named").isConstant()).isTrue();
        assertThat(generated.object("Opened").isConstant()).isTrue();
        assertThat(generated.object("Shed").isConstant()).isFalse();
        assertThat(generated.object("Barn").isConstant()).isFalse();
    }

    @Test
    public void readsTheOneListedValueOfBytesAsItsBase64Text() {
        // given
        String[] document = documentOf("3.0.3", "Seal: {type: string, format: byte, enum: ['AQI=']}");

        // when
        DartEnum seal = GeneratedPackage.from(document).enumeration("Seal");

        // then
        assertThat(seal.getValues()).extracting(DartModel.Entry::getValue).containsExactly("'AQI='");
    }

    @Test
    public void saysTheDefaultOfATypeOnlyTheAppKnows() {
        // given
        String[] document = documentOf("3.1.0",
                "Bed: {type: object, properties: {price: {type: number, default: 2}, isDry: {type: boolean, default: true}}}");

        // when
        DartObject bed = GeneratedPackage.from(configurator -> configurator
                .addTypeMapping("number", "Money").addTypeMapping("boolean", "Flag"), document).object("Bed");

        // then
        assertThat(bed.getFields()).extracting(DartField::getDefaultValue).containsOnlyNulls();
        assertThat(bed.getFields()).extracting(field -> String.join(" ", field.getDoc())).containsExactly(
                "/// The server assumes `2` where this is left out.", "/// The server assumes `true` where this is left out.");
    }
}
