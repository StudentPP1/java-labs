# Лабораторна робота №5

## Опис проєкту
Мультивалютний банківський агрегатор: двомовний модуль Java 25 + Kotlin.

- Java-шар (`ua.kpi.comsys.polyglot.java`): records `ConversionRequest`, `RateFeePolicy` та репозиторій курсів
  `JavaRateRepository`, розмічений анотаціями JSpecify (`@NullMarked`, `@Nullable`);
- Kotlin-шар (`ua.kpi.comsys.polyglot.kotlin`): сервіс `CurrencyRiskProcessor`, який паралельно конвертує пакет
  запитів через `coroutineScope` + `async` на диспатчері поверх віртуальних потоків і надає Java-клієнтам
  фасад `convertBatchAsync`, що повертає `CompletableFuture`; extension-функція `formattedHeader()` для репозиторію;
- Java-клієнт `ua.kpi.comsys.java.HybridApp` демонструє виклик Kotlin-коду з Java.

Проєкт збирається Gradle (плагіни `java`, `application`, `kotlin("jvm")`); залежності керуються через
Version Catalog `gradle/libs.versions.toml`.

## Визначення варіанта
V = N mod 3 = 15 mod 3 = 0

## Вимоги
- JDK 25. Якщо JDK 25 не встановлено, Gradle завантажить його автоматично.

## Збірка та запуск
```bash
./gradlew build
./gradlew test
./gradlew run      # HybridApp
```
На Windows: `gradlew.bat build` / `gradlew.bat test` / `gradlew.bat run`.

## Перевірка версії байткоду
```bash
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | grep "major version"
```
Очікуваний результат: `major version: 69` (Java 25).
