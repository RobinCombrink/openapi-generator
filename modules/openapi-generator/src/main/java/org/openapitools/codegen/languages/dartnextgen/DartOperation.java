package org.openapitools.codegen.languages.dartnextgen;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter(AccessLevel.PACKAGE)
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
    @Setter(AccessLevel.PACKAGE)
    public static final class Outcome {
        private String outcomeName;
        private DartType sharedBody;
        private List<Answer> answers;
    }

    @Getter
    @Setter(AccessLevel.PACKAGE)
    public static final class Method implements Cloneable {
        private String name;
        private List<String> doc;
        private boolean deprecated;
        private String returnType;
        private boolean download;
        private String answerType;
        private List<String> positional;
        private List<String> named;
        private String httpMethod;
        private String path;
        private String server;
        private List<String> query;
        private List<String> headers;
        private List<String> cookies;
        private String accept;
        private String body;
        private boolean answeredInJson;
        private List<Decoder> successes;
        private List<Decoder> failures;
        private List<String> credentials;
        private String scopes;
        private boolean overriding;
        private String example;
        private List<Row> rows;
        private List<Row> answers;
        private String shownPath;
        private String summary;
        private List<String> pageDoc;

        @Override
        public Method clone() {
            try {
                return (Method) super.clone();
            } catch (CloneNotSupportedException e) {
                throw new IllegalStateException(e);
            }
        }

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

    private String id;
    private String key;
    private List<String> tags;
    private List<Method> methods;
    private Outcome failures;
    private List<Outcome> successes;
    private Requirement requirement;
    private String limitsName;
    private List<DartModel.Entry> limits;

    public boolean isLimited() {
        return !limits.isEmpty();
    }
}
