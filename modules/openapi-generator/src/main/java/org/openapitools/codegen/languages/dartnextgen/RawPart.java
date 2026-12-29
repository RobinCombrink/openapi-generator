package org.openapitools.codegen.languages.dartnextgen;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Locale;

@Getter
@EqualsAndHashCode
@RequiredArgsConstructor
public final class RawPart {

    @RequiredArgsConstructor
    public enum Form {
        JSON_AS_IT_STANDS("the JSON as it stands"),
        STRING_SENT_AS_GIVEN("a `String` sent as given"),
        UPLOAD_FILE_SENT_AS_GIVEN("an `UploadFile` sent as given"),
        TEXT_AS_IT_ARRIVES("the text as it arrives"),
        XML_AS_TEXT("the XML as text"),
        BYTES_AS_THEY_ARRIVE("the bytes as they arrive"),
        LEFT_TO_THE_HTTP_CLIENT("left to the HTTP client");

        private final String text;
    }

    @RequiredArgsConstructor
    public enum Reason {
        DYNAMIC_REFERENCE("`$dynamicRef` is not supported"),
        MISSING_SCHEMA("the document lacks `%s`"),
        UNKNOWN_TYPE("the document gives a type that does not exist"),
        UNCOMBINABLE_ALL_OF("its `allOf` combines schemas no Dart class can"),
        UNDEFINED_STYLE("the specification does not define the style `%s` in the %s"),
        UNDEFINED_DELIMITED_STYLE("the specification does not define `%s` for it"),
        DEEP_OBJECT_OF_A_SINGLE_VALUE("the specification does not define `deepObject` for a single value"),
        NESTED_VALUE("the specification does not define how a list or an object inside another is written here"),
        MEDIA_TYPE_IN_A_PARAMETER("`%s` is not written in a parameter"),
        CLASSES_NOT_WRITTEN_AS_XML("classes are not written as XML"),
        CLASSES_NOT_WRITTEN_AS_TEXT("classes are not written as `%s`"),
        MEDIA_TYPE_NOT_WRITTEN("`%s` is not written"),
        CLASSES_NOT_READ_FROM_XML("classes are not read from XML"),
        CLASSES_NOT_READ_FROM_TEXT("classes are not read from `%s`"),
        UNDESCRIBED_EVENTS("the document cannot say what each item of `%s` is"),
        MEDIA_TYPE_NOT_READ("`%s` is not read"),
        NO_SECURITY_SCHEME_KIND("the document gives it no kind the specification defines");

        private final String text;
    }

    private final String location;
    private final Form form;
    private final Reason reason;
    private final List<String> details;

    RawPart(String location, Form form, Reason reason) {
        this(location, form, reason, List.of());
    }

    private String because() {
        return String.format(Locale.ROOT, reason.text, details.toArray());
    }

    String noteAbout(String subject) {
        return subject + " is " + form.text + ", since " + because() + ".";
    }

    public String getNote() {
        return noteAbout("This");
    }

    public String getWarning() {
        return location + " is " + form.text + ": " + because();
    }
}
