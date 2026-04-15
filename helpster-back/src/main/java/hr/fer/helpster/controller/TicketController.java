package hr.fer.helpster.controller;

import hr.fer.helpster.api.TicketApi;
import hr.fer.helpster.models.CreateTicketRequest;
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
    public ResponseEntity<Void> createTicket(@RequestBody CreateTicketRequest request) {
        ticketService.createTicket(request);
        return ResponseEntity.ok().build();
    }

    public ResponseEntity<List<TicketResponse>> getTickets(@RequestBody GetTicketsRequest request) {
        return ResponseEntity.ok(ticketService.getTickets(request));
    }
}
