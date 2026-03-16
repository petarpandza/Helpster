package hr.fer.helpster.models;

public record CheckUserUniqueResponse(
        boolean emailTaken,
        boolean usernameTaken) {
}
