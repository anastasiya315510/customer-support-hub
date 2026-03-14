package il.co.perfectahr.customersupporthub.service;

import il.co.perfectahr.customersupporthub.domain.Customer;
import il.co.perfectahr.customersupporthub.domain.Role;
import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.dto.ProfileRequest;
import il.co.perfectahr.customersupporthub.exception.ResourceNotFoundException;
import il.co.perfectahr.customersupporthub.repository.CustomerRepository;
import il.co.perfectahr.customersupporthub.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserProfileService userProfileService;

    private User agent;
    private User customerUser;
    private Customer customer;

    @BeforeEach
    void setUp() {
        agent = User.builder()
                .id(1L)
                .username("agent1")
                .password("encoded")
                .role(Role.AGENT)
                .name("Agent One")
                .email("agent1@example.com")
                .build();
        customerUser = User.builder()
                .id(2L)
                .username("customer1")
                .password("encoded")
                .role(Role.CUSTOMER)
                .build();
        customer = Customer.builder()
                .id(10L)
                .name("Customer One")
                .email("customer1@example.com")
                .build();
    }

    @Nested
    class GetMyProfile {
        @Test
        void agent_returnsUserProfile() {
            UserProfileService.ProfileResponse result = userProfileService.getMyProfile(agent);

            assertThat(result.getName()).isEqualTo("Agent One");
            assertThat(result.getEmail()).isEqualTo("agent1@example.com");
        }

        @Test
        void customer_returnsCustomerProfile() {
            when(customerRepository.findByUserId(2L)).thenReturn(Optional.of(customer));

            UserProfileService.ProfileResponse result = userProfileService.getMyProfile(customerUser);

            assertThat(result.getName()).isEqualTo("Customer One");
            assertThat(result.getEmail()).isEqualTo("customer1@example.com");
        }

        @Test
        void customer_noCustomerProfile_throwsResourceNotFoundException() {
            when(customerRepository.findByUserId(2L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userProfileService.getMyProfile(customerUser))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Customer profile not found");
        }
    }

    @Nested
    class UpdateMyProfile {
        @Test
        void agent_updatesUserAndReturnsResponse() {
            ProfileRequest request = new ProfileRequest();
            request.setName("New Name");
            request.setEmail("new@example.com");
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            UserProfileService.ProfileResponse result = userProfileService.updateMyProfile(request, agent);

            assertThat(agent.getName()).isEqualTo("New Name");
            assertThat(agent.getEmail()).isEqualTo("new@example.com");
            assertThat(result.getName()).isEqualTo("New Name");
            assertThat(result.getEmail()).isEqualTo("new@example.com");
            verify(userRepository).save(agent);
        }

        @Test
        void customer_updatesCustomerAndReturnsResponse() {
            when(customerRepository.findByUserId(2L)).thenReturn(Optional.of(customer));
            when(customerRepository.save(any(Customer.class))).thenAnswer(inv -> inv.getArgument(0));
            ProfileRequest request = new ProfileRequest();
            request.setName("Updated Customer");
            request.setEmail("updated@example.com");

            UserProfileService.ProfileResponse result = userProfileService.updateMyProfile(request, customerUser);

            assertThat(customer.getName()).isEqualTo("Updated Customer");
            assertThat(customer.getEmail()).isEqualTo("updated@example.com");
            assertThat(result.getName()).isEqualTo("Updated Customer");
            assertThat(result.getEmail()).isEqualTo("updated@example.com");
            verify(customerRepository).save(customer);
        }

        @Test
        void customer_noCustomerProfile_throwsResourceNotFoundException() {
            when(customerRepository.findByUserId(2L)).thenReturn(Optional.empty());
            ProfileRequest request = new ProfileRequest();
            request.setName("A");
            request.setEmail("a@b.com");

            assertThatThrownBy(() -> userProfileService.updateMyProfile(request, customerUser))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Customer profile not found");
        }
    }

    @Nested
    class ChangePassword {
        @Test
        void correctCurrentPassword_updatesAndSaves() {
            User managedUser = User.builder().id(2L).username("customer1").password("encoded").role(Role.CUSTOMER).build();
            when(userRepository.findById(2L)).thenReturn(Optional.of(managedUser));
            when(passwordEncoder.matches("oldpass", "encoded")).thenReturn(true);
            when(passwordEncoder.encode("newpass")).thenReturn("newEncoded");
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            userProfileService.changePassword(customerUser, "oldpass", "newpass");

            assertThat(managedUser.getPassword()).isEqualTo("newEncoded");
            verify(userRepository).save(managedUser);
        }

        @Test
        void wrongCurrentPassword_throwsIllegalArgumentException() {
            User managedUser = User.builder().id(2L).password("encoded").build();
            when(userRepository.findById(2L)).thenReturn(Optional.of(managedUser));
            when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

            assertThatThrownBy(() -> userProfileService.changePassword(customerUser, "wrong", "newpass"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Current password is incorrect");
        }

        @Test
        void nullCurrentPassword_throwsIllegalArgumentException() {
            assertThatThrownBy(() -> userProfileService.changePassword(customerUser, null, "newpass"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Current password is required");
        }

        @Test
        void blankCurrentPassword_throwsIllegalArgumentException() {
            assertThatThrownBy(() -> userProfileService.changePassword(customerUser, "   ", "newpass"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Current password is required");
        }

        @Test
        void nullNewPassword_throwsIllegalArgumentException() {
            User managedUser = User.builder().id(2L).password("encoded").build();
            when(userRepository.findById(2L)).thenReturn(Optional.of(managedUser));
            when(passwordEncoder.matches("old", "encoded")).thenReturn(true);

            assertThatThrownBy(() -> userProfileService.changePassword(customerUser, "old", null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("New password is required");
        }

        @Test
        void blankNewPassword_throwsIllegalArgumentException() {
            User managedUser = User.builder().id(2L).password("encoded").build();
            when(userRepository.findById(2L)).thenReturn(Optional.of(managedUser));
            when(passwordEncoder.matches("old", "encoded")).thenReturn(true);

            assertThatThrownBy(() -> userProfileService.changePassword(customerUser, "old", "   "))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("New password is required");
        }

        @Test
        void userNotFound_throwsResourceNotFoundException() {
            when(userRepository.findById(2L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userProfileService.changePassword(customerUser, "old", "newpass"))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("User not found");
        }

        @Test
        void storedPasswordNull_throwsIllegalArgumentException() {
            User managedUser = User.builder().id(2L).password(null).build();
            when(userRepository.findById(2L)).thenReturn(Optional.of(managedUser));

            assertThatThrownBy(() -> userProfileService.changePassword(customerUser, "old", "newpass"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Account has no password set");
        }
    }
}
