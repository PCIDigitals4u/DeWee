package com.pci.dewee.ui

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.util.TypedValue
import android.view.View
import android.view.WindowManager
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast

import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.pci.dewee.R
import com.pci.dewee.databinding.LayoutDashboardBinding

import com.pci.dewee.ui.clf.ClfListActivity
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.gp.GPAddActivity
import com.pci.dewee.ui.login.CustomerProfileActivity
import com.pci.dewee.ui.login.JeevikaProfileActivity
import com.pci.dewee.ui.login.LoginActivity
import com.pci.dewee.ui.login.TblBeneficiaryActivity
import com.pci.dewee.ui.refral.ReffralListActivity
import com.pci.dewee.ui.solar.SolarListActivity
import com.pci.dewee.ui.suryaSakhi.AddSuryaSakhiActivity
import com.pci.dewee.ui.suryaSakhi.SuryaSakhiListActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.jvm.java


class DashboardActivity : AppCompatActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: LayoutDashboardBinding
    private val BACKUP_REQUEST_CODE = 1001
    override fun onCreate(savedInstanceState: Bundle?)   {
        super.onCreate(savedInstanceState)

        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding = LayoutDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Make sure system bars are visible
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
        lifecycleScope.launch {
            val user = repository.getUser()
            user?.let {
                if (user.UserRoleId == "2" ||
                    user.UserRoleId == "6" ||
                    user.UserRoleId == "7"
                ) {
                    binding.cardAddGP.visibility = View.VISIBLE
                } else {
                    binding.cardAddGP.visibility = View.GONE
                }
            }
            user?.let {
                if (user.StateId == 14) {
                    binding.cardApplicant.visibility = View.VISIBLE
                } else if (user.StateId == 1) {
                    binding.cardApplicant.visibility = View.GONE
                }

                // StateId == 1 hone par hi baki cards clickable honge, warna disabled rahenge
                setCardsEnabled(user.StateId == 14)
            }
        }
        binding.cardAddBeneficiary.setOnClickListener {
            val intent = Intent(this, TblBeneficiaryActivity::class.java)
            startActivity(intent)
            /* val intent = Intent(this, CustomerProfileActivity::class.java)
             startActivity(intent)*/

        }

        binding.cardAddReferral.setOnClickListener {
            val intent = Intent(this, ReffralListActivity::class.java)
            startActivity(intent)
        }
        binding.cardAddSolar.setOnClickListener {
            val intent = Intent(this, SolarListActivity::class.java)
            startActivity(intent)
        }
        binding.cardItem.setOnClickListener {
            val intent = Intent(this, ClfListActivity::class.java)
            startActivity(intent)
        }
//        binding.cardAddSuryaSakhi.setOnClickListener {
//            val intent = Intent(this, SuryaSakhiListActivity::class.java)
//            startActivity(intent)
//
//        }
        binding.cardReport.setOnClickListener {
            val intent = Intent(this, ReportDashboardActivity::class.java)
            startActivity(intent)

        }
        binding.cardAddGP.setOnClickListener {
            val intent = Intent(this, GPAddActivity::class.java)
            startActivity(intent)

        }
        binding.cardApplicant.setOnClickListener {

            val dialogView = layoutInflater.inflate(R.layout.dialog_program_type, null)

            val radioGroup = dialogView.findViewById<RadioGroup>(R.id.rgProgramType)
            val rbJeevika = dialogView.findViewById<RadioButton>(R.id.rbJeevika)
            val rbApplicant = dialogView.findViewById<RadioButton>(R.id.rbApplicant)
            radioGroup.setOnCheckedChangeListener { _, checkedId ->
                updateColors(checkedId, rbJeevika, rbApplicant)
            }
            val dialog = AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("OK") { _, _ ->

                    when (radioGroup.checkedRadioButtonId) {


                        R.id.rbJeevika -> {
                            startActivity(Intent(this, JeevikaProfileActivity::class.java))
                        }

                        R.id.rbApplicant -> {
                            startActivity(Intent(this, CustomerProfileActivity::class.java))
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .create()

            dialog.show()


        }

        binding.logout.setOnClickListener {
          print("dfjkvhjsdk")
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("क्या आप सच में लॉगआउट करना चाहते हैं?\n\nलॉगआउट करने के बाद आपका सारा लोकल डेटा और सेव जानकारी डिलीट हो जाएगी।")
                .setPositiveButton("हाँ") { _, _ ->

                    try {
                        // clearing app data
                        (getSystemService(ACTIVITY_SERVICE) as ActivityManager).clearApplicationUserData() // note: it has a return value!
                    } catch (e: java.lang.Exception) {
                        e.printStackTrace()
                    }

                }
                .setNegativeButton("नहीं", null)
                .show()
        }


//        createFileInDownloads()

    }

    /**
     * StateId == 1 hone par hi ye cards clickable/enabled rahenge, else disable ho jayenge.
     */
    private fun updateColors(checkedId: Int, rbJeevika: RadioButton, rbApplicant: RadioButton) {
        val selectedColor = ContextCompat.getColor(this, R.color.main_blue_color)
        val unselectedColor = Color.parseColor("#616161")

        if (checkedId == R.id.rbJeevika) {
            rbJeevika.setTextColor(selectedColor)
            rbApplicant.setTextColor(unselectedColor)
        } else {
            rbApplicant.setTextColor(selectedColor)
            rbJeevika.setTextColor(unselectedColor)
        }
    }
    private fun setCardsEnabled(enabled: Boolean) {
        val cards = listOf(
            binding.cardAddBeneficiary,
            binding.cardAddReferral,
            binding.cardAddSolar,
            binding.cardItem,
//            binding.cardAddSuryaSakhi,
            binding.cardReport,
            binding.cardAddGP,
            binding.cardApplicant
        )

        val alphaValue = if (enabled) 1.0f else 0.4f

        cards.forEach { card ->
            card.isEnabled = enabled
            card.isClickable = enabled
            card.alpha = alphaValue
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

    private fun extractDateOnly(input: String): String {
        return input.split("T").firstOrNull() ?: input
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val user = repository.getUser()
            user?.let {
                binding.tvUserName.text = it.UserName
                binding.tvName.text = it.Name

                // Resume par bhi StateId check karke cards ka enable/disable state sync rakhein

                setCardsEnabled(user.StateId == 14)
            }
        }

    }

    fun backupRoomDbToDownloads(context: Context) {
        try {
            val dbFile = context.getDatabasePath("DeWee DB.db")
            val downloadsDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val backupFile = File(downloadsDir, "data_backup_dewe.db")
            dbFile.copyTo(backupFile, overwrite = true)
        } catch (e: Exception) {
        }
    }

    private fun createFileInDownloads() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE, "DeWee DB.db")
        }
        startActivityForResult(intent, BACKUP_REQUEST_CODE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == BACKUP_REQUEST_CODE && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                backupDatabaseToUri(uri)
            }
        }
    }

    private fun backupDatabaseToUri(uri: Uri) {
        try {
            val dbFile: File = getDatabasePath("DeWee DB.db")

            contentResolver.openOutputStream(uri)?.use { outputStream ->
                dbFile.inputStream().use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            Toast.makeText(this, "Backup saved to Downloads", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Backup failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}