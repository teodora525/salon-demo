package demo.demo.service;

import demo.demo.domain.*;
import demo.demo.domain.enums.AppointmentStatus;
import demo.demo.domain.enums.ShiftType;
import demo.demo.dto.*;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.*;
import demo.demo.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminShiftService {

    private static final int DEFAULT_MAX = 3;
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final SalonWorkingHoursRepository workingHoursRepository;
    private final SalonSpecialDayRepository specialDayRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ShiftOverrideRepository shiftOverrideRepository;
    private final ShiftDefinitionRepository shiftDefinitionRepository;
    private final EmployeeRepository employeeRepository;
    private final AppointmentRepository appointmentRepository;
    private final SalonRepository salonRepository;

    @Transactional(readOnly = true)
    public List<MonthViewDayDto> getMonthView(int year, int month) {
        LocalDate firstDay = LocalDate.of(year, month, 1);
        LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());
        return buildRange(firstDay, lastDay);
    }

    @Transactional(readOnly = true)
    public MonthViewDayDto getDayView(LocalDate date) {
        return buildRange(date, date).get(0);
    }

    private List<MonthViewDayDto> buildRange(LocalDate from, LocalDate to) {
        UUID salonId = TenantContext.requireCurrentSalonId();

        Map<DayOfWeek, SalonWorkingHours> hoursByDow = workingHoursRepository.findBySalonId(salonId)
                .stream().collect(Collectors.toMap(SalonWorkingHours::getDayOfWeek, h -> h));

        Map<LocalDate, SalonSpecialDay> specialByDate = specialDayRepository
                .findBySalonIdAndDateBetween(salonId, from, to).stream()
                .collect(Collectors.toMap(SalonSpecialDay::getDate, s -> s));

        List<Employee> employees = employeeRepository.findBySalonIdAndActiveTrue(salonId);
        Set<UUID> empIds = employees.stream().map(Employee::getId).collect(Collectors.toSet());

        List<ShiftAssignment> allAssignments = shiftAssignmentRepository.findBySalonId(salonId).stream()
                .filter(a -> empIds.contains(a.getEmployee().getId()))
                .toList();

        List<ShiftOverride> rangeOverrides = shiftOverrideRepository
                .findBySalonIdAndDateBetween(salonId, from, to);

        Map<DayOfWeek, Integer> ideal1 = new EnumMap<>(DayOfWeek.class);
        Map<DayOfWeek, Integer> ideal2 = new EnumMap<>(DayOfWeek.class);
        Map<DayOfWeek, Integer> idealWorking = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek dow : DayOfWeek.values()) {
            int i1 = 0, i2 = 0, iw = 0;
            for (ShiftAssignment a : allAssignments) {
                if (a.getDayOfWeek() == dow) {
                    if (isWorking(a.getShiftType(), a.getShiftDefinition(), a.getCustomStartTime())) {
                        iw++;
                    }
                    if (a.getShiftType() == ShiftType.FIRST_SHIFT || a.getShiftType() == ShiftType.BOTH_SHIFT) i1++;
                    if (a.getShiftType() == ShiftType.SECOND_SHIFT || a.getShiftType() == ShiftType.BOTH_SHIFT) i2++;
                }
            }
            ideal1.put(dow, i1);
            ideal2.put(dow, i2);
            idealWorking.put(dow, iw);
        }

        CapacityConfigDto capacity = getCapacity();

        List<Appointment> monthAppts = appointmentRepository.findBySalonIdAndStartTimeBetween(
                salonId, from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        Set<LocalDate> datesWithAppts = monthAppts.stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED
                          && a.getStatus() != AppointmentStatus.NO_SHOW)
                .map(a -> a.getStartTime().toLocalDate())
                .collect(Collectors.toSet());

        List<MonthViewDayDto> result = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            result.add(buildDayDto(d, hoursByDow, specialByDate, employees,
                    allAssignments, rangeOverrides, ideal1, ideal2, idealWorking,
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
            Map<DayOfWeek, Integer> idealWorking,
            CapacityConfigDto capacity,
            Set<LocalDate> datesWithAppts) {

        DayOfWeek dow = date.getDayOfWeek();
        SalonSpecialDay special = specialByDate.get(date);
        SalonWorkingHours defHrs = hoursByDow.get(dow);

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

        LocalTime salonOpenTime = salonOpen ? earliest(fs, ss, LocalTime.of(8, 0)) : null;
        LocalTime salonCloseTime = salonOpen ? latest(fe, se, LocalTime.of(20, 0)) : null;

        boolean anyOverride = (special != null);
        List<EmployeeShiftInfoDto> empShifts = new ArrayList<>();
        int s1Count = 0, s2Count = 0, workingCount = 0;

        for (Employee emp : employees) {
            Optional<ShiftOverride> override = rangeOverrides.stream()
                    .filter(o -> o.getEmployee().getId().equals(emp.getId()) && o.getDate().equals(date))
                    .findFirst();
            Optional<ShiftAssignment> assignment = allAssignments.stream()
                    .filter(a -> a.getEmployee().getId().equals(emp.getId()) && a.getDayOfWeek() == dow)
                    .findFirst();

            EmployeeShiftInfoDto info;
            if (override.isPresent()) {
                ShiftOverride o = override.get();
                anyOverride = true;
                info = resolveEmployeeShift(
                        emp, false,
                        o.getShiftType(), o.getShiftDefinition(),
                        o.getCustomStartTime(), o.getCustomEndTime(),
                        fs, fe, ss, se, salonOpenTime, salonCloseTime
                );
            } else if (assignment.isPresent()) {
                ShiftAssignment a = assignment.get();
                info = resolveEmployeeShift(
                        emp, true,
                        a.getShiftType(), a.getShiftDefinition(),
                        a.getCustomStartTime(), a.getCustomEndTime(),
                        fs, fe, ss, se, salonOpenTime, salonCloseTime
                );
            } else {
                info = EmployeeShiftInfoDto.builder()
                        .employeeId(emp.getId())
                        .name(emp.getFirstName() + " " + emp.getLastName())
                        .shiftType(ShiftType.NOT_WORKING)
                        .defaultAssignment(true)
                        .shiftName("Ne radi")
                        .shiftColor("#94a3b8")
                        .customTime(false)
                        .build();
            }

            empShifts.add(info);

            if (salonOpen && info.getShiftType() != ShiftType.NOT_WORKING) {
                workingCount++;
            }

            boolean salonHas1 = activeShifts == ShiftType.FIRST_SHIFT || activeShifts == ShiftType.BOTH_SHIFT;
            boolean salonHas2 = activeShifts == ShiftType.SECOND_SHIFT || activeShifts == ShiftType.BOTH_SHIFT;
            if (salonHas1 && (info.getShiftType() == ShiftType.FIRST_SHIFT || info.getShiftType() == ShiftType.BOTH_SHIFT)) s1Count++;
            if (salonHas2 && (info.getShiftType() == ShiftType.SECOND_SHIFT || info.getShiftType() == ShiftType.BOTH_SHIFT)) s2Count++;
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
                .workingCount(workingCount)
                .workingIdeal(salonOpen ? idealWorking.getOrDefault(dow, 0) : 0)
                .maxShift1(capacity.getMaxWorkersShift1())
                .maxShift2(capacity.getMaxWorkersShift2())
                .employeeShifts(empShifts)
                .hasAppointments(datesWithAppts.contains(date))
                .salonOpenTime(salonOpenTime)
                .salonCloseTime(salonCloseTime)
                .firstShiftStart(fs).firstShiftEnd(fe)
                .secondShiftStart(ss).secondShiftEnd(se)
                .build();
    }

    private EmployeeShiftInfoDto resolveEmployeeShift(
            Employee emp,
            boolean isDefault,
            ShiftType rawType,
            ShiftDefinition def,
            LocalTime customStart,
            LocalTime customEnd,
            LocalTime fs, LocalTime fe, LocalTime ss, LocalTime se,
            LocalTime salonOpenTime, LocalTime salonCloseTime) {

        String fullName = emp.getFirstName() + " " + emp.getLastName();

        // 1) Ad-hoc custom time range for this worker
        if (customStart != null && customEnd != null) {
            return EmployeeShiftInfoDto.builder()
                    .employeeId(emp.getId())
                    .name(fullName)
                    .shiftType(ShiftType.CUSTOM)
                    .defaultAssignment(isDefault)
                    .shiftDefinitionId(null)
                    .shiftName(customStart.format(HH_MM) + "–" + customEnd.format(HH_MM))
                    .shiftColor("#f59e0b")
                    .startTime(customStart)
                    .endTime(customEnd)
                    .customTime(true)
                    .build();
        }

        // 2) Named shift definition template
        if (def != null) {
            ShiftType st = def.getShiftType() != null ? def.getShiftType() : ShiftType.CUSTOM;
            return EmployeeShiftInfoDto.builder()
                    .employeeId(emp.getId())
                    .name(fullName)
                    .shiftType(st)
                    .defaultAssignment(isDefault)
                    .shiftDefinitionId(def.getId())
                    .shiftName(def.getName())
                    .shiftColor(def.getColor() != null ? def.getColor() : "#3b82f6")
                    .startTime(def.getStartTime())
                    .endTime(def.getEndTime())
                    .customTime(false)
                    .build();
        }

        // 3) Legacy enum-only fallback
        if (rawType == ShiftType.FIRST_SHIFT) {
            return EmployeeShiftInfoDto.builder()
                    .employeeId(emp.getId())
                    .name(fullName)
                    .shiftType(ShiftType.FIRST_SHIFT)
                    .defaultAssignment(isDefault)
                    .shiftName("Prva smena")
                    .shiftColor("#3b82f6")
                    .startTime(fs != null ? fs : LocalTime.of(8, 0))
                    .endTime(fe != null ? fe : LocalTime.of(14, 0))
                    .customTime(false)
                    .build();
        }
        if (rawType == ShiftType.SECOND_SHIFT) {
            return EmployeeShiftInfoDto.builder()
                    .employeeId(emp.getId())
                    .name(fullName)
                    .shiftType(ShiftType.SECOND_SHIFT)
                    .defaultAssignment(isDefault)
                    .shiftName("Druga smena")
                    .shiftColor("#10b981")
                    .startTime(ss != null ? ss : LocalTime.of(14, 0))
                    .endTime(se != null ? se : LocalTime.of(20, 0))
                    .customTime(false)
                    .build();
        }
        if (rawType == ShiftType.BOTH_SHIFT) {
            return EmployeeShiftInfoDto.builder()
                    .employeeId(emp.getId())
                    .name(fullName)
                    .shiftType(ShiftType.BOTH_SHIFT)
                    .defaultAssignment(isDefault)
                    .shiftName("Ceo dan")
                    .shiftColor("#8b5cf6")
                    .startTime(salonOpenTime != null ? salonOpenTime : LocalTime.of(8, 0))
                    .endTime(salonCloseTime != null ? salonCloseTime : LocalTime.of(20, 0))
                    .customTime(false)
                    .build();
        }

        return EmployeeShiftInfoDto.builder()
                .employeeId(emp.getId())
                .name(fullName)
                .shiftType(ShiftType.NOT_WORKING)
                .defaultAssignment(isDefault)
                .shiftName("Ne radi")
                .shiftColor("#94a3b8")
                .customTime(false)
                .build();
    }

    @Transactional
    public void applyOverride(DayOverrideRequest req) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        for (LocalDate date : req.getDates()) {
            if (req.getSalonStatus() != null || (req.getSalonOpenTime() != null && req.getSalonCloseTime() != null)) {
                applySalonStatus(salonId, date, req.getSalonStatus(), req.getSalonOpenTime(), req.getSalonCloseTime());
            }
            if (req.getEmployeeShifts() != null) {
                for (DayOverrideRequest.EmployeeShiftEntry entry : req.getEmployeeShifts()) {
                    Employee emp = employeeRepository.findByIdAndSalonId(entry.getEmployeeId(), salonId)
                            .orElseThrow(() -> new ResourceNotFoundException("Employee", entry.getEmployeeId()));
                    ShiftOverride override = shiftOverrideRepository
                            .findBySalonIdAndEmployeeIdAndDate(salonId, entry.getEmployeeId(), date)
                            .orElse(new ShiftOverride());
                    override.setSalonId(salonId);
                    override.setEmployee(emp);
                    override.setDate(date);

                    if (entry.getShiftDefinitionId() != null) {
                        ShiftDefinition def = shiftDefinitionRepository
                                .findByIdAndSalonId(entry.getShiftDefinitionId(), salonId)
                                .orElseThrow(() -> new ResourceNotFoundException("ShiftDefinition", entry.getShiftDefinitionId()));
                        override.setShiftDefinition(def);
                        override.setShiftType(def.getShiftType() != null ? def.getShiftType() : ShiftType.CUSTOM);
                        override.setCustomStartTime(null);
                        override.setCustomEndTime(null);
                    } else if (entry.getCustomStartTime() != null || entry.getCustomEndTime() != null) {
                        if (entry.getCustomStartTime() == null || entry.getCustomEndTime() == null
                                || !entry.getCustomStartTime().isBefore(entry.getCustomEndTime())) {
                            throw new BusinessRuleException("Prilagođeno vreme smene mora imati početak pre kraja.");
                        }
                        override.setShiftDefinition(null);
                        override.setShiftType(ShiftType.CUSTOM);
                        override.setCustomStartTime(entry.getCustomStartTime());
                        override.setCustomEndTime(entry.getCustomEndTime());
                    } else {
                        override.setShiftDefinition(null);
                        override.setShiftType(entry.getShiftType() != null ? entry.getShiftType() : ShiftType.NOT_WORKING);
                        override.setCustomStartTime(null);
                        override.setCustomEndTime(null);
                    }

                    shiftOverrideRepository.save(override);
                }
            }
        }
    }

    @Transactional
    public void resetDays(List<LocalDate> dates) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        for (LocalDate date : dates) {
            specialDayRepository.findBySalonIdAndDate(salonId, date).ifPresent(specialDayRepository::delete);
            shiftOverrideRepository.deleteBySalonIdAndDate(salonId, date);
        }
    }

    @Transactional(readOnly = true)
    public List<LocalDate> datesWithAppointments(List<LocalDate> dates) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return dates.stream()
                .filter(date -> {
                    LocalDateTime s = date.atStartOfDay();
                    LocalDateTime e = date.plusDays(1).atStartOfDay();
                    return appointmentRepository.findBySalonIdAndStartTimeBetween(salonId, s, e).stream()
                            .anyMatch(a -> a.getStatus() != AppointmentStatus.CANCELLED
                                       && a.getStatus() != AppointmentStatus.NO_SHOW);
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CapacityConfigDto getCapacity() {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return salonRepository.findById(salonId)
                .map(s -> new CapacityConfigDto(
                        s.getMaxWorkersShift1() != null ? s.getMaxWorkersShift1() : DEFAULT_MAX,
                        s.getMaxWorkersShift2() != null ? s.getMaxWorkersShift2() : DEFAULT_MAX))
                .orElse(new CapacityConfigDto(DEFAULT_MAX, DEFAULT_MAX));
    }

    @Transactional
    public CapacityConfigDto saveCapacity(CapacityConfigDto dto) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        salonRepository.findById(salonId).ifPresent(salon -> {
            salon.setMaxWorkersShift1(dto.getMaxWorkersShift1());
            salon.setMaxWorkersShift2(dto.getMaxWorkersShift2());
            salonRepository.save(salon);
        });
        return dto;
    }

    private void applySalonStatus(
            UUID salonId,
            LocalDate date,
            ShiftType status,
            LocalTime explicitOpen,
            LocalTime explicitClose) {
        DayOfWeek dow = date.getDayOfWeek();
        SalonWorkingHours def = workingHoursRepository.findBySalonIdAndDayOfWeek(salonId, dow).orElse(null);

        SalonSpecialDay day = specialDayRepository.findBySalonIdAndDate(salonId, date)
                .orElse(new SalonSpecialDay());
        day.setSalonId(salonId);
        day.setDate(date);

        if (status == ShiftType.NOT_WORKING) {
            day.setOpen(false);
            day.setFirstShiftStart(null); day.setFirstShiftEnd(null);
            day.setSecondShiftStart(null); day.setSecondShiftEnd(null);
            specialDayRepository.save(day);
            return;
        }

        if (explicitOpen != null && explicitClose != null) {
            if (!explicitOpen.isBefore(explicitClose)) {
                throw new BusinessRuleException("Vreme otvaranja salona mora biti pre vremena zatvaranja.");
            }
            day.setOpen(true);
            day.setFirstShiftStart(explicitOpen);
            day.setFirstShiftEnd(explicitClose);
            day.setSecondShiftStart(null);
            day.setSecondShiftEnd(null);
            specialDayRepository.save(day);
            return;
        }

        ShiftType effective = status != null ? status : ShiftType.BOTH_SHIFT;
        switch (effective) {
            case FIRST_SHIFT -> {
                day.setOpen(true);
                day.setFirstShiftStart(def != null && def.getFirstShiftStart() != null ? def.getFirstShiftStart() : LocalTime.of(8, 0));
                day.setFirstShiftEnd(def != null && def.getFirstShiftEnd() != null ? def.getFirstShiftEnd() : LocalTime.of(14, 0));
                day.setSecondShiftStart(null); day.setSecondShiftEnd(null);
            }
            case SECOND_SHIFT -> {
                day.setOpen(true);
                day.setFirstShiftStart(null); day.setFirstShiftEnd(null);
                day.setSecondShiftStart(def != null && def.getSecondShiftStart() != null ? def.getSecondShiftStart() : LocalTime.of(14, 0));
                day.setSecondShiftEnd(def != null && def.getSecondShiftEnd() != null ? def.getSecondShiftEnd() : LocalTime.of(20, 0));
            }
            case BOTH_SHIFT, CUSTOM -> {
                day.setOpen(true);
                LocalTime openT = def != null ? earliest(def.getFirstShiftStart(), def.getSecondShiftStart(), LocalTime.of(8, 0)) : LocalTime.of(8, 0);
                LocalTime closeT = def != null ? latest(def.getFirstShiftEnd(), def.getSecondShiftEnd(), LocalTime.of(20, 0)) : LocalTime.of(20, 0);
                day.setFirstShiftStart(openT);
                day.setFirstShiftEnd(def != null && def.getFirstShiftEnd() != null ? def.getFirstShiftEnd() : closeT);
                day.setSecondShiftStart(def != null ? def.getSecondShiftStart() : null);
                day.setSecondShiftEnd(def != null && def.getSecondShiftEnd() != null ? def.getSecondShiftEnd() : (def != null && def.getSecondShiftStart() != null ? closeT : null));
            }
            default -> {
                day.setOpen(false);
                day.setFirstShiftStart(null); day.setFirstShiftEnd(null);
                day.setSecondShiftStart(null); day.setSecondShiftEnd(null);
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
        return ShiftType.BOTH_SHIFT;
    }

    private boolean isWorking(ShiftType shiftType, ShiftDefinition def, LocalTime customStart) {
        if (customStart != null || def != null) return true;
        return shiftType != null && shiftType != ShiftType.NOT_WORKING;
    }

    private LocalTime earliest(LocalTime a, LocalTime b, LocalTime fallback) {
        if (a != null && b != null) return a.isBefore(b) ? a : b;
        if (a != null) return a;
        if (b != null) return b;
        return fallback;
    }

    private LocalTime latest(LocalTime a, LocalTime b, LocalTime fallback) {
        if (a != null && b != null) return a.isAfter(b) ? a : b;
        if (a != null) return a;
        if (b != null) return b;
        return fallback;
    }
}
