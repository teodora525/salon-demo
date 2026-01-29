package demo.demo.controller;

import demo.demo.domain.Client;
import demo.demo.dto.ClientHistoryItemDto;
import demo.demo.service.ClientHistoryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import demo.demo.service.ClientService;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/clients")
@CrossOrigin(origins = "http://localhost:4200")
public class ClientController {

    private final ClientService service;
    private final ClientHistoryService historyService;


    public ClientController(ClientService service, ClientHistoryService historyService) {
        this.service = service;
        this.historyService = historyService;
    }

    @GetMapping
    public List<Client> all() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Client one(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public Client create(@RequestBody Client client) {
        return service.create(client);
    }

    @PutMapping("/{id}")
    public Client update(@PathVariable Long id, @RequestBody Client client) {
        return service.update(id, client);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/history")
    public List<ClientHistoryItemDto> history(
            @PathVariable Long id,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to,

            @RequestParam(defaultValue = "ALL") String type
    ) {
        return historyService.getHistory(id, from, to, type);
    }

}
