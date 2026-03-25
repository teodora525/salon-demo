package demo.demo.service;

import demo.demo.domain.*;
import demo.demo.domain.enums.AppointmentStatus;
import demo.demo.domain.enums.Role;
import demo.demo.domain.enums.ShiftType;
import demo.demo.dto.*;
import demo.demo.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminShiftService {

    private static final int DEFAULT_MAX = 3;

    private final SalonWorkingHoursRepository workingHoursRepository;
    private final SalonSpecialDayRepository specialDayRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ShiftOverrideRepository shiftOverrideRepository;
    private final EmployeeRepository employeeRepository;
    private final AppointmentRepository appointmentRepository;
    private final SalonConfigurationRepository configurationRepository;

    // ─────────────────────────────────────────────────────────────────────────
    // MONTH VIEW
    // ─────────────────────────────────────────────────────────────────────────

    public List<MonthViewDayDto> getMonthView(int year, int month) {
        LocalDate firstDay = LocalDate.of(year, month, 1);
        LocalDate lastDay  = firstDay.withDayOfMonth(firstDay.lengthOfMonth());
        return buildRange(firstDay, lastDay);
    }

    public MonthViewDayDto getDayView(LocalDate date) {
        return buildRange(date, date).get(0);
    }

    private List<MonthViewDayDto> buildRange(LocalDate from, LocalDate to) {
        // ── Load bulk data ──────────────────────────────────────────────────
        Map<DayOfWeek, SalonWorkingHours> hoursByDow = workingHoursRepository.findAll()
                .stream().collect(Collectors.toMap(SalonWorkingHours::getDayOfWeek, h -> h));

        Map<LocalDate, SalonSpecialDay> specialByDate = specialDayRepository
                .findByDateBetween(from, to).stream()
                .collect(Collectors.toMap(SalonSpecialDay::getDate, s -> s));

        List<Employee> employees = employeeRepository.findByActiveTrue().stream()
                .filter(e -> e.getRole() != Role.ADMINISTRATOR)
                .toList();
        Set<UUID> empIds = employees.stream().map(Employee::getId).collect(Collectors.toSet());

        List<ShiftAssignment> allAssignments = shiftAssignmentRepository.findAll().stream()
                .filter(a -> empIds.contains(a.getEmployee().getId()))
                .toList();

        List<ShiftOverride> rangeOverrides = shiftOverrideRepository.findByDateBetween(from, to);

        // ── Ideal counts per day-of-week ────────────────────────────────────
        Map<DayOfWeek, Integer> ideal1 = new EnumMap<>(DayOfWeek.class);
        Map<DayOfWeek, Integer> ideal2 = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek dow : DayOfWeek.values()) {
            int i1 = 0, i2 = 0;
            for (ShiftAssignment a : allAssignments) {
                if (a.getDayOfWeek() == dow) {
                    if (a.getShiftType() == ShiftType.FIRST_SHIFT || a.getShiftType() == ShiftType.BOTH_SHIFT) i1++;
                    if (a.getShiftType() == ShiftType.SECOND_SHIFT || a.getShiftType() == ShiftType.BOTH_SHIFT) i2++;
                }
            }
            ideal1.put(dow, i1);
            ideal2.put(dow, i2);
        }

        // ── Capacity config ─────────────────────────────────────────────────
        CapacityConfigDto capacity = getCapacity();

        // ── Appointments flags ──────────────────────────────────────────────
        List<Appointment> monthAppts = appointmentRepository.findByStartTimeBetween(
                from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        Set<LocalDate> datesWithAppts = monthAppts.stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED
                          && a.getStatus() != AppointmentStatus.NO_SHOW)
                .map(a -> a.getStartTime().toLocalDate())
                .collect(Collectors.toSet());

        // ── Build one DTO per day ───────────────────────────────────────────
        List<MonthViewDayDto> result = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            result.add(buildDayDto(d, hoursByDow, specialByDate, employees,
                    allAssignments, rangeOverrides, ideal1, ideal2,
                    capacity, datesWithAppts));
        }
        return result;
    }

    private MonthViewDayDto buildDayDto(
            LocalDate date,
            Map<DayOfWeek, SalonWorkingHours> hoursByDow,
            Map<LocalDate, SalonSpecialDay> specialByDate,
            List<Employee> employees,
            List<ShiftAssignment> allAssignments,
            List<ShiftOverride> rangeOverrides,
            Map<DayOfWeek, Integer> ideal1,
            Map<DayOfWeek, Integer> ideal2,
            CapacityConfigDto capacity,
            Set<LocalDate> datesWithAppts) {

        DayOfWeek dow = date.getDayOfWeek();
        SalonSpecialDay special  = specialByDate.get(date);
        SalonWorkingHours defHrs = hoursByDow.get(dow);

        // ── Salon status for this date ──────────────────────────────────────
        boolean salonOpen;
        LocalTime fs, fe, ss, se;
        if (special != null) {
            salonOpen = special.isOpen();
            fs = special.getFirstShiftStart();  fe = special.getFirstShiftEnd();
            ss = special.getSecondShiftStart(); se = special.getSecondShiftEnd();
        } else if (defHrs != null) {
            salonOpen = defHrs.isOpen();
            fs = defHrs.getFirstShiftStart();  fe = defHrs.getFirstShiftEnd();
            ss = defHrs.getSecondShiftStart(); se = defHrs.getSecondShiftEnd();
        } else {
            salonOpen = false;
            fs = fe = ss = se = null;
        }
        ShiftType activeShifts = deriveActiveShifts(salonOpen, fs, ss);

        // ── Per-employee effective shifts ───────────────────────────────────
        boolean anyOverride = (special != null);
        List<EmployeeShiftInfoDto> empShifts = new ArrayList<>();
        int s1Count = 0, s2Count = 0;

        for (Employee emp : employees) {
            Optional<ShiftOverride> override = rangeOverrides.stream()
                    .filter(o -> o.getEmployee().getId().equals(emp.getId()) && o.getDate().equals(date))
                    .findFirst();
            Optional<ShiftAssignment> assignment = allAssignments.stream()
                    .filter(a -> a.getEmployee().getId().equals(emp.getId()) && a.getDayOfWeek() == dow)
                    .findFirst();

            ShiftType empShift;
            boolean isDefault;
            if (override.isPresent()) {
                empShift  = override.get().getShiftType();
                isDefault = false;
                anyOverride = true;
            } else if (assignment.isPresent()) {
                empShift  = assignment.get().getShiftType();
                isDefault = true;
            } else {
                empShift  = ShiftType.NOT_WORKING;
                isDefault = true;
            }

            empShifts.add(new EmployeeShiftInfoDto(
                    emp.getId(),
                    emp.getFirstName() + " " + emp.getLastName(),
                    empShift,
                    isDefault));

            // Count only when salon has that shift active
            boolean salonHas1 = activeShifts == ShiftType.FIRST_SHIFT || activeShifts == ShiftType.BOTH_SHIFT;
            boolean salonHas2 = activeShifts == ShiftType.SECOND_SHIFT || activeShifts == ShiftType.BOTH_SHIFT;
            if (salonHas1 && (empShift == ShiftType.FIRST_SHIFT || empShift == ShiftType.BOTH_SHIFT)) s1Count++;
            if (salonHas2 && (empShift == ShiftType.SECOND_SHIFT || empShift == ShiftType.BOTH_SHIFT)) s2Count++;
        }

        return MonthViewDayDto.builder()
                .date(date)
                .salonOpen(salonOpen)
                .activeShifts(activeShifts)
                .overridden(anyOverride)
                .shift1Count(s1Count)
                .shift1Ideal(ideal1.getOrDefault(dow, 0))
                .shift2Count(s2Count)
                .shift2Ideal(ideal2.getOrDefault(dow, 0))
                .maxShift1(capacity.getMaxWorkersShift1())
                .maxShift2(capacity.getMaxWorkersShift2())
                .employeeShifts(empShifts)
                .hasAppointments(datesWithAppts.contains(date))
                .firstShiftStart(fs).firstShiftEnd(fe)
                .secondShiftStart(ss).secondShiftEnd(se)
                .build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // MUTATIONS
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional
    public void applyOverride(DayOverrideRequest req) {
        for (LocalDate date : req.getDates()) {
            if (req.getSalonStatus() != null) {
                applySalonStatus(date, req.getSalonStatus());
            }
            if (req.getEmployeeShifts() != null) {
                for (DayOverrideRequest.EmployeeShiftEntry entry : req.getEmployeeShifts()) {
                    Employee emp = employeeRepository.findById(entry.getEmployeeId())
                            .orElseThrow(() -> new RuntimeException("Employee not found: " + entry.getEmployeeId()));
                    ShiftOverride override = shiftOverrideRepository
                            .findByEmployeeIdAndDate(entry.getEmployeeId(), date)
                            .orElse(new ShiftOverride());
                    override.setEmployee(emp);
                    override.setDate(date);
                    override.setShiftType(entry.getShiftType());
                    shiftOverrideRepository.save(override);
                }
            }
        }
    }

    @Transactional
    public void resetDays(List<LocalDate> dates) {
        for (LocalDate date : dates) {
            specialDayRepository.findByDate(date).ifPresent(specialDayRepository::delete);
            shiftOverrideRepository.deleteByDate(date);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CONFLICT CHECK
    // ─────────────────────────────────────────────────────────────────────────

    public List<LocalDate> datesWithAppointments(List<LocalDate> dates) {
        return dates.stream()
                .filter(date -> {
                    LocalDateTime s = date.atStartOfDay();
                    LocalDateTime e = date.plusDays(1).atStartOfDay();
                    return appointmentRepository.findByStartTimeBetween(s, e).stream()
                            .anyMatch(a -> a.getStatus() != AppointmentStatus.CANCELLED
                                       && a.getStatus() != AppointmentStatus.NO_SHOW);
                })
                .collect(Collectors.toList());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CAPACITY
    // ─────────────────────────────────────────────────────────────────────────

    public CapacityConfigDto getCapacity() {
        return configurationRepository.findFirstBy()
                .map(c -> new CapacityConfigDto(
                        c.getMaxWorkersShift1() != null ? c.getMaxWorkersShift1() : DEFAULT_MAX,
                        c.getMaxWorkersShift2() != null ? c.getMaxWorkersShift2() : DEFAULT_MAX))
                .orElse(new CapacityConfigDto(DEFAULT_MAX, DEFAULT_MAX));
    }

    @Transactional
    public CapacityConfigDto saveCapacity(CapacityConfigDto dto) {
        configurationRepository.findFirstBy().ifPresent(config -> {
            config.setMaxWorkersShift1(dto.getMaxWorkersShift1());
            config.setMaxWorkersShift2(dto.getMaxWorkersShift2());
            configurationRepository.save(config);
        });
        return dto;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    private void applySalonStatus(LocalDate date, ShiftType status) {
        DayOfWeek dow = date.getDayOfWeek();
        SalonWorkingHours def = workingHoursRepository.findByDayOfWeek(dow).orElse(null);

        SalonSpecialDay day = specialDayRepository.findByDate(date).orElse(new SalonSpecialDay());
        day.setDate(date);

        switch (status) {
            case NOT_WORKING -> {
                day.setOpen(false);
                day.setFirstShiftStart(null); day.setFirstShiftEnd(null);
                day.setSecondShiftStart(null); day.setSecondShiftEnd(null);
            }
            case FIRST_SHIFT -> {
                day.setOpen(true);
                day.setFirstShiftStart(def != null ? def.getFirstShiftStart() : LocalTime.of(8, 0));
                day.setFirstShiftEnd(def != null ? def.getFirstShiftEnd() : LocalTime.of(14, 0));
                day.setSecondShiftStart(null); day.setSecondShiftEnd(null);
            }
            case SECOND_SHIFT -> {
                day.setOpen(true);
                day.setFirstShiftStart(null); day.setFirstShiftEnd(null);
                day.setSecondShiftStart(def != null ? def.getSecondShiftStart() : LocalTime.of(14, 0));
                day.setSecondShiftEnd(def != null ? def.getSecondShiftEnd() : LocalTime.of(20, 0));
            }
            case BOTH_SHIFT -> {
                day.setOpen(true);
                day.setFirstShiftStart(def != null ? def.getFirstShiftStart() : LocalTime.of(8, 0));
                day.setFirstShiftEnd(def != null ? def.getFirstShiftEnd() : LocalTime.of(14, 0));
                day.setSecondShiftStart(def != null ? def.getSecondShiftStart() : LocalTime.of(14, 0));
                day.setSecondShiftEnd(def != null ? def.getSecondShiftEnd() : LocalTime.of(20, 0));
            }
        }
        specialDayRepository.save(day);
    }

    private ShiftType deriveActiveShifts(boolean open, LocalTime firstStart, LocalTime secondStart) {
        if (!open) return ShiftType.NOT_WORKING;
        boolean has1 = firstStart != null;
        boolean has2 = secondStart != null;
        if (has1 && has2) return ShiftType.BOTH_SHIFT;
        if (has1) return ShiftType.FIRST_SHIFT;
        if (has2) return ShiftType.SECOND_SHIFT;
        return ShiftType.NOT_WORKING;
    }
}
