package hr.fer.helpster.models;

/**
 * Temporary DTO used by the frontend Ticket list table.
 * (Listing endpoint will be wired later.)
 */
public record TicketResponse(
        String id,
        String title,
        String projectShortName,
        String authorUsername,
        String createdAt
) {}


