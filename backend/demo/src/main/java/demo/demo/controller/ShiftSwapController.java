package demo.demo.controller;

import demo.demo.domain.ShiftSwapRequest;
import demo.demo.dto.ShiftSwapRequestCreateDto;
import demo.demo.service.ShiftSwapService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shift-swaps")
@CrossOrigin(origins = "http://localhost:4200")
public class ShiftSwapController {

    private final ShiftSwapService service;

    public ShiftSwapController(ShiftSwapService service) {
        this.service = service;
    }

    // vlasnik: lista zahteva
    @GetMapping
    public List<ShiftSwapRequest> all() {
        return service.listAll();
    }

    // radnik: kreira zahtev
    @PostMapping
    public ShiftSwapRequest create(@RequestBody ShiftSwapRequestCreateDto dto) {
        return service.create(dto);
    }

    // vlasnik: approve
    @PostMapping("/{id}/approve")
    public ResponseEntity<Void> approve(@PathVariable Long id) {
        service.approve(id);
        return ResponseEntity.noContent().build();
    }

    // vlasnik: reject
    @PostMapping("/{id}/reject")
    public ResponseEntity<Void> reject(@PathVariable Long id) {
        service.reject(id);
        return ResponseEntity.noContent().build();
    }
}
