package com.wayly.backend.llm;

import com.fasterxml.jackson.databind.JsonNode;

/** Lớp trừu tượng gọi LLM, để đổi nhà cung cấp (Gemini, OpenRouter...) mà không sửa nơi khác. */
public interface LlmClient {

    /**
     * @param systemPrompt hướng dẫn cố định cho mô hình
     * @param userPrompt   nội dung yêu cầu
     * @param jsonSchema   schema mà phản hồi phải tuân theo
     * @return chuỗi JSON do mô hình trả về
     */
    String complete(String systemPrompt, String userPrompt, JsonNode jsonSchema);
}
