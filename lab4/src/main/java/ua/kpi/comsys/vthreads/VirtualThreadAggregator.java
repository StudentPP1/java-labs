package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class VirtualThreadAggregator extends AbstractAggregator {
    protected VirtualThreadAggregator(List<TravelProvider> providers) {
        super(providers);
    }

    @Override
    protected List<TravelOffer> getDataFromProviders(SearchQuery query) {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<List<TravelOffer>>> futures = new ArrayList<>();
            for (TravelProvider provider : providers) {
                futures.add(executor.submit(() -> provider.search(query))); // Callable return Future (pending result)
            }

            List<TravelOffer> offers = new ArrayList<>();
            for (Future<List<TravelOffer>> future : futures) {
                try {
                    offers.addAll(future.get()); // block tread until get result
                }
                catch (ExecutionException ignored) {}
                catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            }

            return offers;
        }
    }
}
