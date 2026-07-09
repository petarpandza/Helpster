package hr.fer.helpster.validator;

import hr.fer.helpster.models.FieldValueRequest;
import hr.fer.helpster.models.ProjectRequest;

public class ProjectValidator {

    public static void validateCreate(ProjectRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required");

        if (isBlank(request.getShortName()) || request.getShortName().trim().length() > 15) {
            throw new IllegalArgumentException("shortName is required (max 15)");
        }
        if (isBlank(request.getLongName()) || request.getLongName().trim().length() > 100) {
            throw new IllegalArgumentException("longName is required (max 100)");
        }
        if (request.getFields() == null || request.getFields().isEmpty() || request.getFields().size() > 6) {
            throw new IllegalArgumentException("fields must contain between 1 and 6 items");
        }
        if (isAutoAssignEnabled(request)
                && (request.getAutoAssignDelayMinutes() == null || request.getAutoAssignDelayMinutes() <= 0)) {
            throw new IllegalArgumentException("autoAssignDelayMinutes is required when auto assign is enabled");
        }
        if (request.getAutoCloseDelayHours() != null && request.getAutoCloseDelayHours() <= 0) {
            throw new IllegalArgumentException("autoCloseDelayHours must be greater than 0 when auto-close is enabled");
        }
        for (String f : request.getFields()) {
            if (isBlank(f) || f.trim().length() > 100) {
                throw new IllegalArgumentException("field name is required (max 100)");
            }
        }
    }

    public static void validateCreateFieldValue(FieldValueRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required");
        if (request.getFieldId() <= 0)
            throw new IllegalArgumentException("fieldId is required");
        if (isBlank(request.getName()) || request.getName().trim().length() > 100) {
            throw new IllegalArgumentException("name is required (max 100)");
        }
    }

    public static void validateUpdateFieldValue(FieldValueRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Request is required");
        if (isBlank(request.getName()) || request.getName().trim().length() > 100) {
            throw new IllegalArgumentException("name is required (max 100)");
        }
    }

    private static boolean isAutoAssignEnabled(ProjectRequest request) {
        return Boolean.TRUE.equals(request.getAutoAssignEnabled());
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
