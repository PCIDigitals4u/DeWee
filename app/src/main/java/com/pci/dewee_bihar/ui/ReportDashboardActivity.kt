package com.pci.dewee_bihar.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.pci.dewee_bihar.databinding.ActivityReportDashboardBinding
import com.pci.dewee_bihar.ui.clf.ClfListActivity
import com.pci.dewee_bihar.ui.data.db.AppDatabase
import com.pci.dewee_bihar.ui.data.network.MyApi
import com.pci.dewee_bihar.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee_bihar.ui.data.repositry.Repository
import com.pci.dewee_bihar.ui.login.TblBeneficiaryActivity
import com.pci.dewee_bihar.ui.login.entrpriseNewBihar.TblBeneficiaryActivityComposeBihar
import com.pci.dewee_bihar.ui.refral.ReffralListActivity
import com.pci.dewee_bihar.ui.refral.ReffralListActivityCompose
import com.pci.dewee_bihar.ui.reportBeniciaryChildNaviagtion.creditProfileReport.CreditProfileActivityReport
import com.pci.dewee_bihar.ui.reportBeniciaryChildNaviagtion.energyReport.EnergyActivityReport
import com.pci.dewee_bihar.ui.reportBeniciaryChildNaviagtion.installingAndComminsiong.InstallationActivityReport
import com.pci.dewee_bihar.ui.solar.SolarListActivity
import com.pci.dewee_bihar.ui.suryaSakhi.SuryaSakhiListActivity
import kotlinx.coroutines.*
import kotlin.jvm.java

class ReportDashboardActivity : AppCompatActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: ActivityReportDashboardBinding
    private val mainScope = MainScope() // Coroutine scope for UI updates

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportDashboardBinding.inflate(layoutInflater)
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
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding.backB.setOnClickListener {
            finish()
        }
        // Load counts (simulate API/DB call)
        loadDashboardData()

        // Optional: handle card clicks
        setClickListeners()
        getVersion()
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

    private fun loadDashboardData() {
        mainScope.launch {
            // Simulate network delay
            delay(1200)

            // ✅ Replace these with your API/Room DB values
            val referralCount = repository.getReffralCount()
            val beneficiaryCount = repository.getBenefisheryCount()
            val clfCount = repository.getClfCount()
            val solarCount = repository.getSolarCount()
            val suryaSakhiCount = repository.getSuryaSakhiCount()
            val energyCount = repository.getEnergyRequirnmCount()
            val installingCount = repository.getInstallingCount()
            val creditCount = repository.getCreditCount()

            // Update UI
            binding.tvReferralCount.text = referralCount.toString()
            binding.tvBeneficiaryCount.text = beneficiaryCount.toString()
            binding.tvClfCount.text = clfCount.toString()
            binding.tvSolarCount.text = solarCount.toString()
            binding.tvEnergyReq.text = energyCount.toString()
            binding.tvCreditProfile.text = creditCount.toString()
            binding.tvInstalling.text = installingCount.toString()
            binding.tvSuryaSakhi.text = suryaSakhiCount.toString()
        }
    }

    private fun setClickListeners() {
        binding.apply {
            // Example navigation for each card
            // Replace with actual activities
            referralCard.setOnClickListener {
                val intent = Intent(this@ReportDashboardActivity, ReffralListActivityCompose::class.java)
                startActivity(intent)
            }

            beneficiaryCard.setOnClickListener {
                val intent =
                    Intent(this@ReportDashboardActivity, TblBeneficiaryActivityComposeBihar::class.java)
                startActivity(intent)
            }

            clfCard.setOnClickListener {
                val intent = Intent(this@ReportDashboardActivity, ClfListActivity::class.java)
                startActivity(intent)
            }

            solarCard.setOnClickListener {
                val intent = Intent(this@ReportDashboardActivity, SolarListActivity::class.java)
                startActivity(intent)
            }
            cardSuryaSakhi.setOnClickListener {
                val intent = Intent(this@ReportDashboardActivity, SuryaSakhiListActivity::class.java)
                startActivity(intent)
            }
            cardInstalling.setOnClickListener {
                val intent = Intent(this@ReportDashboardActivity, InstallationActivityReport::class.java)
                startActivity(intent)
            }
            cardCreditProfile.setOnClickListener {
                val intent = Intent(this@ReportDashboardActivity, CreditProfileActivityReport::class.java)
                startActivity(intent)
            }
            cardEnergyReq.setOnClickListener {
                val intent = Intent(this@ReportDashboardActivity, EnergyActivityReport::class.java)
                startActivity(intent)
            }

        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mainScope.cancel()
    }
}



