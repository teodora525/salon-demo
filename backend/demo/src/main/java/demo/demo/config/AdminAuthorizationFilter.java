package demo.demo.config;

import demo.demo.repository.SalonConfigurationRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Intercepts requests to /api/admin/** and validates the X-Admin-PIN header.
 *
 * The raw PIN from the header is compared (BCrypt) against the adminPinHash
 * stored in the SalonConfiguration table. If the hash does not match
 * or the header is missing, the request is rejected with 401.
 *
 * Per spec: admin PIN is stored as a BCrypt hash in the database,
 * allowing it to be changed without a redeployment.
 */
@Component
@RequiredArgsConstructor
public class AdminAuthorizationFilter extends OncePerRequestFilter {

    private static final String ADMIN_PIN_HEADER = "X-Admin-PIN";
    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();

    @Lazy
    private final SalonConfigurationRepository salonConfigurationRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String pin = request.getHeader(ADMIN_PIN_HEADER);

        if (pin == null || pin.isBlank()) {
            reject(response, "Missing " + ADMIN_PIN_HEADER + " header");
            return;
        }

        String storedHash = salonConfigurationRepository.findFirstBy()
                .map(config -> config.getAdminPinHash())
                .orElse(null);

        if (storedHash == null || storedHash.isBlank()) {
            reject(response, "Admin PIN is not configured on the server");
            return;
        }

        if (!BCRYPT.matches(pin, storedHash)) {
            reject(response, "Invalid admin PIN");
            return;
        }

        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/admin");
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"" + message + "\"}");
    }
}
