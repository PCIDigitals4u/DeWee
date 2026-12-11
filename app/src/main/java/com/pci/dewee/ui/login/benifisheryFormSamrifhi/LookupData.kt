package com.pci.dewee.ui.login.benifisheryFormSamrifhi

/**
 * NOTE: I did not receive your original LookupData.kt. The members below are rebuilt from the
 * `override`s in RepositoryLookupData. If your file has extra members, keep them and only ADD
 * the 4 "master" functions at the bottom.
 */
interface LookupData {
    suspend fun preload()
    suspend fun loadBlocks(districtName: String)
    suspend fun loadGps(districtName: String, blockName: String)

    fun districts(): List<String>
    fun blocks(district: String?): List<String>
    fun gramPanchayats(district: String?, block: String?): List<String>
    fun isAspirational(district: String?): Boolean
    fun enterpriseTypes(): List<String>
    fun educationLevels(): List<String>
    fun defaultStateName(): String
    fun categoryOf(enterpriseType: String?): String?
    fun educationLabelById(id: Int): String?
    fun enterpriseTypeLabelById(id: Int): String?
    fun labelForId(qn: String, id: Int): String?
    fun labelsForIds(qn: String, ids: List<Int>): List<String>

    /** Single-select ids (state, district, block, GP, education, type, category + master questions). */
    fun idsFor(a: Answers): Map<String, Int>

    // ───────────── NEW: dynamic masters ─────────────

    /** Load every master used by the questions (+ aspirational districts). Call once after preload(). */
    suspend fun preloadMasters(questionMasters: Map<String, String>)

    /** Option labels of a master table. Empty if the master is not downloaded. */
    fun masterOptions(masterKey: String): List<String>

    /** Id of the selected label (single-select). */
    fun masterIdOf(masterKey: String, label: String?): Int?

    /** Ids of the selected labels (multi-select). */
    fun masterIdsOf(masterKey: String, labels: List<String>): List<Int>

    /** qid -> ids for all MULTI master questions in [a]. Use this when building the payload. */
    fun multiIdsFor(a: Answers): Map<String, List<Int>>

}