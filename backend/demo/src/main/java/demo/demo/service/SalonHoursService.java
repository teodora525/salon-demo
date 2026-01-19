package demo.demo.service;

import demo.demo.domain.SalonSpecialDay;
import demo.demo.domain.SalonWorkingHours;
import demo.demo.dto.SalonHoursDto;
import demo.demo.repository.SalonSpecialDayRepository;
import demo.demo.repository.SalonWorkingHoursRepository;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;

@Service
public class SalonHoursService {

    private final SalonSpecialDayRepository specialDayRepo;
    private final SalonWorkingHoursRepository workingHoursRepo;
    private final SalonSettingsService salonSettingsService; // ✅ novo

    public SalonHoursService(SalonSpecialDayRepository specialDayRepo,
                             SalonWorkingHoursRepository workingHoursRepo,
                             SalonSettingsService salonSettingsService) { // ✅ novo
        this.specialDayRepo = specialDayRepo;
        this.workingHoursRepo = workingHoursRepo;
        this.salonSettingsService = salonSettingsService;
    }

    public SalonHoursDto getHoursForDate(LocalDate date) {

        // 1) override za konkretan datum
        var specialOpt = specialDayRepo.findByDate(date);
        if (specialOpt.isPresent()) {
            SalonSpecialDay s = specialOpt.get();
            return new SalonHoursDto(
                    date,
                    s.isOpen(),
                    s.getStartTime(),
                    s.getEndTime(),
                    true,
                    s.getNote()
            );
        }

        // ✅ 2) ako nema override-a, koristi SETTINGS kao glavni izvor
        var settings = salonSettingsService.getOrCreate();

        DayOfWeek dow = date.getDayOfWeek();

        // nedelja neradna iz settings
        if (dow == DayOfWeek.SUNDAY && !settings.isWorksSunday()) {
            return new SalonHoursDto(
                    date,
                    false,
                    null,
                    null,
                    false,
                    "Salon ne radi nedeljom."
            );
        }

        // start = pocetak prve smene, end = kraj druge smene
        String note = "Smena 1: " + settings.getFirstShiftStart() + "-" + settings.getFirstShiftEnd()
                + " | Smena 2: " + settings.getSecondShiftStart() + "-" + settings.getSecondShiftEnd();

        return new SalonHoursDto(
                date,
                true,
                settings.getFirstShiftStart(),
                settings.getSecondShiftEnd(),
                false,
                note
        );

        // (OPCIONO) ako želiš da i dalje poštuješ SalonWorkingHours (za ostale dane),
        // možemo ubaciti fallback ili kombinaciju — ali po tvom zahtevu settings je centar.
    }
}
