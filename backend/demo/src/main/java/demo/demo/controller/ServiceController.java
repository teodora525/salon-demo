package demo.demo.controller;

import demo.demo.domain.Service;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import demo.demo.service.ServiceService;

import java.util.List;

@RestController
@RequestMapping("/api/services")
@CrossOrigin(origins = "http://localhost:4200")
public class ServiceController {

    private final ServiceService service;

    public ServiceController(ServiceService service) {
        this.service = service;
    }

    @GetMapping
    public List<Service> all() { return service.findAll(); }

    @GetMapping("/{id}")
    public Service one(@PathVariable Long id) { return service.findById(id); }

    @PostMapping
    public Service create(@RequestBody Service s) { return service.create(s); }

    @PutMapping("/{id}")
    public Service update(@PathVariable Long id, @RequestBody Service s) { return service.update(id, s); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
