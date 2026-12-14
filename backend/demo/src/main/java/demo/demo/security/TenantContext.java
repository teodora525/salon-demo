package demo.demo.security;

import java.util.UUID;

/**
 * Holds the active tenant (salon) UUID for the current request thread.
 * Populated by JwtAuthenticationFilter and ALWAYS cleared in its finally block.
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT_SALON = new ThreadLocal<>();

    private TenantContext() {}

    public static void setCurrentSalonId(UUID salonId) {
        if (salonId == null) {
            CURRENT_SALON.remove();
        } else {
            CURRENT_SALON.set(salonId);
        }
    }

    public static UUID getCurrentSalonId() {
        return CURRENT_SALON.get();
    }

    public static UUID requireCurrentSalonId() {
        UUID salonId = CURRENT_SALON.get();
        if (salonId == null) {
            throw new IllegalStateException("Tenant context is not set (missing salonId)");
        }
        return salonId;
    }

    public static void clear() {
        CURRENT_SALON.remove();
    }
}
