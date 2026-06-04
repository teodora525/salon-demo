---
name: SMS Reminder Testing
about: Comprehensive testing of SMS reminder functionality
title: '[TESTING] SMS Reminder Feature - Comprehensive Testing Required'
labels: testing, high-priority, backend
assignees: ''
---

## 🧪 Testing Requirements

The SMS reminder feature is implemented but requires extensive testing before production use. The current implementation sends automated SMS reminders 24 hours before appointments.

## 🔍 Current Implementation

### Components:
1. **SmsService** - Sends SMS via HTTP POST to external gateway
2. **SmsReminderScheduler** - Runs every 5 minutes, sends reminders for appointments ~24 hours away
3. **Configuration** - `application.properties` with SMS gateway settings

### Key Files:
- `/backend/demo/src/main/java/demo/demo/service/SmsService.java`
- `/backend/demo/src/main/java/demo/demo/scheduler/SmsReminderScheduler.java`
- `/backend/demo/src/main/resources/application.properties`

## ✅ Test Scenarios Required

### Unit Tests

#### SmsService Tests
- [ ] Test phone number normalization (remove non-numeric except '+')
- [ ] Test message building with different time formats
- [ ] Test handling of null/empty phone numbers
- [ ] Test handling of invalid phone numbers
- [ ] Test handling of gateway connection failures
- [ ] Test handling of gateway timeout
- [ ] Test handling of non-200 HTTP responses
- [ ] Test with SMS disabled (`sms.enabled=false`)

#### SmsReminderScheduler Tests
- [ ] Test query for reservations 24 hours in the future
- [ ] Test filtering for SCHEDULED status only
- [ ] Test excluding already-sent reminders (`smsReminderSent=true`)
- [ ] Test marking reservations as sent after successful SMS
- [ ] Test handling when multiple reminders are due
- [ ] Test handling when no reminders are due
- [ ] Test database transaction rollback on failure

### Integration Tests

- [ ] Test end-to-end SMS sending with mock gateway
- [ ] Test scheduler execution (verify it runs every 5 minutes)
- [ ] Test concurrent execution handling
- [ ] Test database consistency after partial failures
- [ ] Test with real PostgreSQL database

### Manual Testing

- [ ] Test with real SMS gateway (verify SMS is received)
- [ ] Test message content in Serbian language
- [ ] Test phone number formats (with/without country code)
- [ ] Test timing accuracy (exactly 24 hours before)
- [ ] Test behavior when appointment is cancelled after reminder is sent
- [ ] Test behavior when appointment is rescheduled after reminder is sent
- [ ] Test SMS delivery logs and monitoring

### Edge Cases

- [ ] Appointment exactly 24 hours away
- [ ] Appointment with no client phone number
- [ ] Multiple appointments for same client on same day
- [ ] Appointment on different timezone
- [ ] Very long message content (SMS character limits)
- [ ] Special characters in message (emojis, unicode)
- [ ] Reservations created less than 24 hours before appointment time

### Performance Tests

- [ ] Test with 100+ reservations needing reminders
- [ ] Test scheduler performance under load
- [ ] Test database query performance
- [ ] Test SMS gateway rate limiting

### Security Tests

- [ ] Verify SMS token is not logged
- [ ] Verify phone numbers are not exposed in logs
- [ ] Test SQL injection in phone number field
- [ ] Test for sensitive data leaks in error messages

## 🔧 Testing Infrastructure Needs

### Mock SMS Gateway
Create a mock server for testing:
```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class SmsServiceTest {
    @MockBean
    private RestTemplate restTemplate;
    // ... tests
}
```

### Test Data
- Create test reservations with various states
- Use realistic Serbian phone numbers
- Include edge case scenarios

### Logging
- Add detailed logging for debugging
- Log all SMS attempts (success/failure)
- Consider SMS delivery tracking table

## 📊 Expected Outcomes

### Metrics to Track:
- SMS delivery success rate
- Average delivery time
- Failed delivery reasons
- Scheduler execution time
- Database query performance

### Documentation Needed:
- [ ] Test plan document
- [ ] Test results summary
- [ ] Known issues/limitations
- [ ] Production deployment checklist

## 🚨 Known Issues to Investigate

1. **Hardcoded SMS Gateway URL**
   - Current: `http://192.168.0.50:8080` (private IP)
   - Risk: Won't work in production environment
   - Action: Make configurable per environment

2. **Database Credentials in application.properties**
   - Current: `postgres:123456` (hardcoded)
   - Risk: Security vulnerability
   - Action: Use environment variables

3. **No Retry Logic**
   - If SMS fails, reservation is NOT marked as sent
   - May result in duplicate SMS on next scheduler run
   - Action: Implement retry with exponential backoff

4. **No Delivery Confirmation**
   - SMS is sent but no confirmation of delivery
   - Action: Consider webhook for delivery status

## 🏷️ Priority

**High** - Feature is implemented but needs validation before production use

## 💡 Additional Recommendations

1. **Add SMS Sending History Table**
   - Track all sent SMS with timestamp and status
   - Useful for debugging and audit trail

2. **Add SMS Quota/Rate Limiting**
   - Prevent excessive SMS sending
   - Implement daily/monthly limits

3. **Add Admin Dashboard**
   - View SMS sending statistics
   - Manual SMS sending capability
   - SMS delivery logs

4. **Consider Alternative SMS Providers**
   - Twilio, AWS SNS, or other commercial providers
   - Better reliability and delivery tracking
   - Professional support

5. **Internationalization**
   - Currently hardcoded Serbian message
   - Consider multi-language support
