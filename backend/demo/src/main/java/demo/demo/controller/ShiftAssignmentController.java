package demo.demo.controller;

import demo.demo.dto.ShiftAssignmentDto;
import demo.demo.enums.ShiftType;
import demo.demo.service.ShiftAssignmentService;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.util.List;

@RestController
@RequestMapping("/api/shifts")
@CrossOrigin(origins = "http://localhost:4200")
public class ShiftAssignmentController {

    private final ShiftAssignmentService service;

    public ShiftAssignmentController(ShiftAssignmentService service) {
        this.service = service;
    }

    // GET /api/shifts?dayOfWeek=MONDAY
    @GetMapping
    public List<ShiftAssignmentDto> getForDay(
            @RequestParam("dayOfWeek") DayOfWeek dayOfWeek
    ) {
        return service.getForDay(dayOfWeek);
    }

    // PUT /api/shifts/employee/5?dayOfWeek=MONDAY&shift=FIRST
    @PutMapping("/employee/{employeeId}")
    public ShiftAssignmentDto setShift(
            @PathVariable Long employeeId,
            @RequestParam("dayOfWeek") DayOfWeek dayOfWeek,
            @RequestParam("shift") ShiftType shift
    ) {
        return service.setShift(employeeId, dayOfWeek, shift);
    }
}
