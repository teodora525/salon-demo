package demo.demo.dto.auth;

import demo.demo.domain.enums.SalonStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateSalonStatusRequest {

    @NotNull(message = "Status je obavezan")
    private SalonStatus status;
}
