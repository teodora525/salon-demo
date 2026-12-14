package demo.demo.service;

import demo.demo.domain.Salon;
import demo.demo.domain.User;
import demo.demo.domain.enums.UserRole;
import demo.demo.dto.auth.CreateSalonUserRequest;
import demo.demo.dto.auth.SalonDto;
import demo.demo.dto.auth.SalonProfileUpdateRequest;
import demo.demo.dto.auth.UserDto;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.SalonRepository;
import demo.demo.repository.UserRepository;
import demo.demo.security.TenantContext;
import demo.demo.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SalonManagementService {

    private final SalonRepository salonRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public SalonDto getCurrentSalonProfile() {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon", salonId));
        return SalonDto.from(salon);
    }

    @Transactional
    public SalonDto updateCurrentSalonProfile(SalonProfileUpdateRequest req) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Salon", salonId));

        // Validate timezone
        try {
            ZoneId.of(req.getTimezone().trim());
        } catch (Exception e) {
            throw new BusinessRuleException("Neispravna vremenska zona: " + req.getTimezone());
        }

        salon.setName(req.getName().trim());
        salon.setPhone(req.getPhone() != null ? req.getPhone().trim() : null);
        salon.setAddress(req.getAddress() != null ? req.getAddress().trim() : null);
        salon.setLogoUrl(req.getLogoUrl() != null && !req.getLogoUrl().isBlank() ? req.getLogoUrl().trim() : null);
        salon.setCurrency(req.getCurrency().trim().toUpperCase(Locale.ROOT));
        salon.setTimezone(req.getTimezone().trim());

        return SalonDto.from(salonRepository.save(salon));
    }

    @Transactional(readOnly = true)
    public List<UserDto> listSalonUsers() {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return userRepository.findBySalonIdOrderByCreatedAtAsc(salonId)
                .stream()
                .map(UserDto::from)
                .toList();
    }

    @Transactional
    public UserDto createSalonUser(UserPrincipal actor, CreateSalonUserRequest req) {
        UUID salonId = TenantContext.requireCurrentSalonId();

        if (req.getRole() == UserRole.SUPER_ADMIN) {
            throw new BusinessRuleException("Nije dozvoljeno kreiranje SUPER_ADMIN korisnika.");
        }
        if (req.getRole() == UserRole.SALON_OWNER && actor.getRole() != UserRole.SALON_OWNER && actor.getRole() != UserRole.SUPER_ADMIN) {
            throw new BusinessRuleException("Samo vlasnik salona može dodati drugog vlasnika.");
        }

        String normalizedEmail = req.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException("Korisnik sa ovom email adresom već postoji.");
        }

        User user = new User();
        user.setSalonId(salonId);
        user.setEmployeeId(req.getEmployeeId());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setFirstName(req.getFirstName().trim());
        user.setLastName(req.getLastName().trim());
        user.setRole(req.getRole());
        user.setActive(true);
        user.setEmailVerified(true);

        return UserDto.from(userRepository.save(user));
    }

    @Transactional
    public UserDto toggleUserActive(UserPrincipal actor, UUID userId) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        if (actor.getId().equals(userId)) {
            throw new BusinessRuleException("Ne možete deaktivirati sopstveni nalog.");
        }

        User user = userRepository.findByIdAndSalonId(userId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        if (user.getRole() == UserRole.SALON_OWNER && actor.getRole() != UserRole.SALON_OWNER && actor.getRole() != UserRole.SUPER_ADMIN) {
            throw new BusinessRuleException("Samo vlasnik salona može menjati status drugog vlasnika.");
        }

        user.setActive(!user.isActive());
        return UserDto.from(userRepository.save(user));
    }
}
