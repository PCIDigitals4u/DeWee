package com.pci.dewee.ui.login.benifisheryListQaa

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val QAA_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

/**
 * QAA: beneficiaries + filter.
 * State / District / Block / Panchayat / Type of Enterprise -> GetEnterpriseWithInstallationList ke
 * query param (server filter karta hai). Search phone par hi, aayi hui list me.
 * Dropdown: GetAllDistrict / GetAllBlock / GetAllGP. API na chale to list ke records se.
 */
class QaaBeneficiaryViewModel(app: Application) : AndroidViewModel(app) {

    /** Server se aayi list (abhi ke server filter ke hisab se). */
    var all by mutableStateOf<List<QaaBeneficiary>>(emptyList())
        private set
    var filter by mutableStateOf(QaaFilter())
        private set
    var shown by mutableStateOf<List<QaaBeneficiary>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    /** Server ne "data nahi mila" jaisa kuch bola (error nahi). */
    var emptyMessage by mutableStateOf<String?>(null)
        private set

    // ── Dropdown options ──
    var states by mutableStateOf<List<QaaOption>>(emptyList())
        private set
    var enterpriseTypes by mutableStateOf<List<QaaOption>>(emptyList())
        private set
    var districts by mutableStateOf<List<QaaOption>>(emptyList())
        private set
    var blocks by mutableStateOf<List<QaaOption>>(emptyList())
        private set
    var panchayats by mutableStateOf<List<QaaOption>>(emptyList())
        private set

    private var listJob: Job? = null

    /** Pehli baar: State ka pehla item apne aap chuna jaata hai, aur usi ka data aata hai. */
    private var pickFirstState = true

    /** Default filter = pehla State. "Clear filters" isi par wapas laata hai. */
    val isDefaultFilter: Boolean
        get() = filter == QaaFilter(state = states.firstOrNull())

    init {
        viewModelScope.launch {
            val dbStates = loadStatesFromDb()
            if (dbStates.isNotEmpty()) {
                states = dbStates
                pickFirstState = false
                setState(dbStates.first())
            } else {
                // Phone me state nahi mili: pehle sab, phir list ke pehle State par (load() me)
                load()
            }
        }
    }

    /** Login ke time phone ke DB me save states (StateId, StateName). */
    private suspend fun loadStatesFromDb(): List<QaaOption> = try {
        withContext(Dispatchers.IO) {
            val app = getApplication<Application>()
            val repository = Repository(MyApi(NetworkConnectionInterceptor(app)), AppDatabase(app))
            repository.getAllStates()
                .map { QaaOption(it.StateId_pk.toString(), it.StateName.toString().trim()) }
                .filter { it.id.isNotEmpty() && it.id != "null" && it.id != "0" && it.name.isNotEmpty() }
                .distinctBy { it.id }
        }
    } catch (e: Exception) {
        Log.e("QAA_LIST", "states from DB failed", e)
        emptyList()
    }

    /** Abhi ke filter se list server se. Pehle wali request chal rahi ho to wo cancel. */
    fun load() {
        if (!NetworkUtils.isNetworkAvailable(getApplication())) {
            error = "You don't have internet connection"
            return
        }
        val params = filter.serverParams()
        listJob?.cancel()
        loading = true
        error = null
        emptyMessage = null
        listJob = viewModelScope.launch {
            try {
                val (list, message) = withContext(Dispatchers.IO) {
                    val response =
                        RetrofitClient.instance.getAllBeneficiaryListQAAA(QAA_TOKEN, params).execute()
                    val body = response.body()
                    Log.d("QAA_LIST", "params=$params http=${response.code()}")
                    if (!response.isSuccessful || body == null)
                        throw IllegalStateException("Failed to load data (HTTP ${response.code()})")
                    body.charStream().use { QaaBeneficiaryLogic.parse(it) }
                }
                Log.d("QAA_LIST", "records=${list.size}")
                all = list
                emptyMessage = message
                // State / Type ki list: phone me na mili ho to pehli aayi list se
                if (states.isEmpty()) states = QaaBeneficiaryLogic.states(list)
                if (enterpriseTypes.isEmpty()) enterpriseTypes = QaaBeneficiaryLogic.enterpriseTypes(list)
                refresh()
                // DB me state nahi thi: ab list ke pehle State par chale jao
                if (pickFirstState && filter.state == null && states.isNotEmpty()) {
                    pickFirstState = false
                    setState(states.first())
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e                                  // naya filter aa gaya, ye wala chhodo
            } catch (e: Throwable) {                     // OutOfMemoryError bhi
                Log.e("QAA_LIST", "failed", e)
                error = e.message ?: "Error loading data"
            } finally {
                // Sirf sabse nayi request hi loader band kare
                if (listJob == coroutineContext[Job]) loading = false
            }
        }
    }

    // Upar wala filter badle to neeche wale khaali (State > District > Block > Panchayat)
    fun setState(v: QaaOption?) {
        filter = filter.copy(state = v, district = null, block = null, panchayat = null)
        districts = emptyList(); blocks = emptyList(); panchayats = emptyList()
        v?.let { loadDistricts(it) }
        load()
    }

    fun setDistrict(v: QaaOption?) {
        filter = filter.copy(district = v, block = null, panchayat = null)
        blocks = emptyList(); panchayats = emptyList()
        v?.let { loadBlocks(it) }
        load()
    }

    fun setBlock(v: QaaOption?) {
        filter = filter.copy(block = v, panchayat = null)
        panchayats = emptyList()
        v?.let { loadPanchayats(it) }
        load()
    }

    fun setPanchayat(v: QaaOption?) {
        filter = filter.copy(panchayat = v)
        load()
    }

    fun setEnterpriseType(v: QaaOption?) {
        filter = filter.copy(enterpriseType = v)
        load()
    }

    /** Search phone par hi: server ko dobara nahi bulate. */
    fun setSearch(v: String) {
        filter = filter.copy(search = v)
        refresh()
    }

    /** Wapas default par: pehla State, baaki sab hata kar. */
    fun clearFilters() {
        filter = QaaFilter(search = "")
        setState(states.firstOrNull())
    }

    private fun refresh() {
        shown = QaaBeneficiaryLogic.apply(all, filter)
    }

    // ── Dropdown APIs ──

    private fun loadDistricts(state: QaaOption) = viewModelScope.launch {
        val list = fetchOptions("district", listOf("DistrictId", "DistrictId_pk", "Id"), listOf("DistrictName", "Name")) {
            RetrofitClient.instance.getAllDistrictQaa(QAA_TOKEN, state.id).execute()
        }
        if (filter.state == state)
            districts = list.ifEmpty { QaaBeneficiaryLogic.districts(all, state.id) }
    }

    private fun loadBlocks(district: QaaOption) = viewModelScope.launch {
        val stateId = filter.state?.id ?: all.firstOrNull { it.districtId == district.id }?.stateId.orEmpty()
        val list = fetchOptions("block", listOf("BlockId", "BlockId_pk", "Id"), listOf("BlockName", "Name")) {
            RetrofitClient.instance.getAllBlockQaa(QAA_TOKEN, stateId, district.id).execute()
        }
        if (filter.district == district)
            blocks = list.ifEmpty { QaaBeneficiaryLogic.blocks(all, district.id) }
    }

    private fun loadPanchayats(block: QaaOption) = viewModelScope.launch {
        val stateId = filter.state?.id ?: all.firstOrNull { it.blockId == block.id }?.stateId.orEmpty()
        val districtId = filter.district?.id ?: all.firstOrNull { it.blockId == block.id }?.districtId.orEmpty()
        val list = fetchOptions("gp", listOf("GPId", "GPId_pk", "GramPanchayatId", "Id"), listOf("GPName", "GramPanchayatName", "Name")) {
            RetrofitClient.instance.getAllGpQaa(QAA_TOKEN, stateId, districtId, block.id).execute()
        }
        if (filter.block == block) panchayats = list
    }

    private suspend fun fetchOptions(
        tag: String,
        idKeys: List<String>,
        nameKeys: List<String>,
        call: () -> retrofit2.Response<okhttp3.ResponseBody>
    ): List<QaaOption> = try {
        withContext(Dispatchers.IO) {
            val response = call()
            val text = response.body()?.string().orEmpty()
            Log.d("QAA_MASTER", "$tag http=${response.code()} body=${text.take(300)}")
            if (response.isSuccessful) QaaBeneficiaryLogic.parseOptions(text, idKeys, nameKeys) else emptyList()
        }
    } catch (e: Exception) {
        Log.e("QAA_MASTER", "$tag failed", e)
        emptyList()
    }
}