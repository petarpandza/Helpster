package hr.fer.helpster.models;

public record CreateFieldValueRequest(
        long fieldId,
        String name
) {}


