# GitHub Issues to Create

This document contains a comprehensive list of issues that should be created in the GitHub repository. Since automated issue creation is not possible, please create these issues manually using the templates in `.github/ISSUE_TEMPLATE/`.

## 📋 Overview

Based on thorough code analysis, the following 9 issues have been identified:

1. ✅ **Fix Shift Bug** - Fix shift management functionality issues
2. ✅ **Fix Employee Assignment Shift Calendar** - Improve shift calendar UX and validation
3. ✅ **Add Employee Vacation Feature** - Implement comprehensive vacation management
4. ✅ **SMS Reminder Testing** - Comprehensive testing of SMS functionality
5. ✅ **Add SMS Confirmation Link** - Implement appointment confirmation via SMS
6. ✅ **Fix DNS/Configuration Issues** - Fix hardcoded URLs and environment configuration
7. ✅ **Security Improvements** - Address security vulnerabilities
8. ✅ **Add Tests** - Implement comprehensive test suite
9. ✅ **Performance Optimization** - Optimize application performance

---

## 📝 Issue Details

### 1. Fix Shift Bug (High Priority)

**Template:** `01-fix-shift-bug.md`  
**Labels:** `bug`, `high-priority`, `backend`, `frontend`

**Key Issues:**
- Incomplete shift swap status enum (commented out)
- Date parsing with assumptions about ISO format
- Basic error handling without user feedback

**Files Affected:**
- Backend: `ShiftSwapRequest.java`, `ShiftSwapService.java`
- Frontend: `shift-calendar.ts`, `shift-overrides.service.ts`

---

### 2. Fix Employee Assignment Shift Calendar (Medium Priority)

**Template:** `02-fix-employee-shift-calendar.md`  
**Labels:** `enhancement`, `frontend`, `ux`

**Key Issues:**
- Limited calendar UI (range selection requires Shift+click)
- No validation for double-booking or conflicts
- No batch update functionality
- Limited visual feedback

**Improvements Needed:**
- Visual feedback for range selection
- Conflict detection with vacation days
- Confirmation dialogs for bulk operations
- Loading states during API operations

---

### 3. Add Employee Vacation Feature (High Priority)

**Template:** `03-add-employee-vacation.md`  
**Labels:** `feature`, `high-priority`, `backend`, `frontend`

**Current State:**
- Only supports single vacation day (`Employee.vacation: LocalDate`)
- Vacation not enforced in shift assignments or reservations
- No vacation request/approval workflow

**Required:**
- Create `EmployeeVacation` entity for vacation periods
- Support multiple vacation periods per employee
- Integrate vacation validation in shift and reservation logic
- Add vacation management UI

---

### 4. SMS Reminder Testing (High Priority)

**Template:** `04-sms-reminder-testing.md`  
**Labels:** `testing`, `high-priority`, `backend`

**Testing Requirements:**
- Unit tests for `SmsService` and `SmsReminderScheduler`
- Integration tests with mock SMS gateway
- Load testing with multiple concurrent reminders
- Security testing for phone numbers and tokens

**Known Issues to Investigate:**
- Hardcoded SMS gateway URL (private IP)
- No retry logic for failed SMS
- No delivery confirmation tracking

---

### 5. Add SMS Confirmation Link (Medium Priority)

**Template:** `05-sms-confirmation-link.md`  
**Labels:** `feature`, `medium-priority`, `backend`, `frontend`

**Feature Description:**
- Add unique confirmation token to reservations
- Include confirmation link in SMS message
- Create public confirmation endpoint and landing page
- Track confirmation status

**Phase 1:** Basic confirmation (token, endpoint, page)  
**Phase 2:** Cancellation, branded page, email option  
**Phase 3:** Rescheduling, analytics, calendar integration

---

### 6. Fix DNS/Configuration Issues (Critical Priority)

**Template:** `06-fix-dns-error.md`  
**Labels:** `bug`, `high-priority`, `configuration`, `backend`, `frontend`

**Critical Issues:**
- All 10 frontend services hardcode `http://localhost:8080/api/`
- Database credentials in plain text (`postgres:123456`)
- SMS gateway hardcoded to private IP (`http://192.168.0.50:8080`)
- Duplicate CORS configuration (global + per-controller annotations)

**Required Fixes:**
- Create environment configuration files
- Use environment variables for all sensitive data
- Remove duplicate CORS annotations
- Create `.env.example` and update documentation

---

### 7. Security Improvements (Critical Priority)

**Template:** `07-security-improvements.md`  
**Labels:** `security`, `high-priority`, `backend`

**Critical Security Issues:**
- Plain-text credentials in `application.properties`
- Weak database password ("123456")
- Exposed SMS gateway token
- Spring Security commented out (no authentication)
- No HTTPS enforcement

**Required:**
- Implement secrets management with environment variables
- Enable and configure Spring Security with JWT
- Add input validation and SQL injection prevention
- Configure HTTPS and security headers

---

### 8. Add Tests and Improve Test Coverage (Medium Priority)

**Template:** `08-add-tests.md`  
**Labels:** `testing`, `medium-priority`, `backend`, `frontend`

**Current State:**
- No backend tests found
- Frontend test infrastructure exists but likely empty
- No coverage reports

**Goals:**
- 80% code coverage minimum
- Unit tests for all services and components
- Integration tests for critical paths
- E2E tests for main workflows

**Infrastructure:**
- Configure JaCoCo for backend coverage
- Configure Karma/Jasmine for frontend
- Add CI/CD test automation

---

### 9. Performance Optimization (Medium Priority)

**Template:** `09-performance-optimization.md`  
**Labels:** `enhancement`, `performance`, `backend`, `frontend`

**Backend Issues:**
- No pagination (all endpoints return full datasets)
- No caching for static data
- SQL logging enabled (`spring.jpa.show-sql=true`)
- Potential N+1 query problems
- No database indexing strategy

**Frontend Issues:**
- No lazy loading (all modules loaded at startup)
- No virtual scrolling for long lists
- Default change detection strategy
- No HTTP request caching

**Optimizations:**
- Add pagination to all list endpoints
- Implement caching with Spring Cache
- Add database indexes
- Implement Angular lazy loading and OnPush
- Add virtual scrolling for lists

---

## 🎯 Suggested Priority Order

### Phase 1 - Critical (Before Production)
1. **Fix DNS/Configuration Issues** (#6) - Blocks deployment
2. **Security Improvements** (#7) - Critical security vulnerabilities
3. **Add Employee Vacation Feature** (#3) - Business-critical functionality

### Phase 2 - High Priority (Soon After)
1. **Fix Shift Bug** (#1) - Core functionality issues
2. **SMS Reminder Testing** (#4) - Validate existing feature
3. **Fix Employee Shift Calendar** (#2) - Improve UX

### Phase 3 - Medium Priority (Enhancement)
1. **Add SMS Confirmation Link** (#5) - Valuable enhancement
2. **Add Tests** (#8) - Code quality and maintainability
3. **Performance Optimization** (#9) - Scalability and UX

---

## 📊 Issue Statistics

| Category | Count | Priority Breakdown |
|----------|-------|-------------------|
| **Bugs** | 3 | Critical: 1, High: 2 |
| **Features** | 2 | High: 1, Medium: 1 |
| **Testing** | 2 | High: 1, Medium: 1 |
| **Security** | 1 | Critical: 1 |
| **Performance** | 1 | Medium: 1 |
| **Total** | **9** | **Critical: 2, High: 4, Medium: 3** |

---

## 🔧 How to Create Issues

1. Navigate to: https://github.com/teodora525/salon-demo/issues/new/choose
2. Select the appropriate issue template
3. Review and customize the content if needed
4. Assign labels, milestone, and assignees
5. Create the issue

Alternatively, you can create issues directly from the templates:
1. Copy content from `.github/ISSUE_TEMPLATE/XX-issue-name.md`
2. Create new issue manually
3. Paste template content
4. Add appropriate labels

---

## 📌 Labels to Create

Make sure the following labels exist in your repository:

**Priority:**
- `high-priority` (Red)
- `medium-priority` (Orange)
- `low-priority` (Yellow)

**Type:**
- `bug` (Red)
- `feature` (Green)
- `enhancement` (Blue)
- `testing` (Purple)
- `security` (Red)
- `performance` (Yellow)
- `configuration` (Gray)

**Component:**
- `backend` (Blue)
- `frontend` (Green)
- `documentation` (Gray)
- `ux` (Pink)

---

## 📝 Additional Notes

### Files Created
This documentation effort has created:
- 9 comprehensive issue templates in `.github/ISSUE_TEMPLATE/`
- 1 config file for issue templates
- This summary document

### Next Steps
1. Create all issues using the templates
2. Prioritize issues with the team
3. Create milestones for phased implementation
4. Assign issues to team members
5. Start with Phase 1 critical issues

### Code Analysis Insights
The issues were identified through:
- Comprehensive code exploration using specialized agents
- Analysis of shift management, SMS, and configuration code
- Security audit of credentials and authentication
- Performance review of database queries and frontend optimization
- Identification of testing gaps

---

## 🤝 Contributing

When working on these issues:
1. Reference the issue number in commit messages
2. Follow the implementation plans provided in templates
3. Add tests for new functionality
4. Update documentation as needed
5. Request code review before merging

---

## 📞 Questions?

If you have questions about any of these issues:
- Open a discussion in GitHub Discussions
- Comment on the specific issue
- Review the detailed templates for more context

---

**Generated:** 2026-02-19  
**Repository:** teodora525/salon-demo  
**Total Issues:** 9
