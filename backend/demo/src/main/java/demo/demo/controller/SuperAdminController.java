package demo.demo.controller;

import demo.demo.dto.auth.RegisterRequest;
import demo.demo.dto.auth.SalonSummaryDto;
import demo.demo.dto.auth.UpdateSalonStatusRequest;
import demo.demo.service.SuperAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/super-admin/salons")
@RequiredArgsConstructor
public class SuperAdminController {

    private final SuperAdminService superAdminService;

    @GetMapping
    public List<SalonSummaryDto> listSalons() {
        return superAdminService.listAllSalons();
    }

    @PostMapping
    public ResponseEntity<SalonSummaryDto> createSalon(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(superAdminService.createSalonWithOwner(request));
    }

    @PatchMapping("/{id}/status")
    public SalonSummaryDto updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSalonStatusRequest request) {
        return superAdminService.updateSalonStatus(id, request.getStatus());
    }
}
