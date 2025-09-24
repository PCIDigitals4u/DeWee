package com.pci.dewee.ui.reportBeniciaryChildNaviagtion.creditProfileReport

import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.pci.dewee.databinding.ActivityCreditReportListBinding
import com.pci.dewee.databinding.ActivityInstallationReportListBinding
import com.pci.dewee.ui.beneficiaryMoreInfo.creditProfile.CreditProfileEntity
import com.pci.dewee.ui.beneficiaryMoreInfo.installingAndCommisiong.InstalltionEntity
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.reportBeniciaryChildNaviagtion.installingAndComminsiong.InstallationAdapter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CreditProfileActivityReport : AppCompatActivity() {
    private lateinit var binding: ActivityCreditReportListBinding
    private lateinit var adapter: CrditProfileLoanAdapter
    private var beneficiaryList = mutableListOf<CreditProfileEntity>()
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding = ActivityCreditReportListBinding.inflate(layoutInflater)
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
        binding.backB.setOnClickListener {
            finish()
        }
        setupRecyclerView()

        getVersion()
    }
    private fun setupRecyclerView() {
        adapter = CrditProfileLoanAdapter(beneficiaryList, repository)
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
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
    private fun loadBeneficiaries() {
        // Fetch data from Room database (Example)
        CoroutineScope(Dispatchers.IO).launch {
            val data = repository.getAllCreditDataReport()
            withContext(Dispatchers.Main) {
                beneficiaryList.clear()
                beneficiaryList.addAll(data)
                adapter.notifyDataSetChanged()
            }
        }
    }
    override fun onResume() {
        super.onResume()
        loadBeneficiaries()
    }
}