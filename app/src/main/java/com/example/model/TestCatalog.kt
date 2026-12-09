package com.example.model

enum class LipidProfileMode(val label: String, val sectionHeading: String) {
    RANDOM("Random", "Lipid Profile (Random)"),
    FASTING("Fasting", "Lipid Profile (Fasting)")
}

data class SelectableTestEntry(
    val key: String,
    val department: String,
    val sectionName: String,
    val templateRow: TestRow
)

data class QuickPanelChip(
    val preset: ReportPanelPreset,
    val label: String,
    val memberKeys: Set<String>,
    val preferredLipidMode: LipidProfileMode? = null
)

data class DepartmentCatalog(
    val department: String,
    val quickPanels: List<QuickPanelChip>,
    val entries: List<SelectableTestEntry>
)

data class BuiltSelectionResult(
    val header: ReportHeaderConfig,
    val columns: TableColumnConfig,
    val rows: List<TestRow>
)

object TestCatalog {

    private fun normalizeTestName(name: String): String {
        return name.trim().lowercase().replace(Regex("""\s+"""), " ")
    }

    private fun buildCatalogs(): List<DepartmentCatalog> {
        return CbcTemplates.COMMON_DEPARTMENTS.map { dept ->
            val presets = CbcTemplates.presetsForDepartment(dept).filterNot {
                // Thyroid lives cleanly under BIOCHEMISTRY in the interactive catalog to avoid duplicate entries
                dept == "SEROLOGY & IMMUNOLOGY" && it.id == "ser_thyroid"
            }
            val entriesByNormalizedName = LinkedHashMap<String, SelectableTestEntry>()
            val presetRowNames = mutableMapOf<String, Set<String>>()

            presets.forEach { preset ->
                val rows = preset.rowsBuilder()
                val namesInPreset = mutableSetOf<String>()
                var currentSection = preset.testTitle

                rows.forEach { row ->
                    if (row.isSectionHeader) {
                        currentSection = row.name.ifBlank { preset.testTitle }
                    } else {
                        val normName = normalizeTestName(row.name)
                        val includeInQuickChip = !(preset.id == "hem_cbc" && (row.id == "cbc_bt" || row.id == "cbc_ct"))
                        if (includeInQuickChip) {
                            namesInPreset.add(normName)
                        }
                        if (!entriesByNormalizedName.containsKey(normName)) {
                            entriesByNormalizedName[normName] = SelectableTestEntry(
                                key = row.id,
                                department = dept,
                                sectionName = catalogSectionName(dept, preset.id, currentSection, row.id),
                                templateRow = row
                            )
                        }
                    }
                }
                presetRowNames[preset.id] = namesInPreset
            }

            val allEntries = entriesByNormalizedName.values.toList()
            val keyByNormName = allEntries.associate { normalizeTestName(it.templateRow.name) to it.key }

            val quickPanels = presets.map { preset ->
                val memberKeys = presetRowNames[preset.id].orEmpty()
                    .mapNotNull { keyByNormName[it] }
                    .toSet()
                val lipidPref = when (preset.id) {
                    "bio_lipid" -> LipidProfileMode.RANDOM
                    "bio_lipid_fasting" -> LipidProfileMode.FASTING
                    else -> null
                }
                QuickPanelChip(
                    preset = preset,
                    label = shortPanelLabel(preset),
                    memberKeys = memberKeys,
                    preferredLipidMode = lipidPref
                )
            }

            DepartmentCatalog(
                department = dept,
                quickPanels = quickPanels,
                entries = allEntries
            )
        }
    }

    private fun catalogSectionName(
        dept: String,
        presetId: String,
        rawSection: String,
        rowId: String
    ): String {
        if (dept == "BIOCHEMISTRY") {
            return when {
                rowId in setOf("bio_rbs", "bio_2hrs_bs", "glu_fbs", "bio_hba1c") ->
                    "Blood Glucose & HbA1c"
                rowId in setOf("bio_creat", "bio_egfr", "bio_uric", "rft_urea", "rft_bun", "rft_na", "rft_k", "rft_cl") ->
                    "Renal, Uric Acid & Electrolytes"
                rowId in setOf("bio_chol_total", "bio_tg", "bio_hdl", "bio_ldl", "bio_chol_hdl_ratio", "bio_ldl_hdl_ratio") ->
                    "Lipid Profile"
                rowId in setOf("bio_sgot", "bio_sgpt", "bio_alp", "lft_tbil", "lft_dbil", "lft_ibil", "lft_tp", "lft_alb", "lft_glob", "lft_ag") ->
                    "LFT (Liver Function)"
                rowId in setOf("bio_tsh", "tft_t3", "tft_t4", "tft_ft3", "tft_ft4") ->
                    "Thyroid (TSH / T3 / T4)"
                rowId == "bio_ca" -> "Minerals"
                else -> rawSection
            }
        }
        if (dept == "SEROLOGY & IMMUNOLOGY") {
            return when {
                presetId == "ser_blood_group" -> "Blood Grouping"
                presetId == "ser_screening" -> "Serological Screening"
                rowId in setOf("feb_to", "feb_th", "feb_ah", "feb_bh") -> "Widal Test"
                rowId in setOf("feb_ns1", "feb_digm", "feb_digg") -> "Dengue Profile"
                rowId == "feb_mal" -> "Malaria ICT"
                else -> rawSection
            }
        }
        if (dept == "HAEMATOLOGY" && presetId == "hem_blood_group") {
            return "Blood Grouping"
        }
        return rawSection
    }

    private fun shortPanelLabel(preset: ReportPanelPreset): String = when (preset.id) {
        "hem_cbc" -> "Full CBC"
        "hem_btct" -> "BT, CT & Coagulation"
        "hem_blood_group" -> "Blood Grouping"
        "bio_panel" -> "Full Biochemical"
        "bio_lft" -> "LFT"
        "bio_rft" -> "RFT & eGFR"
        "bio_lipid" -> "Lipid (Random)"
        "bio_lipid_fasting" -> "Lipid (Fasting)"
        "bio_glucose" -> "Blood Sugar & HbA1c"
        "bio_thyroid" -> "Thyroid (TFT)"
        "ser_screening" -> "Serology Screening"
        "ser_febrile" -> "Widal & Dengue"
        "ser_blood_group" -> "Blood Grouping"
        "cp_urine" -> "Urine R/E"
        "cp_stool" -> "Stool R/E"
        "mic_cs" -> "Culture & Sensitivity"
        else -> preset.testTitle
    }

    val ALL_DEPARTMENTS: List<DepartmentCatalog> by lazy { buildCatalogs() }

    private val entryByKey: Map<String, SelectableTestEntry> by lazy {
        ALL_DEPARTMENTS.flatMap { it.entries }.associateBy { it.key }
    }

    private val entryKeyByNormalizedName: Map<String, String> by lazy {
        ALL_DEPARTMENTS.flatMap { it.entries }
            .associate { normalizeTestName(it.templateRow.name) to it.key }
    }

    fun normalizeName(name: String): String = normalizeTestName(name)

    fun findKeyByName(name: String): String? {
        return entryKeyByNormalizedName[normalizeTestName(name)]
    }

    fun conflictingKeysFor(incomingKeys: Set<String>): Set<String> {
        val incomingEntries = incomingKeys.mapNotNull { entryByKey[it] }
        if (incomingEntries.isEmpty()) return emptySet()
        val incomingBloodNames = incomingEntries
            .filter { it.department in setOf("HAEMATOLOGY", "BIOCHEMISTRY", "SEROLOGY & IMMUNOLOGY") }
            .map { normalizeTestName(it.templateRow.name) }
            .toSet()
        val incomingSameDeptPairs = incomingEntries
            .map { it.department to normalizeTestName(it.templateRow.name) }
            .toSet()

        return entryByKey.values
            .asSequence()
            .filter { candidate ->
                candidate.key !in incomingKeys && (
                    (candidate.department in setOf("HAEMATOLOGY", "BIOCHEMISTRY", "SEROLOGY & IMMUNOLOGY") &&
                        normalizeTestName(candidate.templateRow.name) in incomingBloodNames) ||
                        (candidate.department to normalizeTestName(candidate.templateRow.name)) in incomingSameDeptPairs
                    )
            }
            .map { it.key }
            .toSet()
    }

    fun inferSelectedKeysFromRows(rows: List<TestRow>): Set<String> {
        return rows.asSequence()
            .filter { !it.isSectionHeader }
            .mapNotNull { row ->
                if (entryByKey.containsKey(row.id)) {
                    row.id
                } else {
                    entryKeyByNormalizedName[normalizeTestName(row.name)]
                }
            }
            .toSet()
    }

    fun buildReportFromSelectedKeys(
        selectedKeys: Set<String>,
        existingRows: List<TestRow>,
        lipidMode: LipidProfileMode = LipidProfileMode.RANDOM
    ): BuiltSelectionResult {
        val customRows = existingRows.filter { row ->
            !row.isSectionHeader &&
                !entryByKey.containsKey(row.id) &&
                !entryKeyByNormalizedName.containsKey(normalizeTestName(row.name))
        }

        if (selectedKeys.isEmpty() && customRows.isEmpty()) {
            val default = CbcTemplates.defaultReport()
            return BuiltSelectionResult(
                header = default.header,
                columns = default.columns,
                rows = emptyList()
            )
        }

        val existingByKey = existingRows
            .filter { !it.isSectionHeader }
            .associateBy { it.id }
        val existingByNormName = existingRows
            .filter { !it.isSectionHeader }
            .associateBy { normalizeTestName(it.name) }

        val selectedDepts = ALL_DEPARTMENTS.filter { catalog ->
            catalog.entries.any { it.key in selectedKeys }
        }

        val bloodDepts = setOf("HAEMATOLOGY", "BIOCHEMISTRY", "SEROLOGY & IMMUNOLOGY")
        val hasBloodTests = selectedDepts.any { it.department in bloodDepts }
        val topBannerTitle = if (hasBloodTests) "BLOOD EXAMINATION REPORT" else ""
        val showTopBanner = hasBloodTests

        val matchedPreset: ReportPanelPreset? = if (selectedDepts.size == 1) {
            val deptCatalog = selectedDepts.first()
            val exact = deptCatalog.quickPanels.firstOrNull { panel ->
                panel.memberKeys == selectedKeys &&
                    (panel.preferredLipidMode == null || panel.preferredLipidMode == lipidMode)
            }?.preset
            exact ?: when (deptCatalog.department) {
                "HAEMATOLOGY" -> {
                    val coagKeys = deptCatalog.quickPanels.firstOrNull { it.preset.id == "hem_btct" }?.memberKeys.orEmpty()
                    val bgKeys = deptCatalog.quickPanels.firstOrNull { it.preset.id == "hem_blood_group" }?.memberKeys.orEmpty()
                    when {
                        selectedKeys.all { it in bgKeys } ->
                            deptCatalog.quickPanels.firstOrNull { it.preset.id == "hem_blood_group" }?.preset
                        selectedKeys.all { it in coagKeys } && selectedKeys.any { it != "cbc_bt" && it != "cbc_ct" } ->
                            deptCatalog.quickPanels.firstOrNull { it.preset.id == "hem_btct" }?.preset
                        else ->
                            deptCatalog.quickPanels.firstOrNull { it.preset.id == "hem_cbc" }?.preset
                    }
                }
                "BIOCHEMISTRY" -> deptCatalog.quickPanels.firstOrNull { it.preset.id == "bio_panel" }?.preset
                "SEROLOGY & IMMUNOLOGY" -> deptCatalog.quickPanels.firstOrNull { it.preset.id == "ser_screening" }?.preset
                else -> CbcTemplates.defaultPresetForDepartment(deptCatalog.department)
            }
        } else null

        val header = if (selectedDepts.size == 1 && matchedPreset != null) {
            ReportHeaderConfig(
                topBannerTitle = topBannerTitle,
                showTopBanner = showTopBanner,
                department = matchedPreset.department,
                testTitle = matchedPreset.testTitle,
                subTitle = matchedPreset.subTitle,
                showSubTitle = false
            )
        } else {
            val deptLabel = if (selectedDepts.size == 1) {
                selectedDepts.first().department
            } else {
                selectedDepts.joinToString(" & ") { shortDeptName(it.department) }
            }
            ReportHeaderConfig(
                topBannerTitle = topBannerTitle,
                showTopBanner = showTopBanner,
                department = deptLabel.ifBlank { "LABORATORY" },
                testTitle = "LABORATORY INVESTIGATION REPORT",
                subTitle = "(Automated & Manually Verified Clinical Laboratory Estimations)",
                showSubTitle = false
            )
        }

        val columns = matchedPreset?.columns ?: TableColumnConfig(resultLabel = "Results")
        val builtRows = mutableListOf<TestRow>()
        val multiDept = selectedDepts.size > 1

        selectedDepts.forEach { catalog ->
            if (multiDept) {
                builtRows.add(
                    TestRow(
                        id = "dept_sec_${catalog.department.lowercase().replace(Regex("""\W+"""), "_")}",
                        name = catalog.department,
                        isSectionHeader = true,
                        isBold = true
                    )
                )
            }
            when (catalog.department) {
                "HAEMATOLOGY" -> appendHaematologySmartRows(
                    catalog, selectedKeys, existingByKey, existingByNormName, builtRows
                )
                "BIOCHEMISTRY" -> appendBiochemistrySmartRows(
                    catalog, selectedKeys, lipidMode, existingByKey, existingByNormName, builtRows
                )
                "SEROLOGY & IMMUNOLOGY" -> appendSerologySmartRows(
                    catalog, selectedKeys, existingByKey, existingByNormName, builtRows
                )
                else -> appendPreservingPresetSections(
                    catalog, selectedKeys, existingByKey, existingByNormName, builtRows
                )
            }
        }

        if (customRows.isNotEmpty()) {
            if (builtRows.isNotEmpty()) {
                builtRows.add(
                    TestRow(
                        id = "custom_sec_added",
                        name = "ADDITIONAL TESTS",
                        isSectionHeader = true,
                        isBold = true
                    )
                )
            }
            builtRows.addAll(customRows)
        }

        val dedupedRows = deduplicateReportRows(builtRows)

        return BuiltSelectionResult(
            header = header,
            columns = columns,
            rows = dedupedRows
        )
    }

    private fun deduplicateReportRows(rows: List<TestRow>): List<TestRow> {
        val seenNames = mutableSetOf<String>()
        val filtered = mutableListOf<TestRow>()
        rows.forEach { row ->
            if (row.isSectionHeader) {
                filtered.add(row)
            } else {
                val norm = normalizeTestName(row.name)
                if (norm.isEmpty() || seenNames.add(norm)) {
                    filtered.add(row)
                }
            }
        }
        // Prune any section header left empty after deduplication
        val pruned = mutableListOf<TestRow>()
        var i = 0
        while (i < filtered.size) {
            val row = filtered[i]
            if (row.isSectionHeader) {
                var hasChild = false
                var j = i + 1
                while (j < filtered.size && !filtered[j].isSectionHeader) {
                    hasChild = true
                    j++
                }
                if (hasChild || row.printWhenBlank) {
                    pruned.add(row)
                }
            } else {
                pruned.add(row)
            }
            i++
        }
        return pruned
    }

    private fun appendHaematologySmartRows(
        catalog: DepartmentCatalog,
        selectedKeys: Set<String>,
        existingByKey: Map<String, TestRow>,
        existingByNormName: Map<String, TestRow>,
        out: MutableList<TestRow>
    ) {
        val diffKeys = setOf("cbc_neut", "cbc_lymph", "cbc_mono", "cbc_eos", "cbc_baso", "cbc_ce")
        val rbcIndexKeys = setOf("cbc_pcv", "cbc_mcv", "cbc_mch", "cbc_mchc", "cbc_rdw", "cbc_rdwsd", "cbc_pdw")
        val pltIndexKeys = setOf("cbc_mpv", "cbc_pct", "cbc_plcr", "cbc_plcc")
        val bgKeys = setOf("bg_abo", "bg_rh")

        val selectedDiffCount = diffKeys.count { it in selectedKeys }
        val hasTotalRbc = "cbc_rbc" in selectedKeys
        val hasTotalPlt = "cbc_plt" in selectedKeys
        val hasNonBgHem = catalog.entries.any { it.key in selectedKeys && it.key !in bgKeys }
        val showBgHeader = hasNonBgHem && bgKeys.any { it in selectedKeys }

        var addedDiffHeader = false
        var addedBgHeader = false
        catalog.entries.filter { it.key in selectedKeys }.forEach { entry ->
            val key = entry.key
            if (key in diffKeys) {
                if (selectedDiffCount >= 2 && !addedDiffHeader) {
                    out.add(
                        TestRow(
                            id = "cbc_sec_dlc",
                            name = "Differential WBC Count (DC)",
                            isSectionHeader = true,
                            isBold = true
                        )
                    )
                    addedDiffHeader = true
                }
                val row = mergeWithExisting(entry.templateRow, existingByKey, existingByNormName)
                out.add(row.copy(indentLevel = if (selectedDiffCount >= 2) 1 else 0))
            } else if (key in bgKeys) {
                if (showBgHeader && !addedBgHeader) {
                    out.add(
                        TestRow(
                            id = "hem_sec_bg",
                            name = "Blood Grouping",
                            isSectionHeader = true,
                            isBold = true
                        )
                    )
                    addedBgHeader = true
                }
                val row = mergeWithExisting(entry.templateRow, existingByKey, existingByNormName)
                out.add(row.copy(indentLevel = if (showBgHeader) 1 else 0))
            } else if (key in rbcIndexKeys) {
                val row = mergeWithExisting(entry.templateRow, existingByKey, existingByNormName)
                out.add(row.copy(indentLevel = if (hasTotalRbc) 1 else 0))
            } else if (key in pltIndexKeys) {
                val row = mergeWithExisting(entry.templateRow, existingByKey, existingByNormName)
                out.add(row.copy(indentLevel = if (hasTotalPlt) 1 else 0))
            } else {
                out.add(mergeWithExisting(entry.templateRow, existingByKey, existingByNormName))
            }
        }
    }

    private fun appendBiochemistrySmartRows(
        catalog: DepartmentCatalog,
        selectedKeys: Set<String>,
        lipidMode: LipidProfileMode,
        existingByKey: Map<String, TestRow>,
        existingByNormName: Map<String, TestRow>,
        out: MutableList<TestRow>
    ) {
        val egfrKeys = setOf("bio_creat", "bio_egfr")
        val elecKeys = setOf("rft_na", "rft_k", "rft_cl")
        val lipidKeys = setOf(
            "bio_chol_total", "bio_tg", "bio_hdl", "bio_ldl",
            "bio_chol_hdl_ratio", "bio_ldl_hdl_ratio"
        )
        val lftKeys = setOf(
            "bio_sgot", "bio_sgpt", "bio_alp",
            "lft_tbil", "lft_dbil", "lft_ibil",
            "lft_tp", "lft_alb", "lft_glob", "lft_ag"
        )
        val thyroidKeys = setOf("bio_tsh", "tft_t3", "tft_t4", "tft_ft3", "tft_ft4")

        val showEgfrGroup = "bio_creat" in selectedKeys && "bio_egfr" in selectedKeys
        val elecCount = elecKeys.count { it in selectedKeys }
        val showElecGroup = elecCount >= 2
        val lipidCount = lipidKeys.count { it in selectedKeys }
        val showLipidGroup = lipidCount >= 3
        val lftCount = lftKeys.count { it in selectedKeys }
        val showLftGroup = lftCount >= 2
        val thyroidCount = thyroidKeys.count { it in selectedKeys }
        val hasTsh = "bio_tsh" in selectedKeys

        var addedEgfrHeader = false
        var addedElecHeader = false
        var addedLipidHeader = false
        var addedLftHeader = false
        var addedThyroidHeader = false

        catalog.entries.filter { it.key in selectedKeys }.forEach { entry ->
            val key = entry.key
            val merged = mergeWithExisting(entry.templateRow, existingByKey, existingByNormName)
            when {
                key in egfrKeys -> {
                    if (showEgfrGroup && !addedEgfrHeader) {
                        out.add(TestRow(id = "bio_sec_egfr", name = "eGFR", isSectionHeader = true))
                        addedEgfrHeader = true
                    }
                    out.add(merged.copy(indentLevel = if (showEgfrGroup) 1 else 0))
                }

                key in elecKeys -> {
                    if (showElecGroup && !addedElecHeader) {
                        out.add(TestRow(id = "rft_sec_elec", name = "Serum Electrolytes", isSectionHeader = true))
                        addedElecHeader = true
                    }
                    out.add(merged.copy(indentLevel = if (showElecGroup) 1 else 0))
                }

                key in lipidKeys -> {
                    if (showLipidGroup && !addedLipidHeader) {
                        out.add(
                            TestRow(
                                id = "bio_sec_lipid",
                                name = lipidMode.sectionHeading,
                                isSectionHeader = true
                            )
                        )
                        addedLipidHeader = true
                    }
                    out.add(merged.copy(indentLevel = if (showLipidGroup) 1 else 0))
                }

                key in lftKeys -> {
                    if (showLftGroup && !addedLftHeader) {
                        out.add(TestRow(id = "bio_sec_lft", name = "LFT", isSectionHeader = true))
                        addedLftHeader = true
                    }
                    out.add(merged.copy(indentLevel = if (showLftGroup) 1 else 0))
                }

                key in thyroidKeys -> {
                    if (thyroidCount >= 2) {
                        if (!addedThyroidHeader) {
                            out.add(
                                TestRow(
                                    id = "bio_sec_tft",
                                    name = "THYROID FUNCTION TEST",
                                    isSectionHeader = true
                                )
                            )
                            addedThyroidHeader = true
                        }
                        out.add(merged.copy(indentLevel = 1))
                    } else if (hasTsh) {
                        if (!addedThyroidHeader) {
                            out.add(
                                TestRow(
                                    id = "bio_sec_tsh",
                                    name = "THYROID STIMULATING HORMONE (TSH)",
                                    isSectionHeader = true
                                )
                            )
                            addedThyroidHeader = true
                        }
                        out.add(merged.copy(indentLevel = 1))
                    } else {
                        out.add(merged.copy(indentLevel = 0))
                    }
                }

                else -> {
                    // RBS, FBS, 2hrs Blood Sugar, HbA1c, Uric Acid, Calcium, Urea, BUN -> no default group heading
                    out.add(merged.copy(indentLevel = 0))
                }
            }
        }
    }

    private fun appendSerologySmartRows(
        catalog: DepartmentCatalog,
        selectedKeys: Set<String>,
        existingByKey: Map<String, TestRow>,
        existingByNormName: Map<String, TestRow>,
        out: MutableList<TestRow>
    ) {
        val widalKeys = setOf("feb_to", "feb_th", "feb_ah", "feb_bh")
        val dengueKeys = setOf("feb_ns1", "feb_digm", "feb_digg")
        val bgKeys = setOf("ser_bg_abo", "ser_bg_rh")

        val showWidalGroup = widalKeys.count { it in selectedKeys } >= 2
        val showDengueGroup = dengueKeys.count { it in selectedKeys } >= 2
        val hasOtherSerology = catalog.entries.any { it.key in selectedKeys && it.key !in bgKeys }
        val showBgGroup = hasOtherSerology && bgKeys.any { it in selectedKeys }

        var addedWidalHeader = false
        var addedDengueHeader = false
        var addedBgHeader = false

        catalog.entries.filter { it.key in selectedKeys }.forEach { entry ->
            val key = entry.key
            val merged = mergeWithExisting(entry.templateRow, existingByKey, existingByNormName)
            when {
                key in widalKeys -> {
                    if (showWidalGroup && !addedWidalHeader) {
                        out.add(TestRow(id = "feb_sec_widal", name = "Widal Test", isSectionHeader = true))
                        addedWidalHeader = true
                    }
                    out.add(merged.copy(indentLevel = if (showWidalGroup) 1 else 0))
                }

                key in dengueKeys -> {
                    if (showDengueGroup && !addedDengueHeader) {
                        out.add(TestRow(id = "feb_sec_dengue", name = "Dengue Profile", isSectionHeader = true))
                        addedDengueHeader = true
                    }
                    out.add(merged.copy(indentLevel = if (showDengueGroup) 1 else 0))
                }

                key in bgKeys -> {
                    if (showBgGroup && !addedBgHeader) {
                        out.add(TestRow(id = "ser_sec_bg", name = "Blood Grouping", isSectionHeader = true, isBold = true))
                        addedBgHeader = true
                    }
                    out.add(merged.copy(indentLevel = if (showBgGroup) 1 else 0))
                }

                else -> out.add(merged.copy(indentLevel = 0))
            }
        }
    }

    private fun appendPreservingPresetSections(
        catalog: DepartmentCatalog,
        selectedKeys: Set<String>,
        existingByKey: Map<String, TestRow>,
        existingByNormName: Map<String, TestRow>,
        out: MutableList<TestRow>
    ) {
        var lastSection: String? = null
        catalog.entries.filter { it.key in selectedKeys }.forEach { entry ->
            val sec = entry.sectionName
            val showSubSection = sec != catalog.quickPanels.firstOrNull()?.preset?.testTitle &&
                sec != catalog.department
            if (showSubSection && sec != lastSection) {
                out.add(
                    TestRow(
                        id = "sec_${catalog.department}_${sec}".lowercase().replace(Regex("""\W+"""), "_"),
                        name = sec,
                        isSectionHeader = true,
                        isBold = true
                    )
                )
            }
            lastSection = sec
            out.add(mergeWithExisting(entry.templateRow, existingByKey, existingByNormName))
        }
    }

    private fun mergeWithExisting(
        template: TestRow,
        existingByKey: Map<String, TestRow>,
        existingByNormName: Map<String, TestRow>
    ): TestRow {
        val prev = existingByKey[template.id] ?: existingByNormName[normalizeTestName(template.name)]
        return if (prev != null) {
            template.copy(
                result = prev.result,
                unit = prev.unit.ifBlank { template.unit },
                referenceRange = prev.referenceRange.ifBlank { template.referenceRange },
                flag = prev.flag,
                printWhenBlank = prev.printWhenBlank
            )
        } else {
            template
        }
    }

    private fun shortDeptName(dept: String): String = when {
        dept.contains("HAEMATOLOGY", ignoreCase = true) -> "HAEMATOLOGY"
        dept.contains("BIOCHEM", ignoreCase = true) -> "BIOCHEMISTRY"
        dept.contains("SEROLOGY", ignoreCase = true) -> "SEROLOGY"
        dept.contains("URINE", ignoreCase = true) -> "URINE"
        dept.contains("STOOL", ignoreCase = true) -> "STOOL"
        dept.contains("MICROBIOLOGY", ignoreCase = true) -> "MICROBIOLOGY"
        else -> dept
    }
}
