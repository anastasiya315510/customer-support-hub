package il.co.perfectahr.customersupporthub.web;

import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Resolves the current User entity from the JWT (username is stored in the token subject).
 */
@Component
@RequiredArgsConstructor
public class CurrentUserResolver {

    private final UserRepository userRepository;

    public User resolve(Jwt jwt) {
        String username = jwt.getSubject();
        if (username == null) {
            throw new IllegalStateException("JWT has no subject");
        }
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("User not found: " + username));
    }
}
