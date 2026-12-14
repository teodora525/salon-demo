package demo.demo.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SalonProfileUpdateRequest {

    @NotBlank(message = "Naziv salona je obavezan")
    @Size(max = 100)
    private String name;

    @Size(max = 30)
    private String phone;

    @Size(max = 255)
    private String address;

    @Size(max = 500)
    private String logoUrl;

    @NotBlank(message = "Valuta je obavezna")
    @Size(max = 10)
    private String currency;

    @NotBlank(message = "Vremenska zona je obavezna")
    @Size(max = 50)
    private String timezone;
}
