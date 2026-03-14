package il.co.perfectahr.customersupporthub.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * System user (ADMIN, AGENT, or CUSTOMER).
 * AGENT users have customers assigned to them; CUSTOMER users have a linked Customer profile.
 */
@Entity
@Table(name = "users", indexes = @Index(unique = true, columnList = "username"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true)
    private String username;

    @NotBlank
    @Column(nullable = false)
    private String password;

    /** Optional display name / email for AGENT profile (CUSTOMER profile is in Customer entity). */
    @Column(length = 255)
    private String name;

    @Column(length = 255)
    private String email;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    /** For AGENT: customers assigned to this agent. For CUSTOMER: the single linked customer (optional 1:1). */
    @OneToMany(mappedBy = "agent", cascade = {}, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Customer> customers = new ArrayList<>();

    /** If this user is a CUSTOMER, the single customer profile (1:1). */
    @OneToOne(mappedBy = "user", cascade = {}, fetch = FetchType.LAZY)
    private Customer customerProfile;
}
