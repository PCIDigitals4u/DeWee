package com.pci.dewee.ui.suryaSakhi

import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatSpinner
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.pci.dewee.databinding.ActivitySuryaFormBinding
import com.pci.dewee.ui.clf.CLFInfo
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.ui.suryaSakhi.SuryaSakhiWithLocation
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.SetSpinnerText
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class AddSuryaSakhiActivity : AppCompatActivity() {
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase
    private lateinit var binding: ActivitySuryaFormBinding // Replace with actual binding class
    var uuid = ""
    var sendIDServer = 0
    var isEditCase = false
    var suryaItemLocationAdp: SuryaSakhiWithLocation? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySuryaFormBinding.inflate(layoutInflater) // Replace with actual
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
        suryaItemLocationAdp =
            intent.getSerializableExtra("suryaListDataItem") as? SuryaSakhiWithLocation
        if (suryaItemLocationAdp != null) {
            // Use the object
            isEditCase = true
            binding.etBMMName.setText(suryaItemLocationAdp!!.clfInfo.Name)
            binding.etBMMContact.setText(suryaItemLocationAdp!!.clfInfo.PhoneNumber)
            if (suryaItemLocationAdp!!.clfInfo.IsDeployed) {
                binding.switchDeployed.isChecked = true
                binding.dateContainer.visibility = View.VISIBLE
                binding.tvDeploymentDate.setText(suryaItemLocationAdp!!.clfInfo.DeployedDate)
            } else {
                binding.dateContainer.visibility = View.GONE
                binding.switchDeployed.isChecked = false
            }
            sendIDServer = suryaItemLocationAdp!!.clfInfo.ID
            uuid = suryaItemLocationAdp!!.clfInfo.uuid
        } else {
            // Handle null case
            isEditCase = false
            uuid = UUID.randomUUID().toString()
            sendIDServer = 0
        }
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding.backB.setOnClickListener {
            finish()
        }
        bindStateSpinner()
        bindDistrictSpinner()
        setupListeners()
        binding.switchDeployed.setOnCheckedChangeListener { _, isChecked ->
            binding.dateContainer.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (!isChecked) binding.tvDeploymentDate.text = "Select Deployment Date"
        }

        // Open Date Picker
        binding.btnPickDate.setOnClickListener {
            showDatePicker()
        }

        binding.saveButton.setOnClickListener {
            // District validation
            val districtPosition = binding.etDistrict.selectedItemPosition
            if (districtPosition <= 0) {
                Toast.makeText(this, "Please select a District.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val districtId = selectedDistrictId

            // Block validation
            val blockPosition = binding.etBlock.selectedItemPosition
            if (blockPosition <= 0) {
                Toast.makeText(this, "Please select a Block.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val blockId = selectedBlockId

            // GP validation
            val gpPosition = binding.etGrampanchyat.selectedItemPosition
            if (gpPosition <= 0) {
                Toast.makeText(this, "Please select a Gram Panchayat.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val gpId = selectedGPId

            // Name validation
            val name = binding.etBMMName.text?.toString()?.trim() ?: ""
            if (name.isEmpty()) {
                binding.layoutBMMName.error = "Please enter Surya Sakhi name."
                binding.etBMMName.requestFocus()
                return@setOnClickListener
            } else {
                binding.layoutBMMName.error = null
            }

            // Phone validation
            val phone = binding.etBMMContact.text?.toString()?.trim() ?: ""
            if (phone.isEmpty()) {
                binding.layoutBMMContact.error = "Please enter contact number."
                binding.etBMMContact.requestFocus()
                return@setOnClickListener
            } else if (!phone.matches(Regex("^\\d{10}$"))) {
                binding.layoutBMMContact.error = "Enter a valid 10-digit phone number."
                binding.etBMMContact.requestFocus()
                return@setOnClickListener
            } else {
                binding.layoutBMMContact.error = null
            }
            val isDeployed = binding.switchDeployed.isChecked
            val selectedDate = binding.tvDeploymentDate.text.toString().trim()
            if (isDeployed && (selectedDate.isEmpty() || selectedDate == "Select Deployment Date")) {
                binding.tvDeploymentDate.error = null // TextView can't show error
                Toast.makeText(this, "Please select deployment date", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Validation passed — create entity
            val entity = SuryaSakhiRoomEntity(
                StateId = selectedStateId,
                DistrictId = districtId.toString(),
                BlockId = blockId.toString(),
                GPId = gpId.toString(),
                Name = name,
                PhoneNumber = phone,
                IsMobile = "1",
                Version = getVersionReturn(),
                SynDate = getCurrentDate(),
                IsActive = "1",
                uuid=uuid,
                CreatedBy = Prefs.getString("userId"),
                IsExported = 0,
                ID = sendIDServer,
                IsDeployed = isDeployed,
                DeployedDate = selectedDate,
                UpdatedBy = Prefs.getString("userId")
            )

            lifecycleScope.launch {
                try {
                    repository.insertSuryaSakhi(entity)
                    Toast.makeText(
                        this@AddSuryaSakhiActivity,
                        "Saved successfully!",
                        Toast.LENGTH_SHORT
                    )
                        .show()
                    finish()
                } catch (e: Exception) {
                    if (e.message?.contains("UNIQUE constraint failed") == true) {
                        Toast.makeText(
                            this@AddSuryaSakhiActivity,
                            "Record already exists for selected District, Block, GP, and Phone.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            this@AddSuryaSakhiActivity,
                            "Error: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
        getVersion()


    }
    var selectedStateId = 0

    private fun bindStateSpinner() {
        Coroutines.main {
            val stateList = repository.getAllStates()
            val stateNames = stateList.map { it.StateName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, stateNames)
            binding!!.etState.adapter = adapter

            binding!!.etState.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        val selectedState = stateList[position]
                        selectedStateId = selectedState.StateId_pk
                        println("Selected State ID: $selectedStateId")

                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }

        }
    }
    private fun showDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selected = String.format("%04d-%02d-%02d",year, month + 1, day)
                binding.tvDeploymentDate.text = selected
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    var clfData: CLFInfo? = null
    private fun bindGPSpinner(blockId: Int) {
        Coroutines.main {
            val gpList = repository.getGPsByBlock(blockId)
            val gpNames = listOf("Select GP") + gpList.map { it.GPName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, gpNames)
            binding!!.etGrampanchyat.adapter = adapter

            binding!!.etGrampanchyat.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        if (position > 0) {
                            val selectedGP = gpList[position - 1]
                            selectedGPId = selectedGP.GPId_pk
                            println("Selected GP ID: $selectedGPId")
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (suryaItemLocationAdp != null) {
                // Use the object
                isEditCase = true

                SetSpinnerText(
                    binding.etGrampanchyat as AppCompatSpinner,
                    suryaItemLocationAdp!!.gpname
                )
            } else {
                // Handle null case
                isEditCase = false
            }
        }
    }


    var selectedGPId = 0
    private fun getVersion() {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            val versionString = pInfo.versionName
            binding.imageView5.text = "v$versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private fun getVersionReturn(): String {
        return try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            pInfo.versionName
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
            "Unknown Version"
        }.toString()
    }

    private fun bindDistrictSpinner() {
        Coroutines.main {
            val districtList = repository.getDistrictsByState()
            val districtNames = listOf("Select District") + districtList.map { it.DistrictName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, districtNames)
            binding.etDistrict.adapter = adapter

            binding.etDistrict.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        if (position > 0) {
                            val selectedDistrict = districtList[position - 1]
                            selectedDistrictId = selectedDistrict.DistrictId_pk
                            bindBlockSpinner(selectedDistrict.DistrictId_pk)
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (clfData != null) {
                val position =
                    districtList.indexOfFirst { it.DistrictId_pk == clfData!!.DistrictId }
                binding.etDistrict.setSelection(position + 1)
            }
            if (suryaItemLocationAdp != null) {
                // Use the object
                isEditCase = true
                SetSpinnerText(
                    binding.etDistrict as AppCompatSpinner,
                    suryaItemLocationAdp!!.districtName
                )

            } else {
                // Handle null case
                isEditCase = false
            }
        }
    }

    var selectedDistrictId = 0
    var selectedBlockId = 0
    private fun bindBlockSpinner(districtId: Int) {
        Coroutines.main {
            val blockList = repository.getBlocksByDistrict(districtId)
            val blockNames = listOf("Select Block") + blockList.map { it.BlockName }

            val adapter =
                ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, blockNames)
            binding!!.etBlock.adapter = adapter

            binding!!.etBlock.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: AdapterView<*>,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        if (position > 0) {
                            val selectedBlock = blockList[position - 1]
                            selectedBlockId = selectedBlock.BlockId_pk
                            println("Selected Block ID: $selectedBlockId")
                            bindGPSpinner(selectedBlockId)
                        }
                    }

                    override fun onNothingSelected(parent: AdapterView<*>) {}
                }
            if (clfData != null) {
                val position =
                    blockList.indexOfFirst { it.BlockId_pk == clfData!!.BlockId }
                binding.etBlock.setSelection(position + 1)
            }
            if (suryaItemLocationAdp != null) {
                // Use the object
                isEditCase = true

                SetSpinnerText(
                    binding.etBlock as AppCompatSpinner,
                    suryaItemLocationAdp!!.blockName
                )

            } else {
                // Handle null case
                isEditCase = false
            }
        }
    }

    private fun setupListeners() {


    }


    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun getCurrentDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }


}