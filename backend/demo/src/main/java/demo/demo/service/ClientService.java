package demo.demo.service;

import demo.demo.domain.Client;
import org.springframework.stereotype.Service;
import demo.demo.repository.ClientRepository;

import java.util.List;

@Service
public class ClientService {

    private final ClientRepository repo;

    public ClientService(ClientRepository repo) {
        this.repo = repo;
    }

    public List<Client> findAll() {
        return repo.findAll();
    }

    public Client findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Client not found: " + id));
    }

    public Client create(Client client) {
        // opciono: zaštita od duplikata po telefonu
        if (client.getPhoneNumber() != null && repo.existsByPhoneNumber(client.getPhoneNumber())) {
            throw new RuntimeException("Client with this phone number already exists.");
        }
        return repo.save(client);
    }

    public Client update(Long id, Client updated) {
        Client existing = findById(id);

        existing.setName(updated.getName());
        existing.setLastName(updated.getLastName());
        existing.setGender(updated.getGender());
        existing.setPhoneNumber(updated.getPhoneNumber());
        existing.setBirthDate(updated.getBirthDate());
        existing.setNote(updated.getNote());

        return repo.save(existing);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }
}
