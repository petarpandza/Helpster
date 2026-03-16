package hr.fer.helpster.models;

public record CreateUserRequest(
        String firstName,
        String lastName,
        String email,
        String username) {
}
