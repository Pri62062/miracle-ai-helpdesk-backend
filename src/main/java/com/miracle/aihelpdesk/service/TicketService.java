
package com.miracle.aihelpdesk.service;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.miracle.aihelpdesk.entity.Ticket;
import com.miracle.aihelpdesk.entity.User;
import com.miracle.aihelpdesk.exception.ResourceNotFoundException;
import com.miracle.aihelpdesk.repository.TicketRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;

    private static final Set<String> ALLOWED_PRIORITIES =
            Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    // Create a new ticket
    @Transactional
    public Ticket createTicket(
            User user,
            String title,
            String description,
            String category,
            String priority) {

        if (title == null || title.isBlank()) {
            throw new ResourceNotFoundException(
                    "Ticket title is required");
        }

        if (description == null || description.isBlank()) {
            throw new ResourceNotFoundException(
                    "Ticket description is required");
        }

        if (category == null || category.isBlank()) {
            throw new ResourceNotFoundException(
                    "Ticket category is required");
        }

        if (priority == null || priority.isBlank()) {
            priority = "MEDIUM";
        }

        priority = priority.trim().toUpperCase();

        if (!ALLOWED_PRIORITIES.contains(priority)) {
            throw new ResourceNotFoundException(
                    "Invalid priority. Allowed values: LOW, MEDIUM, HIGH, CRITICAL");
        }

        Ticket ticket = new Ticket();

        ticket.setUser(user);
        ticket.setTitle(title.trim());
        ticket.setDescription(description.trim());
        ticket.setCategory(category.trim());
        ticket.setPriority(priority);
        ticket.setStatus("OPEN");

        return ticketRepository.save(ticket);
    }

    // Get all tickets of an employee
    public List<Ticket> getUserTickets(Long userId) {

        return ticketRepository
                .findAllByUserIdOrderByCreatedAtDesc(userId);
    }

    // Get ticket using internal database ID
    public Ticket getTicket(Long ticketId, Long userId) {

        return ticketRepository
                .findByIdAndUserId(ticketId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Ticket not found with ID: " + ticketId
                        )
                );
    }

    // Get ticket using public ticket number
    public Ticket getTicketByNumber(
            String ticketNumber,
            Long userId) {

        if (ticketNumber == null || ticketNumber.isBlank()) {
            throw new ResourceNotFoundException(
                    "Ticket number is required");
        }

        return ticketRepository
                .findByTicketNumberAndUserId(
                        ticketNumber.trim().toUpperCase(),
                        userId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Ticket not found: " + ticketNumber
                        )
                );
    }

    // Update ticket using internal database ID
    @Transactional
    public Ticket updateTicket(
            Long ticketId,
            Long userId,
            String title,
            String description,
            String priority) {

        Ticket ticket = getTicket(ticketId, userId);

        return updateTicketFields(
                ticket,
                title,
                description,
                priority
        );
    }

    // Update ticket using public ticket number
    @Transactional
    public Ticket updateTicketByNumber(
            String ticketNumber,
            Long userId,
            String title,
            String description,
            String priority) {

        Ticket ticket = getTicketByNumber(ticketNumber, userId);

        return updateTicketFields(
                ticket,
                title,
                description,
                priority
        );
    }

    // Common update logic
    private Ticket updateTicketFields(
            Ticket ticket,
            String title,
            String description,
            String priority) {

        if (title != null && !title.isBlank()) {
            ticket.setTitle(title.trim());
        }

        if (description != null && !description.isBlank()) {
            ticket.setDescription(description.trim());
        }

        if (priority != null && !priority.isBlank()) {

            priority = priority.trim().toUpperCase();

            if (!ALLOWED_PRIORITIES.contains(priority)) {
                throw new ResourceNotFoundException(
                        "Invalid priority. Allowed values: LOW, MEDIUM, HIGH, CRITICAL");
            }

            ticket.setPriority(priority);
        }

        return ticketRepository.save(ticket);
    }

    // Delete ticket using internal database ID
    @Transactional
    public void deleteTicket(Long ticketId, Long userId) {

        Ticket ticket = getTicket(ticketId, userId);

        ticketRepository.delete(ticket);
    }

    // Delete ticket using public ticket number
    @Transactional
    public void deleteTicketByNumber(
            String ticketNumber,
            Long userId) {

        Ticket ticket = getTicketByNumber(ticketNumber, userId);

        ticketRepository.delete(ticket);
    }
}
