package il.co.perfectahr.customersupporthub.dto;

import il.co.perfectahr.customersupporthub.domain.TicketStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateTicketStatusRequest {

    @NotNull(message = "Status is required")
    private TicketStatus status;
}
