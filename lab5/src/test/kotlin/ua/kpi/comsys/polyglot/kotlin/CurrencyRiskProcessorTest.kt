package ua.kpi.comsys.polyglot.kotlin

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import ua.kpi.comsys.polyglot.java.ConversionRequest
import ua.kpi.comsys.polyglot.java.JavaRateRepository
import java.math.BigDecimal

class CurrencyRiskProcessorTest {
    private val repository = JavaRateRepository()
    private val processor = CurrencyRiskProcessor.create(repository)

    private fun request(from: String, to: String, amount: String) =
        ConversionRequest(from, to, BigDecimal(amount))

    private fun assertAmountsEqualIgnoringScale(expected: List<String>, actual: List<BigDecimal>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (expectedValue, actualValue) ->
            assertEquals(0, BigDecimal(expectedValue).compareTo(actualValue), "expected $expectedValue, got $actualValue")
        }
    }

    @Test
    fun shouldConvertWithKnownRateAndFee() = runBlocking {
        val result = processor.processBatchConversions(listOf(request("USD", "UAH", "100")), BigDecimal.ONE)
        assertAmountsEqualIgnoringScale(listOf("4191.50"), result)
    }

    @Test
    fun shouldUseFallbackRateIfRateUnknown() = runBlocking {
        val result = processor.processBatchConversions(listOf(request("USD", "EUR", "50")), BigDecimal("0.92"))
        assertAmountsEqualIgnoringScale(listOf("46.46"), result)
    }

    @Test
    fun shouldKeepResultsInRequestOrder() = runBlocking {
        val requests = listOf(
            request("USD", "UAH", "100"),
            request("EUR", "UAH", "250"),
            request("USD", "EUR", "50")
        )
        val result = processor.processBatchConversions(requests, BigDecimal.ONE)
        assertAmountsEqualIgnoringScale(listOf("4191.50", "11362.50", "50.50"), result)
    }

    @Test
    fun shouldReturnEmptyListForEmptyBatch() = runBlocking {
        assertTrue(processor.processBatchConversions(emptyList(), BigDecimal.ONE).isEmpty())
    }

    @Test
    fun shouldApplySameFeeForVipAndStandard() = runBlocking {
        val requests = listOf(request("EUR", "USD", "10"))
        val vipResult = processor.processBatchConversions(requests, BigDecimal.ONE, "VIP")
        val standardResult = processor.processBatchConversions(requests, BigDecimal.ONE)
        assertEquals(standardResult, vipResult)
    }

    @Test
    @Timeout(2)
    fun shouldProcessRequestsFasterThanSequentially() = runBlocking {
        val requestCount = 20
        val minDelayPerRequestMs = 150
        val requests = List(requestCount) { request("USD", "UAH", "1") }
        val start = System.currentTimeMillis()
        processor.processBatchConversions(requests, BigDecimal.ONE)
        val duration = System.currentTimeMillis() - start
        val sequentialDurationMs = requestCount * minDelayPerRequestMs
        assertTrue(duration < sequentialDurationMs / 3, "took $duration ms")
    }

    @Test
    fun convertBatchAsyncShouldUseDefaultArguments() {
        val result = processor.convertBatchAsync(listOf(request("USD", "EUR", "50"))).join()
        assertAmountsEqualIgnoringScale(listOf("50.50"), result)
    }

    @Test
    fun extensionShouldFormatHeader() {
        assertEquals("[PROVIDER: FX-RISK-25]", repository.formattedHeader())
    }
}
