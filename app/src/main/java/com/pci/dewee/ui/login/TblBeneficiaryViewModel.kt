package com.pci.dewee.ui.login

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.ContentValues
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.ConsentRepository
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.SmdLeadMapper
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.TYPE_SMD
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.maskMobileNumber
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val AUTH_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

// ─────────────────────────────────────────────────────────────
// ViewModel: saara upload / delete logic yahan
// ─────────────────────────────────────────────────────────────
sealed interface BeneficiaryEvent {
    data class ShowToast(val message: String) : BeneficiaryEvent

    /** Image upload fail hui (ya server ne path nahi diya): popup me Retry dikhao. */
    data class ImageUploadFailed(
        val beneficiary: TblBeneficiary,
        val reason: String
    ) : BeneficiaryEvent

    /** Image phone me nahi mili (jaise uninstall ke baad): user se file manager se select karwao. */
    data class ImageMissing(val beneficiary: TblBeneficiary) : BeneficiaryEvent

    object Reload : BeneficiaryEvent        // list dobara load karo
}

data class CardExtras(
    val stateName: String = "",
    val districtName: String = "",
    val blockName: String = "",
    val gpName: String = "",
    val creditUploaded: Boolean = false,
    val energyUploaded: Boolean = false,
    val solarUploaded: Boolean = false,
    val solarImageUploaded: Boolean = false
)

class TblBeneficiaryViewModel(
    private val app: Application,
    private val repository: Repository,
    private val consentRepository: ConsentRepository
) : AndroidViewModel(app) {

    private val _events = Channel<BeneficiaryEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val _progress = MutableStateFlow<String?>(null)
    val progress: StateFlow<String?> = _progress

    private fun toast(msg: String) {
        _events.trySend(BeneficiaryEvent.ShowToast(msg))
    }

    /** SMD lead hai to upload SMDLeadPostJsonData se hoga, aur edit Lead form me. */
    /** SMD lead hai to upload SMDLeadPostJsonData se hoga. Type login ke time Prefs me save hota hai. */
    private fun isSmd(): Boolean =
        Prefs.getString("TypeOfApplication", "").equals("SMD", ignoreCase = true)

    // State / District / Block / GP naam + Credit/Energy/Solar status
    suspend fun loadExtras(b: TblBeneficiary): CardExtras {
        val state = b.stateName?.takeIf { it.isNotEmpty() }
            ?: repository.getAllStates().firstOrNull()?.StateName.orEmpty()
        val district = b.districtName?.takeIf { it.isNotEmpty() }
            ?: repository.getDistrictsByState().firstOrNull()?.DistrictName.orEmpty()
        val block = b.blockName?.takeIf { it.isNotEmpty() }
            ?: b.BlockId?.let { repository.getBlocksById(it).firstOrNull()?.BlockName }.orEmpty()
        val gp = b.gpName?.takeIf { it.isNotEmpty() }
            ?: b.GPId?.let { repository.getGPsById(it).firstOrNull()?.GPName }.orEmpty()

        return CardExtras(
            stateName = state,
            districtName = district,
            blockName = block,
            gpName = gp,
            creditUploaded     = b.IsCRD.isOne(),
            energyUploaded     = b.IsER.isOne(),
            solarUploaded      = b.IsIC.isOne(),
            solarImageUploaded = b.IsICImage.isOne()
        )
    }

    // IsXXX ka type Int?, String? ya Boolean? ho, teeno handle ho jayenge. null/0 = false
    private fun Any?.isOne(): Boolean = when (this) {
        is Int -> this == 1
        is Long -> this == 1L
        is Boolean -> this
        is String -> trim() == "1" || trim().equals("true", ignoreCase = true)
        else -> false
    }

    // ── View Details: server se lead view ────────────────────

    /** GetEnterpiresLeadView API call karke popup ke liye rows banata hai. */
    suspend fun fetchLeadView(uuid: String?): DetailState {
        if (uuid.isNullOrEmpty()) return DetailState.Error("Invalid record")
        if (!NetworkUtils.isNetworkAvailable(app))
            return DetailState.Error("You don't have internet connection")

        return try {
            val response = withContext(Dispatchers.IO) {
                RetrofitClient.instance.getEnterpriseLeadView(AUTH_TOKEN, uuid).execute()
            }
            if (!response.isSuccessful)
                return DetailState.Error("Failed to load details (HTTP ${response.code()})")

            val body = response.body()
            val data = body?.data
            val beneficiary = data?.beneficiary
            if (body == null || !body.success || data == null || beneficiary == null)
                return DetailState.Error(body?.message ?: "No data found")

            DetailState.Success(
                rows = leadBeneficiaryRows(beneficiary),
                photoUrl = beneficiary.EnterprisePhotoURL?.trim()?.takeIf { it.isNotEmpty() }
            )
        } catch (e: Exception) {
            Log.e("LEAD_VIEW", "failed", e)
            DetailState.Error("Error: ${e.message}")
        }
    }

    fun leadBeneficiaryRows(b: LeadBeneficiary): List<Pair<String, String>> {
        fun Any?.s() = this?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: "-"
        fun yesNo(v: Boolean?) = when (v) {
            true -> "Yes"
            false -> "No"
            null -> "-"
        }
        // API kabhi "[7317746696](tel:...)" format me deti hai to number nikaal lo
        fun phone(v: String?): String {
            val digits = Regex("\\d{10}").find(v.orEmpty())?.value
            return if (digits == null) "-" else maskMobileNumber(digits)
        }
        // "/Date(1747333800000)/" -> 16-May-2025
        fun date(v: String?): String {
            val ms = Regex("-?\\d+").find(v.orEmpty())?.value?.toLongOrNull() ?: return "-"
            return SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date(ms))
        }
        fun withOther(main: String?, other: String?): String {
            val m = main.s()
            return if (!other.isNullOrBlank()) "$m (${other.trim()})" else m
        }

        return listOf(
            // Owner / enterprise
            "Register Date" to date(b.RegisterDate),
            "Name of Enterprise" to b.NameofEnterprise.s(),
            "Owner Name" to b.NameofEnterpriseOwner.s(),
            "Owner Gender" to b.EnterpriseOwner_Gender.s(),
            "Date of Birth" to date(b.DOB),
            "Age" to b.Age.s(),
            "Guardian Name" to b.NameofGuardian.s(),
            "Guardian Gender" to b.Guardian_Gender.s(),

            // Contact
            "Primary Mobile" to phone(b.PrimaryMobileNo),
            "Alternate Mobile" to phone(b.AlternateMobileNo),
            "WhatsApp Mobile" to phone(b.WhatsAppMobileNo),
            "Primary Mobile Same As Owner's" to yesNo(b.IsSamePrimayMobileNo),

            // SHG
            "SHG Member" to yesNo(b.SHGMember),
            "SHG Name" to b.NameofSHG.s(),
            "SHG Member Name" to b.NameofSHGMember.s(),
            "CLF" to b.CLF.s(),
            "VO" to b.VO.s(),
            "Year of SHG" to b.YearOfSHG.s(),
            "SHG Received RF Fund" to b.SHGReceivedRFFund.s(),
            "Repayment Happening" to b.RepaymentHappening.s(),
            "Bank Linkage Done" to b.BankLinkageDone.s(),

            // Address / location
            "State" to b.StateName.s(),
            "District" to b.DistrictName.s(),
            "Block" to b.BlockName.s(),
            "GP" to b.GPName.s(),
            "GP Other" to b.GPOther.s(),
            "Village" to b.Village.s(),
            "Pincode" to b.Pincode.s(),
            "Site Address 1" to b.SiteAddress1st.s(),
            "Location" to b.Location.s(),
            /* "Latitude" to b.Latitude.s(),
             "Longitude" to b.Longitude.s(),*/
            "Accuracy" to b.Accuracy.s(),

            // Enterprise / site
            "Enterprise Category" to withOther(b.EnterpriseCategoryName, b.EnterpriseCategoryOther),
            "Type of Enterprise" to b.TypeofEnterpriseName.s(),
            "Other Business Type" to b.EnterpriseBusinId_other.s(),
            "Category of Business Installation" to b.CategoryBusinessInstallationName.s(),
            "Space Available" to b.SpaceAvailableName.s(),
            "Space Area" to b.SpaceAvailable_Area.s(),
            "Nature of Space" to withOther(b.NatureofSpaceName, b.NatureofSpace_other),

            // Energy
            "Grid Connection" to b.YNGridconnection.s(),
            "Diesel Generator" to b.YNDieselGenerator.s(),
            "DG Average Daily Hours" to b.DGYesAverageDailyHours.s(),
            "DG Capacity" to b.DGCapacity.s(),
            "DG Average Expense" to b.DGAverageExpense.s(),
            "Motor Appliances" to b.YNMotorAppliances.s(),
            "Type of Motor" to b.IfYesTypeofMotor.s(),
            "Other Energy Source Machine" to b.OtherSourceEnergyMachineName.s(),
            "Govt. Scheme / Subsidy" to b.YNGovtSchemessubsidy.s(),
            "Name of Scheme" to b.YesNameofscheme.s(),
            "Solar Installation Plan" to b.SolarInstallationName.s(),
            "Financial Support" to b.YNFinancialSupport.s(),
            "Enterprise PwD" to b.YesNoEnterprisePwD.s(),
            "Technical Load Assessment(kW)" to b.LoadEnterprisekW.s(),

            // Business
            "Monthly Business Revenue" to b.MonthlyBusinessRevenue.s(),
            "Business Operating Since (Year)" to b.BusinessOperatingHistoryYear.s(),
            "Business Operating History (Years)" to b.BusinessOperatingHistoryTotalYear.s(),
            "Daily Operating Days" to b.DailyOperatingDays.s(),
            "Operating Hours on a normal day of operation" to b.DailyOperatingHours.s(),
            "Employees (Regular)" to b.NoofEmployeesRegular.s(),
            "Employees (Paid)" to b.NoofPaidEmployees.s(),
            "Women Employees" to b.NoofWomenEmployees.s(),
            "Educational Attainment" to withOther(b.EducationalAttainmentName, b.OtherEducationalAttainment),

            // Other
            "Remarks" to b.Remarks.s(),
            "Active" to yesNo(b.IsActive),
            "Added Through Referral" to if ((b.ReferralId ?: 0) != 0) "Yes" else "No",

            )
    }

    /** Enterprise photo URL se bitmap download karo (chhota karke, memory bachane ke liye). */
    suspend fun loadPhoto(url: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            val bytes = conn.inputStream.use { it.readBytes() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1080) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (e: Throwable) {
            Log.e("LEAD_VIEW", "photo load failed", e)
            null
        }
    }

    // ── Consent pehle, beneficiary baad me ───────────────────

    /**
     * Beneficiary upload se pehle consent upload karta hai.
     * Return: ConsentFormId_pk (success). null = rukna hai (toast dikha diya gaya).
     */
    private suspend fun uploadConsentFirst(b: TblBeneficiary): Int? {
        val uuid = b.uuid ?: return null

        val consent = withContext(Dispatchers.IO) {
            if (isSmd()) smdConsentFor(uuid) else consentRepository.getALL()
        }
        if (consent == null) {
            // Purane records (jinka consent liya hi nahi gaya) bina consent upload karne hon
            // to yahan toast hatakar "return 0" kar dein.
            toast("Consent record nahi mila. Pehle consent lena zaroori hai.")
            return null
        }

        // Pehle upload ho chuka aur id save hai -> dobara upload nahi
        val savedId = consent.consentFormId ?: 0
        if (consent.isSynced == 1 && savedId > 0) return savedId
        _progress.value = "Uploading consent, please wait..."
        val formId = consentRepository.uploadConsent(consent)     // Int? (withContext andar hi hai)
        if (formId == null) {
            toast("Consent upload failed. Beneficiary data upload nahi hoga.")
            return null
        }
        return formId
    }

    /** Sirf ISI lead ka consent: uuid same ho, ya SamridhiScreen ne "smd_lead_<consent uuid>" me joda ho. */
    private suspend fun smdConsentFor(leadUuid: String) =
        AppDatabase(app).consentDao()
            .observeByType(Prefs.getString("userId"), TYPE_SMD)
            .first()
            .firstOrNull {
                it.uuid.equals(leadUuid.trim(), ignoreCase = true) ||
                        Prefs.getString("smd_lead_${it.uuid}", "").equals(leadUuid.trim(), ignoreCase = true)
            }

    fun uploadData(b: TblBeneficiary) {
        if (b.isExported == 1) {
            toast("Data already uploaded!")
            return
        }
        if (!NetworkUtils.isNetworkAvailable(app)) {
            toast("You don't have internet connection")
            return
        }
        // SMD lead: alag API (SMDLeadPostJsonData). Wahan bhi pehle consent, phir lead data
        if (isSmd()) {
            uploadSmdLead(b)
            return
        }
        viewModelScope.launch {
            _progress.value = "Uploading data, please wait..."
            try {
                // ---- STEP 1: pehle consent upload, ConsentFormId_pk lo ----
                val consentFormId = uploadConsentFirst(b) ?: return@launch

                // ---- STEP 2: beneficiary me consent id jodkar upload ----
                _progress.value = "Uploading data, please wait..."
                b.ConsentFormId_fk = consentFormId

                val jsonData = Gson().toJson(
                    UploadResponse(tbl_Beneficiary = arrayListOf(b))
                )
                saveTextLocally(jsonData, "beneficiary_data_${b.PrimaryMobileNo}.json")

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.uploadBeneficiaryDataNew(
                        AUTH_TOKEN,
                        Prefs.getString("username"),
                        Prefs.getString("password"),
                        versionName(),
                        jsonData
                    ).execute()
                }

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        val table = Gson().fromJson(body.message, TableResponse::class.java)
                        if (table.table.isNotEmpty() && table.table[0].retValue == "Success") {
                            withContext(Dispatchers.IO) {
                                repository.updateIsExported(b.uuid!!, 1)
                            }
                            toast("Data uploaded successfully!")
                            _events.send(BeneficiaryEvent.Reload)
                        } else {
                            toast(table.table.firstOrNull()?.retValue ?: "Data upload failed!")
                        }
                    } else {
                        toast("Empty response from server")
                    }
                } else {
                    toast("Failed to upload data")
                }
            } catch (e: Exception) {
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
            }
        }
    }

    /**
     * SMD lead upload: Final Submit par bani lead_smd_<uuid>.json + image (base64) ek hi JSON me
     * APIServiceToken/SMDLeadPostJsonData par jaati hai. Success par data aur image dono exported=1.
     */
    /* fun uploadSmdLead(b: TblBeneficiary) {
         if (_progress.value != null) return                 // double tap guard
         val uuid = b.uuid ?: return
         viewModelScope.launch {
             _progress.value = "Uploading data, please wait..."
             try {
                 val file = File(app.filesDir, SmdLeadMapper.fileName(uuid))
                 if (!file.exists()) {
                     toast("Lead data not found. Open Edit and submit the lead again.")
                     return@launch
                 }
                 val obj = JsonParser.parseString(file.readText()).asJsonObject

                 // image: nahi mili to file manager se select karwao (wahi popup)
                 val img = withContext(Dispatchers.IO) { PersistentImageStore.getFile(app, photoName(b)) }
                 if (img == null) {
                     _events.send(BeneficiaryEvent.ImageMissing(b))
                     return@launch
                 }
                 val b64 = withContext(Dispatchers.IO) { ImageUtils.fileToBase64(img.absolutePath) }
                 if (b64.isEmpty()) {
                     toast("Failed to encode image!")
                     return@launch
                 }

                 obj.addProperty(
                     "EnterprisePhotobase64",
                     if (b64.startsWith("data:")) b64 else "data:image/jpeg;base64,$b64"
                 )
                 obj.addProperty("Version", versionName())
                 obj.addProperty("CreatedBy", Prefs.getString("username", ""))

                 val body = obj.toString().toRequestBody("application/json".toMediaType())
                 val response = withContext(Dispatchers.IO) {
                     RetrofitClient.instance.postSmdLead(AUTH_TOKEN, body).execute()
                 }
                 val text = withContext(Dispatchers.IO) {
                     response.body()?.string() ?: response.errorBody()?.string().orEmpty()
                 }
                 Log.d("SMD_UPLOAD", "http=${response.code()} body=$text")

                 // TODO: server ke asli response ke hisaab se success condition badlo
                 if (response.isSuccessful && text.contains("success", ignoreCase = true)) {
                     withContext(Dispatchers.IO) {
                         repository.updateIsExported(uuid, 1)
                         repository.updateIsExportedImage(uuid, 1)        // image isi JSON me gayi
                     }
                     toast("Data uploaded successfully!")
                     _events.send(BeneficiaryEvent.Reload)
                 } else {
                     toast(if (text.isNotBlank()) text.take(150) else "Upload failed (HTTP ${response.code()})")
                 }
             } catch (e: Throwable) {                         // OutOfMemoryError bhi pakdega
                 Log.e("SMD_UPLOAD", "failed", e)
                 toast("Error: ${e.message}")
             } finally {
                 _progress.value = null
             }
         }
     }*/
    fun uploadSmdLead(b: TblBeneficiary) {
        if (_progress.value != null) return                 // double tap guard
        val uuid = b.uuid?.trim() ?: return
        _progress.value = "Please wait..."
        viewModelScope.launch {
            try {
                // ── 1) Pehle local check, abhi server par kuch nahi jaata ──
                val file = File(app.filesDir, SmdLeadMapper.fileName(uuid))
                if (!file.exists()) {
                    toast("Lead data not found. Open Edit and submit the lead again.")
                    return@launch
                }
                val img = withContext(Dispatchers.IO) { PersistentImageStore.getFile(app, photoName(b)) }
                if (img == null) {
                    _events.send(BeneficiaryEvent.ImageMissing(b))
                    return@launch
                }
                val b64 = withContext(Dispatchers.IO) { ImageUtils.fileToBase64(img.absolutePath) }
                if (b64.isEmpty()) {
                    toast("Failed to encode image!")
                    return@launch
                }

                // ── 2) Consent ──
                // null = consent nahi gaya (toast andar hi dikh chuka) -> lead data NAHI jaayega
                val consentFormId = uploadConsentFirst(b) ?: return@launch

                // ── 3) Lead data ──
                _progress.value = "Uploading data, please wait..."
                val obj = withContext(Dispatchers.IO) {
                    JsonParser.parseString(file.readText()).asJsonObject
                }
                obj.addProperty(
                    "EnterprisePhotobase64",
                    if (b64.startsWith("data:")) b64 else "data:image/jpeg;base64,$b64"
                )
                // ...Id wali keys + ReferralId, ConsentId, Remarks, TypeOfApplication
                SmdLeadMapper.addServerKeys(obj)
                obj.addProperty("ConsentFormId_fk", consentFormId)
                obj.addProperty("Version", versionName())
                obj.addProperty("CreatedBy", Prefs.getString("userId", ""))

                logFullJson(obj)                             // sirf debug build me

                val body = obj.toString().toRequestBody("application/json".toMediaType())
                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.postSmdLead(AUTH_TOKEN, body).execute()
                }
                val text = withContext(Dispatchers.IO) {
                    response.body()?.string() ?: response.errorBody()?.string().orEmpty()
                }
                Log.d("SMD_UPLOAD", "http=${response.code()} body=$text")

                // Pehle sirf text.contains("success") check hota tha. Error response
                // {"success":false,"message":"..."} me bhi "success" shabd hota hai,
                // isliye error par bhi "uploaded" dikhta tha aur record exported mark ho jaata tha.
                val result = parseSmdUploadResult(text)
                if (response.isSuccessful && result.success) {
                    withContext(Dispatchers.IO) {
                        repository.updateIsExported(uuid, 1)
                        repository.updateIsExportedImage(uuid, 1)        // image isi JSON me gayi
                    }
                    toast(result.message?.takeIf { it.isNotBlank() } ?: "Data uploaded successfully!")
                    _events.send(BeneficiaryEvent.Reload)
                } else {
                    toast(
                        result.message?.takeIf { it.isNotBlank() }?.take(150)
                            ?: "Upload failed (HTTP ${response.code()})"
                    )
                }
            } catch (e: Throwable) {                         // OutOfMemoryError bhi pakdega
                Log.e("SMD_UPLOAD", "failed", e)
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
            }
        }
    }

    private data class SmdUploadResult(val success: Boolean, val message: String?)

    /**
     * SMD upload ka response padhta hai. Success tabhi maana jaata hai jab server saaf bole:
     *  - {"success": true} / {"Success": true} / {"status": true}  (true, 1, "true", "1", "success")
     *  - ya retValue == "Success" (seedha, ya "message" ke andar wali JSON string ke Table[0] me,
     *    jaise beneficiary upload API deti hai)
     *  - ya poora response sirf "Success" ho
     * Baaki sab (error, khaali, samajh na aaye) = FAIL, taaki record galti se exported mark na ho.
     */
    private fun parseSmdUploadResult(text: String): SmdUploadResult {
        val raw = text.trim()
        if (raw.isEmpty()) return SmdUploadResult(false, null)

        // Plain text response, jaise "Success" ya "\"Success\""
        val plain = raw.trim('"').trim()
        if (plain.equals("success", ignoreCase = true)) return SmdUploadResult(true, null)

        val root = try {
            JsonParser.parseString(raw)
        } catch (e: Exception) {
            return SmdUploadResult(false, raw)                  // JSON nahi hai -> error text dikhao
        }
        val obj = when {
            root.isJsonObject -> root.asJsonObject
            root.isJsonArray && root.asJsonArray.size() > 0 && root.asJsonArray[0].isJsonObject ->
                root.asJsonArray[0].asJsonObject
            else -> return SmdUploadResult(false, raw)
        }

        fun JsonObject.str(vararg keys: String): String? = keys.firstNotNullOfOrNull { k ->
            entrySet().firstOrNull { it.key.equals(k, ignoreCase = true) }?.value
                ?.takeIf { it.isJsonPrimitive }?.asString
        }

        fun truthy(v: String?): Boolean? = when (v?.trim()?.lowercase()) {
            "true", "1", "success", "ok" -> true
            "false", "0", "fail", "failed", "failure", "error" -> false
            else -> null
        }

        // retValue: top level, ya "message" ke andar JSON string (Table / table [0].retValue)
        fun retValueOf(o: JsonObject): String? {
            o.str("retValue", "RetValue")?.let { return it }
            val table = o.entrySet().firstOrNull { it.key.equals("table", ignoreCase = true) }?.value
            if (table != null && table.isJsonArray && table.asJsonArray.size() > 0 &&
                table.asJsonArray[0].isJsonObject
            ) return table.asJsonArray[0].asJsonObject.str("retValue", "RetValue")
            return null
        }

        val message = obj.str("message", "Message", "msg", "error", "Error")
        val nestedRet = message?.let {
            try {
                val inner = JsonParser.parseString(it)
                if (inner.isJsonObject) retValueOf(inner.asJsonObject) else null
            } catch (e: Exception) {
                null
            }
        }
        val retValue = retValueOf(obj) ?: nestedRet
        val flag = truthy(obj.str("success", "Success", "status", "Status", "IsSuccess"))

        // SMD API body me "StatusCode": 200 bhi bhejti hai; 2xx ke alawa kuch ho to fail
        val statusCode = obj.str("StatusCode")?.trim()?.toIntOrNull()

        val ok = when {
            flag == false -> false                              // server ne saaf fail bola
            statusCode != null && statusCode !in 200..299 -> false
            retValue != null -> retValue.trim().equals("success", ignoreCase = true)
            flag == true -> true
            else -> false                                       // kuch pata nahi -> fail
        }
        val shownMessage = if (ok) {
            message.takeIf { nestedRet == null }                // JSON string ho to default success msg
        } else {
            retValue ?: message ?: raw                          // asli error reason
        }
        return SmdUploadResult(ok, shownMessage)
    }

    /**
     * Server ko jaane wala poora JSON Logcat me (tag: SMD_JSON), null fields ke saath.
     * Photo ki jagah sirf uski length. Personal data hai, isliye release build me nahi chalta.
     */
    private fun logFullJson(obj: JsonObject) {
        val debuggable = (app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!debuggable) return
        val copy = obj.deepCopy()
        val photoLength = copy.get("EnterprisePhotobase64")?.asString?.length ?: 0
        copy.addProperty("EnterprisePhotobase64", "<photo, $photoLength characters>")
        val text = GsonBuilder().setPrettyPrinting().serializeNulls().create().toJson(copy)
        text.lines().chunked(40).forEach { Log.d("SMD_JSON", it.joinToString("\n")) }   // Logcat ki limit
        Log.d("SMD_JSON", "null fields = ${obj.entrySet().filter { it.value.isJsonNull }.map { it.key }}")
    }

    /**
     * Call ke baad remarks submit karo: APIServiceToken/PostDataAddCall
     * onResult(true) = success (dialog band karo), false = fail (dialog khula rakho, text na jaye).
     */
    fun submitCallRemarks(b: TblBeneficiary, remarks: String, onResult: (Boolean) -> Unit) {
        if (_progress.value != null) return                 // double tap guard
        if (!NetworkUtils.isNetworkAvailable(app)) {
            toast("You don't have internet connection")
            onResult(false)
            return
        }
        viewModelScope.launch {
            _progress.value = "Submitting remarks, please wait..."
            var ok = false
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val request = AddCallRequest(
                    BFYId_fk = b.BeneficiaryId_pk.orEmpty(),
                    Remarks = remarks.trim(),
                    CallingDate = today,
                    CreatedBy = Prefs.getString("username", ""),
                    CreatedOn = today,
                    Version = versionName(),
                    IsActive = "1",
                    uuid = UUID.randomUUID().toString().uppercase()
                )
                Log.d("CALL_REMARKS", "request=${Gson().toJson(request)}")

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.postDataAddCall(AUTH_TOKEN, request).execute()
                }
                Log.d("CALL_REMARKS", "http=${response.code()} body=${Gson().toJson(response.body())}")

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null && body.success) {
                        // server ke response se remark phone me save karo (list me dikhane ke liye)
                        saveRemark(
                            b,
                            CallRemark(
                                callingId = body.CallingId,
                                remarks = body.Remarks ?: remarks.trim(),
                                createdOn = body.CreatedOn
                                    ?: SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date())
                            )
                        )
                        toast(body.message ?: "Calling data submitted successfully")
                        ok = true
                    } else {
                        toast(body?.message ?: "Failed to submit remarks")
                    }
                } else {
                    toast("Failed to submit remarks (HTTP ${response.code()})")
                }
            } catch (e: Exception) {
                Log.e("CALL_REMARKS", "failed", e)
                toast("Error: ${e.message}")
            } finally {
                _progress.value = null
                onResult(ok)
            }
        }
    }

    // ── Remarks history (phone me Prefs me save, beneficiary ke hisaab se) ──
    private fun remarkKey(b: TblBeneficiary) = "call_remarks_${b.BeneficiaryId_pk.orEmpty()}"

    /** Is beneficiary ke saare remarks, naya sabse upar. */
    fun getRemarks(b: TblBeneficiary): List<CallRemark> = try {
        val json = Prefs.getString(remarkKey(b), "")
        if (json.isNullOrEmpty()) emptyList()
        else Gson().fromJson<List<CallRemark>>(
            json, object : TypeToken<List<CallRemark>>() {}.type
        ) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    private fun saveRemark(b: TblBeneficiary, item: CallRemark) {
        val updated = listOf(item) + getRemarks(b)
        Prefs.putString(remarkKey(b), Gson().toJson(updated))
    }

    fun uploadImage(b: TblBeneficiary) {
        if (_progress.value != null) return                 // double tap par dobara upload na ho
        if ((b.isExported ?: 0) == 0) {
            toast("Please upload data first")
            return
        }
        if (!NetworkUtils.isNetworkAvailable(app)) {
            toast("You don't have internet connection")
            return
        }
        viewModelScope.launch {
            _progress.value = "Uploading image, please wait..."
            try {
                val photoPath = photoName(b)

                // image mili nahi (jaise uninstall ke baad) -> file manager se select karwao
                val found = withContext(Dispatchers.IO) {
                    PersistentImageStore.getFile(app, photoPath) != null
                }
                if (!found) {
                    _events.send(BeneficiaryEvent.ImageMissing(b))
                    return@launch
                }

                val imageBase64 = fetchImageFromSDCard(photoPath)
                if (imageBase64.isEmpty()) {
                    toast("Failed to encode image!")
                    return@launch
                }
                Log.d("IMG_UPLOAD", "uuid=${b.uuid} path=$photoPath base64Length=${imageBase64.length}")

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.instance.uploadEnterpriseImage(
                        AUTH_TOKEN,
                        ImageUploadModel(versionName(), imageBase64, b.uuid!!, "png")
                    ).execute()
                }
                Log.d(
                    "IMG_UPLOAD",
                    "http=${response.code()} body=${Gson().toJson(response.body())}"
                )

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body.uploadedPath() != null) {
                        withContext(Dispatchers.IO) {
                            repository.updateIsExportedImage(b.uuid!!, 1)
                        }
                        toast("Image uploaded successfully!")
                        _events.send(BeneficiaryEvent.Reload)
                    } else {
                        // image mark nahi hogi: list me Upload Image button bana rahega + popup
                        _events.send(BeneficiaryEvent.ImageUploadFailed(b, body.failureReason()))
                    }
                } else {
                    _events.send(
                        BeneficiaryEvent.ImageUploadFailed(
                            b, "Image upload failed (HTTP ${response.code()})."
                        )
                    )
                }
            } catch (e: Throwable) {                         // OutOfMemoryError bhi pakdega
                Log.e("IMG_UPLOAD", "failed", e)
                _events.send(BeneficiaryEvent.ImageUploadFailed(b, "Error: ${e.message}"))
            } finally {
                _progress.value = null
            }
        }
    }

    /** Image ka naam: record me ho to wahi, nahi to uuid.jpg */
    private fun photoName(b: TblBeneficiary): String =
        b.EnterprisePhotoPath?.takeIf { it.isNotEmpty() } ?: "${b.uuid}.jpg"

    /**
     * File manager se chuni hui image ko app ke folder me us naam se copy karo
     * jo record me hai, phir seedha upload shuru karo (SMD lead ho to SMD upload).
     */
    fun importImageAndUpload(b: TblBeneficiary, uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val dir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    val target = File(dir, photoName(b))
                    val input = app.contentResolver.openInputStream(uri) ?: return@withContext false
                    input.use { i -> target.outputStream().use { o -> i.copyTo(o) } }
                    target.length() > 0
                } catch (e: Exception) {
                    Log.e("IMG_UPLOAD", "import failed", e)
                    false
                }
            }
            if (ok) {
                if (isSmd()) uploadSmdLead(b) else uploadImage(b)
            } else toast("Selected image could not be read")
        }
    }

    fun delete(b: TblBeneficiary) {
        viewModelScope.launch {
            if (b.isExported == 0) {
                withContext(Dispatchers.IO) { repository.deleteBeneficiaryByUUID(b.uuid!!) }
                toast("Record deleted successfully!")
                _events.send(BeneficiaryEvent.Reload)
            } else {
                toast("Cannot delete exported data!")
            }
        }
    }

    // ── helpers ──────────────────────────────────────────────

    /**
     * Pehle public folder (Pictures/DeweeImages, uninstall ke baad bhi rehta hai),
     * nahi mile to app ka purana folder. Badi ho to ImageUtils khud compress karta hai.
     */
    private suspend fun fetchImageFromSDCard(imageName: String): String =
        withContext(Dispatchers.IO) {
            val imgFile = PersistentImageStore.getFile(app, imageName)
            if (imgFile == null) {
                Log.e("IMG_UPLOAD", "Image file missing: $imageName")
                return@withContext ""
            }
            ImageUtils.fileToBase64(imgFile.absolutePath)
        }

    private fun versionName(): String = try {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName.toString()
    } catch (e: Exception) {
        "Unknown Version"
    }

    private suspend fun saveTextLocally(textData: String, fileName: String) =
        withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = app.contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                    )
                    if (uri != null) {
                        app.contentResolver.openOutputStream(uri)?.use {
                            it.write(textData.toByteArray())
                            it.flush()
                        }
                        Log.d("TXT_SAVE", "TXT saved at: $uri")
                    } else {
                        Log.e("TXT_SAVE_ERROR", "Failed to create file")
                    }
                } else {
                    val file = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        fileName
                    )
                    file.writeText(textData, Charsets.UTF_8)
                    Log.d("TXT_SAVE", "TXT saved at: ${file.absolutePath}")
                }
            } catch (e: Exception) {
                Log.e("TXT_SAVE_ERROR", "Error saving TXT: ${e.message}")
            }
        }
}

class TblBeneficiaryViewModelFactory(
    private val app: Application,
    private val repository: Repository,
    private val consentRepository: ConsentRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        TblBeneficiaryViewModel(app, repository, consentRepository) as T
}