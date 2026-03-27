package demo.demo.dto;

import demo.demo.domain.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ClientRequest {

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[0-9]{6,15}$", message = "Phone number must contain only digits (optionally starting with +)")
    private String phoneNumber;

    private String email;

    private Gender gender;

    private LocalDate dateOfBirth;

    private String hairdresserNotes;
}
