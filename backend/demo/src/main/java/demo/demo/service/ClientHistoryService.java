package demo.demo.service;

import demo.demo.dto.ClientHistoryItemDto;
import demo.demo.repository.ClientHistoryRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClientHistoryService {

    private final ClientHistoryRepository repo;

    public ClientHistoryService(ClientHistoryRepository repo) {
        this.repo = repo;
    }

    public List<ClientHistoryItemDto> getHistory(
            Long clientId,
            LocalDateTime from,
            LocalDateTime to,
            String type
    ) {
        return repo.getHistory(clientId, from, to, type);
    }
}
