package ua.kpi.comsys.vthreads;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class TravelProvider {
    private final String name;

    public TravelProvider(String name) {
        this.name = name;
    }

    public List<TravelOffer> search(SearchQuery query) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(0, 601) + 200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Provider interrupted", e);
        }
        if (ThreadLocalRandom.current().nextInt(100) <= 15) {
            throw new RuntimeException("Provider timeout");
        }
        int count = ThreadLocalRandom.current().nextInt(1, 6);
        List<TravelOffer> offers = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long cents = ThreadLocalRandom.current().nextLong(5_000, 250_001);
            BigDecimal price = BigDecimal.valueOf(cents, 2); // 123 -> 1.23
            double rating = ThreadLocalRandom.current().nextDouble(1.0, 5.0);
            offers.add(new TravelOffer(name, price, rating,
                    query.origin() + " => " + query.destination() + " on " + query.date()
            ));
        }
        return offers;
    }
}
