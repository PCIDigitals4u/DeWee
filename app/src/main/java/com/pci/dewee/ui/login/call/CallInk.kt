package com.pci.dewee.ui.login.call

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
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.utill.NetworkUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val CallInk = Color(0xFF111827)
private val CallMuted = Color(0xFF6B7280)
private val CallBg = Color(0xFFF3F4F6)
private val CallGreen = Color(0xFF16A34A)
private val CallRed = Color(0xFFDC2626)

/** GetCallingSurveyList ki ek call. rows = (sawal, jawab), khaali jawab nahi aate. */
data class CallRecord(
    val id: Int,
    val date: String,
    val connected: Boolean,
    val rows: List<Pair<String, String>>
)

sealed interface CallListState {
    data object Loading : CallListState
    data class Error(val message: String) : CallListState
    data class Success(val calls: List<CallRecord>) : CallListState
}

object CallListLogic {

    /**
     * Response -> calls, nayi sabse upar. Sirf wahi record jo is beneficiary ki `ids` se match kare,
     * taaki server filter na lagaye to bhi kisi aur ki call na dikhe.
     */
    fun parse(text: String, ids: List<String>): CallListState {
        val root = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull()
            ?: return CallListState.Error("Invalid response from server")
        if (!value(root, "success").equals("true", ignoreCase = true))
            return CallListState.Error(value(root, "message").ifEmpty { "Failed to load call list" })

        val data = root.get("Data")?.takeIf { it.isJsonArray }?.asJsonArray
            ?: return CallListState.Success(emptyList())
        val calls = data.filter { it.isJsonObject }.map { it.asJsonObject }
            .filter { o ->
                listOf("BFYId_fk", "BeneficiaryId_pk", "BeneficiaryUuid").any { key ->
                    val v = value(o, key)
                    v.isNotEmpty() && ids.any { it.equals(v, ignoreCase = true) }
                }
            }
            .map { record(it) }
            .sortedByDescending { it.id }
        return CallListState.Success(calls)
    }

    private fun record(o: JsonObject): CallRecord {
        fun date(key: String) =
            CallSurveyLogic.displayDate(CallSurveyLogic.toIsoDate(value(o, key)))

        val connected = value(o, "WasAbleToSpeakWithCaller").equals("yes", ignoreCase = true)
        val reason = value(o, "IfNoCallingReason")
        val rows = if (connected) listOf(
            "Is solar installed" to yesNo(value(o, "IsSolarInstalled")),
            "Type of Enterprise" to value(o, "TypeofEnterprise"),
            "Enterprise" to value(o, "NameOfEnterprise"),
            "Capacity installed" to value(o, "CapacityInstalled"),
            "Date of Installation" to date("DateOfInstallation"),
            "Reason for installation" to value(o, "ReasonForInstallation"),
            "DEWEE / PCI visit" to value(o, "IsDEWEE_PCIVisit"),
            "Support provided" to value(o, "IfYesSupportProvide"),
            "District field staff" to value(o, "IfNoDistrictFieldStaff"),
            "Support received from field staff" to value(o, "SupportReceiveFieldStaff"),
            "Who informed/convinced for installation" to value(o, "InformedConvincedSolar"),
            "Loan taken" to value(o, "DidYouTakeLoan"),
            "Loan purpose" to value(o, "DidYouTakeLoanIfYes_purpose"),
            "Remarks" to value(o, "Remarks"),
            "Image remark" to value(o, "InstallationImageText")
        ) else listOf(
            "Reason" to reason,
            "Other reason" to value(o, "IFNoCallingOthers")
                .takeIf { !it.equals(reason, ignoreCase = true) }.orEmpty(),
            "Remarks" to value(o, "Remarks")
        )
        return CallRecord(
            id = value(o, "CallingId").toIntOrNull() ?: 0,
            date = date("CallingDate").ifEmpty { date("CreatedOn") },
            connected = connected,
            rows = rows.filter { it.second.isNotEmpty() }
        )
    }

    private fun value(o: JsonObject, key: String): String =
        CallSurveyLogic.clean(o.get(key)?.takeIf { it.isJsonPrimitive }?.asString)

    private fun yesNo(v: String): String = when (v.lowercase()) {
        "true" -> "Yes"
        "false" -> "No"
        else -> v
    }
}

private suspend fun fetchCallList(context: Context, b: TblBeneficiary): CallListState {
    // Khaali id kabhi mat bhejo: server sabki calls bhej sakta hai
    val ids = listOf(b.BeneficiaryId_pk, b.uuid)
        .mapNotNull { it?.trim()?.takeIf { id -> id.isNotEmpty() } }
        .distinctBy { it.lowercase() }
    if (ids.isEmpty()) return CallListState.Error("Invalid record")
    if (!NetworkUtils.isNetworkAvailable(context))
        return CallListState.Error("You don't have internet connection")
    return try {
        withContext(Dispatchers.IO) {
            val response =
                RetrofitClient.instance.getCallingSurveyList(CALL_SURVEY_TOKEN, ids.first()).execute()
            val text = response.body()?.string().orEmpty()
            Log.d("CALL_LIST", "http=${response.code()} length=${text.length}")
            if (response.isSuccessful) CallListLogic.parse(text, ids)
            else CallListState.Error("Failed to load call list (HTTP ${response.code()})")
        }
    } catch (e: Exception) {
        Log.e("CALL_LIST", "failed", e)
        CallListState.Error("Error: ${e.message}")
    }
}

/** Is beneficiary ki saari calls (server se). Har baar khulne par naya data aata hai. */
@Composable
fun CallListDialog(beneficiary: TblBeneficiary, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var retryKey by remember { mutableStateOf(0) }
    val state by produceState<CallListState>(CallListState.Loading, beneficiary.uuid, retryKey) {
        value = CallListState.Loading
        value = fetchCallList(context, beneficiary)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Call List") },
        text = {
            when (val s = state) {
                CallListState.Loading -> Box(
                    Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                is CallListState.Error -> Text(s.message, color = CallRed)

                is CallListState.Success ->
                    if (s.calls.isEmpty()) Text("No calls added yet.", color = CallMuted)
                    else Column(
                        Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) { s.calls.forEach { CallCard(it) } }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            if (state is CallListState.Error)
                TextButton(onClick = { retryKey++ }) { Text("Retry") }
        }
    )
}

@Composable
private fun CallCard(call: CallRecord) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CallBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                call.date.ifEmpty { "-" },
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CallInk,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (call.connected) "Connected" else "Not connected",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (call.connected) CallGreen else CallRed
            )
        }
        call.rows.forEach { (label, value) ->
            Column {
                Text(label, fontSize = 11.sp, color = CallMuted)
                Text(value, fontSize = 14.sp, color = CallInk)
            }
        }
    }
}