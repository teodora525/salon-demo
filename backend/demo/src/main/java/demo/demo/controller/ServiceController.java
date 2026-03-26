package demo.demo.controller;

import demo.demo.domain.Service;
import demo.demo.dto.ServiceRequest;
import demo.demo.service.ServiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/services")
@RequiredArgsConstructor
public class ServiceController {

    private final ServiceService serviceService;

    @GetMapping
    public List<Service> getAll() {
        return serviceService.getAllActive();
    }

    @GetMapping("/deactivated")
    public List<Service> getDeactivated() {
        return serviceService.getAllDeactivated();
    }

    @GetMapping("/{id}")
    public Service getById(@PathVariable UUID id) {
        return serviceService.getById(id);
    }

    @PostMapping
    public ResponseEntity<Service> create(@Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceService.create(request));
    }

    @PutMapping("/{id}")
    public Service update(@PathVariable UUID id, @Valid @RequestBody ServiceRequest request) {
        return serviceService.update(id, request);
    }

    @PutMapping("/{id}/reactivate")
    public ResponseEntity<Void> reactivate(@PathVariable UUID id) {
        serviceService.reactivate(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable UUID id) {
        serviceService.deactivate(id);
    }

    @DeleteMapping("/{id}/hard")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void hardDelete(@PathVariable UUID id) {
        serviceService.hardDelete(id);
    }
}
