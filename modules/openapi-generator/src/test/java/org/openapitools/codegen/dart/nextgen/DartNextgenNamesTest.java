package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartEnum;
import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartModel;
import org.openapitools.codegen.languages.dartnextgen.DartObject;
import org.openapitools.codegen.languages.dartnextgen.DartUnion;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenNamesTest {

    private static final String HEAD = "openapi: 3.1.0\ninfo: {title: Test, version: 1.0.0}";

    @Test
    public void namesAPropertyWrittenInNoLatinLetter() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components: {schemas: {Bed: {type: object, properties: {名称: {type: string}, 名: {type: string}}}}}",
        };

        // when
        DartObject bed = GeneratedPackage.from(document).object("Bed");

        // then
        assertThat(bed.getFields()).extracting(DartField::getName).containsExactly("symbol21517Symbol31216", "symbol21517");
    }

    @Test
    public void namesAnEnumValueWrittenInNoLatinLetter() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components: {schemas: {Answer: {type: string, enum: [是, 否]}}}",
        };

        // when
        DartEnum answer = GeneratedPackage.from(document).enumeration("Answer");

        // then
        assertThat(answer.getValues()).extracting(DartModel.Entry::getName).containsExactly("symbol26159", "symbol21542");
    }

    @Test
    public void namesACharacterByOneNumberHoweverUnicodeStoresIt() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components: {schemas: {Mood: {type: string, enum: [😀, 𠮷]}}}",
        };

        // when
        DartEnum mood = GeneratedPackage.from(document).enumeration("Mood");

        // then
        assertThat(mood.getValues()).extracting(DartModel.Entry::getName).containsExactly("symbol128512", "symbol134071");
    }

    @Test
    public void keepsTheStatedNamesBesideTheirValuesWhereNullOrARepeatIsListed() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    Stock:",
                "      type: [string, 'null']",
                "      enum: [null, a, a, b]",
                "      x-enum-varnames: [unknown, growing, growingToo, sold]",
                "      x-enum-descriptions: [Not known, Still growing, Still growing too, Sold already]",
        };

        // when
        DartEnum stock = GeneratedPackage.from(document).enumeration("Stock");

        // then
        assertThat(stock.getValues()).extracting(DartModel.Entry::getName).containsExactly("growing", "sold");
        assertThat(stock.getValues()).extracting(DartModel.Entry::getValue).containsExactly("'a'", "'b'");
        assertThat(stock.getValues()).extracting(DartModel.Entry::getNotes).containsExactly("Still growing", "Sold already");
    }

    @Test
    public void namesWhatIsWrittenInCapitalsAsOrdinaryWords() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    Stock: {type: string, enum: [IN_STOCK, SOLD]}",
                "    Bed: {type: object, properties: {ROW_NUMBER: {type: integer}}}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(document);

        // then
        assertThat(generated.enumeration("Stock").getValues()).extracting(DartModel.Entry::getName).containsExactly("inStock", "sold");
        assertThat(generated.object("Bed").getFields()).extracting(DartField::getName).containsExactly("rowNumber");
    }

    @Test
    public void keepsSchemasWrittenInNoLatinLetterApart() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    是: {type: object, properties: {row: {type: integer}}}",
                "    否: {type: object, properties: {row: {type: integer}}}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(
                configurator -> configurator.setValidateSpec(false).addAdditionalProperty("modelNameSuffix", "Dto"), document);

        // then
        assertThat(generated.getDocument().getModels()).extracting(DartModel::getName)
                .containsExactlyInAnyOrder("Symbol26159Dto", "Symbol21542Dto");
    }

    @Test
    public void escapesADiscriminatorWhoseNameDartWouldReadAsAVariable() {
        // given
        String[] document = {
                HEAD,
                "paths: {}",
                "components:",
                "  schemas:",
                "    Pet:",
                "      oneOf: [{$ref: '#/components/schemas/Cat'}, {$ref: '#/components/schemas/Dog'}]",
                "      discriminator: {propertyName: $type}",
                "    Cat: {type: object, required: [$type], properties: {$type: {type: string}}}",
                "    Dog: {type: object, required: [$type], properties: {$type: {type: string}}}",
        };

        // when
        DartUnion pet = GeneratedPackage.from(document).union("Pet");

        // then
        assertThat(pet.getCases()).extracting(DartUnion.Case::getLocation).containsExactly("'Pet.\\$type'");
    }

    @Test
    public void keepsTagsAndPathsWrittenInNoLatinLetterApart() {
        // given
        String[] document = {
                HEAD,
                "paths:",
                "  /是: {get: {tags: [是], responses: {'204': {description: None}}}}",
                "  /否: {get: {tags: [否], responses: {'204': {description: None}}}}",
        };

        // when
        GeneratedPackage generated = GeneratedPackage.from(document);

        // then
        assertThat(generated.getFiles().get("lib/src/api/symbol26159_api.dart")).contains(" symbol26159Get(");
        assertThat(generated.getFiles().get("lib/src/api/symbol21542_api.dart")).contains(" symbol21542Get(");
    }
}
