package com.wayly.backend.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class OpenAiCompatibleClientTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void boPhanBocMarkdownQuanhJson() {
        assertEquals("{\"a\":1}", OpenAiCompatibleClient.stripCodeFence("```json\n{\"a\":1}\n```"));
        assertEquals("{\"a\":1}", OpenAiCompatibleClient.stripCodeFence("  {\"a\":1}  "));
        assertEquals("", OpenAiCompatibleClient.stripCodeFence(null));
    }

    @Test
    void boAdditionalPropertiesOMoiCapNhungKhongDoiSchemaGoc() throws Exception {
        JsonNode schema = mapper.readTree("""
                {"type":"object","additionalProperties":false,
                 "properties":{"days":{"type":"array","items":{"type":"object","additionalProperties":false,
                   "properties":{"x":{"type":"string"}}}}}}
                """);

        JsonNode stripped = OpenAiCompatibleClient.withoutAdditionalProperties(schema);

        assertFalse(stripped.toString().contains("additionalProperties"));
        assertTrue(schema.toString().contains("additionalProperties"), "schema gốc phải còn nguyên");
        assertEquals("string", stripped.at("/properties/days/items/properties/x/type").asText());
    }
}
