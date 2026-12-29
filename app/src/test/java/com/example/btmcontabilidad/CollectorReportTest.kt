package com.example.btmcontabilidad

import com.example.btmcontabilidad.domain.model.Collection
import com.example.btmcontabilidad.domain.model.CollectionStatus
import com.example.btmcontabilidad.ui.viewmodel.collectorCollectionsForDate
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class CollectorReportTest {
    @Test
    fun reportExcludesOtherCollectorsReversalsAndOtherDates() {
        val collections = listOf(
            collection("own", "7", "40.00"),
            collection("admin-on-same-branch", "1", "900.00"),
            collection("other-collector", "8", "800.00"),
            collection("reversed", "7", "300.00", status = CollectionStatus.fromApiStatus("reversed")),
            collection("cancelled", "7", "200.00", status = CollectionStatus.CANCELLED),
            collection("yesterday", "7", "100.00", date = "2026-10-19"),
            collection("missing-creator", null, "700.00"),
            collection("outside-route", "7", "10.00").copy(branchId = "old-branch")
        )

        val result = collectorCollectionsForDate(collections, 7, "2026-10-20")

        assertEquals(listOf("own", "outside-route"), result.map { it.id })
        assertEquals(BigDecimal("50.00"), result.fold(BigDecimal.ZERO) { total, item -> total + item.amount })
    }

    @Test
    fun reportAcceptsTimestampDatesAndDoesNotDependOnBranchAssignment() {
        val result = collectorCollectionsForDate(
            listOf(collection("timestamp", "7", "20.00", date = "2026-10-20T10:30:00Z")),
            7,
            "2026-10-20"
        )
        assertEquals(listOf("timestamp"), result.map { it.id })
    }

    @Test
    fun apiStatusesPreserveConfirmedAndExcludeReversedCollections() {
        assertEquals(CollectionStatus.VERIFIED, CollectionStatus.fromApiStatus("confirmed"))
        assertEquals(CollectionStatus.CANCELLED, CollectionStatus.fromApiStatus("reversed"))
        assertEquals(CollectionStatus.CANCELLED, CollectionStatus.fromApiStatus("cancelled"))
        assertEquals(CollectionStatus.REGISTERED, CollectionStatus.fromApiStatus("registered"))
    }

    private fun collection(
        id: String,
        creatorId: String?,
        amount: String,
        date: String = "2026-10-20",
        status: CollectionStatus = CollectionStatus.VERIFIED
    ) = Collection(
        id = id,
        creatorId = creatorId,
        branchId = "assigned-branch",
        amount = BigDecimal(amount),
        businessDate = date,
        status = status
    )
}
