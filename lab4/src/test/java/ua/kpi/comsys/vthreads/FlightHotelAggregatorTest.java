package ua.kpi.comsys.vthreads;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class FlightHotelAggregatorTest {
    private static final SearchQuery QUERY = new SearchQuery("KBP", "LHR", LocalDate.now().plusDays(7));
    private static final BigDecimal MIN_PRICE = new BigDecimal("50.00");
    private static final BigDecimal MAX_PRICE = new BigDecimal("2500.00");

    private static class SuccessfulProvider extends TravelProvider {
        private final String name;
        private final long delayMs;

        SuccessfulProvider(String name, long delayMs) {
            super(name);
            this.name = name;
            this.delayMs = delayMs;
        }

        @Override
        public List<TravelOffer> search(SearchQuery query) {
            sleep(delayMs);
            return List.of(new TravelOffer(name, new BigDecimal("100.00"), 4.5, "test offer"));
        }
    }

    private static class FailingProvider extends TravelProvider {
        FailingProvider(String name) {
            super(name);
        }

        @Override
        public List<TravelOffer> search(SearchQuery query) {
            sleep(50);
            throw new RuntimeException("Provider timeout");
        }
    }

    private static void sleep(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    static Stream<Arguments> aggregators() {
        return Stream.of(
                Arguments.of("ThreadPool", (Function<List<TravelProvider>, AbstractAggregator>) PlatformThreadAggregator::new),
                Arguments.of("CompletableFuture", (Function<List<TravelProvider>, AbstractAggregator>) AsyncAggregator::new),
                Arguments.of("VirtualThreads", (Function<List<TravelProvider>, AbstractAggregator>) VirtualThreadAggregator::new)
        );
    }

    private static List<String> providerNames(AggregatedResult result) {
        return result.offers().stream().map(TravelOffer::providerName).sorted().toList();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("aggregators")
    void shouldCollectOffersFromAllProviders(String name, Function<List<TravelProvider>, AbstractAggregator> factory) {
        List<TravelProvider> providers = List.of(
                new SuccessfulProvider("SkyScanner", 50),
                new SuccessfulProvider("Booking", 50),
                new SuccessfulProvider("Expedia", 50)
        );
        try (AbstractAggregator aggregator = factory.apply(providers)) {
            AggregatedResult result = aggregator.aggregateOffers(QUERY);
            assertEquals(List.of("Booking", "Expedia", "SkyScanner"), providerNames(result));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("aggregators")
    void shouldFillTraceIdQueryAndExecutionTime(String name, Function<List<TravelProvider>, AbstractAggregator> factory) {
        try (AbstractAggregator aggregator = factory.apply(List.of(new SuccessfulProvider("Booking", 100)))) {
            AggregatedResult result = aggregator.aggregateOffers(QUERY);
            assertTrue(result.traceId().startsWith("TRACE-FLIGHT-"));
            assertEquals(QUERY, result.query());
            assertTrue(result.executionTimeMs() >= 100);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("aggregators")
    void shouldIgnoreFailedProviders(String name, Function<List<TravelProvider>, AbstractAggregator> factory) {
        List<TravelProvider> providers = List.of(
                new SuccessfulProvider("SkyScanner", 50),
                new FailingProvider("Booking"),
                new SuccessfulProvider("Expedia", 50)
        );
        try (AbstractAggregator aggregator = factory.apply(providers)) {
            AggregatedResult result = aggregator.aggregateOffers(QUERY);
            assertEquals(List.of("Expedia", "SkyScanner"), providerNames(result));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("aggregators")
    void shouldReturnEmptyOffersIfAllProvidersFail(String name, Function<List<TravelProvider>, AbstractAggregator> factory) {
        List<TravelProvider> providers = List.of(
                new FailingProvider("SkyScanner"),
                new FailingProvider("Booking"),
                new FailingProvider("Expedia")
        );
        try (AbstractAggregator aggregator = factory.apply(providers)) {
            assertTrue(aggregator.aggregateOffers(QUERY).offers().isEmpty());
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("aggregators")
    @Timeout(2)
    void shouldCallProvidersInParallel(String name, Function<List<TravelProvider>, AbstractAggregator> factory) {
        List<TravelProvider> providers = List.of(
                new SuccessfulProvider("SkyScanner", 500),
                new SuccessfulProvider("Booking", 500),
                new SuccessfulProvider("Expedia", 500)
        );
        try (AbstractAggregator aggregator = factory.apply(providers)) {
            AggregatedResult result = aggregator.aggregateOffers(QUERY);
            assertTrue(result.executionTimeMs() < 1200, "took " + result.executionTimeMs() + " ms");
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("aggregators")
    void shouldThrowOnInvalidQuery(String name, Function<List<TravelProvider>, AbstractAggregator> factory) {
        try (AbstractAggregator aggregator = factory.apply(List.of(new SuccessfulProvider("Booking", 0)))) {
            assertThrows(IllegalArgumentException.class,
                    () -> aggregator.aggregateOffers(new SearchQuery("KBP", "KBP", QUERY.date())));
        }
    }

    @Test
    @Timeout(10)
    void realProviderShouldGenerateOffersInAllowedRanges() {
        TravelProvider provider = new TravelProvider("SkyScanner");
        int successfulCalls = 0;
        while (successfulCalls < 3) {
            List<TravelOffer> offers;
            try {
                offers = provider.search(QUERY);
            } catch (RuntimeException e) {
                assertEquals("Provider timeout", e.getMessage());
                continue;
            }
            successfulCalls++;
            assertFalse(offers.isEmpty());
            for (TravelOffer offer : offers) {
                assertEquals("SkyScanner", offer.providerName());
                assertTrue(offer.price().compareTo(MIN_PRICE) >= 0 && offer.price().compareTo(MAX_PRICE) <= 0,
                        "price " + offer.price());
                assertTrue(offer.rating() >= 1.0 && offer.rating() <= 5.0, "rating " + offer.rating());
            }
        }
    }
}
