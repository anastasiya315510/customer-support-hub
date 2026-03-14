package il.co.perfectahr.customersupporthub.config;

import il.co.perfectahr.customersupporthub.domain.Customer;
import il.co.perfectahr.customersupporthub.domain.Role;
import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.repository.CustomerRepository;
import il.co.perfectahr.customersupporthub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads initial users and sample data when the repository is empty (e.g. first run).
 * Runs only when not in test profile so tests can control data.
 */
@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
@Profile("!test")
public class DataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        log.info("Loading initial data...");

        User admin = userRepository.save(User.builder()
                .username("admin")
                .password(passwordEncoder.encode("admin"))
                .role(Role.ADMIN)
                .name("Admin User")
                .email("admin@example.com")
                .build());

        User agent1 = userRepository.save(User.builder()
                .username("agent1")
                .password(passwordEncoder.encode("agent1"))
                .role(Role.AGENT)
                .name("Agent One")
                .email("agent1@example.com")
                .build());

        User agent2 = userRepository.save(User.builder()
                .username("agent2")
                .password(passwordEncoder.encode("agent2"))
                .role(Role.AGENT)
                .name("Agent Two")
                .email("agent2@example.com")
                .build());

        User customerUser = userRepository.save(User.builder()
                .username("customer1")
                .password(passwordEncoder.encode("customer1"))
                .role(Role.CUSTOMER)
                .build());

        Customer customer = customerRepository.save(Customer.builder()
                .name("Customer One")
                .email("customer1@example.com")
                .agent(agent1)
                .user(customerUser)
                .build());

        customerUser.setCustomerProfile(customer);
        userRepository.save(customerUser);

        log.info("Initial users: admin/admin, agent1/agent1, agent2/agent2, customer1/customer1");
    }
}
