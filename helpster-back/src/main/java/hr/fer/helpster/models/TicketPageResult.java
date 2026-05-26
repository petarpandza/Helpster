package hr.fer.helpster.models;

import java.util.List;

public record TicketPageResult(List<TicketResponse> tickets, long totalCount) {
}
