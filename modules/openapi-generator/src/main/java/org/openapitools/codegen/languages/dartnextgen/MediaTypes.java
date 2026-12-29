package org.openapitools.codegen.languages.dartnextgen;

import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

final class MediaTypes {

    private static final Pattern IN_UTF_8 = Pattern.compile("(?i);\\s*charset=\"?utf-8\"?\\s*(;|$)");
    private static final Pattern CHARSET = Pattern.compile("(?i);\\s*charset=(\"[^\"]*\"|[^;]*)");

    enum Format {
        JSON, TEXT, FORM, MULTIPART, BYTES, XML, EVENTS, UNSUPPORTED
    }

    private MediaTypes() {
    }

    static String bare(String mediaType) {
        return mediaType.split(";")[0].trim().toLowerCase(Locale.ROOT);
    }

    static String nameOf(String mediaType) {
        String bare = bare(mediaType);
        String subtype = bare.substring(bare.indexOf('/') + 1);
        if (subtype.equals("x-www-form-urlencoded")) {
            return "form";
        }
        if (subtype.equals("form-data")) {
            return "multipart";
        }
        return subtype.equals("*") ? "any" : subtype.replaceAll("^x-", "").replaceAll("[^A-Za-z0-9]+", "_");
    }

    static boolean isJson(String mediaType) {
        String bare = bare(mediaType);
        return bare.equals("application/json") || bare.endsWith("+json");
    }

    static boolean isUrlEncodedForm(String mediaType) {
        return bare(mediaType).equals("application/x-www-form-urlencoded");
    }

    static boolean isMultipartForm(String mediaType) {
        return bare(mediaType).equals("multipart/form-data");
    }

    static boolean isUpload(String mediaType, Schema<?> schema, Schemas schemas) {
        return isMultipartForm(mediaType) && schema != null && schemas.resolvedKind(schema).hasClass()
                && schemas.properties(schema).values().stream().anyMatch(property -> isFile(property, schemas));
    }

    static Format formatOf(String mediaType, Schema<?> schema, Schemas schemas) {
        String bare = bare(mediaType);
        if (isJson(bare)) {
            return Format.JSON;
        }
        if (isUrlEncodedForm(bare)) {
            return Format.FORM;
        }
        if (isMultipartForm(bare)) {
            return Format.MULTIPART;
        }
        if (bare.startsWith("multipart/")) {
            return Format.UNSUPPORTED;
        }
        if (bare.equals("application/xml") || bare.equals("text/xml") || bare.endsWith("+xml")) {
            return Format.XML;
        }
        if (bare.equals("text/event-stream") || bare.matches("application/(x-)?(ndjson|jsonl|json-lines|json-seq|stream\\+json)")) {
            return Format.EVENTS;
        }
        if (schema != null && isBinary(schemas.resolved(schema))) {
            return Format.BYTES;
        }
        if (bare.startsWith("text/")) {
            return Format.TEXT;
        }
        return formatOfAnyOther(bare, schema, schemas);
    }

    private static Format formatOfAnyOther(String bare, Schema<?> schema, Schemas schemas) {
        if (schema == null || Schemas.saysNothing(schemas.resolved(schema))) {
            return Format.BYTES;
        }
        Schemas.Kind kind = schemas.resolvedKind(schema);
        if (kind == Schemas.Kind.STRING || kind == Schemas.Kind.ENUM) {
            return bare.startsWith("image/") || bare.startsWith("audio/") || bare.startsWith("video/")
                    || bare.equals("application/octet-stream") || bare.equals("application/pdf")
                    ? Format.BYTES
                    : Format.TEXT;
        }
        return bare.equals("*/*") ? Format.JSON : Format.UNSUPPORTED;
    }

    static boolean isBinary(Schema<?> schema) {
        if ("binary".equals(schema.getFormat())) {
            return true;
        }
        String media = schema.getContentMediaType();
        return media != null && schema.getContentEncoding() == null
                && !isJson(media) && !media.startsWith("text/") && !media.endsWith("xml");
    }

    static boolean isWithoutClass(String mediaType, Schema<?> schema, Schemas schemas) {
        return bare(mediaType).startsWith("text/") && schema != null
                && new Selection(schemas, schema).jsonTypes(schema).stream().anyMatch(type -> type.equals("object") || type.equals("array"));
    }

    static RawPart unwritten(String location, RawPart.Form form, String mediaType, Format format) {
        switch (format) {
            case XML:
                return new RawPart(location, form, RawPart.Reason.CLASSES_NOT_WRITTEN_AS_XML);
            case TEXT:
                return new RawPart(location, form, RawPart.Reason.CLASSES_NOT_WRITTEN_AS_TEXT, List.of(bare(mediaType)));
            default:
                return new RawPart(location, form, RawPart.Reason.MEDIA_TYPE_NOT_WRITTEN, List.of(mediaType));
        }
    }

    static boolean isFile(Schema<?> property, Schemas schemas) {
        Schema<?> resolved = schemas.resolved(property);
        boolean isList = resolved.getItems() != null && isBinary(schemas.resolved(resolved.getItems()));
        return isBinary(resolved) || isList;
    }

    static String inUtf8(String mediaType) {
        boolean isLabelled = IN_UTF_8.matcher(mediaType).find();
        return isLabelled ? mediaType : CHARSET.matcher(mediaType).replaceAll("") + "; charset=utf-8";
    }

    static boolean isOne(String mediaTypes) {
        return mediaTypes != null && !mediaTypes.contains(",") && !isRange(mediaTypes);
    }

    static boolean isRange(String mediaType) {
        return mediaType.contains("*");
    }

    static Map.Entry<String, MediaType> preferred(Content content) {
        return content.entrySet().stream()
                .filter(entry -> bare(entry.getKey()).equals("application/json"))
                .findFirst()
                .orElseGet(() -> content.entrySet().stream()
                        .filter(entry -> isJson(entry.getKey()))
                        .findFirst()
                        .orElseGet(() -> content.entrySet().iterator().next()));
    }
}
