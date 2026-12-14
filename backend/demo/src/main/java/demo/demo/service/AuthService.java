package demo.demo.service;

import demo.demo.domain.*;
import demo.demo.domain.enums.SalonStatus;
import demo.demo.domain.enums.ShiftType;
import demo.demo.domain.enums.UserRole;
import demo.demo.dto.auth.*;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.*;
import demo.demo.security.JwtService;
import demo.demo.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SalonRepository salonRepository;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final SalonWorkingHoursRepository workingHoursRepository;
    private final ShiftDefinitionRepository shiftDefinitionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException("Korisnik sa ovom email adresom već postoji.");
        }

        // 1. Create Salon
        Salon salon = new Salon();
        salon.setName(req.getSalonName().trim());
        salon.setSlug(generateUniqueSlug(req.getSalonName()));
        salon.setPhone(req.getSalonPhone() != null ? req.getSalonPhone().trim() : null);
        salon.setAddress(req.getSalonAddress() != null ? req.getSalonAddress().trim() : null);
        salon.setCurrency((req.getCurrency() != null && !req.getCurrency().isBlank())
                ? req.getCurrency().trim().toUpperCase(Locale.ROOT)
                : "RSD");
        salon.setTimezone("Europe/Belgrade");
        salon.setStatus(SalonStatus.TRIAL);
        salon.setMaxWorkersShift1(3);
        salon.setMaxWorkersShift2(3);
        salon.setActive(true);
        salon = salonRepository.save(salon);

        // 2. Provision default working hours & shift definitions for the new salon
        provisionSalonDefaults(salon.getId());

        // 3. Create SALON_OWNER user
        User owner = new User();
        owner.setSalonId(salon.getId());
        owner.setEmail(normalizedEmail);
        owner.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        owner.setFirstName(req.getFirstName().trim());
        owner.setLastName(req.getLastName().trim());
        owner.setRole(UserRole.SALON_OWNER);
        owner.setActive(true);
        owner.setEmailVerified(false);
        owner.setLastLoginAt(LocalDateTime.now());
        owner = userRepository.save(owner);

        return issueTokens(owner, salon);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        String normalizedEmail = req.getEmail().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BusinessRuleException("Pogrešan email ili lozinka."));

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("Pogrešan email ili lozinka.");
        }

        if (!user.isActive()) {
            throw new BusinessRuleException("Vaš korisnički nalog je deaktiviran.");
        }

        Salon salon = validateSalonAccess(user);

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        return issueTokens(user, salon);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest req) {
        String hash = jwtService.hashRefreshToken(req.getRefreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessRuleException("Neispravan refresh token."));

        if (existing.isRevoked() || existing.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Sesija je istekla. Prijavite se ponovo.");
        }

        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new BusinessRuleException("Korisnik nije pronađen."));

        if (!user.isActive()) {
            throw new BusinessRuleException("Korisnički nalog je deaktiviran.");
        }

        Salon salon = validateSalonAccess(user);

        // Rotate refresh token
        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        return issueTokens(user, salon);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String hash = jwtService.hashRefreshToken(rawRefreshToken.trim());
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Transactional(readOnly = true)
    public AuthResponse getCurrentUserInfo(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", principal.getId()));
        Salon salon = user.getSalonId() != null
                ? salonRepository.findById(user.getSalonId()).orElse(null)
                : null;
        return new AuthResponse(null, null, UserDto.from(user), SalonDto.from(salon));
    }

    @Transactional
    public void changePassword(UserPrincipal principal, ChangePasswordRequest req) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", principal.getId()));

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("Trenutna lozinka nije tačna.");
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    private Salon validateSalonAccess(User user) {
        if (user.getRole() == UserRole.SUPER_ADMIN && user.getSalonId() == null) {
            return null;
        }
        if (user.getSalonId() == null) {
            throw new BusinessRuleException("Korisnik nije povezan ni sa jednim salonom.");
        }
        Salon salon = salonRepository.findById(user.getSalonId())
                .orElseThrow(() -> new BusinessRuleException("Salon nije pronađen."));
        if (!salon.isActive() || salon.getStatus() == SalonStatus.SUSPENDED || salon.getStatus() == SalonStatus.CANCELED) {
            throw new BusinessRuleException("Pristup salonu je trenutno suspendovan.");
        }
        return salon;
    }

    private AuthResponse issueTokens(User user, Salon salon) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefresh = jwtService.generateRawRefreshToken();

        RefreshToken rt = new RefreshToken();
        rt.setUserId(user.getId());
        rt.setTokenHash(jwtService.hashRefreshToken(rawRefresh));
        rt.setExpiresAt(LocalDateTime.now().plusDays(jwtService.getRefreshExpirationDays()));
        rt.setRevoked(false);
        refreshTokenRepository.save(rt);

        return new AuthResponse(accessToken, rawRefresh, UserDto.from(user), SalonDto.from(salon));
    }

    public void provisionSalonDefaults(UUID salonId) {
        for (DayOfWeek dow : DayOfWeek.values()) {
            SalonWorkingHours wh = new SalonWorkingHours();
            wh.setSalonId(salonId);
            wh.setDayOfWeek(dow);
            if (dow == DayOfWeek.SUNDAY) {
                wh.setOpen(false);
            } else if (dow == DayOfWeek.SATURDAY) {
                wh.setOpen(true);
                wh.setFirstShiftStart(LocalTime.of(8, 0));
                wh.setFirstShiftEnd(LocalTime.of(15, 0));
            } else {
                wh.setOpen(true);
                wh.setFirstShiftStart(LocalTime.of(8, 0));
                wh.setFirstShiftEnd(LocalTime.of(14, 0));
                wh.setSecondShiftStart(LocalTime.of(14, 0));
                wh.setSecondShiftEnd(LocalTime.of(20, 0));
            }
            workingHoursRepository.save(wh);
        }

        ShiftDefinition first = new ShiftDefinition();
        first.setSalonId(salonId);
        first.setShiftType(ShiftType.FIRST_SHIFT);
        first.setStartTime(LocalTime.of(8, 0));
        first.setEndTime(LocalTime.of(14, 0));
        shiftDefinitionRepository.save(first);

        ShiftDefinition second = new ShiftDefinition();
        second.setSalonId(salonId);
        second.setShiftType(ShiftType.SECOND_SHIFT);
        second.setStartTime(LocalTime.of(14, 0));
        second.setEndTime(LocalTime.of(20, 0));
        shiftDefinitionRepository.save(second);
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
