package hr.fer.helpster.controller;

import hr.fer.helpster.api.TicketApi;
import hr.fer.helpster.models.*;
import hr.fer.helpster.service.TicketService;
import hr.fer.helpster.validator.TicketValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TicketController implements TicketApi {

    private final TicketService ticketService;

    public ResponseEntity<Void> createTicket(CreateTicketRequest request) {
        TicketValidator.validateCreate(request);
        ticketService.createTicket(request);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<GetTicketsResponse> getTickets(GetTicketsRequest request) {
        TicketValidator.validateGetTickets(request);
        return ResponseEntity.ok(ticketService.getTickets(request));
    }

    @Override
    public ResponseEntity<TicketResponse> assignAgent(AssignAgentRequest assignAgentRequest) {
        TicketValidator.validateAssignAgent(assignAgentRequest);
        return ResponseEntity.ok(ticketService.assignAgent(assignAgentRequest));
    }

    @Override
    public ResponseEntity<TicketResponse> sendToDevelopment(SendToDevelopmentRequest sendToDevelopmentRequest) {
        TicketValidator.validateSendToDevelopment(sendToDevelopmentRequest);
        return ResponseEntity.ok(ticketService.sendToDevelopment(sendToDevelopmentRequest));
    }

    @Override
    public ResponseEntity<TicketResponse> answerTicket(AnswerTicketRequest answerTicketRequest) {
        TicketValidator.validateAnswerTicket(answerTicketRequest);
        return ResponseEntity.ok(ticketService.answerTicket(answerTicketRequest));
    }

    @Override
    public ResponseEntity<TicketResponse> supplementTicket(SupplementTicketRequest supplementTicketRequest) {
        TicketValidator.validateSupplementTicket(supplementTicketRequest);
        return ResponseEntity.ok(ticketService.supplementTicket(supplementTicketRequest));
    }

    @Override
    public ResponseEntity<ChangeFieldValuesResponse> changeFieldValues(ChangeFieldValuesRequest changeFieldValuesRequest) {
        TicketValidator.validateChangeFieldValues(changeFieldValuesRequest);
        return ResponseEntity.ok(ticketService.changeFieldValues(changeFieldValuesRequest));
    }
}
