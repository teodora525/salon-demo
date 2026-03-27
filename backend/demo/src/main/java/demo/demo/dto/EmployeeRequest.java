package demo.demo.dto;

import demo.demo.domain.enums.Role;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class EmployeeRequest {

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^\\+?[0-9]{6,15}$", message = "Phone number must contain only digits (optionally starting with +)")
    private String phoneNumber;

    @NotNull(message = "Role is required")
    private Role role;

    private LocalDate dateOfBirth;

    private String patronSaintDay;

    @Min(value = 1, message = "Max concurrent appointments must be at least 1")
    private int maxConcurrentAppts = 3;
}
