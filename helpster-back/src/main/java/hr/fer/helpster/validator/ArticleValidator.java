package hr.fer.helpster.validator;

import hr.fer.helpster.models.ArticleRequest;

public class ArticleValidator {

    public static void validateCreate(ArticleRequest request) {
        validateWriteRequest(request, false);
        if (request.getTicketId() == null || request.getTicketId() <= 0) {
            throw new IllegalArgumentException("ticketId is required.");
        }
    }

    public static void validateEdit(ArticleRequest request) {
        validateWriteRequest(request, true);
        if (request.getTicketId() == null || request.getTicketId() <= 0) {
            throw new IllegalArgumentException("ticketId is required.");
        }
    }

    public static void validateDelete(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid article id.");
        }
    }

    public static void validateGetArticlesForTicket(Long ticketId) {
        if (ticketId == null || ticketId <= 0) {
            throw new IllegalArgumentException("Invalid ticket id.");
        }
    }

    private static void validateWriteRequest(ArticleRequest request, boolean requireId) {
        if (request == null) {
            throw new IllegalArgumentException("Request is required.");
        }
        if (requireId && (request.getId() == null || request.getId() <= 0)) {
            throw new IllegalArgumentException("article id is required.");
        }
        if (request.getDescription() != null && request.getDescription().length() > 10000) {
            throw new IllegalArgumentException("description must be at most 10000 characters.");
        }
        if (request.getArticleTypeId() == null || request.getArticleTypeId() <= 0) {
            throw new IllegalArgumentException("articleTypeId is required.");
        }
    }
}
