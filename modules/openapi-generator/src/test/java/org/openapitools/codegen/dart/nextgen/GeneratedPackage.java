package org.openapitools.codegen.dart.nextgen;

import lombok.Getter;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;
import org.openapitools.codegen.languages.dartnextgen.DartDocument;
import org.openapitools.codegen.languages.dartnextgen.DartModel;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
final class GeneratedPackage {

    private final DartDocument document;
    private final Map<String, String> files;

    private GeneratedPackage(DartDocument document, Map<String, String> files) {
        this.document = document;
        this.files = files;
    }

    static GeneratedPackage of(String feature) {
        return of(feature, configurator -> {
        });
    }

    static GeneratedPackage of(String feature, Consumer<CodegenConfigurator> configure) {
        return generate("src/test/resources/3_1/dart-nextgen/" + feature + ".yaml", configure);
    }

    static GeneratedPackage from(String... lines) {
        return from(configurator -> {
        }, lines);
    }

    static GeneratedPackage from(Consumer<CodegenConfigurator> configure, String... lines) {
        try {
            Path document = Files.createTempFile("document", ".yaml");
            document.toFile().deleteOnExit();
            Files.writeString(document, String.join("\n", lines));
            return generate(document.toString(), configure);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static GeneratedPackage generate(String document, Consumer<CodegenConfigurator> configure) {
        try {
            Path folder = Files.createTempDirectory("dart-nextgen");
            CodegenConfigurator configurator = new CodegenConfigurator()
                    .setGeneratorName("dart-nextgen")
                    .setInputSpec(document)
                    .setOutputDir(folder.toString());
            configure.accept(configurator);
            ClientOptInput input = configurator.toClientOptInput();
            new DefaultGenerator().opts(input).generate();
            Map<String, String> files = read(folder);
            org.apache.commons.io.FileUtils.deleteDirectory(folder.toFile());
            return new GeneratedPackage((DartDocument) input.getConfig().additionalProperties().get("document"), files);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static Map<String, String> read(Path folder) throws IOException {
        try (Stream<Path> paths = Files.walk(folder)) {
            return paths.filter(Files::isRegularFile).collect(Collectors.toMap(
                    path -> folder.relativize(path).toString().replace('\\', '/'), GeneratedPackage::textOf,
                    (first, second) -> first, TreeMap::new));
        }
    }

    private static String textOf(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    DartModel model(String name) {
        return document.getModels().stream().filter(model -> model.getName().equals(name)).findFirst().orElse(null);
    }
}
