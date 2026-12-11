package com.talentlink.talentlink.config;

import com.talentlink.talentlink.service.PartnerApiKeyService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filter xác thực REST API bằng header X-API-Key của Đối tác cho /api/** (Task T4E7AC1):
 * - Đọc header "X-API-Key" (hoặc "Authorization: ApiKey <key>").
 * - Đối chiếu qua PartnerApiKeyService (chỉ chấp nhận tài khoản PARTNER đang hoạt động).
 * - Nếu hợp lệ: nạp Authentication với quyền ROLE_PARTNER vào SecurityContext (stateless).
 */
public class PartnerApiKeyAuthFilter extends OncePerRequestFilter {

    private final PartnerApiKeyService partnerApiKeyService;

    public PartnerApiKeyAuthFilter(PartnerApiKeyService partnerApiKeyService) {
        this.partnerApiKeyService = partnerApiKeyService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        if (partnerApiKeyService != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            String apiKey = extractApiKey(request);
            if (apiKey != null && !apiKey.isBlank()) {
                partnerApiKeyService.authenticateByApiKey(apiKey).ifPresent(partner -> {
                    UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                            partner.getEmail(),
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_PARTNER")));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                });
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractApiKey(HttpServletRequest request) {
        String headerKey = request.getHeader(PartnerApiKeyService.API_KEY_HEADER);
        if (headerKey != null && !headerKey.isBlank()) {
            return headerKey.trim();
        }
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.regionMatches(true, 0, "ApiKey ", 0, 7)) {
            return authHeader.substring(7).trim();
        }
        return null;
    }
}
