package hr.fer.helpster.models;

import java.util.List;

public record CreateProjectRequest(
        String shortName,
        String longName,
        List<String> fields
) {}


