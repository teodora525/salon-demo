package demo.demo.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChangePasswordRequest {

    @NotBlank(message = "Trenutna lozinka je obavezna")
    private String currentPassword;

    @NotBlank(message = "Nova lozinka je obavezna")
    @Size(min = 6, max = 100, message = "Nova lozinka mora imati najmanje 6 karaktera")
    private String newPassword;
}
