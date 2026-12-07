package util;

import exceptions.InvalidIncidentException;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

public class ValidationUtil {
    public static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final List<String> VALID_SEVERITIES =
            Arrays.asList("Low", "Medium", "High", "Critical");

    private static final List<String> VALID_STATUSES =
            Arrays.asList("Open", "In Progress", "Resolved", "Closed");

    public static void validateNotEmpty(String value, String fieldName)
            throws InvalidIncidentException {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidIncidentException(fieldName + " cannot be empty.");
        }
    }

    public static void validateSeverity(String severity)
            throws InvalidIncidentException {
        if (severity == null || !VALID_SEVERITIES.contains(severity)) {
            throw new InvalidIncidentException(
                    "Invalid severity. Allowed: Low, Medium, High, Critical.");
        }
    }

    public static void validateStatus(String status)
            throws InvalidIncidentException {
        if (status == null || !VALID_STATUSES.contains(status)) {
            throw new InvalidIncidentException(
                    "Invalid status. Allowed: Open, In Progress, Resolved, Closed.");
        }
    }
}
