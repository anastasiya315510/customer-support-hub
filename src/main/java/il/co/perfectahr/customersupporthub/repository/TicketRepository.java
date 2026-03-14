package il.co.perfectahr.customersupporthub.repository;

import il.co.perfectahr.customersupporthub.domain.Ticket;
import il.co.perfectahr.customersupporthub.domain.TicketStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    /** Single ticket with customer loaded (avoids LazyInitializationException when open-in-view=false). */
    @EntityGraph(attributePaths = "customer")
    @Query("SELECT t FROM Ticket t WHERE t.id = :id")
    Optional<Ticket> findByIdWithCustomer(@Param("id") Long id);

    /** Ticket with customer and customer.agent loaded (for access check and status update). */
    @EntityGraph(attributePaths = { "customer", "customer.agent" })
    @Query("SELECT t FROM Ticket t WHERE t.id = :id")
    Optional<Ticket> findByIdWithCustomerAndAgent(@Param("id") Long id);

    /** Update only the status column (avoids merge/lazy issues). */
    @Modifying
    @Query("UPDATE Ticket t SET t.status = :status WHERE t.id = :id")
    int updateStatusById(@Param("id") Long id, @Param("status") TicketStatus status);

    /** Tickets for a customer, customer fetched in same query. */
    @EntityGraph(attributePaths = "customer")
    List<Ticket> findAllByCustomerIdOrderByCreatedAtDesc(Long customerId);

    /** Tickets for an agent (via customer.agent), customer fetched in same query. */
    @EntityGraph(attributePaths = "customer")
    List<Ticket> findByCustomer_Agent_IdOrderByCreatedAtDesc(Long customer_agent_id);

    /** Search in subject/description for an agent's tickets. Pattern built in Java for reliable LIKE. */
    @Query("SELECT t FROM Ticket t JOIN FETCH t.customer c WHERE c.agent.id = :agentId AND " +
           "(LOWER(t.subject) LIKE LOWER(:pattern) OR LOWER(t.description) LIKE LOWER(:pattern)) " +
           "ORDER BY t.createdAt DESC")
    List<Ticket> searchByAgentId(@Param("agentId") Long agentId, @Param("pattern") String likePattern);

    /** All tickets with customer (admin). */
    @EntityGraph(attributePaths = "customer")
    @Query("SELECT t FROM Ticket t ORDER BY t.createdAt DESC")
    List<Ticket> findAllWithCustomer();
}
