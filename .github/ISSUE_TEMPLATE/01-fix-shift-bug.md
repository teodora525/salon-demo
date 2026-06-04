---
name: Fix Shift Bug
about: Fix issues with shift management functionality
title: '[BUG] Fix Shift Management Issues'
labels: bug, high-priority, backend, frontend
assignees: ''
---

## 🐛 Bug Description

Several issues have been identified in the shift management system that need to be addressed:

### Issues Identified:

1. **Incomplete Shift Swap Status Enum**
   - Location: `backend/demo/src/main/java/demo/demo/entity/ShiftSwapRequest.java` (lines 33-35)
   - Issue: Status enum is commented out, making the shift swap feature incomplete
   - Impact: Shift swap requests cannot properly track their status (pending, approved, rejected)

2. **Date Parsing Assumptions**
   - Location: `frontend/salon-app/src/app/pages/settings/shift-calendar/shift-calendar.ts` (lines 334-344)
   - Issue: Manual date string parsing with assumptions about ISO format
   - Impact: Potential errors with different date formats or timezones

3. **Error Handling**
   - Location: `shift-calendar.ts` API call error handlers
   - Issue: Basic error handling without proper user feedback
   - Impact: Users may not understand what went wrong

## 📝 Steps to Reproduce

1. Navigate to Settings > Shift Calendar
2. Try to create shift swap requests
3. Observe that status tracking is not working properly

## ✅ Expected Behavior

- Shift swap requests should have proper status tracking (PENDING, APPROVED, REJECTED, CANCELLED)
- Date parsing should be robust and handle edge cases
- Errors should provide meaningful feedback to users

## 🔧 Proposed Solution

1. Uncomment and implement the `SwapStatus` enum in `ShiftSwapRequest.java`
2. Improve date parsing in frontend to use Angular's DatePipe or native Date methods
3. Enhance error handling with user-friendly messages and logging

## 📎 Related Files

**Backend:**
- `/backend/demo/src/main/java/demo/demo/entity/ShiftSwapRequest.java`
- `/backend/demo/src/main/java/demo/demo/service/ShiftSwapService.java`
- `/backend/demo/src/main/java/demo/demo/controller/ShiftSwapController.java`

**Frontend:**
- `/frontend/salon-app/src/app/pages/settings/shift-calendar/shift-calendar.ts`
- `/frontend/salon-app/src/app/services/shift-overrides.service.ts`

## 🏷️ Priority

**High** - This affects core business functionality

## 💡 Additional Context

The shift management system uses:
- Weekly shift templates (`ShiftAssignment`)
- Date-specific overrides (`ShiftOverride`)
- Shift swap requests (`ShiftSwapRequest`)

The swap functionality appears to be partially implemented but needs completion.
