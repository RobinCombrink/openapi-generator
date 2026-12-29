package org.openapitools.codegen.languages.dartnextgen;

import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@Builder
public final class DartOperation {

    @Getter
    @RequiredArgsConstructor
    public static final class Row {
        private final String name;
        private final String type;
        private final String notes;
    }

    @Getter
    @RequiredArgsConstructor
    public static final class Decoder {
        private final String status;
        private final String source;
    }

    @Getter
    @RequiredArgsConstructor
    public static final class Answer {
        private final String name;
        private final String status;
        private final DartType body;
        private final List<String> doc;
    }

    @Getter
    @Builder
    public static final class Outcome {
        private final String outcomeName;
        private final DartType sharedBody;
        private final List<Answer> answers;
    }

    @Getter
    @Builder(toBuilder = true)
    public static final class Method {
        public static final class MethodBuilder {
        }

        private final String name;
        private final List<String> doc;
        private final boolean deprecated;
        private final String returnType;
        private final boolean download;
        private final String answerType;
        private final List<String> positional;
        private final List<String> named;
        private final String httpMethod;
        private final String path;
        private final String server;
        private final List<String> query;
        private final List<String> headers;
        private final List<String> cookies;
        private final String accept;
        private final String body;
        private final boolean answeredInJson;
        private final List<Decoder> successes;
        private final List<Decoder> failures;
        private final List<String> credentials;
        private final String scopes;
        private final boolean overriding;
        private final String example;
        private final List<Row> rows;
        private final List<Row> answers;
        private final String shownPath;
        private final String summary;
        private final List<String> pageDoc;

        public boolean isAnsweredOtherwise() {
            return !answeredInJson && !download;
        }

        public boolean isExampled() {
            return example != null;
        }

        public boolean isAnswered() {
            return !answerType.equals("void");
        }

        public boolean hasRows() {
            return !rows.isEmpty();
        }

        public boolean hasAnswers() {
            return !answers.isEmpty();
        }

        public String getAnchor() {
            return name.toLowerCase(java.util.Locale.ROOT);
        }

        public String getDocumentation() {
            return pageDoc.isEmpty() ? null : DartSource.undocumented(pageDoc);
        }

        public String getSignature() {
            List<String> shown = new ArrayList<>(positional);
            shown.add("{" + String.join(", ", named) + "}");
            return returnType + " " + name + "(" + String.join(", ", shown) + ")";
        }

        public String getShownMethod() {
            return httpMethod.replace("'", "");
        }

        public String getPositionalList() {
            return positional.isEmpty() ? "" : String.join(", ", positional) + ", ";
        }

        public boolean hasQuery() {
            return !query.isEmpty();
        }

        public boolean hasHeaders() {
            return !headers.isEmpty();
        }

        public boolean hasCookies() {
            return !cookies.isEmpty();
        }

        public boolean hasFailures() {
            return !failures.isEmpty();
        }

        public String getCredentialList() {
            return credentials == null ? "" : String.join(", ", credentials);
        }
    }

    private final String id;
    private final String key;
    private final List<String> tags;
    private final List<Method> methods;
    private final Outcome failures;
    private final List<Outcome> successes;
    private final Requirement requirement;
    private final String limitsName;
    private final List<DartModel.Entry> limits;

    public boolean isLimited() {
        return !limits.isEmpty();
    }
}
