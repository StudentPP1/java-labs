# Лабораторна робота №4

## Опис проєкту
Агрегатор тарифів авіаперельотів та готелів (`FlightHotelAggregator`), реалізований трьома моделями
паралельності для порівняння продуктивності:
- `PlatformThreadAggregator` - фіксований пул на 10 платформних потоків;
- `AsyncAggregator` - `CompletableFuture.supplyAsync()` + `allOf()`;
- `VirtualThreadAggregator` - `Executors.newVirtualThreadPerTaskExecutor()`.

Сервіс валідує `SearchQuery` (`IllegalArgumentException` при порушенні), паралельно опитує 3 провайдерів
(затримка 200-800 мс, збій з ймовірністю 15%) і об'єднує пропозиції тих, що відповіли успішно.

`PerformanceBenchmarkMain` для кожного підходу виконує 1 000 запитів розігріву та 10 000 паралельних запитів
і виводить Throughput, Latency p50/p95/p99, Peak thread count та Heap usage.

Проєкт збирається Gradle; залежності (JUnit 5) керуються через Version Catalog `gradle/libs.versions.toml`.

## Визначення варіанта
V = N mod 3 = 15 mod 3 = 0

## Вимоги
- JDK 25. Якщо JDK 25 не встановлено, Gradle завантажить його автоматично.

## Збірка та запуск
```bash
./gradlew build
./gradlew test
./gradlew run      # бенчмарк, триває близько години
```
На Windows: `gradlew.bat build` / `gradlew.bat test` / `gradlew.bat run`.
