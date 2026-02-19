# 📋 Salon Management System - Issues & Improvements Tracker

This document tracks known issues, bugs, and planned improvements for the Salon Management System. Each issue includes a description, priority, and technical context to facilitate resolution.

---

## 🔴 Critical Issues

### 1. Fix Shift Bug
**Priority:** High  
**Component:** Employee Management / Shift Assignment  
**Status:** Open

**Description:**  
There is a reported bug in the shift management system that affects how shifts are assigned or displayed to employees.

**Technical Context:**
- Shift system uses three types: `FIRST`, `SECOND`, and `OFF`
- Managed by `ShiftAssignmentService` and `ShiftAssignmentController`
- Database constraint: unique shift assignment per employee per day
- Files involved:
  - Backend: `/backend/demo/src/main/java/demo/demo/service/ShiftAssignmentService.java`
  - Backend: `/backend/demo/src/main/java/demo/demo/domain/ShiftAssignment.java`
  - Backend: `/backend/demo/src/main/java/demo/demo/controller/ShiftAssignmentController.java`

**Possible Issues to Investigate:**
- Shift assignment conflicts or duplicate entries
- Shift override logic not working correctly
- Data validation issues when creating or updating shifts
- Timezone-related issues with shift times
- Race conditions when multiple shifts are assigned simultaneously

**Acceptance Criteria:**
- [ ] Identify and document the specific shift bug
- [ ] Create unit tests that reproduce the issue
- [ ] Implement fix with minimal code changes
- [ ] Verify fix doesn't break existing shift functionality
- [ ] Update relevant documentation

---

### 2. Fix Employee Assignment Shift Calendar
**Priority:** High  
**Component:** Employee Management / Calendar UI  
**Status:** Open

**Description:**  
The shift calendar that displays employee assignments has issues preventing correct visualization or interaction with shift data.

**Technical Context:**
- Frontend calendar component for visualizing shifts
- Integrates with `ShiftAssignmentService` API
- Displays daily, weekly, or monthly shift schedules
- Files involved:
  - Frontend: `/frontend/salon-app/src/app/pages/employees/` (shift calendar components)
  - Backend API: `/api/employees/*/shifts` endpoints

**Possible Issues to Investigate:**
- Calendar not displaying shifts correctly
- Date range or timezone issues
- Incorrect mapping of shift types to visual representation
- Performance issues with large datasets
- UI/UX issues with shift selection or editing
- Data synchronization between frontend and backend

**Acceptance Criteria:**
- [ ] Identify specific calendar display issues
- [ ] Fix calendar rendering and data binding
- [ ] Ensure proper date/time handling
- [ ] Test with various shift scenarios (single, multiple, overlapping)
- [ ] Verify calendar is responsive and performant

---

### 6. Fix DNS Error
**Priority:** High  
**Component:** Infrastructure / Deployment  
**Status:** Open

**Description:**  
There is a DNS-related error affecting the application's accessibility or service communication.

**Technical Context:**
- No Docker/deployment configuration files currently in repository
- Backend runs on `http://localhost:8080` by default
- Frontend runs on `http://localhost:4200` by default
- SMS service configured to use: `http://192.168.0.50:8080`
- PostgreSQL database connection configured in `application.properties`

**Possible Issues to Investigate:**
- DNS resolution failures when deploying to production
- Hardcoded IP addresses causing connectivity issues
- CORS configuration issues between frontend and backend
- SMS gateway connectivity issues (hardcoded IP: `192.168.0.50:8080`)
- Database connection string issues
- Missing environment-specific configuration

**Acceptance Criteria:**
- [ ] Identify the specific DNS error and its context
- [ ] Document the current deployment architecture
- [ ] Implement proper DNS configuration
- [ ] Use environment variables for URLs instead of hardcoded values
- [ ] Add deployment configuration files (Docker, docker-compose, etc.)
- [ ] Test in development, staging, and production environments

---

## 🟡 High Priority Features

### 3. Add Vacation Management for Employees
**Priority:** High  
**Component:** Employee Management  
**Status:** Open

**Description:**  
Implement a vacation/time-off management system that prevents employees from being scheduled on days they have requested off or are on vacation.

**Technical Context:**
- Current system only has shift types: `FIRST`, `SECOND`, `OFF`
- No dedicated vacation or leave management system exists
- Would need integration with shift assignment and reservation systems
- Files to create/modify:
  - New entity: `EmployeeVacation` or `TimeOff`
  - New service: `VacationService`
  - New controller: `VacationController`
  - Update: `ShiftAssignmentService` to check for vacation conflicts
  - Update: `ReservationService` to validate employee availability

**Implementation Requirements:**
- [ ] Create `EmployeeVacation` entity with fields:
  - Employee reference
  - Start date
  - End date
  - Vacation type (vacation, sick leave, personal day, etc.)
  - Status (pending, approved, rejected)
  - Reason/notes
- [ ] Create vacation request and approval workflow
- [ ] Integrate with shift assignment to prevent scheduling on vacation days
- [ ] Integrate with reservation system to prevent booking with vacationing employees
- [ ] Add validation to prevent conflicting vacation requests
- [ ] Create UI for employees to request time off
- [ ] Create UI for managers to approve/reject requests
- [ ] Add calendar view showing employee vacations
- [ ] Send notifications when vacation is requested/approved/rejected

**Acceptance Criteria:**
- [ ] Employees can request vacation days
- [ ] Managers can approve or reject vacation requests
- [ ] System prevents shift assignments during approved vacation periods
- [ ] System prevents client reservations with employees on vacation
- [ ] Vacation data is properly persisted and validated
- [ ] UI clearly shows vacation periods on calendars

---

### 4. SMS Reminder System Testing
**Priority:** High  
**Component:** SMS / Notifications  
**Status:** Open - Needs Comprehensive Testing

**Description:**  
The SMS reminder system is implemented but requires extensive testing to ensure reliability, proper message delivery, error handling, and edge case coverage.

**Technical Context:**
- Implemented in: `/backend/demo/src/main/java/demo/demo/service/SmsService.java`
- Uses external SMS gateway at: `http://192.168.0.50:8080/send`
- Authorization: `studioIvanaKikaSmsSender`
- Configuration in: `application.properties`
  - `sms.enabled=true`
  - `sms.gateway.url=http://192.168.0.50:8080/send`
  - `sms.gateway.authorization=studioIvanaKikaSmsSender`

**Testing Requirements:**
- [ ] **Unit Tests:**
  - Phone number normalization (remove spaces, dashes, format correctly)
  - Message formatting with reservation details
  - Error handling for network failures
  - Mock SMS gateway responses
- [ ] **Integration Tests:**
  - End-to-end SMS sending flow
  - Integration with reservation system
  - Testing with actual SMS gateway (staging environment)
- [ ] **Edge Cases to Test:**
  - Invalid phone numbers (too short, too long, invalid format)
  - Empty or null phone numbers
  - Network timeout scenarios
  - SMS gateway unavailable/down
  - Rate limiting and throttling
  - Special characters in messages (Serbian language support)
  - Long messages (character limits)
  - Multiple simultaneous SMS sends
- [ ] **Configuration Tests:**
  - SMS disabled mode (`sms.enabled=false`)
  - Invalid gateway URLs
  - Missing authorization tokens
  - Environment variable overrides
- [ ] **Performance Tests:**
  - Sending bulk reminders (100+ reservations)
  - Concurrent SMS requests
  - Memory and resource usage

**Additional Improvements:**
- [ ] Implement retry logic for failed SMS sends
- [ ] Add SMS delivery status tracking
- [ ] Create SMS history/log table
- [ ] Implement rate limiting to prevent spam
- [ ] Add cost tracking for SMS sends
- [ ] Create admin dashboard for SMS statistics
- [ ] Add fallback notification methods (email)

**Acceptance Criteria:**
- [ ] Comprehensive test suite with >80% code coverage
- [ ] All edge cases documented and tested
- [ ] Error handling gracefully manages failures
- [ ] Production-ready monitoring and logging
- [ ] Performance benchmarks meet requirements

---

### 5. Send Confirmation Link via SMS Reminder
**Priority:** Medium  
**Component:** SMS / Reservations  
**Status:** Open

**Description:**  
Enhance the SMS reminder system to include a confirmation link that allows clients to confirm, cancel, or reschedule their appointments directly from the SMS message.

**Technical Context:**
- Current SMS implementation: `SmsService.sendSmsReminder()`
- Sends basic reminder text without interactive elements
- Would require:
  - Unique confirmation token generation
  - New endpoint to handle confirmation actions
  - Frontend page for confirmation UI
  - Token validation and expiration logic

**Implementation Requirements:**
- [ ] **Backend Changes:**
  - Generate unique, secure confirmation tokens for each reservation
  - Create `ConfirmationToken` entity with:
    - Token string (UUID or secure random)
    - Reservation reference
    - Expiration timestamp
    - Action taken (pending, confirmed, cancelled)
  - Create `ReservationConfirmationController` with endpoints:
    - `GET /api/reservations/confirm/{token}` - Display confirmation page
    - `POST /api/reservations/confirm/{token}/confirm` - Confirm appointment
    - `POST /api/reservations/confirm/{token}/cancel` - Cancel appointment
    - `POST /api/reservations/confirm/{token}/reschedule` - Request reschedule
  - Update `SmsService` to include confirmation URL in message
  - Implement token expiration logic (e.g., 24 hours before appointment)
  - Add validation to prevent duplicate confirmations

- [ ] **Frontend Changes:**
  - Create confirmation page component
  - Add routing for confirmation URLs
  - Create UI for confirm/cancel/reschedule actions
  - Add success/error feedback messages
  - Handle expired token scenario

- [ ] **SMS Message Updates:**
  - Include shortened URL in SMS (use URL shortener if needed)
  - Keep message concise to reduce costs
  - Example message: "Reminder: Your appointment at [Salon] on [Date] at [Time]. Confirm: [URL]"

- [ ] **Security Considerations:**
  - Use cryptographically secure token generation
  - Implement rate limiting on confirmation endpoint
  - Add CSRF protection
  - Validate token hasn't been used already
  - Log all confirmation actions for audit trail

**Acceptance Criteria:**
- [ ] Clients receive SMS with confirmation link
- [ ] Clicking link opens mobile-friendly confirmation page
- [ ] Clients can confirm, cancel, or request reschedule
- [ ] Actions update reservation status in real-time
- [ ] Tokens expire after configurable time period
- [ ] System prevents duplicate or fraudulent confirmations
- [ ] Analytics track confirmation rates

---

## 🟢 Additional Improvements Identified

### 7. Implement Authentication and Authorization
**Priority:** High  
**Component:** Security  
**Status:** Open

**Description:**  
The authentication dependency is currently commented out in `pom.xml`. Implement proper user authentication and role-based access control.

**Technical Context:**
- Spring Security dependency commented out in `backend/demo/pom.xml`
- No login/authentication system currently active
- Multiple user roles needed: Admin, Manager, Employee, Client

**Implementation Requirements:**
- [ ] Enable Spring Security dependency
- [ ] Implement JWT-based authentication
- [ ] Create User entity and authentication service
- [ ] Define roles and permissions
- [ ] Secure API endpoints based on roles
- [ ] Add login/logout functionality in frontend
- [ ] Implement password reset flow
- [ ] Add session management

---

### 8. Add Input Validation and Error Handling
**Priority:** Medium  
**Component:** Backend / Frontend  
**Status:** Open

**Description:**  
Enhance input validation across the application and improve error handling to provide better user experience and prevent invalid data.

**Implementation Requirements:**
- [ ] Add Bean Validation annotations to DTOs
- [ ] Implement global exception handler
- [ ] Create custom error response format
- [ ] Add frontend form validation
- [ ] Improve error messages for users
- [ ] Add validation for business rules (e.g., no overlapping reservations)

---

### 9. Implement Logging and Monitoring
**Priority:** Medium  
**Component:** Infrastructure  
**Status:** Open

**Description:**  
Add comprehensive logging and monitoring to track application health, errors, and usage patterns.

**Implementation Requirements:**
- [ ] Configure structured logging (JSON format)
- [ ] Add request/response logging for API calls
- [ ] Implement application health checks
- [ ] Add metrics collection (Prometheus/Micrometer)
- [ ] Create monitoring dashboard
- [ ] Set up alerting for critical errors
- [ ] Add audit logging for sensitive operations

---

### 10. Improve Test Coverage
**Priority:** Medium  
**Component:** Testing  
**Status:** Open

**Description:**  
Increase test coverage across frontend and backend to ensure code quality and prevent regressions.

**Implementation Requirements:**
- [ ] Add unit tests for services and controllers
- [ ] Add integration tests for API endpoints
- [ ] Add frontend component tests
- [ ] Add end-to-end tests for critical user flows
- [ ] Set up code coverage reporting
- [ ] Achieve minimum 80% test coverage
- [ ] Add tests for edge cases and error scenarios

---

### 11. Optimize Database Queries and Performance
**Priority:** Medium  
**Component:** Backend / Database  
**Status:** Open

**Description:**  
Review and optimize database queries to improve application performance, especially for reports and calendar views.

**Implementation Requirements:**
- [ ] Add database indexes for frequently queried fields
- [ ] Optimize N+1 query problems
- [ ] Implement pagination for large datasets
- [ ] Add query result caching where appropriate
- [ ] Review and optimize JPA queries
- [ ] Add database connection pooling configuration
- [ ] Monitor slow queries and optimize

---

### 12. Implement Email Notifications
**Priority:** Low  
**Component:** Notifications  
**Status:** Open

**Description:**  
Add email notification system as a complement to SMS reminders and for users who prefer email communication.

**Implementation Requirements:**
- [ ] Configure Spring Mail
- [ ] Create email templates for common notifications
- [ ] Add email service for sending notifications
- [ ] Allow users to configure notification preferences
- [ ] Send confirmation emails for reservations
- [ ] Send promotional emails for special offers
- [ ] Implement email queue for bulk sends

---

### 13. Add Data Export and Import Features
**Priority:** Low  
**Component:** Reports / Data Management  
**Status:** Open

**Description:**  
Enable users to export data (clients, reservations, reports) in various formats and import data from external systems.

**Implementation Requirements:**
- [ ] Add CSV export for all major entities
- [ ] Add Excel export functionality
- [ ] Implement data import from CSV/Excel
- [ ] Add validation for imported data
- [ ] Create import preview and confirmation UI
- [ ] Add bulk update capabilities

---

### 14. Implement Mobile Application
**Priority:** Low  
**Component:** Mobile  
**Status:** Open

**Description:**  
Create a mobile application (iOS/Android) for clients to book appointments and for employees to manage their schedules on-the-go.

**Implementation Requirements:**
- [ ] Evaluate technology stack (React Native, Flutter, native)
- [ ] Design mobile UI/UX
- [ ] Implement client booking flow
- [ ] Implement employee schedule management
- [ ] Add push notifications
- [ ] Publish to app stores

---

### 15. Add Multi-Language Support (i18n)
**Priority:** Low  
**Component:** Frontend  
**Status:** Open

**Description:**  
Currently, the system appears to support Serbian language. Add full internationalization support for multiple languages.

**Implementation Requirements:**
- [ ] Set up Angular i18n
- [ ] Extract all UI text to translation files
- [ ] Add language selector in UI
- [ ] Support at least: Serbian, English
- [ ] Translate backend messages and error responses
- [ ] Add date/time formatting per locale

---

## 📊 Issue Summary

| Priority | Count | Issues |
|----------|-------|--------|
| 🔴 Critical | 3 | #1, #2, #6 |
| 🟡 High | 4 | #3, #4, #5, #7 |
| 🟢 Medium | 5 | #8, #9, #10, #11 |
| 🔵 Low | 4 | #12, #13, #14, #15 |
| **Total** | **16** | |

---

## 🔄 Next Steps

1. **Prioritize** issues based on business impact and technical dependencies
2. **Create GitHub Issues** for each item in this document using the GitHub Issues interface
3. **Assign** team members to critical issues (#1, #2, #6)
4. **Sprint Planning** to allocate issues to upcoming development cycles
5. **Set up** project board to track progress

---

## 📝 Notes

- This document should be kept in sync with GitHub Issues
- Each issue should link back to this document for detailed context
- Update status as issues are worked on and resolved
- Add new issues as they are discovered

---

**Last Updated:** February 19, 2026  
**Maintained By:** Development Team  
**Related Documents:** README.md, CONTRIBUTING.md (to be created)
