---
name: Add SMS Confirmation Link
about: Implement appointment confirmation via SMS link
title: '[FEATURE] Add Appointment Confirmation via SMS Link'
labels: feature, medium-priority, backend, frontend
assignees: ''
---

## 🎯 Feature Description

Implement an appointment confirmation system that allows clients to confirm their appointments via an SMS link. This will help reduce no-shows and improve customer engagement.

## 🔍 Current State

**What Exists:**
- SMS reminder functionality sends notifications 24 hours before appointment
- Current message: "Podsetnik: imate zakazan termin sutra u [time]. Vidimo se!"

**What's Missing:**
- ❌ No confirmation link in SMS
- ❌ No confirmation endpoint/page
- ❌ No confirmation status tracking
- ❌ No email confirmation option

## ✅ Desired Features

### Phase 1 - Basic Confirmation (Must Have)
- [ ] Generate unique confirmation token for each reservation
- [ ] Add confirmation link to SMS message
- [ ] Create confirmation endpoint (`/api/reservations/confirm/{token}`)
- [ ] Create simple confirmation landing page
- [ ] Update reservation status after confirmation
- [ ] Add `confirmationToken` and `confirmedAt` fields to Reservation entity

### Phase 2 - Enhanced Confirmation (Should Have)
- [ ] Add cancellation link alongside confirmation
- [ ] Create branded confirmation page with salon details
- [ ] Send confirmation receipt via SMS after confirmation
- [ ] Add email confirmation option
- [ ] Show confirmed/unconfirmed status in admin panel

### Phase 3 - Advanced Features (Nice to Have)
- [ ] Add rescheduling option from confirmation page
- [ ] Send reminder to unconfirmed appointments
- [ ] Analytics dashboard for confirmation rates
- [ ] Integration with calendar apps (iCal, Google Calendar)

## 🔧 Implementation Plan

### Backend Changes

1. **Update Reservation Entity**
```java
@Entity
public class Reservation {
    // ... existing fields
    
    private String confirmationToken; // Unique UUID
    private LocalDateTime confirmedAt;
    private Boolean confirmed; // true/false/null
    
    @PrePersist
    public void generateConfirmationToken() {
        this.confirmationToken = UUID.randomUUID().toString();
    }
}
```

2. **Create Confirmation Controller**
```java
@RestController
@RequestMapping("/api/reservations")
public class ReservationConfirmationController {
    
    @GetMapping("/confirm/{token}")
    public ResponseEntity<ConfirmationResponse> confirm(@PathVariable String token) {
        // Validate token
        // Update reservation status
        // Return confirmation details
    }
    
    @GetMapping("/cancel/{token}")
    public ResponseEntity<CancellationResponse> cancel(@PathVariable String token) {
        // Similar to confirm
    }
}
```

3. **Update SMS Message**
```java
// In SmsService.java
String message = String.format(
    "Podsetnik: imate zakazan termin sutra u %s. " +
    "Potvrdite: %s/confirm/%s " +
    "Otkažite: %s/cancel/%s",
    time,
    baseUrl, confirmationToken,
    baseUrl, confirmationToken
);
```

### Frontend Changes

1. **Create Confirmation Page**
   - `/app/pages/public/confirmation/confirmation.component.ts`
   - Display reservation details
   - Show success/error messages
   - No authentication required (public page)

2. **Add Routing**
```typescript
{
  path: 'confirm/:token',
  component: ConfirmationComponent
}
```

3. **Update Admin Panel**
   - Show confirmation status in reservation list
   - Add filter for confirmed/unconfirmed appointments
   - Display confirmation timestamp

### Configuration

1. **Add Base URL to application.properties**
```properties
app.baseUrl=http://localhost:4200
# or production URL
```

2. **Update CORS Configuration**
   - Allow public access to confirmation endpoints

## 📎 Related Files

**Backend:**
- `/backend/demo/src/main/java/demo/demo/entity/Reservation.java`
- `/backend/demo/src/main/java/demo/demo/service/SmsService.java`
- `/backend/demo/src/main/java/demo/demo/scheduler/SmsReminderScheduler.java`

**Frontend:**
- New: `/frontend/salon-app/src/app/pages/public/confirmation/`
- `/frontend/salon-app/src/app/app.routes.ts`

## 🔒 Security Considerations

1. **Token Security**
   - Use UUID v4 for unpredictable tokens
   - Tokens should expire after appointment time
   - Validate token exists and is for future appointment
   - Rate limit confirmation attempts

2. **Input Validation**
   - Validate token format (UUID)
   - Prevent SQL injection
   - Sanitize all inputs

3. **Privacy**
   - Don't expose sensitive client information on confirmation page
   - Use HTTPS in production for all links
   - Don't include client details in SMS (only time)

## 📊 Analytics & Monitoring

### Metrics to Track:
- Confirmation rate (% of appointments confirmed)
- Time between SMS and confirmation
- Cancellation rate via link
- Popular confirmation times

### Database Schema:
Consider adding a `ReservationEvent` table for audit trail:
```java
@Entity
public class ReservationEvent {
    private Long id;
    private Long reservationId;
    private EventType type; // CREATED, SMS_SENT, CONFIRMED, CANCELLED
    private LocalDateTime timestamp;
    private String metadata;
}
```

## 🧪 Testing Requirements

- [ ] Unit tests for token generation and validation
- [ ] Integration tests for confirmation flow
- [ ] Test expired token handling
- [ ] Test invalid token handling
- [ ] Test duplicate confirmation attempts
- [ ] Test SMS link clicking (manual)
- [ ] Test mobile device compatibility

## 🎨 UX Considerations

### Confirmation Page Design:
- Clear success message
- Display appointment details (date, time, service)
- Salon contact information
- Call-to-action for rescheduling
- Mobile-friendly responsive design

### SMS Message Length:
- SMS has 160 character limit (single message)
- Consider using URL shortener for links
- Keep message concise and clear

Example:
```
Termin sutra u 14:00. 
Potvrdi: bit.ly/xyz123
Otkaži: bit.ly/xyz456
```

## 🏷️ Priority

**Medium** - Valuable feature for customer engagement, builds on existing SMS infrastructure

## 💡 Additional Considerations

1. **URL Shortening**
   - Consider using bitly or custom URL shortener
   - Long URLs consume SMS characters

2. **Multi-language Support**
   - Currently Serbian only
   - Consider adding language preference to client profile

3. **Notification Preferences**
   - Allow clients to opt-in/opt-out of SMS
   - Add preference for SMS vs Email

4. **Integration with Calendar**
   - Add .ics file download link
   - Allow adding to Google Calendar

5. **Reminder Escalation**
   - Send second reminder if not confirmed after X hours
   - Alert salon staff of unconfirmed appointments
