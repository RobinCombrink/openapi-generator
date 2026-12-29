package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.CodegenConstants;
import org.testng.annotations.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenWrittenFilesTest {

    private static Map<String, String> filesWithout(String part) {
        return GeneratedPackage.of("limits", configurator -> configurator.addGlobalProperty(part, "false")).getFiles();
    }

    @Test
    public void leavesOutThePagesOfClassesOfOperationsWhereAsked() {
        // given
        String page = "doc/SeedsApi.md";

        // when
        Map<String, String> files = filesWithout(CodegenConstants.API_DOCS);

        // then
        assertThat(files).doesNotContainKey(page).containsKeys("doc/Seed.md", "test/seeds_api_test.dart", "test/seed_test.dart");
    }

    @Test
    public void leavesOutTheTestsOfOperationsWhereAsked() {
        // given
        String test = "test/seeds_api_test.dart";

        // when
        Map<String, String> files = filesWithout(CodegenConstants.API_TESTS);

        // then
        assertThat(files).doesNotContainKey(test).containsKeys("doc/SeedsApi.md", "doc/Seed.md", "test/seed_test.dart");
    }

    @Test
    public void leavesOutTheTestsOfModelsWhereAsked() {
        // given
        String test = "test/seed_test.dart";

        // when
        Map<String, String> files = filesWithout(CodegenConstants.MODEL_TESTS);

        // then
        assertThat(files).doesNotContainKey(test).containsKeys("doc/SeedsApi.md", "doc/Seed.md", "test/seeds_api_test.dart");
    }

    @Test
    public void saysInTheReadmeWhatABrowserDoesOtherwise() {
        // given
        GeneratedPackage generated = GeneratedPackage.of("limits");

        // when
        String readme = generated.getFiles().get("README.md");

        // then
        assertThat(readme).containsSubsequence("## In a browser", "2^53", "Access-Control-Expose-Headers", "cookie", "file", "\n## ");
    }
}
