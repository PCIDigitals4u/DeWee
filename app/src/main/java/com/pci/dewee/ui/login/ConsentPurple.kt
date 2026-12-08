package com.pci.dewee.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ConsentPurple = Color(0xFF6A1B9A)
private val ConsentRed = Color(0xFFFF0000)
private val ConsentText = Color(0xFF222222)

private val ConsentOptions = listOf("हाँ", "नहीं", "पूछ के बताएँगे")

private val ConsentLettersSpace: (Char) -> Boolean =
    { it in 'a'..'z' || it in 'A'..'Z' || it == ' ' }

/**
 * Form khulte hi dikhne wala sahmati popup.
 * - Bahar tap / back se band nahi hota.
 * - Jab tak "हाँ" + naam + sthaan na ho, "सहमति दें" button disabled rehta hai.
 * - "वापस जाएँ" -> onDecline (form band).
 */
@Composable
fun ConsentDialog(
    investigatorName: String,          // user table se (logged-in jaanchkarta)
    initialName: String,
    initialPlace: String,
    onAccepted: (name: String, place: String) -> Unit,
    onDecline: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var place by remember(initialPlace) { mutableStateOf(initialPlace) }
    var answer by remember { mutableStateOf<String?>(null) }

    val investigator = investigatorName.trim().ifBlank { "__________" }
    val today = remember { SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date()) }

    val nameShown = name.trim().ifEmpty { "__________" }
    val placeShown = place.trim().ifEmpty { "__________" }
    val canAccept = answer == "हाँ" && name.isNotBlank() && place.isNotBlank()

    Dialog(
        onDismissRequest = { /* band nahi hoga */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
        ) {
            Column {
                // ---- Header ----
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(ConsentPurple),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        "सहमति प्रपत्र",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 14.dp)
                    )
                }

                // ---- Scrollable body ----
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp)
                ) {
                    ConsentSection(
                        "प्रस्तावना",
                        "नमस्कार। मेरा नाम $investigator है। मैं पीसीआई इंडिया (PCI India) की ओर से " +
                                "देवी/समृद्धि परियोजना से जुड़ा/जुड़ी हूँ। मैं आपसे महिला प्रधान उद्यमियों के " +
                                "व्यवसाय, उनकी वित्तीय आवश्यकताओं और पूंजी की उपलब्धता से जुड़े विषयों पर बातचीत " +
                                "करना चाहता/चाहती हूँ। क्या आप इसके लिए अपना कुछ समय दे सकती हैं?"
                    )
                    ConsentSection(
                        "उद्देश्य",
                        "इस बातचीत का उद्देश्य महिला उद्यमियों के अनुभवों, वित्तीय आवश्यकताओं और चुनौतियों को " +
                                "समझना है। आपके सुझावों और अनुभवों से हमारी सेवाओं को बेहतर बनाने तथा महिला " +
                                "उद्यमियों के लिए उपयुक्त सहायता विकसित करने में मदद मिलेगी।"
                    )
                    ConsentSection(
                        "प्रक्रिया",
                        "आपके द्वारा साझा किए गए उत्तरों को हम दर्ज करेंगे, ताकि आपके विचारों और अनुभवों को बेहतर " +
                                "ढंग से समझा जा सके। आगे बढ़ने से पहले हम एक बार आपसे पुष्टि करना चाहते हैं कि यह " +
                                "समय बातचीत हेतु सही है।"
                    )
                    ConsentSection(
                        "आपके अधिकार",
                        "यदि आप असहज महसूस करते हैं या किसी प्रश्न का उत्तर नहीं देना चाहते हैं, तो आप किसी भी " +
                                "समय रुक सकते हैं। आपकी अनुमति के बिना आपकी व्यक्तिगत जानकारी साझा नहीं की जाएगी।"
                    )
                    ConsentSection(
                        "आपकी जानकारी का संग्रहण और उसे सुरक्षित रखना",
                        "आपकी जानकारी का उपयोग केवल कार्यक्रम के उद्देश्यों और सेवाओं में सुधार के लिए किया " +
                                "जाएगा। इसे गोपनीय एवं सुरक्षित रखा जाएगा और आवश्यकता समाप्त होने पर प्रक्रिया के " +
                                "अनुसार हटा दिया जाएगा।"
                    )
                    ConsentSection(
                        "दस्तावेज़ीकरण",
                        "मैं, $nameShown (नाम), निवासी $placeShown (स्थान), सहमति देता/देती हूँ कि इस बातचीत में " +
                                "मेरे द्वारा साझा किए गए उत्तरों को कार्यक्रम के निर्धारित उद्देश्यों के लिए दर्ज एवं " +
                                "सुरक्षित रखा जा सकता है। मैं समझता/समझती हूँ कि मुझे किसी भी समय बातचीत रोकने या " +
                                "अपनी जानकारी हटाने का अनुरोध करने का अधिकार है।"
                    )

                    Spacer(Modifier.height(6.dp))

                    // ---- Beneficiary details (consent me naam isi se aata hai) ----
                    ConsentField(
                        label = "हितग्राही का नाम (Beneficiary Name) *",
                        value = name,
                        onChange = { name = it.filter(ConsentLettersSpace).take(60) }
                    )
                    ConsentField(
                        label = "निवासी / स्थान (गांव) *",
                        value = place,
                        onChange = { place = it.filter(ConsentLettersSpace).take(60) }
                    )

                    Spacer(Modifier.height(10.dp))

                    // ---- Question ----
                    Text(
                        "क्या आप इस कार्यक्रम में भाग लेने और अपने उत्तरों को दर्ज किए जाने की सहमति देती हैं? *",
                        color = ConsentText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    ConsentOptions.forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { answer = option }
                        ) {
                            RadioButton(selected = answer == option, onClick = { answer = option })
                            Text(option, color = ConsentText, fontSize = 15.sp)
                        }
                    }
                    if (answer != null && answer != "हाँ") {
                        Text(
                            "सहमति (हाँ) के बिना फ़ॉर्म आगे नहीं भरा जा सकता।",
                            color = ConsentRed,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        "जांचकर्ता का नाम एवं हस्ताक्षर: $investigator",
                        color = ConsentText,
                        fontSize = 13.sp
                    )
                    Text("तारीख: $today", color = ConsentText, fontSize = 13.sp)
                }

                // ---- Buttons ----
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDecline,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("वापस जाएँ", color = ConsentPurple) }

                    Button(
                        onClick = { onAccepted(name.trim(), place.trim()) },
                        enabled = canAccept,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ConsentPurple,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    ) { Text("सहमति दें") }
                }
            }
        }
    }
}

@Composable
private fun ConsentSection(title: String, body: String) {
    Text(title, color = ConsentPurple, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    Text(
        body,
        color = ConsentText,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
    )
}

@Composable
private fun ConsentField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ConsentPurple,
            unfocusedBorderColor = ConsentPurple.copy(alpha = 0.6f),
            focusedLabelColor = ConsentPurple,
            cursorColor = ConsentPurple
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    )
}