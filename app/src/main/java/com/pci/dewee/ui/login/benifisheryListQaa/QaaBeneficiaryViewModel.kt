package com.pci.dewee.ui.login.benifisheryListQaa

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.utill.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val QAA_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

/** QAA: saare beneficiaries (installation wale) State / District / Block / Panchayat filter ke saath. */
class QaaBeneficiaryViewModel(app: Application) : AndroidViewModel(app) {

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

    init {
        load()
    }

    fun load() {
        if (loading) return
        if (!NetworkUtils.isNetworkAvailable(getApplication())) {
            error = "You don't have internet connection"
            return
        }
        loading = true
        error = null
        viewModelScope.launch {
            try {
                val (list, message) = withContext(Dispatchers.IO) {
                    val response =
                        RetrofitClient.instance.getAllBeneficiaryListQAAA(QAA_TOKEN).execute()
                    val body = response.body()
                    Log.d("QAA_LIST", "http=${response.code()}")
                    if (!response.isSuccessful || body == null)
                        emptyList<QaaBeneficiary>() to "Failed to load data (HTTP ${response.code()})"
                    else body.charStream().use { QaaBeneficiaryLogic.parse(it) }
                }
                Log.d("QAA_LIST", "records=${list.size}")
                all = list
                error = message
                refresh()
            } catch (e: Throwable) {               // OutOfMemoryError bhi
                Log.e("QAA_LIST", "failed", e)
                error = "Error: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    // Upar wala filter badle to uske neeche wale khaali (State > District > Block > Panchayat)
    fun setState(v: String) = update(filter.copy(state = v, district = "", block = "", panchayat = ""))
    fun setDistrict(v: String) = update(filter.copy(district = v, block = "", panchayat = ""))
    fun setBlock(v: String) = update(filter.copy(block = v, panchayat = ""))
    fun setPanchayat(v: String) = update(filter.copy(panchayat = v))
    fun setSearch(v: String) = update(filter.copy(search = v))
    fun clearFilters() = update(QaaFilter())

    private fun update(f: QaaFilter) {
        filter = f
        refresh()
    }

    private fun refresh() {
        shown = QaaBeneficiaryLogic.apply(all, filter)
    }
}