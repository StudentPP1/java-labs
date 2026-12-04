package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class AsyncAggregator extends AbstractAggregator {
    protected AsyncAggregator(List<TravelProvider> providers) {
        super(providers);
    }

    @Override
    protected List<TravelOffer> getDataFromProviders(SearchQuery query) {
        List<CompletableFuture<List<TravelOffer>>> futures = new ArrayList<>();

        for (TravelProvider provider : providers) {
            futures.add(CompletableFuture
                            .supplyAsync(() -> provider.search(query))
                            .exceptionally(_-> List.of())
            );
        }

        return CompletableFuture
                .allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(_ -> {
                    List<TravelOffer> offers = new ArrayList<>();
                    futures.forEach(future -> offers.addAll(future.join()));
                    return offers;
                })
                .join();
    }
}
