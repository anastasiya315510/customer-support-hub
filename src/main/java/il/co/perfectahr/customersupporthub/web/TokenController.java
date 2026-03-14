package il.co.perfectahr.customersupporthub.web;

import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.dto.OAuthErrorResponse;
import il.co.perfectahr.customersupporthub.dto.TokenResponse;
import il.co.perfectahr.customersupporthub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * OAuth2 Resource Owner Password Credentials grant: POST /oauth2/token with username/password
 * returns a JWT access token.
 */
@RestController
@RequestMapping(path = "/oauth2", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class TokenController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;

    @Value("${spring.security.oauth2.authorizationserver.issuer:http://localhost:8080}")
    private String issuer;

    @PostMapping("/token")
    public ResponseEntity<Object> token(
            @RequestParam String grant_type,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String password) {

        if (!"password".equals(grant_type)) {
            return ResponseEntity.badRequest().body(new OAuthErrorResponse(
                    "unsupported_grant_type",
                    "Only grant_type=password is supported"));
        }
        if (username == null || username.isBlank() || password == null) {
            return ResponseEntity.badRequest().body(new OAuthErrorResponse(
                    "invalid_request",
                    "username and password are required"));
        }

        User user = userRepository.findByUsername(username.trim())
                .orElse(null);
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new OAuthErrorResponse(
                    "invalid_grant",
                    "Invalid username or password"));
        }

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.getUsername())
                .claim("role", user.getRole().name())
                .issuedAt(now)
                .expiresAt(now.plus(1, ChronoUnit.HOURS))
                .build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();

        TokenResponse body = TokenResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(3600L)
                .build();
        return ResponseEntity.ok(body);
    }
}
