package demo.demo.service;

import demo.demo.domain.Client;
import demo.demo.dto.ClientRequest;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.ClientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;

    private String capitalize(String name) {
        if (name == null || name.isBlank()) return name;
        String trimmed = name.trim();
        return trimmed.substring(0, 1).toUpperCase() + trimmed.substring(1).toLowerCase();
    }

    @Transactional(readOnly = true)
    public List<Client> getAllActive() {
        return clientRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public Client getById(UUID id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Client", id));
    }

    @Transactional(readOnly = true)
    public List<Client> search(String query) {
        return clientRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrPhoneNumberContaining(
                        query, query, query);
    }

    @Transactional
    public Client create(ClientRequest request) {
        Client client = new Client();
        client.setFirstName(capitalize(request.getFirstName()));
        client.setLastName(capitalize(request.getLastName()));
        client.setPhoneNumber(request.getPhoneNumber());
        client.setEmail(request.getEmail());
        client.setGender(request.getGender());
        client.setDateOfBirth(request.getDateOfBirth());
        client.setHairdresserNotes(request.getHairdresserNotes());
        return clientRepository.save(client);
    }

    @Transactional
    public Client update(UUID id, ClientRequest request) {
        Client client = getById(id);
        client.setFirstName(capitalize(request.getFirstName()));
        client.setLastName(capitalize(request.getLastName()));
        client.setPhoneNumber(request.getPhoneNumber());
        client.setEmail(request.getEmail());
        client.setGender(request.getGender());
        client.setDateOfBirth(request.getDateOfBirth());
        client.setHairdresserNotes(request.getHairdresserNotes());
        return clientRepository.save(client);
    }

    @Transactional
    public void deactivate(UUID id) {
        Client client = getById(id);
        client.setActive(false);
        clientRepository.save(client);
    }
}
