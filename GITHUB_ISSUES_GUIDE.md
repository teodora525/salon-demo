# GitHub Issues Quick Creation Guide

This file contains formatted issue descriptions that can be directly copied and pasted into GitHub when creating new issues. Each section below corresponds to an issue documented in [ISSUES.md](./ISSUES.md).

---

## Issue #1: Fix Shift Bug

**Title:** `[BUG] Fix shift assignment bug in employee management`

**Labels:** `bug`, `critical`, `employee-management`

**Description:**
```markdown
## 🐛 Bug Description
There is a reported bug in the shift management system that affects how shifts are assigned or displayed to employees.

## 📋 Technical Context
- Shift system uses three types: `FIRST`, `SECOND`, and `OFF`
- Managed by `ShiftAssignmentService` and `ShiftAssignmentController`
- Database constraint: unique shift assignment per employee per day

## 🔍 Files Involved
- Backend: `/backend/demo/src/main/java/demo/demo/service/ShiftAssignmentService.java`
- Backend: `/backend/demo/src/main/java/demo/demo/domain/ShiftAssignment.java`
- Backend: `/backend/demo/src/main/java/demo/demo/controller/ShiftAssignmentController.java`

## 🎯 Possible Issues to Investigate
- [ ] Shift assignment conflicts or duplicate entries
- [ ] Shift override logic not working correctly
- [ ] Data validation issues when creating or updating shifts
- [ ] Timezone-related issues with shift times
- [ ] Race conditions when multiple shifts are assigned simultaneously

## ✅ Acceptance Criteria
- [ ] Identify and document the specific shift bug
- [ ] Create unit tests that reproduce the issue
- [ ] Implement fix with minimal code changes
- [ ] Verify fix doesn't break existing shift functionality
- [ ] Update relevant documentation

## 📚 Reference
See [ISSUES.md](./ISSUES.md) for detailed information.
```

---

## Issue #2: Fix Employee Assignment Shift Calendar

**Title:** `[BUG] Fix employee shift calendar display and interaction`

**Labels:** `bug`, `critical`, `employee-management`, `ui`

**Description:**
```markdown
## 🐛 Bug Description
The shift calendar that displays employee assignments has issues preventing correct visualization or interaction with shift data.

## 📋 Technical Context
- Frontend calendar component for visualizing shifts
- Integrates with `ShiftAssignmentService` API
- Displays daily, weekly, or monthly shift schedules

## 🔍 Files Involved
- Frontend: `/frontend/salon-app/src/app/pages/employees/` (shift calendar components)
- Backend API: `/api/employees/*/shifts` endpoints

## 🎯 Possible Issues to Investigate
- [ ] Calendar not displaying shifts correctly
- [ ] Date range or timezone issues
- [ ] Incorrect mapping of shift types to visual representation
- [ ] Performance issues with large datasets
- [ ] UI/UX issues with shift selection or editing
- [ ] Data synchronization between frontend and backend

## ✅ Acceptance Criteria
- [ ] Identify specific calendar display issues
- [ ] Fix calendar rendering and data binding
- [ ] Ensure proper date/time handling
- [ ] Test with various shift scenarios (single, multiple, overlapping)
- [ ] Verify calendar is responsive and performant

## 📚 Reference
See [ISSUES.md](./ISSUES.md) for detailed information.
```

---

## Issue #3: Add Vacation Management for Employees

**Title:** `[FEATURE] Implement employee vacation/time-off management system`

**Labels:** `enhancement`, `high-priority`, `employee-management`

**Description:**
```markdown
## 💡 Feature Description
Implement a vacation/time-off management system that prevents employees from being scheduled on days they have requested off or are on vacation.

## 🎯 Problem Statement
Currently, the system only has shift types (FIRST, SECOND, OFF) but no dedicated vacation or leave management system. Employees need to be able to request time off, and managers need to approve/reject these requests.

## 💻 Implementation Requirements

### Backend
- [ ] Create `EmployeeVacation` entity with fields:
  - Employee reference
  - Start date, end date
  - Vacation type (vacation, sick leave, personal day, etc.)
  - Status (pending, approved, rejected)
  - Reason/notes
- [ ] Create `VacationService` for business logic
- [ ] Create `VacationController` for API endpoints
- [ ] Update `ShiftAssignmentService` to check for vacation conflicts
- [ ] Update `ReservationService` to validate employee availability

### Frontend
- [ ] Create UI for employees to request time off
- [ ] Create UI for managers to approve/reject requests
- [ ] Add calendar view showing employee vacations
- [ ] Send notifications when vacation is requested/approved/rejected

## ✅ Acceptance Criteria
- [ ] Employees can request vacation days
- [ ] Managers can approve or reject vacation requests
- [ ] System prevents shift assignments during approved vacation periods
- [ ] System prevents client reservations with employees on vacation
- [ ] Vacation data is properly persisted and validated
- [ ] UI clearly shows vacation periods on calendars

## 📚 Reference
See [ISSUES.md](./ISSUES.md) for detailed information.
```

---

## Issue #4: SMS Reminder System Comprehensive Testing

**Title:** `[TEST] Comprehensive testing for SMS reminder system`

**Labels:** `testing`, `high-priority`, `sms`, `notifications`

**Description:**
```markdown
## 🧪 Testing Requirements
The SMS reminder system is implemented but requires extensive testing to ensure reliability, proper message delivery, error handling, and edge case coverage.

## 📋 Technical Context
- Implemented in: `/backend/demo/src/main/java/demo/demo/service/SmsService.java`
- Uses external SMS gateway at: `http://192.168.0.50:8080/send`
- Configuration in: `application.properties`

## 🎯 Testing Checklist

### Unit Tests
- [ ] Phone number normalization (remove spaces, dashes, format correctly)
- [ ] Message formatting with reservation details
- [ ] Error handling for network failures
- [ ] Mock SMS gateway responses

### Integration Tests
- [ ] End-to-end SMS sending flow
- [ ] Integration with reservation system
- [ ] Testing with actual SMS gateway (staging environment)

### Edge Cases
- [ ] Invalid phone numbers (too short, too long, invalid format)
- [ ] Empty or null phone numbers
- [ ] Network timeout scenarios
- [ ] SMS gateway unavailable/down
- [ ] Rate limiting and throttling
- [ ] Special characters in messages (Serbian language support)
- [ ] Long messages (character limits)
- [ ] Multiple simultaneous SMS sends

### Configuration Tests
- [ ] SMS disabled mode (`sms.enabled=false`)
- [ ] Invalid gateway URLs
- [ ] Missing authorization tokens
- [ ] Environment variable overrides

### Performance Tests
- [ ] Sending bulk reminders (100+ reservations)
- [ ] Concurrent SMS requests
- [ ] Memory and resource usage

## 💡 Additional Improvements
- [ ] Implement retry logic for failed SMS sends
- [ ] Add SMS delivery status tracking
- [ ] Create SMS history/log table
- [ ] Implement rate limiting to prevent spam
- [ ] Add cost tracking for SMS sends
- [ ] Create admin dashboard for SMS statistics
- [ ] Add fallback notification methods (email)

## ✅ Acceptance Criteria
- [ ] Comprehensive test suite with >80% code coverage
- [ ] All edge cases documented and tested
- [ ] Error handling gracefully manages failures
- [ ] Production-ready monitoring and logging
- [ ] Performance benchmarks meet requirements

## 📚 Reference
See [ISSUES.md](./ISSUES.md) for detailed information.
```

---

## Issue #5: Send Confirmation Link via SMS Reminder

**Title:** `[FEATURE] Add appointment confirmation link to SMS reminders`

**Labels:** `enhancement`, `medium-priority`, `sms`, `reservations`

**Description:**
```markdown
## 💡 Feature Description
Enhance the SMS reminder system to include a confirmation link that allows clients to confirm, cancel, or reschedule their appointments directly from the SMS message.

## 🎯 Problem Statement
Currently, SMS reminders only send basic reminder text without interactive elements. Clients should be able to confirm, cancel, or request to reschedule appointments via a link in the SMS.

## 💻 Implementation Requirements

### Backend Changes
- [ ] Generate unique, secure confirmation tokens for each reservation
- [ ] Create `ConfirmationToken` entity with:
  - Token string (UUID or secure random)
  - Reservation reference
  - Expiration timestamp
  - Action taken (pending, confirmed, cancelled)
- [ ] Create `ReservationConfirmationController` with endpoints:
  - `GET /api/reservations/confirm/{token}` - Display confirmation page
  - `POST /api/reservations/confirm/{token}/confirm` - Confirm appointment
  - `POST /api/reservations/confirm/{token}/cancel` - Cancel appointment
  - `POST /api/reservations/confirm/{token}/reschedule` - Request reschedule
- [ ] Update `SmsService` to include confirmation URL in message
- [ ] Implement token expiration logic (e.g., 24 hours before appointment)
- [ ] Add validation to prevent duplicate confirmations

### Frontend Changes
- [ ] Create confirmation page component
- [ ] Add routing for confirmation URLs
- [ ] Create UI for confirm/cancel/reschedule actions
- [ ] Add success/error feedback messages
- [ ] Handle expired token scenario

### SMS Message Updates
- [ ] Include shortened URL in SMS (use URL shortener if needed)
- [ ] Keep message concise to reduce costs
- [ ] Example: "Reminder: Your appointment at [Salon] on [Date] at [Time]. Confirm: [URL]"

### Security Considerations
- [ ] Use cryptographically secure token generation
- [ ] Implement rate limiting on confirmation endpoint
- [ ] Add CSRF protection
- [ ] Validate token hasn't been used already
- [ ] Log all confirmation actions for audit trail

## ✅ Acceptance Criteria
- [ ] Clients receive SMS with confirmation link
- [ ] Clicking link opens mobile-friendly confirmation page
- [ ] Clients can confirm, cancel, or request reschedule
- [ ] Actions update reservation status in real-time
- [ ] Tokens expire after configurable time period
- [ ] System prevents duplicate or fraudulent confirmations
- [ ] Analytics track confirmation rates

## 📚 Reference
See [ISSUES.md](./ISSUES.md) for detailed information.
```

---

## Issue #6: Fix DNS Error

**Title:** `[BUG] Fix DNS configuration and deployment issues`

**Labels:** `bug`, `critical`, `infrastructure`, `deployment`

**Description:**
```markdown
## 🐛 Bug Description
There is a DNS-related error affecting the application's accessibility or service communication.

## 📋 Technical Context
- No Docker/deployment configuration files currently in repository
- Backend runs on `http://localhost:8080` by default
- Frontend runs on `http://localhost:4200` by default
- SMS service configured to use: `http://192.168.0.50:8080`
- PostgreSQL database connection configured in `application.properties`

## 🎯 Possible Issues to Investigate
- [ ] DNS resolution failures when deploying to production
- [ ] Hardcoded IP addresses causing connectivity issues
- [ ] CORS configuration issues between frontend and backend
- [ ] SMS gateway connectivity issues (hardcoded IP: `192.168.0.50:8080`)
- [ ] Database connection string issues
- [ ] Missing environment-specific configuration

## 💻 Implementation Requirements
- [ ] Identify the specific DNS error and its context
- [ ] Document the current deployment architecture
- [ ] Implement proper DNS configuration
- [ ] Use environment variables for URLs instead of hardcoded values
- [ ] Add deployment configuration files (Docker, docker-compose, etc.)
- [ ] Test in development, staging, and production environments

## ✅ Acceptance Criteria
- [ ] DNS errors are resolved
- [ ] Application accessible via proper domain names
- [ ] Environment-specific configuration working
- [ ] No hardcoded IP addresses or URLs
- [ ] Deployment documentation updated
- [ ] All services can communicate properly

## 📚 Reference
See [ISSUES.md](./ISSUES.md) for detailed information.
```

---

## Issue #7: Implement Authentication and Authorization

**Title:** `[FEATURE] Implement user authentication and role-based access control`

**Labels:** `enhancement`, `high-priority`, `security`

**Description:**
```markdown
## 💡 Feature Description
The authentication dependency is currently commented out in `pom.xml`. Implement proper user authentication and role-based access control for the application.

## 🎯 Problem Statement
The application currently has no authentication or authorization system, making it insecure for production use. Users need to be able to login, and different roles (Admin, Manager, Employee, Client) need different access levels.

## 💻 Implementation Requirements
- [ ] Enable Spring Security dependency in `pom.xml`
- [ ] Implement JWT-based authentication
- [ ] Create User entity and authentication service
- [ ] Define roles and permissions (Admin, Manager, Employee, Client)
- [ ] Secure API endpoints based on roles
- [ ] Add login/logout functionality in frontend
- [ ] Implement password reset flow
- [ ] Add session management
- [ ] Implement password hashing (BCrypt)
- [ ] Add CSRF protection

## ✅ Acceptance Criteria
- [ ] Users can register and login
- [ ] JWT tokens issued on successful login
- [ ] API endpoints secured based on user roles
- [ ] Frontend routes protected by authentication guards
- [ ] Password reset functionality working
- [ ] Security best practices implemented
- [ ] No sensitive data exposed

## 📚 Reference
See [ISSUES.md](./ISSUES.md) for detailed information.
```

---

## Additional Issues

For the remaining issues (#8-15), follow the same format using content from [ISSUES.md](./ISSUES.md):

- **Issue #8:** Input Validation and Error Handling
- **Issue #9:** Logging and Monitoring
- **Issue #10:** Improve Test Coverage
- **Issue #11:** Optimize Database Queries and Performance
- **Issue #12:** Implement Email Notifications
- **Issue #13:** Add Data Export and Import Features
- **Issue #14:** Implement Mobile Application
- **Issue #15:** Add Multi-Language Support (i18n)

---

## How to Use This Guide

1. **Go to GitHub Repository:** Navigate to `https://github.com/teodora525/salon-demo/issues`
2. **Click "New Issue":** Start creating a new issue
3. **Copy Content:** Copy the relevant section from above
4. **Paste and Adjust:** Paste into GitHub and adjust as needed
5. **Add Labels:** Apply the suggested labels
6. **Assign:** Assign to appropriate team members
7. **Submit:** Create the issue

## Priority Guidelines

- **🔴 Critical (Issues #1, #2, #6):** Address immediately, blocks other work
- **🟡 High (Issues #3, #4, #5, #7):** Important for core functionality
- **🟢 Medium (Issues #8-11):** Important but not urgent
- **🔵 Low (Issues #12-15):** Nice to have, future enhancements

---

**Note:** This is a companion document to [ISSUES.md](./ISSUES.md). Keep both files in sync when issues are updated or new ones are added.
