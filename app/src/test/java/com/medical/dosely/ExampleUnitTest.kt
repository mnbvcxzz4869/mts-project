package com.medical.dosely

import com.medical.dosely.data.mapper.toEnumOrDefault
import com.medical.dosely.data.mapper.toHomeUiState
import com.medical.dosely.data.remote.DaysDto
import com.medical.dosely.data.remote.DoseLogDto
import com.medical.dosely.data.remote.MedicationDto
import com.medical.dosely.data.remote.StockDto
import com.medical.dosely.ui.models.DoseStatus
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.screens.stock.clean
import com.medical.dosely.ui.screens.stock.toItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ExampleUnitTest {

    @Test
    fun `toHomeUiState groups doses into buckets and marks first upcoming as next`() {
        val medA = MedicationDto("m1", "p1", "Paracetamol", "500 mg", "tablet", "blue", "After food")
        val medB = MedicationDto("m2", "p1", "Vitamin C", "1000 mg", "capsule", "yellow", "With water")
        val logs = listOf(
            DoseLogDto("d1", "2026-12-19T08:00:00Z", "2026-12-19T08:05:00Z", "taken", medA),
            DoseLogDto("d2", "2026-12-19T12:00:00Z", null, "pending", medB),
            DoseLogDto("d3", "2026-12-19T19:00:00Z", null, "pending", medA)
        )

        val state = logs.toHomeUiState(userName = "Arthur", zone = ZoneOffset.UTC)

        assertEquals("Arthur", state.userName)
        assertEquals(1, state.takenToday)
        assertEquals(3, state.totalToday)
        assertEquals(2, state.upcoming.size)
        assertEquals("Lunchtime Medicine", state.upcoming[0].title)
        assertTrue(state.upcoming[0].isNext)
        assertEquals("Evening Medicine", state.upcoming[1].title)
        assertFalse(state.upcoming[1].isNext)
        assertEquals(1, state.completed.size)
        assertEquals(DoseStatus.TAKEN, state.completed[0].item[0].status)
        assertEquals("08:00 · After food", state.completed[0].item[0].medication.instructions)
    }

    @Test
    fun `StockDto toItem calculates daysLeft and low stock flag accurately`() {
        val dto = StockDto(
            id = "s1",
            name = "metformin",
            dosage = "500 mg",
            pillShape = "tablet",
            pillColor = "blue",
            pillCount = 10.0,
            pillsPerDose = 1.0,
            refillAlertDays = 7,
            schedules = listOf(
                DaysDto(daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7), timeOfDay = "08:00:00"),
                DaysDto(daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7), timeOfDay = "20:00:00")
            )
        )

        val item = dto.toItem()

        assertEquals("Metformin", item.name)
        assertEquals(5, item.daysLeft)
        assertTrue(item.low)
        assertEquals("10", 10.0.clean())
        assertEquals("1.5", 1.5.clean())
    }

    @Test
    fun `toEnumOrDefault falls back safely on unknown or null values`() {
        assertEquals(PillShape.CAPSULE, "capsule".toEnumOrDefault(PillShape.TABLET))
        assertEquals(PillShape.TABLET, "unknown_shape".toEnumOrDefault(PillShape.TABLET))
        assertEquals(PillColor.BLUE, (null as String?).toEnumOrDefault(PillColor.BLUE))
    }

    @Test
    fun `toHomeUiState excludes PRN dose logs from progress and completed groups`() {
        val scheduledMed = MedicationDto("m1", "p1", "Metformin", "500 mg", "tablet", "blue", "", isPrn = false)
        val prnMed = MedicationDto("m2", "p1", "Ibuprofen", "400 mg", "tablet", "red", "", isPrn = true)
        val logs = listOf(
            DoseLogDto("d1", "2026-12-19T08:00:00Z", "2026-12-19T08:05:00Z", "taken", scheduledMed),
            DoseLogDto("d2", "2026-12-19T10:00:00Z", "2026-12-19T10:00:00Z", "taken", prnMed)
        )

        val state = logs.toHomeUiState(userName = "Arthur", zone = ZoneOffset.UTC)

        assertEquals(1, state.takenToday)
        assertEquals(1, state.totalToday)
        assertEquals(1, state.completed.size)
        assertEquals(1, state.completed[0].item.size)
        assertEquals("Metformin", state.completed[0].item[0].medication.name)
    }
}
