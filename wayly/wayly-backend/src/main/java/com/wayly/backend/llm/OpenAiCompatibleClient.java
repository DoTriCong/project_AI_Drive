package com.wayly.backend.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.wayly.backend.config.LlmProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Gọi LLM qua API dạng Chat Completions. Cả Google AI Studio (endpoint tương thích OpenAI của Gemini)
 * và OpenRouter đều dùng chung định dạng này, chỉ khác địa chỉ, khóa và tên mô hình.
 */
@Component
public class OpenAiCompatibleClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleClient.class);

    private final LlmProperties props;
    private final LlmProperties.Provider cfg;
    private final RestClient http;

    public OpenAiCompatibleClient(LlmProperties props) {
        this.props = props;
        this.cfg = props.active();
        HttpClient jdk = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(props.timeoutSeconds()));
        this.http = RestClient.builder().baseUrl(cfg.baseUrl()).requestFactory(factory).build();
        if (isBlank(cfg.apiKey())) {
            log.warn("Chưa có {}. Ứng dụng vẫn chạy nhưng các yêu cầu tạo lịch trình sẽ báo lỗi.", props.keyEnvName());
        } else {
            log.info("Dùng LLM: {} - mô hình {}", props.displayName(), cfg.model());
        }
    }

    @Override
    public String complete(String systemPrompt, String userPrompt, JsonNode jsonSchema) {
        if (isBlank(cfg.apiKey())) {
            throw new LlmException("Máy chủ chưa được cấu hình khóa API của mô hình AI.", 503);
        }

        // Gemini không nhận "additionalProperties" trong schema; backend vẫn tự kiểm tra kết quả nên bỏ đi cho an toàn.
        JsonNode schema = props.isOpenRouter() ? jsonSchema : withoutAdditionalProperties(jsonSchema);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", cfg.model());
        body.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)));
        body.put("response_format", Map.of(
                "type", "json_schema",
                "json_schema", Map.of("name", "itinerary", "strict", true, "schema", schema)));
        if (props.isOpenRouter()) {
            // Chỉ định tuyến tới nhà cung cấp thật sự hỗ trợ structured outputs.
            body.put("provider", Map.of("require_parameters", true));
        }

        try {
            RestClient.RequestBodySpec req = http.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + cfg.apiKey().trim())
                    .contentType(MediaType.APPLICATION_JSON);
            if (props.isOpenRouter()) {
                req = req.header("X-Title", "Wayly");   // tên ứng dụng hiển thị trên OpenRouter (tùy chọn)
            }
            JsonNode res = req.body(body).retrieve().body(JsonNode.class);

            if (res != null && res.hasNonNull("error")) {   // OpenRouter đôi khi trả lỗi trong body với HTTP 200
                log.warn("{} trả về lỗi trong phản hồi (code {})", props.displayName(), res.path("error").path("code").asText("?"));
                throw new LlmException("Không gọi được mô hình AI lúc này. Hãy thử lại sau.", 502);
            }
            JsonNode message = res == null ? null : res.path("choices").path(0).path("message");
            if (message == null || message.isMissingNode()) {
                throw new LlmException("Mô hình AI trả về phản hồi trống.", 502);
            }
            if (message.hasNonNull("refusal") && !message.path("refusal").asText("").isBlank()) {
                throw new LlmException("Mô hình AI từ chối yêu cầu này. Hãy đổi nội dung và thử lại.", 422);
            }
            String content = stripCodeFence(message.path("content").asText(""));
            if (content.isBlank()) {
                throw new LlmException("Mô hình AI trả về phản hồi trống.", 502);
            }
            return content;
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            log.warn("{} trả về HTTP {}", props.displayName(), status);   // không log body hay key
            if (status == 401 || status == 403) {
                throw new LlmException("Khóa API của mô hình AI không hợp lệ.", 503);
            }
            if (status == 402) {
                throw new LlmException("Tài khoản AI đã hết credit. Hãy nạp thêm hoặc đổi sang mô hình miễn phí.", 503);
            }
            if (status == 429) {
                throw new LlmException("Mô hình AI đang quá tải hoặc đã hết hạn mức. Hãy thử lại sau.", 503);
            }
            if (status == 400 || status == 404) {
                throw new LlmException("Nhà cung cấp AI từ chối yêu cầu. Hãy kiểm tra khóa API và tên mô hình.", 502);
            }
            throw new LlmException("Không gọi được mô hình AI lúc này. Hãy thử lại sau.", 502);
        } catch (ResourceAccessException e) {
            log.warn("Không kết nối được {}: {}", props.displayName(), e.getClass().getSimpleName());
            throw new LlmException("Mô hình AI phản hồi quá lâu hoặc không kết nối được. Hãy thử lại.", 504);
        }
    }

    /** Một số mô hình bọc JSON trong ```json ... ```, bỏ phần bọc đó đi. */
    static String stripCodeFence(String s) {
        String t = s == null ? "" : s.trim();
        if (t.startsWith("```")) {
            int firstLine = t.indexOf('\n');
            int end = t.lastIndexOf("```");
            if (firstLine > 0 && end > firstLine) {
                t = t.substring(firstLine + 1, end).trim();
            }
        }
        return t;
    }

    static JsonNode withoutAdditionalProperties(JsonNode node) {
        JsonNode copy = node.deepCopy();
        strip(copy);
        return copy;
    }

    private static void strip(JsonNode node) {
        if (node instanceof ObjectNode obj) {
            obj.remove("additionalProperties");
            obj.elements().forEachRemaining(OpenAiCompatibleClient::strip);
        } else if (node instanceof ArrayNode arr) {
            arr.forEach(OpenAiCompatibleClient::strip);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
