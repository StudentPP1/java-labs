package ua.kpi.comsys.polyglot.java;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class JavaRateRepositoryTest {
    private final JavaRateRepository repository = new JavaRateRepository();

    @Test
    void shouldReturnRateForKnownPair() {
        assertEquals(new BigDecimal("41.50"), repository.findExchangeRate("USD", "UAH"));
    }

    @Test
    void shouldReturnNullForUnknownPair() {
        assertNull(repository.findExchangeRate("USD", "EUR"));
    }

    @Test
    void shouldReturnNullForReversedPair() {
        assertNull(repository.findExchangeRate("UAH", "USD"));
    }

    @Test
    void shouldImitateBlockingRequest() {
        long start = System.currentTimeMillis();
        repository.findExchangeRate("USD", "UAH");
        assertTrue(System.currentTimeMillis() - start >= 150);
    }

    @Test
    void shouldReturnVipPolicyIgnoringCase() {
        RateFeePolicy policy = repository.getFeePolicy("vip");
        assertTrue(policy.isVip());
        assertEquals(new BigDecimal("0.01"), policy.feePercent());
    }

    @Test
    void shouldReturnStandardPolicyForOtherTiers() {
        assertFalse(repository.getFeePolicy("STANDARD").isVip());
    }
}
