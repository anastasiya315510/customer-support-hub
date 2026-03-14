package il.co.perfectahr.customersupporthub.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import il.co.perfectahr.customersupporthub.domain.Customer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CustomerResponse {

    private Long id;
    private String name;
    private String email;
    private Long agentId;
    /** Login username when this customer has a linked user account. */
    private String username;
    /** Only present in create response – never serialized in list/get so it never appears in API response. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String initialPassword;

    public static CustomerResponse from(Customer c) {
        return CustomerResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .email(c.getEmail())
                .agentId(c.getAgent() != null ? c.getAgent().getId() : null)
                .username(c.getUser() != null ? c.getUser().getUsername() : null)
                .build();
    }

    /** For create response when a login was created: includes initialPassword (returned only once). */
    public static CustomerResponse from(Customer c, String initialPassword) {
        CustomerResponse r = from(c);
        r.setInitialPassword(initialPassword);
        return r;
    }
}
