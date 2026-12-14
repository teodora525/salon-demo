package demo.demo.controller;

import demo.demo.dto.auth.CreateSalonUserRequest;
import demo.demo.dto.auth.SalonDto;
import demo.demo.dto.auth.SalonProfileUpdateRequest;
import demo.demo.dto.auth.UserDto;
import demo.demo.security.UserPrincipal;
import demo.demo.service.SalonManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/salon")
@RequiredArgsConstructor
public class SalonProfileController {

    private final SalonManagementService salonManagementService;

    @GetMapping("/profile")
    public SalonDto getProfile() {
        return salonManagementService.getCurrentSalonProfile();
    }

    @PutMapping("/profile")
    public SalonDto updateProfile(@Valid @RequestBody SalonProfileUpdateRequest request) {
        return salonManagementService.updateCurrentSalonProfile(request);
    }

    @GetMapping("/users")
    public List<UserDto> listUsers() {
        return salonManagementService.listSalonUsers();
    }

    @PostMapping("/users")
    public ResponseEntity<UserDto> createUser(
            @AuthenticationPrincipal UserPrincipal actor,
            @Valid @RequestBody CreateSalonUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(salonManagementService.createSalonUser(actor, request));
    }

    @PatchMapping("/users/{id}/toggle-active")
    public UserDto toggleUserActive(
            @AuthenticationPrincipal UserPrincipal actor,
            @PathVariable UUID id) {
        return salonManagementService.toggleUserActive(actor, id);
    }
}
