package demo.demo.service;

import demo.demo.domain.Service;
import demo.demo.dto.ServiceRequest;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.ServiceRepository;
import demo.demo.security.TenantContext;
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
        UUID salonId = TenantContext.requireCurrentSalonId();
        return serviceRepository.findBySalonIdAndActiveTrue(salonId);
    }

    @Transactional(readOnly = true)
    public List<Service> getAllDeactivated() {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return serviceRepository.findBySalonIdAndActiveFalse(salonId);
    }

    @Transactional(readOnly = true)
    public Service getById(UUID id) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return serviceRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Service", id));
    }

    @Transactional
    public Service create(ServiceRequest request) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        if (serviceRepository.existsBySalonIdAndCode(salonId, request.getCode())) {
            throw new BusinessRuleException("Service code already exists: " + request.getCode());
        }

        Service service = new Service();
        service.setSalonId(salonId);
        service.setCode(request.getCode());
        service.setName(request.getName());
        service.setPrice(request.getPrice());
        service.setBaseDurationMinutes(request.getBaseDurationMinutes());
        return serviceRepository.save(service);
    }

    @Transactional
    public Service update(UUID id, ServiceRequest request) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Service service = getById(id);

        if (!service.getCode().equals(request.getCode())
                && serviceRepository.existsBySalonIdAndCode(salonId, request.getCode())) {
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
