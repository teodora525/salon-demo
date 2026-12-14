package demo.demo.service;

import demo.demo.domain.Salon;
import demo.demo.domain.User;
import demo.demo.domain.enums.SalonStatus;
import demo.demo.domain.enums.UserRole;
import demo.demo.dto.auth.RegisterRequest;
import demo.demo.dto.auth.SalonSummaryDto;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.SalonRepository;
import demo.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SuperAdminService {

    private final SalonRepository salonRepository;
    private final UserRepository userRepository;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<SalonSummaryDto> listAllSalons() {
        List<Salon> salons = salonRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        return salons.stream().map(this::toSummary).toList();
    }

    @Transactional
    public SalonSummaryDto createSalonWithOwner(RegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException("Korisnik sa ovom email adresom već postoji.");
        }

        Salon salon = new Salon();
        salon.setName(req.getSalonName().trim());
        salon.setSlug(generateUniqueSlug(req.getSalonName()));
        salon.setPhone(req.getSalonPhone() != null ? req.getSalonPhone().trim() : null);
        salon.setAddress(req.getSalonAddress() != null ? req.getSalonAddress().trim() : null);
        salon.setCurrency((req.getCurrency() != null && !req.getCurrency().isBlank())
                ? req.getCurrency().trim().toUpperCase(Locale.ROOT)
                : "RSD");
        salon.setTimezone("Europe/Belgrade");
        salon.setStatus(SalonStatus.ACTIVE);
        salon.setMaxWorkersShift1(3);
        salon.setMaxWorkersShift2(3);
        salon.setActive(true);
        salon = salonRepository.save(salon);

        authService.provisionSalonDefaults(salon.getId());

        User owner = new User();
        owner.setSalonId(salon.getId());
        owner.setEmail(normalizedEmail);
        owner.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        owner.setFirstName(req.getFirstName().trim());
        owner.setLastName(req.getLastName().trim());
        owner.setRole(UserRole.SALON_OWNER);
        owner.setActive(true);
        owner.setEmailVerified(true);
        userRepository.save(owner);

        return SalonSummaryDto.from(salon, owner.getEmail(), owner.getFirstName() + " " + owner.getLastName(), 1L);
    }

    @Transactional
    public SalonSummaryDto updateSalonStatus(UUID salonId, SalonStatus status) {
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon", salonId));
        salon.setStatus(status);
        salon.setActive(status == SalonStatus.ACTIVE || status == SalonStatus.TRIAL);
        salon = salonRepository.save(salon);
        return toSummary(salon);
    }

    private SalonSummaryDto toSummary(Salon salon) {
        List<User> users = userRepository.findBySalonIdOrderByCreatedAtAsc(salon.getId());
        User owner = users.stream()
                .filter(u -> u.getRole() == UserRole.SALON_OWNER)
                .findFirst()
                .orElse(users.isEmpty() ? null : users.get(0));
        String ownerEmail = owner != null ? owner.getEmail() : "-";
        String ownerName = owner != null ? (owner.getFirstName() + " " + owner.getLastName()) : "-";
        return SalonSummaryDto.from(salon, ownerEmail, ownerName, users.size());
    }

    private String generateUniqueSlug(String salonName) {
        String normalized = Normalizer.normalize(salonName, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (normalized.isBlank()) {
            normalized = "salon";
        }
        String candidate = normalized;
        int counter = 2;
        while (salonRepository.existsBySlug(candidate)) {
            candidate = normalized + "-" + counter;
            counter++;
        }
        return candidate;
    }
}
