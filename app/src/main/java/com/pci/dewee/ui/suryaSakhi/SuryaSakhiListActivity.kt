package com.pci.dewee.ui.suryaSakhi

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import cn.pedant.SweetAlert.SweetAlertDialog
import com.pci.dewee.R
import com.pci.dewee.databinding.ActivityClfListBinding
import com.pci.dewee.databinding.ActivitySuryaSakhiListBinding
import com.pci.dewee.ui.clf.CLFInfoAdapter
import com.pci.dewee.ui.clf.CLFMeetingActivity
import com.pci.dewee.ui.clf.CLFWithLocation
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.login.LoginActivity
import com.pci.dewee.utill.Coroutines
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SuryaSakhiListActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySuryaSakhiListBinding
    private lateinit var adapter: SuryaSakhiListAdapter
    private var beneficiaryList = mutableListOf<SuryaSakhiWithLocation>()
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding = ActivitySuryaSakhiListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.show(WindowInsetsCompat.Type.statusBars())
        insetsController.isAppearanceLightStatusBars = false // false = white icons

        // Fully transparent status bar to see content behind it
        window.statusBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true


        // Adjust top UI element to avoid overlap with status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainLayout) { view, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top
            view.setPadding(0, top, 0, 0)
            insets
        }
        setupRecyclerView()
        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, AddSuryaSakhiActivity::class.java))
        }

        binding.imageView3.setOnClickListener {
            val alert = SweetAlertDialog(this, SweetAlertDialog.CUSTOM_IMAGE_TYPE)
            alert.contentText =
                "<b><font color='#000000'>Do You Want To Log Out From App?।</font></b><br/>"
            alert.confirmText = "  Yes "
            alert.cancelText = "  No  "
            alert.setCustomImage(R.drawable.pci_lgog)
            alert.setConfirmClickListener { sDialog ->
                sDialog.dismissWithAnimation()
                Coroutines.main {
                    Prefs.putString("userStatus", "0")
                    val delete = repository.resetDb()
                    Prefs.putString("user", "")
                    Prefs.putString("password", "")
                    Prefs.putString("token", "")
                    val intent =
                        Intent(applicationContext, LoginActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    startActivity(intent)

                }

            }
            alert.setCancelClickListener { sDialog ->
                sDialog.dismissWithAnimation()

            }
            alert.setCancelable(true)
            alert.show()
        }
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

    private fun setupRecyclerView() {
        adapter = SuryaSakhiListAdapter(repository, this@SuryaSakhiListActivity, beneficiaryList) { beneficiary ->
            Toast.makeText(this@SuryaSakhiListActivity, "Selected: ${beneficiary.Name}", Toast.LENGTH_SHORT)
                .show()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun loadBeneficiaries() {
        // Fetch data from Room database (Example)
        CoroutineScope(Dispatchers.IO).launch {
            val data = repository.getAllSuryaSakhiData()
            withContext(Dispatchers.Main) {
                beneficiaryList.clear()
                beneficiaryList.addAll(data)
                adapter.notifyDataSetChanged()
            }
        }
    }

    private fun uploadData() {
        Toast.makeText(this, "Uploading data...", Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        loadBeneficiaries()
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener,
            android.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(p0: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(msg: String): Boolean {
                if (msg.isNotEmpty() && msg.length > 2) {
                    filter(msg)
                } else {
                    setupRecyclerView()
                }
                return false
            }
        })
    }

    private fun filter(text: String) {

        val filteredlist: ArrayList<SuryaSakhiWithLocation> = ArrayList()
        for (item in beneficiaryList) {
            if (item.clfInfo.Name!!.lowercase()
                    .contains(text.lowercase()) ||
                item.clfInfo.PhoneNumber!!.lowercase()
                    .contains(text.lowercase())) {
                filteredlist.add(item)
            }
        }
        if (filteredlist.isNotEmpty()) {
            adapter.filterList(filteredlist)
        } else {
            adapter.filterList(filteredlist)
        }
    }
}
