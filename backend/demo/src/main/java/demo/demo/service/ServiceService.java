package demo.demo.service;

import demo.demo.domain.Service;
import demo.demo.dto.ServiceRequest;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.ServiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class ServiceService {

    private final ServiceRepository serviceRepository;

    @Transactional(readOnly = true)
    public List<Service> getAllActive() {
        return serviceRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public List<Service> getAllDeactivated() {
        return serviceRepository.findByActiveFalse();
    }

    @Transactional(readOnly = true)
    public Service getById(UUID id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Service", id));
    }

    @Transactional
    public Service create(ServiceRequest request) {
        if (serviceRepository.existsByCode(request.getCode())) {
            throw new BusinessRuleException("Service code already exists: " + request.getCode());
        }

        Service service = new Service();
        service.setCode(request.getCode());
        service.setName(request.getName());
        service.setPrice(request.getPrice());
        service.setBaseDurationMinutes(request.getBaseDurationMinutes());
        return serviceRepository.save(service);
    }

    @Transactional
    public Service update(UUID id, ServiceRequest request) {
        Service service = getById(id);

        if (!service.getCode().equals(request.getCode()) && serviceRepository.existsByCode(request.getCode())) {
            throw new BusinessRuleException("Service code already exists: " + request.getCode());
        }

        service.setCode(request.getCode());
        service.setName(request.getName());
        service.setPrice(request.getPrice());
        service.setBaseDurationMinutes(request.getBaseDurationMinutes());
        return serviceRepository.save(service);
    }

    @Transactional
    public void deactivate(UUID id) {
        Service service = getById(id);
        service.setActive(false);
        serviceRepository.save(service);
    }

    @Transactional
    public void reactivate(UUID id) {
        Service service = getById(id);
        service.setActive(true);
        serviceRepository.save(service);
    }

    @Transactional
    public void hardDelete(UUID id) {
        Service service = getById(id);
        serviceRepository.delete(service);
    }
}
