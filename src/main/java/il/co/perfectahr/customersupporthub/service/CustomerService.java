package il.co.perfectahr.customersupporthub.service;

import il.co.perfectahr.customersupporthub.domain.Customer;
import il.co.perfectahr.customersupporthub.domain.Role;
import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.dto.CustomerRequest;
import il.co.perfectahr.customersupporthub.dto.ProfileRequest;
import il.co.perfectahr.customersupporthub.exception.ResourceNotFoundException;
import il.co.perfectahr.customersupporthub.repository.CustomerRepository;
import il.co.perfectahr.customersupporthub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class CustomerService {

    /** Result of creating a customer: the entity and, if a login was created, the initial password (returned once). */
    public static record CreateCustomerResult(Customer customer, String initialPassword) {}

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * AGENT creates a new customer. A login account is always created so the customer can sign in.
     * Username is derived from email (or use request username if provided); password is generated
     * or taken from request. The response includes username and initialPassword so the agent can
     * pass them to the customer. ADMIN can pass agentId to assign to another agent.
     */
    @Transactional
    public CreateCustomerResult create(CustomerRequest request, User currentUser, Long agentIdOverride) {
        User agent = resolveAgent(currentUser, agentIdOverride);
        if (agent.getRole() != Role.AGENT) {
            throw new IllegalArgumentException("Customer must be assigned to an AGENT");
        }
        boolean agentSetPassword = request.getPassword() != null && !request.getPassword().isBlank();
        String username = deriveUniqueUsername(request);
        String initialPassword = agentSetPassword ? request.getPassword() : generateRandomPassword();

        User customerUser = userRepository.save(User.builder()
                .username(username)
                .password(passwordEncoder.encode(initialPassword))
                .role(Role.CUSTOMER)
                .build());

        Customer customer = Customer.builder()
                .name(request.getName())
                .email(request.getEmail())
                .agent(agent)
                .user(customerUser)
                .build();
        customer = customerRepository.save(customer);
        customerUser.setCustomerProfile(customer);
        userRepository.save(customerUser);

        return new CreateCustomerResult(customer, initialPassword);
    }

    private String deriveUniqueUsername(CustomerRequest request) {
        String base;
        if (request.getUsername() != null && !request.getUsername().isBlank()) {
            base = request.getUsername().trim().toLowerCase().replaceAll("[^a-z0-9._-]", "");
            if (base.isEmpty()) base = "customer";
        } else {
            String email = request.getEmail().trim();
            int at = email.indexOf('@');
            base = (at > 0 ? email.substring(0, at) : email).toLowerCase().replaceAll("[^a-z0-9._-]", "");
            if (base.isEmpty()) base = "customer";
        }
        String username = base;
        for (int n = 1; userRepository.existsByUsername(username); n++) {
            username = base + "_" + n;
        }
        return username;
    }

    private static String generateRandomPassword() {
        String chars = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKMNPQRSTUVWXYZ23456789";
        ThreadLocalRandom r = ThreadLocalRandom.current();
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }

    /** List customers for the current agent (or all for ADMIN). */
    public List<Customer> listForAgent(User currentUser) {
        if (currentUser.getRole() == Role.ADMIN) {
            return customerRepository.findAllWithAgent();
        }
        if (currentUser.getRole() != Role.AGENT) {
            throw new AccessDeniedException("Only AGENT or ADMIN can list customers");
        }
        return customerRepository.findAllByAgentId(currentUser.getId());
    }

    public Customer getById(Long id, User currentUser) {
        Customer c = customerRepository.findByIdWithAgent(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + id));
        ensureCanAccessCustomer(c, currentUser);
        return c;
    }

    /** Update customer profile. Allowed for AGENT (own customers), CUSTOMER (own profile), ADMIN. */
    @Transactional
    public Customer update(Long id, ProfileRequest request, User currentUser) {
        Customer c = customerRepository.findByIdWithAgent(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + id));
        ensureCanAccessCustomer(c, currentUser);
        c.setName(request.getName());
        c.setEmail(request.getEmail());
        return customerRepository.save(c);
    }

    /** Resets the customer's login password. ADMIN can reset any customer; AGENT only their own. */
    @Transactional
    public void resetCustomerPassword(Long customerId, String newPassword, User currentUser) {
        if (currentUser.getRole() == Role.CUSTOMER) {
            throw new AccessDeniedException("Only AGENT or ADMIN can reset a customer's password");
        }
        Customer c = customerRepository.findByIdWithAgent(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + customerId));
        ensureCanAccessCustomer(c, currentUser);
        User loginUser = c.getUser();
        if (loginUser == null) {
            throw new IllegalStateException("Customer has no login account");
        }
        loginUser.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(loginUser);
    }

    private User resolveAgent(User currentUser, Long agentIdOverride) {
        if (currentUser.getRole() == Role.ADMIN && agentIdOverride != null) {
            return userRepository.findById(agentIdOverride)
                    .orElseThrow(() -> new ResourceNotFoundException("Agent not found: " + agentIdOverride));
        }
        return currentUser;
    }

    private void ensureCanAccessCustomer(Customer c, User currentUser) {
        if (currentUser.getRole() == Role.ADMIN) return;
        if (currentUser.getRole() == Role.AGENT && c.getAgent().getId().equals(currentUser.getId())) return;
        if (currentUser.getRole() == Role.CUSTOMER && c.getUser() != null && c.getUser().getId().equals(currentUser.getId())) return;
        throw new AccessDeniedException("You do not have access to this customer");
    }
}
