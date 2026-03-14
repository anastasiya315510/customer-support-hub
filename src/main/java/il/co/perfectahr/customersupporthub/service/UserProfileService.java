package il.co.perfectahr.customersupporthub.service;

import il.co.perfectahr.customersupporthub.domain.Customer;
import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.dto.ProfileRequest;
import il.co.perfectahr.customersupporthub.exception.ResourceNotFoundException;
import il.co.perfectahr.customersupporthub.repository.CustomerRepository;
import il.co.perfectahr.customersupporthub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for "my profile": AGENT updates User name/email; CUSTOMER updates linked Customer name/email.
 */
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    /** Returns profile payload for current user (AGENT: user name/email; CUSTOMER: linked customer). */
    public ProfileResponse getMyProfile(User currentUser) {
        if (currentUser.getRole() == il.co.perfectahr.customersupporthub.domain.Role.CUSTOMER) {
            Customer c = customerRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
            return ProfileResponse.fromCustomer(c);
        }
        return ProfileResponse.fromUser(currentUser);
    }

    /** Updates own profile: AGENT -> User; CUSTOMER -> linked Customer. */
    @Transactional
    public ProfileResponse updateMyProfile(ProfileRequest request, User currentUser) {
        if (currentUser.getRole() == il.co.perfectahr.customersupporthub.domain.Role.CUSTOMER) {
            Customer c = customerRepository.findByUserId(currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found"));
            c.setName(request.getName());
            c.setEmail(request.getEmail());
            customerRepository.save(c);
            return ProfileResponse.fromCustomer(c);
        }
        currentUser.setName(request.getName());
        currentUser.setEmail(request.getEmail());
        userRepository.save(currentUser);
        return ProfileResponse.fromUser(currentUser);
    }

    /** Changes the current user's password. Fails if current password does not match. */
    @Transactional
    public void changePassword(User currentUser, String currentPassword, String newPassword) {
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IllegalArgumentException("Current password is required");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("New password is required");
        }
        // Re-load user in this transaction to avoid merging a detached entity with lazy refs (LazyInitializationException)
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String encodedPassword = user.getPassword();
        if (encodedPassword == null || encodedPassword.isBlank()) {
            throw new IllegalArgumentException("Account has no password set; cannot change password");
        }
        try {
            if (!passwordEncoder.matches(currentPassword, encodedPassword)) {
                throw new IllegalArgumentException("Current password is incorrect");
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ProfileResponse {
        private String name;
        private String email;

        public static ProfileResponse fromUser(User u) {
            return ProfileResponse.builder().name(u.getName()).email(u.getEmail()).build();
        }

        public static ProfileResponse fromCustomer(Customer c) {
            return ProfileResponse.builder().name(c.getName()).email(c.getEmail()).build();
        }
    }
}
