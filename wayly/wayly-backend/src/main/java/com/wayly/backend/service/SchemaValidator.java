package com.wayly.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Optional;

/**
 * Kiểm tra JSON theo itinerary-schema.json (F03). Chỉ hỗ trợ các từ khoá mà schema đang dùng:
 * type (object, array, string, integer), required, properties, items.
 * Trường thừa được bỏ qua vì không ảnh hưởng tới hiển thị.
 * Thông báo lỗi chỉ chứa đường dẫn trường, không chứa nội dung, nên được phép ghi log.
 */
final class SchemaValidator {

    private SchemaValidator() {
    }

    static Optional<String> firstError(JsonNode node, JsonNode schema) {
        return Optional.ofNullable(check(node, schema, "gốc"));
    }

    private static String check(JsonNode node, JsonNode schema, String path) {
        String type = schema.path("type").asText();
        boolean typeOk = switch (type) {
            case "object" -> node.isObject();
            case "array" -> node.isArray();
            case "string" -> node.isTextual();
            case "integer" -> node.isNumber() && node.canConvertToExactIntegral() && node.canConvertToLong();
            default -> throw new IllegalStateException("Schema dùng kiểu chưa hỗ trợ: " + type);
        };
        if (!typeOk) {
            return path + " phải có kiểu " + type;
        }
        for (JsonNode required : schema.path("required")) {
            if (!node.hasNonNull(required.asText())) {
                return path + " thiếu trường " + required.asText();
            }
        }
        var properties = schema.path("properties").fields();
        while (properties.hasNext()) {
            var p = properties.next();
            if (node.has(p.getKey())) {
                String error = check(node.get(p.getKey()), p.getValue(), path + "." + p.getKey());
                if (error != null) {
                    return error;
                }
            }
        }
        if (node.isArray() && schema.has("items")) {
            for (int i = 0; i < node.size(); i++) {
                String error = check(node.get(i), schema.get("items"), path + "[" + i + "]");
                if (error != null) {
                    return error;
                }
            }
        }
        return null;
    }
}
