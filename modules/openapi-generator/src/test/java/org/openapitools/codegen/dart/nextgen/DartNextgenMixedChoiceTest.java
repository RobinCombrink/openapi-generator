package org.openapitools.codegen.dart.nextgen;

import org.openapitools.codegen.languages.dartnextgen.DartClass;
import org.openapitools.codegen.languages.dartnextgen.DartField;
import org.openapitools.codegen.languages.dartnextgen.DartUnion;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class DartNextgenMixedChoiceTest {

    private static final String[] HEAD = {
            "openapi: 3.1.0",
            "info: {title: Test, version: 1.0.0}",
            "paths: {}",
            "components:",
            "  schemas:",
            "    Email: {type: object, required: [email], properties: {email: {type: string}}}",
            "    Phone: {type: object, required: [phone], properties: {phone: {type: string}}}",
    };
    private static final String ID = "required: [id], properties: {id: {type: string}}";

    private static GeneratedPackage generated(String... schemas) {
        return GeneratedPackage.from(Stream.concat(Stream.of(HEAD), Stream.of(schemas).map(schema -> "    " + schema))
                .toArray(String[]::new));
    }

    private static List<String> namesIn(DartClass model) {
        return model.getFields().stream().map(DartField::getName).collect(Collectors.toList());
    }

    @Test
    public void givesTheSharedFieldsToTheObjectsOfAChoiceOnly() {
        // given
        String contact = "Contact: {" + ID + ", oneOf: [{$ref: '#/components/schemas/Email'}, {type: string}]}";

        // when
        GeneratedPackage generated = generated(contact);

        // then
        DartUnion union = generated.union("Contact");
        assertThat(union.getMemberClasses()).containsExactly("ContactEmail", "ContactString");
        assertThat(union.getWrappers()).extracting(DartUnion.Wrapper::getName).containsExactly("ContactString");
        assertThat(namesIn(generated.object("ContactEmail"))).containsExactlyInAnyOrder("id", "email");
        assertThat(union.getListed()).isEmpty();
        assertThat(generated.getDocument().getRawParts()).isEmpty();
        assertThat(generated.getDocument().getLeftOut()).isEmpty();
    }

    @Test
    public void leavesOutWhatIsNoObjectWhereTheChoiceSaysItIsOne() {
        // given
        String contact = "Contact: {type: object, " + ID + ", oneOf: [{$ref: '#/components/schemas/Email'}, "
                + "{$ref: '#/components/schemas/Phone'}, {type: string}]}";

        // when
        GeneratedPackage generated = generated(contact);

        // then
        assertThat(generated.union("Contact").getMemberClasses()).containsExactly("ContactEmail", "ContactPhone");
        assertThat(namesIn(generated.union("Contact"))).containsExactly("id");
        assertThat(generated.getDocument().getLeftOut())
                .containsExactly("Contact takes only objects, so a member of type string is left out");
    }

    @Test
    public void leavesOutWhatIsNoObjectWhereAPartSaysTheChoiceIsOne() {
        // given
        String named = "Named: {type: object, " + ID + "}";
        String contact = "Contact: {allOf: [{$ref: '#/components/schemas/Named'}], "
                + "oneOf: [{$ref: '#/components/schemas/Email'}, {$ref: '#/components/schemas/Phone'}, {type: string}]}";

        // when
        GeneratedPackage generated = generated(named, contact);

        // then
        assertThat(generated.union("Contact").getMemberClasses()).containsExactly("ContactEmail", "ContactPhone");
        assertThat(generated.getDocument().getLeftOut()).hasSize(1);
    }

    @Test
    public void givesTheSharedFieldsToTheObjectsOfAnAnyOfOnly() {
        // given
        String contact = "Contact: {" + ID + ", anyOf: [{$ref: '#/components/schemas/Email'}, "
                + "{$ref: '#/components/schemas/Phone'}, {type: string}]}";

        // when
        GeneratedPackage generated = generated(contact);

        // then
        assertThat(generated.union("Contact").getMemberClasses()).containsExactly("ContactObject", "ContactString");
        assertThat(namesIn(generated.views("ContactObject"))).containsExactly("id");
        assertThat(generated.union("Contact").getListed()).isEmpty();
    }

    @Test
    public void readsTheTextOfAChoiceInsideAnother() {
        // given
        String contact = "Contact: {" + ID + ", oneOf: [{$ref: '#/components/schemas/Email'}, {type: string}]}";
        String reach = "Reach: {properties: {note: {type: string}}, "
                + "oneOf: [{$ref: '#/components/schemas/Contact'}, {type: integer}]}";

        // when
        GeneratedPackage generated = generated(contact, reach);

        // then
        assertThat(generated.union("Contact").getMemberClasses()).containsExactly("ContactEmail", "ContactString");
        assertThat(generated.union("Reach").getMemberClasses()).containsExactly("ReachContact", "ReachInteger");
        assertThat(generated.union("Reach").getCases()).extracting(DartUnion.Case::getPattern)
                .containsExactlyInAnyOrder("Map()", "String()", "num()");
        assertThat(generated.getDocument().getLeftOut()).isEmpty();
    }

    @Test
    public void readsTheTextOfAChoiceWhoseFieldsComeFromAPart() {
        // given
        String named = "Named: {" + ID + "}";
        String contact = "Contact: {allOf: [{$ref: '#/components/schemas/Named'}], "
                + "oneOf: [{$ref: '#/components/schemas/Email'}, {type: string}]}";
        String reach = "Reach: {oneOf: [{$ref: '#/components/schemas/Contact'}, {type: integer}]}";

        // when
        GeneratedPackage generated = generated(named, contact, reach);

        // then
        assertThat(generated.union("Reach").getCases()).extracting(DartUnion.Case::getPattern)
                .containsExactlyInAnyOrder("Map()", "String()", "num()");
    }
}
