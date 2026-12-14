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
 * Bootstraps an initial SALON_OWNER user when migrating an existing single-tenant DB
 * or starting with an empty users table so operators can immediately sign in.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultOwnerInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final SalonRepository salonRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.owner-email:admin@salon.rs}")
    private String defaultOwnerEmail;

    @Value("${app.bootstrap.owner-password:admin1234}")
    private String defaultOwnerPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }

        Salon defaultSalon = salonRepository.findFirstByOrderByCreatedAtAsc().orElse(null);
        if (defaultSalon == null) {
            return;
        }

        User owner = new User();
        owner.setSalonId(defaultSalon.getId());
        owner.setEmail(defaultOwnerEmail.trim().toLowerCase(Locale.ROOT));
        owner.setPasswordHash(passwordEncoder.encode(defaultOwnerPassword));
        owner.setFirstName("Admin");
        owner.setLastName("Vlasnik");
        owner.setRole(UserRole.SALON_OWNER);
        owner.setActive(true);
        owner.setEmailVerified(true);
        userRepository.save(owner);

        log.warn("DefaultOwnerInitializer created initial owner '{}' for salon '{}'. Please change the password immediately in production!",
                owner.getEmail(), defaultSalon.getName());
    }
}
