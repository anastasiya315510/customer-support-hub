package il.co.perfectahr.customersupporthub.web;

import il.co.perfectahr.customersupporthub.domain.Ticket;
import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.dto.TicketRequest;
import il.co.perfectahr.customersupporthub.dto.TicketResponse;
import il.co.perfectahr.customersupporthub.dto.UpdateTicketStatusRequest;
import il.co.perfectahr.customersupporthub.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final CurrentUserResolver currentUserResolver;

    @PostMapping
    public ResponseEntity<TicketResponse> create(
            @Valid @RequestBody TicketRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        Ticket created = ticketService.create(request, user);
        return ResponseEntity.status(HttpStatus.CREATED).body(TicketResponse.from(created));
    }

    @GetMapping
    public List<TicketResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String search) {
        User user = currentUserResolver.resolve(jwt);
        return ticketService.list(user, search).stream()
                .map(TicketResponse::from)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public TicketResponse getById(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        return TicketResponse.from(ticketService.getById(id, user));
    }

    @PatchMapping("/{id}/status")
    public TicketResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketStatusRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        return TicketResponse.from(ticketService.updateStatus(id, request.getStatus(), user));
    }
}
