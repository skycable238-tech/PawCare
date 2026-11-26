package com.pawcare.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * State-changing requests must carry a custom header. Another website cannot add it
 * without a CORS permission, and this API grants none.
 */
public class CsrfHeaderFilter extends OncePerRequestFilter {

    private static final Set<String> SAFE = Set.of("GET", "HEAD", "OPTIONS");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if (!SAFE.contains(request.getMethod())
                && !"PawCare".equals(request.getHeader("X-Requested-With"))) {
            JsonErrors.write(response, 403, "Request blocked.");
            return;
        }
        chain.doFilter(request, response);
    }
}
