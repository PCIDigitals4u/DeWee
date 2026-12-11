package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import com.pci.dewee.ui.data.db.AppDao
import com.pci.dewee.ui.data.repositry.Repository

class RepositoryLookupData(
    private val repository: Repository,
    private val smdDao: AppDao? = null,          // login masters (mstSMD*)
) : LookupData {

    private var districtList: List<Pair<Int, String>> = emptyList()
    private var typeList: List<Pair<Int, String>> = emptyList()
    private var typeToCategoryId: Map<Int, Int> = emptyMap()      // BusinessType_Id -> EnterpriseCategoryId
    private var categoryList: List<Pair<Int, String>> = emptyList()
    private var educationList: List<Pair<Int, String>> = emptyList()
    private var stateList: List<Pair<Int, String>> = emptyList()
    private var stateName = "Bihar"

    private val blocksByDistrict = mutableMapOf<String, List<Pair<Int, String>>>()
    private val gpsByBlock = mutableMapOf<String, List<Pair<Int, String>>>()

    /** UPPERCASE names from mstSMDAspirationalDistrict (its ids are NOT district ids, so match by name). */
    private var aspirationalDistricts: Set<String> = emptySet()

    /** masterKey -> (id, label) in DB order */
    private val masters = mutableMapOf<String, List<Pair<Int, String>>>()
    private var qMasterKeys: Map<String, String> = emptyMap()

    override suspend fun preload() {
        val types = repository.getAllTypeOfEnterPrise()
        typeList = types.map { it.BusinessType_Id to it.BusinessTypeInEng }
        typeToCategoryId = types.associate { it.BusinessType_Id to it.EnterpriseCategoryId }

        categoryList = repository.getAllEnterpriseCategory().mapNotNull { c ->
            val id = c.EnterpriseCategoryId ?: return@mapNotNull null
            val name = c.EnterpriseCategoryEng ?: return@mapNotNull null
            id to name
        }
        educationList = repository.getEducationList().mapNotNull { e ->
            val id = e.EducationalAttainmentId ?: return@mapNotNull null
            val name = e.EducationalAttainmentEng ?: return@mapNotNull null
            id to name.toString()
        }
        districtList = repository.getDistrictsByState().map { it.DistrictId_pk to it.DistrictName }

        stateList = repository.getAllStates().map { it.StateId_pk to it.StateName }
        stateName = (stateList.firstOrNull { it.second.equals("Bihar", ignoreCase = true) }
            ?: stateList.firstOrNull())?.second ?: "Bihar"
    }

    // ───────────── dynamic masters ─────────────

    override suspend fun preloadMasters(questionMasters: Map<String, String>) {
        qMasterKeys = questionMasters
        val dao = smdDao ?: return

        val keys = questionMasters.values.toSet() + LeadMasters.ASPIRATIONAL_KEY
        keys.filterNot { it in masters }.forEach { key ->
            masters[key] = runCatching { dao.options(key) }
                .onFailure { android.util.Log.e("Masters", "load failed: $key", it) }
                .getOrNull()
                .orEmpty()
                .map { it.optionId to it.optionName }          // <-- FIELD (optionId, optionName)
        }

        aspirationalDistricts = masters[LeadMasters.ASPIRATIONAL_KEY]
            ?.map { it.second.trim().uppercase() }?.toSet() ?: emptySet()
    }

    override fun masterOptions(masterKey: String): List<String> =
        masters[masterKey]?.map { it.second } ?: emptyList()

    override fun masterIdOf(masterKey: String, label: String?): Int? =
        label?.let { l -> masters[masterKey]?.firstOrNull { it.second == l }?.first }

    override fun masterIdsOf(masterKey: String, labels: List<String>): List<Int> =
        labels.mapNotNull { masterIdOf(masterKey, it) }

    override fun multiIdsFor(a: Answers): Map<String, List<Int>> {
        val out = mutableMapOf<String, List<Int>>()
        qMasterKeys.forEach { (qid, key) ->
            if (qid !in LeadMasters.MULTI_QIDS) return@forEach
            val raw = a[qid]?.takeIf { it.isNotBlank() } ?: return@forEach
            val labels = raw.split(MULTI_SEP).filter { it.isNotBlank() }
            val ids = masterIdsOf(key, labels)
            if (ids.isNotEmpty()) out[qid] = ids
        }
        return out
    }

    // ───────────── location / enterprise lookups ─────────────

    override suspend fun loadBlocks(districtName: String) {
        val districtId = districtList.firstOrNull { it.second == districtName }?.first ?: return
        if (districtName in blocksByDistrict) return
        blocksByDistrict[districtName] = repository.getBlocksByDistrict(districtId).map { it.BlockId_pk to it.BlockName }
    }

    override suspend fun loadGps(districtName: String, blockName: String) {
        val blockId = blocksByDistrict[districtName]?.firstOrNull { it.second == blockName }?.first ?: return
        val key = "$districtName|$blockName"
        if (key in gpsByBlock) return
        gpsByBlock[key] = repository.getGPsByBlock(blockId).map { it.GPId_pk to it.GPName }
    }

    override fun districts() = districtList.map { it.second }
    override fun blocks(district: String?) = blocksByDistrict[district]?.map { it.second } ?: emptyList()
    override fun gramPanchayats(district: String?, block: String?) =
        gpsByBlock["$district|$block"]?.map { it.second } ?: emptyList()

    override fun isAspirational(district: String?) =
        district != null && district.trim().uppercase() in aspirationalDistricts

    override fun enterpriseTypes() = typeList.map { it.second }
    override fun educationLevels() = educationList.map { it.second }
    override fun defaultStateName() = stateName

    override fun categoryOf(enterpriseType: String?): String? {
        val typeId = typeList.firstOrNull { it.second == enterpriseType }?.first ?: return null
        val categoryId = typeToCategoryId[typeId] ?: return null
        return categoryList.firstOrNull { it.first == categoryId }?.second
    }

    // ───────────── id -> label (edit mode: Room me id hoti hai) ─────────────

    override fun educationLabelById(id: Int): String? =
        educationList.firstOrNull { it.first == id }?.second

    override fun enterpriseTypeLabelById(id: Int): String? =
        typeList.firstOrNull { it.first == id }?.second

    /** Qn -> id se label. Education, enterprise type, category aur saare master dropdown. */
    override fun labelForId(qn: String, id: Int): String? = when (qn) {
        "15" -> educationLabelById(id)
        "26" -> enterpriseTypeLabelById(id)
        "27" -> categoryList.firstOrNull { it.first == id }?.second
        else -> qMasterKeys[qn]?.let { key -> masters[key]?.firstOrNull { it.first == id }?.second }
    }

    override fun labelsForIds(qn: String, ids: List<Int>): List<String> =
        ids.mapNotNull { labelForId(qn, it) }

    // ───────────── label -> id ─────────────

    override fun idsFor(a: Answers): Map<String, Int> {
        val out = mutableMapOf<String, Int>()
        stateList.firstOrNull { it.second == a["2"] }?.let { out["2"] = it.first }
        districtList.firstOrNull { it.second == a["3"] }?.let { out["3"] = it.first }
        blocksByDistrict[a["3"]]?.firstOrNull { it.second == a["5"] }?.let { out["5"] = it.first }
        gpsByBlock["${a["3"]}|${a["5"]}"]?.firstOrNull { it.second == a["6"] }?.let { out["6"] = it.first }
        educationList.firstOrNull { it.second == a["15"] }?.let { out["15"] = it.first }
        typeList.firstOrNull { it.second == a["26"] }?.let { out["26"] = it.first }
        categoryList.firstOrNull { it.second == a["27"] }?.let { out["27"] = it.first }

        // single-select master questions (multi-select ones -> multiIdsFor)
        qMasterKeys.forEach { (qid, key) ->
            if (qid in LeadMasters.MULTI_QIDS || qid in out) return@forEach
            masterIdOf(key, a[qid])?.let { out[qid] = it }
        }
        return out
    }
}