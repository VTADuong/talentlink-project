package com.talentlink.talentlink.controller;

import com.talentlink.talentlink.service.PartnerApiKeyService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller cung cấp đặc tả OpenAPI 3.0.3 (/v3/api-docs) và giao diện Swagger UI tương tác
 * (/swagger-ui.html, /swagger-ui/index.html) cho REST API Đối tác (Task T4E7AC1).
 */
@RestController
public class SwaggerApiDocController {

    @GetMapping(value = "/v3/api-docs", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> openApiSpecification() {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("openapi", "3.0.3");
        spec.put("info", Map.of(
                "title", "TalentLink Partner REST API",
                "version", "1.0.0",
                "description", "REST API tra cứu ứng viên Công khai cho Đối tác tuyển dụng TalentLink. "
                        + "Xác thực bằng header `" + PartnerApiKeyService.API_KEY_HEADER
                        + "` lấy từ trang Thông tin công ty (/partner/company). "
                        + "API Key mẫu demo: `" + PartnerApiKeyService.DEMO_PARTNER_API_KEY + "`."
        ));

        spec.put("servers", List.of(Map.of(
                "url", "/",
                "description", "TalentLink Server hiện tại"
        )));

        // Security Scheme: ApiKeyAuth qua header X-API-Key
        spec.put("components", Map.of(
                "securitySchemes", Map.of(
                        "ApiKeyAuth", Map.of(
                                "type", "apiKey",
                                "in", "header",
                                "name", PartnerApiKeyService.API_KEY_HEADER,
                                "description", "API Key riêng của Đối tác (ví dụ demo: "
                                        + PartnerApiKeyService.DEMO_PARTNER_API_KEY + ")"
                        )
                ),
                "schemas", buildSchemas()
        ));

        // Endpoint GET /api/candidates
        Map<String, Object> getCandidates = new LinkedHashMap<>();
        getCandidates.put("tags", List.of("Partner Candidates API"));
        getCandidates.put("summary", "Tra cứu & lọc danh sách ứng viên Công khai (phân trang)");
        getCandidates.put("description", "Hỗ trợ đầy đủ bộ lọc giống trang /partner/candidates: từ khóa (họ tên / vị trí), "
                + "nơi làm việc, nhiều kỹ năng kèm mức thành thạo tối thiểu (1–5), sắp xếp và phân trang. "
                + "Chỉ trả về hồ sơ Công khai và tuyệt đối ẩn Email/Số điện thoại.");
        getCandidates.put("operationId", "searchPublicCandidates");
        getCandidates.put("security", List.of(Map.of("ApiKeyAuth", List.of())));
        getCandidates.put("parameters", buildSearchParameters());
        getCandidates.put("responses", buildResponses());

        spec.put("paths", Map.of(
                "/api/candidates", Map.of("get", getCandidates)
        ));
        return spec;
    }

    @GetMapping(value = {"/swagger-ui.html", "/swagger-ui/index.html"}, produces = MediaType.TEXT_HTML_VALUE)
    public String swaggerUiPage() {
        return """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Swagger UI — TalentLink Partner REST API</title>
                    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/swagger-ui-dist@5/swagger-ui.css"/>
                    <style>
                        body { margin: 0; background: #f8fafc; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }
                        .tl-banner { background: #0f172a; color: #f8fafc; padding: 12px 24px; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 10px; font-size: 13px; }
                        .tl-banner code { background: #1e293b; color: #38bdf8; padding: 3px 8px; border-radius: 6px; }
                        .tl-banner a { color: #fbbf24; text-decoration: none; font-weight: 600; }
                    </style>
                </head>
                <body>
                    <div class="tl-banner">
                        <div>
                            <strong>TalentLink Partner REST API (OpenAPI 3.0.3)</strong> —
                            Bấm <strong>Authorize</strong> và nhập <code>X-API-Key</code> (Demo: <code>tlk_partner_demo_2026_secret_key</code>)
                        </div>
                        <div>
                            <a href="/v3/api-docs" target="_blank">OpenAPI JSON (/v3/api-docs)</a> &nbsp;|&nbsp;
                            <a href="/partner/company">Quản lý API Key</a> &nbsp;|&nbsp;
                            <a href="/">Về TalentLink</a>
                        </div>
                    </div>
                    <div id="swagger-ui"></div>
                    <script src="https://cdn.jsdelivr.net/npm/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
                    <script>
                        window.onload = function () {
                            window.ui = SwaggerUIBundle({
                                url: '/v3/api-docs',
                                dom_id: '#swagger-ui',
                                deepLinking: true,
                                persistAuthorization: true,
                                presets: [SwaggerUIBundle.presets.apis]
                            });
                        };
                    </script>
                </body>
                </html>
                """;
    }

    private List<Map<String, Object>> buildSearchParameters() {
        return List.of(
                queryParam("keyword", "string", "", "Từ khóa tìm kiếm theo họ tên hoặc vị trí mong muốn"),
                queryParam("location", "string", "", "Nơi làm việc mong muốn (vd: Hà Nội, TP. Hồ Chí Minh, Đà Nẵng)"),
                Map.of(
                        "name", "skillIds",
                        "in", "query",
                        "required", false,
                        "description", "Danh sách ID kỹ năng yêu cầu (truyền lặp nhiều lần, vd: skillIds=1&skillIds=3)",
                        "schema", Map.of("type", "array", "items", Map.of("type", "integer", "format", "int64"))
                ),
                Map.of(
                        "name", "minLevel",
                        "in", "query",
                        "required", false,
                        "description", "Mức độ thành thạo tối thiểu (1 đến 5) áp dụng cho các kỹ năng đã chọn",
                        "schema", Map.of("type", "integer", "minimum", 1, "maximum", 5, "default", 1)
                ),
                Map.of(
                        "name", "sortBy",
                        "in", "query",
                        "required", false,
                        "description", "Tiêu chí sắp xếp: updated (mới cập nhật) hoặc completeness (hoàn thiện cao nhất)",
                        "schema", Map.of("type", "string", "enum", List.of("updated", "completeness"), "default", "updated")
                ),
                Map.of(
                        "name", "page",
                        "in", "query",
                        "required", false,
                        "description", "Số trang (bắt đầu từ 0)",
                        "schema", Map.of("type", "integer", "minimum", 0, "default", 0)
                ),
                Map.of(
                        "name", "size",
                        "in", "query",
                        "required", false,
                        "description", "Số lượng ứng viên mỗi trang (1 đến 24)",
                        "schema", Map.of("type", "integer", "minimum", 1, "maximum", 24, "default", 6)
                )
        );
    }

    private Map<String, Object> queryParam(String name, String type, String defaultVal, String description) {
        return Map.of(
                "name", name,
                "in", "query",
                "required", false,
                "description", description,
                "schema", Map.of("type", type, "default", defaultVal)
        );
    }

    private Map<String, Object> buildResponses() {
        return Map.of(
                "200", Map.of(
                        "description", "Danh sách ứng viên Công khai có phân trang (JSON)",
                        "content", Map.of(
                                MediaType.APPLICATION_JSON_VALUE, Map.of(
                                        "schema", Map.of("$ref", "#/components/schemas/CandidateApiPageResponse")
                                )
                        )
                ),
                "401", Map.of(
                        "description", "Thiếu hoặc sai header X-API-Key của Đối tác",
                        "content", Map.of(
                                MediaType.APPLICATION_JSON_VALUE, Map.of(
                                        "schema", Map.of("$ref", "#/components/schemas/ApiErrorResponse")
                                )
                        )
                ),
                "403", Map.of(
                        "description", "Không có quyền truy cập REST API Đối tác",
                        "content", Map.of(
                                MediaType.APPLICATION_JSON_VALUE, Map.of(
                                        "schema", Map.of("$ref", "#/components/schemas/ApiErrorResponse")
                                )
                        )
                )
        );
    }

    private Map<String, Object> buildSchemas() {
        Map<String, Object> skillSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "skillId", Map.of("type", "integer", "format", "int64"),
                        "name", Map.of("type", "string", "example", "Java"),
                        "category", Map.of("type", "string", "example", "Ngôn ngữ"),
                        "proficiencyLevel", Map.of("type", "integer", "example", 4),
                        "levelTitle", Map.of("type", "string", "example", "Thành thạo")
                )
        );

        Map<String, Object> candidateProps = new LinkedHashMap<>();
        candidateProps.put("profileId", Map.of("type", "integer", "format", "int64", "example", 1));
        candidateProps.put("fullName", Map.of("type", "string", "example", "Nguyễn Văn An"));
        candidateProps.put("avatarUrl", Map.of("type", "string", "nullable", true));
        candidateProps.put("headline", Map.of("type", "string", "example", "Java Backend Intern"));
        candidateProps.put("location", Map.of("type", "string", "example", "Hà Nội"));
        candidateProps.put("shortBio", Map.of("type", "string"));
        candidateProps.put("completenessScore", Map.of("type", "integer", "example", 85));
        candidateProps.put("updatedAt", Map.of("type", "string", "format", "date-time"));
        candidateProps.put("skills", Map.of("type", "array", "items", Map.of("$ref", "#/components/schemas/SkillBadge")));

        Map<String, Object> candidateSchema = Map.of(
                "type", "object",
                "description", "Thông tin công khai của ứng viên (không bao gồm Email và Số điện thoại)",
                "properties", candidateProps
        );

        Map<String, Object> pageProps = new LinkedHashMap<>();
        pageProps.put("content", Map.of("type", "array", "items", Map.of("$ref", "#/components/schemas/CandidateApiItem")));
        pageProps.put("page", Map.of("type", "integer", "example", 0));
        pageProps.put("size", Map.of("type", "integer", "example", 6));
        pageProps.put("totalElements", Map.of("type", "integer", "format", "int64", "example", 12));
        pageProps.put("totalPages", Map.of("type", "integer", "example", 2));
        pageProps.put("first", Map.of("type", "boolean", "example", true));
        pageProps.put("last", Map.of("type", "boolean", "example", false));
        pageProps.put("appliedFilters", Map.of("type", "object"));

        Map<String, Object> errorSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "status", Map.of("type", "integer", "example", 401),
                        "error", Map.of("type", "string", "example", "Unauthorized"),
                        "message", Map.of("type", "string", "example", "Thiếu hoặc sai header X-API-Key của Đối tác.")
                )
        );

        return Map.of(
                "SkillBadge", skillSchema,
                "CandidateApiItem", candidateSchema,
                "CandidateApiPageResponse", Map.of("type", "object", "properties", pageProps),
                "ApiErrorResponse", errorSchema
        );
    }
}
