package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.ReservedNames;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenReservedNamesTest {

    private static final Pattern EXPORT = Pattern.compile("export '(\\w+\\.dart)'");
    private static final Pattern TYPE = Pattern.compile(
            "(?m)^(?:abstract |sealed |final |interface )*(?:class|enum|typedef|extension type const|extension) ([A-Z]\\w*)");
    private static final Pattern FUNCTION = Pattern.compile("(?m)^(?:\\(\\{.*?}\\)\\? )?[^\\s/_}@(][^\\n(]*?\\b([a-z]\\w*)(?:<[^()]*?>)?\\(");
    private static final Pattern ATTEMPT = Pattern.compile("(?m)^\\(\\{.*?}\\)\\? ([a-z]\\w*)");
    private static final Pattern CONSTANT = Pattern.compile("(?m)^(?:const|final) ([a-z]\\w*) =");

    @DataProvider
    public static Object[] clients() {
        return new Object[]{"http", "dio"};
    }

    private static List<String> foundIn(String source, Pattern pattern) {
        return pattern.matcher(source).results().map(match -> match.group(1)).collect(Collectors.toList());
    }

    private static String runtimeOf(String client) {
        Map<String, String> files = GeneratedPackage.of("operations", configurator -> configurator.setLibrary(client)).getFiles();
        return foundIn(files.get("lib/src/runtime/runtime.dart"), EXPORT).stream()
                .map(file -> files.get("lib/src/runtime/" + file))
                .collect(Collectors.joining("\n"));
    }

    @Test(dataProvider = "clients")
    public void keepsTheClassesOfTheRuntimeFromTheDocument(String client) {
        // given
        String runtime = runtimeOf(client);

        // when
        List<String> declared = foundIn(runtime, TYPE);

        // then
        assertThat(declared).contains("ApiClient", "Decoder", "ApiHeaders", "ParameterStyle", "SendRequest");
        assertThat(declared).allMatch(ReservedNames::isClass);
    }

    @Test(dataProvider = "clients")
    public void keepsTheFunctionsOfTheRuntimeFromTheDocument(String client) {
        // given
        String runtime = runtimeOf(client);

        // when
        List<String> declared = foundIn(runtime, FUNCTION);
        declared.addAll(foundIn(runtime, ATTEMPT));
        declared.addAll(foundIn(runtime, CONSTANT));

        // then
        assertThat(declared).contains("attempt", "statusCodeOf", "tupleOf", "deepEquality");
        assertThat(declared).allMatch(ReservedNames::isMember)
                .allMatch(ReservedNames::isParameter)
                .allMatch(ReservedNames::isEnumValue);
    }
}
