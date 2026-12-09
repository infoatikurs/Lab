package com.example.model

data class ReportPanelPreset(
    val id: String,
    val department: String,
    val testTitle: String,
    val subTitle: String,
    val topBannerTitle: String = "BLOOD EXAMINATION REPORT",
    val showTopBanner: Boolean = true,
    val columns: TableColumnConfig = TableColumnConfig(),
    val rowsBuilder: () -> List<TestRow>
)

object CbcTemplates {

    val COMMON_UNITS = listOf(
        "gm/dl",
        "g/dL",
        "g/L",
        "m/ul",
        "10^6/µL",
        "10^3/uL",
        "10^3/µL",
        "10^9/L",
        "10^12/L",
        "/cumm",
        "/HPF",
        "/LPF",
        "million/cumm",
        "lac/cumm",
        "%",
        "fL",
        "fl",
        "pg",
        "mm/1st hr",
        "mg/dl",
        "mg/dL",
        "U/L",
        "IU/L",
        "IU/mL",
        "mg/L",
        "mIU/L",
        "µIU/mL",
        "pg/mL",
        "ng/dL",
        "mmol/l",
        "mmol/L",
        "mEq/L",
        "mL/min/1.73m²",
        "min",
        "sec",
        "CFU/mL"
    )

    val SEX_OPTIONS = listOf("Male", "Female", "Child", "Other")

    val PANEL_PRESETS: List<ReportPanelPreset> = listOf(
        // ---------------- HAEMATOLOGY ----------------
        ReportPanelPreset(
            id = "hem_cbc",
            department = "HAEMATOLOGY",
            testTitle = "HAEMATOLOGY REPORT",
            subTitle = "(Estimations were carried out by Automated Haematology (5 part) & Verified manually)",
            rowsBuilder = { defaultCbcRows() }
        ),
        ReportPanelPreset(
            id = "hem_btct",
            department = "HAEMATOLOGY",
            testTitle = "HAEMATOLOGY REPORT (BT, CT & COAGULATION)",
            subTitle = "(Estimations were carried out manually / Automated Coagulometer & Verified)",
            rowsBuilder = { coagulationRows() }
        ),
        ReportPanelPreset(
            id = "hem_blood_group",
            department = "HAEMATOLOGY",
            testTitle = "BLOOD GROUPING REPORT",
            subTitle = "(Estimations were carried out by Slide / Tube Agglutination Method)",
            rowsBuilder = { bloodGroupingRows() }
        ),

        // ---------------- BIOCHEMISTRY ----------------
        ReportPanelPreset(
            id = "bio_panel",
            department = "BIOCHEMISTRY",
            testTitle = "BIOCHEMICAL REPORT",
            subTitle = "(Estimations were carried out by Fully Automated Biochemistry Analyzer)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { biochemistryPanelRows() }
        ),
        ReportPanelPreset(
            id = "bio_lft",
            department = "BIOCHEMISTRY",
            testTitle = "LIVER FUNCTION TEST (LFT)",
            subTitle = "(Estimations were carried out by Fully Automated Biochemistry Analyzer)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { lftRows() }
        ),
        ReportPanelPreset(
            id = "bio_rft",
            department = "BIOCHEMISTRY",
            testTitle = "RENAL FUNCTION TEST (RFT)",
            subTitle = "(Estimations were carried out by Fully Automated Biochemistry Analyzer)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { rftRows() }
        ),
        ReportPanelPreset(
            id = "bio_lipid",
            department = "BIOCHEMISTRY",
            testTitle = "LIPID PROFILE (RANDOM)",
            subTitle = "(Estimations were carried out by Fully Automated Biochemistry Analyzer)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { lipidRows() }
        ),
        ReportPanelPreset(
            id = "bio_lipid_fasting",
            department = "BIOCHEMISTRY",
            testTitle = "LIPID PROFILE (FASTING)",
            subTitle = "(Estimations were carried out by Fully Automated Biochemistry Analyzer — Fasting Serum)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { lipidRows() }
        ),
        ReportPanelPreset(
            id = "bio_glucose",
            department = "BIOCHEMISTRY",
            testTitle = "BLOOD GLUCOSE & HbA1c",
            subTitle = "(Estimations were carried out by Fully Automated Biochemistry Analyzer)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { glucoseRows() }
        ),
        ReportPanelPreset(
            id = "bio_thyroid",
            department = "BIOCHEMISTRY",
            testTitle = "THYROID FUNCTION TEST",
            subTitle = "(Estimations were carried out by Fully Automated Immunoassay / CLIA)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { thyroidRows() }
        ),

        // ---------------- SEROLOGY & IMMUNOLOGY ----------------
        ReportPanelPreset(
            id = "ser_screening",
            department = "SEROLOGY & IMMUNOLOGY",
            testTitle = "SEROLOGICAL REPORT",
            subTitle = "(Estimations were carried out by ICT / Latex Agglutination / ELISA & Verified manually)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { serologyScreeningRows() }
        ),
        ReportPanelPreset(
            id = "ser_febrile",
            department = "SEROLOGY & IMMUNOLOGY",
            testTitle = "SEROLOGICAL REPORT (FEBRILE & DENGUE)",
            subTitle = "(Estimations were carried out by Slide / Tube Agglutination & Rapid ICT)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { febrileRows() }
        ),
        ReportPanelPreset(
            id = "ser_blood_group",
            department = "SEROLOGY & IMMUNOLOGY",
            testTitle = "SEROLOGICAL REPORT",
            subTitle = "(Estimations were carried out by Slide / Tube Agglutination Method)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { serologyBloodGroupingRows() }
        ),
        ReportPanelPreset(
            id = "ser_thyroid",
            department = "SEROLOGY & IMMUNOLOGY",
            testTitle = "THYROID FUNCTION TEST (TFT)",
            subTitle = "Chemiluminescence Immunoassay — CLIA (Serum)",
            columns = TableColumnConfig(resultLabel = "Results"),
            rowsBuilder = { thyroidRows() }
        ),

        // ---------------- CLINICAL PATHOLOGY (URINE) ----------------
        ReportPanelPreset(
            id = "cp_urine",
            department = "CLINICAL PATHOLOGY (URINE)",
            testTitle = "ROUTINE URINE EXAMINATION (R/E)",
            subTitle = "Physical, Chemical & Microscopic Examination (Fresh Urine)",
            topBannerTitle = "",
            showTopBanner = false,
            columns = TableColumnConfig(
                testNameLabel = "Parameter",
                resultLabel = "Observed Result",
                unitLabel = "Unit",
                rangeLabel = "Normal / Reference",
                showUnit = true,
                showRange = true
            ),
            rowsBuilder = { urineRoutineRows() }
        ),

        // ---------------- CLINICAL PATHOLOGY (STOOL) ----------------
        ReportPanelPreset(
            id = "cp_stool",
            department = "CLINICAL PATHOLOGY (STOOL)",
            testTitle = "ROUTINE STOOL EXAMINATION (R/E)",
            subTitle = "Physical, Chemical & Microscopic Examination (Fresh Stool)",
            topBannerTitle = "",
            showTopBanner = false,
            columns = TableColumnConfig(
                testNameLabel = "Parameter",
                resultLabel = "Observed Result",
                unitLabel = "Unit",
                rangeLabel = "Normal / Reference",
                showUnit = true,
                showRange = true
            ),
            rowsBuilder = { stoolRoutineRows() }
        ),

        // ---------------- MICROBIOLOGY ----------------
        ReportPanelPreset(
            id = "mic_cs",
            department = "MICROBIOLOGY",
            testTitle = "CULTURE & SENSITIVITY REPORT",
            subTitle = "Aerobic Culture & Kirby-Bauer Disc Diffusion",
            topBannerTitle = "",
            showTopBanner = false,
            columns = TableColumnConfig(
                testNameLabel = "Test / Antibiotic",
                resultLabel = "Result / Sensitivity",
                unitLabel = "Unit",
                rangeLabel = "Interpretation",
                showUnit = false,
                showRange = true
            ),
            rowsBuilder = { cultureSensitivityRows() }
        )
    )

    val COMMON_DEPARTMENTS: List<String> = PANEL_PRESETS.map { it.department }.distinct()

    fun presetsForDepartment(department: String): List<ReportPanelPreset> {
        val exact = PANEL_PRESETS.filter { it.department.equals(department.trim(), ignoreCase = true) }
        return if (exact.isNotEmpty()) exact else PANEL_PRESETS
    }

    fun defaultPresetForDepartment(department: String): ReportPanelPreset? {
        return PANEL_PRESETS.firstOrNull { it.department.equals(department.trim(), ignoreCase = true) }
    }

    fun defaultReport(): LabReportData = LabReportData(
        patient = PatientInfo(),
        header = ReportHeaderConfig(
            topBannerTitle = "BLOOD EXAMINATION REPORT",
            showTopBanner = true,
            department = "HAEMATOLOGY",
            testTitle = "HAEMATOLOGY REPORT",
            subTitle = "(Estimations were carried out by Automated Haematology (5 part) & Verified manually)",
            showSubTitle = false
        ),
        columns = TableColumnConfig(),
        rows = defaultCbcRows(),
        useGlobalMargins = true,
        customMargins = PageMargins(),
        templateVersion = 3
    )

    fun defaultCbcRows(): List<TestRow> = listOf(
        TestRow(
            id = "cbc_hb",
            name = "Hemoglobin (Hb)",
            unit = "gm/dl",
            referenceRange = "Male : 12.5 - 17.0, Female : 11.0 - 15.0, Infant : 13.0 - 19.0",
            normalValue = "13.9",
            isBold = true,
            unitOptions = listOf("gm/dl", "g/dL", "g/L", "mmol/L"),
            rangeOptions = listOf(
                "Male : 12.5 - 17.0, Female : 11.0 - 15.0, Infant : 13.0 - 19.0",
                "12.5 - 17.0",
                "11.0 - 15.0"
            )
        ),
        TestRow(
            id = "cbc_esr",
            name = "ESR(Westergreen)",
            unit = "mm/1st hr",
            referenceRange = "Male : 0-10, Female : 0-20",
            normalValue = "08",
            isBold = true,
            unitOptions = listOf("mm/1st hr"),
            rangeOptions = listOf("Male : 0-10, Female : 0-20", "0 - 10", "0 - 20")
        ),
        TestRow(
            id = "cbc_wbc",
            name = "Total WBC Count(TC)",
            unit = "/cumm",
            referenceRange = "Adult : 4000 - 11000, Infant : 6000-18000",
            normalValue = "8,160",
            isBold = true,
            unitOptions = listOf("/cumm", "10^3/µL", "10^9/L"),
            rangeOptions = listOf("Adult : 4000 - 11000, Infant : 6000-18000", "4.0 - 11.0")
        ),
        TestRow(
            id = "cbc_sec_dlc",
            name = "Differential WBC Count (DC)",
            isSectionHeader = true,
            isBold = true
        ),
        TestRow(
            id = "cbc_neut",
            name = "Neutrophils",
            unit = "%",
            referenceRange = "Adult : 40 - 70, Child : 20 - 50",
            normalValue = "65",
            indentLevel = 1,
            unitOptions = listOf("%", "/cumm", "10^3/µL"),
            rangeOptions = listOf("Adult : 40 - 70, Child : 20 - 50", "40 - 75")
        ),
        TestRow(
            id = "cbc_lymph",
            name = "Lymphocytes",
            unit = "%",
            referenceRange = "Adult : 20 - 40, Child : 40 - 75",
            normalValue = "27",
            indentLevel = 1,
            unitOptions = listOf("%", "/cumm", "10^3/µL"),
            rangeOptions = listOf("Adult : 20 - 40, Child : 40 - 75", "20 - 45")
        ),
        TestRow(
            id = "cbc_mono",
            name = "Monocytes",
            unit = "%",
            referenceRange = "Adult : 02 - 08",
            normalValue = "05",
            indentLevel = 1,
            unitOptions = listOf("%", "/cumm", "10^3/µL"),
            rangeOptions = listOf("Adult : 02 - 08", "2 - 10")
        ),
        TestRow(
            id = "cbc_eos",
            name = "Eosinophils",
            unit = "%",
            referenceRange = "Adult : 01 - 06",
            normalValue = "03",
            indentLevel = 1,
            unitOptions = listOf("%", "/cumm", "10^3/µL"),
            rangeOptions = listOf("Adult : 01 - 06", "0 - 6")
        ),
        TestRow(
            id = "cbc_baso",
            name = "Basophils",
            unit = "%",
            referenceRange = "Adult : 00 - 01",
            normalValue = "00",
            indentLevel = 1,
            unitOptions = listOf("%", "/cumm", "10^3/µL"),
            rangeOptions = listOf("Adult : 00 - 01", "0 - 2")
        ),
        TestRow(
            id = "cbc_ce",
            name = "Total Cir. Eosinophils",
            unit = "/cumm",
            referenceRange = "Adult : 50 - 450",
            normalValue = "245",
            indentLevel = 1,
            unitOptions = listOf("/cumm", "10^3/µL"),
            rangeOptions = listOf("Adult : 50 - 450", "40 - 440")
        ),
        TestRow(
            id = "cbc_rbc",
            name = "Total RBC Count",
            unit = "m/ul",
            referenceRange = "Male : 4.5 - 6.5, Female : 3.8 - 5.8",
            normalValue = "5.20",
            isBold = true,
            unitOptions = listOf("m/ul", "10^6/µL", "million/cumm", "10^12/L"),
            rangeOptions = listOf("Male : 4.5 - 6.5, Female : 3.8 - 5.8", "4.5 - 6.5", "3.8 - 5.8")
        ),
        TestRow(
            id = "cbc_pcv",
            name = "HCT/PCV",
            unit = "%",
            referenceRange = "Male : 40 - 54, Female : 37 - 47",
            normalValue = "45.0",
            indentLevel = 1,
            unitOptions = listOf("%", "L/L"),
            rangeOptions = listOf("Male : 40 - 54, Female : 37 - 47", "40 - 54", "37 - 47")
        ),
        TestRow(
            id = "cbc_mcv",
            name = "MCV",
            unit = "fL",
            referenceRange = "Adult : 76 - 94",
            normalValue = "84.0",
            indentLevel = 1,
            unitOptions = listOf("fL"),
            rangeOptions = listOf("Adult : 76 - 94", "80 - 100")
        ),
        TestRow(
            id = "cbc_mch",
            name = "MCH",
            unit = "pg",
            referenceRange = "Adult : 27 - 32",
            normalValue = "29.0",
            indentLevel = 1,
            unitOptions = listOf("pg"),
            rangeOptions = listOf("Adult : 27 - 32", "27 - 33")
        ),
        TestRow(
            id = "cbc_mchc",
            name = "MCHC",
            unit = "g/dL",
            referenceRange = "Adult : 29 - 34",
            normalValue = "32.0",
            indentLevel = 1,
            unitOptions = listOf("g/dL", "gm/dl", "%"),
            rangeOptions = listOf("Adult : 29 - 34", "32 - 36")
        ),
        TestRow(
            id = "cbc_rdw",
            name = "RDW-CV",
            unit = "%",
            referenceRange = "Adult : 11.0 - 16.0",
            normalValue = "13.5",
            indentLevel = 1,
            unitOptions = listOf("%"),
            rangeOptions = listOf("Adult : 11.0 - 16.0", "11.5 - 14.5")
        ),
        TestRow(
            id = "cbc_rdwsd",
            name = "RDW-SD",
            unit = "fl",
            referenceRange = "Adult : 35 - 56",
            normalValue = "41.4",
            indentLevel = 1,
            unitOptions = listOf("fl", "fL"),
            rangeOptions = listOf("Adult : 35 - 56", "37 - 54")
        ),
        TestRow(
            id = "cbc_pdw",
            name = "PDW",
            unit = "fL",
            referenceRange = "Adult : 35 - 56",
            normalValue = "42.0",
            indentLevel = 1,
            unitOptions = listOf("fL", "%"),
            rangeOptions = listOf("Adult : 35 - 56", "9.0 - 17.0")
        ),
        TestRow(
            id = "cbc_plt",
            name = "Total Platelet Count (PC)",
            unit = "/cumm",
            referenceRange = "Adult : 1,50,000 - 4,50,000",
            normalValue = "2,50,000",
            isBold = true,
            unitOptions = listOf("/cumm", "10^3/µL", "lac/cumm", "10^9/L"),
            rangeOptions = listOf("Adult : 1,50,000 - 4,50,000", "150 - 450", "1.5 - 4.5")
        ),
        TestRow(
            id = "cbc_mpv",
            name = "MPV",
            unit = "fL",
            referenceRange = "Adult : 7.0 - 11.0",
            normalValue = "9.2",
            indentLevel = 1,
            unitOptions = listOf("fL"),
            rangeOptions = listOf("Adult : 7.0 - 11.0", "7.4 - 10.4")
        ),
        TestRow(
            id = "cbc_pct",
            name = "PCT",
            unit = "%",
            referenceRange = "Adult : 0.1 - 0.2",
            normalValue = "0.18",
            indentLevel = 1,
            unitOptions = listOf("%"),
            rangeOptions = listOf("Adult : 0.1 - 0.2", "0.15 - 0.35")
        ),
        TestRow(
            id = "cbc_plcr",
            name = "P-LCR",
            unit = "%",
            referenceRange = "Adult : 13.0 - 43.0",
            normalValue = "28.5",
            indentLevel = 1,
            unitOptions = listOf("%"),
            rangeOptions = listOf("Adult : 13.0 - 43.0")
        ),
        TestRow(
            id = "cbc_plcc",
            name = "P-LCC",
            unit = "10^3/uL",
            referenceRange = "Adult : 44.0 - 140.0",
            normalValue = "105",
            indentLevel = 1,
            unitOptions = listOf("10^3/uL", "10^9/L"),
            rangeOptions = listOf("Adult : 44.0 - 140.0", "30.0 - 90.0")
        ),
        TestRow(
            id = "cbc_bt",
            name = "Bleeding Time (BT)",
            unit = "min",
            referenceRange = "2.0 - 7.0",
            normalValue = "",
            isBold = true,
            printWhenBlank = false,
            unitOptions = listOf("min", "sec"),
            rangeOptions = listOf("2.0 - 7.0", "1.0 - 5.0", "Duke Method: 1 - 4 min")
        ),
        TestRow(
            id = "cbc_ct",
            name = "Clotting Time (CT)",
            unit = "min",
            referenceRange = "4.0 - 10.0",
            normalValue = "",
            isBold = true,
            printWhenBlank = false,
            unitOptions = listOf("min", "sec"),
            rangeOptions = listOf("4.0 - 10.0", "3.0 - 8.0", "Capillary Tube: 3 - 7 min")
        )
    )

    private fun coagulationRows(): List<TestRow> = listOf(
        TestRow(
            id = "coag_bt",
            name = "Bleeding Time (BT)",
            unit = "min",
            referenceRange = "2.0 - 7.0",
            normalValue = "3.5",
            isBold = true,
            unitOptions = listOf("min", "sec"),
            rangeOptions = listOf("2.0 - 7.0", "1.0 - 5.0", "Duke Method: 1 - 4 min")
        ),
        TestRow(
            id = "coag_ct",
            name = "Clotting Time (CT)",
            unit = "min",
            referenceRange = "4.0 - 10.0",
            normalValue = "6.0",
            isBold = true,
            unitOptions = listOf("min", "sec"),
            rangeOptions = listOf("4.0 - 10.0", "3.0 - 8.0", "Capillary Tube: 3 - 7 min")
        ),
        TestRow(
            id = "coag_pt",
            name = "Prothrombin Time (PT - Patient)",
            unit = "sec",
            referenceRange = "11.0 - 14.5",
            normalValue = "12.4",
            unitOptions = listOf("sec"),
            rangeOptions = listOf("11.0 - 14.5", "11.0 - 13.5")
        ),
        TestRow(
            id = "coag_ctrl",
            name = "Prothrombin Time (Control)",
            unit = "sec",
            referenceRange = "12.0",
            normalValue = "12.0",
            unitOptions = listOf("sec"),
            rangeOptions = listOf("12.0", "11.5 - 12.5")
        ),
        TestRow(
            id = "coag_inr",
            name = "INR",
            unit = "",
            referenceRange = "0.8 - 1.2",
            normalValue = "1.03",
            rangeOptions = listOf("0.8 - 1.2", "Therapeutic: 2.0 - 3.0")
        ),
        TestRow(
            id = "coag_aptt",
            name = "APTT",
            unit = "sec",
            referenceRange = "25.0 - 36.0",
            normalValue = "29.5",
            unitOptions = listOf("sec"),
            rangeOptions = listOf("25.0 - 36.0", "26.0 - 38.0")
        )
    )

    private fun bloodGroupingRows(): List<TestRow> = listOf(
        TestRow(
            id = "bg_abo",
            name = "Blood Group (ABO)",
            unit = "",
            referenceRange = "",
            normalValue = "O",
            isBold = true,
            resultOptions = listOf("A", "B", "AB", "O"),
            rangeOptions = listOf("", "ABO System")
        ),
        TestRow(
            id = "bg_rh",
            name = "Rh (D) Factor",
            unit = "",
            referenceRange = "",
            normalValue = "Positive (+ve)",
            isBold = true,
            resultOptions = listOf("Positive (+ve)", "Negative (-ve)"),
            rangeOptions = listOf("", "Rh Typing")
        )
    )

    private fun biochemistryPanelRows(): List<TestRow> = listOf(
        TestRow(
            id = "bio_rbs",
            name = "Random Blood Sugar (RBS)",
            unit = "mmol/l",
            referenceRange = "3.9 - 8.8",
            normalValue = "6.40",
            unitOptions = listOf("mmol/l", "mmol/L", "mg/dl", "mg/dL"),
            rangeOptions = listOf("3.9 - 8.8", "70 - 140")
        ),
        TestRow(
            id = "bio_2hrs_bs",
            name = "2hrs Blood Sugar",
            unit = "mmol/l",
            referenceRange = "Adults 3.9–6.4, 1- 6 years 4.1–7.0, 7-19 years 3.9–5.9",
            normalValue = "5.80",
            unitOptions = listOf("mmol/l", "mmol/L", "mg/dl", "mg/dL"),
            rangeOptions = listOf(
                "Adults 3.9–6.4, 1- 6 years 4.1–7.0, 7-19 years 3.9–5.9",
                "< 7.8",
                "< 140"
            )
        ),
        TestRow(
            id = "bio_sec_egfr",
            name = "eGFR",
            isSectionHeader = true
        ),
        TestRow(
            id = "bio_creat",
            name = "Serum Creatinine",
            unit = "mg/dl",
            referenceRange = "Males: 0.70 - 1.20, Females : 0.50 - 0.90",
            normalValue = "0.85",
            indentLevel = 1,
            unitOptions = listOf("mg/dl", "mg/dL", "µmol/L"),
            rangeOptions = listOf(
                "Males: 0.70 - 1.20, Females : 0.50 - 0.90",
                "0.70 - 1.20",
                "0.50 - 0.90"
            )
        ),
        TestRow(
            id = "bio_egfr",
            name = "eGFR",
            unit = "mL/min/1.73m²",
            referenceRange = ">90",
            normalValue = "105",
            indentLevel = 1,
            unitOptions = listOf("mL/min/1.73m²"),
            rangeOptions = listOf(">90", ">= 90")
        ),
        TestRow(
            id = "bio_uric",
            name = "Serum Uric Acid",
            unit = "mg/dl",
            referenceRange = "Male : 3.4-7.0, Female : 2.4 - 5.7",
            normalValue = "4.80",
            unitOptions = listOf("mg/dl", "mg/dL", "µmol/L"),
            rangeOptions = listOf("Male : 3.4-7.0, Female : 2.4 - 5.7", "3.4 - 7.0", "2.4 - 5.7")
        ),
        TestRow(
            id = "bio_sec_lipid",
            name = "Lipid Profile (Random)",
            isSectionHeader = true
        ),
        TestRow(
            id = "bio_chol_total",
            name = "Serum Cholesterol (Total)",
            unit = "mg/dl",
            referenceRange = "Desirable <200, Suspect 200-204, High >240",
            normalValue = "168.00",
            indentLevel = 1,
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("Desirable <200, Suspect 200-204, High >240", "< 200")
        ),
        TestRow(
            id = "bio_tg",
            name = "Triglyceride (TG)",
            unit = "mg/dl",
            referenceRange = "Up to 150",
            normalValue = "122.00",
            indentLevel = 1,
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("Up to 150", "< 150")
        ),
        TestRow(
            id = "bio_hdl",
            name = "Serum Cholesterol (HDL)",
            unit = "mg/dl",
            referenceRange = "Male: 35 - 55, Female 45 - 65",
            normalValue = "48.00",
            indentLevel = 1,
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("Male: 35 - 55, Female 45 - 65", "> 40")
        ),
        TestRow(
            id = "bio_ldl",
            name = "Serum Cholesterol (LDL)",
            unit = "mg/dl",
            referenceRange = "Up to 150",
            normalValue = "96.0",
            indentLevel = 1,
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("Up to 150", "< 100", "< 130")
        ),
        TestRow(
            id = "bio_chol_hdl_ratio",
            name = "T.Chol/HDL ratio",
            unit = "",
            referenceRange = "<5.0(Men), <4.4(Women)",
            normalValue = "3.50",
            indentLevel = 1,
            rangeOptions = listOf("<5.0(Men), <4.4(Women)", "< 4.5")
        ),
        TestRow(
            id = "bio_ldl_hdl_ratio",
            name = "LDL/HDL ratio",
            unit = "",
            referenceRange = "<3.3 (Men), <2.9 (Women)",
            normalValue = "2.00",
            indentLevel = 1,
            rangeOptions = listOf("<3.3 (Men), <2.9 (Women)", "< 3.0")
        ),
        TestRow(
            id = "bio_sec_lft",
            name = "LFT",
            isSectionHeader = true
        ),
        TestRow(
            id = "bio_sgot",
            name = "SGOT (AST)",
            unit = "U/L",
            referenceRange = "10 - 35",
            normalValue = "22.00",
            indentLevel = 1,
            unitOptions = listOf("U/L", "IU/L"),
            rangeOptions = listOf("10 - 35", "Male : 10 - 40, Female : 9 - 32")
        ),
        TestRow(
            id = "bio_sgpt",
            name = "SGPT (ALT)",
            unit = "U/L",
            referenceRange = "10-40",
            normalValue = "24.00",
            indentLevel = 1,
            unitOptions = listOf("U/L", "IU/L"),
            rangeOptions = listOf("10-40", "Male : 10 - 40, Female : 7 - 35")
        ),
        TestRow(
            id = "bio_alp",
            name = "Alkaline Phosphatase (ALP)",
            unit = "U/L",
            referenceRange = "40 - 129 (Adult Men), 35 - 104 (Adult Women)",
            normalValue = "78.00",
            indentLevel = 1,
            unitOptions = listOf("U/L", "IU/L"),
            rangeOptions = listOf("40 - 129 (Adult Men), 35 - 104 (Adult Women)", "40 - 130")
        ),
        TestRow(
            id = "bio_ca",
            name = "Calcium",
            unit = "mg/dl",
            referenceRange = "8.5 - 10.6",
            normalValue = "9.20",
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("8.5 - 10.6", "8.6 - 10.2")
        ),
        TestRow(
            id = "bio_hba1c",
            name = "HbA1c",
            unit = "%",
            referenceRange = "<6.5",
            normalValue = "5.4",
            indentLevel = 0,
            unitOptions = listOf("%", "mmol/mol"),
            rangeOptions = listOf("<6.5", "4.0 - 5.6", "< 5.7")
        ),
        TestRow(
            id = "bio_sec_tsh",
            name = "THYROID STIMULATING HORMONE (TSH)",
            isSectionHeader = true
        ),
        TestRow(
            id = "bio_tsh",
            name = "TSH (Serum)",
            unit = "mIU/L",
            referenceRange = "0.3 - 4.2",
            normalValue = "1.85",
            indentLevel = 1,
            unitOptions = listOf("mIU/L", "µIU/mL"),
            rangeOptions = listOf("0.3 - 4.2", "0.35 - 4.94")
        )
    )

    private fun lftRows(): List<TestRow> = listOf(
        TestRow(
            id = "lft_tbil",
            name = "Serum Bilirubin (Total)",
            unit = "mg/dl",
            referenceRange = "0.2 - 1.2",
            normalValue = "0.80",
            unitOptions = listOf("mg/dl", "mg/dL", "µmol/L"),
            rangeOptions = listOf("0.2 - 1.2", "0.3 - 1.0")
        ),
        TestRow(
            id = "lft_dbil",
            name = "Serum Bilirubin (Direct)",
            unit = "mg/dl",
            referenceRange = "0.0 - 0.3",
            normalValue = "0.20",
            unitOptions = listOf("mg/dl", "mg/dL", "µmol/L"),
            rangeOptions = listOf("0.0 - 0.3", "< 0.3")
        ),
        TestRow(
            id = "lft_ibil",
            name = "Serum Bilirubin (Indirect)",
            unit = "mg/dl",
            referenceRange = "0.1 - 0.9",
            normalValue = "0.60",
            unitOptions = listOf("mg/dl", "mg/dL", "µmol/L"),
            rangeOptions = listOf("0.1 - 0.9", "0.2 - 0.8")
        ),
        TestRow(
            id = "lft_sgot",
            name = "SGOT (AST)",
            unit = "U/L",
            referenceRange = "10 - 35",
            normalValue = "22.00",
            unitOptions = listOf("U/L", "IU/L"),
            rangeOptions = listOf("10 - 35", "Male : 10 - 40, Female : 9 - 32")
        ),
        TestRow(
            id = "lft_sgpt",
            name = "SGPT (ALT)",
            unit = "U/L",
            referenceRange = "10-40",
            normalValue = "24.00",
            unitOptions = listOf("U/L", "IU/L"),
            rangeOptions = listOf("10-40", "Male : 10 - 40, Female : 7 - 35")
        ),
        TestRow(
            id = "lft_alp",
            name = "Alkaline Phosphatase (ALP)",
            unit = "U/L",
            referenceRange = "40 - 129 (Adult Men), 35 - 104 (Adult Women)",
            normalValue = "78.00",
            unitOptions = listOf("U/L", "IU/L"),
            rangeOptions = listOf("40 - 129 (Adult Men), 35 - 104 (Adult Women)", "40 - 130")
        ),
        TestRow(
            id = "lft_tp",
            name = "Total Protein",
            unit = "g/dL",
            referenceRange = "6.4 - 8.3",
            normalValue = "7.2",
            unitOptions = listOf("g/dL", "g/L"),
            rangeOptions = listOf("6.4 - 8.3", "6.0 - 8.0")
        ),
        TestRow(
            id = "lft_alb",
            name = "Serum Albumin",
            unit = "g/dL",
            referenceRange = "3.5 - 5.2",
            normalValue = "4.3",
            unitOptions = listOf("g/dL", "g/L"),
            rangeOptions = listOf("3.5 - 5.2", "3.5 - 5.0")
        ),
        TestRow(
            id = "lft_glob",
            name = "Serum Globulin",
            unit = "g/dL",
            referenceRange = "2.0 - 3.5",
            normalValue = "2.9",
            unitOptions = listOf("g/dL", "g/L"),
            rangeOptions = listOf("2.0 - 3.5")
        ),
        TestRow(
            id = "lft_ag",
            name = "A/G Ratio",
            unit = "",
            referenceRange = "1.1 - 2.2",
            normalValue = "1.5",
            rangeOptions = listOf("1.1 - 2.2", "1.2 - 2.2")
        )
    )

    private fun rftRows(): List<TestRow> = listOf(
        TestRow(
            id = "rft_urea",
            name = "Serum Urea",
            unit = "mg/dl",
            referenceRange = "15 - 45",
            normalValue = "26",
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("15 - 45", "10 - 50")
        ),
        TestRow(
            id = "rft_bun",
            name = "Blood Urea Nitrogen (BUN)",
            unit = "mg/dl",
            referenceRange = "7 - 20",
            normalValue = "12",
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("7 - 20", "6 - 20")
        ),
        TestRow(
            id = "rft_creat",
            name = "Serum Creatinine",
            unit = "mg/dl",
            referenceRange = "Males: 0.70 - 1.20, Females : 0.50 - 0.90",
            normalValue = "0.85",
            unitOptions = listOf("mg/dl", "mg/dL", "µmol/L"),
            rangeOptions = listOf("Males: 0.70 - 1.20, Females : 0.50 - 0.90", "0.6 - 1.2")
        ),
        TestRow(
            id = "rft_egfr",
            name = "eGFR",
            unit = "mL/min/1.73m²",
            referenceRange = ">90",
            normalValue = "105",
            unitOptions = listOf("mL/min/1.73m²"),
            rangeOptions = listOf(">90", ">= 90")
        ),
        TestRow(
            id = "rft_uric",
            name = "Serum Uric Acid",
            unit = "mg/dl",
            referenceRange = "Male : 3.4-7.0, Female : 2.4 - 5.7",
            normalValue = "4.80",
            unitOptions = listOf("mg/dl", "mg/dL", "µmol/L"),
            rangeOptions = listOf("Male : 3.4-7.0, Female : 2.4 - 5.7")
        ),
        TestRow(
            id = "rft_sec_elec",
            name = "Serum Electrolytes",
            isSectionHeader = true
        ),
        TestRow(
            id = "rft_na",
            name = "Sodium (Na+)",
            unit = "mmol/l",
            referenceRange = "135 - 145",
            normalValue = "140",
            indentLevel = 1,
            unitOptions = listOf("mmol/l", "mmol/L", "mEq/L"),
            rangeOptions = listOf("135 - 145", "136 - 146")
        ),
        TestRow(
            id = "rft_k",
            name = "Potassium (K+)",
            unit = "mmol/l",
            referenceRange = "3.5 - 5.1",
            normalValue = "4.2",
            indentLevel = 1,
            unitOptions = listOf("mmol/l", "mmol/L", "mEq/L"),
            rangeOptions = listOf("3.5 - 5.1", "3.5 - 5.0")
        ),
        TestRow(
            id = "rft_cl",
            name = "Chloride (Cl-)",
            unit = "mmol/l",
            referenceRange = "98 - 107",
            normalValue = "102",
            indentLevel = 1,
            unitOptions = listOf("mmol/l", "mmol/L", "mEq/L"),
            rangeOptions = listOf("98 - 107", "96 - 106")
        )
    )

    private fun lipidRows(): List<TestRow> = listOf(
        TestRow(
            id = "lip_tc",
            name = "Serum Cholesterol (Total)",
            unit = "mg/dl",
            referenceRange = "Desirable <200, Suspect 200-204, High >240",
            normalValue = "168.00",
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("Desirable <200, Suspect 200-204, High >240", "< 200")
        ),
        TestRow(
            id = "lip_tg",
            name = "Triglyceride (TG)",
            unit = "mg/dl",
            referenceRange = "Up to 150",
            normalValue = "122.00",
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("Up to 150", "< 150")
        ),
        TestRow(
            id = "lip_hdl",
            name = "Serum Cholesterol (HDL)",
            unit = "mg/dl",
            referenceRange = "Male: 35 - 55, Female 45 - 65",
            normalValue = "48.00",
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("Male: 35 - 55, Female 45 - 65", "> 40")
        ),
        TestRow(
            id = "lip_ldl",
            name = "Serum Cholesterol (LDL)",
            unit = "mg/dl",
            referenceRange = "Up to 150",
            normalValue = "96.0",
            unitOptions = listOf("mg/dl", "mg/dL", "mmol/l"),
            rangeOptions = listOf("Up to 150", "< 100", "< 130")
        ),
        TestRow(
            id = "lip_ratio",
            name = "T.Chol/HDL ratio",
            unit = "",
            referenceRange = "<5.0(Men), <4.4(Women)",
            normalValue = "3.50",
            rangeOptions = listOf("<5.0(Men), <4.4(Women)", "< 4.5")
        ),
        TestRow(
            id = "lip_ldl_hdl_ratio",
            name = "LDL/HDL ratio",
            unit = "",
            referenceRange = "<3.3 (Men), <2.9 (Women)",
            normalValue = "2.00",
            rangeOptions = listOf("<3.3 (Men), <2.9 (Women)", "< 3.0")
        )
    )

    private fun glucoseRows(): List<TestRow> = listOf(
        TestRow(
            id = "glu_fbs",
            name = "Fasting Blood Glucose (FBS)",
            unit = "mmol/l",
            referenceRange = "3.9 - 6.1",
            normalValue = "5.10",
            unitOptions = listOf("mmol/l", "mmol/L", "mg/dl", "mg/dL"),
            rangeOptions = listOf("3.9 - 6.1", "70 - 99")
        ),
        TestRow(
            id = "glu_rbs",
            name = "Random Blood Sugar (RBS)",
            unit = "mmol/l",
            referenceRange = "3.9 - 8.8",
            normalValue = "6.40",
            unitOptions = listOf("mmol/l", "mmol/L", "mg/dl", "mg/dL"),
            rangeOptions = listOf("3.9 - 8.8", "70 - 140")
        ),
        TestRow(
            id = "glu_ppbs",
            name = "2hrs Blood Sugar",
            unit = "mmol/l",
            referenceRange = "Adults 3.9–6.4, 1- 6 years 4.1–7.0, 7-19 years 3.9–5.9",
            normalValue = "5.80",
            unitOptions = listOf("mmol/l", "mmol/L", "mg/dl", "mg/dL"),
            rangeOptions = listOf(
                "Adults 3.9–6.4, 1- 6 years 4.1–7.0, 7-19 years 3.9–5.9",
                "< 7.8",
                "< 140"
            )
        ),
        TestRow(
            id = "glu_hba1c",
            name = "HbA1c",
            unit = "%",
            referenceRange = "<6.5",
            normalValue = "5.4",
            unitOptions = listOf("%", "mmol/mol"),
            rangeOptions = listOf("<6.5", "4.0 - 5.6", "< 5.7")
        )
    )

    private fun serologyScreeningRows(): List<TestRow> = listOf(
        TestRow(
            id = "ser_hbsag",
            name = "HBsAg (Hepatitis B Surface Antigen)",
            unit = "",
            referenceRange = "Non-Reactive",
            normalValue = "Non-Reactive",
            resultOptions = listOf("Non-Reactive", "Reactive"),
            rangeOptions = listOf("Non-Reactive", "Negative")
        ),
        TestRow(
            id = "ser_hcv",
            name = "Anti-HCV (Hepatitis C Antibody)",
            unit = "",
            referenceRange = "Non-Reactive",
            normalValue = "Non-Reactive",
            resultOptions = listOf("Non-Reactive", "Reactive"),
            rangeOptions = listOf("Non-Reactive", "Negative")
        ),
        TestRow(
            id = "ser_hiv",
            name = "HIV 1 & 2 Antibody",
            unit = "",
            referenceRange = "Non-Reactive",
            normalValue = "Non-Reactive",
            resultOptions = listOf("Non-Reactive", "Reactive"),
            rangeOptions = listOf("Non-Reactive", "Negative")
        ),
        TestRow(
            id = "ser_vdrl",
            name = "VDRL / RPR",
            unit = "",
            referenceRange = "Non-Reactive",
            normalValue = "Non-Reactive",
            resultOptions = listOf("Non-Reactive", "Reactive"),
            rangeOptions = listOf("Non-Reactive")
        ),
        TestRow(
            id = "ser_crp",
            name = "CRP (C-Reactive Protein)",
            unit = "mg/L",
            referenceRange = "< 6.0",
            normalValue = "2.4",
            unitOptions = listOf("mg/L", "mg/dL"),
            rangeOptions = listOf("< 6.0", "< 5.0", "Negative")
        ),
        TestRow(
            id = "ser_aso",
            name = "ASO Titre",
            unit = "IU/mL",
            referenceRange = "< 200",
            normalValue = "85",
            unitOptions = listOf("IU/mL"),
            rangeOptions = listOf("< 200", "Negative")
        ),
        TestRow(
            id = "ser_ra",
            name = "RA Factor (Rheumatoid Factor)",
            unit = "IU/mL",
            referenceRange = "< 14",
            normalValue = "Non-Reactive",
            unitOptions = listOf("IU/mL", ""),
            resultOptions = listOf("Non-Reactive", "Reactive", "< 14"),
            rangeOptions = listOf("< 14", "Non-Reactive", "Negative")
        )
    )

    private fun febrileRows(): List<TestRow> = listOf(
        TestRow(
            id = "feb_sec_widal",
            name = "Widal Test",
            isSectionHeader = true
        ),
        TestRow(
            id = "feb_to",
            name = "Salmonella Typhi 'O'",
            unit = "Titre",
            referenceRange = "< 1:80",
            normalValue = "< 1:80",
            resultOptions = listOf("< 1:80", "1:80", "1:160", "1:320"),
            rangeOptions = listOf("< 1:80", "Negative")
        ),
        TestRow(
            id = "feb_th",
            name = "Salmonella Typhi 'H'",
            unit = "Titre",
            referenceRange = "< 1:80",
            normalValue = "< 1:80",
            resultOptions = listOf("< 1:80", "1:80", "1:160", "1:320"),
            rangeOptions = listOf("< 1:80", "Negative")
        ),
        TestRow(
            id = "feb_ah",
            name = "Salmonella Paratyphi 'AH'",
            unit = "Titre",
            referenceRange = "< 1:80",
            normalValue = "< 1:80",
            resultOptions = listOf("< 1:80", "1:80", "1:160"),
            rangeOptions = listOf("< 1:80", "Negative")
        ),
        TestRow(
            id = "feb_bh",
            name = "Salmonella Paratyphi 'BH'",
            unit = "Titre",
            referenceRange = "< 1:80",
            normalValue = "< 1:80",
            resultOptions = listOf("< 1:80", "1:80", "1:160"),
            rangeOptions = listOf("< 1:80", "Negative")
        ),
        TestRow(
            id = "feb_sec_rapid",
            name = "Dengue & Malaria ICT",
            isSectionHeader = true
        ),
        TestRow(
            id = "feb_ns1",
            name = "Dengue NS1 Antigen",
            referenceRange = "Negative",
            normalValue = "Negative",
            resultOptions = listOf("Negative", "Positive"),
            rangeOptions = listOf("Negative")
        ),
        TestRow(
            id = "feb_digm",
            name = "Dengue IgM Antibody",
            referenceRange = "Negative",
            normalValue = "Negative",
            resultOptions = listOf("Negative", "Positive"),
            rangeOptions = listOf("Negative")
        ),
        TestRow(
            id = "feb_digg",
            name = "Dengue IgG Antibody",
            referenceRange = "Negative",
            normalValue = "Negative",
            resultOptions = listOf("Negative", "Positive"),
            rangeOptions = listOf("Negative")
        ),
        TestRow(
            id = "feb_mal",
            name = "Malaria Antigen (Pf / Pv)",
            referenceRange = "Negative",
            normalValue = "Negative",
            resultOptions = listOf("Negative", "Positive (P. falciparum)", "Positive (P. vivax)"),
            rangeOptions = listOf("Negative")
        )
    )

    private fun serologyBloodGroupingRows(): List<TestRow> = listOf(
        TestRow(
            id = "ser_bg_abo",
            name = "Blood Group (ABO)",
            unit = "",
            referenceRange = "",
            normalValue = "O",
            isBold = true,
            resultOptions = listOf("A", "B", "AB", "O"),
            rangeOptions = listOf("", "ABO System")
        ),
        TestRow(
            id = "ser_bg_rh",
            name = "Rh (D) Factor",
            unit = "",
            referenceRange = "",
            normalValue = "Positive (+ve)",
            isBold = true,
            resultOptions = listOf("Positive (+ve)", "Negative (-ve)"),
            rangeOptions = listOf("", "Rh Typing")
        )
    )

    private fun thyroidRows(): List<TestRow> = listOf(
        TestRow(
            id = "tft_tsh",
            name = "TSH (Serum)",
            unit = "mIU/L",
            referenceRange = "0.3 - 4.2",
            normalValue = "1.85",
            unitOptions = listOf("mIU/L", "µIU/mL"),
            rangeOptions = listOf("0.3 - 4.2", "0.35 - 4.94")
        ),
        TestRow(
            id = "tft_ft3",
            name = "Free T3 (FT3)",
            unit = "pg/mL",
            referenceRange = "1.71 - 3.71",
            normalValue = "2.75",
            unitOptions = listOf("pg/mL", "pmol/L"),
            rangeOptions = listOf("1.71 - 3.71", "2.0 - 4.4")
        ),
        TestRow(
            id = "tft_ft4",
            name = "Free T4 (FT4)",
            unit = "ng/dL",
            referenceRange = "0.70 - 1.48",
            normalValue = "1.12",
            unitOptions = listOf("ng/dL", "pmol/L"),
            rangeOptions = listOf("0.70 - 1.48", "0.8 - 1.8")
        ),
        TestRow(
            id = "tft_t3",
            name = "Total T3",
            unit = "ng/mL",
            referenceRange = "0.60 - 1.81",
            normalValue = "1.15",
            unitOptions = listOf("ng/mL", "nmol/L"),
            rangeOptions = listOf("0.60 - 1.81")
        ),
        TestRow(
            id = "tft_t4",
            name = "Total T4",
            unit = "µg/dL",
            referenceRange = "4.87 - 11.72",
            normalValue = "8.10",
            unitOptions = listOf("µg/dL", "nmol/L"),
            rangeOptions = listOf("4.87 - 11.72")
        )
    )

    private fun urineRoutineRows(): List<TestRow> = listOf(
        TestRow(id = "ur_sec_phys", name = "Physical Examination", isSectionHeader = true),
        TestRow(
            id = "ur_color",
            name = "Colour",
            referenceRange = "Pale Yellow",
            normalValue = "Pale Yellow",
            resultOptions = listOf("Pale Yellow", "Straw", "Yellow", "Amber", "Reddish"),
            rangeOptions = listOf("Pale Yellow", "Straw to Yellow")
        ),
        TestRow(
            id = "ur_app",
            name = "Appearance",
            referenceRange = "Clear",
            normalValue = "Clear",
            resultOptions = listOf("Clear", "Slightly Turbid", "Turbid", "Hazy"),
            rangeOptions = listOf("Clear")
        ),
        TestRow(
            id = "ur_sg",
            name = "Specific Gravity",
            referenceRange = "1.005 - 1.030",
            normalValue = "1.015",
            rangeOptions = listOf("1.005 - 1.030", "1.003 - 1.030")
        ),
        TestRow(
            id = "ur_ph",
            name = "Reaction (pH)",
            referenceRange = "5.0 - 7.5",
            normalValue = "6.0",
            rangeOptions = listOf("5.0 - 7.5", "4.6 - 8.0")
        ),
        TestRow(id = "ur_sec_chem", name = "Chemical Examination", isSectionHeader = true),
        TestRow(
            id = "ur_alb",
            name = "Albumin (Protein)",
            referenceRange = "Nil",
            normalValue = "Nil",
            resultOptions = listOf("Nil", "Trace", "+", "++", "+++"),
            rangeOptions = listOf("Nil", "Negative")
        ),
        TestRow(
            id = "ur_sug",
            name = "Sugar (Glucose)",
            referenceRange = "Nil",
            normalValue = "Nil",
            resultOptions = listOf("Nil", "Trace", "+", "++", "+++"),
            rangeOptions = listOf("Nil", "Negative")
        ),
        TestRow(
            id = "ur_ket",
            name = "Ketone Bodies",
            referenceRange = "Negative",
            normalValue = "Negative",
            resultOptions = listOf("Negative", "Trace", "Positive"),
            rangeOptions = listOf("Negative", "Nil")
        ),
        TestRow(
            id = "ur_bil",
            name = "Bile Pigments (Bilirubin)",
            referenceRange = "Negative",
            normalValue = "Negative",
            resultOptions = listOf("Negative", "Positive"),
            rangeOptions = listOf("Negative")
        ),
        TestRow(
            id = "ur_nit",
            name = "Nitrite",
            referenceRange = "Negative",
            normalValue = "Negative",
            resultOptions = listOf("Negative", "Positive"),
            rangeOptions = listOf("Negative")
        ),
        TestRow(id = "ur_sec_mic", name = "Microscopic Examination", isSectionHeader = true),
        TestRow(
            id = "ur_pus",
            name = "Pus Cells",
            unit = "/HPF",
            referenceRange = "0 - 5",
            normalValue = "1 - 2",
            unitOptions = listOf("/HPF"),
            rangeOptions = listOf("0 - 5", "0 - 3")
        ),
        TestRow(
            id = "ur_rbc",
            name = "RBCs",
            unit = "/HPF",
            referenceRange = "Nil",
            normalValue = "Nil",
            unitOptions = listOf("/HPF"),
            resultOptions = listOf("Nil", "0 - 1", "2 - 4", "Plenty"),
            rangeOptions = listOf("Nil", "0 - 2")
        ),
        TestRow(
            id = "ur_epi",
            name = "Epithelial Cells",
            unit = "/HPF",
            referenceRange = "0 - 5",
            normalValue = "1 - 2",
            unitOptions = listOf("/HPF"),
            rangeOptions = listOf("0 - 5", "Occasional")
        ),
        TestRow(
            id = "ur_casts",
            name = "Casts & Crystals",
            unit = "/LPF",
            referenceRange = "Nil",
            normalValue = "Nil",
            unitOptions = listOf("/LPF", "/HPF"),
            resultOptions = listOf("Nil", "Calcium Oxalate (+)", "Uric Acid Crystals", "Hyaline Casts"),
            rangeOptions = listOf("Nil", "Absent")
        )
    )

    private fun stoolRoutineRows(): List<TestRow> = listOf(
        TestRow(id = "st_sec_phys", name = "Physical Examination", isSectionHeader = true),
        TestRow(
            id = "st_color",
            name = "Colour",
            referenceRange = "Brown",
            normalValue = "Brown",
            resultOptions = listOf("Brown", "Yellowish", "Greenish", "Dark / Tarry", "Pale"),
            rangeOptions = listOf("Brown", "Yellowish-Brown")
        ),
        TestRow(
            id = "st_cons",
            name = "Consistency",
            referenceRange = "Formed / Soft",
            normalValue = "Formed",
            resultOptions = listOf("Formed", "Soft", "Semi-solid", "Loose", "Watery"),
            rangeOptions = listOf("Formed / Soft")
        ),
        TestRow(
            id = "st_mucus",
            name = "Mucus",
            referenceRange = "Absent",
            normalValue = "Absent",
            resultOptions = listOf("Absent", "Present (+)", "Present (++)"),
            rangeOptions = listOf("Absent", "Nil")
        ),
        TestRow(
            id = "st_blood",
            name = "Visible Blood",
            referenceRange = "Absent",
            normalValue = "Absent",
            resultOptions = listOf("Absent", "Present"),
            rangeOptions = listOf("Absent", "Nil")
        ),
        TestRow(id = "st_sec_chem", name = "Chemical Examination", isSectionHeader = true),
        TestRow(
            id = "st_obt",
            name = "Occult Blood (OBT)",
            referenceRange = "Negative",
            normalValue = "Negative",
            resultOptions = listOf("Negative", "Positive"),
            rangeOptions = listOf("Negative")
        ),
        TestRow(
            id = "st_red",
            name = "Reducing Substance",
            referenceRange = "Negative",
            normalValue = "Negative",
            resultOptions = listOf("Negative", "Trace", "Positive"),
            rangeOptions = listOf("Negative")
        ),
        TestRow(id = "st_sec_mic", name = "Microscopic Examination", isSectionHeader = true),
        TestRow(
            id = "st_pus",
            name = "Pus Cells",
            unit = "/HPF",
            referenceRange = "Nil",
            normalValue = "Nil",
            unitOptions = listOf("/HPF"),
            resultOptions = listOf("Nil", "1 - 2", "5 - 10", "Plenty"),
            rangeOptions = listOf("Nil", "0 - 2")
        ),
        TestRow(
            id = "st_rbc",
            name = "RBCs",
            unit = "/HPF",
            referenceRange = "Nil",
            normalValue = "Nil",
            unitOptions = listOf("/HPF"),
            resultOptions = listOf("Nil", "1 - 2", "Present"),
            rangeOptions = listOf("Nil")
        ),
        TestRow(
            id = "st_ova",
            name = "Ova / Helminths",
            referenceRange = "Not Seen",
            normalValue = "Not Seen",
            resultOptions = listOf("Not Seen", "Ascaris ova seen", "Hookworm ova seen"),
            rangeOptions = listOf("Not Seen", "Absent")
        ),
        TestRow(
            id = "st_cyst",
            name = "Protozoal Cysts / Trophozoites",
            referenceRange = "Not Seen",
            normalValue = "Not Seen",
            resultOptions = listOf("Not Seen", "Giardia cysts seen", "E. histolytica cysts seen"),
            rangeOptions = listOf("Not Seen", "Absent")
        )
    )

    private fun cultureSensitivityRows(): List<TestRow> = listOf(
        TestRow(
            id = "mic_spec",
            name = "Specimen",
            referenceRange = "Urine / Blood / Swab",
            normalValue = "Urine",
            resultOptions = listOf("Urine", "Blood", "Throat Swab", "Pus / Wound Swab", "Sputum"),
            rangeOptions = listOf("Clinical Specimen")
        ),
        TestRow(
            id = "mic_org",
            name = "Organism Isolated",
            referenceRange = "No Growth",
            normalValue = "No Growth after 48 hrs",
            resultOptions = listOf("No Growth after 48 hrs", "Escherichia coli", "Klebsiella pneumoniae", "Staphylococcus aureus", "Pseudomonas aeruginosa"),
            rangeOptions = listOf("No Growth")
        ),
        TestRow(
            id = "mic_colony",
            name = "Colony Count",
            unit = "CFU/mL",
            referenceRange = "< 10^4",
            normalValue = "",
            unitOptions = listOf("CFU/mL"),
            resultOptions = listOf("> 10^5", "10^4 - 10^5", "Insignificant"),
            rangeOptions = listOf("< 10^4", "Significant >= 10^5")
        ),
        TestRow(id = "mic_sec_abx", name = "Antibiotic Sensitivity", isSectionHeader = true),
        TestRow(
            id = "mic_amk",
            name = "Amikacin",
            referenceRange = "S / I / R",
            normalValue = "Sensitive",
            resultOptions = listOf("Sensitive", "Intermediate", "Resistant"),
            rangeOptions = listOf("S / I / R")
        ),
        TestRow(
            id = "mic_amc",
            name = "Amoxicillin-Clavulanate",
            referenceRange = "S / I / R",
            normalValue = "Sensitive",
            resultOptions = listOf("Sensitive", "Intermediate", "Resistant"),
            rangeOptions = listOf("S / I / R")
        ),
        TestRow(
            id = "mic_cef",
            name = "Ceftriaxone",
            referenceRange = "S / I / R",
            normalValue = "Sensitive",
            resultOptions = listOf("Sensitive", "Intermediate", "Resistant"),
            rangeOptions = listOf("S / I / R")
        ),
        TestRow(
            id = "mic_cip",
            name = "Ciprofloxacin",
            referenceRange = "S / I / R",
            normalValue = "Sensitive",
            resultOptions = listOf("Sensitive", "Intermediate", "Resistant"),
            rangeOptions = listOf("S / I / R")
        ),
        TestRow(
            id = "mic_nit",
            name = "Nitrofurantoin",
            referenceRange = "S / I / R",
            normalValue = "Sensitive",
            resultOptions = listOf("Sensitive", "Intermediate", "Resistant"),
            rangeOptions = listOf("S / I / R")
        )
    )
}
