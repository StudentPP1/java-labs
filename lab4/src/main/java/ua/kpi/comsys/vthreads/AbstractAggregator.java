package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.UUID;

public abstract class AbstractAggregator implements FlightHotelAggregator, AutoCloseable {
    protected final List<TravelProvider> providers;

    protected AbstractAggregator(List<TravelProvider> providers) {
        this.providers = List.copyOf(providers);
    }

    public final AggregatedResult aggregateOffers(SearchQuery query) {
        SearchQueryValidator.validate(query);
        long startTime = System.currentTimeMillis();
        List<TravelOffer> offers = getDataFromProviders(query);
        long finishTime = System.currentTimeMillis();
        String traceId = "TRACE-FLIGHT-" + UUID.randomUUID();
        return new AggregatedResult(traceId, query, offers, finishTime - startTime);
    }

    protected abstract List<TravelOffer> getDataFromProviders(SearchQuery query);

    @Override
    public void close() {
    }
}
