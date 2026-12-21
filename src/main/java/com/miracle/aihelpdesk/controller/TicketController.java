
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

    // Get a particular ticket using public ticket number
    @GetMapping("/number/{ticketNumber}")
    public ResponseEntity<Ticket> getTicketByNumber(
            @PathVariable String ticketNumber,
            @RequestParam Long userId) {

        Ticket ticket = ticketService.getTicketByNumber(
                ticketNumber, userId);

        return ResponseEntity.ok(ticket);
    }

    // Get a particular ticket using internal database ID
    @GetMapping("/{ticketId}")
    public ResponseEntity<Ticket> getTicket(
            @PathVariable Long ticketId,
            @RequestParam Long userId) {

        Ticket ticket = ticketService.getTicket(ticketId, userId);

        return ResponseEntity.ok(ticket);
    }

    // Update ticket using public ticket number
    @PutMapping("/number/{ticketNumber}")
    public ResponseEntity<Ticket> updateTicketByNumber(
            @PathVariable String ticketNumber,
            @RequestParam Long userId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String priority) {

        Ticket ticket = ticketService.updateTicketByNumber(
                ticketNumber,
                userId,
                title,
                description,
                priority);

        return ResponseEntity.ok(ticket);
    }

    // Update ticket using internal database ID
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

    // Delete ticket using public ticket number
    @DeleteMapping("/number/{ticketNumber}")
    public ResponseEntity<String> deleteTicketByNumber(
            @PathVariable String ticketNumber,
            @RequestParam Long userId) {

        ticketService.deleteTicketByNumber(ticketNumber, userId);

        return ResponseEntity.ok(
                "Ticket " + ticketNumber + " deleted successfully");
    }

    // Delete ticket using internal database ID
    @DeleteMapping("/{ticketId}")
    public ResponseEntity<String> deleteTicket(
            @PathVariable Long ticketId,
            @RequestParam Long userId) {

        ticketService.deleteTicket(ticketId, userId);

        return ResponseEntity.ok("Ticket deleted successfully");
    }
}
