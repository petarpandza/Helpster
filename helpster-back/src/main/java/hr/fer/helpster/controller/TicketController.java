package hr.fer.helpster.controller;

import hr.fer.helpster.api.TicketApi;
import hr.fer.helpster.models.CreateTicketRequest;
import hr.fer.helpster.models.CreateTicketResponse;
import hr.fer.helpster.models.GetTicketsRequest;
import hr.fer.helpster.models.TicketResponse;
import hr.fer.helpster.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TicketController implements TicketApi {

    private final TicketService ticketService;

//    @PreAuthorize("hasAuthority('role_create_ticket')")
    public ResponseEntity<CreateTicketResponse> createTicket(@RequestBody CreateTicketRequest request) {
        return ResponseEntity.ok(ticketService.createTicket(request));
    }

    public ResponseEntity<List<TicketResponse>> getTickets(@RequestBody GetTicketsRequest request) {
        System.out.println("called getTicketsr");
        return ResponseEntity.ok(ticketService.getTickets(request));
    }
}
