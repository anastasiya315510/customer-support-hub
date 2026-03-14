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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private jakarta.persistence.EntityManager entityManager;

    @InjectMocks
    private TicketService ticketService;

    private User agent;
    private User customerUser;
    private Customer customer;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        agent = User.builder().id(1L).username("agent1").role(Role.AGENT).build();
        customerUser = User.builder().id(2L).username("customer1").role(Role.CUSTOMER).build();
        customer = Customer.builder().id(10L).name("Customer One").email("c@e.com").agent(agent).user(customerUser).build();
        ticket = Ticket.builder().id(1L).subject("Help").description("Need help").customer(customer).status(TicketStatus.OPEN).build();
    }

    @Test
    void create_asCustomer_savesTicket() {
        when(customerRepository.findByUserId(2L)).thenReturn(Optional.of(customer));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));
        TicketRequest request = new TicketRequest();
        request.setSubject("Help");
        request.setDescription("Need help");

        Ticket result = ticketService.create(request, customerUser);

        assertThat(result.getSubject()).isEqualTo("Help");
        assertThat(result.getCustomer()).isEqualTo(customer);
        verify(ticketRepository).save(any(Ticket.class));
    }

    @Test
    void list_asCustomer_ignoresSearch_returnsAllOwnTickets() {
        when(customerRepository.findByUserId(2L)).thenReturn(Optional.of(customer));
        when(ticketRepository.findAllByCustomerIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(ticket));

        List<Ticket> result = ticketService.list(customerUser, "foo");

        assertThat(result).hasSize(1).containsExactly(ticket);
        verify(ticketRepository).findAllByCustomerIdOrderByCreatedAtDesc(10L);
    }

    @Test
    void list_asAgent_withoutSearch_returnsAllCustomersTickets() {
        when(ticketRepository.findByCustomer_Agent_IdOrderByCreatedAtDesc(1L)).thenReturn(List.of(ticket));

        List<Ticket> result = ticketService.list(agent, null);

        assertThat(result).hasSize(1).containsExactly(ticket);
        verify(ticketRepository).findByCustomer_Agent_IdOrderByCreatedAtDesc(1L);
    }

    @Test
    void list_asAgent_withSearch_callsSearchByAgentId() {
        when(ticketRepository.searchByAgentId(eq(1L), any())).thenReturn(List.of(ticket));

        List<Ticket> result = ticketService.list(agent, "help");

        assertThat(result).hasSize(1).containsExactly(ticket);
        verify(ticketRepository).searchByAgentId(eq(1L), eq("%help%"));
    }

    @Test
    void list_asAdmin_returnsAllTickets() {
        when(ticketRepository.findAllWithCustomer()).thenReturn(List.of(ticket));

        List<Ticket> result = ticketService.list(User.builder().id(99L).role(Role.ADMIN).build(), "anything");

        assertThat(result).hasSize(1);
        verify(ticketRepository).findAllWithCustomer();
    }

    @Test
    void getById_notFound_throwsResourceNotFoundException() {
        when(ticketRepository.findByIdWithCustomerAndAgent(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getById(99L, agent))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void getById_agentAccessesOwnCustomerTicket_returnsTicket() {
        when(ticketRepository.findByIdWithCustomerAndAgent(1L)).thenReturn(Optional.of(ticket));

        Ticket result = ticketService.getById(1L, agent);

        assertThat(result).isEqualTo(ticket);
    }

    @Test
    void getById_agentAccessesOtherAgentTicket_throwsAccessDenied() {
        User otherAgent = User.builder().id(3L).role(Role.AGENT).build();
        Customer otherCustomer = Customer.builder().id(20L).agent(otherAgent).build();
        Ticket otherTicket = Ticket.builder().id(2L).customer(otherCustomer).build();
        when(ticketRepository.findByIdWithCustomerAndAgent(2L)).thenReturn(Optional.of(otherTicket));

        assertThatThrownBy(() -> ticketService.getById(2L, agent))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateStatus_agent_updatesTicketStatus() {
        when(ticketRepository.findByIdWithCustomerAndAgent(1L))
                .thenReturn(Optional.of(ticket))
                .thenReturn(Optional.of(Ticket.builder().id(1L).subject("Help").description("Need help").customer(customer).status(TicketStatus.IN_PROGRESS).build()));
        when(ticketRepository.updateStatusById(1L, TicketStatus.IN_PROGRESS)).thenReturn(1);

        Ticket result = ticketService.updateStatus(1L, TicketStatus.IN_PROGRESS, agent);

        assertThat(result.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        verify(ticketRepository).updateStatusById(1L, TicketStatus.IN_PROGRESS);
    }

    @Test
    void updateStatus_customer_throwsAccessDenied() {
        assertThatThrownBy(() -> ticketService.updateStatus(1L, TicketStatus.RESOLVED, customerUser))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Only AGENT or ADMIN");
    }
}
