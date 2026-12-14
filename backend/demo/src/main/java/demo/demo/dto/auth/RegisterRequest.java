package demo.demo.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {

    @NotBlank(message = "Naziv salona je obavezan")
    @Size(max = 100)
    private String salonName;

    @Size(max = 30)
    private String salonPhone;

    @Size(max = 255)
    private String salonAddress;

    @Size(max = 10)
    private String currency;

    @NotBlank(message = "Ime je obavezno")
    @Size(max = 50)
    private String firstName;

    @NotBlank(message = "Prezime je obavezno")
    @Size(max = 50)
    private String lastName;

    @NotBlank(message = "Email je obavezan")
    @Email(message = "Email format nije ispravan")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Lozinka je obavezna")
    @Size(min = 6, max = 100, message = "Lozinka mora imati najmanje 6 karaktera")
    private String password;
}
