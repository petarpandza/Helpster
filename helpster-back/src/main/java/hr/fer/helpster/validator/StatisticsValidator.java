package hr.fer.helpster.validator;

import hr.fer.helpster.models.StatisticsRequest;

public class StatisticsValidator {

    public static void validate(StatisticsRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request is required.");
        }
        if (request.getProjectId() == null || request.getProjectId() <= 0) {
            throw new IllegalArgumentException("projectId is required.");
        }
        if (request.getUserId() != null && request.getUserId() <= 0) {
            throw new IllegalArgumentException("userId must be greater than zero.");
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
