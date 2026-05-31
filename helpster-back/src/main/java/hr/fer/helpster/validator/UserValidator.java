package hr.fer.helpster.validator;

import hr.fer.helpster.models.AssignUserToProjectsRequest;
import hr.fer.helpster.models.UserRequest;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UserValidator {

    public static void validateCreate(UserRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (isBlank(request.getFirstName()) || request.getFirstName().length() > 30) {
            throw new IllegalArgumentException("firstName is required (max 30).");
        }
        if (isBlank(request.getLastName()) || request.getLastName().length() > 30) {
            throw new IllegalArgumentException("lastName is required (max 30).");
        }
        if (isBlank(request.getEmail()) || request.getEmail().length() > 255) {
            throw new IllegalArgumentException("email is required (max 255).");
        }
        if (isBlank(request.getUsername()) || request.getUsername().length() > 255) {
            throw new IllegalArgumentException("username is required (max 255).");
        }
    }

    public static void validateAssignUserToProjects(AssignUserToProjectsRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required.");
        if (request.getUserId() == null || request.getUserId() <= 0)
            throw new IllegalArgumentException("userId is required.");
        validateProjectIds(request.getSelectedProjectIds(), "selectedProjectIds");
        validateProjectIds(request.getDeselectedProjectIds(), "deselectedProjectIds");

        Set<Long> selected = toDistinctSet(request.getSelectedProjectIds());
        Set<Long> deselected = toDistinctSet(request.getDeselectedProjectIds());
        boolean hasOverlap = selected.stream().anyMatch(deselected::contains);
        if (hasOverlap) {
            throw new IllegalArgumentException("A project cannot be both selected and deselected.");
        }
    }

    private static void validateProjectIds(List<Long> projectIds, String fieldName) {
        if (projectIds == null)
            return;
        for (Long id : projectIds) {
            if (id == null || id <= 0)
                throw new IllegalArgumentException(fieldName + " contains an invalid id.");
        }
    }

    private static Set<Long> toDistinctSet(List<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty())
            return new HashSet<>();
        return new HashSet<>(projectIds);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
