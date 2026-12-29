package com.example.btmcontabilidad

import com.example.btmcontabilidad.data.network.ApiService
import com.example.btmcontabilidad.data.network.CreateMoneyDeliveryRequest
import com.example.btmcontabilidad.data.network.LedgerEntryResponse
import com.example.btmcontabilidad.data.network.MoneyDeliveryResponse
import com.example.btmcontabilidad.data.repository.BackendResponseException
import com.example.btmcontabilidad.data.repository.submitDelivery
import com.example.btmcontabilidad.data.repository.toDelivery
import com.example.btmcontabilidad.data.repository.toDomain
import com.example.btmcontabilidad.domain.model.Branch
import com.example.btmcontabilidad.domain.model.CashBoxEntity
import com.example.btmcontabilidad.domain.model.DeliveryFundingSource
import com.example.btmcontabilidad.domain.model.LedgerSourceType
import com.example.btmcontabilidad.domain.model.deliveryTotal
import com.example.btmcontabilidad.domain.model.isCollection
import com.example.btmcontabilidad.domain.model.isCollectorMovement
import com.example.btmcontabilidad.domain.model.isMoneyDelivery
import com.example.btmcontabilidad.domain.model.isNegativeMovement
import com.example.btmcontabilidad.ui.components.receiptFor
import com.example.btmcontabilidad.ui.screens.ledgerCsv
import com.example.btmcontabilidad.ui.viewmodel.LedgerUiState
import com.example.btmcontabilidad.ui.viewmodel.MoneyDeliveryUiState
import com.example.btmcontabilidad.ui.viewmodel.findReversibleLedgerEntry
import com.example.btmcontabilidad.util.ReceiptManager
import com.squareup.moshi.Moshi
import java.math.BigDecimal
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class MoneyDeliveryTest {
    private val branch = Branch(
        id = "1", code = "QA-01", name = "Banca de prueba", route = "", operatorName = "",
        currentBalance = BigDecimal("1200.00")
    )
    private val cashBox = CashBoxEntity(4, "Oficina", BigDecimal("450.25"), "USD", true)
    private val form = MoneyDeliveryUiState(
        isAdmin = true, branchId = branch.id, selectedBranch = branch,
        cashBoxes = listOf(cashBox), selectedCashBoxId = cashBox.id, amountInput = "850"
    )
    private val request = CreateMoneyDeliveryRequest(
        branch_id = 1, amount = "850.00", funding_source = "other_funds",
        business_date = "2026-12-23", reason = "Dinero llevado a la banca"
    )
    private val responseJson = """
        {"success":true,"data":{"id":7,"branch_id":1,"funding_source":"other_funds",
        "delivered_amount":"850.00","business_date":"2026-12-23T00:00:00.000000Z",
        "reason":"Dinero llevado a la banca","branch_balance_before":"1200.00","branch_balance_after":"2050.00"}}
    """.trimIndent()
    private val calls = mutableListOf<String>()
    private val keys = mutableListOf<String?>()
    private var posted = ""

    @Test
    fun cashIsDefaultAndSwitchingSourcesNeverMakesTheBranchBalanceDecrease() {
        assertEquals(DeliveryFundingSource.CASH_BOX, form.fundingSource)
        assertTrue(form.insufficientCash)
        assertFalse(form.canSubmit)
        val external = form.copy(fundingSource = DeliveryFundingSource.OTHER_FUNDS)
        assertTrue(external.canSubmit)
        assertNull(external.selectedCashBox)
        assertEquals(BigDecimal("2050.00"), external.projectedBalance)
        val cash = external.copy(fundingSource = DeliveryFundingSource.CASH_BOX)
        assertEquals(cashBox, cash.selectedCashBox)
        assertFalse(cash.canSubmit)
        assertEquals(external.projectedBalance, cash.projectedBalance)
        assertTrue(cash.copy(amountInput = "300,50").canSubmit)
        assertEquals(BigDecimal("1500.50"), cash.copy(amountInput = "300,50").projectedBalance)
    }

    @Test
    fun onlyAdminsCanChooseOtherFundsAndNoBoxIsNeeded() {
        val state = form.copy(cashBoxes = emptyList(), selectedCashBoxId = null)
        assertFalse(state.canSubmit)
        val external = state.copy(fundingSource = DeliveryFundingSource.OTHER_FUNDS)
        assertTrue(external.canSubmit)
        assertFalse(external.copy(isAdmin = false).canSubmit)
        assertTrue(state.copy(isAdmin = false).canSubmit)
        assertFalse(external.copy(isSubmitting = true).canSubmit)
        assertFalse(external.copy(deliverySaved = true).canSubmit)
        assertFalse(external.copy(selectedBranch = null).canSubmit)
        assertFalse(external.copy(businessDate = "2026-02-29").canSubmit)
        assertFalse(external.copy(businessDate = "").canSubmit)
        assertTrue(external.canChangeBranch)
        assertFalse(external.copy(weeklySettlementId = 7).canChangeBranch)
        assertFalse(external.copy(manualResultId = 7).canChangeBranch)
        listOf("0", "-1", "1.333", "4,500", "1e8", "").forEach {
            assertFalse(external.copy(amountInput = it).canSubmit)
        }
    }

    @Test
    fun retryAfterAValidationErrorKeepsTheRequestKeyAndPreservesTheLinkedResult() = runTest {
        val corrected = form.copy(fundingSource = DeliveryFundingSource.OTHER_FUNDS, manualResultId = 6)
        val cash = request.copy(funding_source = "cash_box", cash_box_id = 4, manual_result_id = 6)
        val rejected = runCatching {
            api(422, """{"message":"Saldo insuficiente"}""").submitDelivery("Bearer test", form.idempotencyKey, cash)
        }
        assertTrue(rejected.isFailure)
        val client = api(201, responseJson.replace("\"id\":7", "\"id\":7,\"manual_result_id\":6"))
        repeat(2) {
            val delivery = client.submitDelivery(
                "Bearer test", corrected.idempotencyKey, request.copy(manual_result_id = corrected.manualResultId)
            )
            assertEquals(6L, delivery.manualResultId)
            assertTrue(posted.contains("\"manual_result_id\":6"))
            assertFalse(posted.contains("cash_box_id"))
        }
        assertEquals(List(3) { form.idempotencyKey }, keys)
        assertEquals(2, calls.count { it.endsWith("/other-funds") })
        assertFalse(form.idempotencyKey == MoneyDeliveryUiState().idempotencyKey)
    }

    @Test
    fun externalOnlyUsesItsDedicatedRouteAndTheReceiptUsesPersistedValues() = runTest {
        val saved = api(201, responseJson).submitDelivery("Bearer test", form.idempotencyKey, request)
        assertEquals(listOf("/api/v1/money-deliveries/other-funds"), calls)
        assertTrue(posted.contains("\"funding_source\":\"other_funds\""))
        assertFalse(posted.contains("cash_box_id"))
        assertEquals(DeliveryFundingSource.OTHER_FUNDS, saved.fundingSource)
        val receipt = saved.receiptFor(branch.copy(currentBalance = BigDecimal.ZERO), "Oficina")
        assertEquals("Otros Fondos", receipt.fundingSource)
        assertEquals("2026-12-23", receipt.businessDate)
        assertEquals(BigDecimal("1200.00"), receipt.previousBalance)
        assertEquals(BigDecimal("2050.00"), receipt.newBalance)
        assertTrue(receipt.fullReceiptText.contains("Otros Fondos"))
        assertTrue(receipt.fullReceiptText.contains("2026-12-23"))
        assertFalse(receipt.fullReceiptText.contains("Oficina"))
        assertEquals(receipt, saved.receiptFor(branch.copy(currentBalance = BigDecimal.ZERO)))
    }

    @Test
    fun anOldServerCannotSilentlyChargeCashForExternalFunds() = runTest {
        val error = runCatching {
            api(404, "{}").submitDelivery("Bearer test", form.idempotencyKey, request)
        }.exceptionOrNull()
        assertTrue(error is BackendResponseException)
        assertTrue(error?.message.orEmpty().contains("Otros Fondos"))
        assertEquals(listOf("/api/v1/money-deliveries/other-funds"), calls)
        val invalid = runCatching {
            api(201, responseJson).submitDelivery("Bearer test", form.idempotencyKey, request.copy(cash_box_id = 4))
        }.exceptionOrNull()
        assertTrue(invalid is IllegalArgumentException)
        assertEquals(1, calls.size)
    }

    @Test
    fun aResponseWithoutAnExternalSourceCannotIssueAnExternalReceipt() = runTest {
        val legacy = responseJson.replace("\"funding_source\":\"other_funds\",", "")
        val error = runCatching {
            api(201, legacy).submitDelivery("Bearer test", form.idempotencyKey, request)
        }.exceptionOrNull()
        assertTrue(error is BackendResponseException)
        assertTrue(error?.message.orEmpty().contains("historial"))
        val normal = request.copy(funding_source = "cash_box", cash_box_id = cashBox.id)
        val saved = api(201, legacy).submitDelivery("Bearer test", form.idempotencyKey, normal)
        assertEquals(DeliveryFundingSource.CASH_BOX, saved.fundingSource)
        assertEquals("/api/v1/money-deliveries", calls.last())
        assertTrue(posted.contains("\"cash_box_id\":4"))
    }

    @Test
    fun aMismatchedBusinessDateOrCancelledDeliveryNeverOpensTheSuccessReceipt() = runTest {
        listOf(
            responseJson.replace("2026-12-23", "2026-12-28"),
            responseJson.replace("\"id\":7", "\"id\":7,\"status\":\"cancelled\"")
        ).forEach { data ->
            val error = runCatching {
                api(201, data).submitDelivery("Bearer test", form.idempotencyKey, request)
            }.exceptionOrNull()
            assertTrue(error is BackendResponseException)
            assertTrue(error?.message.orEmpty().contains("historial"))
        }
        assertTrue(calls.all { it.endsWith("/other-funds") })
    }

    @Test
    fun insufficientCashDisplaysTheValidationDetailInsteadOfAnHttpCode() = runTest {
        val message = "El monto supera el saldo disponible en la caja seleccionada."
        val validation = """{"message":"Error de validación","errors":{"amount":["$message"]}}"""
        val error = runCatching {
            api(422, validation).submitDelivery("Bearer test", form.idempotencyKey, request.copy(funding_source = "cash_box"))
        }.exceptionOrNull()
        assertEquals(message, error?.message)
        val fallback = runCatching {
            api(422, "<html>error</html>").submitDelivery("Bearer test", form.idempotencyKey, request)
        }.exceptionOrNull()
        assertEquals("El servidor respondió HTTP 422", fallback?.message)
    }

    @Test
    fun ledgerShowsTheSignedContributionAndDoesNotChargeCollectorsForExternalFunds() {
        val entry = LedgerEntryResponse(
            id = 1, branch_id = 1, funding_source = "other_funds", source_type = "App\\Models\\MoneyDelivery",
            source_id = 7, signed_amount = "850.00", balance_before = "1200.00", balance_after = "2050.00",
            description = "Entrega para cubrir pérdida y cobro", business_date = "2026-12-23", created_by = 5
        ).toDomain()
        assertTrue(entry.isMoneyDelivery())
        assertFalse(entry.isCollection())
        assertFalse(entry.isNegativeMovement())
        assertFalse(entry.isCollectorMovement())
        assertTrue(ReceiptManager.buildLedgerReceiptText(entry, branch).contains("Otros Fondos"))
        assertTrue(entry.copy(signedAmount = BigDecimal("-10.00")).isNegativeMovement())
    }

    @Test
    fun reversalOnlyUsesTheRightSourceAndCountsBothPartsOfTheSameDelivery() {
        val dto = LedgerEntryResponse(
            id = 10, branch_id = 1, funding_source = "other_funds", source_type = "App\\Models\\MoneyDelivery",
            source_id = 7, signed_amount = "200.00", balance_before = "-200.00", balance_after = "0.00",
            description = "Déficit cubierto desde Otros Fondos", business_date = "2026-12-23"
        )
        val deficit = dto.toDomain()
        val remainder = dto.copy(
            id = 11, signed_amount = "100.50", balance_before = "0.00", balance_after = "100.50"
        ).toDomain()
        val collection = dto.copy(
            id = 7, source_type = "App\\Models\\Collection", funding_source = null, description = "Cobro de dinero llevado"
        ).toDomain()
        val transfer = dto.copy(
            id = 8, source_type = "App\\Models\\CashMovement", funding_source = null,
            entry_type = "operating_deficit_covered", description = "Déficit operativo cubierto"
        ).toDomain()
        val entries = listOf(collection, transfer, deficit, remainder, remainder.copy(sourceId = "8"))
        assertEquals(deficit, findReversibleLedgerEntry(entries, LedgerSourceType.MONEY_DELIVERY, "7"))
        assertEquals(collection, findReversibleLedgerEntry(entries, LedgerSourceType.COLLECTION, "7"))
        assertEquals(BigDecimal("300.50"), remainder.deliveryTotal(entries))
        assertEquals(LedgerSourceType.CASH_MOVEMENT, transfer.sourceType)
        assertFalse(transfer.isCollectorMovement())
        assertFalse(transfer.isMoneyDelivery())
        assertFalse(collection.isMoneyDelivery())
        assertTrue(collection.isCollectorMovement())
        val cancelled = dto.copy(reversed_at = "2026-12-24T12:00:00Z").toDomain()
        assertTrue(cancelled.reversed)
        assertNull(findReversibleLedgerEntry(listOf(cancelled), LedgerSourceType.MONEY_DELIVERY, "7"))
        assertFalse(cancelled.isCollectorMovement())
    }

    @Test
    fun bothLedgerPartsReprintOneDeliveryWithTheOriginalBalancesAndNumber() {
        val dto = LedgerEntryResponse(
            id = 9, branch_id = 1, source_id = 7, source_type = "App\\Models\\MoneyDelivery",
            funding_source = "other_funds", signed_amount = "200.00", balance_before = "-200.00",
            balance_after = "0.00", business_date = "2026-12-23T00:00:00Z", description = "Déficit cubierto"
        )
        val first = dto.toDomain()
        val second = dto.copy(
            id = 10, signed_amount = "100.50", balance_before = "0.00", balance_after = "100.50",
            description = "Dinero llevado desde Otros Fondos"
        ).toDomain()
        val entries = listOf(
            second, first, first.copy(id = "11", branchId = "2"),
            first.copy(id = "12", reversalOfEntryId = "10", signedAmount = BigDecimal("-100.50")),
            first.copy(id = "13", sourceType = LedgerSourceType.COLLECTION, fundingSource = null)
        )
        val receipt = first.receiptFor(branch, entries)
        assertEquals(receipt, second.receiptFor(branch, entries))
        assertEquals("7", receipt.receiptId)
        assertEquals(BigDecimal("300.50"), receipt.amount)
        assertEquals(BigDecimal("-200.00"), receipt.previousBalance)
        assertEquals(BigDecimal("100.50"), receipt.newBalance)
        assertEquals("2026-12-23", receipt.businessDate)
        assertEquals("Otros Fondos", receipt.fundingSource)
        assertTrue(receipt.fullReceiptText.contains("#ENT-7"))
        val saved = MoneyDeliveryResponse(
            id = 7, branch_id = 1, funding_source = "other_funds", delivered_amount = "300.50",
            branch_balance_before = "-200.00", branch_balance_after = "100.50", business_date = "2026-12-23",
            reason = "Reposición", notes = "Nota de prueba"
        ).toDelivery()
        assertEquals(saved.receiptFor(branch), second.receiptFor(branch, entries, listOf(saved)))
        assertTrue(second.copy(reversed = true).receiptFor(branch, entries, listOf(saved)).cancelled)
        assertNull(entries.last().receiptFor(branch, entries, listOf(saved)).fundingSource)
    }

    @Test
    fun ledgerExportDistinguishesBothFundingSourcesAndLeavesUnrelatedRowsBlank() {
        val external = LedgerEntryResponse(
            id = 1, branch_id = 1, source_id = 7, source_type = "App\\Models\\MoneyDelivery",
            funding_source = "other_funds", signed_amount = "250.00", balance_before = "0.00",
            balance_after = "250.00", business_date = "2026-12-23", description = "Pago, prueba", created_by = 5
        )
        val cash = external.copy(id = 2, funding_source = "cash_box", source_id = 8).toDomain()
        val loss = external.copy(
            id = 3, funding_source = null, source_type = "App\\Models\\ManualResult", creator_name = "Administración",
            description = "Pérdida del cuadre", signed_amount = "-300.00"
        ).toDomain()
        val csv = ledgerCsv(listOf(external.toDomain(), cash, loss)).lines()
        assertTrue(csv[0].endsWith(",Origen del dinero"))
        assertTrue(csv[1].endsWith(",Otros Fondos"))
        assertTrue(csv[1].contains("\"Pago, prueba\""))
        assertTrue(csv[2].endsWith(",Caja Chica"))
        assertTrue(csv[3].endsWith(","))
        assertFalse(loss.isCollectorMovement())
        assertTrue(cash.isCollectorMovement())
        assertFalse(cash.copy(reversed = true).isCollectorMovement())
    }

    @Test
    fun fundingTotalsIncludeBothPartsOfAFilteredDeliveryAndExcludeCancellations() {
        val first = LedgerEntryResponse(
            id = 9, branch_id = 1, source_id = 7, source_type = "App\\Models\\MoneyDelivery",
            funding_source = "other_funds", signed_amount = "200.00", balance_before = "-200.00",
            balance_after = "0.00", business_date = "2026-12-23"
        ).toDomain()
        val remainder = first.copy(id = "10", signedAmount = BigDecimal("100.50"))
        val cash = first.copy(id = "11", sourceId = "8", fundingSource = DeliveryFundingSource.CASH_BOX)
        val cancelled = first.copy(id = "12", sourceId = "9", reversed = true)
        val otherBranch = first.copy(id = "13", branchId = "2")
        val collection = first.copy(id = "14", sourceType = LedgerSourceType.COLLECTION, fundingSource = null)
        val state = LedgerUiState(
            entries = listOf(remainder, first, cash, cancelled, otherBranch, collection),
            filteredEntries = listOf(first, cash, cancelled)
        )
        val totals = state.filteredDeliveryTotals()
        assertEquals(BigDecimal("300.50"), totals[DeliveryFundingSource.OTHER_FUNDS])
        assertEquals(BigDecimal("200.00"), totals[DeliveryFundingSource.CASH_BOX])
        val annulled = state.copy(filteredEntries = listOf(cancelled)).filteredDeliveryTotals()
        assertTrue(annulled.values.all { it.signum() == 0 })
    }

    @Test
    fun reprintingACancelledDeliveryKeepsItsSourceAndCancellation() {
        val saved = MoneyDeliveryResponse(
            id = 3, branch_id = 1, funding_source = "other_funds", status = "cancelled",
            delivered_amount = "100.00", business_date = "2026-12-23", reason = "Prueba"
        ).toDelivery()
        val receipt = saved.receiptFor(branch)
        assertTrue(receipt.cancelled)
        assertTrue(receipt.fullReceiptText.contains("ANULADA"))
        assertFalse(receipt.fullReceiptText.contains("Entregado y Contabilizado"))
        assertEquals("Otros Fondos", receipt.fundingSource)
    }

    private fun api(status: Int, json: String): ApiService {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val http = chain.request()
            calls += http.url.encodedPath
            keys += http.header("Idempotency-Key")
            val buffer = Buffer()
            http.body?.writeTo(buffer)
            posted = buffer.readUtf8()
            Response.Builder().request(http).protocol(Protocol.HTTP_1_1)
                .code(status).message("Respuesta simulada")
                .body(json.toResponseBody("application/json".toMediaType())).build()
        }.build()
        return Retrofit.Builder().baseUrl("https://example.invalid/api/v1/").client(client)
            .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder().build()))
            .build().create(ApiService::class.java)
    }
}
