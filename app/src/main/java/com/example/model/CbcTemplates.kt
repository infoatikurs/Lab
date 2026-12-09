package com.example.model

data class ReportPanelPreset(
    val id: String,
    val department: String,
    val testTitle: String,
    val subTitle: String,
    val columns: TableColumnConfig = TableColumnConfig(),
    val rowsBuilder: () -> List<TestRow>
)

object CbcTemplates {

    val COMMON_UNITS = listOf(
        "g/dL",
        "g/L",
        "10^6/µL",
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
        "pg",
        "mm/1st hr",
        "mg/dL",
        "U/L",
        "IU/L",
        "IU/mL",
        "mg/L",
        "µIU/mL",
        "pg/mL",
        "ng/dL",
        "mmol/L",
        "mEq/L",
        "sec",
        "CFU/mL"
    )

    val SEX_OPTIONS = listOf("Male", "Female", "Child", "Other")

    val PANEL_PRESETS: List<ReportPanelPreset> = listOf(
        // ---------------- HAEMATOLOGY ----------------
        ReportPanelPreset(
            id = "hem_cbc",
            department = "HAEMATOLOGY",
            testTitle = "COMPLETE BLOOD COUNT (CBC)",
            subTitle = "Automated 5-Part Hematology Analyzer (EDTA Whole Blood)",
            rowsBuilder = { defaultCbcRows() }
        ),
        ReportPanelPreset(
            id = "hem_coag",
            department = "HAEMATOLOGY",
            testTitle = "COAGULATION PROFILE (PT / APTT / INR)",
            subTitle = "Automated Coagulometer (Citrated Plasma)",
            rowsBuilder = { coagulationRows() }
        ),

        // ---------------- BIOCHEMISTRY ----------------
        ReportPanelPreset(
            id = "bio_lft",
            department = "BIOCHEMISTRY",
            testTitle = "LIVER FUNCTION TEST (LFT)",
            subTitle = "Automated Clinical Chemistry Analyzer (Serum)",
            rowsBuilder = { lftRows() }
        ),
        ReportPanelPreset(
            id = "bio_rft",
            department = "BIOCHEMISTRY",
            testTitle = "RENAL FUNCTION TEST (RFT)",
            subTitle = "Automated Clinical Chemistry Analyzer (Serum)",
            rowsBuilder = { rftRows() }
        ),
        ReportPanelPreset(
            id = "bio_lipid",
            department = "BIOCHEMISTRY",
            testTitle = "LIPID PROFILE",
            subTitle = "Fasting Serum Enzymatic Colorimetric Method",
            rowsBuilder = { lipidRows() }
        ),
        ReportPanelPreset(
            id = "bio_glucose",
            department = "BIOCHEMISTRY",
            testTitle = "BLOOD GLUCOSE & HbA1c",
            subTitle = "GOD-POD / HPLC Method (Plasma & EDTA Whole Blood)",
            rowsBuilder = { glucoseRows() }
        ),

        // ---------------- SEROLOGY & IMMUNOLOGY ----------------
        ReportPanelPreset(
            id = "ser_screening",
            department = "SEROLOGY & IMMUNOLOGY",
            testTitle = "SEROLOGICAL SCREENING PANEL",
            subTitle = "Immunochromatography / Latex / ELISA (Serum)",
            rowsBuilder = { serologyScreeningRows() }
        ),
        ReportPanelPreset(
            id = "ser_febrile",
            department = "SEROLOGY & IMMUNOLOGY",
            testTitle = "FEBRILE & DENGUE / MALARIA PANEL",
            subTitle = "Serological Agglutination & Rapid ICT (Serum)",
            rowsBuilder = { febrileRows() }
        ),
        ReportPanelPreset(
            id = "ser_thyroid",
            department = "SEROLOGY & IMMUNOLOGY",
            testTitle = "THYROID FUNCTION TEST (TFT)",
            subTitle = "Chemiluminescence Immunoassay — CLIA (Serum)",
            rowsBuilder = { thyroidRows() }
        ),

        // ---------------- CLINICAL PATHOLOGY (URINE) ----------------
        ReportPanelPreset(
            id = "cp_urine",
            department = "CLINICAL PATHOLOGY (URINE)",
            testTitle = "ROUTINE URINE EXAMINATION (R/E)",
            subTitle = "Physical, Chemical & Microscopic Examination (Fresh Urine)",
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
            department = "HAEMATOLOGY",
            testTitle = "COMPLETE BLOOD COUNT (CBC)",
            subTitle = "Automated 5-Part Hematology Analyzer (EDTA Whole Blood)",
            showSubTitle = true
        ),
        columns = TableColumnConfig(),
        rows = defaultCbcRows(),
        useGlobalMargins = true,
        customMargins = PageMargins()
    )

    fun defaultCbcRows(): List<TestRow> = listOf(
        TestRow(
            id = "cbc_hb",
            name = "Hemoglobin (Hb)",
            unit = "g/dL",
            referenceRange = "M: 13.5 - 17.5 | F: 12.0 - 15.5",
            normalValue = "14.2",
            unitOptions = listOf("g/dL", "g/L", "mmol/L"),
            rangeOptions = listOf("M: 13.5 - 17.5 | F: 12.0 - 15.5", "13.5 - 17.5", "12.0 - 15.5")
        ),
        TestRow(
            id = "cbc_rbc",
            name = "Total RBC Count",
            unit = "10^6/µL",
            referenceRange = "M: 4.5 - 5.9 | F: 4.1 - 5.1",
            normalValue = "4.85",
            unitOptions = listOf("10^6/µL", "million/cumm", "10^12/L"),
            rangeOptions = listOf("M: 4.5 - 5.9 | F: 4.1 - 5.1", "4.5 - 5.9", "4.1 - 5.1")
        ),
        TestRow(
            id = "cbc_pcv",
            name = "Hematocrit (PCV)",
            unit = "%",
            referenceRange = "M: 40.0 - 52.0 | F: 36.0 - 48.0",
            normalValue = "43.0",
            unitOptions = listOf("%", "L/L"),
            rangeOptions = listOf("M: 40.0 - 52.0 | F: 36.0 - 48.0", "40.0 - 52.0", "36.0 - 48.0")
        ),
        TestRow(
            id = "cbc_mcv",
            name = "MCV",
            unit = "fL",
            referenceRange = "80.0 - 100.0",
            normalValue = "88.5",
            unitOptions = listOf("fL"),
            rangeOptions = listOf("80.0 - 100.0", "82.0 - 98.0")
        ),
        TestRow(
            id = "cbc_mch",
            name = "MCH",
            unit = "pg",
            referenceRange = "27.0 - 33.0",
            normalValue = "29.3",
            unitOptions = listOf("pg", "fmol"),
            rangeOptions = listOf("27.0 - 33.0", "27.0 - 32.0")
        ),
        TestRow(
            id = "cbc_mchc",
            name = "MCHC",
            unit = "g/dL",
            referenceRange = "32.0 - 36.0",
            normalValue = "33.1",
            unitOptions = listOf("g/dL", "%", "g/L"),
            rangeOptions = listOf("32.0 - 36.0", "31.5 - 35.5")
        ),
        TestRow(
            id = "cbc_rdw",
            name = "RDW-CV",
            unit = "%",
            referenceRange = "11.5 - 14.5",
            normalValue = "13.0",
            unitOptions = listOf("%"),
            rangeOptions = listOf("11.5 - 14.5", "11.0 - 15.0")
        ),
        TestRow(
            id = "cbc_wbc",
            name = "Total WBC Count",
            unit = "10^3/µL",
            referenceRange = "4.0 - 11.0",
            normalValue = "7.4",
            unitOptions = listOf("10^3/µL", "/cumm", "10^9/L"),
            rangeOptions = listOf("4.0 - 11.0", "4,000 - 11,000")
        ),
        TestRow(
            id = "cbc_sec_dlc",
            name = "Differential Leucocyte Count",
            isSectionHeader = true
        ),
        TestRow(
            id = "cbc_neut",
            name = "Neutrophils",
            unit = "%",
            referenceRange = "40 - 70",
            normalValue = "58",
            unitOptions = listOf("%", "10^3/µL", "/cumm"),
            rangeOptions = listOf("40 - 70", "40 - 75", "2.0 - 7.0")
        ),
        TestRow(
            id = "cbc_lymph",
            name = "Lymphocytes",
            unit = "%",
            referenceRange = "20 - 45",
            normalValue = "32",
            unitOptions = listOf("%", "10^3/µL", "/cumm"),
            rangeOptions = listOf("20 - 45", "20 - 40", "1.0 - 3.0")
        ),
        TestRow(
            id = "cbc_mono",
            name = "Monocytes",
            unit = "%",
            referenceRange = "2 - 10",
            normalValue = "6",
            unitOptions = listOf("%", "10^3/µL", "/cumm"),
            rangeOptions = listOf("2 - 10", "2 - 8", "0.2 - 1.0")
        ),
        TestRow(
            id = "cbc_eos",
            name = "Eosinophils",
            unit = "%",
            referenceRange = "1 - 6",
            normalValue = "3",
            unitOptions = listOf("%", "10^3/µL", "/cumm"),
            rangeOptions = listOf("1 - 6", "0 - 6", "0.02 - 0.5")
        ),
        TestRow(
            id = "cbc_baso",
            name = "Basophils",
            unit = "%",
            referenceRange = "0 - 1",
            normalValue = "1",
            unitOptions = listOf("%", "10^3/µL", "/cumm"),
            rangeOptions = listOf("0 - 1", "0 - 2", "0.0 - 0.1")
        ),
        TestRow(
            id = "cbc_sec_plt",
            name = "Platelets & ESR",
            isSectionHeader = true
        ),
        TestRow(
            id = "cbc_plt",
            name = "Platelet Count",
            unit = "10^3/µL",
            referenceRange = "150 - 450",
            normalValue = "265",
            unitOptions = listOf("10^3/µL", "lac/cumm", "/cumm", "10^9/L"),
            rangeOptions = listOf("150 - 450", "1.5 - 4.5", "150,000 - 450,000")
        ),
        TestRow(
            id = "cbc_mpv",
            name = "MPV",
            unit = "fL",
            referenceRange = "7.4 - 10.4",
            normalValue = "9.2",
            unitOptions = listOf("fL"),
            rangeOptions = listOf("7.4 - 10.4", "6.5 - 12.0")
        ),
        TestRow(
            id = "cbc_esr",
            name = "ESR (Westergren)",
            unit = "mm/1st hr",
            referenceRange = "M: 0 - 15 | F: 0 - 20",
            normalValue = "10",
            unitOptions = listOf("mm/1st hr"),
            rangeOptions = listOf("M: 0 - 15 | F: 0 - 20", "0 - 15", "0 - 20")
        )
    )

    private fun coagulationRows(): List<TestRow> = listOf(
        TestRow(
            id = "coag_bt",
            name = "Bleeding Time (BT)",
            unit = "min",
            referenceRange = "2.0 - 7.0",
            normalValue = "3.5",
            unitOptions = listOf("min", "sec"),
            rangeOptions = listOf("2.0 - 7.0", "1.0 - 5.0")
        ),
        TestRow(
            id = "coag_ct",
            name = "Clotting Time (CT)",
            unit = "min",
            referenceRange = "4.0 - 10.0",
            normalValue = "6.0",
            unitOptions = listOf("min", "sec"),
            rangeOptions = listOf("4.0 - 10.0", "3.0 - 8.0")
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

    private fun lftRows(): List<TestRow> = listOf(
        TestRow(
            id = "lft_tbil",
            name = "Serum Bilirubin (Total)",
            unit = "mg/dL",
            referenceRange = "0.2 - 1.2",
            normalValue = "0.8",
            unitOptions = listOf("mg/dL", "µmol/L"),
            rangeOptions = listOf("0.2 - 1.2", "0.3 - 1.0")
        ),
        TestRow(
            id = "lft_dbil",
            name = "Serum Bilirubin (Direct)",
            unit = "mg/dL",
            referenceRange = "0.0 - 0.3",
            normalValue = "0.2",
            unitOptions = listOf("mg/dL", "µmol/L"),
            rangeOptions = listOf("0.0 - 0.3", "< 0.3")
        ),
        TestRow(
            id = "lft_ibil",
            name = "Serum Bilirubin (Indirect)",
            unit = "mg/dL",
            referenceRange = "0.1 - 0.9",
            normalValue = "0.6",
            unitOptions = listOf("mg/dL", "µmol/L"),
            rangeOptions = listOf("0.1 - 0.9", "0.2 - 0.8")
        ),
        TestRow(
            id = "lft_sgpt",
            name = "SGPT (ALT)",
            unit = "U/L",
            referenceRange = "M: 10 - 40 | F: 7 - 35",
            normalValue = "26",
            unitOptions = listOf("U/L", "IU/L"),
            rangeOptions = listOf("M: 10 - 40 | F: 7 - 35", "< 40", "10 - 45")
        ),
        TestRow(
            id = "lft_sgot",
            name = "SGOT (AST)",
            unit = "U/L",
            referenceRange = "M: 10 - 40 | F: 9 - 32",
            normalValue = "24",
            unitOptions = listOf("U/L", "IU/L"),
            rangeOptions = listOf("M: 10 - 40 | F: 9 - 32", "< 40", "10 - 38")
        ),
        TestRow(
            id = "lft_alp",
            name = "Alkaline Phosphatase (ALP)",
            unit = "U/L",
            referenceRange = "40 - 130",
            normalValue = "84",
            unitOptions = listOf("U/L", "IU/L"),
            rangeOptions = listOf("40 - 130", "30 - 120")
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
            unit = "mg/dL",
            referenceRange = "15 - 45",
            normalValue = "26",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("15 - 45", "10 - 50")
        ),
        TestRow(
            id = "rft_bun",
            name = "Blood Urea Nitrogen (BUN)",
            unit = "mg/dL",
            referenceRange = "7 - 20",
            normalValue = "12",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("7 - 20", "6 - 20")
        ),
        TestRow(
            id = "rft_creat",
            name = "Serum Creatinine",
            unit = "mg/dL",
            referenceRange = "M: 0.7 - 1.3 | F: 0.6 - 1.1",
            normalValue = "0.9",
            unitOptions = listOf("mg/dL", "µmol/L"),
            rangeOptions = listOf("M: 0.7 - 1.3 | F: 0.6 - 1.1", "0.6 - 1.2")
        ),
        TestRow(
            id = "rft_uric",
            name = "Serum Uric Acid",
            unit = "mg/dL",
            referenceRange = "M: 3.5 - 7.2 | F: 2.6 - 6.0",
            normalValue = "5.1",
            unitOptions = listOf("mg/dL", "µmol/L"),
            rangeOptions = listOf("M: 3.5 - 7.2 | F: 2.6 - 6.0")
        ),
        TestRow(
            id = "rft_sec_elec",
            name = "Serum Electrolytes",
            isSectionHeader = true
        ),
        TestRow(
            id = "rft_na",
            name = "Sodium (Na+)",
            unit = "mmol/L",
            referenceRange = "135 - 145",
            normalValue = "140",
            unitOptions = listOf("mmol/L", "mEq/L"),
            rangeOptions = listOf("135 - 145", "136 - 146")
        ),
        TestRow(
            id = "rft_k",
            name = "Potassium (K+)",
            unit = "mmol/L",
            referenceRange = "3.5 - 5.1",
            normalValue = "4.2",
            unitOptions = listOf("mmol/L", "mEq/L"),
            rangeOptions = listOf("3.5 - 5.1", "3.5 - 5.0")
        ),
        TestRow(
            id = "rft_cl",
            name = "Chloride (Cl-)",
            unit = "mmol/L",
            referenceRange = "98 - 107",
            normalValue = "102",
            unitOptions = listOf("mmol/L", "mEq/L"),
            rangeOptions = listOf("98 - 107", "96 - 106")
        )
    )

    private fun lipidRows(): List<TestRow> = listOf(
        TestRow(
            id = "lip_tc",
            name = "Total Cholesterol",
            unit = "mg/dL",
            referenceRange = "< 200",
            normalValue = "172",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("< 200", "130 - 200")
        ),
        TestRow(
            id = "lip_tg",
            name = "Triglycerides",
            unit = "mg/dL",
            referenceRange = "< 150",
            normalValue = "118",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("< 150", "40 - 150")
        ),
        TestRow(
            id = "lip_hdl",
            name = "HDL Cholesterol",
            unit = "mg/dL",
            referenceRange = "> 40",
            normalValue = "48",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("> 40", "40 - 60")
        ),
        TestRow(
            id = "lip_ldl",
            name = "LDL Cholesterol",
            unit = "mg/dL",
            referenceRange = "< 100",
            normalValue = "94",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("< 100", "< 130")
        ),
        TestRow(
            id = "lip_vldl",
            name = "VLDL Cholesterol",
            unit = "mg/dL",
            referenceRange = "10 - 30",
            normalValue = "24",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("10 - 30", "< 30")
        ),
        TestRow(
            id = "lip_ratio",
            name = "Total Cholesterol / HDL Ratio",
            unit = "",
            referenceRange = "< 4.5",
            normalValue = "3.6",
            rangeOptions = listOf("< 4.5", "< 5.0")
        )
    )

    private fun glucoseRows(): List<TestRow> = listOf(
        TestRow(
            id = "glu_fbs",
            name = "Fasting Blood Glucose (FBS)",
            unit = "mg/dL",
            referenceRange = "70 - 99",
            normalValue = "88",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("70 - 99", "3.9 - 5.5")
        ),
        TestRow(
            id = "glu_rbs",
            name = "Random Blood Glucose (RBS)",
            unit = "mg/dL",
            referenceRange = "70 - 140",
            normalValue = "112",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("70 - 140", "< 140")
        ),
        TestRow(
            id = "glu_ppbs",
            name = "2-Hr Post Prandial Glucose (PPBS)",
            unit = "mg/dL",
            referenceRange = "< 140",
            normalValue = "122",
            unitOptions = listOf("mg/dL", "mmol/L"),
            rangeOptions = listOf("< 140", "< 7.8")
        ),
        TestRow(
            id = "glu_hba1c",
            name = "HbA1c (Glycated Hemoglobin)",
            unit = "%",
            referenceRange = "4.0 - 5.6",
            normalValue = "5.2",
            unitOptions = listOf("%", "mmol/mol"),
            rangeOptions = listOf("4.0 - 5.6", "Normal: < 5.7 | Prediabetes: 5.7 - 6.4")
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

    private fun thyroidRows(): List<TestRow> = listOf(
        TestRow(
            id = "tft_tsh",
            name = "TSH (Thyroid Stimulating Hormone)",
            unit = "µIU/mL",
            referenceRange = "0.35 - 4.94",
            normalValue = "2.15",
            unitOptions = listOf("µIU/mL", "mIU/L"),
            rangeOptions = listOf("0.35 - 4.94", "0.4 - 4.5")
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
