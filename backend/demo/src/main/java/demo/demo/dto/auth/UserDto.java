package demo.demo.dto.auth;

import demo.demo.domain.User;
import demo.demo.domain.enums.UserRole;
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
public class UserDto {

    private UUID id;
    private UUID salonId;
    private UUID employeeId;
    private String email;
    private String firstName;
    private String lastName;
    private UserRole role;
    private boolean active;
    private LocalDateTime lastLoginAt;

    public static UserDto from(User user) {
        return new UserDto(
                user.getId(),
                user.getSalonId(),
                user.getEmployeeId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRole(),
                user.isActive(),
                user.getLastLoginAt()
        );
    }
}
