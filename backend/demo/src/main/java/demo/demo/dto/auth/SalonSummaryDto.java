package demo.demo.dto.auth;

import demo.demo.domain.Salon;
import demo.demo.domain.enums.SalonStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SalonSummaryDto {

    private UUID id;
    private String name;
    private String slug;
    private String phone;
    private String address;
    private String currency;
    private SalonStatus status;
    private boolean active;
    private String ownerEmail;
    private String ownerName;
    private long userCount;
    private LocalDateTime createdAt;

    public static SalonSummaryDto from(Salon salon, String ownerEmail, String ownerName, long userCount) {
        return new SalonSummaryDto(
                salon.getId(),
                salon.getName(),
                salon.getSlug(),
                salon.getPhone(),
                salon.getAddress(),
                salon.getCurrency(),
                salon.getStatus(),
                salon.isActive(),
                ownerEmail,
                ownerName,
                userCount,
                salon.getCreatedAt()
        );
    }
}
