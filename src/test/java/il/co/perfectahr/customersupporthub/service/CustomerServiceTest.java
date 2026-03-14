package il.co.perfectahr.customersupporthub.service;

import il.co.perfectahr.customersupporthub.domain.Customer;
import il.co.perfectahr.customersupporthub.domain.Role;
import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.dto.CustomerRequest;
import il.co.perfectahr.customersupporthub.exception.ResourceNotFoundException;
import il.co.perfectahr.customersupporthub.repository.CustomerRepository;
import il.co.perfectahr.customersupporthub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CustomerService customerService;

    private User agent;
    private Customer customer;

    @BeforeEach
    void setUp() {
        agent = User.builder().id(1L).username("agent1").role(Role.AGENT).build();
        customer = Customer.builder()
                .id(10L)
                .name("Test Customer")
                .email("test@example.com")
                .agent(agent)
                .build();
    }

    @Test
    void create_agentCreatesCustomer_savedWithCorrectAgent() {
        CustomerRequest request = new CustomerRequest();
        request.setName("New Customer");
        request.setEmail("new@example.com");
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(100L);
            return u;
        });
        when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> {
            Customer c = inv.getArgument(0);
            c.setId(2L);
            return c;
        });

        CustomerService.CreateCustomerResult result = customerService.create(request, agent, null);
        Customer created = result.customer();

        assertThat(created.getName()).isEqualTo("New Customer");
        assertThat(created.getAgent()).isEqualTo(agent);
        assertThat(result.initialPassword()).isNotNull();
        verify(customerRepository).save(any(Customer.class));
        verify(userRepository, org.mockito.Mockito.times(2)).save(any(User.class)); // new user + setCustomerProfile
    }

    @Test
    void getById_notFound_throwsResourceNotFoundException() {
        when(customerRepository.findByIdWithAgent(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getById(99L, agent))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void getById_agentAccessesOwnCustomer_returnsCustomer() {
        when(customerRepository.findByIdWithAgent(10L)).thenReturn(Optional.of(customer));

        Customer result = customerService.getById(10L, agent);

        assertThat(result).isEqualTo(customer);
    }

    @Test
    void getById_agentAccessesOtherAgentCustomer_throwsAccessDenied() {
        User otherAgent = User.builder().id(2L).username("agent2").role(Role.AGENT).build();
        customer.setAgent(otherAgent);
        when(customerRepository.findByIdWithAgent(10L)).thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> customerService.getById(10L, agent))
                .isInstanceOf(AccessDeniedException.class);
    }
}
