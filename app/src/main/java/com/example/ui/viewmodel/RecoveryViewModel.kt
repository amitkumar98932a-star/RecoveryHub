package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.Bank
import com.example.data.model.Customer
import com.example.data.model.CustomerHistory
import com.example.data.model.VisitRecord
import com.example.data.repository.RecoveryRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*

enum class AppScreen {
    Dashboard,
    Cases,
    Import,
    Reports,
    Followups,
    Settings,
    CustomerDetail
}

class RecoveryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: RecoveryRepository
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val visitListType = Types.newParameterizedType(List::class.java, VisitRecord::class.java)
    private val visitListAdapter = moshi.adapter<List<VisitRecord>>(visitListType)

    // Navigation and global UI state
    var currentScreen = MutableStateFlow(AppScreen.Dashboard)
        private set
    var selectedCustomer = MutableStateFlow<Customer?>(null)
        private set

    // Targets
    val posTarget = MutableStateFlow(82.0)
    val caseTarget = MutableStateFlow(82.0)

    // Filters
    val searchQuery = MutableStateFlow("")
    val filterBank = MutableStateFlow("")
    val filterPincode = MutableStateFlow("")
    val filterBucket = MutableStateFlow("")
    val filterStatus = MutableStateFlow("") // Pending, PTP, Paid, Not Contactable, Wrong Number, Refuse to Pay, Remaining

    // Source Flows
    val banks: StateFlow<List<Bank>>
    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val allCustomers: StateFlow<List<Customer>> = _customers

    // Filtered Flow
    val filteredCustomers: StateFlow<List<Customer>>

    // Status Message / Notification
    val statusMessage = MutableStateFlow<String?>(null)

    init {
        val database = AppDatabase.getDatabase(application)
        repository = RecoveryRepository(database.customerDao(), database.bankDao(), database.customerHistoryDao())

        banks = repository.allBanks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Initialize default banks if empty
        viewModelScope.launch {
            repository.initializeDefaultBanks()
        }

        // Listen to DB customers
        viewModelScope.launch {
            repository.allCustomers.collect {
                _customers.value = it
            }
        }

        // Reactive filter engine
        filteredCustomers = combine(
            listOf(_customers, searchQuery, filterBank, filterPincode, filterBucket, filterStatus)
        ) { array ->
            @Suppress("UNCHECKED_CAST")
            val customers = array[0] as List<Customer>
            val search = array[1] as String
            val bank = array[2] as String
            val pincode = array[3] as String
            val bucket = array[4] as String
            val status = array[5] as String

            var list = customers

            if (search.isNotBlank()) {
                val query = search.lowercase(Locale.getDefault())
                list = list.filter {
                    it.customerName.lowercase(Locale.getDefault()).contains(query) ||
                    it.loanNo.lowercase(Locale.getDefault()).contains(query) ||
                    it.mobile.lowercase(Locale.getDefault()).contains(query) ||
                    it.address.lowercase(Locale.getDefault()).contains(query) ||
                    it.pincode.lowercase(Locale.getDefault()).contains(query)
                }
            }

            if (bank.isNotBlank()) {
                list = list.filter { it.bank == bank }
            }

            if (pincode.isNotBlank()) {
                list = list.filter { it.pincode == pincode }
            }

            if (bucket.isNotBlank()) {
                list = list.filter { it.bucket == bucket }
            }

            if (status.isNotBlank()) {
                list = list.filter {
                    when (status) {
                        "Remaining" -> it.status != "Paid"
                        "Not Contactable" -> it.status == "Not Contactable" || it.status == "Wrong Number"
                        else -> it.status == status
                    }
                }
            }

            list
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun navigateTo(screen: AppScreen, customer: Customer? = null) {
        if (customer != null) {
            selectedCustomer.value = customer
        }
        currentScreen.value = screen
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    // Add Dynamic Bank
    fun addNewBank(name: String) {
        viewModelScope.launch {
            if (name.trim().isNotBlank()) {
                repository.insertBank(Bank(name.trim()))
                statusMessage.value = "Bank '$name' Added Successfully!"
            }
        }
    }

    // Delete dynamic bank and its customers
    fun deleteBankAndCustomers(name: String) {
        viewModelScope.launch {
            repository.deleteCustomersByBank(name)
            repository.deleteBank(name)
            statusMessage.value = "Bank '$name' and its customer data deleted successfully!"
        }
    }

    // Delete single customer
    fun deleteCustomer(customer: Customer) {
        viewModelScope.launch {
            repository.deleteCustomerByLoanNo(customer.loanNo)
            if (selectedCustomer.value?.loanNo == customer.loanNo) {
                selectedCustomer.value = null
                navigateTo(AppScreen.Cases)
            }
            statusMessage.value = "Customer '${customer.customerName}' deleted successfully!"
        }
    }

    // Clear entire DB
    fun resetDatabase() {
        viewModelScope.launch {
            repository.clearAllCustomers()
            repository.clearAllCustomerHistory()
            statusMessage.value = "Database Reset Done! All cases cleared."
        }
    }

    // Visit Updates / Save Feedback
    fun saveRecoveryUpdate(
        customer: Customer,
        status: String,
        collectionAmount: Double,
        ptpAmount: Double,
        ptpDate: String,
        followupDate: String,
        remark: String,
        paymentDate: String
    ) {
        viewModelScope.launch {
            val history = getHistoryList(customer.historyJson).toMutableList()
            
            // Format current date for visit date
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val currentDateStr = sdf.format(Date())

            val newRecord = VisitRecord(
                date = currentDateStr,
                status = status,
                collection = collectionAmount,
                ptpAmount = ptpAmount,
                ptpDate = ptpDate,
                followupDate = followupDate,
                remark = remark
            )

            history.add(0, newRecord) // add to top
            
            // Limit history size to 20 records
            val limitedHistory = if (history.size > 20) history.take(20) else history
            val newHistoryJson = visitListAdapter.toJson(limitedHistory) ?: "[]"

            val updatedCustomer = customer.copy(
                status = status,
                outstanding = if (status == "Paid") (customer.outstanding - collectionAmount).coerceAtLeast(0.0) else customer.outstanding,
                ptpAmount = ptpAmount,
                ptpDate = ptpDate,
                followUpDate = followupDate,
                remarks = remark,
                paymentDate = paymentDate,
                historyJson = newHistoryJson
            )

            repository.insertCustomer(updatedCustomer)
            
            val updatedHistory = CustomerHistory(
                loanNo = updatedCustomer.loanNo,
                bank = updatedCustomer.bank,
                customerName = updatedCustomer.customerName,
                status = updatedCustomer.status,
                remarks = updatedCustomer.remarks,
                followUpDate = updatedCustomer.followUpDate,
                ptpAmount = updatedCustomer.ptpAmount,
                ptpDate = updatedCustomer.ptpDate,
                paymentDate = updatedCustomer.paymentDate,
                historyJson = updatedCustomer.historyJson
            )
            repository.insertCustomerHistory(updatedHistory)

            selectedCustomer.value = updatedCustomer
            statusMessage.value = "Recovery Details Saved Successfully!"
        }
    }

    fun getHistoryList(json: String): List<VisitRecord> {
        return try {
            visitListAdapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Dynamic lists for UI filters
    val allPincodes: StateFlow<List<String>> = _customers.map { list ->
        list.map { it.pincode }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBuckets: StateFlow<List<String>> = _customers.map { list ->
        list.map { it.bucket }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Excel/CSV Import Engine
    fun importCsvFile(context: Context, uri: Uri, bankName: String) {
        viewModelScope.launch {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val reader = BufferedReader(InputStreamReader(inputStream))
                val lines = mutableListOf<String>()
                var line: String? = reader.readLine()
                while (line != null) {
                    lines.add(line)
                    line = reader.readLine()
                }
                reader.close()
                inputStream?.close()

                if (lines.isEmpty()) {
                    statusMessage.value = "Error: File is empty!"
                    return@launch
                }

                val parsedCustomers = parseCsvLines(lines, bankName)
                if (parsedCustomers.isEmpty()) {
                    statusMessage.value = "No customers found or columns did not match!"
                    return@launch
                }

                // 1. Deduplicate the Excel spreadsheet list (keep only the latest/last entry)
                val deduplicatedCustomers = parsedCustomers.associateBy { it.loanNo }.values.toList()
                val duplicateCountInSheet = parsedCustomers.size - deduplicatedCustomers.size

                // 2. Fetch currently active customers map for merging
                val activeCustomersMap = _customers.value.associateBy { it.loanNo }

                // 3. For each unique customer, merge with existing active records or archived history
                val mergedCustomers = deduplicatedCustomers.map { newCustomer ->
                    val existingActive = activeCustomersMap[newCustomer.loanNo]
                    val archivedHistory = repository.getHistoryByLoanNo(newCustomer.loanNo)

                    if (existingActive != null) {
                        // Accept new Excel customer details (updated outstanding, details etc.), but merge active history/feedback
                        newCustomer.copy(
                            status = existingActive.status,
                            remarks = existingActive.remarks,
                            followUpDate = existingActive.followUpDate,
                            ptpAmount = existingActive.ptpAmount,
                            ptpDate = existingActive.ptpDate,
                            paymentDate = existingActive.paymentDate,
                            historyJson = existingActive.historyJson
                        )
                    } else if (archivedHistory != null) {
                        // Customer was deleted previously, but we have archived history! Re-attach the pichhla record!
                        newCustomer.copy(
                            status = archivedHistory.status,
                            remarks = archivedHistory.remarks,
                            followUpDate = archivedHistory.followUpDate,
                            ptpAmount = archivedHistory.ptpAmount,
                            ptpDate = archivedHistory.ptpDate,
                            paymentDate = archivedHistory.paymentDate,
                            historyJson = archivedHistory.historyJson
                        )
                    } else {
                        newCustomer
                    }
                }

                // 4. Save merged customers to the active cases database
                repository.insertCustomers(mergedCustomers)

                // 5. Also insert/update these inside the persistent customer history archive
                val historiesToInsert = mergedCustomers.map { c ->
                    CustomerHistory(
                        loanNo = c.loanNo,
                        bank = c.bank,
                        customerName = c.customerName,
                        status = c.status,
                        remarks = c.remarks,
                        followUpDate = c.followUpDate,
                        ptpAmount = c.ptpAmount,
                        ptpDate = c.ptpDate,
                        paymentDate = c.paymentDate,
                        historyJson = c.historyJson
                    )
                }
                repository.insertCustomerHistories(historiesToInsert)

                if (duplicateCountInSheet > 0) {
                    statusMessage.value = "Successfully imported ${deduplicatedCustomers.size} cases for $bankName! ($duplicateCountInSheet duplicate lines updated to current data)"
                } else {
                    statusMessage.value = "Successfully imported ${deduplicatedCustomers.size} cases for $bankName!"
                }
                navigateTo(AppScreen.Cases)
            } catch (e: Exception) {
                Log.e("RecoveryViewModel", "Import Error", e)
                statusMessage.value = "Import Failed: ${e.localizedMessage}"
            }
        }
    }

    private fun parseCsvLines(lines: List<String>, bankName: String): List<Customer> {
        val header = lines.first().split(",")
        val headersTrimmed = header.map { it.replace("\"", "").trim() }

        // Find index mapping
        val nameKeys = listOf("customer name", "customer_name", "customer", "name", "borrower", "borrower name", "applicant", "applicant name")
        val mobileKeys = listOf("mobile", "mobile no", "mobile number", "customer mobile", "current_mobile", "phone", "contact", "contact_no")
        val alternateMobileKeys = listOf("alternate mobile", "alt mobile", "alt_mobile", "guarantor mobile")
        val loanNoKeys = listOf("account reference", "contract id", "agreement no", "loan no", "loan number", "card no", "lien_a_c_no")
        val outstandingKeys = listOf("outstanding", "principle outstanding", "principal outstanding", "principal_outstd", "soh", "total_outs", "pos")
        val emiKeys = listOf("emi amount", "emi", "emi_amount", "min_amt_due", "installment amount", "instalment_amount")
        val stabKeys = listOf("stab amt", "stab", "stab_amt", "stb", "stab amt ", "stab amount", "buck1", "stab_amount", "stb amount", "stb_amount", "settlement amount", "settlement")
        val dueDateKeys = listOf("due date", "due_date", "emi due date", "emi_due_date", "next due date", "next_due_date", "demand_due", "emi_due", "current_due", "cycle", "cycle", "billing cycle", "billing_cycle", "month due", "month_due")
        val addressKeys = listOf("permanent address", "permanent_address", "perm_add1", "address", "current_add1", "current address", "residence address", "communication address", "work_add1", "work address", "assdes")
        val cityKeys = listOf("city", "current_city")
        val stateKeys = listOf("state", "current_state")
        val pincodeKeys = listOf("current address pin code", "pincode", "pin_code", "pin code", "pin")
        val bucketKeys = listOf("bucket", "current bucket", "buck1")
        val productKeys = listOf("product", "product", "product name", "loan product", "loan type", "scheme", "sub product", "bus_vertical_name", "bus_vertical_name", "vertical", "business_vertical", "product_name")
        val assetKeys = listOf("asset", "asset", "asset type", "asset_type", "vehicle type", "vehicle_type", "category", "category", "loan asset", "loan_asset")
        val assetNameKeys = listOf("asset name", "asset_name", "product name", "product_name", "vehicle model", "vehicle_model", "model", "model", "assdes", "assdes", "description", "description", "vehicle description", "vehicle_description", "asset")

        val nameIdx = headersTrimmed.indexOfFirst { nameKeys.contains(it.lowercase()) }
        val mobileIdx = headersTrimmed.indexOfFirst { mobileKeys.contains(it.lowercase()) }
        val altMobileIdx = headersTrimmed.indexOfFirst { alternateMobileKeys.contains(it.lowercase()) }
        val loanNoIdx = headersTrimmed.indexOfFirst { loanNoKeys.contains(it.lowercase()) }
        val outstandingIdx = headersTrimmed.indexOfFirst { outstandingKeys.contains(it.lowercase()) }
        val emiIdx = headersTrimmed.indexOfFirst { emiKeys.contains(it.lowercase()) }
        val stabIdx = headersTrimmed.indexOfFirst { stabKeys.contains(it.lowercase()) }
        val dueDateIdx = headersTrimmed.indexOfFirst { dueDateKeys.contains(it.lowercase()) }
        val addressIdx = headersTrimmed.indexOfFirst { addressKeys.contains(it.lowercase()) }
        val cityIdx = headersTrimmed.indexOfFirst { cityKeys.contains(it.lowercase()) }
        val stateIdx = headersTrimmed.indexOfFirst { stateKeys.contains(it.lowercase()) }
        val pincodeIdx = headersTrimmed.indexOfFirst { pincodeKeys.contains(it.lowercase()) }
        val bucketIdx = headersTrimmed.indexOfFirst { bucketKeys.contains(it.lowercase()) }
        val productIdx = headersTrimmed.indexOfFirst { productKeys.contains(it.lowercase()) }
        val assetIdx = headersTrimmed.indexOfFirst { assetKeys.contains(it.lowercase()) }
        val assetNameIdx = headersTrimmed.indexOfFirst { assetNameKeys.contains(it.lowercase()) }

        val list = mutableListOf<Customer>()

        // Parse rest of the lines
        for (i in 1 until lines.size) {
            val line = lines[i]
            if (line.trim().isBlank()) continue
            
            // Standard simple CSV split (handling double quotes is a plus, but split by comma is standard)
            // Let's do a safe split that splits by comma but respects values inside double quotes
            val tokens = splitCsvLine(line)
            if (tokens.isEmpty()) continue

            // Fetch helper
            fun getToken(idx: Int): String {
                if (idx in tokens.indices) {
                    return tokens[idx].replace("\"", "").trim()
                }
                return ""
            }

            val loanNo = getToken(loanNoIdx).ifBlank { "MOCK-${UUID.randomUUID().toString().take(6).uppercase()}" }
            val name = getToken(nameIdx).ifBlank { "Customer-${UUID.randomUUID().toString().take(4).uppercase()}" }
            val mobile = getToken(mobileIdx).ifBlank { "9999999999" }
            val altMobile = getToken(altMobileIdx)
            val outstanding = getToken(outstandingIdx).replace(",", "").toDoubleOrNull() ?: 0.0
            val emi = getToken(emiIdx).replace(",", "").toDoubleOrNull() ?: 0.0
            val stab = getToken(stabIdx).replace(",", "").toDoubleOrNull() ?: 0.0
            val dueDate = getToken(dueDateIdx)
            val address = getToken(addressIdx)
            val city = getToken(cityIdx)
            val state = getToken(stateIdx)
            val pincode = getToken(pincodeIdx)
            val bucket = getToken(bucketIdx)
            val product = getToken(productIdx)
            val asset = getToken(assetIdx)
            val assetName = getToken(assetNameIdx)

            val customer = Customer(
                loanNo = loanNo,
                bank = bankName,
                customerName = name,
                mobile = mobile,
                alternateMobile = altMobile,
                outstanding = outstanding,
                emi = emi,
                stab = stab,
                dueDate = dueDate,
                address = address,
                city = city,
                state = state,
                pincode = pincode,
                bucket = bucket,
                product = product,
                asset = asset,
                assetName = assetName,
                status = "Pending",
                remarks = "",
                followUpDate = "",
                ptpAmount = 0.0,
                ptpDate = "",
                paymentDate = "",
                historyJson = "[]"
            )
            list.add(customer)
        }

        return list
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var curVal = StringBuilder()
        var inQuotes = false
        for (ch in line.toCharArray()) {
            if (ch == '\"') {
                inQuotes = !inQuotes
            } else if (ch == ',') {
                if (inQuotes) {
                    curVal.append(ch)
                } else {
                    result.add(curVal.toString())
                    curVal = StringBuilder()
                }
            } else {
                curVal.append(ch)
            }
        }
        result.add(curVal.toString())
        return result
    }

    // Load rich sample cases in both Hindi & English!
    fun loadSampleCases() {
        viewModelScope.launch {
            val sampleCustomers = listOf(
                Customer(
                    loanNo = "AXIS-552093",
                    bank = "Axis Bank",
                    customerName = "Amit Kumar Verma",
                    mobile = "9876543210",
                    alternateMobile = "9123456789",
                    outstanding = 145000.0,
                    emi = 8500.0,
                    stab = 120000.0,
                    dueDate = "2026-07-15",
                    address = "Plot 42, Sector 5, Rohini",
                    city = "Delhi",
                    state = "Delhi",
                    pincode = "110085",
                    bucket = "Bucket 2",
                    product = "Car Loan",
                    asset = "Maruti Swift",
                    assetName = "Maruti Suzuki Swift VXI",
                    status = "Pending",
                    remarks = "New customer this month",
                    historyJson = "[]"
                ),
                Customer(
                    loanNo = "HDB-229402",
                    bank = "HDB Financial",
                    customerName = "Rajesh Sharma",
                    mobile = "9988776655",
                    outstanding = 65000.0,
                    emi = 4200.0,
                    stab = 50000.0,
                    dueDate = "2026-07-10",
                    address = "H-203, Shanti Kunj, Hazratganj",
                    city = "Lucknow",
                    state = "Uttar Pradesh",
                    pincode = "226001",
                    bucket = "Bucket 3",
                    product = "Personal Loan",
                    status = "Pending",
                    historyJson = "[]"
                ),
                Customer(
                    loanNo = "MAH-883294",
                    bank = "Mahindra Finance",
                    customerName = "Ramesh Chand Yadav",
                    mobile = "9414012345",
                    outstanding = 220000.0,
                    emi = 12000.0,
                    stab = 180000.0,
                    dueDate = "2026-07-20",
                    address = "Gram Panchayat Sanganer",
                    city = "Jaipur",
                    state = "Rajasthan",
                    pincode = "302029",
                    bucket = "Bucket X",
                    product = "Tractor Loan",
                    asset = "Tractor",
                    assetName = "Mahindra Arjun 555",
                    status = "Pending",
                    historyJson = "[]"
                ),
                Customer(
                    loanNo = "BAJ-304918",
                    bank = "Bajaj Finance",
                    customerName = "Sanjay Patel",
                    mobile = "9374029481",
                    outstanding = 35000.0,
                    emi = 2500.0,
                    stab = 30000.0,
                    dueDate = "2026-07-05",
                    address = "45, GIDC Naroda Colony",
                    city = "Ahmedabad",
                    state = "Gujarat",
                    pincode = "382330",
                    bucket = "Bucket 1",
                    product = "E-Rickshaw Loan",
                    asset = "E-Rickshaw",
                    assetName = "Mayuri Pro Lux",
                    status = "Pending",
                    historyJson = "[]"
                ),
                Customer(
                    loanNo = "ICICI-774029",
                    bank = "ICICI Bank",
                    customerName = "Vikram Aditya",
                    mobile = "8800112233",
                    outstanding = 340000.0,
                    emi = 18500.0,
                    stab = 310000.0,
                    dueDate = "2026-07-25",
                    address = "Fl-B, Palm Grove Enclave, Indiranagar",
                    city = "Bengaluru",
                    state = "Karnataka",
                    pincode = "560038",
                    bucket = "Bucket 4",
                    product = "Home Loan",
                    status = "Pending",
                    historyJson = "[]"
                )
            )
            repository.insertCustomers(sampleCustomers)
            statusMessage.value = "Hindi/English Rich Sample Dataset Loaded! 5 Cases Added."
        }
    }
}
