package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.app.Application
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.pci.dewee.ui.data.network.RetrofitClient
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.ImageUploadModel
import com.pci.dewee.ui.login.ImageUtils
import com.pci.dewee.ui.login.PersistentImageStore
import com.pci.dewee.ui.login.TableResponse
import com.pci.dewee.ui.login.TblBeneficiary
import com.pci.dewee.ui.login.UploadResponse
import com.pci.dewee.ui.login.uploadedPath
import com.pci.dewee.utill.NetworkUtils
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

private const val TAG = "LeadRepo"
private const val AUTH_TOKEN =
    "Bearer ALaPRfBMWBRDgurutJcdc4rRDsXmfK6EsI+hWtYTAUYQ/XPWUVbntbRKF8oJbTnpMg=="

/** Column wala naam (TblBeneficiary ka @SerializedName) -> Kotlin property ka naam */
private val OLD_KEYS = mapOf(
    "DGAverageExpenseMonth" to "DGAverageExpense",
    "IfYesMachineEquipment" to "IfYesTypeofMotor",
    "HighestEducationId" to "EducationalAttainmentId",
    "CurrentWasteGenerationKg" to "WasteGenerationKg",
    "SlowestMonthsId" to "SlowestMonths",
    "PanAadhaarLinkedYesNotId" to "PanAadhaarLinked",
    "NoOfActiveLoansCount" to "ActiveLoansCount",
    "LoanSourceId" to "LoanSource",
    "LoanMainPurposeId" to "LoanPurpose",
    "ReasonsNotExpandId" to "ReasonsNotExpand",
    "CreditExpanedIfSupport" to "ConsiderExpansionIfSupport",
    "TypeOfExpansionPlannedId" to "ExpansionType",
    "ExpansionDescriptionId" to "ExpansionDescription",
    "CommunityId" to "Community",
    "CasteCategoryId" to "CasteCategory",
    "EenterpriselastMonthUnit" to "ElectricityUnitsLastMonth",
    "ElectricityBilllastMonth" to "ElectricityBillLastMonth",
    "IFYesMotorAplHPNumber" to "MotorCapacityHp",
    "IFYesMotorAplWeeknotworking" to "MachineDowntimeHoursPerWeek",
    "AvgMonthlyExpenditure" to "MonthlyExpenditure",
    "IsBankAccount" to "HasBankAccount",
    "IdentityPanAadhaarLinkedId" to "IdentityDocuments",
    "CurrentlyBusinessOutstandingLoan" to "HasOutstandingLoan",
    "OutstandingLoanAmount" to "LoanOutstandingBalance",
    "LoanTenureInMonth" to "LoanTenureMonths",
    "EMIInstalmentAmountInMonth" to "LoanEmiAmount",
    "EMIFrequencyId" to "LoanEmiFrequency",
    "LoanInterestRateInYear" to "LoanInterestRate",
    "EmiMissedId" to "EmiMissed",
    "ReasonForRejectionId" to "LoanRejectionReasons"
)

interface LeadRepository {
    suspend fun saveDraft(answers: Answers): Any
    suspend fun loadDraft(): Answers?
    suspend fun clearDraft()
    suspend fun saveFinal(answers: Answers, ids: Map<String, Int>, smdJson: String?): Result<TblBeneficiary>
    suspend fun loadFinal(uuid: String): Answers?
    suspend fun sync(b: TblBeneficiary): Result<Unit>
}

class RoomLeadRepository(
    private val app: Application,
    private val repository: Repository,
) : LeadRepository {

    private val draftFile = File(app.filesDir, "lead_baseline_draft.json")
    private fun finalFile(uuid: String) = File(app.filesDir, "lead_final_${uuid.trim()}.json")

    // ---------- file helpers ----------
    private fun writeAnswers(file: File, answers: Answers) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(JSONObject(answers as Map<*, *>).toString())
        if (file.exists()) file.delete()
        if (!tmp.renameTo(file)) {            // rename fail ho to direct likho
            file.writeText(tmp.readText()); tmp.delete()
        }
    }

    private fun readAnswers(file: File): Answers? = try {
        val o = JSONObject(file.readText())
        val m = LinkedHashMap<String, String>()
        o.keys().forEach { k -> m[k] = o.optString(k) }
        m
    } catch (e: Exception) {
        Log.e(TAG, "readAnswers failed for ${file.name}", e)
        null
    }

    // ---------- draft ----------
    override suspend fun saveDraft(answers: Answers) = withContext(Dispatchers.IO) {
        try { writeAnswers(draftFile, answers) } catch (e: Exception) { Log.e(TAG, "saveDraft failed", e) }
    }

    override suspend fun loadDraft(): Answers? = withContext(Dispatchers.IO) {
        if (!draftFile.exists()) null else readAnswers(draftFile)
    }

    override suspend fun clearDraft() = withContext(Dispatchers.IO) { draftFile.delete(); Unit }

    // ---------- edit: saved answers wapas ----------
    override suspend fun loadFinal(uuid: String): Answers? = withContext(Dispatchers.IO) {
        val id = uuid.trim()
        val f = finalFile(id)
        Log.d(TAG, "LOAD uuid=$id exists=${f.exists()} len=${f.length()}")

        // 1) answers file (labels already sahi hain)
        if (f.exists() && f.length() > 0) {
            val a = readAnswers(f)
            Log.d(TAG, "LOAD parsed answers=${a?.size}")
            if (!a.isNullOrEmpty()) return@withContext a
        }

        // 2) Room row se rebuild (ids ViewModel me labels banenge). File NAHI likhni.
        val b = repository.getBeneficiaryById(id)
        Log.d(TAG, "fallback Room row found=${b != null}")
        if (b == null) return@withContext null

        val rebuilt = LeadMapper.toAnswers(b, app)
        Log.d(TAG, "fallback rebuilt answers=${rebuilt.size}")
        rebuilt.takeIf { it.size > 2 }
    }

    // ---------- final submit ----------
    override suspend fun saveFinal(
        answers: Answers, ids: Map<String, Int>, smdJson: String?
    ): Result<TblBeneficiary> = withContext(Dispatchers.IO) {
        runCatching {
            val uuid = (answers["1"] ?: error("Participant ID missing")).trim()
            val photo = importPhoto(uuid, answers["106"])
                ?: error("Couldn't save the photo. Please retake it (Qn 106).")

            // 1) PEHLE answers file (edit isi se khulta hai)
            val photoFile = File(app.getExternalFilesDir(Environment.DIRECTORY_PICTURES), photo)
            val toSave = answers + ("1" to uuid) + ("106" to Uri.fromFile(photoFile).toString())
            writeAnswers(finalFile(uuid), toSave)
            Log.d(TAG, "SAVE uuid=$uuid answers=${toSave.size} file=${finalFile(uuid).absolutePath} len=${finalFile(uuid).length()}")

            // 2) Phir Room row
            val b = LeadMapper.toBeneficiary(answers, ids, photo, versionName())
            repository.saveBeneficery(b)
            Log.d(TAG, "SAVE room row uuid=${b.uuid}")

            smdJson?.let { File(app.filesDir, SmdLeadMapper.fileName(uuid)).writeText(it) }
            b
        }.onFailure { Log.e(TAG, "saveFinal failed", it) }
    }

    private fun importPhoto(uuid: String, uriString: String?): String? {
        if (uriString.isNullOrBlank()) return null
        val dir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return null
        val name = "$uuid.jpg"
        val target = File(dir, name)
        val uri = Uri.parse(uriString)

        if (uri.scheme == "file" && uri.path == target.absolutePath && target.length() > 0) return name
        if (uriString == target.absolutePath && target.length() > 0) return name

        return runCatching {
            app.contentResolver.openInputStream(uri)!!.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            }
            if (target.length() > 0) name else null
        }.getOrNull()
    }

    // ---------- upload ----------
    private fun addExtraKeys(row: JsonObject, b: TblBeneficiary) {
        // Dono naam bhejo: server jo bhi padhta ho
        OLD_KEYS.forEach { (column, old) -> row.get(column)?.let { row.add(old, it) } }

        // Caste ka master nahi hai: text ko Id field me mat bhejo
        if (b.CasteCategory?.toIntOrNull() == null) row.remove("CasteCategoryId")

        val aspirationalId = savedAspirationalId(b)
        row.addProperty("IsAspirationalDistrict", if (aspirationalId != null) "Yes" else "No")
        aspirationalId?.let { row.addProperty("AspirationalDistrictId", it) }
        b.Location?.let { row.addProperty("SiteAddress", it) }
        b.NoofPaidEmployees?.let { row.addProperty("NoofEmployeesRegular", it) }
    }

    /** Final submit ke time master se nikli id (lead_smd_<uuid>.json). File na mile to hardcoded fallback. */
    private fun savedAspirationalId(b: TblBeneficiary): Int? {
        val saved = runCatching {
            JSONObject(File(app.filesDir, SmdLeadMapper.fileName(b.uuid.orEmpty().trim())).readText())
        }.getOrNull() ?: return LeadMasters.aspirationalId(b.districtName)
        return if (saved.isNull("AspirationalDistrictId")) null else saved.optInt("AspirationalDistrictId")
    }

    private fun uploadJson(b: TblBeneficiary): String {
        val root = Gson().toJsonTree(UploadResponse(tbl_Beneficiary = arrayListOf(b))).asJsonObject
        root.entrySet()
            .filter { it.value.isJsonArray }
            .flatMap { it.value.asJsonArray }
            .filter { it.isJsonObject && it.asJsonObject.has("uuid") }
            .forEach { addExtraKeys(it.asJsonObject, b) }
        return root.toString()
    }

    override suspend fun sync(b: TblBeneficiary): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!NetworkUtils.isNetworkAvailable(app)) error("No internet connection.")

            val json = uploadJson(b)
            // Sirf testing ke liye (personal data hai, release se pehle hata dein)
            json.chunked(3000).forEach { Log.d("LeadUpload", it) }

            val response = RetrofitClient.instance.uploadBeneficiaryDataNew(
                AUTH_TOKEN, Prefs.getString("username"), Prefs.getString("password"), versionName(), json
            ).execute()
            if (!response.isSuccessful) error("Server error (HTTP ${response.code()}).")
            val body = response.body() ?: error("Empty response from server.")
            val table = Gson().fromJson(body.message, TableResponse::class.java)
            val ret = table.table.firstOrNull()?.retValue
            if (ret != "Success") error(ret ?: "Data upload failed.")
            repository.updateIsExported(b.uuid!!, 1)

            val photo = b.EnterprisePhotoPath
            if (!photo.isNullOrEmpty()) {
                val file = PersistentImageStore.getFile(app, photo)
                    ?: error("Data uploaded, but the photo file was not found.")
                val base64 = ImageUtils.fileToBase64(file.absolutePath)
                val ir = RetrofitClient.instance.uploadEnterpriseImage(
                    AUTH_TOKEN, ImageUploadModel(versionName(), base64, b.uuid!!, "png")
                ).execute()
                if (!ir.isSuccessful || ir.body().uploadedPath() == null) error("Data uploaded, but image upload failed.")
                repository.updateIsExportedImage(b.uuid!!, 1)
            }
        }
    }

    private fun versionName(): String = try {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName.toString()
    } catch (e: Exception) { "Unknown Version" }
}