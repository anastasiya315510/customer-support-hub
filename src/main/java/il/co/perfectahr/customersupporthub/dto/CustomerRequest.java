package il.co.perfectahr.customersupporthub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CustomerRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 255)
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 255)
    private String email;

    /** Optional: use this as login username. If not set, username is derived from email (e.g. part before @). */
    @Size(min = 1, max = 255)
    private String username;

    /** Optional: use this as initial password. If not set, a random password is generated and returned in the response. */
    @Size(max = 255)
    private String password;
}
