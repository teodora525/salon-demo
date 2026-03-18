package demo.demo.service;

import demo.demo.domain.Reservation;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SmsService {

    @Value("${sms.enabled:true}")
    private boolean enabled;

    @Value("${sms.gateway.baseUrl}")
    private String baseUrl;

    @Value("${sms.gateway.token}")
    private String token;

    @Value("${app.base-url:http://localhost:8080}")
    private String appBaseUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public void sendReminder(Reservation r) {
        if (!enabled) return;

        String to = normalizePhone(r.getClient().getPhoneNumber());
        String msg = buildMessage(r);

        // primer payload-a (zavisi od aplikacije)
        Map<String, Object> body = new HashMap<>();
        body.put("to", to);
        body.put("message", msg);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + token);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        // primer endpoint-a (zavisi od aplikacije)
        ResponseEntity<String> resp =
                restTemplate.postForEntity(baseUrl + "/send", entity, String.class);

        if (!resp.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("SMS gateway error: " + resp.getStatusCode() + " " + resp.getBody());
        }
    }

    private String buildMessage(Reservation r) {
        String time = r.getStartTime().toLocalTime().toString().substring(0, 5);
        String base = "Podsetnik: imate zakazan termin sutra u " + time + ". Vidimo se!";
        if (r.getConfirmationToken() != null) {
            base += " Potvrdite dolazak: " + appBaseUrl + "/api/reservations/confirm?token=" + r.getConfirmationToken();
        }
        return base;
    }

    private String normalizePhone(String phone) {
        if (phone == null) return null;
        return phone.trim().replaceAll("[^0-9+]", "");
    }
}
