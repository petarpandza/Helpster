package hr.fer.helpster.validator;

import hr.fer.helpster.models.ReportRequest;

public class ReportsValidator {

    public static void validateTicketRegisterRequest(ReportRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request is required.");
        }
        if (request.getProjectId() == null || request.getProjectId() <= 0) {
            throw new IllegalArgumentException("projectId is required.");
        }
        if (request.getUserId() != null) {
            throw new IllegalArgumentException("Ticket register reports are project based.");
        }
        if (request.getStartDate() == null) {
            throw new IllegalArgumentException("startDate is required.");
        }
        if (request.getEndDate() == null) {
            throw new IllegalArgumentException("endDate is required.");
        }
        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new IllegalArgumentException("startDate must be before endDate.");
        }
    }
}
