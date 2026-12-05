package ua.kpi.comsys.polyglot.java;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ConversionRequestTest {

    @Test
    void shouldCreateValidRequest() {
        ConversionRequest request = new ConversionRequest("USD", "UAH", new BigDecimal("100"));
        assertEquals("USD", request.sourceCurrency());
        assertEquals("UAH", request.targetCurrency());
        assertEquals(new BigDecimal("100"), request.amount());
    }

    @Test
    void shouldThrowIfSourceCurrencyNull() {
        NullPointerException exception = assertThrows(NullPointerException.class,
                () -> new ConversionRequest(null, "UAH", BigDecimal.TEN));
        assertEquals("Source currency required", exception.getMessage());
    }

    @Test
    void shouldThrowIfTargetCurrencyNull() {
        NullPointerException exception = assertThrows(NullPointerException.class,
                () -> new ConversionRequest("USD", null, BigDecimal.TEN));
        assertEquals("Target currency required", exception.getMessage());
    }

    @Test
    void shouldThrowIfAmountNull() {
        assertThrows(IllegalArgumentException.class, () -> new ConversionRequest("USD", "UAH", null));
    }

    @Test
    void shouldThrowIfAmountZero() {
        assertThrows(IllegalArgumentException.class, () -> new ConversionRequest("USD", "UAH", BigDecimal.ZERO));
    }

    @Test
    void shouldThrowIfAmountNegative() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new ConversionRequest("USD", "UAH", new BigDecimal("-5")));
        assertEquals("Amount must be positive", exception.getMessage());
    }
}
