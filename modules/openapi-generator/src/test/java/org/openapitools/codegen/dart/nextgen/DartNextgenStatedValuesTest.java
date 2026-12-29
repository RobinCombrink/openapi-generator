package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.testng.annotations.Test;

import java.time.ZoneId;
import java.util.TimeZone;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenStatedValuesTest {

    private static String[] documentOf(String version, String... schemas) {
        Stream<String> head = Stream.of(
                "openapi: " + version, "info: {title: Test, version: 1.0.0}", "paths: {}", "components:", "  schemas:");
        return Stream.concat(head, Stream.of(schemas).map(schema -> "    " + schema)).toArray(String[]::new);
    }

    private static GeneratedPackage generatedIn(String zone, String... document) {
        TimeZone earlier = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone(ZoneId.of(zone)));
        try {
            return GeneratedPackage.from(document);
        } finally {
            TimeZone.setDefault(earlier);
        }
    }

    @Test
    public void keepsTheDayOfADateWhereverTheGeneratorRuns() {
        // given
        String[] document = documentOf("3.0.3", "Day: {type: string, format: date, enum: ['2024-01-15']}");

        for (String zone : new String[]{"Asia/Tokyo", "UTC", "America/New_York"}) {
            // when
            DartModel day = generatedIn(zone, document).model("Day");

            // then
            assertThat(day.getValues()).extracting(DartModel.Entry::getValue).containsExactly("'2024-01-15'");
        }
    }

    @Test
    public void keepsTheSecondsOfATimeThatHasNone() {
        // given
        String[] document = documentOf("3.0.3", "Moment: {type: string, format: date-time, enum: ['2024-01-15T10:00:00Z']}");

        // when
        DartModel moment = GeneratedPackage.from(document).model("Moment");

        // then
        assertThat(moment.getValues()).extracting(DartModel.Entry::getValue).containsExactly("'2024-01-15T10:00:00Z'");
    }

    @Test
    public void writesALargeWholeNumberAsAnInt() {
        // given
        String[] document = documentOf("3.1.0",
                "Seed: {type: integer, enum: [9007199254740993, 9223372036854775807]}",
                "Bed: {type: object, properties: {rows: {type: array, items: {type: integer}, default: [9007199254740993]}}}");

        // when
        GeneratedPackage generated = GeneratedPackage.from(document);

        // then
        assertThat(generated.model("Seed").getValues()).extracting(DartModel.Entry::getValue)
                .containsExactly("9007199254740993", "9223372036854775807");
        assertThat(generated.model("Bed").getFields().get(0).getDefaultValue())
                .isEqualTo("listOf(decodeInt)(const <Object?>[9007199254740993])");
    }

    @Test
    public void readsAWholeNumberNoIntHoldsAsANum() {
        // given
        String[] document = documentOf("3.1.0", "Seed: {type: integer, enum: [18446744073709551615]}");

        // when
        DartModel seed = GeneratedPackage.from(document).model("Seed");

        // then
        assertThat(seed.getValueType().getSource()).isEqualTo("num");
        assertThat(seed.getValues()).extracting(DartModel.Entry::getValue).containsExactly("18446744073709551615.0");
    }

    @Test
    public void saysTheDefaultOfATypeOnlyTheAppKnows() {
        // given
        String[] document = documentOf("3.1.0",
                "Bed: {type: object, properties: {price: {type: number, default: 2}, isDry: {type: boolean, default: true}}}");

        // when
        DartModel bed = GeneratedPackage.from(configurator -> configurator
                .addTypeMapping("number", "Money").addTypeMapping("boolean", "Flag"), document).model("Bed");

        // then
        assertThat(bed.getFields()).extracting(DartField::getDefaultValue).containsOnlyNulls();
        assertThat(bed.getFields()).extracting(field -> String.join(" ", field.getDoc())).containsExactly(
                "/// The server assumes `2` where this is left out.", "/// The server assumes `true` where this is left out.");
    }
}
