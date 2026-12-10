package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.app.Application
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Same flow as the Lead form:
 *  - while filling : draft in a local file (nothing in Room, nothing on server)
 *  - Final Submit  : row in Room (isExported = 0), then [uploader] (if given).
 *
 * [uploader] gets the new record's uuid; load the row with FollowUpDao.*ByUuid(), call your API,
 * then mark it exported with FollowUpDao.mark*Exported().
 */
abstract class BaseFollowUpRepository(
    protected val app: Application,
    draftName: String,
    private val uploader: (suspend (recordUuid: String) -> Result<Unit>)?,
) : FollowUpRepository {

    private val draftFile = File(app.filesDir, "$draftName.json")

    override suspend fun saveDraft(a: Answers) = withContext(Dispatchers.IO) {
        draftFile.writeText(JSONObject(a as Map<*, *>).toString())
    }

    override suspend fun loadDraft(): Answers? = withContext(Dispatchers.IO) {
        if (!draftFile.exists()) return@withContext null
        runCatching {
            val o = JSONObject(draftFile.readText())
            o.keys().asSequence().associateWith { o.getString(it) }
        }.getOrNull()
    }

    override suspend fun clearDraft() = withContext(Dispatchers.IO) { draftFile.delete(); Unit }

    override suspend fun sync(uuid: String): Result<Unit> =
        uploader?.invoke(uuid) ?: Result.failure(IllegalStateException("Upload for this form is not connected yet."))

    /** Camera photo (FileProvider uri) -> app Pictures folder as <name>.jpg. Returns the file name. */
    protected fun importPhoto(name: String, uriString: String?): String? {
        if (uriString.isNullOrBlank()) return null
        val dir = app.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return null
        val fileName = "$name.jpg"
        val target = File(dir, fileName)
        return runCatching {
            app.contentResolver.openInputStream(Uri.parse(uriString))!!.use { i ->
                target.outputStream().use { o -> i.copyTo(o) }
            }
            if (target.length() > 0) fileName else null
        }.getOrNull()
    }
}

class PostExpansionRepository(
    app: Application,
    private val dao: FollowUpDao,
    private val beneficiaryUuid: String,
    uploader: (suspend (String) -> Result<Unit>)?,
) : BaseFollowUpRepository(app, "draft_post_expansion_$beneficiaryUuid", uploader) {

    override suspend fun saveFinal(a: Answers): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val uuid = UUID.randomUUID().toString()
            val image = importPhoto("${uuid}_expansion", a["36"])
                ?: error("Couldn't save the photo. Please retake it (Qn 36).")
            dao.insertPostExpansion(PostExpansionMapper.toEntity(a, beneficiaryUuid, uuid, image))
            uuid
        }
    }
}

class AfterSixMonthsRepository(
    app: Application,
    private val dao: FollowUpDao,
    private val beneficiaryUuid: String,
    uploader: (suspend (String) -> Result<Unit>)?,
) : BaseFollowUpRepository(app, "draft_after_six_months_$beneficiaryUuid", uploader) {

    override suspend fun saveFinal(a: Answers): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val uuid = UUID.randomUUID().toString()
            dao.insertAfterSixMonths(AfterSixMonthsMapper.toEntity(a, beneficiaryUuid, uuid))
            uuid
        }
    }
}