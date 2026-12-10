package com.pci.dewee.ui.login.benifisheryFormSamrifhi

/**
 * Master data for dropdowns / auto-fill.
 * Dropdown values in the form are NAMES (strings); ids are resolved at submit time via idsFor().
 */
interface LookupData {
    /** Districts, enterprise types, categories, education, states. Call once before showing the form. */
    suspend fun preload()
    /** Same pattern as FormViewModel.selectDistrict() – blocks load after district is picked. */
    suspend fun loadBlocks(districtName: String)
    /** Same as FormViewModel.onBlockSelected() – GPs load after block is picked. */
    suspend fun loadGps(districtName: String, blockName: String)

    fun districts(): List<String>
    fun blocks(district: String?): List<String>
    fun gramPanchayats(district: String?, block: String?): List<String>
    fun isAspirational(district: String?): Boolean
    fun enterpriseTypes(): List<String>
    /** Qn 27: category derived from Type of Enterprise (typeCategoryMap logic). */
    fun categoryOf(enterpriseType: String?): String?
    fun educationLevels(): List<String>
    fun defaultStateName(): String

    /** DB ids for submission, keyed by question id: "2" state, "3" district, "5" block, "6" GP, "15" education, "26" type, "27" category. */
    fun idsFor(a: Answers): Map<String, Int>
}