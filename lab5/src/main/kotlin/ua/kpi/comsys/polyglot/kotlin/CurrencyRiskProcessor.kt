package ua.kpi.comsys.polyglot.kotlin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import ua.kpi.comsys.polyglot.java.ConversionRequest
import ua.kpi.comsys.polyglot.java.JavaRateRepository
import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

class CurrencyRiskProcessor(private val repository: JavaRateRepository) {
    private val LoomDispatcher = Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher();

    suspend fun processBatchConversions(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal,
        clientTier: String = "STANDARD"
    ): List<BigDecimal> = coroutineScope {

        val feePolicy = repository.getFeePolicy(clientTier)
        val feeMultiplier = BigDecimal.ONE.add(feePolicy.feePercent())

        requests
            .map { request ->
                async(LoomDispatcher) {
                    val rate: BigDecimal = repository.findExchangeRate(request.sourceCurrency(), request.targetCurrency())
                        ?: fallbackRate
                    val baseAmount = request.amount().multiply(rate)
                    baseAmount.multiply(feeMultiplier)
                }
            }
            .awaitAll();
    }

    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun convertBatchAsync(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal = BigDecimal.ONE,
        clientTier: String = "STANDARD"
    ): CompletableFuture<List<BigDecimal>> = CoroutineScope(LoomDispatcher).future {
            processBatchConversions(requests, fallbackRate, clientTier)
    }

    companion object {
        @JvmStatic
        fun create(repository: JavaRateRepository): CurrencyRiskProcessor = CurrencyRiskProcessor(repository)
    }
}

