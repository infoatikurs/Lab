package com.example

import com.example.model.CbcTemplates
import com.example.model.LipidProfileMode
import com.example.model.PatientInfo
import com.example.model.ReportHeaderConfig
import com.example.model.ResultStatus
import com.example.model.SavedReportTemplate
import com.example.model.TestCatalog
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
    fun defaultCbcTemplate_hasNormalValuesForCoreCbcAndOptionalBtCt() {
        val testRows = CbcTemplates.defaultCbcRows().filter { !it.isSectionHeader }
        val coreCbc = testRows.filter { it.id != "cbc_bt" && it.id != "cbc_ct" }
        assertTrue(coreCbc.isNotEmpty())
        assertTrue(coreCbc.all { it.normalValue.isNotBlank() })

        val bt = testRows.first { it.id == "cbc_bt" }
        val ct = testRows.first { it.id == "cbc_ct" }
        assertEquals(false, bt.printWhenBlank)
        assertEquals(false, ct.printWhenBlank)

        val hemTitles = CbcTemplates.presetsForDepartment("HAEMATOLOGY").map { it.testTitle }
        assertTrue(hemTitles.any { it.contains("BT", ignoreCase = true) && it.contains("CT", ignoreCase = true) })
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
    fun evaluateResultStatus_supportsThresholdsCommaFormatsAndQualitativeValues() {
        assertEquals(ResultStatus.NORMAL, evaluateResultStatus("175", "< 200", "Male"))
        assertEquals(ResultStatus.HIGH, evaluateResultStatus("230", "< 200", "Male"))
        assertEquals(ResultStatus.LOW, evaluateResultStatus("35", "> 40", "Male"))
        assertEquals(ResultStatus.NORMAL, evaluateResultStatus("Non-Reactive", "Non-Reactive", "Male"))
        assertEquals(ResultStatus.HIGH, evaluateResultStatus("Reactive", "Non-Reactive", "Male"))

        val sanjaHbRange = "Male : 12.5 - 17.0, Female : 11.0 - 15.0, Infant : 13.0 - 19.0"
        assertEquals(ResultStatus.NORMAL, evaluateResultStatus("13.9", sanjaHbRange, "Male"))
        assertEquals(ResultStatus.LOW, evaluateResultStatus("12.0", sanjaHbRange, "Male"))
        assertEquals(ResultStatus.NORMAL, evaluateResultStatus("12.0", sanjaHbRange, "Female"))

        assertEquals(
            ResultStatus.NORMAL,
            evaluateResultStatus("1,65,470", "Adult : 1,50,000 - 4,50,000", "Male")
        )
    }

    @Test
    fun biochemistryPanelPreset_matchesClinicalBiochemicalSheetAndRanges() {
        val defaultBio = CbcTemplates.defaultPresetForDepartment("BIOCHEMISTRY")!!
        assertEquals("BIOCHEMICAL REPORT", defaultBio.testTitle)

        val rows = defaultBio.rowsBuilder()
        val testNames = rows.filter { !it.isSectionHeader }.map { it.name }
        assertTrue(testNames.contains("Random Blood Sugar (RBS)"))
        assertTrue(testNames.contains("Serum Creatinine"))
        assertTrue(testNames.contains("eGFR"))
        assertTrue(testNames.contains("Serum Cholesterol (Total)"))
        assertTrue(testNames.contains("SGOT (AST)"))
        assertTrue(testNames.contains("HbA1c"))
        assertTrue(testNames.contains("TSH (Serum)"))
        assertTrue(rows.filter { !it.isSectionHeader }.all { it.normalValue.isNotBlank() })

        assertEquals(
            ResultStatus.HIGH,
            evaluateResultStatus("107.55", "40 - 129 (Adult Men), 35 - 104 (Adult Women)", "Female")
        )
        assertEquals(
            ResultStatus.NORMAL,
            evaluateResultStatus("107.55", "40 - 129 (Adult Men), 35 - 104 (Adult Women)", "Male")
        )
        assertEquals(
            ResultStatus.HIGH,
            evaluateResultStatus("4.68", "<5.0(Men), <4.4(Women)", "Female")
        )
        assertEquals(
            ResultStatus.HIGH,
            evaluateResultStatus("9.9 %", "<6.5", "Female")
        )
        assertEquals(
            ResultStatus.NORMAL,
            evaluateResultStatus("98.9(calculated)", "Up to 150", "Female")
        )
        assertEquals(
            ResultStatus.NORMAL,
            evaluateResultStatus("157.39", "Desirable <200, Suspect 200-204, High >240", "Female")
        )
    }

    @Test
    fun testCatalog_supportsIndividualAndMixedSelectionsWhilePreservingResults() {
        val allDepts = TestCatalog.ALL_DEPARTMENTS
        assertTrue(allDepts.any { it.department == "HAEMATOLOGY" })
        assertTrue(allDepts.any { it.department == "BIOCHEMISTRY" })

        // Single-department Biochemistry subset (e.g. RBS + Creatinine + eGFR)
        val bioBuilt = TestCatalog.buildReportFromSelectedKeys(
            selectedKeys = setOf("bio_rbs", "bio_creat", "bio_egfr"),
            existingRows = listOf(TestRow(id = "bio_rbs", name = "Random Blood Sugar (RBS)", result = "6.69"))
        )
        assertEquals("BIOCHEMISTRY", bioBuilt.header.department)
        assertEquals("BIOCHEMICAL REPORT", bioBuilt.header.testTitle)
        val rbsRow = bioBuilt.rows.first { it.id == "bio_rbs" }
        assertEquals("6.69", rbsRow.result)

        // Mixed Hematology + Biochemistry selection
        val mixedBuilt = TestCatalog.buildReportFromSelectedKeys(
            selectedKeys = setOf("cbc_hb", "cbc_bt", "bio_rbs"),
            existingRows = bioBuilt.rows
        )
        assertEquals("LABORATORY INVESTIGATION REPORT", mixedBuilt.header.testTitle)
        assertEquals(true, mixedBuilt.header.showTopBanner)
        assertEquals("BLOOD EXAMINATION REPORT", mixedBuilt.header.topBannerTitle)
        val mixedNames = mixedBuilt.rows.filter { !it.isSectionHeader }.map { it.name }
        assertEquals(listOf("Hemoglobin (Hb)", "Bleeding Time (BT)", "Random Blood Sugar (RBS)"), mixedNames)
        assertEquals("6.69", mixedBuilt.rows.first { it.name == "Random Blood Sugar (RBS)" }.result)
    }

    @Test
    fun clinicalConditionalGroupHeadings_followSingleVsPanelRules() {
        // 1. Single Hb -> Haematology Report + BLOOD EXAMINATION REPORT, no group heading
        val singleHb = TestCatalog.buildReportFromSelectedKeys(setOf("cbc_hb"), emptyList())
        assertEquals("BLOOD EXAMINATION REPORT", singleHb.header.topBannerTitle)
        assertEquals("HAEMATOLOGY REPORT", singleHb.header.testTitle)
        assertTrue(singleHb.rows.none { it.isSectionHeader })

        // 2. Glucose & HbA1c default no group heading
        val glucose = TestCatalog.buildReportFromSelectedKeys(setOf("bio_rbs", "bio_hba1c"), emptyList())
        assertTrue(glucose.rows.none { it.isSectionHeader })

        // 3. Lipid: 1-2 tests -> no group heading; >=3 tests -> Lipid Profile (Random/Fasting)
        val lipidTwo = TestCatalog.buildReportFromSelectedKeys(setOf("bio_chol_total", "bio_tg"), emptyList())
        assertTrue(lipidTwo.rows.none { it.isSectionHeader })

        val lipidFasting = TestCatalog.buildReportFromSelectedKeys(
            setOf("bio_chol_total", "bio_tg", "bio_hdl", "bio_ldl"),
            emptyList(),
            lipidMode = LipidProfileMode.FASTING
        )
        assertEquals("Lipid Profile (Fasting)", lipidFasting.rows.first { it.isSectionHeader }.name)

        // 4. LFT: single SGPT -> no heading; Bilirubin + SGPT + ALP -> LFT heading
        val singleSgpt = TestCatalog.buildReportFromSelectedKeys(setOf("bio_sgpt"), emptyList())
        assertTrue(singleSgpt.rows.none { it.isSectionHeader })

        val multiLft = TestCatalog.buildReportFromSelectedKeys(setOf("lft_tbil", "bio_sgpt", "bio_alp"), emptyList())
        assertEquals("LFT", multiLft.rows.first { it.isSectionHeader }.name)

        // 5. TSH single -> TSH heading; T3+T4+TSH -> THYROID FUNCTION TEST heading
        val singleTsh = TestCatalog.buildReportFromSelectedKeys(setOf("bio_tsh"), emptyList())
        assertEquals("THYROID STIMULATING HORMONE (TSH)", singleTsh.rows.first { it.isSectionHeader }.name)

        val fullTft = TestCatalog.buildReportFromSelectedKeys(setOf("bio_tsh", "tft_t3", "tft_t4"), emptyList())
        assertEquals("THYROID FUNCTION TEST", fullTft.rows.first { it.isSectionHeader }.name)

        // 6. Serology: single HBsAg / single Dengue NS1 -> no heading; Dengue NS1+IgM -> Dengue Profile
        val singleSero = TestCatalog.buildReportFromSelectedKeys(setOf("ser_hbsag", "feb_ns1"), emptyList())
        assertEquals("SEROLOGICAL REPORT", singleSero.header.testTitle)
        assertEquals(true, singleSero.header.showTopBanner)
        assertTrue(singleSero.rows.none { it.isSectionHeader })

        val denguePanel = TestCatalog.buildReportFromSelectedKeys(setOf("feb_ns1", "feb_digm"), emptyList())
        assertEquals("Dengue Profile", denguePanel.rows.first { it.isSectionHeader }.name)

        // 7. Urine R/E -> no BLOOD EXAMINATION REPORT top banner
        val urine = TestCatalog.buildReportFromSelectedKeys(setOf("ur_color", "ur_alb"), emptyList())
        assertEquals(false, urine.header.showTopBanner)
    }

    @Test
    fun bloodGroupingPreset_andCleanHeadingDefaultsWorkAsExpected() {
        // Default header and built reports have showSubTitle = false
        assertEquals(false, ReportHeaderConfig().showSubTitle)
        assertEquals(false, CbcTemplates.defaultReport().header.showSubTitle)

        val bgCatalog = TestCatalog.ALL_DEPARTMENTS
            .first { it.department == "HAEMATOLOGY" }
            .entries
        assertTrue(bgCatalog.any { it.key == "bg_abo" && it.templateRow.name == "Blood Group (ABO)" })
        assertTrue(bgCatalog.any { it.key == "bg_rh" && it.templateRow.name == "Rh (D) Factor" })

        val bgBuilt = TestCatalog.buildReportFromSelectedKeys(setOf("bg_abo", "bg_rh"), emptyList())
        assertEquals("HAEMATOLOGY", bgBuilt.header.department)
        assertEquals("BLOOD GROUPING REPORT", bgBuilt.header.testTitle)
        assertEquals(true, bgBuilt.header.showTopBanner)
        assertEquals("BLOOD EXAMINATION REPORT", bgBuilt.header.topBannerTitle)
        assertEquals(false, bgBuilt.header.showSubTitle)
        assertEquals(listOf("Blood Group (ABO)", "Rh (D) Factor"), bgBuilt.rows.map { it.name })

        // Mixed Blood Grouping + CBC adds clean "Blood Grouping" section header
        val mixedHem = TestCatalog.buildReportFromSelectedKeys(setOf("cbc_hb", "bg_abo", "bg_rh"), emptyList())
        assertTrue(mixedHem.rows.any { it.isSectionHeader && it.name == "Blood Grouping" })
        assertEquals(false, mixedHem.header.showSubTitle)

        // SavedReportTemplate preserves selected tests cleanly without patient results
        val sanitizedRows = bgBuilt.rows.map { it.copy(result = "", flag = "") }
        val template = SavedReportTemplate(
            name = "Blood Group Quick",
            header = bgBuilt.header,
            columns = bgBuilt.columns,
            rows = sanitizedRows
        )
        assertEquals(setOf("bg_abo", "bg_rh"), TestCatalog.inferSelectedKeysFromRows(template.rows))
        assertTrue(template.rows.all { it.result.isEmpty() && it.flag.isEmpty() })
    }

    @Test
    fun serologyBloodGrouping_producesSerologicalReportAndGroupsCleanly() {
        val serCatalog = TestCatalog.ALL_DEPARTMENTS
            .first { it.department == "SEROLOGY & IMMUNOLOGY" }
            .entries
        assertTrue(serCatalog.any { it.key == "ser_bg_abo" && it.templateRow.name == "Blood Group (ABO)" })
        assertTrue(serCatalog.any { it.key == "ser_bg_rh" && it.templateRow.name == "Rh (D) Factor" })

        val serBgOnly = TestCatalog.buildReportFromSelectedKeys(setOf("ser_bg_abo", "ser_bg_rh"), emptyList())
        assertEquals("SEROLOGY & IMMUNOLOGY", serBgOnly.header.department)
        assertEquals("SEROLOGICAL REPORT", serBgOnly.header.testTitle)
        assertEquals(true, serBgOnly.header.showTopBanner)
        assertEquals("BLOOD EXAMINATION REPORT", serBgOnly.header.topBannerTitle)
        assertTrue(serBgOnly.rows.none { it.isSectionHeader })
        assertEquals(listOf("Blood Group (ABO)", "Rh (D) Factor"), serBgOnly.rows.map { it.name })

        val mixedSero = TestCatalog.buildReportFromSelectedKeys(
            setOf("ser_hbsag", "ser_bg_abo", "ser_bg_rh"),
            emptyList()
        )
        assertEquals("SEROLOGICAL REPORT", mixedSero.header.testTitle)
        assertTrue(mixedSero.rows.any { it.isSectionHeader && it.name == "Blood Grouping" })
    }

    @Test
    fun patientInfoLabId_andDuplicateTestPreventionWorkCorrectly() {
        val defaultPatient = PatientInfo()
        assertEquals("", defaultPatient.labId)

        val filledPatient = PatientInfo(
            memoNo = "1001",
            reportDate = "09-Dec-2026",
            labId = "LAB-55"
        )
        assertEquals("LAB-55", filledPatient.labId)
        assertEquals("09-Dec-2026", filledPatient.reportDate)

        // Conflicting catalog keys (Haematology vs Serology Blood Grouping)
        val conflicts = TestCatalog.conflictingKeysFor(setOf("ser_bg_abo", "ser_bg_rh"))
        assertTrue(conflicts.contains("bg_abo"))
        assertTrue(conflicts.contains("bg_rh"))

        // Building a report with overlapping keys + custom duplicate name produces no duplicate non-section rows
        val customDuplicate = TestRow(
            id = "custom_dup_hb",
            name = "  hemoglobin (hb) ",
            result = "13.2"
        )
        val built = TestCatalog.buildReportFromSelectedKeys(
            selectedKeys = setOf("cbc_hb", "bg_abo", "bg_rh", "ser_bg_abo", "ser_bg_rh"),
            existingRows = listOf(customDuplicate)
        )
        val nonSectionNames = built.rows
            .filter { !it.isSectionHeader }
            .map { TestCatalog.normalizeName(it.name) }
        assertEquals(nonSectionNames.distinct().size, nonSectionNames.size)
        assertEquals(1, nonSectionNames.count { it == "blood group (abo)" })
        assertEquals(1, nonSectionNames.count { it == "rh (d) factor" })
        assertEquals(1, nonSectionNames.count { it == "hemoglobin (hb)" })

        // Lookup by normalized name matches catalog entry
        assertEquals("cbc_hb", TestCatalog.findKeyByName("Hemoglobin (Hb)"))
        assertEquals("cbc_hb", TestCatalog.findKeyByName("  hemoglobin (hb) "))
    }
}
