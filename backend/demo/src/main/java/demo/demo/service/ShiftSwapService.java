package demo.demo.service;

import demo.demo.domain.Employee;
import demo.demo.domain.ShiftSwapRequest;
import demo.demo.dto.ShiftSwapRequestCreateDto;
import demo.demo.enums.ShiftType;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.ShiftSwapRequestRepository;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

@Service
public class ShiftSwapService {

    private final ShiftSwapRequestRepository repo;
    private final EmployeeRepository employeeRepo;
    private final ShiftAssignmentService shiftService;

    public ShiftSwapService(ShiftSwapRequestRepository repo,
                            EmployeeRepository employeeRepo,
                            ShiftAssignmentService shiftService) {
        this.repo = repo;
        this.employeeRepo = employeeRepo;
        this.shiftService = shiftService;
    }

    public List<ShiftSwapRequest> listAll() {
        return repo.findAllWithEmployees();
    }

    public ShiftSwapRequest create(ShiftSwapRequestCreateDto dto) {
        if (dto.getDate() == null) throw new RuntimeException("date is required");
        if (dto.getFromEmployeeId() == null || dto.getToEmployeeId() == null)
            throw new RuntimeException("fromEmployeeId/toEmployeeId are required");
        if (dto.getFromEmployeeId().equals(dto.getToEmployeeId()))
            throw new RuntimeException("Cannot swap with same employee");
        if (dto.getDate().isBefore(LocalDate.now()))
            throw new RuntimeException("Cannot request swap for past date");

        Employee from = employeeRepo.findById(dto.getFromEmployeeId())
                .orElseThrow(() -> new RuntimeException("fromEmployee not found"));
        Employee to = employeeRepo.findById(dto.getToEmployeeId())
                .orElseThrow(() -> new RuntimeException("toEmployee not found"));

        ShiftSwapRequest r = new ShiftSwapRequest();
        r.setDate(dto.getDate());
        r.setFromEmployee(from);
        r.setToEmployee(to);
        r.setReason(dto.getReason());

        return repo.save(r);
    }

    @org.springframework.transaction.annotation.Transactional
    public void approve(Long requestId) {
        ShiftSwapRequest req = repo.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found"));
                
        if (req.getStatus() != demo.demo.enums.SwapStatus.PENDING) {
            throw new RuntimeException("Cannot approve request in current state");
        }

        LocalDate date = req.getDate();
        DayOfWeek dayOfWeek = date.getDayOfWeek();

        Long fromId = req.getFromEmployee().getId();
        Long toId = req.getToEmployee().getId();

        // mora da postoji smena za oba za taj DAN (nedeljni raspored)
        ShiftType fromShift = shiftService.getShiftOrThrow(fromId, dayOfWeek);
        ShiftType toShift = shiftService.getShiftOrThrow(toId, dayOfWeek);

        // zamena nedeljnog rasporeda za taj dan
        shiftService.setShift(fromId, dayOfWeek, toShift);
        shiftService.setShift(toId, dayOfWeek, fromShift);

        req.setStatus(demo.demo.enums.SwapStatus.APPROVED);
        req.setDecidedAt(java.time.LocalDateTime.now());
        repo.save(req);
    }

    @org.springframework.transaction.annotation.Transactional
    public void reject(Long requestId) {
        ShiftSwapRequest req = repo.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found"));
                
        if (req.getStatus() != demo.demo.enums.SwapStatus.PENDING) {
            throw new RuntimeException("Cannot reject request in current state");
        }
        
        req.setStatus(demo.demo.enums.SwapStatus.REJECTED);
        req.setDecidedAt(java.time.LocalDateTime.now());
        repo.save(req);
    }
}
