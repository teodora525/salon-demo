package demo.demo.repository;

import demo.demo.dto.ClientHistoryItemDto;

import java.time.LocalDateTime;
import java.util.List;

public interface ClientHistoryRepository {

    List<ClientHistoryItemDto> getHistory(
            Long clientId,
            LocalDateTime from,
            LocalDateTime to,
            String type
    );
}
