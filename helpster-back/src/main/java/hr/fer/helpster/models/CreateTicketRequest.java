package hr.fer.helpster.models;

import java.util.List;

public record CreateTicketRequest(
        long projectId,
        String title,
        String description,
        List<Long> fieldValueIds) {
}
