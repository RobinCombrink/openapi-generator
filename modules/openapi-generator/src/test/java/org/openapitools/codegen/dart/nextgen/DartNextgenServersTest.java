package org.openapitools.codegen.dart.nextgen;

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
    public void refusesServersWhoseAddressesGiveOneName() {
        // given
        String first = "{url: 'https://example.com/v1', description: Live}";
        String second = "{url: 'http://example.com/v1', description: Live}";

        // when
        Throwable refusal = catchThrowable(() -> namesOf(first, second));

        // then
        assertThat(refusal).hasStackTraceContaining("https://example.com/v1")
                .hasStackTraceContaining("http://example.com/v1");
    }
}
