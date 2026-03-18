package demo.demo.service;

import demo.demo.domain.SalonSpecialDay;
import demo.demo.domain.SalonWorkingHours;
import demo.demo.dto.SalonHoursDto;
import demo.demo.dto.SalonHoursUpsertDto;
import demo.demo.repository.SalonSpecialDayRepository;
import demo.demo.repository.SalonWorkingHoursRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;

@Service
public class SalonHoursService {

    private final SalonSpecialDayRepository specialDayRepo;
    private final SalonWorkingHoursRepository workingHoursRepo;

    public SalonHoursService(SalonSpecialDayRepository specialDayRepo,
                             SalonWorkingHoursRepository workingHoursRepo) {
        this.specialDayRepo = specialDayRepo;
        this.workingHoursRepo = workingHoursRepo;
    }

    // ======= READ for date (kalendar koristi ovo) =======
    @Cacheable(value = "salonHours", key = "#date")
    public SalonHoursDto getHoursForDate(LocalDate date) {

        // 1) Special day override (najveći prioritet)
        var specialOpt = specialDayRepo.findByDate(date);
        if (specialOpt.isPresent()) {
            SalonSpecialDay s = specialOpt.get();
            return new SalonHoursDto(
                    date,
                    s.isOpen(),
                    s.getFirstShiftStart(),
                    s.getFirstShiftEnd(),
                    s.getSecondShiftStart(),
                    s.getSecondShiftEnd(),
                    true,
                    s.getNote()
            );
        }

        // 2) Default po danu u nedelji
        DayOfWeek dow = date.getDayOfWeek();
        var whOpt = workingHoursRepo.findByDayOfWeek(dow);

        if (whOpt.isEmpty()) {
            return new SalonHoursDto(date, false, null, null, null, null, false,
                    "Radno vreme nije podešeno za " + dow);
        }

        SalonWorkingHours wh = whOpt.get();
        return new SalonHoursDto(
                date,
                wh.isOpen(),
                wh.getFirstShiftStart(),
                wh.getFirstShiftEnd(),
                wh.getSecondShiftStart(),
                wh.getSecondShiftEnd(),
                false,
                wh.getNote()
        );
    }

    // ======= WEEKLY TEMPLATE =======

    @Cacheable(value = "salonHoursWeekly")
    public Map<DayOfWeek, SalonHoursDto> getWeekly() {
        Map<DayOfWeek, SalonHoursDto> map = new EnumMap<>(DayOfWeek.class);

        for (DayOfWeek dow : DayOfWeek.values()) {
            SalonWorkingHours wh = workingHoursRepo.findByDayOfWeek(dow).orElseGet(() -> {
                // ako ne postoji zapis, napravi default (zatvoreno) u bazi, da UI uvek ima sve dane
                SalonWorkingHours nw = new SalonWorkingHours();
                nw.setDayOfWeek(dow);
                nw.setOpen(false);
                return workingHoursRepo.save(nw);
            });

            map.put(dow, new SalonHoursDto(
                    null, // date nije bitan u weekly prikazu
                    wh.isOpen(),
                    wh.getFirstShiftStart(),
                    wh.getFirstShiftEnd(),
                    wh.getSecondShiftStart(),
                    wh.getSecondShiftEnd(),
                    false,
                    wh.getNote()
            ));
        }

        return map;
    }

    @CacheEvict(value = {"salonHours", "salonHoursWeekly"}, allEntries = true)
    public SalonHoursDto updateWeekly(DayOfWeek dayOfWeek, SalonHoursUpsertDto dto) {
        SalonWorkingHours wh = workingHoursRepo.findByDayOfWeek(dayOfWeek)
                .orElseGet(() -> {
                    SalonWorkingHours nw = new SalonWorkingHours();
                    nw.setDayOfWeek(dayOfWeek);
                    return nw;
                });

        applyAndValidate(dto, wh);

        SalonWorkingHours saved = workingHoursRepo.save(wh);

        return new SalonHoursDto(
                null,
                saved.isOpen(),
                saved.getFirstShiftStart(),
                saved.getFirstShiftEnd(),
                saved.getSecondShiftStart(),
                saved.getSecondShiftEnd(),
                false,
                saved.getNote()
        );
    }

    // ======= SPECIAL DAY =======

    @CacheEvict(value = "salonHours", key = "#date")
    public SalonHoursDto upsertSpecialDay(LocalDate date, SalonHoursUpsertDto dto) {
        SalonSpecialDay sd = specialDayRepo.findByDate(date)
                .orElseGet(() -> {
                    SalonSpecialDay nw = new SalonSpecialDay();
                    nw.setDate(date);
                    return nw;
                });

        applyAndValidate(dto, sd);

        SalonSpecialDay saved = specialDayRepo.save(sd);

        return new SalonHoursDto(
                date,
                saved.isOpen(),
                saved.getFirstShiftStart(),
                saved.getFirstShiftEnd(),
                saved.getSecondShiftStart(),
                saved.getSecondShiftEnd(),
                true,
                saved.getNote()
        );
    }

    @CacheEvict(value = "salonHours", key = "#date")
    public void deleteSpecialDay(LocalDate date) {
        specialDayRepo.findByDate(date).ifPresent(specialDayRepo::delete);
    }

    // ======= shared validation/apply =======

    private void applyAndValidate(SalonHoursUpsertDto dto, Object target) {
        boolean open = dto.isOpen();

        LocalTime fss = dto.getFirstShiftStart();
        LocalTime fse = dto.getFirstShiftEnd();
        LocalTime sss = dto.getSecondShiftStart();
        LocalTime sse = dto.getSecondShiftEnd();

        if (!open) {
            // zatvoreno: sve null
            fss = fse = sss = sse = null;
        } else {
            // otvoreno: sva 4 moraju postojati
            if (fss == null || fse == null || sss == null || sse == null) {
                throw new RuntimeException("Morate popuniti vremena za obe smene.");
            }
            if (!fse.isAfter(fss)) {
                throw new RuntimeException("Prva smena: kraj mora biti posle početka.");
            }
            if (!sse.isAfter(sss)) {
                throw new RuntimeException("Druga smena: kraj mora biti posle početka.");
            }
            if (sss.isBefore(fse)) {
                throw new RuntimeException("Druga smena ne sme početi pre kraja prve smene.");
            }
        }

        if (target instanceof SalonWorkingHours wh) {
            wh.setOpen(open);
            wh.setFirstShiftStart(fss);
            wh.setFirstShiftEnd(fse);
            wh.setSecondShiftStart(sss);
            wh.setSecondShiftEnd(sse);
            wh.setNote(dto.getNote());
        } else if (target instanceof SalonSpecialDay sd) {
            sd.setOpen(open);
            sd.setFirstShiftStart(fss);
            sd.setFirstShiftEnd(fse);
            sd.setSecondShiftStart(sss);
            sd.setSecondShiftEnd(sse);
            sd.setNote(dto.getNote());
        } else {
            throw new IllegalArgumentException("Unsupported target type");
        }
    }
}
