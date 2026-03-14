package il.co.perfectahr.customersupporthub.service;

import il.co.perfectahr.customersupporthub.domain.Customer;
import il.co.perfectahr.customersupporthub.domain.Role;
import il.co.perfectahr.customersupporthub.domain.Ticket;
import il.co.perfectahr.customersupporthub.domain.TicketStatus;
import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.dto.TicketRequest;
import il.co.perfectahr.customersupporthub.exception.ResourceNotFoundException;
import il.co.perfectahr.customersupporthub.repository.CustomerRepository;
import il.co.perfectahr.customersupporthub.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final CustomerRepository customerRepository;
    private final EntityManager entityManager;

    /** CUSTOMER creates a ticket for their own customer profile. */
    @Transactional
    public Ticket create(TicketRequest request, User currentUser) {
        Customer customer = getCustomerForCurrentUser(currentUser);
        Ticket ticket = Ticket.builder()
                .subject(request.getSubject())
                .description(request.getDescription())
                .customer(customer)
                .status(TicketStatus.OPEN)
                .build();
        return ticketRepository.save(ticket);
    }

    /** CUSTOMER: get tickets owned by them. AGENT: query/search tickets of their customers (?search= filters by subject/description). ADMIN: all tickets. */
    public List<Ticket> list(User currentUser, String search) {
        if (currentUser.getRole() == Role.CUSTOMER) {
            Customer c = getCustomerForCurrentUser(currentUser);
            return ticketRepository.findAllByCustomerIdOrderByCreatedAtDesc(c.getId());
        }
        if (currentUser.getRole() == Role.AGENT) {
            if (search != null && !search.isBlank()) {
                String pattern = likePattern(search.trim());
                return ticketRepository.searchByAgentId(currentUser.getId(), pattern);
            }
            return ticketRepository.findByCustomer_Agent_IdOrderByCreatedAtDesc(currentUser.getId());
        }
        if (currentUser.getRole() == Role.ADMIN) {
            return ticketRepository.findAllWithCustomer();
        }
        throw new AccessDeniedException("Cannot list tickets");
    }

    @Transactional(readOnly = true)
    public Ticket getById(Long id, User currentUser) {
        Ticket t = ticketRepository.findByIdWithCustomerAndAgent(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + id));
        ensureCanAccessTicket(t, currentUser);
        return t;
    }

    /** Updates ticket status. Only AGENT (for their customers) and ADMIN can change status. */
    @Transactional
    public Ticket updateStatus(Long id, TicketStatus status, User currentUser) {
        if (currentUser.getRole() == Role.CUSTOMER) {
            throw new AccessDeniedException("Only AGENT or ADMIN can update ticket status");
        }
        Ticket t = ticketRepository.findByIdWithCustomerAndAgent(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + id));
        ensureCanAccessTicket(t, currentUser);
        int updated = ticketRepository.updateStatusById(id, status);
        if (updated == 0) {
            throw new ResourceNotFoundException("Ticket not found: " + id);
        }
        entityManager.clear(); // so next find loads from DB
        return ticketRepository.findByIdWithCustomerAndAgent(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found: " + id));
    }

    /** Builds a LIKE pattern for substring match, escaping % and _ so they are literal. */
    private static String likePattern(String search) {
        String escaped = search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private Customer getCustomerForCurrentUser(User currentUser) {
        if (currentUser.getRole() != Role.CUSTOMER) {
            throw new IllegalArgumentException("Only CUSTOMER can create tickets for themselves");
        }
        return customerRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found for current user"));
    }

    private void ensureCanAccessTicket(Ticket t, User currentUser) {
        if (currentUser.getRole() == Role.ADMIN) return;
        if (currentUser.getRole() == Role.AGENT && t.getCustomer().getAgent().getId().equals(currentUser.getId())) return;
        if (currentUser.getRole() == Role.CUSTOMER && t.getCustomer().getUser() != null && t.getCustomer().getUser().getId().equals(currentUser.getId())) return;
        throw new AccessDeniedException("You do not have access to this ticket");
    }
}
