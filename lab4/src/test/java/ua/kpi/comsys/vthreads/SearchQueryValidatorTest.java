package ua.kpi.comsys.vthreads;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class SearchQueryValidatorTest {
    private static final LocalDate NEXT_WEEK = LocalDate.now().plusDays(7);

    @Test
    void shouldAcceptValidQuery() {
        assertDoesNotThrow(() -> SearchQueryValidator.validate(new SearchQuery("KBP", "LHR", NEXT_WEEK)));
    }

    @Test
    void shouldAcceptTodayAndExactlyOneYearAhead() {
        assertDoesNotThrow(() -> SearchQueryValidator.validate(new SearchQuery("KBP", "LHR", LocalDate.now())));
        assertDoesNotThrow(() -> SearchQueryValidator.validate(
                new SearchQuery("KBP", "LHR", LocalDate.now().plusYears(1))));
    }

    @Test
    void shouldThrowIfQueryNull() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> SearchQueryValidator.validate(null));
        assertEquals("SearchQuery must not be null", exception.getMessage());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "kbp", "KB", "KBPX", "K1P", "Kbp"})
    void shouldThrowIfOriginInvalid(String origin) {
        assertThrows(IllegalArgumentException.class,
                () -> SearchQueryValidator.validate(new SearchQuery(origin, "LHR", NEXT_WEEK)));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "lhr", "LH", "LHRX", "L2R"})
    void shouldThrowIfDestinationInvalid(String destination) {
        assertThrows(IllegalArgumentException.class,
                () -> SearchQueryValidator.validate(new SearchQuery("KBP", destination, NEXT_WEEK)));
    }

    @Test
    void shouldThrowIfDestinationEqualsOrigin() {
        assertThrows(IllegalArgumentException.class,
                () -> SearchQueryValidator.validate(new SearchQuery("KBP", "KBP", NEXT_WEEK)));
    }

    @Test
    void shouldThrowIfDateNull() {
        assertThrows(IllegalArgumentException.class,
                () -> SearchQueryValidator.validate(new SearchQuery("KBP", "LHR", null)));
    }

    @Test
    void shouldThrowIfDateInPast() {
        assertThrows(IllegalArgumentException.class,
                () -> SearchQueryValidator.validate(new SearchQuery("KBP", "LHR", LocalDate.now().minusDays(1))));
    }

    @Test
    void shouldThrowIfDateMoreThanOneYearAhead() {
        assertThrows(IllegalArgumentException.class,
                () -> SearchQueryValidator.validate(
                        new SearchQuery("KBP", "LHR", LocalDate.now().plusYears(1).plusDays(1))));
    }
}
