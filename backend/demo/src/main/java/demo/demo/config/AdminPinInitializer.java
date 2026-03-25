package demo.demo.config;

import demo.demo.repository.SalonConfigurationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * On every startup, reads ADMIN_PIN from the .env file next to the jar/project,
 * BCrypt-hashes it, and writes the hash into the salon_configuration row.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminPinInitializer implements ApplicationRunner {

    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();
    private static final String DEFAULT_PIN = "1234";

    private final SalonConfigurationRepository repo;

    @Override
    public void run(ApplicationArguments args) {
        String pin = resolvePin();
        log.info("AdminPinInitializer: using ADMIN_PIN of length {}.", pin.length());

        repo.findFirstBy().ifPresentOrElse(config -> {
            config.setAdminPinHash(BCRYPT.encode(pin));
            repo.save(config);
            log.info("Admin PIN hash updated in DB from .env ADMIN_PIN.");
        }, () -> log.warn("No salon_configuration row found — admin PIN not updated."));
    }

    private String resolvePin() {
        // 1. Try OS / JVM environment variable (works in production / Docker)
        String fromEnv = System.getenv("ADMIN_PIN");
        if (fromEnv != null && !fromEnv.isBlank()) {
            log.info("AdminPinInitializer: ADMIN_PIN read from system environment.");
            return fromEnv.trim();
        }

        // 2. Try .env file in several candidate locations
        List<Path> candidates = List.of(
            Paths.get(".env"),                          // working directory (IDE run)
            Paths.get("backend/demo/.env"),             // repo root run
            Paths.get("../backend/demo/.env"),
            Paths.get(System.getProperty("user.home"), ".env")
        );

        for (Path candidate : candidates) {
            String pin = readPinFromDotEnv(candidate);
            if (pin != null) {
                log.info("AdminPinInitializer: ADMIN_PIN read from {}.", candidate.toAbsolutePath());
                return pin;
            }
        }

        log.warn("AdminPinInitializer: ADMIN_PIN not found in env or .env — using default.");
        return DEFAULT_PIN;
    }

    private String readPinFromDotEnv(Path path) {
        if (!Files.exists(path)) return null;
        try {
            for (String line : Files.readAllLines(path)) {
                line = line.trim();
                if (line.startsWith("ADMIN_PIN=")) {
                    String value = line.substring("ADMIN_PIN=".length()).trim();
                    // Strip surrounding quotes if present
                    if (value.length() >= 2 &&
                        ((value.startsWith("\"") && value.endsWith("\"")) ||
                         (value.startsWith("'")  && value.endsWith("'")))) {
                        value = value.substring(1, value.length() - 1);
                    }
                    if (!value.isBlank()) return value;
                }
            }
        } catch (IOException e) {
            log.warn("AdminPinInitializer: could not read {}: {}", path, e.getMessage());
        }
        return null;
    }
}
