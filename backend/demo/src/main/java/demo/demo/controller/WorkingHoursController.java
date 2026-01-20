package demo.demo.controller;

import demo.demo.dto.WorkingHoursDto;
import demo.demo.enums.ShiftType;
import demo.demo.service.WorkingHoursService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.util.List;

@RestController
@RequestMapping("/api/working-hours")
@CrossOrigin(origins = "http://localhost:4200")
public class WorkingHoursController {

    private final WorkingHoursService service;

    public WorkingHoursController(WorkingHoursService service) {
        this.service = service;
    }

    // npr: GET /api/working-hours/employee/5
    @GetMapping("/employee/{employeeId}")
    public List<WorkingHoursDto> forEmployee(@PathVariable Long employeeId) {
        return service.getForEmployee(employeeId);
    }

    // npr: PUT /api/working-hours/employee/5/day/MONDAY?shift=FIRST
    @PutMapping("/employee/{employeeId}/day/{day}")
    public ResponseEntity<WorkingHoursDto> setShift(@PathVariable Long employeeId,
                                                    @PathVariable DayOfWeek day,
                                                    @RequestParam ShiftType shift) {
        return ResponseEntity.ok(service.setShift(employeeId, day, shift));
    }
}
