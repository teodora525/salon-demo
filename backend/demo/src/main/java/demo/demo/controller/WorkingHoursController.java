package demo.demo.controller;

import demo.demo.domain.WorkingHours;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import demo.demo.service.WorkingHoursService;

import java.util.List;

@RestController
@RequestMapping("/api/working-hours")
@CrossOrigin(origins = "http://localhost:4200")
public class WorkingHoursController {

    private final WorkingHoursService service;

    public WorkingHoursController(WorkingHoursService service) {
        this.service = service;
    }

    @GetMapping
    public List<WorkingHours> all() { return service.findAll(); }

    @GetMapping("/{id}")
    public WorkingHours one(@PathVariable Long id) { return service.findById(id); }

    // employeeId ide kroz query param: /api/working-hours?employeeId=1
    @PostMapping
    public WorkingHours create(@RequestParam Long employeeId, @RequestBody WorkingHours wh) {
        return service.create(employeeId, wh);
    }

    @PutMapping("/{id}")
    public WorkingHours update(@PathVariable Long id, @RequestBody WorkingHours wh) {
        return service.update(id, wh);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
