package com.pci.dewee.ui.refral

import android.content.Intent
import com.pci.dewee.ui.login.benifisheryFormSamrifhi.Answers

/** Answers me referral ki id isi key se rehti hai (draft, edit aur upload tak). */
const val REFERRAL_KEY = "referral_id"
/** Referral ka Site Address. Ye ho to Qn 8 me yahi rehta hai, GPS ka address alag key me. */
const val REFERRAL_ADDRESS_KEY = "referral_address"
const val GPS_ADDRESS_KEY = "gps_address"
private const val EXTRA_LEAD_PRESET = "smdLeadPreset"

/** Referral ka data -> lead form me pehle se bhare jawab (key = Qn no.). */
fun Intent.putLeadPreset(
    referralId: Int, ownerName: String?, mobile: String?,
    district: String?, block: String?, enterpriseType: String?, address: String?
): Intent {
    val preset = HashMap<String, String>()
    fun put(k: String, v: String?) { if (!v.isNullOrBlank()) preset[k] = v.trim() }
    if (referralId > 0) preset[REFERRAL_KEY] = referralId.toString()
    put("10", ownerName); put("13", mobile)
    put("3", district); put("5", block); put("26", enterpriseType)
    put("8", address?.take(200)); put(REFERRAL_ADDRESS_KEY, address?.take(200))
    return putExtra(EXTRA_LEAD_PRESET, preset)
}

/** Referral se na aaye ho to khali. */
fun Intent.leadPreset(): Answers {
    @Suppress("DEPRECATION")
    val raw = getSerializableExtra(EXTRA_LEAD_PRESET) as? Map<*, *> ?: return emptyMap()
    return raw.entries.associate { it.key.toString() to it.value.toString() }
}

/** Lead save ho gaya: isi Activity me agla lead usi referral se na jude. */
fun Intent.clearLeadPreset() = removeExtra(EXTRA_LEAD_PRESET)