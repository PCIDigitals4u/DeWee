package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import java.util.Locale

/**
 * Login API -> Room (SmdOptionEntity, AppDao.options(key)) -> form.
 *
 * rowsOf(masterKey) = us master ke rows (id, label), sortOrder ke order me.
 * RepositoryLookupData me aise banao (field naam SmdOptionEntity ke hisaab se milao):
 *
 *   private val smd = SmdMasterCache { key ->
 *       smdDao?.options(key).orEmpty().map { it.optionId to it.optionName }
 *   }
 */
class SmdMasterCache(private val rowsOf: suspend (String) -> List<Pair<Int, String>>) {

    @Volatile
    private var byMaster: Map<String, List<Pair<Int, String>>> = emptyMap()

    private fun norm(s: String) = s.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")

    /** BY_QID ke saare master keys ek baar Room se memory me. preloadMasters me call karo. */
    suspend fun load(keys: Collection<String> = LeadMasters.BY_QID.values.toSet()) {
        byMaster = keys.distinct().associateWith { rowsOf(it) }.filterValues { it.isNotEmpty() }
    }

    fun options(masterKey: String): List<String> = byMaster[masterKey].orEmpty().map { it.second }

    /** Edit par: saved id -> label */
    fun labelForId(masterKey: String, id: Int): String? =
        byMaster[masterKey]?.firstOrNull { it.first == id }?.second

    fun idOf(masterKey: String, label: String): Int? {
        val n = norm(label)
        return byMaster[masterKey]?.firstOrNull { norm(it.second) == n }?.first
    }

    /** Single-select Qn -> master id */
    fun singleIds(a: Answers): Map<String, Int> =
        LeadMasters.BY_QID.mapNotNull { (qid, mk) ->
            if (qid in LeadMasters.MULTI_QIDS) return@mapNotNull null
            val label = a[qid] ?: return@mapNotNull null
            idOf(mk, label)?.let { qid to it }
        }.toMap()

    /** Multi-select Qn -> "<qid>_ids" = "1,2,3". Ek bhi label match na ho to us Qn ko chhod do. */
    fun multiIds(a: Answers): Map<String, String> =
        LeadMasters.BY_QID.mapNotNull { (qid, mk) ->
            if (qid !in LeadMasters.MULTI_QIDS) return@mapNotNull null
            val labels = a[qid]?.split(MULTI_SEP)?.filter { it.isNotBlank() } ?: return@mapNotNull null
            val ids = labels.mapNotNull { idOf(mk, it) }
            if (labels.isNotEmpty() && ids.size == labels.size) multiIdsKey(qid) to ids.joinToString(",") else null
        }.toMap()
}