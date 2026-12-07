package demo.demo.controller;

import demo.demo.domain.Client;
import demo.demo.dto.ClientHistoryItemDto;
import demo.demo.dto.ClientRequest;
import demo.demo.service.ClientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/clients")
@RequiredArgsConstructor
public class ClientController {

    private final ClientService clientService;

    @GetMapping
    public List<Client> getAll() {
        return clientService.getAllActive();
    }

    @GetMapping("/{id}")
    public Client getById(@PathVariable UUID id) {
        return clientService.getById(id);
    }

    @GetMapping("/search")
    public List<Client> search(@RequestParam String q) {
        return clientService.search(q);
    }

    @GetMapping("/{id}/history")
    public List<ClientHistoryItemDto> getHistory(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "ALL") String type) {
        return clientService.getHistory(id, type);
    }

    @PostMapping
    public ResponseEntity<Client> create(@Valid @RequestBody ClientRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clientService.create(request));
    }

    @PutMapping("/{id}")
    public Client update(@PathVariable UUID id, @Valid @RequestBody ClientRequest request) {
        return clientService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable UUID id) {
        clientService.deactivate(id);
    }
}
