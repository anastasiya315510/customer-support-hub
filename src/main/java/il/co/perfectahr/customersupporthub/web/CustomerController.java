package il.co.perfectahr.customersupporthub.web;

import il.co.perfectahr.customersupporthub.domain.User;
import il.co.perfectahr.customersupporthub.dto.CustomerRequest;
import il.co.perfectahr.customersupporthub.dto.CustomerResponse;
import il.co.perfectahr.customersupporthub.dto.ProfileRequest;
import il.co.perfectahr.customersupporthub.dto.ResetPasswordRequest;
import il.co.perfectahr.customersupporthub.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;
    private final CurrentUserResolver currentUserResolver;

    @PostMapping
    public ResponseEntity<CustomerResponse> create(
            @Valid @RequestBody CustomerRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Long agentId) {
        User user = currentUserResolver.resolve(jwt);
        CustomerService.CreateCustomerResult result = customerService.create(request, user, agentId);
        CustomerResponse response = result.initialPassword() != null
                ? CustomerResponse.from(result.customer(), result.initialPassword())
                : CustomerResponse.from(result.customer());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public List<CustomerResponse> list(@AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        return customerService.listForAgent(user).stream()
                .map(CustomerResponse::from)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public CustomerResponse getById(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        return CustomerResponse.from(customerService.getById(id, user));
    }

    @PutMapping("/{id}")
    public CustomerResponse update(
            @PathVariable Long id,
            @Valid @RequestBody ProfileRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        return CustomerResponse.from(customerService.update(id, request, user));
    }

    @PutMapping("/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody ResetPasswordRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        User user = currentUserResolver.resolve(jwt);
        customerService.resetCustomerPassword(id, request.getNewPassword(), user);
        return ResponseEntity.noContent().build();
    }
}
