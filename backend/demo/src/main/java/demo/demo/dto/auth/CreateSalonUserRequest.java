package demo.demo.dto.auth;

import demo.demo.domain.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class CreateSalonUserRequest {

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

    @NotNull(message = "Uloga je obavezna")
    private UserRole role;

    private UUID employeeId;
}
