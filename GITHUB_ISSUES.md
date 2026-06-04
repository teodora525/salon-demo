# GitHub Issues for Salon Management System

This document contains detailed issue descriptions for the teodora525/salon-demo repository. Each issue includes context, acceptance criteria, and technical details to help with implementation.

---

## Issue 1: Fix Shift Bug

### Title
🐛 Fix Shift Assignment and Validation Bug

### Description
There appears to be a bug in the shift management system that affects employee scheduling. Investigation needed to identify and resolve the issue.

### Context
The shift management system uses:
- Weekly shift templates (`ShiftAssignment` entity)
- Daily overrides (`ShiftOverride` entity)
- Effective shift resolution in `ShiftOverrideService.getEffectiveShift()`

### Technical Details
**Affected Components:**
- Backend: `demo.demo.service.ShiftOverrideService`
- Backend: `demo.demo.service.ShiftAssignmentService`
- Backend: `demo.demo.controller.ShiftAssignmentController`
- Backend: `demo.demo.controller.ShiftOverrideController`
- Frontend: `/frontend/salon-app/src/app/pages/settings/shift-settings/`

### Steps to Reproduce
1. [To be filled in with specific steps when bug is identified]

### Expected Behavior
- Shift assignments should be correctly saved and retrieved
- Weekly templates should work consistently
- Daily overrides should take precedence over weekly templates
- No conflicts or data inconsistencies

### Acceptance Criteria
- [ ] Bug identified and documented
- [ ] Root cause analysis completed
- [ ] Fix implemented and tested
- [ ] Regression tests added to prevent recurrence
- [ ] Documentation updated if needed

### Priority
🔴 High

---

## Issue 2: Fix Employee Assignment Shift Calendar

### Title
🐛 Fix Employee Assignment in Shift Calendar View

### Description
The shift calendar interface needs fixes to properly display and manage employee shift assignments. Issues may include incorrect date calculations, UI glitches, or data synchronization problems.

### Context
The shift calendar is a visual monthly calendar that allows:
- Viewing employee shifts for specific dates
- Creating/editing daily shift overrides
- Bulk operations with Shift+Click range selection
- Visual distinction between weekly templates and overrides

### Technical Details
**Affected Components:**
- Frontend: `/frontend/salon-app/src/app/pages/settings/shift-calendar/`
  - `shift-calendar.component.ts`
  - `shift-calendar.component.html`
  - `shift-calendar.component.css`
- Backend: `demo.demo.controller.ShiftOverrideController`
- Services: `frontend/salon-app/src/app/services/shift-overrides.service.ts`

**Current Features:**
- Monthly calendar grid display
- Employee selector dropdown
- Shift type selector (FIRST, SECOND, BOTH, OFF)
- Range selection with Shift key
- Respects salon working hours

### Potential Issues to Investigate
- Date/time zone handling inconsistencies
- Calendar rendering edge cases (month boundaries, leap years)
- Shift override synchronization between frontend and backend
- Visual indicators for override vs. template shifts
- Range selection edge cases

### Expected Behavior
- Calendar accurately displays all employee shifts
- Date selection works correctly across month boundaries
- Shift updates save and display immediately
- Clear visual distinction between templates and overrides
- No UI freezing or performance issues

### Acceptance Criteria
- [ ] All calendar display bugs fixed
- [ ] Employee assignment correctly syncs with backend
- [ ] Range selection works reliably
- [ ] Visual indicators are accurate and clear
- [ ] Manual testing completed for edge cases
- [ ] User documentation updated with any workflow changes

### Priority
🟡 Medium-High

---

## Issue 3: Add Vacation Management for Employees

### Title
✨ Implement Multi-Day Vacation Management for Employees

### Description
Enhance the employee management system to support vacation/time-off requests with date ranges. Currently, the system only supports a single vacation start date per employee. Need to implement a comprehensive vacation management system that prevents bookings on employee non-working days.

### Context
**Current Implementation:**
- `Employee` entity has single `vacation: LocalDate` field (stores only one vacation start date)
- Comment indicates: "datum kada kreće na godišnji (za sad 1 dan)" - currently limited to 1 day
- Also has `slava: LocalDate` for cultural holiday
- Shift system can mark individual days as OFF via `ShiftOverride`
- Reservation validation in `ReservationService.ensureWithinEmployeeShift()` prevents bookings on OFF days

### Proposed Solution
Implement a new vacation management system with:

1. **New Entity: `EmployeeVacation`**
   - `id: Long`
   - `employee: Employee` (ManyToOne)
   - `startDate: LocalDate`
   - `endDate: LocalDate`
   - `type: VacationType` (ANNUAL_LEAVE, SICK_LEAVE, SLAVA, OTHER)
   - `status: VacationStatus` (PENDING, APPROVED, REJECTED)
   - `notes: String`

2. **Database Layer**
   - Repository with queries to find overlapping vacations
   - Find active vacations for date range

3. **Business Logic**
   - Vacation request validation (no overlapping periods)
   - Approval workflow
   - Automatic shift override creation when vacation is approved
   - Bulk creation of OFF shifts for vacation date range

4. **REST API**
   - `POST /api/employees/{id}/vacations` - Request vacation
   - `GET /api/employees/{id}/vacations` - List employee vacations
   - `PUT /api/vacations/{id}/approve` - Approve vacation
   - `PUT /api/vacations/{id}/reject` - Reject vacation
   - `DELETE /api/vacations/{id}` - Cancel vacation request

5. **Frontend UI**
   - Vacation request form in employee details page
   - Calendar view showing vacation periods
   - Approval interface for salon owner
   - Visual indicators on shift calendar for vacation days

### Technical Details
**Files to Create:**
- Backend: `demo.demo.domain.EmployeeVacation`
- Backend: `demo.demo.repository.EmployeeVacationRepository`
- Backend: `demo.demo.service.EmployeeVacationService`
- Backend: `demo.demo.controller.EmployeeVacationController`
- Frontend: `frontend/salon-app/src/app/models/employee-vacation.model.ts`
- Frontend: `frontend/salon-app/src/app/services/employee-vacation.service.ts`
- Frontend: `frontend/salon-app/src/app/pages/employees/vacation-management/` (new component)

**Files to Modify:**
- Backend: `demo.demo.service.ReservationService` - check for vacations during validation
- Backend: `demo.demo.domain.Employee` - add `@OneToMany` relationship to vacations
- Frontend: Employee pages to include vacation management UI

### Acceptance Criteria
- [ ] New `EmployeeVacation` entity created with proper relationships
- [ ] Vacation request and approval workflow implemented
- [ ] Automatic shift override creation when vacation approved
- [ ] Reservation validation prevents bookings during employee vacations
- [ ] Frontend UI for vacation request and management
- [ ] Calendar visualization shows vacation periods
- [ ] Unit tests for vacation service logic
- [ ] Integration tests for vacation workflow
- [ ] User documentation updated

### Priority
🟡 Medium

---

## Issue 4: SMS Reminder - Comprehensive Testing Required

### Title
🧪 Comprehensive Testing for SMS Reminder System

### Description
The SMS reminder functionality is implemented but requires extensive testing to ensure reliability in production. Need to verify integration with SMS gateway, handle edge cases, and implement monitoring.

### Context
**Current Implementation:**
- `SmsService` sends reminders via HTTP POST to external SMS gateway
- `SmsReminderScheduler` runs every 5 minutes to find and send reminders
- Reminders sent 24 hours before appointments
- Uses `@Scheduled` annotation with Spring scheduling
- Configuration via `application.properties`:
  - `sms.enabled=true`
  - `sms.gateway.baseUrl=http://192.168.0.50:8080`
  - `sms.gateway.token=studioIvanaKikaSmsSender`

**Technical Details:**
- Backend: `demo.demo.service.SmsService`
- Backend: `demo.demo.service.SmsReminderScheduler`
- Backend: `demo.demo.repository.ReservationRepository.findForSmsReminder()`
- Field: `Reservation.smsReminderSent` (boolean flag)

### Testing Requirements

#### 1. Unit Tests
- [ ] `SmsService.sendReminder()` with valid phone numbers
- [ ] `SmsService.normalizePhone()` handles various formats (06x/xxx-xxxx, +381, etc.)
- [ ] `SmsService.buildMessage()` generates correct Serbian message
- [ ] `SmsReminderScheduler.sendScheduledReminders()` logic
- [ ] Repository query `findForSmsReminder()` with various date ranges

#### 2. Integration Tests
- [ ] End-to-end reminder sending for scheduled reservation
- [ ] SMS gateway connection success/failure handling
- [ ] Proper `smsReminderSent` flag update
- [ ] Multiple reservations scheduled at same time
- [ ] Scheduler behavior across application restarts
- [ ] Time zone handling (ensure 24h calculation is correct)

#### 3. Edge Cases & Error Handling
- [ ] Missing phone number (should skip)
- [ ] Invalid phone number format
- [ ] SMS gateway timeout/unavailability
- [ ] SMS gateway returns error response
- [ ] Reservation canceled after reminder scheduled but before sent
- [ ] Reservation time changed after reminder sent
- [ ] Clock drift / system time changes
- [ ] Duplicate prevention (same reservation, multiple scheduler runs)

#### 4. Performance Testing
- [ ] High volume: 100+ reminders in same time window
- [ ] Rate limiting if SMS gateway has limits
- [ ] Database query performance for large reservation datasets
- [ ] Memory usage during bulk sends

#### 5. Configuration Testing
- [ ] `sms.enabled=false` disables all SMS sending
- [ ] Invalid gateway URL handling
- [ ] Invalid/expired authentication token
- [ ] Different gateway configurations

#### 6. Monitoring & Logging
- [ ] Add structured logging for each SMS attempt
- [ ] Log success/failure with timestamp and reservation ID
- [ ] Add metrics/counters for monitoring:
  - Total reminders sent
  - Failed sends
  - SMS gateway errors
  - Average send time
- [ ] Alert mechanism for repeated failures

#### 7. Manual/Production Testing
- [ ] Test with real SMS gateway in staging environment
- [ ] Verify actual SMS delivery
- [ ] Confirm message formatting on mobile devices
- [ ] Test with various phone carriers
- [ ] Verify 24-hour timing is accurate in production

### Acceptance Criteria
- [ ] Comprehensive unit test suite (>80% coverage for SMS-related code)
- [ ] Integration tests for happy path and failure scenarios
- [ ] All edge cases documented and tested
- [ ] Error handling and retry logic implemented
- [ ] Monitoring and logging infrastructure in place
- [ ] Manual testing checklist completed
- [ ] Production readiness review passed
- [ ] Rollback plan documented

### Priority
🔴 High - Testing required before production deployment

---

## Issue 5: Send Confirmation Link via SMS Reminder

### Title
✨ Add Booking Confirmation Link to SMS Reminders

### Description
Enhance the SMS reminder system to include a confirmation link that allows clients to confirm or cancel their appointments directly from the SMS message.

### Context
**Current SMS Format:**
```
Podsetnik: imate zakazan termin sutra u [HH:MM]. Vidimo se!
```

**Proposed Enhanced Format:**
```
Podsetnik: imate zakazan termin sutra u [HH:MM]. 
Potvrdite: [link]
Vidimo se!
```

The confirmation link should:
- Be short and mobile-friendly
- Direct to a simple confirmation page (no login required)
- Allow client to CONFIRM or CANCEL appointment
- Be secure (one-time use token)
- Expire after 24 hours or after appointment time

### Proposed Implementation

#### 1. Confirmation Token System
- Generate unique, cryptographically secure token for each reservation
- Store token with expiration in database
- Associate token with specific reservation

**New Entity: `ReservationConfirmationToken`**
```java
- id: Long
- reservation: Reservation (OneToOne)
- token: String (UUID)
- createdAt: LocalDateTime
- expiresAt: LocalDateTime
- used: boolean
- clientAction: ConfirmationAction (CONFIRMED, CANCELED, null)
```

#### 2. Backend Changes
- Generate token when creating/updating reservation
- API endpoint to validate and use token:
  - `GET /api/confirm/{token}` - Get reservation details
  - `POST /api/confirm/{token}/confirm` - Confirm appointment
  - `POST /api/confirm/{token}/cancel` - Cancel appointment
- Update `SmsService.buildMessage()` to include confirmation URL
- Token cleanup job to remove expired tokens

#### 3. Frontend Changes
- New confirmation page (public, no auth required)
  - Simple UI showing appointment details
  - CONFIRM and CANCEL buttons
  - Success/error messages
  - Handles expired/invalid tokens
- Mobile-responsive design
- Multi-language support (Serbian/English)

#### 4. SMS Message Update
```java
// SmsService.java
String msg = String.format(
    "Podsetnik: imate zakazan termin sutra u %s.\nPotvrdite: %s\nVidimo se!",
    time,
    confirmationUrl
);
```

#### 5. URL Shortening (Optional)
- Consider URL shortening service to keep SMS compact
- Or use subdomain like `confirm.salon.com/ABC123`

### Technical Details
**Files to Create:**
- Backend: `demo.demo.domain.ReservationConfirmationToken`
- Backend: `demo.demo.repository.ReservationConfirmationTokenRepository`
- Backend: `demo.demo.service.ReservationConfirmationService`
- Backend: `demo.demo.controller.ReservationConfirmationController`
- Frontend: `frontend/salon-app/src/app/pages/public/reservation-confirm/` (new public component)
- Frontend: `frontend/salon-app/src/app/services/reservation-confirmation.service.ts`

**Files to Modify:**
- Backend: `demo.demo.service.SmsService` - update message format
- Backend: `demo.demo.service.ReservationService` - generate tokens
- Frontend: `app-routing.module.ts` - add public route

**Configuration:**
- Add `app.baseUrl` to application.properties for URL generation
- Add token expiration configuration (default 24 hours)

### Security Considerations
- [ ] Use cryptographically secure random tokens (UUID v4 or better)
- [ ] Implement rate limiting on confirmation endpoints
- [ ] Add CSRF protection
- [ ] Validate token hasn't been used already
- [ ] Check token expiration
- [ ] Log all confirmation actions for audit trail
- [ ] Consider adding CAPTCHA for cancel action

### Acceptance Criteria
- [ ] Token generation system implemented
- [ ] Confirmation endpoints functional
- [ ] Public confirmation page created and tested
- [ ] SMS message updated with confirmation link
- [ ] Token expiration and cleanup implemented
- [ ] Security measures in place
- [ ] Mobile-responsive UI tested
- [ ] Integration tests for confirmation flow
- [ ] User acceptance testing completed
- [ ] Documentation updated

### Priority
🟡 Medium - Enhancement to existing SMS feature

### Dependencies
- Requires Issue #4 (SMS Reminder Testing) to be completed first
- SMS gateway must support longer messages or multiple messages

---

## Issue 6: Fix DNS Error

### Title
🔧 Fix DNS/Network Configuration Issues

### Description
Resolve DNS errors or network configuration issues affecting the application's connectivity. This may involve frontend-to-backend communication, SMS gateway connectivity, or database connections.

### Potential Issues to Investigate

#### 1. CORS Configuration
**Current Settings:**
- Backend allows origin: `http://localhost:4200`
- Configuration in multiple controllers with `@CrossOrigin` annotation
- Global CORS config in `CorsConfig.java`

**Potential Issues:**
- [ ] Production domain not whitelisted
- [ ] HTTPS vs HTTP mismatches
- [ ] Wildcard origins needed for multiple environments

**Files to Check:**
- `backend/demo/src/main/java/demo/demo/config/CorsConfig.java`
- All controller files with `@CrossOrigin` annotations

#### 2. SMS Gateway Network Configuration
**Current Settings:**
```properties
sms.gateway.baseUrl=http://192.168.0.50:8080
```

**Potential Issues:**
- [ ] Local IP address (192.168.0.50) not reachable in production
- [ ] No DNS name configured for SMS gateway
- [ ] Gateway port blocked by firewall
- [ ] Gateway requires VPN or specific network access

**Recommendations:**
- Use DNS hostname instead of IP address
- Configure environment-specific values
- Add connection timeout handling
- Implement health check endpoint

#### 3. Database Connection
**Current Settings:**
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/salon-app
```

**Potential Issues:**
- [ ] Localhost reference won't work in containerized/cloud environments
- [ ] No environment-specific configuration
- [ ] Missing connection pooling configuration
- [ ] No SSL/TLS configuration for production

**Recommendations:**
- Use environment variables for database URL
- Configure connection pooling (HikariCP)
- Add production database SSL settings
- Implement database health checks

#### 4. Backend Server Configuration
**Current Settings:**
```properties
server.port=8080
```

**Potential Issues:**
- [ ] Port conflicts in deployment environment
- [ ] No server name/domain configuration
- [ ] Missing reverse proxy configuration (if using nginx/Apache)
- [ ] No SSL/HTTPS configuration

#### 5. Frontend API Base URL
**Potential Issues:**
- [ ] Hardcoded API endpoints
- [ ] No environment-specific configuration
- [ ] Missing proxy configuration for development

**Need to Check:**
- Search for environment configuration files
- API service base URL configuration
- Build-time vs runtime configuration

### Recommended Solutions

#### 1. Environment-Specific Configuration
Create profile-based configuration:

**application.properties** (development - keep as is)
**application-production.properties** (new file):
```properties
# Database
spring.datasource.url=jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:salon-app}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD}

# Server
server.port=${SERVER_PORT:8080}

# SMS Gateway
sms.gateway.baseUrl=${SMS_GATEWAY_URL:http://sms.example.com}
sms.gateway.token=${SMS_GATEWAY_TOKEN}

# CORS
app.cors.allowed-origins=${CORS_ORIGINS:https://salon.example.com}
```

#### 2. Update CORS Configuration
Make CORS configurable from properties file instead of hardcoded values.

#### 3. Add Health Check Endpoints
```java
@RestController
@RequestMapping("/api/health")
public class HealthController {
    @GetMapping
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
    
    @GetMapping("/sms")
    public Map<String, String> smsHealth() {
        // Test SMS gateway connectivity
    }
    
    @GetMapping("/db")
    public Map<String, String> dbHealth() {
        // Test database connectivity
    }
}
```

#### 4. Frontend Environment Configuration
Create environment files for Angular:
- `environment.development.ts`
- `environment.production.ts`

With configurable API base URL:
```typescript
export const environment = {
  production: true,
  apiUrl: 'https://api.salon.example.com'
};
```

### Investigation Steps
1. [ ] Review application logs for DNS-related errors
2. [ ] Test connectivity to all external services (DB, SMS gateway)
3. [ ] Review CORS errors in browser console
4. [ ] Test in different environments (dev, staging, production)
5. [ ] Document current network architecture
6. [ ] Identify specific DNS error messages/stack traces

### Acceptance Criteria
- [ ] Specific DNS error identified and documented
- [ ] Root cause analysis completed
- [ ] Environment-specific configuration implemented
- [ ] CORS configuration updated for all environments
- [ ] SMS gateway connectivity verified
- [ ] Database connectivity verified
- [ ] Health check endpoints implemented
- [ ] All network errors resolved
- [ ] Deployment documentation updated
- [ ] Environment setup guide created

### Priority
🔴 High - May block production deployment

### Additional Information Needed
Please provide:
1. Specific DNS error message/stack trace
2. Environment where error occurs (development, staging, production)
3. Network architecture diagram
4. Current deployment setup

---

## Additional Improvement Suggestions

Based on codebase analysis, here are additional issues that could improve the system:

### Issue 7: Implement Automated Birthday SMS to Clients

**Title:** ✨ Send Birthday SMS Greetings to Clients

**Description:**
Add automated SMS sending to wish clients happy birthday. Currently noted as TODO in Issue #8 but not implemented.

**Implementation:**
- Add scheduled job to check for birthdays daily
- Send personalized birthday message
- Track sent birthday SMS to avoid duplicates
- Make message template configurable

**Priority:** 🟢 Low - Nice to have feature

---

### Issue 8: Enhance Reporting System

**Title:** 📊 Implement Comprehensive Reporting System

**Description:**
Expand reporting capabilities beyond current KPI dashboard. Issue #7 in GitHub mentions needed reports but not fully implemented.

**Required Reports (from Issue #7):**
- Canceled appointments report
- Scheduled appointments report
- Monthly revenue by salon (with filters: month, employee, service, product)
- Payment method tracking (cash vs card)
- Employee performance reports
- PDF export for all reports

**Files to Create/Modify:**
- Backend: New report DTOs and queries
- Backend: `ReportController` enhancement
- Frontend: New report components for each report type

**Priority:** 🟡 Medium - Business intelligence requirement

---

### Issue 9: Add Client Service History View

**Title:** ✨ Implement Client Service History Page

**Description:**
Create detailed view of client's complete service and product history. Mentioned in closed Issue #6.

**Features:**
- Table showing all services and products client received
- Date of each appointment
- Employee who served the client
- Filterable and sortable
- Accessible from client details page

**Priority:** 🟡 Medium - Client relationship management

---

### Issue 10: Add Security and Authentication

**Title:** 🔒 Implement Authentication and Authorization

**Description:**
Currently, Spring Security is commented out in pom.xml. Need to implement proper authentication and role-based access control.

**Requirements:**
- User authentication (login/logout)
- Role-based authorization (OWNER, EMPLOYEE, CLIENT)
- JWT token-based authentication
- Password security (encryption, complexity rules)
- Session management
- Protect API endpoints

**Files Affected:**
- Backend: `pom.xml` - uncomment Spring Security
- Backend: New security configuration classes
- Backend: User/Role entities
- Frontend: Login page, auth service, route guards

**Priority:** 🔴 Critical - Required for production

---

### Issue 11: Add API Documentation

**Title:** 📚 Generate Comprehensive API Documentation

**Description:**
Add API documentation using Swagger/OpenAPI for better developer experience and API discoverability.

**Implementation:**
- Add springdoc-openapi-ui dependency
- Configure Swagger UI
- Add API annotations to controllers
- Document all endpoints, parameters, responses
- Add example requests/responses

**Priority:** 🟢 Low - Developer experience improvement

---

### Issue 12: Implement Database Migrations

**Title:** 🗄️ Add Database Migration Management

**Description:**
Currently using `spring.jpa.hibernate.ddl-auto=update` which is not recommended for production. Implement proper database migration management.

**Recommendations:**
- Add Flyway or Liquibase dependency
- Create migration scripts for existing schema
- Version control all database changes
- Test migrations in CI/CD pipeline

**Priority:** 🟡 Medium - Production readiness

---

### Issue 13: Add Input Validation and Error Handling

**Title:** ✅ Implement Comprehensive Input Validation

**Description:**
Add consistent input validation across all endpoints and improve error handling.

**Requirements:**
- Bean validation annotations on DTOs
- Custom validators for business rules
- Consistent error response format
- Field-level error messages
- Frontend validation matching backend rules

**Priority:** 🟡 Medium - Data integrity and UX

---

### Issue 14: Implement Backup and Recovery

**Title:** 💾 Add Database Backup and Recovery Procedures

**Description:**
Implement automated database backups and document recovery procedures.

**Requirements:**
- Automated daily backups
- Backup verification
- Retention policy (daily, weekly, monthly)
- Documented recovery procedures
- Test recovery process regularly

**Priority:** 🟡 Medium - Business continuity

---

### Issue 15: Add Logging and Monitoring

**Title:** 📊 Implement Centralized Logging and Monitoring

**Description:**
Add comprehensive logging and monitoring infrastructure.

**Implementation:**
- Structured logging (JSON format)
- Log levels configuration per environment
- Centralized log aggregation (ELK stack or similar)
- Application performance monitoring (APM)
- Error tracking (Sentry or similar)
- Business metrics dashboard

**Priority:** 🟡 Medium - Operational excellence

---

## Issue Summary

| # | Title | Priority | Type |
|---|-------|----------|------|
| 1 | Fix Shift Bug | 🔴 High | Bug |
| 2 | Fix Employee Assignment Shift Calendar | 🟡 Medium-High | Bug |
| 3 | Add Vacation Management for Employees | 🟡 Medium | Feature |
| 4 | SMS Reminder - Comprehensive Testing | 🔴 High | Testing |
| 5 | Send Confirmation Link via SMS | 🟡 Medium | Feature |
| 6 | Fix DNS Error | 🔴 High | Bug/Config |
| 7 | Birthday SMS to Clients | 🟢 Low | Feature |
| 8 | Enhance Reporting System | 🟡 Medium | Feature |
| 9 | Client Service History View | 🟡 Medium | Feature |
| 10 | Security and Authentication | 🔴 Critical | Security |
| 11 | API Documentation | 🟢 Low | Documentation |
| 12 | Database Migrations | 🟡 Medium | Infrastructure |
| 13 | Input Validation | 🟡 Medium | Quality |
| 14 | Backup and Recovery | 🟡 Medium | Infrastructure |
| 15 | Logging and Monitoring | 🟡 Medium | Operations |

---

## Priority Legend
- 🔴 **Critical/High**: Must be addressed soon, blocks production or critical functionality
- 🟡 **Medium**: Should be addressed, improves functionality or user experience
- 🟢 **Low**: Nice to have, can be scheduled for future iterations

## How to Use This Document

1. **Review each issue** and adjust details based on actual requirements
2. **Create GitHub issues** by copying the content from each section
3. **Add labels** appropriate to your project (bug, feature, enhancement, etc.)
4. **Assign** issues to team members
5. **Set milestones** for release planning
6. **Link related issues** using GitHub's issue references

---

*Document created: 2026-02-19*
*Repository: teodora525/salon-demo*
*Last updated: 2026-02-19*
