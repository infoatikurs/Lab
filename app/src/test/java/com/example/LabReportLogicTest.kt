package com.example

import com.example.model.CbcTemplates
import com.example.model.ResultStatus
import com.example.model.TestRow
import com.example.model.evaluateResultStatus
import com.example.model.incrementMemoNumber
import com.example.pdf.LabReportPdfGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LabReportLogicTest {

    @Test
    fun filterPrintableRows_skipsBlankRowsUnlessTicked() {
        val rows = listOf(
            TestRow(id = "r4", name = "Hemoglobin", result = "14.2", printWhenBlank = false),
            TestRow(id = "sec1", name = "DLC", isSectionHeader = true, printWhenBlank = false),
            TestRow(id = "r1", name = "Neutrophils", result = "", printWhenBlank = false),
            TestRow(id = "r2", name = "Lymphocytes", result = "", printWhenBlank = true),
            TestRow(id = "sec2", name = "Empty Section", isSectionHeader = true, printWhenBlank = false),
            TestRow(id = "r3", name = "Basophils", result = "", printWhenBlank = false)
        )

        val printable = LabReportPdfGenerator.filterPrintableRows(rows)
        assertEquals(listOf("r4", "sec1", "r2"), printable.map { it.id })
    }

    @Test
    fun evaluateResultStatus_respectsSexSpecificRanges() {
        val hbRange = "M: 13.5 - 17.5 | F: 12.0 - 15.5"
        assertEquals(ResultStatus.LOW, evaluateResultStatus("12.8", hbRange, "Male"))
        assertEquals(ResultStatus.NORMAL, evaluateResultStatus("12.8", hbRange, "Female"))
        assertEquals(ResultStatus.HIGH, evaluateResultStatus("18.2", hbRange, "Male"))
    }

    @Test
    fun incrementMemoNumber_preservesPrefixAndPadding() {
        assertEquals("LAB-0043", incrementMemoNumber("LAB-0042"))
        assertEquals("1002", incrementMemoNumber("1001"))
    }

    @Test
    fun defaultCbcTemplate_hasNormalValuesForAllTestRows() {
        val testRows = CbcTemplates.defaultCbcRows().filter { !it.isSectionHeader }
        assertTrue(testRows.isNotEmpty())
        assertTrue(testRows.all { it.normalValue.isNotBlank() })
    }

    @Test
    fun departmentPresets_keepDepartmentsClinicallySeparated() {
        val bioTitles = CbcTemplates.presetsForDepartment("BIOCHEMISTRY").map { it.testTitle }
        assertTrue(bioTitles.none { it.contains("CBC", ignoreCase = true) || it.contains("COAGULATION", ignoreCase = true) })

        val serTitles = CbcTemplates.presetsForDepartment("SEROLOGY & IMMUNOLOGY").map { it.testTitle }
        assertTrue(serTitles.none { it.contains("CBC", ignoreCase = true) })

        val urineTitles = CbcTemplates.presetsForDepartment("CLINICAL PATHOLOGY (URINE)").map { it.testTitle }
        assertTrue(urineTitles.none { it.contains("STOOL", ignoreCase = true) })

        val stoolTitles = CbcTemplates.presetsForDepartment("CLINICAL PATHOLOGY (STOOL)").map { it.testTitle }
        assertTrue(stoolTitles.none { it.contains("URINE", ignoreCase = true) })
    }

    @Test
    fun evaluateResultStatus_supportsThresholdsAndQualitativeValues() {
        assertEquals(ResultStatus.NORMAL, evaluateResultStatus("175", "< 200", "Male"))
        assertEquals(ResultStatus.HIGH, evaluateResultStatus("230", "< 200", "Male"))
        assertEquals(ResultStatus.LOW, evaluateResultStatus("35", "> 40", "Male"))
        assertEquals(ResultStatus.NORMAL, evaluateResultStatus("Non-Reactive", "Non-Reactive", "Male"))
        assertEquals(ResultStatus.HIGH, evaluateResultStatus("Reactive", "Non-Reactive", "Male"))
    }
}
