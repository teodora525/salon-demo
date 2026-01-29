package demo.demo.service;

import demo.demo.domain.SalonSettings;
import demo.demo.dto.SalonSettingsDto;
import demo.demo.repository.SalonSettingsRepository;
import org.springframework.stereotype.Service;

import java.time.LocalTime;

@Service
public class SalonSettingsService {

    private final SalonSettingsRepository repo;

    public SalonSettingsService(SalonSettingsRepository repo) {
        this.repo = repo;
    }

    // uvek vraćamo "jedini" settings red (kreiramo ako ne postoji)
    public SalonSettings getOrCreate() {
        return repo.findAll().stream().findFirst().orElseGet(() -> {
            SalonSettings s = new SalonSettings();
            s.setWorksSunday(false);
            s.setFirstShiftStart(LocalTime.of(8, 0));
            s.setFirstShiftEnd(LocalTime.of(14, 0));
            s.setSecondShiftStart(LocalTime.of(14, 0));
            s.setSecondShiftEnd(LocalTime.of(20, 0));
            return repo.save(s);
        });
    }

    public SalonSettingsDto get() {
        SalonSettings s = getOrCreate();
        return new SalonSettingsDto(
                s.isWorksSunday(),
                s.getFirstShiftStart(), s.getFirstShiftEnd(),
                s.getSecondShiftStart(), s.getSecondShiftEnd()
        );
    }

    public SalonSettingsDto update(SalonSettingsDto dto) {
        // minimalna validacija
        if (dto.getFirstShiftStart() == null || dto.getFirstShiftEnd() == null ||
                dto.getSecondShiftStart() == null || dto.getSecondShiftEnd() == null) {
            throw new IllegalArgumentException("Morate uneti početak i kraj obe smene.");
        }

        SalonSettings s = getOrCreate();
        s.setWorksSunday(dto.isWorksSunday());
        s.setFirstShiftStart(dto.getFirstShiftStart());
        s.setFirstShiftEnd(dto.getFirstShiftEnd());
        s.setSecondShiftStart(dto.getSecondShiftStart());
        s.setSecondShiftEnd(dto.getSecondShiftEnd());
        repo.save(s);

        return get();
    }
}
