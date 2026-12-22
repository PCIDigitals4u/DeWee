package com.pci.dewee.ui.login.benifisheryListQaa

import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.utill.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val CALL_LIST_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

private val ClInk = Color(0xFF111827)
private val ClMuted = Color(0xFF6B7280)
private val ClBg = Color(0xFFF3F4F6)
private val ClGreen = Color(0xFF16A34A)
private val ClRed = Color(0xFFDC2626)

/** GetCallingSurveyList ki ek call. rows = (sawal, jawab), khaali jawab nahi aate. */
data class QaaCall(
    val id: Int,
    val date: String,
    val connected: Boolean,
    val rows: List<Pair<String, String>>
)

sealed interface QaaCallState {
    data object Loading : QaaCallState
    data class Error(val message: String) : QaaCallState
    data class Success(val calls: List<QaaCall>) : QaaCallState
}

object QaaCallListLogic {

    /**
     * Response -> calls (nayi sabse upar). Sirf wahi jo is beneficiary ki kisi id se match kare
     * (BFYId_fk / BeneficiaryId_pk / BeneficiaryUuid), taaki kisi aur ki call na dikhe.
     */
    fun parse(text: String, ids: List<String>): QaaCallState {
        val root = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull()
            ?: return QaaCallState.Error("Invalid response from server")
        if (!value(root, "success").equals("true", ignoreCase = true))
            return QaaCallState.Error(value(root, "message").ifEmpty { "Failed to load call list" })
        val data = root.entrySet().firstOrNull { it.key.equals("data", ignoreCase = true) }
            ?.value?.takeIf { it.isJsonArray }?.asJsonArray
            ?: return QaaCallState.Success(emptyList())
        val calls = data.filter { it.isJsonObject }.map { it.asJsonObject }
            .filter { o ->
                listOf("BFYId_fk", "BeneficiaryId_pk", "BeneficiaryUuid").any { key ->
                    val v = value(o, key)
                    v.isNotEmpty() && ids.any { it.equals(v, ignoreCase = true) }
                }
            }
            .map(::call)
        return QaaCallState.Success(merge(calls))
    }

    /** Kai responses ki calls ek saath: same CallingId dobara nahi, nayi call sabse upar. */
    fun merge(calls: List<QaaCall>): List<QaaCall> =
        calls.distinctBy { if (it.id != 0) "id:${it.id}" else "x:${it.date}|${it.rows}" }
            .sortedByDescending { it.id }

    private fun call(o: JsonObject): QaaCall {
        fun v(key: String) = value(o, key)
        fun date(key: String) = QaaBeneficiaryLogic.displayDate(v(key))
        fun yesNo(key: String) = when (v(key).lowercase()) {
            "true" -> "Yes"
            "false" -> "No"
            else -> v(key)
        }

        val connected = v("WasAbleToSpeakWithCaller").equals("yes", ignoreCase = true)
        val rows = if (connected) listOf(
            "Is solar installed" to yesNo("IsSolarInstalled"),
            "Type of Enterprise" to v("TypeofEnterprise"),
            "Enterprise" to v("NameOfEnterprise"),
            "Capacity installed" to v("CapacityInstalled"),
            "Date of Installation" to date("DateOfInstallation"),
            "Reason for installation" to v("ReasonForInstallation"),
            "Did anyone from DEWEE / PCI visit?" to v("IsDEWEE_PCIVisit"),
            "Support provided" to v("IfYesSupportProvide"),
            "District field staff" to v("IfNoDistrictFieldStaff"),
            "Support received from field staff" to v("SupportReceiveFieldStaff"),
            "Who informed/convinced for installation" to v("InformedConvincedSolar"),
            "Did they take any loan?" to v("DidYouTakeLoan"),
            "Loan purpose" to v("DidYouTakeLoanIfYes_purpose"),
            "Remarks" to v("Remarks"),
            "Image remark" to v("InstallationImageText")
        ) else listOf(
            "Reason" to v("IfNoCallingReason"),
            "Other reason" to v("IFNoCallingOthers")
                .takeIf { !it.equals(v("IfNoCallingReason"), ignoreCase = true) }.orEmpty(),
            "Remarks" to v("Remarks")
        )
        return QaaCall(
            id = v("CallingId").toIntOrNull() ?: 0,
            date = date("CallingDate").ifEmpty { date("CreatedOn") },
            connected = connected,
            rows = rows.filter { it.second.isNotEmpty() }
        )
    }

    private fun value(o: JsonObject, key: String): String =
        o.get(key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()
            ?.takeIf { !it.equals("null", ignoreCase = true) }.orEmpty()
}

/**
 * Server me BFYId_fk kabhi uuid hota hai, kabhi BeneficiaryId_pk.
 * Isliye dono id se list mangate hain aur saari calls jod dete hain (ek beneficiary ki kai calls ho sakti hain).
 * Khaali id kabhi nahi bhejte (warna sabki calls aa sakti hain).
 */
private suspend fun fetchCalls(context: Context, b: QaaBeneficiary): QaaCallState {
    val ids = listOf(b.uuid, b.id).filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    if (ids.isEmpty()) return QaaCallState.Error("Invalid record")
    if (!NetworkUtils.isNetworkAvailable(context))
        return QaaCallState.Error("You don't have internet connection")
    return try {
        withContext(Dispatchers.IO) {
            val all = ArrayList<QaaCall>()
            var error: QaaCallState.Error? = null
            for (id in ids) {
                val response =
                    RetrofitClient.instance.getCallingSurveyList(CALL_LIST_TOKEN, id).execute()
                val text = response.body()?.string().orEmpty()
                Log.d("QAA_CALL_LIST", "id=$id http=${response.code()} length=${text.length}")
                val result = if (response.isSuccessful) QaaCallListLogic.parse(text, ids)
                else QaaCallState.Error("Failed to load call list (HTTP ${response.code()})")
                when (result) {
                    is QaaCallState.Success -> all += result.calls
                    is QaaCallState.Error -> error = result
                    QaaCallState.Loading -> Unit
                }
            }
            // Kisi ek id se bhi calls mili to wahi dikhao; kuch na mila aur error tha to error
            if (all.isEmpty() && error != null) error!!
            else QaaCallState.Success(QaaCallListLogic.merge(all))
        }
    } catch (e: Exception) {
        Log.e("QAA_CALL_LIST", "failed", e)
        QaaCallState.Error("Error: ${e.message}")
    }
}

/** Is beneficiary ki saari calls. Har baar khulne par server se naya data. */
@Composable
fun QaaCallListDialog(b: QaaBeneficiary, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var retryKey by remember { mutableStateOf(0) }
    val state by produceState<QaaCallState>(QaaCallState.Loading, b.id, retryKey) {
        value = QaaCallState.Loading
        value = fetchCalls(context, b)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            val count = (state as? QaaCallState.Success)?.calls?.size ?: 0
            Text(if (count > 0) "Call List ($count)" else "Call List")
        },
        text = {
            when (val s = state) {
                QaaCallState.Loading -> Box(
                    Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                is QaaCallState.Error -> Text(s.message, color = ClRed)

                is QaaCallState.Success ->
                    if (s.calls.isEmpty()) Text("No calls added yet.", color = ClMuted)
                    else Column(
                        Modifier
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Nayi call upar: Call N ... Call 1
                        s.calls.forEachIndexed { i, call -> CallCard(s.calls.size - i, call) }
                    }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            if (state is QaaCallState.Error) TextButton(onClick = { retryKey++ }) { Text("Retry") }
        }
    )
}

@Composable
private fun CallCard(number: Int, call: QaaCall) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ClBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Call $number", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ClInk)
                Text(call.date.ifEmpty { "-" }, fontSize = 12.sp, color = ClMuted)
            }
            Text(
                if (call.connected) "Connected" else "Not connected",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (call.connected) ClGreen else ClRed
            )
        }
        call.rows.forEach { (label, value) ->
            Column {
                Text(label, fontSize = 11.sp, color = ClMuted)
                Text(value, fontSize = 14.sp, color = ClInk)
            }
        }
    }
}