
package com.miracle.aihelpdesk.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.miracle.aihelpdesk.entity.Ticket;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findAllByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Ticket> findByIdAndUserId(Long id, Long userId);

    Optional<Ticket> findByTicketNumberAndUserId(
            String ticketNumber,
            Long userId
    );

    List<Ticket> findAllByUserIdAndStatusOrderByCreatedAtDesc(
            Long userId,
            String status
    );

    long countByUserId(Long userId);
}
