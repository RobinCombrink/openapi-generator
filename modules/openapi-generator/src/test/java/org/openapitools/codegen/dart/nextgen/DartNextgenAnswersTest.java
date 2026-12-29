package org.openapitools.codegen.dart.nextgen;

import org.testng.annotations.Test;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenAnswersTest {

    private static String beds(String... responses) {
        return GeneratedPackage.from(Stream.concat(Stream.of(
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds:",
                "    get:",
                "      tags: [beds]",
                "      operationId: getBed",
                "      responses:"
        ), Stream.of(responses).map(line -> "        " + line)).toArray(String[]::new)).getFiles().get("lib/src/api/beds_api.dart");
    }

    @Test
    public void readsEachStatusInItsOwnMediaTypeWhereBothGiveText() {
        // given
        String asJson = "'200': {description: One, content: {application/json: {schema: {type: string}}}}";
        String asText = "'201': {description: New, content: {text/plain: {schema: {type: string}}}}";

        // when
        String api = beds(asJson, asText);

        // then
        assertThat(api).contains("ApiCall<String> getBed(")
                .containsSubsequence("'201': textBody,", "'2XX': jsonBody(decodeString),");
    }

    @Test
    public void readsTheDocumentedStatusWhereAnyOtherSuccessIsEmpty() {
        // given
        String one = "'200': {description: One, content: {application/json: {schema: {type: string}}}}";
        String other = "'2XX': {description: Nothing}";

        // when
        String api = beds(one, other);

        // then
        assertThat(api).contains("ApiCall<String?> getBed(")
                .containsSubsequence("'200': jsonBody(decodeString),", "'2XX': (_) => null,");
    }

    @Test
    public void givesAClassForEachStatusWhereNullIsABodyToo() {
        // given
        String one = "'200': {description: One, content: {application/json: {schema: {type: [string, 'null']}}}}";
        String none = "'204': {description: None}";

        // when
        String api = beds(one, none);

        // then
        assertThat(api).contains("ApiCall<GetBedSuccess> getBed(")
                .contains("sealed class GetBedSuccess {}")
                .contains("final class GetBedOk implements GetBedSuccess")
                .contains("final class GetBedNoContent implements GetBedSuccess");
    }

    @Test
    public void takesTheBytesOfAnswersThatAreNotAllJson() {
        // given
        String json = "{application/json: {schema: {type: string}}}";
        String picture = "{image/png: {}}";
        String text = "{text/plain: {schema: {type: string}}}";

        // when
        String allJson = beds("'200': {description: One, content: " + json + "}", "'400': {description: Bad, content: " + text + "}");
        String pictureToo = beds("'200': {description: One, content: " + json + "}", "'206': {description: Part, content: " + picture + "}");
        String failsInPicture = beds("'200': {description: One, content: " + json + "}", "'400': {description: Bad, content: " + picture + "}");

        // then
        assertThat(allJson).doesNotContain("isAnsweredInJson: false");
        assertThat(pictureToo).contains("isAnsweredInJson: false");
        assertThat(failsInPicture).contains("isAnsweredInJson: false");
    }
}
