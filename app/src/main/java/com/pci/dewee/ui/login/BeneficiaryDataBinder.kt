package com.pci.dewee.ui.login

import android.util.Log
import android.view.View
import android.widget.EditText

import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.pci.dewee.R
import com.pixplicity.easyprefs.library.Prefs
import org.json.JSONArray
import org.json.JSONObject

/**
 * Bind API Data to Form Fields
 * This class handles binding the JSON API response to Android form elements
 */
class BeneficiaryDataBinder(
    private val activity: AppCompatActivity,
    private val selectedLanguage: String
) {

    private val fieldMappings = mapOf(
        "StateId" to R.id.tvStateLabel,
        "DistrictId" to R.id.tvDistrictLabel,
        "BlockId" to R.id.tvBlockLabel,
        "GPId" to R.id.tvGPLabel,
        "Village" to R.id.villageLayout,
        "SHGMember" to R.id.labelMemberofshg,
        "CLF" to R.id.clfLayout,
        "NameofSHG" to R.id.shgLayout,
        "YearOfSHG" to R.id.shgYearLayout,
        "SHGReceivedRFFund" to R.id.SHGReceivedRFFundlayout,
        "BankLinkageDone" to R.id.BankLinkageDoneLayout,
        "NameofSHGMember" to R.id.nameofshgmemberLayout,
        "NameofEnterprise" to R.id.nameofenterpriseLayout,
        "TypeofEnterpriseBusinId" to R.id.TypeofEnterpriseBusinIdlayout,
        "EnterpriseBusinId_other" to R.id.layoutenterprseother,
        "EnterpriseCategory" to R.id.EnterpriseCategoryLayout,
        "EnterpriseCategoryOther" to R.id.layoutEnterpriseCategoryOther,
        "NameofEnterpriseOwner" to R.id.nameofownerLayout,
        "EnterpriseOwner_Gender" to R.id.EnterpriseOwner_GenderLayout,
        "DOB" to R.id.dobLayout,
        "NameofGuardian" to R.id.nameofgardiyanLayout,
        "Guardian_Gender" to R.id.radioGenderGardianLayout,
        "PrimaryMobileNo" to R.id.primarymobilenoLayout,
        "AlternateMobileNo" to R.id.alternatemobilenoLayout,
        "WhatsAppMobileNo" to R.id.whatspmobilelayout,
        "Pincode" to R.id.pincodeLayout,
        "CategoryBusinessInstallationId" to R.id.buisnesscategorylayout,
        "SpaceAvailableId" to R.id.SpaceAvailableIdLayout,
        "SpaceAvailable_Area" to R.id.spaceAvalibleAreaLayout,
        "NatureofSpaceId" to R.id.NatureofSpaceIdLayout,
        "NatureofSpace_other" to R.id.layoutnatureofspaceother,
        "YNGridconnection" to R.id.YNGridconnectionLayout,
        "YNDieselGenerator" to R.id.YNDieselGeneratorLayout,
        "DGYesAverageDailyHours" to R.id.layoutDiselSet,
        "DGCapacity" to R.id.layoutCapacityDiesel,
        "DGAverageExpense" to R.id.layoutAvrageDiesel,
        "YNMotorAppliances" to R.id.YNMotorAppliancesLayout,
        "IfYesTypeofMotor" to R.id.layoutTypeOfMotor,
        "YNGovtSchemessubsidy" to R.id.YNGovtSchemessubsidyLayout,
        "YesNameofscheme" to R.id.tilSchemeName,
        "SolarInstallationId" to R.id.soloarinstallanLayout,
        "YNFinancialSupport" to R.id.finicialSupportLayout,
        "RegisterDate" to R.id.registrainLayout,

        // 🔥 add all fields here
    )

    fun bindDataToForm(jsonArray: JSONArray) {

        val dataMap = mutableMapOf<String, JSONObject>()

        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            val key = obj.keys().next()
            dataMap[key] = obj.getJSONObject(key)
        }

        fieldMappings.forEach { (key, viewId) ->
            dataMap[key]?.let {
                setLabel(viewId, it)
            }
        }
    }

    private fun setLabel(viewId: Int, fieldData: JSONObject) {

        val view = activity.findViewById<View>(viewId)

        val english = fieldData.optString("English", "")
        val hindi = fieldData.optString("Hindi", "")
        val oridha = fieldData.optString("Odisha", "")
        val Marathi = fieldData.optString("Marathi", "")

        val label = when (selectedLanguage) {
            "Hindi" -> {
                if (hindi.isNotEmpty() && english.isNotEmpty()) {
                    "$english / $hindi"
                } else {
                    hindi.ifEmpty { english }
                }
            }
            "English" -> english
            "Odisha" -> {
                if (oridha.isNotEmpty() && english.isNotEmpty()) {
                    "$english / $oridha"
                } else {
                    oridha.ifEmpty { english }
                }
            }
            else -> english
        }

        when (view) {

            is TextInputEditText -> {
                view.hint = label
                view.invalidate()   // 🔥 FORCE REFRESH
            }

            is EditText -> {
                view.hint = label
                view.invalidate()
            }

            is TextView -> {
                view.text = label
                view.invalidate()
            }
            is com.google.android.material.textfield.TextInputLayout -> {
                view.hint = label
                view.invalidate()
            }
        }
    }
}
