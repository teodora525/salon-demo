package demo.demo.service;

import demo.demo.domain.ShiftAssignment;
import demo.demo.domain.ShiftDefinition;
import demo.demo.domain.ShiftOverride;
import demo.demo.domain.enums.ShiftType;
import demo.demo.dto.ShiftDefinitionRequest;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.ShiftAssignmentRepository;
import demo.demo.repository.ShiftDefinitionRepository;
import demo.demo.repository.ShiftOverrideRepository;
import demo.demo.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ShiftDefinitionService {

    private static final String DEFAULT_COLOR = "#3b82f6";

    private final ShiftDefinitionRepository shiftDefinitionRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ShiftOverrideRepository shiftOverrideRepository;

    @Transactional
    public List<ShiftDefinition> listDefinitions() {
        UUID salonId = TenantContext.requireCurrentSalonId();
        List<ShiftDefinition> list = shiftDefinitionRepository
                .findBySalonIdAndActiveTrueOrderBySortOrderAscStartTimeAscNameAsc(salonId);

        if (list.isEmpty()) {
            seedDefaultsForSalon(salonId);
            list = shiftDefinitionRepository
                    .findBySalonIdAndActiveTrueOrderBySortOrderAscStartTimeAscNameAsc(salonId);
        }
        return list;
    }

    @Transactional
    public ShiftDefinition create(ShiftDefinitionRequest req) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        validateRequest(req);

        List<ShiftDefinition> existing = shiftDefinitionRepository
                .findBySalonIdAndActiveTrueOrderBySortOrderAscStartTimeAscNameAsc(salonId);
        int nextOrder = existing.stream()
                .mapToInt(ShiftDefinition::getSortOrder)
                .max()
                .orElse(0) + 1;

        ShiftDefinition def = new ShiftDefinition();
        def.setSalonId(salonId);
        def.setName(req.getName().trim());
        def.setShiftType(ShiftType.CUSTOM);
        def.setStartTime(req.getStartTime());
        def.setEndTime(req.getEndTime());
        def.setColor(normalizeColor(req.getColor()));
        def.setSortOrder(nextOrder);
        def.setActive(true);

        return shiftDefinitionRepository.save(def);
    }

    @Transactional
    public ShiftDefinition update(UUID id, ShiftDefinitionRequest req) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        validateRequest(req);

        ShiftDefinition def = shiftDefinitionRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("ShiftDefinition", id));

        def.setName(req.getName().trim());
        def.setStartTime(req.getStartTime());
        def.setEndTime(req.getEndTime());
        def.setColor(normalizeColor(req.getColor()));

        return shiftDefinitionRepository.save(def);
    }

    @Transactional
    public void delete(UUID id) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        ShiftDefinition def = shiftDefinitionRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("ShiftDefinition", id));

        // Preserve working hours on any assignments/overrides referencing this template by converting them to custom times
        List<ShiftAssignment> referencingAssignments =
                shiftAssignmentRepository.findBySalonIdAndShiftDefinitionId(salonId, id);
        for (ShiftAssignment a : referencingAssignments) {
            a.setShiftDefinition(null);
            a.setShiftType(ShiftType.CUSTOM);
            a.setCustomStartTime(def.getStartTime());
            a.setCustomEndTime(def.getEndTime());
        }
        if (!referencingAssignments.isEmpty()) {
            shiftAssignmentRepository.saveAll(referencingAssignments);
        }

        List<ShiftOverride> referencingOverrides =
                shiftOverrideRepository.findBySalonIdAndShiftDefinitionId(salonId, id);
        for (ShiftOverride o : referencingOverrides) {
            o.setShiftDefinition(null);
            o.setShiftType(ShiftType.CUSTOM);
            o.setCustomStartTime(def.getStartTime());
            o.setCustomEndTime(def.getEndTime());
        }
        if (!referencingOverrides.isEmpty()) {
            shiftOverrideRepository.saveAll(referencingOverrides);
        }

        shiftDefinitionRepository.delete(def);
    }

    private void seedDefaultsForSalon(UUID salonId) {
        ShiftDefinition first = new ShiftDefinition();
        first.setSalonId(salonId);
        first.setName("Prva smena");
        first.setShiftType(ShiftType.FIRST_SHIFT);
        first.setStartTime(LocalTime.of(8, 0));
        first.setEndTime(LocalTime.of(14, 0));
        first.setColor("#3b82f6");
        first.setSortOrder(1);
        first.setActive(true);
        shiftDefinitionRepository.save(first);

        ShiftDefinition second = new ShiftDefinition();
        second.setSalonId(salonId);
        second.setName("Druga smena");
        second.setShiftType(ShiftType.SECOND_SHIFT);
        second.setStartTime(LocalTime.of(14, 0));
        second.setEndTime(LocalTime.of(20, 0));
        second.setColor("#10b981");
        second.setSortOrder(2);
        second.setActive(true);
        shiftDefinitionRepository.save(second);
    }

    private void validateRequest(ShiftDefinitionRequest req) {
        if (req.getName() == null || req.getName().trim().isEmpty()) {
            throw new BusinessRuleException("Naziv smene je obavezan.");
        }
        if (req.getName().trim().length() > 60) {
            throw new BusinessRuleException("Naziv smene može imati najviše 60 karaktera.");
        }
        if (req.getStartTime() == null || req.getEndTime() == null) {
            throw new BusinessRuleException("Početak i kraj smene su obavezni.");
        }
        if (!req.getStartTime().isBefore(req.getEndTime())) {
            throw new BusinessRuleException("Početak smene mora biti pre kraja smene.");
        }
    }

    private String normalizeColor(String color) {
        if (color == null || color.isBlank()) {
            return DEFAULT_COLOR;
        }
        String trimmed = color.trim();
        return trimmed.length() <= 20 ? trimmed : DEFAULT_COLOR;
    }
}
