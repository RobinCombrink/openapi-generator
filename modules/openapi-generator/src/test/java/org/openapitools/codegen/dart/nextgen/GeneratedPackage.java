package org.openapitools.codegen.dart.nextgen;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.filter.Filter;
import ch.qos.logback.core.read.ListAppender;
import ch.qos.logback.core.spi.FilterReply;
import lombok.Getter;
import org.openapitools.codegen.ClientOptInput;
import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;
import org.openapitools.codegen.languages.DartNextgenClientCodegen;
import org.openapitools.codegen.languages.dartnextgen.DartDocument;
import org.openapitools.codegen.languages.dartnextgen.DartEnum;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.openapitools.codegen.languages.dartnextgen.DartObject;
import org.openapitools.codegen.languages.dartnextgen.DartUnion;
import org.openapitools.codegen.languages.dartnextgen.DartViews;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Getter
final class GeneratedPackage {

    private final DartDocument document;
    private final Map<String, String> files;
    private final List<String> warnings;

    private GeneratedPackage(DartDocument document, Map<String, String> files, List<String> warnings) {
        this.document = document;
        this.files = files;
        this.warnings = warnings;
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
        Logger logger = (Logger) LoggerFactory.getLogger(DartNextgenClientCodegen.class);
        ListAppender<ILoggingEvent> logged = new ListAppender<>();
        logged.addFilter(onlyOf(Thread.currentThread().getName()));
        logged.start();
        logger.addAppender(logged);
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
            List<String> warnings = logged.list.stream()
                    .filter(event -> event.getLevel().equals(Level.WARN))
                    .map(ILoggingEvent::getFormattedMessage)
                    .collect(Collectors.toList());
            return new GeneratedPackage((DartDocument) input.getConfig().additionalProperties().get("document"), files, warnings);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } finally {
            logger.detachAppender(logged);
        }
    }

    private static Filter<ILoggingEvent> onlyOf(String thread) {
        return new Filter<>() {
            @Override
            public FilterReply decide(ILoggingEvent event) {
                return event.getThreadName().equals(thread) ? FilterReply.NEUTRAL : FilterReply.DENY;
            }
        };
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

    DartEnum enumeration(String name) {
        return (DartEnum) model(name);
    }

    DartObject object(String name) {
        return (DartObject) model(name);
    }

    DartUnion union(String name) {
        return (DartUnion) model(name);
    }

    DartViews views(String name) {
        return (DartViews) model(name);
    }
}
