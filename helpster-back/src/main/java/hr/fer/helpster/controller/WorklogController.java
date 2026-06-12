package hr.fer.helpster.controller;

import hr.fer.helpster.api.WorklogApi;
import hr.fer.helpster.models.AddWorklogRequest;
import hr.fer.helpster.models.AddWorklogResponse;
import hr.fer.helpster.models.WorklogResponse;
import hr.fer.helpster.service.WorklogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WorklogController implements WorklogApi {

    private final WorklogService worklogService;

    @Override
    public ResponseEntity<List<WorklogResponse>> getWorklogByTicket(Long ticketId) {
        return ResponseEntity.ok(worklogService.getWorklogByTicket(ticketId));
    }

    @Override
    public ResponseEntity<AddWorklogResponse> addWorklog(AddWorklogRequest request) {
        return ResponseEntity.ok(worklogService.addWorklog(request));
    }
}
