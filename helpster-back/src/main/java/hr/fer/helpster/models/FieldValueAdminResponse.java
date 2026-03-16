package hr.fer.helpster.models;

public record FieldValueAdminResponse(
        long id,
        String name,
        String projectShortName,
        String fieldName,
        boolean inUse
) {}


