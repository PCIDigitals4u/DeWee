package com.pci.dewee.ui.login

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.databinding.DataBindingUtil
import com.google.android.material.textfield.TextInputEditText
import com.pci.dewee.R
import com.pci.dewee.databinding.ActivityMainBinding
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.db.User
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.DialogUtil
import com.pci.dewee.utill.NetworkUtils
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs

class LoginActivity : AppCompatActivity() {
    var PERMISSION_ALL = 1
    private lateinit var appDatabase: AppDatabase
    private lateinit var repository: Repository

    private val PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.CAMERA
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.CAMERA
        )
    }
    var binding: ActivityMainBinding? = null
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)
//        setContentView(R.layout.activity_main)
        Prefs.Builder()
            .setContext(this)
            .setMode(ContextWrapper.MODE_PRIVATE)
            .setPrefsName(packageName)
            .setUseDefaultSharedPreference(true)
            .build()
        askDynamicPermission()
        getVersion()
        // Find views
        val etUsername = findViewById<TextInputEditText>(R.id.etUsername)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        appDatabase = AppDatabase(this)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        repository = Repository(api, appDatabase)
        // Login Button Click
        btnLogin.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (username.isEmpty()) {
                etUsername.error = "Enter Username"
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                etPassword.error = "Enter Password"
                return@setOnClickListener
            }
            if (!isPermissionGranted()) {
                showPermissionDialog()
            } else {
                // Proceed with login
                Coroutines.main {
                    val getUser = repository.getUser(
                        username, password
                    )
                    if (getUser < 1) {

                        DialogUtil.displayProgress(
                            this,
                            getString(R.string.please_wait_logging_in_to_app)
                        )
                        user = username
                        passwordd = password
                        if (NetworkUtils.isNetworkAvailable(this)) {
                            try {
                                val loginRequestModel = LoginRequestModel(
                                    passwordd, true, user
                                )
                                val authResponse =
                                    repository.userLoginNewPhase2(
                                        loginRequestModel
                                    )
                                if (authResponse != null) {

                                    repository.saveDistrict(authResponse.District)
                                    repository.saveBlock(authResponse.Block)
                                    repository.saveState(authResponse.State)
                                    repository.saveUserMaster(authResponse.User)
                                    repository.saveGP(authResponse.GP)
                                    if (authResponse.BFYD != null && authResponse.BFYD.isNotEmpty()) {
                                        for (i in authResponse.BFYD) {
                                            i.isExported = 1
                                            i.isExportedImage = 1
                                        }
                                        repository.saveBeneficaryMaster(authResponse.BFYD)
                                    }

                                    val user = User(
                                        username,
                                        password,
                                    )
                                    repository.saveUser1(user)
                                    DialogUtil.stopProgressDisplay()
                                    Prefs.putString("username", username.toString())
                                    Prefs.putString("password", password.toString())
                                    Prefs.putString("userId", authResponse.User[0].Id)
                                    val intent = Intent(this, TblBeneficiaryActivity::class.java)
                                    startActivity(intent)
                                } else {
                                    DialogUtil.stopProgressDisplay()
                                    toast("Please try again")
                                }
                            } catch (e: Exception) {
                                DialogUtil.stopProgressDisplay()
                                toast("Server error, try again")
                            }
                        } else {
                            toast("Please ensure that you have active internet connection")

                        }
                    } else {
                        user = username.toString()
                        passwordd = password.toString()
                        Prefs.putString("userStatus", "1")
                        Prefs.putString("username", username.toString())
                        Prefs.putString("password", password.toString())
                        val intent = Intent(this, TblBeneficiaryActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                }
            }


        }
        binding?.textViewfaq2?.setOnClickListener {
            try {
                // clearing app data
                (getSystemService(ACTIVITY_SERVICE) as ActivityManager).clearApplicationUserData() // note: it has a return value!
            } catch (e: java.lang.Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun showPermissionDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Permission Required")
        builder.setMessage("Phone state permission is required for login. Please grant the permission.")

        builder.setPositiveButton("Grant Permission") { _, _ ->
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            val uri = Uri.fromParts("package", packageName, null)
            intent.data = uri
            startActivity(intent)
        }

        builder.setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }

        val dialog = builder.create()
        dialog.show()
    }

    private fun askDynamicPermission() {
        if (!hasPermissions(this, *PERMISSIONS)) {
            ActivityCompat
                .requestPermissions(this, PERMISSIONS, PERMISSION_ALL)
        }
    }

    private fun isPermissionGranted(): Boolean {
        return Prefs.getString("phone_state_permission", "false") == "true"
    }

    var user = ""
    var passwordd = ""
    private fun hasPermissions(
        context: Context?,
        vararg permissions: String?,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && context != null) {
            for (permission in permissions) {
                if (ActivityCompat.checkSelfPermission(
                        context, permission!!
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return false
                }
            }
        }
        return true
    }

    @SuppressLint("MissingPermission", "HardwareIds")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            1 -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    //read phone state permission
                    toast("Permission Granted")
                    Prefs.putString("phone_state_permission", "true")
                } else {
                    toast("Permission Denied")
                }
            }
        }
    }

    private fun getVersion() {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            versionString = pInfo.versionName
            binding?.textViewVersion?.text = "Version : $versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private var versionString: String? = null
}
