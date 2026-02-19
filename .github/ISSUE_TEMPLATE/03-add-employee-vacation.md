---
name: Add Employee Vacation Feature
about: Implement proper multi-day vacation management for employees
title: '[FEATURE] Implement Employee Vacation Management'
labels: feature, high-priority, backend, frontend
assignees: ''
---

## 🎯 Feature Description

Implement a comprehensive vacation/time-off management system for employees. Currently, the Employee entity has a single `vacation` field (LocalDate) that stores only one vacation day, which is insufficient for real-world use.

## 🔍 Current State

### What Exists:
- `Employee.java` has a single `vacation: LocalDate` field (line 26 with comment "// vacationDate for now only 1")
- Frontend displays this single vacation date in employee list
- **Critical Gap:** Vacation date is NOT enforced in shift assignments or reservations

### What's Missing:
- ❌ Multi-day vacation period support
- ❌ Multiple vacation periods per employee
- ❌ Vacation validation in shift calendar
- ❌ Vacation validation in reservation booking
- ❌ Vacation request/approval workflow
- ❌ Vacation balance/allowance tracking

## ✅ Desired Features

### Phase 1 - Core Vacation Management (Must Have)
- [ ] Create `EmployeeVacation` entity to support vacation periods (start date, end date)
- [ ] Allow multiple vacation periods per employee
- [ ] Add CRUD endpoints for vacation management
- [ ] Integrate vacation validation in `ShiftOverrideService.getEffectiveShift()`
- [ ] Prevent shift assignments during vacation periods
- [ ] Prevent reservation bookings with employees on vacation
- [ ] Add frontend UI for managing employee vacations

### Phase 2 - Vacation Workflow (Should Have)
- [ ] Add vacation request status (PENDING, APPROVED, REJECTED)
- [ ] Implement vacation request approval process
- [ ] Send notifications for vacation requests/approvals
- [ ] Add vacation calendar view for managers

### Phase 3 - Advanced Features (Nice to Have)
- [ ] Track annual vacation allowance (e.g., 20 days per year)
- [ ] Calculate remaining vacation days
- [ ] Show vacation conflicts (multiple employees on same dates)
- [ ] Import/export vacation schedules
- [ ] Vacation statistics and reports

## 🔧 Implementation Plan

### Backend Changes

1. **Create New Entity:** `EmployeeVacation`
```java
@Entity
public class EmployeeVacation {
    @Id
    @GeneratedValue
    private Long id;
    
    @ManyToOne
    private Employee employee;
    
    private LocalDate startDate;
    private LocalDate endDate;
    private VacationStatus status; // PENDING, APPROVED, REJECTED
    private String notes;
    private LocalDateTime createdAt;
}
```

2. **Update Services:**
   - Modify `ShiftOverrideService.getEffectiveShift()` to check vacation periods
   - Add validation in `ReservationService` to prevent booking with employees on vacation
   - Create `VacationService` for vacation CRUD operations

3. **Add Controllers:**
   - `VacationController` with endpoints for CRUD operations

### Frontend Changes

1. **New Components:**
   - Vacation management form (add/edit vacation periods)
   - Vacation calendar view
   - Vacation list for each employee

2. **Update Existing Components:**
   - Employee form: Replace single vacation date with vacation periods
   - Shift calendar: Show vacation indicators
   - Reservation form: Disable employees on vacation

3. **New Services:**
   - `vacation.service.ts` for API communication

## 📎 Related Files

**Backend:**
- `/backend/demo/src/main/java/demo/demo/entity/Employee.java` (line 26)
- `/backend/demo/src/main/java/demo/demo/service/ShiftOverrideService.java`
- `/backend/demo/src/main/java/demo/demo/service/ReservationService.java`

**Frontend:**
- `/frontend/salon-app/src/app/pages/employees/employee-form/employee-form.ts`
- `/frontend/salon-app/src/app/pages/settings/shift-calendar/shift-calendar.ts`
- `/frontend/salon-app/src/app/pages/reservations/reservation-form/reservation-form.ts`

## 🏷️ Priority

**High** - Critical for business operations, currently vacation is not properly enforced

## 💡 Additional Context

### Database Migration
- Will need to migrate existing `employee.vacation` data to new `EmployeeVacation` table
- Consider adding database constraints to prevent overlapping vacation periods

### Business Rules to Consider
- Should vacations auto-approve or require manager approval?
- What's the minimum notice period for vacation requests?
- How to handle vacation conflicts in shift calendar?
- Should past vacation periods be editable?

### Testing Requirements
- Unit tests for vacation validation logic
- Integration tests for shift/reservation validation
- UI tests for vacation management workflow
