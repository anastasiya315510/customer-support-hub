package il.co.perfectahr.customersupporthub.web;

import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.dto.ChangePasswordRequest;
import il.co.perfectahr.customersupporthub.dto.ProfileRequest;
import il.co.perfectahr.customersupporthub.dto.ProfileResponse;
import il.co.perfectahr.customersupporthub.service.UserProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserProfileService userProfileService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping
    public ProfileResponse getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        var resp = userProfileService.getMyProfile(user);
        return ProfileResponse.builder()
                .name(resp.getName() != null ? resp.getName() : "")
                .email(resp.getEmail() != null ? resp.getEmail() : "")
                .build();
    }

    @PutMapping
    public ProfileResponse updateMyProfile(
            @Valid @RequestBody ProfileRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        var resp = userProfileService.updateMyProfile(request, user);
        return ProfileResponse.builder()
                .name(resp.getName() != null ? resp.getName() : "")
                .email(resp.getEmail() != null ? resp.getEmail() : "")
                .build();
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        userProfileService.changePassword(user, request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }
}
