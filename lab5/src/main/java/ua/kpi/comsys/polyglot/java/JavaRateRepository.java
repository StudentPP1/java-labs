package ua.kpi.comsys.polyglot.java;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class JavaRateRepository {
    public static final String MODULE_CODE = "FX-RISK-25";
    private final Map<String, BigDecimal> rates = new HashMap<>();

    public JavaRateRepository() {
        rates.put(pairKey("USD", "UAH"), new BigDecimal("41.50"));
        rates.put(pairKey("EUR", "UAH"), new BigDecimal("45.00"));
        rates.put(pairKey("EUR", "USD"), new BigDecimal("1.08"));
        rates.put(pairKey("GBP", "UAH"), new BigDecimal("52.30"));
    }

    private static String pairKey(String from, String to) {
        return from + "->" + to;
    }

    // can return null -> use ? in kotlin
    public @Nullable BigDecimal findExchangeRate(String from, String to) {
        try {
            Thread.sleep(100 + ThreadLocalRandom.current().nextInt(50, 150));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
        return rates.get(pairKey(from, to));
    }

    public RateFeePolicy getFeePolicy(String clientTier) {
        return new RateFeePolicy(new BigDecimal("0.01"), "VIP".equalsIgnoreCase(clientTier));
    }
}
