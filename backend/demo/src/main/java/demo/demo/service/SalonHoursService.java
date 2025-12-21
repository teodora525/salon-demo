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

    public SalonHoursService(SalonSpecialDayRepository specialDayRepo,
                             SalonWorkingHoursRepository workingHoursRepo) {
        this.specialDayRepo = specialDayRepo;
        this.workingHoursRepo = workingHoursRepo;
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

        // 2) default po danu u nedelji
        DayOfWeek dow = date.getDayOfWeek();
        SalonWorkingHours wh = workingHoursRepo.findByDayOfWeek(dow)
                .orElseThrow(() -> new IllegalStateException("SalonWorkingHours not configured for " + dow));

        return new SalonHoursDto(
                date,
                wh.isOpen(),
                wh.getStartTime(),
                wh.getEndTime(),
                false,
                null
        );
    }
}
