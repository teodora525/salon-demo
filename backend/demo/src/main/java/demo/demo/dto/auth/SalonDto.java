package demo.demo.dto.auth;

import demo.demo.domain.Salon;
import demo.demo.domain.enums.SalonStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SalonDto {

    private UUID id;
    private String name;
    private String slug;
    private String phone;
    private String address;
    private String logoUrl;
    private String currency;
    private String timezone;
    private SalonStatus status;
    private Integer maxWorkersShift1;
    private Integer maxWorkersShift2;

    public static SalonDto from(Salon salon) {
        if (salon == null) return null;
        return new SalonDto(
                salon.getId(),
                salon.getName(),
                salon.getSlug(),
                salon.getPhone(),
                salon.getAddress(),
                salon.getLogoUrl(),
                salon.getCurrency(),
                salon.getTimezone(),
                salon.getStatus(),
                salon.getMaxWorkersShift1(),
                salon.getMaxWorkersShift2()
        );
    }
}
