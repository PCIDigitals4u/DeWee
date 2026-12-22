package com.pci.dewee.ui.login

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException
import java.util.UUID

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pci.dewee.ui.data.repositry.ConsentRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val GatePurple = Color(0xFF6A1B9A)
private val GateRed = Color(0xFFD00000)
private val GateGreen = Color(0xFF33691E)
private val GateText = Color(0xFF222222)
private val GateMutedText = Color(0xFF666666)
private val GateBg = Color(0xFFF5F5F5)

private val GateOptions = listOf("हाँ", "नहीं", "पूछ के बताएँगे")

// Name me letters, space, '.' aur '/' allowed
private val GateLettersSpace: (Char) -> Boolean =
    { Character.isLetter(it) || it == ' ' || it == '.' || it == '/' }

/**
 * Form khulne se pehle ka sahmati screen.
 *
 * FLOW:
 *  1. Naam bharo + location aane do (address field location se apne aap bharta hai)
 *  2. Record button dabao            -> recording ON, tabhi radio (हाँ/नहीं/...) enable hote hain
 *  3. Radio me "हाँ" chuno (recording chalte waqt)
 *  4. Stop button dabao              -> audio file local me save, radio lock
 *  5. Submit button active hota hai  -> consent + audio path Room (local) me save,
 *                                       aur audio ki copy Downloads/ConsentAudio me save
 */
@Composable
fun ConsentGate(
    state: FormUiState,
    locationStatus: String,
    recordingDenied: Boolean,
    onRetryRecording: () -> Unit,
    onRetryLocation: () -> Unit,
    onNameChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,

    // Repository
    consentRepository: ConsentRepository,

    // User details (FormScreen se aata hai, wahi key jo list query me use hoti hai)
    userId: String,
    createdBy: String,
    version: String,

    onBack: () -> Unit,
    onConsentSaved: () -> Unit,
    typeOfApplication: String = "DEWEE",
    stateId: Int? = null,                // repository.getAllStates().firstOrNull()?.StateId
    referralId: Int? = null,             // referral se aaya ho tabhi, warna null
    onConsentSavedWithId: (String) -> Unit = {}
) {
    val context = LocalContext.current

    var answer by rememberSaveable { mutableStateOf<String?>(null) }

    // Address field (mandatory). Location aane par apne aap bharta hai, user edit kar sakta hai.
    var manualAddress by rememberSaveable { mutableStateOf("") }

    // Location capture hote hi (GPS se aaya readable address) field khali ho to bhar do.
    LaunchedEffect(state.address) {
        if (manualAddress.isBlank() && state.address.isNotBlank()) {
            manualAddress = state.address.take(250)
        }
    }

    val today = remember { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date()) }

    // Geocoder se address na mile (offline) to GPS ke Lat/Lng ko hi address maana jayega.
    val autoAddress = remember(state.address, state.latitude, state.longitude) {
        state.address.trim().ifBlank {
            if (state.latitude.isNotBlank() && state.longitude.isNotBlank())
                "Lat: ${state.latitude}, Lng: ${state.longitude}"
            else ""
        }
    }

    var audioRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var isAudioRecording by remember { mutableStateOf(false) }
    var audioFilePath by remember { mutableStateOf<String?>(null) }
    var audioSaved by remember { mutableStateOf(false) }
    var audioMessage by remember { mutableStateOf<String?>(null) }
    var localSaveMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var localSaveIsError by rememberSaveable { mutableStateOf(false) }

    fun startAudioRecording() {
        try {
            val folder = File(context.filesDir, "consent_audio")
            if (!folder.exists() && !folder.mkdirs()) {
                throw IOException("Audio folder create nahi ho paya")
            }

            // Purani (re-record se pehle wali) file delete karo
            audioFilePath?.let { File(it).delete() }
            audioFilePath = null
            audioSaved = false
            // Nayi recording me radio dobara recording ke dauran hi chunna hoga
            answer = null
            localSaveMessage = null

            val audioFile = File(folder, "consent_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(128000)
            recorder.setAudioSamplingRate(44100)
            recorder.setOutputFile(audioFile.absolutePath)
            recorder.prepare()
            recorder.start()

            audioRecorder = recorder
            audioFilePath = audioFile.absolutePath
            isAudioRecording = true
            audioMessage = "ऑडियो रिकॉर्डिंग चालू है"
        } catch (e: Exception) {
            audioRecorder?.release()
            audioRecorder = null
            isAudioRecording = false
            audioMessage = "रिकॉर्डिंग शुरू नहीं हुई: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    fun stopAudioRecording(): String? {
        val recorder = audioRecorder ?: return audioFilePath
        return try {
            recorder.stop()
            val savedFile = audioFilePath?.let(::File)
            if (savedFile != null && savedFile.exists() && savedFile.length() > 0L) {
                audioSaved = true
                savedFile.absolutePath
            } else {
                audioSaved = false
                audioMessage = "ऑडियो फ़ाइल सेव नहीं हुई। दोबारा रिकॉर्ड करें।"
                null
            }
        } catch (e: Exception) {
            // Bahut chhoti recording par stop() exception deta hai
            audioSaved = false
            audioFilePath?.let { File(it).delete() }
            audioFilePath = null
            audioMessage = "ऑडियो सेव नहीं हो पाया: ${e.localizedMessage ?: "Recording error"}"
            null
        } finally {
            recorder.reset()
            recorder.release()
            audioRecorder = null
            isAudioRecording = false
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startAudioRecording()
        else audioMessage = "माइक्रोफोन की अनुमति नहीं मिली।"
    }

    val coroutineScope = rememberCoroutineScope()
    var isSavingRoom by rememberSaveable { mutableStateOf(false) }
    var roomSaveCompleted by rememberSaveable { mutableStateOf(false) }

    /* fun saveConsentToRoom() {
         if (isAudioRecording || !audioSaved || audioFilePath.isNullOrBlank()) {
             localSaveIsError = true
             localSaveMessage = "पहले रिकॉर्डिंग के दौरान सहमति चुनें, फिर Stop करके रिकॉर्डिंग सेव होने दें।"
             return
         }
         if (answer != "हाँ" || state.nameOfOwnerConcent.isBlank() ||
             manualAddress.isBlank() || autoAddress.isBlank()
         ) {
             localSaveIsError = true
             localSaveMessage = "कृपया सहमति, लाभार्थी का नाम और पता भरें, और लोकेशन आने तक इंतज़ार करें।"
             return
         }

         val audioPath = audioFilePath ?: return
         isSavingRoom = true
         localSaveMessage = null
         coroutineScope.launch {
             try {
                 val location = consentRepository.getCurrentLocation(context)

                 if (location == null) {
                     localSaveIsError = true
                     localSaveMessage = "GPS location प्राप्त नहीं हुई। कृपया Location दोबारा चालू करें।"
                     return@launch
                 }

                 // Audio ki copy Downloads/ConsentAudio me save karo
                 val downloadsName = withContext(Dispatchers.IO) {
                     copyAudioToDownloads(context, File(audioPath))
                 }

                 consentRepository.saveConsent(
                     uuid = UUID.randomUUID().toString(),
                     userId = userId,                       // list query wali hi key
                     leadName = state.nameOfOwnerConcent.trim(),
                     address = manualAddress.trim(),        // form ke Site Address me yahi jayega
                     isConsentStatus = consentStatusCode(answer),
                     recordingPath = audioPath,
                     locationAuto = state.locationText.ifBlank {
                         locationStatus
                     },
                     latitude = location.latitude.toString(),
                     longitude = location.longitude.toString(),
                     version = version,
                     createdBy = createdBy
                 )

                 roomSaveCompleted = true
                 localSaveIsError = false
                 localSaveMessage = if (downloadsName != null)
                     "Consent सेव हो गया। ऑडियो Downloads/ConsentAudio/$downloadsName में सेव हुआ।"
                 else
                     "Consent सेव हो गया, पर ऑडियो Downloads में कॉपी नहीं हो पाया।"

                 // Consent local me save ho gaya -> FormScreen ko batao, form khul jayega
                 onConsentSaved()

             } catch (e: Exception) {
                 localSaveIsError = true
                 localSaveMessage =
                     "Room Database में सेव नहीं हुआ: ${e.localizedMessage ?: "Unknown error"}"

             } finally {
                 isSavingRoom = false
             }
         }
     }*/
    fun saveConsentToRoom() {
        if (isAudioRecording || !audioSaved || audioFilePath.isNullOrBlank()) {
            localSaveIsError = true
            localSaveMessage = "पहले रिकॉर्डिंग के दौरान सहमति चुनें, फिर Stop करके रिकॉर्डिंग सेव होने दें।"
            return
        }
        if (answer != "हाँ" || state.nameOfOwnerConcent.isBlank() ||
            manualAddress.isBlank() || autoAddress.isBlank()
        ) {
            localSaveIsError = true
            localSaveMessage = "कृपया सहमति, लाभार्थी का नाम और पता भरें, और लोकेशन आने तक इंतज़ार करें।"
            return
        }

        val audioPath = audioFilePath ?: return
        isSavingRoom = true
        localSaveMessage = null
        coroutineScope.launch {
            try {
                val location = consentRepository.getCurrentLocation(context)
                if (location == null) {
                    localSaveIsError = true
                    localSaveMessage = "GPS location प्राप्त नहीं हुई। कृपया Location दोबारा चालू करें।"
                    return@launch
                }

                val downloadsName = withContext(Dispatchers.IO) {
                    copyAudioToDownloads(context, File(audioPath))
                }

                val newUuid = UUID.randomUUID().toString()
                consentRepository.saveConsent(
                    uuid = newUuid,
                    userId = userId,
                    leadName = state.nameOfOwnerConcent.trim(),
                    address = manualAddress.trim(),
                    isConsentStatus = consentStatusCode(answer),
                    recordingPath = audioPath,
                    locationAuto = state.locationText.ifBlank { locationStatus },
                    latitude = location.latitude.toString(),
                    longitude = location.longitude.toString(),
                    version = version,
                    createdBy = createdBy,
                    typeOfApplication = typeOfApplication,
                    stateId = stateId,
                    referralId = referralId
                )

                roomSaveCompleted = true
                localSaveIsError = false
                localSaveMessage = if (downloadsName != null)
                    "Consent सेव हो गया। ऑडियो Downloads/ConsentAudio/$downloadsName में सेव हुआ।"
                else
                    "Consent सेव हो गया, पर ऑडियो Downloads में कॉपी नहीं हो पाया।"

                onConsentSaved()
                onConsentSavedWithId(newUuid)

            } catch (e: Exception) {
                localSaveIsError = true
                localSaveMessage =
                    "Room Database में सेव नहीं हुआ: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                isSavingRoom = false
            }
        }
    }

    // Screen band hone / back dabane par recorder release karo.
    DisposableEffect(Unit) {
        onDispose {
            try {
                audioRecorder?.let { r ->
                    if (isAudioRecording) {
                        try {
                            r.stop()
                        } catch (_: Exception) {
                        }
                        audioFilePath?.let { File(it).delete() }
                    }
                    r.reset()
                    r.release()
                }
            } catch (_: Exception) {
            }
            audioRecorder = null
            isAudioRecording = false
        }
    }

    val investigator = state.investigatorName.trim().ifBlank { "__________" }
    val nameShown = state.nameOfOwnerConcent.trim().ifEmpty { "__________" }

    val missingRequired = remember(state.nameOfOwnerConcent, manualAddress, autoAddress) {
        buildList {
            if (state.nameOfOwnerConcent.isBlank()) add("लाभार्थी का नाम")
            if (manualAddress.isBlank()) add("पता")
            if (autoAddress.isBlank()) add("लोकेशन (इंतज़ार करें)")
        }
    }

    val canStartRecording = missingRequired.isEmpty()

    // Radio tabhi chun sakte hain jab recording chal rahi ho.
    val radioEnabled = !state.consentSubmitting && isAudioRecording

    // Submit tabhi active hoga jab recording stop hokar save ho chuki ho aur "हाँ" chuna ho.
    val canSubmit = answer == "हाँ" &&
            missingRequired.isEmpty() &&
            audioSaved &&
            !isAudioRecording &&
            !state.consentSubmitting &&
            !isSavingRoom &&
            !roomSaveCompleted

    BackHandler(enabled = !state.consentSubmitting) { onBack() }

    Scaffold(
        containerColor = GateBg,
        contentWindowInsets = WindowInsets(0)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // ---- Header ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GatePurple)
                    .statusBarsPadding()
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    enabled = !state.consentSubmitting,
                    modifier = Modifier.testTag("consent_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = "सहमति प्रपत्र (Consent)",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // ---- Body ----
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                // Location
                Text(
                    text = state.locationText.ifBlank {
                        locationStatus.ifBlank { "लोकेशन खोजी जा रही है…" }
                    },
                    color = GateGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .background(Color(0xFFDFFFD6), RoundedCornerShape(6.dp))
                        .clickable(enabled = state.locationText.isBlank()) { onRetryLocation() }
                        .padding(10.dp)
                        .testTag("consent_location_banner")
                )

                Spacer(Modifier.height(12.dp))

                GateSection(
                    "प्रस्तावना",
                    "नमस्कार। मेरा नाम $investigator है। मैं पीसीआई इंडिया (PCI India) की ओर से " +
                            "देवी/समृद्धि परियोजना से जुड़ा/जुड़ी हूँ। मैं आपसे महिला प्रधान उद्यमियों के " +
                            "व्यवसाय, उनकी वित्तीय आवश्यकताओं और पूंजी की उपलब्धता से जुड़े विषयों पर बातचीत " +
                            "करना चाहता/चाहती हूँ। क्या आप इसके लिए अपना कुछ समय दे सकती हैं?"
                )
                GateSection(
                    "उद्देश्य",
                    "इस बातचीत का उद्देश्य महिला उद्यमियों के अनुभवों, वित्तीय आवश्यकताओं और चुनौतियों को " +
                            "समझना है। आपके सुझावों और अनुभवों से हमारी सेवाओं को बेहतर बनाने तथा महिला " +
                            "उद्यमियों के लिए उपयुक्त सहायता विकसित करने में मदद मिलेगी।"
                )
                GateSection(
                    "प्रक्रिया",
                    "आपके द्वारा साझा किए गए उत्तरों को हम दर्ज करेंगे, ताकि आपके विचारों और अनुभवों को बेहतर " +
                            "ढंग से समझा जा सके। आगे बढ़ने से पहले हम एक बार आपसे पुष्टि करना चाहते हैं कि यह " +
                            "समय बातचीत हेतु सही है।"
                )
                GateSection(
                    "आपके अधिकार",
                    "यदि आप असहज महसूस करते हैं या किसी प्रश्न का उत्तर नहीं देना चाहते हैं, तो आप किसी भी " +
                            "समय रुक सकते हैं। आपकी अनुमति के बिना आपकी व्यक्तिगत जानकारी साझा नहीं की जाएगी।"
                )
                GateSection(
                    "आपकी जानकारी का संग्रहण और उसे सुरक्षित रखना",
                    "आपकी जानकारी का उपयोग केवल कार्यक्रम के उद्देश्यों और सेवाओं में सुधार के लिए किया " +
                            "जाएगा। इसे गोपनीय एवं सुरक्षित रखा जाएगा और आवश्यकता समाप्त होने पर प्रक्रिया के " +
                            "अनुसार हटा दिया जाएगा।"
                )
                GateSection(
                    "दस्तावेज़ीकरण",
                    "मैं, $nameShown (नाम), सहमति देता/देती हूँ कि इस बातचीत में " +
                            "मेरे द्वारा साझा किए गए उत्तरों को कार्यक्रम के निर्धारित उद्देश्यों के लिए दर्ज एवं " +
                            "सुरक्षित रखा जा सकता है। मैं समझता/समझती हूँ कि मुझे किसी भी समय बातचीत रोकने या " +
                            "अपनी जानकारी हटाने का अनुरोध करने का अधिकार है।"
                )

                // ---- Beneficiary details ----
                GateField(
                    label = "लाभार्थी का नाम (Beneficiary Name) *",
                    value = state.nameOfOwnerConcent,
                    modifier = Modifier.testTag("consent_name_field")
                ) {
                    onNameChange(it.filter(GateLettersSpace).take(60))
                }

                // Address: location se auto-fill, mandatory, editable.
                GateField(
                    label = "पता (Address) *",
                    value = manualAddress,
                    singleLine = false,
                    minLines = 2,
                    modifier = Modifier.testTag("consent_manual_address_field")
                ) {
                    manualAddress = it.take(250)
                }

                Spacer(Modifier.height(10.dp))

                // ---- Audio recording controls (pehle recording, phir radio) ----
                Text(
                    text = "ऑडियो रिकॉर्डिंग",
                    color = GatePurple,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        audioSaved && answer == "हाँ" ->
                            "ऑडियो रिकॉर्डिंग सेव हो गई है। अब Submit कर सकते हैं।"
                        audioSaved ->
                            "रिकॉर्डिंग सेव हो गई, पर सहमति \"हाँ\" नहीं चुनी गई। दोबारा रिकॉर्ड करें।"
                        isAudioRecording ->
                            "रिकॉर्डिंग चालू है। अब नीचे सहमति चुनें, फिर Stop बटन दबाएँ।"
                        !canStartRecording ->
                            "रिकॉर्डिंग शुरू करने के लिए पहले नाम, पता भरें और लोकेशन आने दें।"
                        else ->
                            "पहले ऑडियो रिकॉर्डिंग शुरू करें, फिर सहमति चुनें, फिर Stop करें। Submit इसके बाद ही खुलेगा।"
                    },
                    color = GateText,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                )
                Button(
                    onClick = {
                        if (isAudioRecording) {
                            val answeredYes = answer == "हाँ"
                            val answeredNothing = answer == null
                            val savedPath = stopAudioRecording()

                            // "हाँ" ke bina file rakhne ka koi matlab nahi -> delete
                            if (savedPath != null && !answeredYes) {
                                File(savedPath).delete()
                                audioFilePath = null
                                audioSaved = false
                            }

                            audioMessage = when {
                                savedPath == null -> "रिकॉर्डिंग सेव नहीं हो पाई। दोबारा रिकॉर्ड करें।"
                                answeredNothing -> "आपने सहमति नहीं चुनी। दोबारा रिकॉर्ड करके सहमति चुनें।"
                                !answeredYes -> "सहमति \"हाँ\" नहीं है, इसलिए Submit नहीं होगा।"
                                else -> "ऑडियो रिकॉर्डिंग सेव हो गई।"
                            }
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) startAudioRecording()
                            else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    enabled = !state.consentSubmitting &&
                            !isSavingRoom &&
                            !roomSaveCompleted &&
                            (isAudioRecording || canStartRecording),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("consent_record_button")
                ) {
                    Text(
                        if (isAudioRecording) "■ रिकॉर्डिंग बंद करें"
                        else if (audioSaved) "● दोबारा रिकॉर्ड करें"
                        else "● ऑडियो रिकॉर्डिंग शुरू करें"
                    )
                }
                audioMessage?.let {
                    Text(it, color = GateGreen, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }

                Spacer(Modifier.height(14.dp))

                // ---- Consent question (sirf recording chalte waqt enabled) ----
                Text(
                    text = "क्या आप इस कार्यक्रम में भाग लेने और अपने उत्तरों को दर्ज किए जाने की सहमति देती हैं? *",
                    color = GateText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Column(modifier = Modifier.selectableGroup()) {
                    GateOptions.forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = answer == option,
                                    enabled = radioEnabled,
                                    role = Role.RadioButton,
                                    onClick = { answer = option }
                                )
                        ) {
                            RadioButton(
                                selected = answer == option,
                                onClick = null,
                                enabled = radioEnabled,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = GatePurple,
                                    unselectedColor = GateMutedText
                                ),
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                option,
                                color = if (radioEnabled || answer == option) GateText else GateMutedText,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
                when {
                    answer != null && answer != "हाँ" -> Text(
                        text = "सहमति (हाँ) के बिना फ़ॉर्म आगे नहीं भरा जा सकता।",
                        color = GateRed,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    !isAudioRecording && answer == null && missingRequired.isNotEmpty() -> Text(
                        text = "कृपया पहले भरें: ${missingRequired.joinToString(", ")}",
                        color = GateRed,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    !isAudioRecording && answer == null -> Text(
                        text = "पहले ऑडियो रिकॉर्डिंग शुरू करें, फिर सहमति चुनें।",
                        color = GateMutedText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                localSaveMessage?.let {
                    Text(
                        it,
                        color = if (localSaveIsError) GateRed else GateGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("जांचकर्ता: $investigator", color = GateText, fontSize = 13.sp)
                Text("तारीख: $today", color = GateText, fontSize = 13.sp)

                state.consentError?.let {
                    Text(
                        text = it,
                        color = GateRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            // ---- Submit ----
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .navigationBarsPadding()
                    .padding(12.dp)
            ) {
                Button(
                    onClick = { saveConsentToRoom() },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GatePurple,
                        contentColor = Color.White,
                        disabledContainerColor = GatePurple.copy(alpha = 0.35f),
                        disabledContentColor = Color.White.copy(alpha = 0.8f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("consent_submit_button")
                ) {
                    if (state.consentSubmitting || isSavingRoom) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Text("  सेव हो रहा है… कृपया इंतज़ार करें", color = Color.White)
                    } else {
                        Text(if (roomSaveCompleted) "सेव हो गया" else "सहमति जमा करें")
                    }
                }
                Text(
                    text = "रिकॉर्डिंग के दौरान \"हाँ\" चुनकर Stop करने के बाद ही Submit बटन सक्रिय होगा।",
                    color = GateText,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Local helpers
// ---------------------------------------------------------------------------

/**
 * Consent audio ki copy public Downloads/ConsentAudio me save karta hai.
 * Success par file ka naam return karta hai, fail par null.
 */
private fun copyAudioToDownloads(context: Context, source: File): String? {
    if (!source.exists()) return null
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val fileName = "consent_audio_$stamp.m4a"

    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "audio/mp4")
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/ConsentAudio"
                )
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return null

            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { it.copyTo(out) }
            } ?: return null

            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            fileName
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "ConsentAudio"
            )
            if (!dir.exists() && !dir.mkdirs()) return null
            source.copyTo(File(dir, fileName), overwrite = true)
            fileName
        }
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun GateSection(title: String, body: String) {
    Text(title, color = GatePurple, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    Text(
        text = body,
        color = GateText,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
    )
}

@Composable
private fun GateLabel(text: String) {
    Text(
        text = text,
        color = GateText,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun GateField(
    label: String,
    value: String,
    singleLine: Boolean = true,
    minLines: Int = 1,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = if (singleLine) 1 else 4,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = GateText,
            unfocusedTextColor = GateText,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = GatePurple,
            unfocusedBorderColor = GatePurple.copy(alpha = 0.6f),
            focusedLabelColor = GatePurple,
            unfocusedLabelColor = GateMutedText,
            cursorColor = GatePurple
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    )
}

@Composable
private fun GateBox(text: String, enabled: Boolean = true, isPlaceholder: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .background(if (enabled) Color.White else Color(0xFFEEEEEE), RoundedCornerShape(6.dp))
            .border(1.dp, Color(0xFFCCCCCC), RoundedCornerShape(6.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            color = if (isPlaceholder) GateMutedText else GateText,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun consentStatusCode(answer: String?): Int = when (answer) {
    "हाँ" -> 1
    "नहीं" -> 2
    "पूछ के बताएँगे" -> 3
    else -> 0
}

@Composable
private fun GateSelect(
    value: String,
    placeholder: String,
    options: List<Pair<Int, String>>,
    onSelected: (Int, String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val displayText = value.ifBlank { placeholder }
    GateBox(
        text = displayText,
        enabled = options.isNotEmpty(),
        isPlaceholder = value.isBlank()
    ) {
        open = true
    }
    if (open) {
        var query by remember { mutableStateOf("") }
        val shown = remember(options, query) {
            options.sortedBy { it.second.lowercase() }
                .filter { query.isBlank() || it.second.contains(query.trim(), ignoreCase = true) }
        }
        Dialog(onDismissRequest = { open = false }) {
            Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
                Column(modifier = Modifier.padding(12.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search / खोजें", color = GateMutedText) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = GateMutedText
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = GateText,
                            unfocusedTextColor = GateText,
                            focusedBorderColor = GatePurple,
                            unfocusedBorderColor = GatePurple.copy(alpha = 0.6f),
                            cursorColor = GatePurple
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    if (shown.isEmpty()) {
                        Text(
                            text = "No results found",
                            color = GateText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 350.dp)) {
                            items(shown, key = { it.first }) { (id, label) ->
                                Text(
                                    text = label,
                                    color = GateText,
                                    fontSize = 15.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            onSelected(id, label)
                                            open = false
                                        }
                                        .padding(horizontal = 8.dp, vertical = 12.dp)
                                )
                                HorizontalDivider(color = Color(0xFFEEEEEE))
                            }
                        }
                    }
                }
            }
        }
    }
}