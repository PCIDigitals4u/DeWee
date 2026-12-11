package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.pci.dewee.ui.login.TblBeneficiary


/** TODO: return your Room database's DAO, e.g.  AppDatabase.getInstance(context).followUpDao() */
private fun provideFollowUpDao(context: Context): FollowUpDao =
    TODO("return AppDatabase.getInstance(context).followUpDao()")

/**
 * Register both in AndroidManifest.xml.
 * Open from the list:
 *   onPostExpansion  = { startActivity(PostExpansionActivity.intent(this, it)) }
 *   onAfterSixMonths = { startActivity(AfterSixMonthsActivity.intent(this, it)) }
 */
class PostExpansionActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        val lead = intent.getSerializableExtra(EXTRA_BENEFICIARY) as? TblBeneficiary
        if (lead == null) { finish(); return }
        val dao = provideFollowUpDao(applicationContext)
        setContent {
            MaterialTheme {
                PostExpansionFormScreen(
                    beneficiary = lead,
                    followUpDao = dao,
                    onBack = { finish() },
                    onFinished = { finish() },
                    onSolarDreSelected = { /* open the DEWEE installation form for this lead here */ }
                )
            }
        }
    }

    companion object {
        const val EXTRA_BENEFICIARY = "beneficiary"
        fun intent(context: Context, lead: TblBeneficiary) =
            Intent(context, PostExpansionActivity::class.java).putExtra(EXTRA_BENEFICIARY, lead)
    }
}

class AfterSixMonthsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        val lead = intent.getSerializableExtra(EXTRA_BENEFICIARY) as? TblBeneficiary
        if (lead == null) { finish(); return }
        val dao = provideFollowUpDao(applicationContext)
        setContent {
            MaterialTheme {
                AfterSixMonthsFormScreen(
                    beneficiary = lead,
                    followUpDao = dao,
                    onBack = { finish() },
                    onFinished = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_BENEFICIARY = "beneficiary"
        fun intent(context: Context, lead: TblBeneficiary) =
            Intent(context, AfterSixMonthsActivity::class.java).putExtra(EXTRA_BENEFICIARY, lead)
    }
}