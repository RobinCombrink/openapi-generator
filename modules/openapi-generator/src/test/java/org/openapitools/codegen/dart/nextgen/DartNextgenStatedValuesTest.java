package org.openapitools.codegen.dart.nextgen;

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
}
