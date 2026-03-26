package demo.demo.service;

import demo.demo.domain.VacationPeriod;
import demo.demo.dto.VacationRequest;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.VacationPeriodRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VacationService {

    private final VacationPeriodRepository vacationRepo;
    private final EmployeeRepository employeeRepo;

    @Transactional(readOnly = true)
    public List<VacationPeriod> getByEmployee(UUID employeeId) {
        return vacationRepo.findByEmployeeId(employeeId);
    }

    @Transactional
    public VacationPeriod create(UUID employeeId, VacationRequest req) {
        if (!req.getEndDate().isAfter(req.getStartDate()) && !req.getEndDate().equals(req.getStartDate())) {
            throw new BusinessRuleException("Datum završetka mora biti isti ili posle datuma početka.");
        }
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new BusinessRuleException("Datum završetka mora biti isti ili posle datuma početka.");
        }

        var employee = employeeRepo.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", employeeId));

        VacationPeriod vp = new VacationPeriod();
        vp.setEmployee(employee);
        vp.setStartDate(req.getStartDate());
        vp.setEndDate(req.getEndDate());
        vp.setNote(req.getNote());
        return vacationRepo.save(vp);
    }

    @Transactional
    public void delete(UUID id) {
        VacationPeriod vp = vacationRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VacationPeriod", id));

        if (!vp.getStartDate().isAfter(LocalDate.now())) {
            throw new BusinessRuleException("Ne može se obrisati odmor koji je već počeo ili je prošao.");
        }

        vacationRepo.delete(vp);
    }
}
