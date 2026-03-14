package il.co.perfectahr.customersupporthub.repository;

import il.co.perfectahr.customersupporthub.domain.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /** Loads agent and user so response can include agentId and username. */
    @Query("SELECT c FROM Customer c LEFT JOIN FETCH c.agent LEFT JOIN FETCH c.user WHERE c.id = :id")
    Optional<Customer> findByIdWithAgent(@Param("id") Long id);

    @Query("SELECT DISTINCT c FROM Customer c LEFT JOIN FETCH c.agent LEFT JOIN FETCH c.user WHERE c.agent.id = :agentId")
    List<Customer> findAllByAgentId(@Param("agentId") Long agentId);

    @Query("SELECT DISTINCT c FROM Customer c LEFT JOIN FETCH c.agent LEFT JOIN FETCH c.user")
    List<Customer> findAllWithAgent();

    Optional<Customer> findByUserId(Long userId);
}
