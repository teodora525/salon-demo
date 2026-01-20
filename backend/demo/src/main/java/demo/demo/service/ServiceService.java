package demo.demo.service;

import demo.demo.domain.Service;
import demo.demo.repository.ServiceRepository;

import java.util.List;

@org.springframework.stereotype.Service
public class ServiceService {

    private final ServiceRepository repo;

    public ServiceService(ServiceRepository repo) {
        this.repo = repo;
    }

    public List<Service> findAll() {
        return repo.findAllByActiveTrue();
    }

    public void delete(Long id) {
        Service s = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Service not found: " + id));
        s.setActive(false);
        repo.save(s);
    }
    public Service findById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RuntimeException("Service not found: " + id));
    }

    public Service create(Service s) {
        return repo.save(s);
    }

    public Service update(Long id, Service updated) {
        Service existing = findById(id);
        existing.setCode(updated.getCode());
        existing.setName(updated.getName());
        existing.setDuration(updated.getDuration());
        existing.setPrice(updated.getPrice());
        return repo.save(existing);
    }

}
