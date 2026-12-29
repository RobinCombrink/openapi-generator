package org.openapitools.codegen.languages.dartnextgen;

import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.stream.Collectors;

public final class ReservedNames {

    private static final Set<String> KEYWORDS_THAT_NAME_A_MEMBER_TOO = Set.of(
            "augment", "Function", "inout", "native", "out", "patch", "source");

    private static final Set<String> KEYWORDS = keywords();

    private static final Set<String> CLASSES = Set.of(
            "Object", "String", "bool", "int", "num", "double", "List", "Set", "Map", "MapEntry", "Iterable", "DateTime",
            "Uri", "Future", "FutureOr", "Stream", "Function", "Record", "Null", "Never", "Enum", "Type", "Uint8List",
            "Deprecated", "FormatException", "ArgumentError", "StateError", "BigInt", "RegExp",
            "Absent", "Present", "Optional", "ApiCall", "ApiClient", "ApiCredential", "ApiDownload", "ApiException",
            "ApiExceptionWithBody", "ApiHeaders", "ApiRequest", "ApiResponse", "ApiSignature", "AnswerDecoder", "BodyPart",
            "CredentialPlaces", "Decoder", "DocumentedApiException", "FieldWriter", "FileBody", "FilePart", "FormBody",
            "ItemLimits", "JsonBody", "JsonMismatch", "JsonReader", "LimitProblem", "MultipartBody", "NotAMultiple",
            "NotGreaterThan", "NotLessThan", "NumberLimits", "ParameterStyle", "PropertyLimits", "RawResponse", "ReceivedAnswer", "ReceivedBody", "RequestBody", "Server",
            "SendRequest", "TextBody", "TextLimits", "TextPart", "TooFew", "TooLarge", "TooLong", "TooMany", "TooShort",
            "TooSmall", "TupleReader", "UndecodableBodyException", "UndocumentedStatusException", "UnsignedRequest",
            "UploadFile", "WrongPattern");

    private static final Set<String> FUNCTIONS = Set.of(
            "attempt", "bytesBody", "cookieParameter", "decodeBool", "decodeBytes", "decodeDate", "decodeDateTime",
            "decodeDouble", "decodeInt", "decodeJson", "decodeNum", "decodeString", "decodeText", "decodeUploadFile",
            "deepEquality", "encodeDate", "encodeDateTime", "encodingOf", "formField", "formFields", "formParts", "headerParameter",
            "headersOf", "jsonBody", "jsonText", "keyedMapOf", "listOf", "mapOf", "mergeViews", "noBody", "nullable",
            "onlyMatch", "partsOf", "pathParameter", "queryParameter", "rawResponseOf", "receivedBody", "setOf", "statusCodeOf", "textBody", "textOf",
            "tupleOf", "withoutTrailingNulls", "unexpected", "unlisted", "base64", "bool", "double", "int", "num");

    private static final Set<String> MEMBERS = Set.of(
            "copyWith", "fromJson", "hashCode", "noSuchMethod", "runtimeType", "toJson", "toRequest", "toString");

    private static final Set<String> ENUM_MEMBERS = Set.of(
            "fromJson", "hashCode", "index", "noSuchMethod", "runtimeType", "toJson", "toString", "value", "values");

    private static final Set<String> MAP_MEMBERS = Set.of(
            "addAll", "addEntries", "cast", "clear", "containsKey", "containsValue", "entries", "forEach", "hashCode",
            "isEmpty", "isNotEmpty", "keys", "length", "map", "noSuchMethod", "of", "putIfAbsent", "remove", "removeWhere",
            "runtimeType", "toString", "update", "updateAll", "values");

    private static final Set<String> PARAMETERS = Set.of("abortTrigger", "answer", "hashCode", "sent");

    private ReservedNames() {
    }

    private static Set<String> keywords() {
        try {
            return IOUtils.resourceToString("/dart/dart-keywords.txt", StandardCharsets.UTF_8).lines()
                    .map(String::strip)
                    .filter(keyword -> !keyword.isEmpty() && !KEYWORDS_THAT_NAME_A_MEMBER_TOO.contains(keyword))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public static boolean isClass(String name) {
        return CLASSES.contains(name);
    }

    public static boolean isMember(String name) {
        return KEYWORDS.contains(name) || FUNCTIONS.contains(name) || MEMBERS.contains(name);
    }

    public static boolean isParameter(String name) {
        return KEYWORDS.contains(name) || FUNCTIONS.contains(name) || PARAMETERS.contains(name);
    }

    public static boolean isEnumValue(String name) {
        return KEYWORDS.contains(name) || FUNCTIONS.contains(name) || ENUM_MEMBERS.contains(name);
    }

    public static boolean isHeader(String name) {
        return KEYWORDS.contains(name) || MAP_MEMBERS.contains(name);
    }
}
