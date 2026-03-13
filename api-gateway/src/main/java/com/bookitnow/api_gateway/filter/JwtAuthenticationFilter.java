package com.bookitnow.api_gateway.filter;

import com.bookitnow.api_gateway.config.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/users/register",
            "/api/users/login"
    );

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        if (!requiresAuthentication(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            writeUnauthorized(response, "Missing or invalid Authorization header");
            return;
        }

        String token = authorization.substring(7);
        try {
            Claims claims = jwtService.parseToken(token);
            MutableHeaderHttpServletRequest wrappedRequest = new MutableHeaderHttpServletRequest(request);
            wrappedRequest.putHeader("X-Authenticated-User-Id", claims.getSubject());
            wrappedRequest.putHeader("X-Authenticated-User-Email", String.valueOf(claims.get("email")));
            filterChain.doFilter(wrappedRequest, response);
        } catch (JwtException exception) {
            writeUnauthorized(response, "Invalid or expired token");
        }
    }

    private boolean requiresAuthentication(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (PUBLIC_PATHS.contains(path)) {
            return false;
        }

        return path.startsWith("/api/bookings")
                || path.startsWith("/api/payments")
                || path.startsWith("/api/notifications")
                || path.startsWith("/api/users");
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(String.format(
                "{\"timestamp\":\"%s\",\"status\":401,\"error\":\"Unauthorized\",\"message\":\"%s\",\"path\":\"\"}",
                OffsetDateTime.now(),
                message));
    }
}
