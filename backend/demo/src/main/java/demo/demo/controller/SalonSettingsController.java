package demo.demo.controller;

import demo.demo.dto.SalonSettingsDto;
import demo.demo.service.SalonSettingsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settings/salon")
@CrossOrigin(origins = "http://localhost:4200")
public class SalonSettingsController {

    private final SalonSettingsService service;

    public SalonSettingsController(SalonSettingsService service) {
        this.service = service;
    }

    @GetMapping
    public SalonSettingsDto get() {
        return service.get();
    }

    @PutMapping
    public SalonSettingsDto update(@RequestBody SalonSettingsDto dto) {
        return service.update(dto);
    }
}
