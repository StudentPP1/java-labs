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

## Результати бенчмарку
1 000 запитів розігріву, 10 000 паралельних запитів, 3 провайдери; JDK 25, Intel Core i5-11400H (12 логічних процесорів).

| Підхід | Total time | Throughput | p50 | p95 | p99 | Peak threads | Heap |
|---|---|---|---|---|---|---|---|
| ThreadPool (10 потоків) | 1510.74 s | 6.62 ops/sec | 856 231 ms | 1 468 858 ms | 1 503 043 ms | 30 | 58 MB |
| CompletableFuture (common pool) | 1362.73 s | 7.34 ops/sec | 682 075 ms | 1 293 907 ms | 1 348 616 ms | 32 | 32 MB |
| Virtual Threads | 0.87 s | 11 480.36 ops/sec | 679 ms | 792 ms | 800 ms | 21 | 87 MB |

Висновки:
- Virtual Threads обробили запити приблизно в 1 700 разів швидше за ThreadPool. p99 = 800 мс дорівнює максимальній
  затримці провайдера: запити не чекали в черзі, бо `Thread.sleep()` не блокує потік ОС.
- ThreadPool і CompletableFuture обмежені кількістю потоків (10 і 11), тому запити стоять у черзі: медіанний запит
  чекав близько 14 хвилин при часі роботи менше секунди. CompletableFuture трохи швидший лише через більший пул.
- Кількість потоків ОС майже однакова в усіх підходах: віртуальні потоки виконали 10 000 одночасних запитів
  без створення додаткових потоків ОС.
- Virtual Threads використали більше heap, бо стеки 10 000 одночасно активних віртуальних потоків зберігаються в купі.
