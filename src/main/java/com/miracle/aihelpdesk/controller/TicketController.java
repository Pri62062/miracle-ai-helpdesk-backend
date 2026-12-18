
package com.miracle.aihelpdesk.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.miracle.aihelpdesk.entity.Ticket;
import com.miracle.aihelpdesk.entity.User;
import com.miracle.aihelpdesk.repository.UserRepository;
import com.miracle.aihelpdesk.service.TicketService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;
    private final UserRepository userRepository;

    // Create a new ticket
    @PostMapping
    public ResponseEntity<Ticket> createTicket(
            @RequestParam Long userId,
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam String category,
            @RequestParam(defaultValue = "MEDIUM") String priority) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Ticket ticket = ticketService.createTicket(
                user, title, description, category, priority);

        return ResponseEntity.ok(ticket);
    }

    // Get all tickets of an employee
    @GetMapping
    public ResponseEntity<List<Ticket>> getUserTickets(
            @RequestParam Long userId) {

        List<Ticket> tickets = ticketService.getUserTickets(userId);

        return ResponseEntity.ok(tickets);
    }

    // Get a particular ticket
    @GetMapping("/{ticketId}")
    public ResponseEntity<Ticket> getTicket(
            @PathVariable Long ticketId,
            @RequestParam Long userId) {

        Ticket ticket = ticketService.getTicket(ticketId, userId);

        return ResponseEntity.ok(ticket);
    }

    // Update an existing ticket
    @PutMapping("/{ticketId}")
    public ResponseEntity<Ticket> updateTicket(
            @PathVariable Long ticketId,
            @RequestParam Long userId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String priority) {

        Ticket ticket = ticketService.updateTicket(
                ticketId, userId, title, description, priority);

        return ResponseEntity.ok(ticket);
    }

    // Delete a ticket
    @DeleteMapping("/{ticketId}")
    public ResponseEntity<String> deleteTicket(
            @PathVariable Long ticketId,
            @RequestParam Long userId) {

        ticketService.deleteTicket(ticketId, userId);

        return ResponseEntity.ok("Ticket deleted successfully");
    }
}
