# GitHub Issues - Quick Reference

This is a quick reference guide for creating GitHub issues for the salon-demo repository.

## 📋 Quick Issue List

### Requested Issues (6)

1. **🐛 Fix Shift Bug** - High Priority
   - Issue with shift assignment and validation
   - Affects: `ShiftOverrideService`, `ShiftAssignmentService`

2. **🐛 Fix Employee Assignment Shift Calendar** - Medium-High Priority
   - Calendar display and employee assignment issues
   - Affects: `/frontend/salon-app/src/app/pages/settings/shift-calendar/`

3. **✨ Add Vacation Management** - Medium Priority
   - Multi-day vacation support for employees
   - Currently limited to single day
   - Prevents bookings on non-working days

4. **🧪 SMS Reminder Testing** - High Priority
   - Comprehensive testing required before production
   - Integration with SMS gateway
   - Edge case handling and monitoring

5. **✨ SMS Confirmation Link** - Medium Priority
   - Add confirmation/cancellation link to SMS
   - Token-based secure system
   - Public confirmation page

6. **🔧 Fix DNS Error** - High Priority
   - Network/DNS configuration issues
   - CORS, SMS gateway, database connectivity
   - Environment-specific configuration

### Additional Improvements (9)

7. **✨ Birthday SMS** - Low Priority
   - Automated birthday greetings

8. **📊 Enhanced Reporting** - Medium Priority
   - Canceled appointments, revenue reports, employee performance

9. **✨ Client Service History** - Medium Priority
   - Detailed view of client's service history

10. **🔒 Security & Authentication** - Critical Priority
    - Implement authentication and authorization
    - JWT tokens, role-based access

11. **📚 API Documentation** - Low Priority
    - Swagger/OpenAPI documentation

12. **🗄️ Database Migrations** - Medium Priority
    - Flyway/Liquibase for schema management

13. **✅ Input Validation** - Medium Priority
    - Comprehensive validation and error handling

14. **💾 Backup & Recovery** - Medium Priority
    - Automated backups and recovery procedures

15. **📊 Logging & Monitoring** - Medium Priority
    - Centralized logging and monitoring

## 🎯 Priority Breakdown

| Priority | Count | Issues |
|----------|-------|--------|
| 🔴 Critical/High | 4 | #1, #4, #6, #10 |
| 🟡 Medium | 8 | #2, #3, #5, #8, #9, #12, #13, #14, #15 |
| 🟢 Low | 3 | #7, #11 |

## 📂 Full Details

For complete issue descriptions with:
- Detailed context
- Technical specifications
- Acceptance criteria
- Implementation guidance

See **[GITHUB_ISSUES.md](./GITHUB_ISSUES.md)**

## 🚀 How to Create Issues

### Option 1: Manual Creation (GitHub UI)
1. Go to https://github.com/teodora525/salon-demo/issues
2. Click "New Issue"
3. Copy title and description from GITHUB_ISSUES.md
4. Add appropriate labels (bug, feature, enhancement)
5. Assign to team member (optional)
6. Set milestone (optional)

### Option 2: Using GitHub CLI
```bash
# Install GitHub CLI if needed
# brew install gh  # macOS
# or download from https://cli.github.com/

# Authenticate
gh auth login

# Create issues from the document
# Example for Issue #1:
gh issue create \
  --repo teodora525/salon-demo \
  --title "🐛 Fix Shift Assignment and Validation Bug" \
  --body "$(cat issue_1_description.txt)" \
  --label "bug" \
  --label "high-priority"
```

### Option 3: Bulk Import Script
Create a script to parse GITHUB_ISSUES.md and create all issues automatically.

## 📝 Important Notes

### About Issue #1 & #6
These issues mention bugs that need investigation:
- **Issue #1 (Shift Bug)**: Specific bug not detailed in the problem statement. May need more information about what exactly is broken.
- **Issue #6 (DNS Error)**: Specific DNS error not provided. Document includes common DNS/network issues to investigate.

**Action Required:** Before creating these issues, please provide:
- Specific error messages
- Steps to reproduce
- Environment where issue occurs
- Any relevant logs or screenshots

### About Current Codebase
The analysis found:
- ✅ Shift management is implemented (weekly + daily overrides)
- ✅ SMS reminders are implemented (scheduled job)
- ✅ Basic employee vacation field exists (single day only)
- ❌ No major TODOs or FIXMEs found in code
- ❌ No obvious bugs identified without specific error details

### Existing Open Issues in Repo
Based on GitHub:
- Issue #8: SMS functionality (already partially implemented)
- Issue #7: Reporting enhancements (partially addressed in #8 suggestion)
- Issue #6: Client history (closed, addressed in #9 suggestion)

## 🔗 Related Resources

- Repository: https://github.com/teodora525/salon-demo
- README: [/README.md](./README.md)
- Backend: `/backend/demo/`
- Frontend: `/frontend/salon-app/`

## 📞 Next Steps

1. **Review** GITHUB_ISSUES.md for full details
2. **Clarify** specific bugs for issues #1 and #6
3. **Prioritize** which issues to tackle first
4. **Create** GitHub issues for selected items
5. **Assign** team members
6. **Plan** sprints/milestones

---

*Created: 2026-02-19*
*Repository: teodora525/salon-demo*
