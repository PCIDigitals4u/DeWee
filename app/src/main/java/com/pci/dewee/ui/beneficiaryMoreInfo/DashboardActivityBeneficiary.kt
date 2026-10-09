package com.pci.dewee.ui.beneficiaryMoreInfo

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.pci.dewee.databinding.LayoutDashboardBeneficiaryBinding
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileAddActivity
import com.pci.dewee.ui.beneficiaryMoreInfo.energyRequirenment.EnergyRequirnmentForm
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationFormActivity
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstallationFormActivityCompose
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.AppConstant
import com.pci.dewee.utill.toast
import kotlinx.coroutines.launch


class DashboardActivityBeneficiary : AppCompatActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: LayoutDashboardBeneficiaryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding = LayoutDashboardBeneficiaryBinding.inflate(layoutInflater)
        val intent = intent
        val uuid = intent.getStringExtra("beneficiaryId")
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(WindowInsetsCompat.Type.statusBars())
        insetsController.isAppearanceLightStatusBars = false // false = white icons

        // Fully transparent status bar to see content behind it
        window.statusBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars =
            true


        // Adjust top UI element to avoid overlap with status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainLayout) { view, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.setPadding(0, top, 0, 0)
            insets
        }
        getVersion()
        binding.backB?.setOnClickListener {
            finish()
        }
        binding.cardAddBeneficiary.setOnClickListener {
            lifecycleScope.launch {
                val beneficiary = repository.getBeneficiaryById(uuid.toString())

                if (beneficiary != null) {
                    if (beneficiary.SHGMember == 1) {
                        val intentc = Intent(
                            this@DashboardActivityBeneficiary,
                            CreditProfileAddActivity::class.java
                        )
                        intentc.putExtra("beneficiaryId", uuid)
                        intentc.putExtra("shgId", beneficiary.SHGMember.toString())
                        startActivity(intentc)
                    } else {
//                        toast("Not an SHG Member,Don,t Have Right to add credit profile")
                        val intentc = Intent(
                            this@DashboardActivityBeneficiary,
                            CreditProfileAddActivity::class.java
                        )
                        intentc.putExtra("beneficiaryId", uuid)
                        intentc.putExtra("shgId", beneficiary.SHGMember.toString())
                        startActivity(intentc)
                    }
                } else {
                    toast("No record found")
                }
            }

        }
        binding.cardAddReferral.setOnClickListener {
//            val intentc = Intent(this, EnergyRequirnmentForm::class.java)
//            intentc.putExtra("beneficiaryId", uuid)
//            startActivity(intentc)
            openSolarIfCredUpload(uuid + "")

        }
        binding.cardAddSolar.setOnClickListener {
//            val intentc = Intent(this, InstallationFormActivity::class.java)
//            intentc.putExtra("beneficiaryId", uuid)
//            startActivity(intentc)

            openInstallationFormIfAllowed(uuid + "")

        }


    }

    private fun getVersion() {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            val versionString = pInfo.versionName
            binding.imageView5.text = "v$versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }


    @RequiresApi(Build.VERSION_CODES.O)
    override fun onResume() {
        super.onResume()


    }

//    private fun openInstallationFormIfAllowed(beneficiaryId: String) {
//        lifecycleScope.launch {
//            val energyData = repository.getByBeneficiaryIdChecckForInstl(beneficiaryId)
//
//            if (energyData != null) {
//                // Proceed to open the Installation and Commissioning form
//                val intent =
//                    Intent(this@DashboardActivityBeneficiary, InstallationFormActivity::class.java)
//                intent.putExtra("beneficiaryId", beneficiaryId.toString())
//                startActivity(intent)
//            } else {
//                // Show warning to user
//                Toast.makeText(
//                    this@DashboardActivityBeneficiary,
//                    "Please fill Energy Requirement form before proceeding.",
//                    Toast.LENGTH_SHORT
//                ).show()
//            }
//        }
//    }

//    private fun openInstallationFormIfAllowed(beneficiaryId: String) {
//        lifecycleScope.launch {
//            // Get both data entries in parallel
//            val energyData = repository.getByBeneficiaryIdChecckForInstl(beneficiaryId)
//            val creditProfileData = repository.getCreditProfileDataById(beneficiaryId)
//
//            if (energyData != null && creditProfileData != null) {
//                // ✅ Both data exist: proceed
//                val intent = Intent(
//                    this@DashboardActivityBeneficiary,
//                    InstallationFormActivity::class.java
//                ).apply {
//                    putExtra("beneficiaryId", beneficiaryId.toString())
//                }
//                startActivity(intent)
//            } else {
//                // ❌ Missing data: show specific warning
//                val missingParts = buildList {
//                    if (energyData == null) add("Energy Requirement form")
//                    if (creditProfileData == null) add("Credit Profile form")
//                }.joinToString(" and ")
//
//                Toast.makeText(
//                    this@DashboardActivityBeneficiary,
//                    "Please fill and upload $missingParts before proceeding to next.",
//                    Toast.LENGTH_LONG
//                ).show()
//            }
//        }
//    }

    //    private fun openSolarIfCredUpload(beneficiaryId: String) {
//        lifecycleScope.launch {
//            val beneficiary = repository.getBeneficiaryById(beneficiaryId.toString())
//
//            if (beneficiary != null) {
//                if (beneficiary.SHGMember == 1) {
//
//                }
//            val energyData = repository.getCreditProfileDataById(beneficiaryId)
//
//            if (energyData != null) {
//                // Proceed to open the Installation and Commissioning form
//                val intent =
//                    Intent(this@DashboardActivityBeneficiary, EnergyRequirnmentForm::class.java)
//                intent.putExtra("beneficiaryId", beneficiaryId.toString())
//                startActivity(intent)
//            } else {
//                // Show warning to user
//                Toast.makeText(
//                    this@DashboardActivityBeneficiary,
//                    "Please fill and upload credit profile form before proceeding to next.",
//                    Toast.LENGTH_SHORT
//                ).show()
//            }
//        }
//    }
//
//
//}


    private fun openInstallationFormIfAllowed(beneficiaryId: String) {
        lifecycleScope.launch {
            val beneficiary = repository.getBeneficiaryById(beneficiaryId)

            if (beneficiary != null) {

                AppConstant.imageUploadedOrNot = beneficiary.IsICImage ?: 99
                AppConstant.dataUploadedOrNotInst = beneficiary.IsIC ?: 99
                val energyData = repository.getByBeneficiaryIdChecckForInstl(beneficiaryId)
                val creditProfileData = repository.getCreditProfileDataById(beneficiaryId)

                if (beneficiary.SHGMember == 1) {
                    // ✅ SHGMember == 1 → need both energy + credit profile
                    if (energyData != null && creditProfileData != null) {
                        startInstallationForm(beneficiaryId)
                    } else {
                        val missingParts = buildList {
                            if (energyData == null) add("Energy Requirement form")
                            if (creditProfileData == null) add("Credit Profile form")
                        }.joinToString(" and ")

                        Toast.makeText(
                            this@DashboardActivityBeneficiary,
                            "Please fill and upload $missingParts before proceeding to next.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    // ✅ SHGMember != 1 → only need energy form
                    if (energyData != null) {
                        startInstallationForm(beneficiaryId)
                    } else {
                        Toast.makeText(
                            this@DashboardActivityBeneficiary,
                            "Please fill and upload Energy Requirement form before proceeding to next.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun startInstallationForm(beneficiaryId: String) {
      /*  val intent = Intent(this@DashboardActivityBeneficiary, InstallationFormActivity::class.java
        ).apply {
            putExtra("beneficiaryId", beneficiaryId)
        }
        startActivity(intent)*/
        val intent = Intent(this@DashboardActivityBeneficiary, InstallationFormActivityCompose::class.java
        ).apply {
            putExtra("beneficiaryId", beneficiaryId)
        }
        startActivity(intent)

    }

    private fun openSolarIfCredUpload(beneficiaryId: String) {
        lifecycleScope.launch {
            val beneficiary = repository.getBeneficiaryById(beneficiaryId)

            if (beneficiary != null) {
                if (beneficiary.SHGMember == 1) {
                    // SHGMember is 1: check credit profile first
                    val energyData = repository.getCreditProfileDataById(beneficiaryId)

                    if (energyData != null) {
                        // Credit profile exists: open installation form
                        openInstallationForm(beneficiaryId)
                    } else {
                        // Credit profile missing: show warning
                        Toast.makeText(
                            this@DashboardActivityBeneficiary,
                            "Please fill and upload credit profile form before proceeding to next.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    // SHGMember is NOT 1: skip credit profile check, open installation directly
//                    openInstallationForm(beneficiaryId)
                    val energyData = repository.getCreditProfileDataById(beneficiaryId)

                    if (energyData != null) {
                        // Credit profile exists: open installation form
                        openInstallationForm(beneficiaryId)
                    } else {
                        // Credit profile missing: show warning
                        Toast.makeText(
                            this@DashboardActivityBeneficiary,
                            "Please fill and upload credit profile form before proceeding to next.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } else {
                Toast.makeText(
                    this@DashboardActivityBeneficiary,
                    "Beneficiary not found.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun openInstallationForm(beneficiaryId: String) {
        val intent = Intent(this, EnergyRequirnmentForm::class.java)
        intent.putExtra("beneficiaryId", beneficiaryId)
        startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        AppConstant.imageUploadedOrNot==99
    }
}