package hr.fer.helpster.controller;

import hr.fer.helpster.api.ReportsApi;
import hr.fer.helpster.models.ReportRequest;
import hr.fer.helpster.service.ReportsService;
import hr.fer.helpster.validator.ReportsValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReportsController implements ReportsApi {

    private final ReportsService reportsService;

    @Override
    public ResponseEntity<Resource> exportTicketRegister(ReportRequest request) {
        ReportsValidator.validateReportRequest(request);
        return toExcelResponse(reportsService.exportTicketRegister(request));
    }

    @Override
    public ResponseEntity<Resource> exportAgentWorkload(ReportRequest request) {
        ReportsValidator.validateReportRequest(request);
        return toExcelResponse(reportsService.exportAgentWorkload(request));
    }

    private ResponseEntity<Resource> toExcelResponse(ReportsService.ReportExport export) {
        ByteArrayResource resource = new ByteArrayResource(export.content());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(export.contentType()))
                .contentLength(export.content().length)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"%s\"".formatted(export.filename())
                )
                .body(resource);
    }
}
