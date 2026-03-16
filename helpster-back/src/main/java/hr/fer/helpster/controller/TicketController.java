package hr.fer.helpster.controller;

import hr.fer.helpster.models.CreateTicketRequest;
import hr.fer.helpster.models.CreateTicketResponse;
import hr.fer.helpster.models.GetTicketsRequest;
import hr.fer.helpster.models.TicketResponse;
import hr.fer.helpster.service.TicketService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.web.bind.annotation.RequestMethod.OPTIONS;
import static org.springframework.web.bind.annotation.RequestMethod.POST;

@RestController
@RequestMapping("/api/ticket")
@CrossOrigin(origins = "http://localhost:4200", allowedHeaders = "*", methods = { POST, OPTIONS })
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping("/createTicket")
    @PreAuthorize("hasAuthority('role_create_ticket')")
    public CreateTicketResponse createTicket(@RequestBody CreateTicketRequest request) {
        return ticketService.createTicket(request);
    }

    @PostMapping("/getTickets")
    public List<TicketResponse> getTickets(@RequestBody GetTicketsRequest request) {
        return ticketService.getTickets(request);
    }
}
