package hr.fer.helpster.validator;

import hr.fer.helpster.models.AnswerTicketRequest;
import hr.fer.helpster.models.AssignAgentRequest;
import hr.fer.helpster.models.AddWorklogRequest;
import hr.fer.helpster.models.CreateTicketRequest;
import hr.fer.helpster.models.GetTicketsRequest;
import hr.fer.helpster.models.PrintTicketRequest;
import hr.fer.helpster.models.SendToDevelopmentRequest;
import hr.fer.helpster.models.ChangeFieldValuesRequest;
import hr.fer.helpster.models.SupplementTicketRequest;

public class TicketValidator {

    public static void validateCreate(CreateTicketRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getProjectId() <= 0)
            throw new IllegalArgumentException("projectId is required.");
        if (request.getTitle() == null || request.getTitle().isBlank() || request.getTitle().trim().length() > 200) {
            throw new IllegalArgumentException("title is required (max 200).");
        }
        if (request.getDescription() == null || request.getDescription().isBlank() || request.getDescription().trim().length() > 10000) {
            throw new IllegalArgumentException("description is required (max 10000).");
        }
        if (request.getFieldValueIds() == null || request.getFieldValueIds().isEmpty() || request.getFieldValueIds().size() > 6) {
            throw new IllegalArgumentException("fieldValueIds must contain between 1 and 6 items.");
        }
        for (Long id : request.getFieldValueIds()) {
            if (id == null || id <= 0)
                throw new IllegalArgumentException("fieldValueIds contains an invalid id.");
        }
    }

    public static void validateAssignAgent(AssignAgentRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getTicketId() == null || request.getTicketId() <= 0)
            throw new IllegalArgumentException("ticketId is required.");
        if (request.getAgentId() == null || request.getAgentId() <= 0)
            throw new IllegalArgumentException("agentId is required.");
        if (request.getAssignMessage() != null && request.getAssignMessage().length() > 5000)
            throw new IllegalArgumentException("assignMessage must be at most 5000 characters.");
    }

    public static void validateSendToDevelopment(SendToDevelopmentRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getTicketId() == null || request.getTicketId() <= 0)
            throw new IllegalArgumentException("ticketId is required.");
        if (request.getDevelopmentMessage() != null && request.getDevelopmentMessage().length() > 5000)
            throw new IllegalArgumentException("developmentMessage must be at most 5000 characters.");
    }

    public static void validateAnswerTicket(AnswerTicketRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getArticleId() == null || request.getArticleId() <= 0)
            throw new IllegalArgumentException("articleId is required.");
        if (request.getAnswerType() == null)
            throw new IllegalArgumentException("answerType is required.");
    }

    public static void validateSupplementTicket(SupplementTicketRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getArticleId() == null || request.getArticleId() <= 0)
            throw new IllegalArgumentException("articleId is required.");
    }

    public static void validateAddWorklog(AddWorklogRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getTicketId() == null || request.getTicketId() <= 0)
            throw new IllegalArgumentException("ticketId is required.");
        if (request.getMinutes() == null || request.getMinutes() == 0)
            throw new IllegalArgumentException("minutes must be different than zero.");
        if (request.getDescription() != null && request.getDescription().length() > 10000)
            throw new IllegalArgumentException("description must be at most 10000 characters.");
    }

    public static void validateChangeFieldValues(ChangeFieldValuesRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getTicketId() == null || request.getTicketId() <= 0)
            throw new IllegalArgumentException("ticketId is required.");
        if (request.getFieldValueIds() == null || request.getFieldValueIds().isEmpty()
                || request.getFieldValueIds().size() > 6) {
            throw new IllegalArgumentException("fieldValueIds must contain between 1 and 6 items.");
        }
        for (Long id : request.getFieldValueIds()) {
            if (id == null || id <= 0)
                throw new IllegalArgumentException("fieldValueIds contains an invalid id.");
        }
    }

    public static void validatePrintTicket(PrintTicketRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getTicketId() == null || request.getTicketId() <= 0)
            throw new IllegalArgumentException("ticketId is required.");
    }

    public static void validateTicketId(Long ticketId) {
        if (ticketId == null || ticketId <= 0)
            throw new IllegalArgumentException("ticketId is required.");
    }

    public static void validateGetTickets(GetTicketsRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getProjectId() == null || request.getProjectId() <= 0)
            throw new IllegalArgumentException("projectId is required.");
        if (request.getOffset() != null && request.getOffset() < 0)
            throw new IllegalArgumentException("offset must be zero or greater.");
        if (request.getLimit() != null && request.getLimit() <= 0)
            throw new IllegalArgumentException("limit must be greater than zero.");
        if (request.getFilter() != null) {
            validateIds(request.getFilter().getStatusIds(), "statusIds");
            validateIds(request.getFilter().getClientIds(), "clientIds");
            validateIds(request.getFilter().getAgentIds(), "agentIds");
            if (request.getFilter().getCreatedAtStart() != null
                    && request.getFilter().getCreatedAtEnd() != null
                    && request.getFilter().getCreatedAtStart().isAfter(request.getFilter().getCreatedAtEnd())) {
                throw new IllegalArgumentException("createdAtStart must be before createdAtEnd.");
            }
        }
    }

    private static void validateIds(java.util.List<Long> ids, String fieldName) {
        if (ids == null) {
            return;
        }
        for (Long id : ids) {
            if (id == null || id <= 0) {
                throw new IllegalArgumentException(fieldName + " contains an invalid id.");
            }
        }
    }
}
