package com.wayly.backend.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Đọc file .env khi chạy ở máy. Kết quả được nạp làm giá trị mặc định của Spring nên biến môi trường
 * thật của hệ điều hành (và của Render) luôn được ưu tiên hơn.
 * Không ghi giá trị nào ra log.
 */
public final class DotEnv {

    /** Tìm theo thứ tự, tính từ thư mục đang chạy. Chỉ dùng file đầu tiên tìm thấy. */
    static final List<String> CANDIDATES = List.of(".env", "wayly-backend/.env", "wayly/wayly-backend/.env");

    /** Chữ mẫu trong DB_URL: còn chữ này nghĩa là chưa tạo cơ sở dữ liệu trên Neon. */
    static final String DB_PLACEHOLDER = "HOST_CUA_NEON";

    private DotEnv() {
    }

    public static Map<String, Object> load(Path workingDir) {
        for (String candidate : CANDIDATES) {
            Path file = workingDir.resolve(candidate);
            if (Files.isRegularFile(file)) {
                try {
                    Map<String, Object> values = parse(Files.readAllLines(file, StandardCharsets.UTF_8));
                    System.out.println("[Wayly] Đã đọc " + file.toAbsolutePath());
                    return values;
                } catch (IOException e) {
                    throw new IllegalStateException("Không đọc được " + file.toAbsolutePath()
                            + " (hãy lưu file ở dạng UTF-8)", e);
                }
            }
        }
        System.out.println("[Wayly] Không thấy file .env, chỉ dùng biến môi trường của hệ điều hành.");
        return new LinkedHashMap<>();
    }

    static Map<String, Object> parse(List<String> lines) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String raw : lines) {
            String line = raw.replace("\uFEFF", "").strip();   // Notepad có thể thêm BOM ở đầu file
            int eq = line.indexOf('=');
            if (line.startsWith("#") || eq <= 0) {
                continue;
            }
            String value = unquote(line.substring(eq + 1).strip());
            if (!value.isEmpty()) {   // để trống thì dùng giá trị mặc định trong application.properties
                values.put(line.substring(0, eq).strip(), value);
            }
        }
        if (String.valueOf(values.get("DB_URL")).contains(DB_PLACEHOLDER)) {
            values.keySet().removeAll(List.of("DB_URL", "DB_USER", "DB_PASSWORD"));
            System.out.println("[Wayly] DB_URL vẫn là giá trị mẫu: bỏ qua DB_*, dùng cơ sở dữ liệu H2 ở ./data.");
        }
        return values;
    }

    private static String unquote(String v) {
        if (v.length() >= 2 && (v.startsWith("\"") && v.endsWith("\"") || v.startsWith("'") && v.endsWith("'"))) {
            return v.substring(1, v.length() - 1);
        }
        return v;
    }
}
