package ua.kpi.comsys.vthreads;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class PlatformThreadAggregator extends AbstractAggregator implements AutoCloseable {
    private static final int POOL_SIZE = 10;

    private final ExecutorService executor = Executors.newFixedThreadPool(POOL_SIZE);

    protected PlatformThreadAggregator(List<TravelProvider> providers) {
        super(providers);
    }

    @Override
    protected List<TravelOffer> getDataFromProviders(SearchQuery query) {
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

    @Override
    public void close() {
        executor.close(); // waits for running tasks, then shuts the pool down
    }
}
