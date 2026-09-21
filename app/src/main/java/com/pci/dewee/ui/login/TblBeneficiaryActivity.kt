package com.pci.dewee.ui.login

import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import cn.pedant.SweetAlert.SweetAlertDialog
import com.pci.dewee.R
import com.pci.dewee.databinding.ActivityTblBeneficiaryBinding
import com.pci.dewee.ui.data.db.AppDatabase
import com.pci.dewee.ui.data.network.MyApi
import com.pci.dewee.ui.data.network.NetworkConnectionInterceptor
import com.pci.dewee.ui.data.repositry.Repository
import com.pci.dewee.utill.Coroutines
import com.pci.dewee.utill.SearchableSpinner
import com.pci.dewee.utill.toast
import com.pixplicity.easyprefs.library.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class TblBeneficiaryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTblBeneficiaryBinding
    private lateinit var adapter: TblBeneficiaryAdapter
    private var beneficiaryList = mutableListOf<TblBeneficiary>()
    private lateinit var repository: Repository
    private lateinit var appDatabase: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val networkConnectionInterceptor = NetworkConnectionInterceptor(this)
        val api = MyApi(networkConnectionInterceptor)
        appDatabase = AppDatabase(this)
        repository = Repository(api, appDatabase)
        binding = ActivityTblBeneficiaryBinding.inflate(layoutInflater)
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
        setupRecyclerView()
        var filterVisible = false

        binding.btnFilter.setOnClickListener {

            if (filterVisible) {

                binding.filterContainer.visibility = View.GONE

            } else {

                binding.filterContainer.visibility = View.VISIBLE

            }

            filterVisible = !filterVisible
        }
        binding.btnFilterDate.setOnClickListener {

            if (filterVisible) {

                binding.dateFilterContainer.visibility = View.GONE

            } else {

                binding.dateFilterContainer.visibility = View.VISIBLE


            }

            filterVisible = !filterVisible
        }
        binding.fabAdd.setOnClickListener {
//            startActivity(Intent(this, FormActitvity::class.java))
            startActivity(Intent(this, FormComposeActivity::class.java))
        }

        binding.backB.setOnClickListener {
            finish()
        }
        getVersion()
        Coroutines.main {
            val districtList = repository.getDistrictsByState()
            if (districtList.isNotEmpty())
                bindBlockSpinner(districtList[0].DistrictId_pk)

        }
        binding.btnApply.setOnClickListener {
            CoroutineScope(Dispatchers.IO).launch {
                val data = repository.getAllBeneficiariesByFilter(
                    blockId = selectedBlockId.toString(),
                    gp = selectedGPId.toString()
                )
                withContext(Dispatchers.Main) {
                    beneficiaryList.clear()
                    beneficiaryList.addAll(data)
                    adapter.notifyDataSetChanged()
                }
            }
        }
        binding.btnReset.setOnClickListener {
            CoroutineScope(Dispatchers.IO).launch {
                val data = repository.getAllBeneficiaries()
                withContext(Dispatchers.Main) {
                    beneficiaryList.clear()
                    beneficiaryList.addAll(data)
                    adapter.notifyDataSetChanged()
                }
            }
        }
        binding.btnApplyDate.setOnClickListener {

            val startDate = binding.txtStartDate.text.toString().trim()
            val endDate = binding.txtEndDate.text.toString().trim()

            // Validation
            when {

                startDate.isEmpty() -> {
                    Toast.makeText(
                        this,
                        "Please select Start Date",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                endDate.isEmpty() -> {
                    Toast.makeText(
                        this,
                        "Please select End Date",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                endDate < startDate -> {
                    Toast.makeText(
                        this,
                        "End Date cannot be smaller than Start Date",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }
            }

            CoroutineScope(Dispatchers.IO).launch {

                val data = repository.getBeneficiaryByDateRange(
                    startDate,
                    endDate
                )

                withContext(Dispatchers.Main) {

                    beneficiaryList.clear()
                    beneficiaryList.addAll(data)
                    adapter.notifyDataSetChanged()

                    if (data.isEmpty()) {
                        Toast.makeText(
                            this@TblBeneficiaryActivity,
                            "No Record Found",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
        binding.btnResetDate.setOnClickListener {

            // Clear dates
            binding.txtStartDate.text = ""
            binding.txtEndDate.text = ""

            CoroutineScope(Dispatchers.IO).launch {

                val data = repository.getAllBeneficiaries()

                withContext(Dispatchers.Main) {

                    beneficiaryList.clear()
                    beneficiaryList.addAll(data)
                    adapter.notifyDataSetChanged()
                }
            }
        }


        binding.txtStartDate.setOnClickListener {
            openStartDatePicker(binding.txtStartDate)
        }

        binding.txtEndDate.setOnClickListener {
            if (selectedStartDate == null) {
                toast("Please select start date first")
            } else {
                openEndDatePicker(binding.txtEndDate)
            }
        }
    }

    private var selectedStartDate: Calendar? = null

    private fun openStartDatePicker(textView: TextView) {

        val calendar = Calendar.getInstance()

        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, day ->

                val selectedDate = Calendar.getInstance()
                selectedDate.set(year, month, day, 0, 0, 0)
                selectedDate.set(Calendar.MILLISECOND, 0)

                val format = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                textView.text = format.format(selectedDate.time)

                selectedStartDate = selectedDate

                // Clear end date when start date changes
                binding.txtEndDate.text = ""

            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        // Future date not allowed
        datePickerDialog.datePicker.maxDate = System.currentTimeMillis()

        datePickerDialog.show()
    }

    private fun openEndDatePicker(textView: TextView) {

        val calendar = Calendar.getInstance()

        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, day ->

                val selectedEndDate = Calendar.getInstance()
                selectedEndDate.set(year, month, day, 0, 0, 0)
                selectedEndDate.set(Calendar.MILLISECOND, 0)

                // End date should not be before start date
                if (selectedEndDate.before(selectedStartDate)) {
                    toast("End date cannot be before start date")
                    return@DatePickerDialog
                }

                val format = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                textView.text = format.format(selectedEndDate.time)

            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        // Minimum end date = selected start date
        datePickerDialog.datePicker.minDate = selectedStartDate!!.timeInMillis

        // Future date not allowed
        datePickerDialog.datePicker.maxDate = System.currentTimeMillis()

        datePickerDialog.show()
    }


    private fun openDatePicker(textView: TextView) {

        val calendar = Calendar.getInstance()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(
            this,
            { _, y, m, d ->

                val selectedDate = String.format(
                    "%04d-%02d-%02d",
                    y,
                    m + 1,
                    d
                )

                textView.text = selectedDate

            },
            year,
            month,
            day
        )

        datePicker.show()
    }

    private fun getVersion() {
        try {
            val pInfo = packageManager.getPackageInfo(packageName, 0)
            val versionString = pInfo.versionName
            binding.versionTxt.text = "v$versionString"
        } catch (e: PackageManager.NameNotFoundException) {
            e.printStackTrace()
        }
    }

    private fun setupRecyclerView() {
        adapter = TblBeneficiaryAdapter(repository, this, beneficiaryList) { beneficiary ->
            Toast.makeText(this, "Selected: ${beneficiary.NameofEnterprise}", Toast.LENGTH_SHORT)
                .show()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun loadBeneficiaries() {
        // Fetch data from Room database (Example)
        CoroutineScope(Dispatchers.IO).launch {
            val data = repository.getAllBeneficiaries()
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

        val filteredlist: ArrayList<TblBeneficiary> = ArrayList()
        for (item in beneficiaryList) {
            if (item.NameofEnterpriseOwner!!.lowercase()
                    .contains(text.lowercase()) || item.PrimaryMobileNo!!.lowercase()
                    .contains(text.lowercase())
            ) {
                filteredlist.add(item)
            }
        }
        if (filteredlist.isNotEmpty()) {
            adapter.filterList(filteredlist)
        } else {
            adapter.filterList(filteredlist)
        }
    }

    var blockList: List<Block>? = null
    private fun bindBlockSpinner(districtId: Int) {
        Coroutines.main {
            blockList = repository.getBlocksByDistrict(districtId)
            val blockNames = blockList!!.map { it.BlockName }

            // ── Pehle wala selection reset ────────────────────────────────────────
            selectedBlockId = 0
            binding.spBlock.text = "Select Block ▾"
            binding.spBlock.setTextColor(Color.parseColor("#999999"))

            // ── Click pe searchable dialog ────────────────────────────────────────
            binding.spBlock.setOnClickListener {
                if (blockNames.isEmpty()) {
                    Toast.makeText(this, "No blocks available", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                SearchableSpinner.show(
                    context = this,
                    title = "Select Block",
                    items = blockNames,
                    selectedItem = binding!!.spBlock.text.toString()
                        .takeIf { it != "Select Block ▾" }
                ) { index, item ->
                    val selected = blockList!![index]
                    selectedBlockId = selected.BlockId_pk
                    binding!!.spBlock.text = item
                    binding!!.spBlock.setTextColor(Color.parseColor("#111111"))
                    println("Selected Block ID: $selectedBlockId")

                    // Gram spinner populate karo
                    bindGPSpinner(selectedBlockId)
                }
            }
        }
    }

    var selectedBlockId = 0
    var selectedGPId = 0

    private fun bindGPSpinner(blockId: Int) {
        Coroutines.main {
            val gpList = repository.getGPsByBlock(blockId)
            val gpNames = gpList.map { it.GPName }

            // Reset GP selection
            selectedGPId = 0
            binding.spGram.text = "Select GP ▾"
            binding.spGram.setTextColor(Color.parseColor("#999999"))

            binding.spGram.setOnClickListener {
                if (gpNames.isEmpty()) {
                    Toast.makeText(this, "No GP available", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                SearchableSpinner.show(
                    context = this,
                    title = "Select GP",
                    items = gpNames,
                    selectedItem = binding.spGram.text.toString()
                        .takeIf { it != "Select GP ▾" }
                ) { index, item ->
                    val selected = gpList[index]          // ← gpList use karo, blockList nahi ✅
                    selectedGPId = selected.GPId_pk       // ← GP ka ID
                    binding.spGram.text = item
                    binding.spGram.setTextColor(Color.parseColor("#111111"))
                    println("Selected GP ID: $selectedGPId")
                }
            }
        }
    }
}
