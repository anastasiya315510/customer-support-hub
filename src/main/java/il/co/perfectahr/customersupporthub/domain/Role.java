package il.co.perfectahr.customersupporthub.domain;

/**
 * User roles for access control.
 * ADMIN: full access; AGENT: manages assigned customers; CUSTOMER: own profile and tickets.
 */
public enum Role {
    ADMIN,
    AGENT,
    CUSTOMER
}
