package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import com.pci.dewee.ui.data.repositry.Repository
import kotlin.collections.get

/**
 * LookupData backed by your existing Room Repository – same calls the old FormViewModel used.
 * Entity fields (DistrictId_pk, BlockName, GPName, BusinessType_Id, EnterpriseCategoryId ...) are copied from it.
 */
class RepositoryLookupData(private val repository: Repository) : LookupData {

    private var districtList: List<Pair<Int, String>> = emptyList()
    private var typeList: List<Pair<Int, String>> = emptyList()
    private var typeToCategoryId: Map<Int, Int> = emptyMap()      // BusinessType_Id -> EnterpriseCategoryId
    private var categoryList: List<Pair<Int, String>> = emptyList()
    private var educationList: List<Pair<Int, String>> = emptyList()
    private var stateList: List<Pair<Int, String>> = emptyList()
    private var stateName = "Bihar"

    private val blocksByDistrict = mutableMapOf<String, List<Pair<Int, String>>>()
    private val gpsByBlock = mutableMapOf<String, List<Pair<Int, String>>>()

    /** TODO: fill from district table if it has an "aspirational" flag. */
    private var aspirationalDistricts: Set<String> = emptySet()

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

    override fun isAspirational(district: String?) = district != null && district in aspirationalDistricts
    override fun enterpriseTypes() = typeList.map { it.second }
    override fun educationLevels() = educationList.map { it.second }
    override fun defaultStateName() = stateName

    override fun categoryOf(enterpriseType: String?): String? {
        val typeId = typeList.firstOrNull { it.second == enterpriseType }?.first ?: return null
        val categoryId = typeToCategoryId[typeId] ?: return null
        return categoryList.firstOrNull { it.first == categoryId }?.second
    }

    override fun idsFor(a: Answers): Map<String, Int> {
        val out = mutableMapOf<String, Int>()
        stateList.firstOrNull { it.second == a["2"] }?.let { out["2"] = it.first }
        districtList.firstOrNull { it.second == a["3"] }?.let { out["3"] = it.first }
        blocksByDistrict[a["3"]]?.firstOrNull { it.second == a["5"] }?.let { out["5"] = it.first }
        gpsByBlock["${a["3"]}|${a["5"]}"]?.firstOrNull { it.second == a["6"] }?.let { out["6"] = it.first }
        educationList.firstOrNull { it.second == a["15"] }?.let { out["15"] = it.first }
        typeList.firstOrNull { it.second == a["26"] }?.let { out["26"] = it.first }
        categoryList.firstOrNull { it.second == a["27"] }?.let { out["27"] = it.first }
        return out
    }
}