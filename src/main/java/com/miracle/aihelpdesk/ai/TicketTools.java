
package com.miracle.aihelpdesk.ai;

import java.util.List;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import com.miracle.aihelpdesk.entity.Ticket;
import com.miracle.aihelpdesk.entity.User;
import com.miracle.aihelpdesk.exception.ResourceNotFoundException;
import com.miracle.aihelpdesk.repository.UserRepository;
import com.miracle.aihelpdesk.service.TicketService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class TicketTools {

    private final TicketService ticketService;

    private final UserRepository userRepository;

    // Get all tickets belonging to the current employee
    @Tool(description = """
            Retrieve all support tickets belonging to the current employee.
            Display the public ticket number for every ticket.
            """)
    public String getMyTickets(ToolContext toolContext) {

        Long userId = getUserId(toolContext);

        List<Ticket> tickets = ticketService.getUserTickets(userId);

        if (tickets.isEmpty()) {
            return "You do not have any support tickets.";
        }

        StringBuilder result = new StringBuilder();

        for (Ticket ticket : tickets) {

            result.append("Ticket Number: ")
                    .append(ticket.getTicketNumber())
                    .append(", Title: ")
                    .append(ticket.getTitle())
                    .append(", Category: ")
                    .append(ticket.getCategory())
                    .append(", Priority: ")
                    .append(ticket.getPriority())
                    .append(", Status: ")
                    .append(ticket.getStatus())
                    .append("\n");
        }

        return result.toString();
    }

    // Get details using public ticket number
    @Tool(description = """
            Retrieve details of a specific support ticket belonging
            to the current employee.

            Required parameter: ticketNumber.

            The ticketNumber is the public ticket number beginning with TK-.
            Do not use the internal database ID.
            """)
    public String getTicketDetails(
            String ticketNumber,
            ToolContext toolContext) {

        Long userId = getUserId(toolContext);

        Ticket ticket = ticketService.getTicketByNumber(
                ticketNumber,
                userId
        );

        return """
                Ticket Number: %s
                Title: %s
                Description: %s
                Category: %s
                Priority: %s
                Status: %s
                Created At: %s
                """.formatted(
                ticket.getTicketNumber(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getCreatedAt()
        );
    }

    // Create a new ticket
    @Tool(description = """
            Create a support ticket for the current employee.

            Required information:
            title, description, category and priority.

            Call this tool only when all required information is available.
            """)
    public String createTicket(
            String title,
            String description,
            String category,
            String priority,
            ToolContext toolContext) {

        Long userId = getUserId(toolContext);

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Employee not found with ID: " + userId
                        )
                );

        Ticket ticket = ticketService.createTicket(
                user,
                title,
                description,
                category,
                priority
        );

        return """
                Ticket created successfully!
                Ticket Number: %s
                Title: %s
                Description: %s
                Category: %s
                Priority: %s
                Status: %s
                """.formatted(
                ticket.getTicketNumber(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory(),
                ticket.getPriority(),
                ticket.getStatus()
        );
    }

    // Update an existing ticket using public ticket number
    @Tool(description = """
            Update an existing support ticket belonging to the current employee.

            Required parameter: ticketNumber (public TK- ticket number).

            Optional parameters:
            title, description, priority.

            Pass null for fields that should remain unchanged.
            Only update the fields requested by the employee.
            Do not update tickets belonging to another employee.
            """)
    public String updateTicket(
            String ticketNumber,
            String title,
            String description,
            String priority,
            ToolContext toolContext) {

        Long userId = getUserId(toolContext);

        Ticket ticket = ticketService.updateTicketByNumber(
                ticketNumber,
                userId,
                title,
                description,
                priority
        );

        return """
                Ticket updated successfully!
                Ticket Number: %s
                Title: %s
                Description: %s
                Priority: %s
                Status: %s
                """.formatted(
                ticket.getTicketNumber(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getPriority(),
                ticket.getStatus()
        );
    }

    // Delete an existing ticket using public ticket number
    @Tool(description = """
            Delete a support ticket belonging to the current employee.

            IMPORTANT:
            Before calling this tool, explicitly ask the employee
            to confirm deletion of the specific ticket.

            Call this tool ONLY after the employee clearly confirms deletion.

            Required parameter: ticketNumber (public TK- ticket number).

            Never delete another employee's ticket.
            """)
    public String deleteTicket(
            String ticketNumber,
            ToolContext toolContext) {

        Long userId = getUserId(toolContext);

        Ticket ticket = ticketService.getTicketByNumber(
                ticketNumber,
                userId
        );

        String publicTicketNumber = ticket.getTicketNumber();

        ticketService.deleteTicketByNumber(
                publicTicketNumber,
                userId
        );

        return "Ticket " + publicTicketNumber
                + " has been deleted successfully.";
    }

    // Extract employee ID from trusted application context
    private Long getUserId(ToolContext toolContext) {

        Object userId = toolContext.getContext().get("userId");

        if (!(userId instanceof Long)) {
            throw new ResourceNotFoundException(
                    "Employee information is missing from chat context."
            );
        }

        return (Long) userId;
    }
}
