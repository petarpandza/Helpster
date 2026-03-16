package hr.fer.helpster.models;

import java.util.List;

public record ProjectResponse(
                long id,
                String shortName,
                String longName,
                List<ProjectFieldResponse> fields) {
}
