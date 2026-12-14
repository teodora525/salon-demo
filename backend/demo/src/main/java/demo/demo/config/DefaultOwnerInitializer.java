package demo.demo.config;

import demo.demo.domain.Salon;
import demo.demo.domain.User;
import demo.demo.domain.enums.UserRole;
import demo.demo.repository.SalonRepository;
import demo.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Ensures the platform SUPER_ADMIN account exists and bootstraps an initial
 * SALON_OWNER for a migrated single-tenant database when needed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultOwnerInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final SalonRepository salonRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.superadmin-email:superadmin@salon.rs}")
    private String superAdminEmail;

    @Value("${app.bootstrap.superadmin-password:super1234}")
    private String superAdminPassword;

    @Value("${app.bootstrap.owner-email:admin@salon.rs}")
    private String defaultOwnerEmail;

    @Value("${app.bootstrap.owner-password:admin1234}")
    private String defaultOwnerPassword;

    @Override
    public void run(ApplicationArguments args) {
        String normalizedSuperEmail = superAdminEmail.trim().toLowerCase(Locale.ROOT);
        if (!userRepository.existsByEmailIgnoreCase(normalizedSuperEmail)) {
            User superAdmin = new User();
            superAdmin.setSalonId(null);
            superAdmin.setEmail(normalizedSuperEmail);
            superAdmin.setPasswordHash(passwordEncoder.encode(superAdminPassword));
            superAdmin.setFirstName("Platform");
            superAdmin.setLastName("Admin");
            superAdmin.setRole(UserRole.SUPER_ADMIN);
            superAdmin.setActive(true);
            superAdmin.setEmailVerified(true);
            userRepository.save(superAdmin);
            log.warn("DefaultOwnerInitializer created SUPER_ADMIN '{}'. Please change the password immediately in production!",
                    superAdmin.getEmail());
        }

        String normalizedOwnerEmail = defaultOwnerEmail.trim().toLowerCase(Locale.ROOT);
        Salon defaultSalon = salonRepository.findFirstByOrderByCreatedAtAsc().orElse(null);
        if (defaultSalon != null
                && userRepository.findBySalonIdOrderByCreatedAtAsc(defaultSalon.getId()).isEmpty()
                && !userRepository.existsByEmailIgnoreCase(normalizedOwnerEmail)) {
            User owner = new User();
            owner.setSalonId(defaultSalon.getId());
            owner.setEmail(normalizedOwnerEmail);
            owner.setPasswordHash(passwordEncoder.encode(defaultOwnerPassword));
            owner.setFirstName("Admin");
            owner.setLastName("Vlasnik");
            owner.setRole(UserRole.SALON_OWNER);
            owner.setActive(true);
            owner.setEmailVerified(true);
            userRepository.save(owner);
            log.warn("DefaultOwnerInitializer created initial owner '{}' for salon '{}'.",
                    owner.getEmail(), defaultSalon.getName());
        }
    }
}
