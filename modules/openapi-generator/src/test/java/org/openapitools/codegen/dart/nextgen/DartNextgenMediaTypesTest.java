package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartOperation;
import org.testng.annotations.Test;

import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenMediaTypesTest {

    private static final String BED = "{schema: {type: object, properties: {title: {type: string}}}}";
    private static final String TEXT = "{schema: {type: string}}";
    private static final String FILE = "{schema: {type: string, format: binary}}";

    private static Map<String, DartOperation.Method> methodsOf(String body, String answer) {
        String[] document = {
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths:",
                "  /beds:",
                "    put:",
                "      tags: [beds]",
                "      operationId: saveBed",
                "      requestBody: {required: true, content: {" + body + "}}",
                "      responses: {'200': {description: Saved, content: {" + answer + "}}}",
        };
        return GeneratedPackage.from(document).getDocument().getDartApis().get(0).getMethods().stream()
                .collect(Collectors.toMap(DartOperation.Method::getName, method -> method));
    }

    @Test
    public void givesThePlainNameToJsonOfferedAfterAForm() {
        // given
        String body = "application/x-www-form-urlencoded: " + BED + ", application/json: " + BED.replace("title", "name");

        // when
        Map<String, DartOperation.Method> methods = methodsOf(body, "text/plain: " + TEXT);

        // then
        assertThat(methods).containsOnlyKeys("saveBed", "saveBedAsForm");
        assertThat(methods.get("saveBed").getBody()).startsWith("JsonBody(");
        assertThat(methods.get("saveBedAsForm").getBody()).startsWith("FormBody(");
    }

    @Test
    public void givesThePlainNameToTheFirstMediaTypeWhereNoneIsJson() {
        // given
        String answer = "text/csv: " + TEXT + ", image/png: {}";

        // when
        Map<String, DartOperation.Method> methods = methodsOf("application/json: " + BED, answer);

        // then
        assertThat(methods).containsOnlyKeys("saveBed", "saveBedAsPng");
        assertThat(methods.get("saveBed").getAccept()).contains("text/csv");
        assertThat(methods.get("saveBedAsPng").getAccept()).contains("image/png");
    }

    @Test
    public void givesEachKindOfJsonAMethodWhereNoneIsPlain() {
        // given
        String answer = "application/hal+json: " + BED + ", application/problem+json: " + BED;

        // when
        Map<String, DartOperation.Method> methods = methodsOf("application/json: " + BED, answer);

        // then
        assertThat(methods).containsOnlyKeys("saveBed", "saveBedAsProblemJson");
        assertThat(methods.get("saveBed").getAccept()).contains("application/hal+json");
        assertThat(methods.get("saveBedAsProblemJson").getAccept()).contains("application/problem+json");
    }

    @Test
    public void sendsAndReadsTextOfAnyMediaTypeAsText() {
        // given
        String any = "'*/*': " + TEXT;

        // when
        DartOperation.Method method = methodsOf(any, any).get("saveBed");

        // then
        assertThat(method.getPositional()).containsExactly("String body");
        assertThat(method.getBody()).startsWith("TextBody(body, ");
        assertThat(method.getAnswerType()).isEqualTo("String");
        assertThat(method.getSuccesses()).extracting(DartOperation.Decoder::getSource).containsExactly("textBody");
    }

    @Test
    public void sendsAndReadsBytesOfAnyMediaTypeAsAFile() {
        // given
        String any = "'*/*': " + FILE;

        // when
        DartOperation.Method method = methodsOf(any, any).get("saveBed");

        // then
        assertThat(method.getPositional()).containsExactly("UploadFile body");
        assertThat(method.getBody()).startsWith("FileBody(body");
        assertThat(method.isDownload()).isTrue();
        assertThat(method.getSuccesses()).extracting(DartOperation.Decoder::getSource).containsExactly("bytesBody");
    }
}
