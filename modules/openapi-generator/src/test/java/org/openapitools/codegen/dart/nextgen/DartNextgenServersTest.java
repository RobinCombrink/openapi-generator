package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.openapitools.codegen.languages.dartnextgen.DartServers;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

public class DartNextgenServersTest {

    private static List<String> namesOf(String... servers) {
        return GeneratedPackage.from(
                "openapi: 3.1.0",
                "info: {title: Test, version: 1.0.0}",
                "paths: {}",
                "servers: [" + String.join(", ", servers) + "]").getDocument().getServers().getAddresses().stream()
                .map(DartServers.Address::getName).collect(Collectors.toList());
    }

    @Test
    public void namesAServerDescribedInNoLatinLetter() {
        // given
        String server = "{url: 'https://a.example.com', description: Дом}";

        // when
        List<String> names = namesOf(server);

        // then
        assertThat(names).containsExactly("symbol1044Symbol1086Symbol1084");
    }

    @Test
    public void namesAServerDescribedInNoWordByItsHost() {
        // given
        String server = "{url: 'https://a.example.com', description: '***'}";

        // when
        List<String> names = namesOf(server);

        // then
        assertThat(names).containsExactly("aExampleCom");
    }

    @Test
    public void namesServersOfOneDescriptionByTheirHosts() {
        // given
        String first = "{url: 'https://eu.example.com', description: Live}";
        String second = "{url: 'https://us.example.com', description: Live}";
        String other = "{url: 'https://test.example.com', description: Test}";

        // when
        List<String> names = namesOf(first, second, other);

        // then
        assertThat(names).containsExactly("euExampleCom", "usExampleCom", "test");
    }

    @Test
    public void namesServersOfOneHostByTheirPathsToo() {
        // given
        String first = "{url: 'https://example.com/v1', description: Live}";
        String second = "{url: 'https://example.com/v2', description: Live}";

        // when
        List<String> names = namesOf(first, second);

        // then
        assertThat(names).containsExactly("exampleComV1", "exampleComV2");
    }

    @Test
    public void addsADefaultToTheEnumThatLacksIt() {
        // given
        String server = "{url: 'https://{region}.example.com', variables: {region: {default: mars, enum: [eu, us]}}}";

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                "openapi: 3.0.4",
                "info: {title: Test, version: 1.0.0}",
                "paths: {}",
                "servers: [" + server + "]");

        // then
        DartServers.Address address = generated.getDocument().getServers().getAddresses().get(0);
        DartServers.Variable region = address.getVariables().get(0);
        assertThat(address.getLiteral()).isEqualTo("'https://mars.example.com'");
        assertThat(region.getDefaultValue()).isEqualTo("ServerRegion.mars");
        assertThat(region.getValues()).extracting(DartModel.Entry::getName).containsExactly("eu", "us", "mars");
        assertThat(generated.getWarnings())
                .containsOnlyOnce("The default `mars` of the server variable `region` is not in its enum, and was added to it.");
    }

    @Test
    public void assumesTheFirstListedValueOfAServerVariableWithoutADefault() {
        // given
        String server = "{url: 'https://{region}.example.com', variables: {region: {enum: [eu, us]}}}";

        // when
        DartServers.Address address = GeneratedPackage.from(configurator -> configurator.setValidateSpec(false),
                "openapi: 3.0.4",
                "info: {title: Test, version: 1.0.0}",
                "paths: {}",
                "servers: [" + server + "]").getDocument().getServers().getAddresses().get(0);

        // then
        assertThat(address.getLiteral()).isEqualTo("'https://eu.example.com'");
        assertThat(address.getVariables().get(0).getDefaultValue()).isEqualTo("ServerRegion.eu");
        assertThat(address.getVariables().get(0).getValues()).extracting(DartModel.Entry::getName).containsExactly("eu", "us");
    }

    @Test
    public void refusesValuesOfAServerVariableThatGiveOneName() {
        // given
        String server = "{url: 'https://{region}.example.com', variables: {region: {default: us-east, enum: [us_east, eu]}}}";

        // when
        Throwable refusal = catchThrowable(() -> GeneratedPackage.from(
                "openapi: 3.0.4",
                "info: {title: Test, version: 1.0.0}",
                "paths: {}",
                "servers: [" + server + "]"));

        // then
        assertThat(refusal).hasStackTraceContaining("us-east").hasStackTraceContaining("us_east");
    }

    @Test
    public void namesServersOfOneHostAndPathByTheirPortsToo() {
        // given
        String first = "{url: 'http://localhost:3000', description: Local}";
        String second = "{url: 'http://localhost:4000/', description: Local}";
        String unported = "{url: 'http://localhost', description: Local}";

        // when
        List<String> names = namesOf(first, second, unported);

        // then
        assertThat(names).containsExactly("localhost3000", "localhost4000", "localhost");
    }

    @Test
    public void namesServersThatDifferOnlyInSchemeByTheirSchemesToo() {
        // given
        String first = "{url: 'https://example.com/v1', description: Live}";
        String second = "{url: 'http://example.com/v1', description: Live}";

        // when
        List<String> names = namesOf(first, second);

        // then
        assertThat(names).containsExactly("httpsExampleComV1", "httpExampleComV1");
    }

    @Test
    public void refusesServersWhoseAddressesGiveOneName() {
        // given
        String first = "{url: 'https://example.com/flower-beds', description: Live}";
        String second = "{url: 'https://example.com/flower_beds', description: Live}";

        // when
        Throwable refusal = catchThrowable(() -> namesOf(first, second));

        // then
        assertThat(refusal).hasStackTraceContaining("https://example.com/flower-beds")
                .hasStackTraceContaining("https://example.com/flower_beds");
    }
}
