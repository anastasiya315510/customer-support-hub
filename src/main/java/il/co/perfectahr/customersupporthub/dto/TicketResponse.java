package il.co.perfectahr.customersupporthub.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import il.co.perfectahr.customersupporthub.domain.Ticket;
import il.co.perfectahr.customersupporthub.domain.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketResponse {

    private Long id;
    private String subject;
    private String description;
    private Long customerId;
    @JsonInclude(JsonInclude.Include.ALWAYS) // always present so clients see status
    private TicketStatus status;
    private Instant createdAt;

    public static TicketResponse from(Ticket t) {
        return TicketResponse.builder()
                .id(t.getId())
                .subject(t.getSubject())
                .description(t.getDescription())
                .customerId(t.getCustomer() != null ? t.getCustomer().getId() : null)
                .status(t.getStatus() != null ? t.getStatus() : TicketStatus.OPEN)
                .createdAt(t.getCreatedAt())
                .build();
    }

    /** Ensures status is never null when serialized (e.g. legacy rows or builder without status). */
    public TicketStatus getStatus() {
        return status != null ? status : TicketStatus.OPEN;
    }
}
