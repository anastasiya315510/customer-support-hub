package il.co.perfectahr.customersupporthub.web;

import il.co.perfectahr.customersupporthub.domain.Customer;
import il.co.perfectahr.customersupporthub.domain.Role;
import il.co.perfectahr.customersupporthub.domain.Ticket;
import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.repository.CustomerRepository;
import il.co.perfectahr.customersupporthub.repository.TicketRepository;
import il.co.perfectahr.customersupporthub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for API endpoints and security: role-based access, get-by-id never exposes initialPassword.
 */
@SpringBootTest
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private TicketRepository ticketRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    private User admin;
    private User agent1;
    private User agent2;
    private User customerUser;
    private Customer customer1;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        ticketRepository.deleteAll();
        customerRepository.deleteAll();
        userRepository.deleteAll();

        admin = userRepository.save(User.builder()
                .username("admin")
                .password(passwordEncoder.encode("admin"))
                .role(Role.ADMIN)
                .name("Admin")
                .email("admin@example.com")
                .build());
        agent1 = userRepository.save(User.builder()
                .username("agent1")
                .password(passwordEncoder.encode("agent1"))
                .role(Role.AGENT)
                .name("Agent One")
                .email("agent1@example.com")
                .build());
        agent2 = userRepository.save(User.builder()
                .username("agent2")
                .password(passwordEncoder.encode("agent2"))
                .role(Role.AGENT)
                .name("Agent Two")
                .email("agent2@example.com")
                .build());
        customerUser = userRepository.save(User.builder()
                .username("customer1")
                .password(passwordEncoder.encode("customer1"))
                .role(Role.CUSTOMER)
                .build());
        customer1 = customerRepository.save(Customer.builder()
                .name("Customer One")
                .email("customer1@example.com")
                .agent(agent1)
                .user(customerUser)
                .build());
        customerUser.setCustomerProfile(customer1);
        userRepository.save(customerUser);
    }

    private String token(String username, String password) throws Exception {
        ResultActions result = mockMvc.perform(post("/oauth2/token")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("grant_type", "password")
                        .param("username", username)
                        .param("password", password))
                .andExpect(status().isOk());
        return JsonPath.parse(result.andReturn().getResponse().getContentAsString()).read("$.access_token", String.class);
    }

    @Nested
    class Security {
        @Test
        void unauthenticated_getCustomers_returns401() throws Exception {
            mockMvc.perform(get("/api/customers"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void unauthenticated_getProfile_returns401() throws Exception {
            mockMvc.perform(get("/api/profile"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void unauthenticated_getTickets_returns401() throws Exception {
            mockMvc.perform(get("/api/tickets"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        void customer_cannotListCustomers_returns403() throws Exception {
            String t = token("customer1", "customer1");
            mockMvc.perform(get("/api/customers").header("Authorization", "Bearer " + t))
                    .andExpect(status().isForbidden());
        }

        @Test
        void customer_canGetOwnProfileByCustomerId() throws Exception {
            String t = token("customer1", "customer1");
            mockMvc.perform(get("/api/customers/" + customer1.getId()).header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Customer One"));
        }

        @Test
        void customer_cannotGetAnotherCustomer_returns403() throws Exception {
            Customer otherCustomer = customerRepository.save(Customer.builder()
                    .name("Other")
                    .email("other@example.com")
                    .agent(agent2)
                    .build());
            String t = token("customer1", "customer1");
            mockMvc.perform(get("/api/customers/" + otherCustomer.getId()).header("Authorization", "Bearer " + t))
                    .andExpect(status().isForbidden());
        }

        @Test
        void agent_cannotGetOtherAgentCustomer_returns403() throws Exception {
            Customer otherCustomer = customerRepository.save(Customer.builder()
                    .name("Other")
                    .email("other@example.com")
                    .agent(agent2)
                    .build());
            String t = token("agent1", "agent1");
            mockMvc.perform(get("/api/customers/" + otherCustomer.getId()).header("Authorization", "Bearer " + t))
                    .andExpect(status().isForbidden());
        }

        @Test
        void customer_cannotResetCustomerPassword_returns403() throws Exception {
            String t = token("customer1", "customer1");
            mockMvc.perform(put("/api/customers/1/reset-password")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"newPassword\":\"newpass123\"}"))
                    .andExpect(status().isForbidden());
        }

        @Test
        void agent_cannotResetOtherAgentCustomerPassword_returns403() throws Exception {
            Customer otherCustomer = customerRepository.save(Customer.builder()
                    .name("Other")
                    .email("other@example.com")
                    .agent(agent2)
                    .build());
            String t = token("agent1", "agent1");
            mockMvc.perform(put("/api/customers/" + otherCustomer.getId() + "/reset-password")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"newPassword\":\"newpass123\"}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    class Customers {
        @Test
        void getCustomerById_doesNotIncludeInitialPassword() throws Exception {
            String t = token("agent1", "agent1");
            mockMvc.perform(get("/api/customers/" + customer1.getId()).header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(customer1.getId()))
                    .andExpect(jsonPath("$.name").value("Customer One"))
                    .andExpect(jsonPath("$.initialPassword").doesNotExist());
        }

        @Test
        void createCustomer_asAgent_returnsInitialPasswordInResponseOnly() throws Exception {
            String t = token("agent1", "agent1");
            String json = mockMvc.perform(post("/api/customers")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"New Co\",\"email\":\"new@example.com\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.initialPassword").exists())
                    .andReturn().getResponse().getContentAsString();
            Long id = JsonPath.parse(json).read("$.id", Long.class);
            // Get by id must not return initialPassword
            mockMvc.perform(get("/api/customers/" + id).header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.initialPassword").doesNotExist());
        }

        @Test
        void listCustomers_asAgent_returnsOnlyOwnCustomers() throws Exception {
            customerRepository.save(Customer.builder().name("Other").email("o@e.com").agent(agent2).build());
            String t = token("agent1", "agent1");
            mockMvc.perform(get("/api/customers").header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].name").value("Customer One"));
        }

        @Test
        void updateCustomer_asAgent_succeeds() throws Exception {
            String t = token("agent1", "agent1");
            mockMvc.perform(put("/api/customers/" + customer1.getId())
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Updated Name\",\"email\":\"updated@example.com\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Updated Name"));
        }

        @Test
        void resetCustomerPassword_asAgent_succeeds() throws Exception {
            String t = token("agent1", "agent1");
            mockMvc.perform(put("/api/customers/" + customer1.getId() + "/reset-password")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"newPassword\":\"newpass123\"}"))
                    .andExpect(status().isNoContent());
        }
    }

    @Nested
    class Tickets {
        @Test
        void customer_createTicket_succeeds() throws Exception {
            String t = token("customer1", "customer1");
            mockMvc.perform(post("/api/tickets")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"subject\":\"Help\",\"description\":\"I need help\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.subject").value("Help"));
        }

        @Test
        void customer_listTickets_returnsOnlyOwn() throws Exception {
            Ticket ticket = ticketRepository.save(Ticket.builder()
                    .subject("My ticket")
                    .description("Desc")
                    .customer(customer1)
                    .build());
            String t = token("customer1", "customer1");
            mockMvc.perform(get("/api/tickets").header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].subject").value("My ticket"));
        }

        @Test
        void agent_listTickets_returnsCustomersTickets() throws Exception {
            ticketRepository.save(Ticket.builder().subject("T1").description("D1").customer(customer1).build());
            String t = token("agent1", "agent1");
            mockMvc.perform(get("/api/tickets").header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1));
        }

        @Test
        void agent_searchTickets_filtersBySubjectOrDescription() throws Exception {
            ticketRepository.save(Ticket.builder().subject("Out of memory").description("Error").customer(customer1).build());
            ticketRepository.save(Ticket.builder().subject("Login").description("Cannot login").customer(customer1).build());
            String t = token("agent1", "agent1");
            mockMvc.perform(get("/api/tickets?search=memory").header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].subject").value("Out of memory"));
        }

        @Test
        void customer_searchParam_ignored_returnsAllOwnTickets() throws Exception {
            ticketRepository.save(Ticket.builder().subject("A").description("B").customer(customer1).build());
            ticketRepository.save(Ticket.builder().subject("C").description("D").customer(customer1).build());
            String t = token("customer1", "customer1");
            mockMvc.perform(get("/api/tickets?search=foo").header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2));
        }

        @Test
        void agent_updateTicketStatus_succeeds() throws Exception {
            Ticket ticket = ticketRepository.save(Ticket.builder()
                    .subject("Help").description("Need help").customer(customer1).build());
            String t = token("agent1", "agent1");
            mockMvc.perform(patch("/api/tickets/" + ticket.getId() + "/status")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"IN_PROGRESS\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        }

        @Test
        void customer_updateTicketStatus_returns403() throws Exception {
            Ticket ticket = ticketRepository.save(Ticket.builder()
                    .subject("Help").description("Need help").customer(customer1).build());
            String t = token("customer1", "customer1");
            mockMvc.perform(patch("/api/tickets/" + ticket.getId() + "/status")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"RESOLVED\"}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    class Profile {
        @Test
        void getProfile_asCustomer_returnsCustomerProfile() throws Exception {
            String t = token("customer1", "customer1");
            mockMvc.perform(get("/api/profile").header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Customer One"));
        }

        @Test
        void updateProfile_asCustomer_succeeds() throws Exception {
            String t = token("customer1", "customer1");
            mockMvc.perform(put("/api/profile")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"New Name\",\"email\":\"new@example.com\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("New Name"));
        }

        @Test
        void changePassword_withCorrectCurrent_succeeds() throws Exception {
            String t = token("customer1", "customer1");
            mockMvc.perform(put("/api/profile/password")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"currentPassword\":\"customer1\",\"newPassword\":\"newpass123\"}"))
                    .andExpect(status().isNoContent());
            // Login with new password
            mockMvc.perform(post("/oauth2/token")
                            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                            .param("grant_type", "password")
                            .param("username", "customer1")
                            .param("password", "newpass123"))
                    .andExpect(status().isOk());
        }

        @Test
        void changePassword_withWrongCurrent_returns400() throws Exception {
            String t = token("customer1", "customer1");
            mockMvc.perform(put("/api/profile/password")
                            .header("Authorization", "Bearer " + t)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"currentPassword\":\"wrong\",\"newPassword\":\"newpass123\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    class Admin {
        @Test
        void admin_listCustomers_returnsAll() throws Exception {
            customerRepository.save(Customer.builder().name("Other").email("o@e.com").agent(agent2).build());
            String t = token("admin", "admin");
            mockMvc.perform(get("/api/customers").header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2));
        }

        @Test
        void admin_getAnyCustomer_succeeds() throws Exception {
            Customer other = customerRepository.save(Customer.builder().name("Other").email("o@e.com").agent(agent2).build());
            String t = token("admin", "admin");
            mockMvc.perform(get("/api/customers/" + other.getId()).header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Other"))
                    .andExpect(jsonPath("$.initialPassword").doesNotExist());
        }
    }
}
