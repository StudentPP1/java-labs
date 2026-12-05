package ua.kpi.comsys.java;

import ua.kpi.comsys.polyglot.java.*;
import ua.kpi.comsys.polyglot.kotlin.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class HybridApp {
    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        var repo = new JavaRateRepository();

        String badge = RepositoryExtensionsKt.formattedHeader(repo);
        System.out.println("Extension Result: " + badge);

        List<ConversionRequest> requests = List.of(
                new ConversionRequest("USD", "UAH", new BigDecimal("100")),
                new ConversionRequest("EUR", "UAH", new BigDecimal("250")),
                new ConversionRequest("USD", "EUR", new BigDecimal("50"))
        );

        var service = CurrencyRiskProcessor.create(repo);
        CompletableFuture<List<BigDecimal>> future = service.convertBatchAsync(requests);

        var result = future.join();
        System.out.println("Processed result; " + result);
    }
}
