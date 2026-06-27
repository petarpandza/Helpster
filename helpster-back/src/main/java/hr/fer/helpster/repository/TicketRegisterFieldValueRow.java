package hr.fer.helpster.repository;

public record TicketRegisterFieldValueRow(
        long ticketId,
        String fieldName,
        String fieldValueName
) {
}
