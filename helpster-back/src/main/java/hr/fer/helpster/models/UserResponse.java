package hr.fer.helpster.models;

import java.util.List;

public record UserResponse(
        long id,
        String email,
        String username,
        String firstName,
        String lastName,
        List<Long> projectsIds
) {
}


