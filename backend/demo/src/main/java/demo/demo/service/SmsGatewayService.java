package demo.demo.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Low-level client for SMSGate (android-sms-gateway).
 *
 * Sends a POST to {sms.gateway.base-url}/message with:
 *   Header: Authorization: Basic {base64(username:password)}
 *   Body:   { "phoneNumbers": ["+381..."], "message": "..." }
 */
@Service
public class SmsGatewayService {

    private static final Logger log = LoggerFactory.getLogger(SmsGatewayService.class);

    @Value("${sms.enabled:true}")
    private boolean enabled;

    @Value("${sms.gateway.base-url}")
    private String baseUrl;

    @Value("${sms.gateway.username:}")
    private String username;

    @Value("${sms.gateway.password:}")
    private String password;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Sends an SMS via SMSGate. Returns true if successful, false otherwise.
     * Does nothing and returns true if SMS is disabled.
     */
    public boolean send(String phoneNumber, String message) {
        if (!enabled) {
            log.info("SMS disabled — skipping send to {}", phoneNumber);
            return true;
        }

        String normalizedPhone = normalizePhone(phoneNumber);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String credentials = username + ":" + password;
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + encoded);

        Map<String, Object> body = Map.of(
                "phoneNumbers", List.of(normalizedPhone),
                "message", message
        );

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    baseUrl + "/message", entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("SMS sent successfully to {}", normalizedPhone);
                return true;
            } else {
                log.error("SMS gateway returned non-2xx: {} — {}", response.getStatusCode(), response.getBody());
                return false;
            }
        } catch (RestClientException e) {
            log.error("SMS gateway request failed for {}: {}", normalizedPhone, e.getMessage());
            return false;
        }
    }

    private String normalizePhone(String phone) {
        if (phone == null) return "";
        return phone.trim().replaceAll("[^0-9+]", "");
    }
}
