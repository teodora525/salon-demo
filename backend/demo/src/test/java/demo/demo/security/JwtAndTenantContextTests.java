package demo.demo.security;

import demo.demo.domain.User;
import demo.demo.domain.enums.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtAndTenantContextTests {

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void jwtServiceGeneratesAndParsesTenantClaims() {
        JwtService jwtService = new JwtService("test-secret-key-at-least-32-characters-long-123456", 3600000L, 30L);

        UUID userId = UUID.randomUUID();
        UUID salonId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setSalonId(salonId);
        user.setEmail("owner@salon-a.rs");
        user.setRole(UserRole.SALON_OWNER);

        String token = jwtService.generateAccessToken(user);
        assertThat(jwtService.isValid(token)).isTrue();

        UserPrincipal principal = jwtService.parseAccessToken(token);
        assertThat(principal.getId()).isEqualTo(userId);
        assertThat(principal.getSalonId()).isEqualTo(salonId);
        assertThat(principal.getEmail()).isEqualTo("owner@salon-a.rs");
        assertThat(principal.getRole()).isEqualTo(UserRole.SALON_OWNER);
        assertThat(principal.getAuthorities())
                .extracting(a -> a.getAuthority())
                .containsExactly("ROLE_SALON_OWNER");
    }

    @Test
    void tenantContextRequiresSalonIdAndClearsCleanly() {
        assertThatThrownBy(TenantContext::requireCurrentSalonId)
                .isInstanceOf(IllegalStateException.class);

        UUID salonId = UUID.randomUUID();
        TenantContext.setCurrentSalonId(salonId);
        assertThat(TenantContext.requireCurrentSalonId()).isEqualTo(salonId);

        TenantContext.clear();
        assertThat(TenantContext.getCurrentSalonId()).isNull();
    }
}
