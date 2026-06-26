package hr.fer.helpster.controller;

import hr.fer.helpster.api.StatisticsApi;
import hr.fer.helpster.models.GetAgentWorkloadResponse;
import hr.fer.helpster.models.GetTicketStatusDistributionResponse;
import hr.fer.helpster.models.GetTicketsByFieldResponse;
import hr.fer.helpster.models.GetTicketsCreatedOverTimeResponse;
import hr.fer.helpster.models.GetTopTicketCreatorsResponse;
import hr.fer.helpster.models.StatisticsRequest;
import hr.fer.helpster.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StatisticsController implements StatisticsApi {

    private final StatisticsService statisticsService;

    @Override
    public ResponseEntity<GetTicketStatusDistributionResponse> getTicketStatusDistribution(StatisticsRequest request) {
        return ResponseEntity.ok(statisticsService.getTicketStatusDistribution(request));
    }

    @Override
    public ResponseEntity<GetTicketsCreatedOverTimeResponse> getTicketsCreatedOverTime(StatisticsRequest request) {
        return ResponseEntity.ok(statisticsService.getTicketsCreatedOverTime(request));
    }

    @Override
    public ResponseEntity<GetTicketsByFieldResponse> getTicketsByField(StatisticsRequest request) {
        return ResponseEntity.ok(statisticsService.getTicketsByField(request));
    }

    @Override
    public ResponseEntity<GetAgentWorkloadResponse> getAgentWorkload(StatisticsRequest request) {
        return ResponseEntity.ok(statisticsService.getAgentWorkload(request));
    }

    @Override
    public ResponseEntity<GetTopTicketCreatorsResponse> getTopTicketCreators(StatisticsRequest request) {
        return ResponseEntity.ok(statisticsService.getTopTicketCreators(request));
    }
}
