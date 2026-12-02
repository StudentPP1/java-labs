package ua.kpi.comsys.vthreads;

import java.time.LocalDate;
import java.util.regex.Pattern;

public final class SearchQueryValidator {
    private static final Pattern VALID_PATTERN = Pattern.compile("[A-Z]{3}");

    private SearchQueryValidator() {}

    public static void validate(SearchQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("SearchQuery must not be null");
        }
        if (query.origin() == null || !VALID_PATTERN.matcher(query.origin()).matches()) {
            throw new IllegalArgumentException(
                    "Origin must be a 3-letter uppercase IATA code, got: " + query.origin());
        }
        if (query.destination() == null || !VALID_PATTERN.matcher(query.destination()).matches()) {
            throw new IllegalArgumentException(
                    "Destination must be a 3-letter uppercase IATA code, got: " + query.destination());
        }
        if (query.destination().equals(query.origin())) {
            throw new IllegalArgumentException(
                    "Destination must differ from origin, got: " + query.destination());
        }

        LocalDate today = LocalDate.now();
        if (query.date() == null
                || query.date().isBefore(today)
                || query.date().isAfter(today.plusYears(1))) {
            throw new IllegalArgumentException(
                    "Date must be between " + today + " and " + today.plusYears(1) + ", got: " + query.date());
        }
    }
}
