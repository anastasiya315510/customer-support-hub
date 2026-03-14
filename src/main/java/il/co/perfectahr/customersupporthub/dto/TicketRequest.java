package il.co.perfectahr.customersupporthub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class TicketRequest {

    @NotBlank(message = "Subject is required")
    @Size(max = 500)
    private String subject;

    @NotBlank(message = "Description is required")
    @Size(max = 10000)
    private String description;
}
