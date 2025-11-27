// Fragment/SettingsFragment.kt
package com.lhriskmanagementsecurity.Fragment

import AdminViewModelFactory
import ChangePasswordRequest
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.InputType
import android.view.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.lhriskmanagementsecurity.Activity.LoginActivity
import com.lhriskmanagementsecurity.QrCodeAdapter
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.SettingsAdapter
import com.lhriskmanagementsecurity.SettingsItem
import com.lhriskmanagementsecurity.ViewModal.AdminViewModel
import com.lhriskmanagementsecurity.ViewModal.SupervisorViewModel
import com.lhriskmanagementsecurity.ViewModal.SupervisorViewModelFactory
import com.lhriskmanagementsecurity.data.remote.AdminApi
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.repo.AdminRepository
import com.lhriskmanagementsecurity.auth.TokenManager
import com.lhriskmanagementsecurity.data.remote.AddAdminRequest
import com.lhriskmanagementsecurity.data.remote.SuperAdminApi
import com.lhriskmanagementsecurity.data.remote.SupervisorApi
import com.lhriskmanagementsecurity.data.repo.SuperAdminRepository
import com.lhriskmanagementsecurity.data.repo.SupervisorRepository
import com.lhriskmanagementsecurity.databinding.FragmentSettingsBinding
import com.lhriskmanagementsecurity.tracking.LocationService
import com.lhriskmanagementsecurity.viewmodel.SuperAdminViewModel
import com.lhriskmanagementsecurity.viewmodel.SuperAdminViewModelFactory
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SettingsFragment : Fragment(){

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private var settingsList: ArrayList<SettingsItem> = arrayListOf()
    private lateinit var adapter: SettingsAdapter

    // --- Wire AdminViewModel ---
    private val adminApi by lazy { ApiClient.create(AdminApi::class.java) }
    private val adminRepo by lazy { AdminRepository(adminApi) }
    private val adminVm by viewModels<AdminViewModel> { AdminViewModelFactory(adminRepo) }

    // -- Wire SupervisorViewModel --
    private val supervisorApi by lazy { ApiClient.create(SupervisorApi::class.java) }
    private val supervisorRepo by lazy { SupervisorRepository(supervisorApi) }
    private val supervisorVm by viewModels<SupervisorViewModel> { SupervisorViewModelFactory(supervisorRepo) }
    private val superAdminViewModel: SuperAdminViewModel by viewModels {
        SuperAdminViewModelFactory(SuperAdminRepository(ApiClient.create(SuperAdminApi::class.java)))
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupActionBar()
        initializeSettingsList()
        setupRecyclerView()
        observeAddSupervisorState()
    }

    private fun initializeSettingsList() {
        settingsList = arrayListOf()
        val userRole = TokenManager.getPrimaryRole()

        if (userRole == "GUARD") {
            settingsList.add(
                SettingsItem(
                    ContextCompat.getDrawable(context ?: return, R.drawable.left) ?: return,
                    ContextCompat.getString(context ?: return, R.string.profile)
                )
            )
        }

        // in initializeSettingsList()
        if (userRole == "ADMIN") {
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_add)!!, "Add Field Officer"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_delete)!!, "Delete Field Officer"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_pass)!!, "Change Field Officer Password"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_qr)!!, "Create Site QR for field officers"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_qr)!!, "List Site QRs of field officers")) // ✅ NEW
        }


        if (userRole == "SUPERVISOR") {
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_add)!!, "Add Supervisor"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_delete)!!, "Delete Supervisor"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_qr)!!, "Site QR"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_qr)!!, "List Site QRs")) // Add this
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_pass)!!, "Change Supervisor Password")) // NEW
        }

        if (userRole == "SUPER_ADMIN") {
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_add)!!, "Add State Admin"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_delete)!!, "Delete State Admin"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_pass)!!, "Change State Admin Password"))
            settingsList.add(SettingsItem(requireContext().getDrawable(R.drawable.ic_pass)!!, "Change Super Admin Password"))
        }


        settingsList.add(
            SettingsItem(
                requireContext().getDrawable(R.drawable.log_out)!!,
                getString(R.string.log_out)
            )
        )
    }

    private fun setupRecyclerView() {
        adapter = SettingsAdapter(requireContext(), settingsList) { settingsItem ->
            when (settingsItem.name) {
                getString(R.string.profile) -> findNavController().navigate(R.id.action_settingsFragment_to_profileFragment)
                getString(R.string.log_out) -> showLogoutPopup()
                "Add Field Officer" -> showAddSupervisorDialog()
                "Add Supervisor" -> showAddGuardDialog()
                "Delete Supervisor" -> showDeleteGuardDialog()
                "Delete Field Officer" -> showDeleteSupervisorDialog()
                "Add State Admin" -> showAddStateAdminDialog()
                "Delete State Admin" -> showDeleteStateAdminDialog()
                "Change State Admin Password" -> showChangeAdminPasswordDialog()
                "Change Field Officer Password" -> showChangeSupervisorPasswordDialog()
                "Change Supervisor Password" -> showChangeGuardPasswordDialog()
                "Change Super Admin Password" -> showChangeSuperAdminPasswordDialog()
                "Create Site QR for field officers" -> showAdminCreateQrDialog()
                "List Site QRs of field officers" -> showAdminQrCodeListDialog()
                "Site QR" -> showCreateQrDialog()
                "List Site QRs" -> showQrCodeListDialog()
                getString(R.string.change_password) -> findNavController().navigate(R.id.action_settingsFragment_to_changePasswordFragment)
                getString(R.string.legal_policy) -> findNavController().navigate(R.id.action_settingsFragment_to_profileFragment)
                else -> findNavController().navigate(R.id.action_settingsFragment_to_profileFragment)
            }
        }
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@SettingsFragment.adapter
            setHasFixedSize(true)
        }
    }

    private fun showAdminCreateQrDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_create_qr)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etSite = dialog.findViewById<TextInputEditText>(R.id.etSite)
        val etPost = dialog.findViewById<TextInputEditText>(R.id.etOrganization) // rename if needed
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val btnCreate = dialog.findViewById<Button>(R.id.btnCreateQr)
        val main = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnCreate.setOnClickListener {
            adminVm.createAdminQrAndSave(
                site = etSite.text?.toString().orEmpty(),
                postName = etPost.text?.toString().orEmpty(),
                saveToDisk = { body, name -> saveQrPngToPictures(body, name) }
            )
        }

        viewLifecycleOwner.lifecycleScope.launch {
            adminVm.createQrState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.CreateQrState.Loading -> {
                        progress.visibility = View.VISIBLE
                        main.alpha = 0.5f
                        btnCreate.isEnabled = false
                    }
                    is AdminViewModel.CreateQrState.Success -> {
                        progress.visibility = View.GONE
                        main.alpha = 1f
                        btnCreate.isEnabled = true
                        Toast.makeText(requireContext(), "QR saved as ${st.fileName}", Toast.LENGTH_LONG).show()
                        showQrPreview(st.uri)
                        adminVm.resetCreateQrState()
                        dialog.dismiss()
                    }
                    is AdminViewModel.CreateQrState.Error -> {
                        progress.visibility = View.GONE
                        main.alpha = 1f
                        btnCreate.isEnabled = true
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }


    private fun showAdminQrCodeListDialog() {
        val dialog = Dialog(requireContext(), android.R.style.Theme_Material_Light_NoActionBar_Fullscreen)
        dialog.setContentView(R.layout.dialog_qr_list)

        val etSite = dialog.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etSiteFilter)
        val btnSearch = dialog.findViewById<Button>(R.id.btnSearch)
        val btnClose = dialog.findViewById<Button>(R.id.btnClose)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val recyclerView = dialog.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvQrCodes)
        val mainLayout = dialog.findViewById<LinearLayout>(R.id.llMain)

        val qrCodeAdapter = QrCodeAdapter()
        recyclerView.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        recyclerView.adapter = qrCodeAdapter

        btnClose.setOnClickListener { dialog.dismiss() }

        btnSearch.setOnClickListener {
            val siteName = etSite.text?.toString().orEmpty()
            if (siteName.isBlank()) {
                Toast.makeText(requireContext(), "Enter a site name", Toast.LENGTH_SHORT).show()
            } else {
                adminVm.loadQrCodes(siteName)
            }
        }

        // Observe Admin QR code state
        viewLifecycleOwner.lifecycleScope.launch {
            adminVm.qrCodesState.collectLatest { state ->
                when (state) {
                    is AdminViewModel.QrCodesState.Loading -> {
                        progress.visibility = View.VISIBLE
                        mainLayout.alpha = 0.5f
                        btnSearch.isEnabled = false
                    }
                    is AdminViewModel.QrCodesState.Success -> {
                        progress.visibility = View.GONE
                        mainLayout.alpha = 1f
                        btnSearch.isEnabled = true
                        qrCodeAdapter.submitList(state.data.qrCodes)
                        Toast.makeText(requireContext(), state.data.message, Toast.LENGTH_SHORT).show()
                    }
                    is AdminViewModel.QrCodesState.Error -> {
                        progress.visibility = View.GONE
                        mainLayout.alpha = 1f
                        btnSearch.isEnabled = true
                        qrCodeAdapter.submitList(emptyList())
                        Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }


    private fun showChangeGuardPasswordDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_change_password) // reuse same XML
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etPhone = dialog.findViewById<TextInputEditText>(R.id.etPhone)
        val etPassword = dialog.findViewById<TextInputEditText>(R.id.etPassword)
        val btnChange = dialog.findViewById<Button>(R.id.btnChangePassword)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val main = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnChange.setOnClickListener {
            val email = etEmail.text?.toString().orEmpty().ifBlank { null }
            val phone = etPhone.text?.toString().orEmpty().ifBlank { null }
            val newPassword = etPassword.text?.toString().orEmpty()
            supervisorVm.changeGuardPassword(email, phone, newPassword)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            supervisorVm.changeGuardPasswordState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.ChangeGuardPasswordState.Loading -> {
                        progress.isVisible = true
                        main.alpha = 0.5f
                        btnChange.isEnabled = false
                    }
                    is SupervisorViewModel.ChangeGuardPasswordState.Success -> {
                        progress.isVisible = false
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        supervisorVm.resetChangeGuardPasswordState()
                        dialog.dismiss()
                    }
                    is SupervisorViewModel.ChangeGuardPasswordState.Error -> {
                        progress.isVisible = false
                        main.alpha = 1f
                        btnChange.isEnabled = true
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }


    private fun showChangeSupervisorPasswordDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_change_password) // reuse same XML
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etPhone = dialog.findViewById<TextInputEditText>(R.id.etPhone)
        val etPassword = dialog.findViewById<TextInputEditText>(R.id.etPassword)
        val btnChange = dialog.findViewById<Button>(R.id.btnChangePassword)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val main = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnChange.setOnClickListener {
            val email = etEmail.text?.toString().orEmpty().ifBlank { null }
            val phone = etPhone.text?.toString().orEmpty().ifBlank { null }
            val newPassword = etPassword.text?.toString().orEmpty()
            adminVm.changeSupervisorPassword(email, phone, newPassword)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            adminVm.changeSupervisorPasswordState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.ChangeSupervisorPasswordState.Loading -> {
                        progress.isVisible = true
                        main.alpha = 0.5f
                        btnChange.isEnabled = false
                    }
                    is AdminViewModel.ChangeSupervisorPasswordState.Success -> {
                        progress.isVisible = false
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        adminVm.resetChangeSupervisorPasswordState()
                        dialog.dismiss()
                    }
                    is AdminViewModel.ChangeSupervisorPasswordState.Error -> {
                        progress.isVisible = false
                        main.alpha = 1f
                        btnChange.isEnabled = true
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }


    private fun showChangeAdminPasswordDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_change_password) // <-- create this XML
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etPhone = dialog.findViewById<TextInputEditText>(R.id.etPhone)
        val etPassword = dialog.findViewById<TextInputEditText>(R.id.etPassword)
        val btnChange = dialog.findViewById<Button>(R.id.btnChangePassword)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val main = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnChange.setOnClickListener {
            val email = etEmail.text?.toString().orEmpty().ifBlank { null }
            val phone = etPhone.text?.toString().orEmpty().ifBlank { null }
            val newPassword = etPassword.text?.toString().orEmpty()

            superAdminViewModel.changeUserPassword(
                ChangePasswordRequest(
                    userEmail = email,
                    userPhone = phone,
                    newPassword = newPassword
                )
            )
        }

        // Observe state
        lifecycleScope.launch {
            superAdminViewModel.changePasswordState.collectLatest { st ->
                when (st) {
                    is SuperAdminViewModel.ChangePasswordState.Loading -> {
                        progress.isVisible = true
                        main.alpha = 0.5f
                        btnChange.isEnabled = false
                    }
                    is SuperAdminViewModel.ChangePasswordState.Success -> {
                        progress.isVisible = false
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        superAdminViewModel.resetChangePasswordState()
                        dialog.dismiss()
                    }
                    is SuperAdminViewModel.ChangePasswordState.Error -> {
                        progress.isVisible = false
                        main.alpha = 1f
                        btnChange.isEnabled = true
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }

    private fun showQrCodeListDialog() {
        val dialog = Dialog(requireContext(), android.R.style.Theme_Material_Light_NoActionBar_Fullscreen)
        dialog.setContentView(R.layout.dialog_qr_list)

        val etSite = dialog.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etSiteFilter)
        val btnSearch = dialog.findViewById<Button>(R.id.btnSearch)
        val btnClose = dialog.findViewById<Button>(R.id.btnClose)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val recyclerView = dialog.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.rvQrCodes)
        val mainLayout = dialog.findViewById<LinearLayout>(R.id.llMain)

        val qrCodeAdapter = QrCodeAdapter()
        recyclerView.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        recyclerView.adapter = qrCodeAdapter

        btnClose.setOnClickListener { dialog.dismiss() }

        btnSearch.setOnClickListener {
            val siteName = etSite.text?.toString().orEmpty()
            if (siteName.isBlank()) {
                Toast.makeText(requireContext(), "Enter a site name", Toast.LENGTH_SHORT).show()
            } else {
                supervisorVm.loadQrCodes(siteName)
            }
        }

        // Observe changes
        viewLifecycleOwner.lifecycleScope.launch {
            supervisorVm.qrCodesState.collectLatest { state ->
                when (state) {
                    is SupervisorViewModel.QrCodesState.Loading -> {
                        progress.visibility = View.VISIBLE
                        mainLayout.alpha = 0.5f
                        btnSearch.isEnabled = false
                    }
                    is SupervisorViewModel.QrCodesState.Success -> {
                        progress.visibility = View.GONE
                        mainLayout.alpha = 1f
                        btnSearch.isEnabled = true
                        qrCodeAdapter.submitList(state.data.qrCodes)
                        Toast.makeText(requireContext(), state.data.message, Toast.LENGTH_SHORT).show()
                    }
                    is SupervisorViewModel.QrCodesState.Error -> {
                        progress.visibility = View.GONE
                        mainLayout.alpha = 1f
                        btnSearch.isEnabled = true
                        qrCodeAdapter.submitList(emptyList())
                        Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }


    private fun showCreateQrDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_create_qr)  // layout added below
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etOrg = dialog.findViewById<TextInputEditText>(R.id.etOrganization)
        val etSite = dialog.findViewById<TextInputEditText>(R.id.etSite)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val btnCreate = dialog.findViewById<Button>(R.id.btnCreateQr)
        val main = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnCreate.setOnClickListener {
            supervisorVm.createQrAndThenSave(
                organization = etOrg.text?.toString().orEmpty(),
                site = etSite.text?.toString().orEmpty(),
                saveToDisk = { body, suggestedName -> saveQrPngToPictures(body, suggestedName) }
            )
        }

        // loading
        viewLifecycleOwner.lifecycleScope.launch {
            supervisorVm.createQrState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.CreateQrState.Loading -> {
                        progress.visibility = View.VISIBLE
                        main.alpha = 0.5f
                        btnCreate.isEnabled = false
                    }
                    else -> {
                        progress.visibility = View.GONE
                        main.alpha = 1f
                        btnCreate.isEnabled = true
                    }
                }
            }
        }

        // success/error + preview
        viewLifecycleOwner.lifecycleScope.launch {
            supervisorVm.createQrState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.CreateQrState.Success -> {
                        Toast.makeText(requireContext(), "Saved: ${st.fileName}", Toast.LENGTH_LONG).show()
                        // Optional quick preview
                        showQrPreview(st.uri)
                        supervisorVm.resetCreateQrState()
                        dialog.dismiss()
                    }
                    is SupervisorViewModel.CreateQrState.Error -> {
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }

    private fun showQrPreview(uri: android.net.Uri) {
        val d = Dialog(requireContext())
        d.setContentView(R.layout.dialog_qr_preview)
        d.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val iv = d.findViewById<ImageView>(R.id.ivQr)
        val btnShare = d.findViewById<Button>(R.id.btnShare)
        val btnClose = d.findViewById<Button>(R.id.btnClose)

        iv.setImageURI(uri)

        btnShare.setOnClickListener {
            shareQrImage(uri)
        }

        btnClose.setOnClickListener { d.dismiss() }

        d.show()
    }

    private fun shareQrImage(uri: android.net.Uri) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, "Share QR Code via"))
    }

    private suspend fun saveQrPngToPictures(
        body: okhttp3.ResponseBody,
        suggestedName: String
    ): Pair<android.net.Uri?, String?> {
        return try {
            val resolver = requireContext().contentResolver
            val fileName = if (suggestedName.endsWith(".png", true)) suggestedName else "$suggestedName.png"
            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/QRCodes")
                put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri == null) return Pair(null, null)

            resolver.openOutputStream(uri)?.use { out ->
                body.byteStream().use { input -> input.copyTo(out) }
            }

            contentValues.clear()
            contentValues.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)

            Pair(uri, fileName)
        } catch (e: Exception) {
            Pair(null, null)
        }
    }

    private fun showDeleteSupervisorDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_delete_supervisor)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etName = dialog.findViewById<TextInputEditText>(R.id.etName)
        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etArea = dialog.findViewById<TextInputEditText>(R.id.etArea)
        // NEW: Add phone number field
        val etPhone = dialog.findViewById<TextInputEditText>(R.id.etPhone)
        val tilPhone = dialog.findViewById<TextInputLayout>(R.id.tilPhone)

        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val btnDelete = dialog.findViewById<Button>(R.id.btnDeleteSupervisor)
        val main = dialog.findViewById<LinearLayout>(R.id.llMain)

        // Optional: Update hints or input types
        tilPhone?.hint = "Phone (optional)"
        etPhone.inputType = InputType.TYPE_CLASS_PHONE

        btnDelete.setOnClickListener {
            val name = etName.text?.toString().orEmpty()
            val area = etArea.text?.toString().orEmpty()
            val email = etEmail.text?.toString().orEmpty().ifBlank { null }
            val phone = etPhone.text?.toString().orEmpty().ifBlank { null }

            // Pass both email and phone; viewModel will handle which one is used
            adminVm.deleteSupervisor(name = name, area = area, email = email, phone = phone)
        }

        // Loading state
        viewLifecycleOwner.lifecycleScope.launch {
            adminVm.deleteSupervisorState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.DeleteSupervisorState.Loading -> {
                        progress.visibility = View.VISIBLE
                        main.alpha = 0.5f
                        btnDelete.isEnabled = false
                    }
                    else -> {
                        progress.visibility = View.GONE
                        main.alpha = 1f
                        btnDelete.isEnabled = true
                    }
                }
            }
        }

        // Success / Error
        viewLifecycleOwner.lifecycleScope.launch {
            adminVm.deleteSupervisorState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.DeleteSupervisorState.Success -> {
                        // Corrected message with new fields
                        val message = "${st.message}. Deleted by ${st.deletedBy}, using contact: ${st.contactUsed}."
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                        adminVm.resetDeleteSupervisorState()
                        dialog.dismiss()
                    }
                    is AdminViewModel.DeleteSupervisorState.Error -> {
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }

    private fun showDeleteGuardDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_delete_guard) // see layout below
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etName = dialog.findViewById<TextInputEditText>(R.id.etName)
        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etPhone = dialog.findViewById<TextInputEditText>(R.id.etPhone)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val btnDelete = dialog.findViewById<Button>(R.id.btnDeleteGuard)
        val mainLayout = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnDelete.setOnClickListener {
            supervisorVm.deleteGuard(
                name = etName.text?.toString().orEmpty(),
                email = etEmail.text?.toString().orEmpty(),
                phone = etPhone.text?.toString().orEmpty()
            )
        }

        // In SettingsFragment.kt inside showDeleteGuardDialog()
        viewLifecycleOwner.lifecycleScope.launch {
            supervisorVm.deleteGuardState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.DeleteGuardState.Success -> {
                        // Now, the 'st' object only has a message
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        supervisorVm.resetDeleteGuardState()
                        dialog.dismiss()
                    }
                    is SupervisorViewModel.DeleteGuardState.Error -> {
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    is SupervisorViewModel.DeleteGuardState.Loading -> {
                        progress.visibility = View.VISIBLE
                        mainLayout.alpha = 0.5f
                        btnDelete.isEnabled = false
                    }
                    is SupervisorViewModel.DeleteGuardState.Idle -> Unit
                }
            }
        }

        // Success / Error
        viewLifecycleOwner.lifecycleScope.launch {
            supervisorVm.deleteGuardState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.DeleteGuardState.Success -> {
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        supervisorVm.resetDeleteGuardState()
                        dialog.dismiss()
                    }
                    is SupervisorViewModel.DeleteGuardState.Error -> {
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }


    private fun showAddGuardDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_add_guard)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etName = dialog.findViewById<TextInputEditText>(R.id.etName)
        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = dialog.findViewById<TextInputEditText>(R.id.etPassword)
        val etPhone = dialog.findViewById<TextInputEditText>(R.id.etPhone)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val btnAdd = dialog.findViewById<Button>(R.id.btnAddGuard)
        val mainLayout = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnAdd.setOnClickListener {
            supervisorVm.addGuard(
                name = etName.text?.toString().orEmpty(),
                email = etEmail.text?.toString().orEmpty(),
                password = etPassword.text?.toString().orEmpty(),
                phone = etPhone.text?.toString().orEmpty()
            )
        }

        // Loading state
        viewLifecycleOwner.lifecycleScope.launch {
            supervisorVm.addGuardState.collectLatest { st ->
                when (st) {
                    is com.lhriskmanagementsecurity.ViewModal.SupervisorViewModel.AddGuardState.Loading -> {
                        progress.visibility = View.VISIBLE
                        mainLayout.alpha = 0.5f
                        btnAdd.isEnabled = false
                    }
                    else -> {
                        progress.visibility = View.GONE
                        mainLayout.alpha = 1f
                        btnAdd.isEnabled = true
                    }
                }
            }
        }

        // Success / Error
        viewLifecycleOwner.lifecycleScope.launch {
            supervisorVm.addGuardState.collectLatest { st ->
                when (st) {
                    is com.lhriskmanagementsecurity.ViewModal.SupervisorViewModel.AddGuardState.Success -> {
                        val extra = if (st.credentialsSent) " Credentials emailed." else ""
                        Toast.makeText(requireContext(), st.message + extra, Toast.LENGTH_LONG).show()
                        supervisorVm.resetAddGuardState()
                        dialog.dismiss()
                    }
                    is com.lhriskmanagementsecurity.ViewModal.SupervisorViewModel.AddGuardState.Error -> {
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }


    private fun showChangeSuperAdminPasswordDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_progress_otp) // layout below
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val tvStatus = dialog.findViewById<TextView>(R.id.tvStatus)
        progress.isVisible = true
        tvStatus.text = "Sending OTP to your registered email..."

        superAdminViewModel.requestPasswordChangeOtp()

        lifecycleScope.launch {
            superAdminViewModel.requestOtpState.collectLatest { st ->
                when (st) {
                    is SuperAdminViewModel.RequestOtpState.Loading -> {
                        progress.isVisible = true
                        tvStatus.text = "Sending OTP..."
                    }
                    is SuperAdminViewModel.RequestOtpState.Success -> {
                        progress.isVisible = false
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        superAdminViewModel.resetRequestOtpState()
                        dialog.dismiss()
                        showOtpAndPasswordDialog()
                    }
                    is SuperAdminViewModel.RequestOtpState.Error -> {
                        progress.isVisible = false
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        superAdminViewModel.resetRequestOtpState()
                        dialog.dismiss()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }

    private fun showOtpAndPasswordDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_change_password_with_otp) // layout below
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etOtp = dialog.findViewById<TextInputEditText>(R.id.etOtp)
        val etPassword = dialog.findViewById<TextInputEditText>(R.id.etPassword)
        val btnChange = dialog.findViewById<Button>(R.id.btnChangePassword)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val main = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnChange.setOnClickListener {
            val otp = etOtp.text?.toString().orEmpty()
            val newPassword = etPassword.text?.toString().orEmpty()
            superAdminViewModel.changePassword(otp, newPassword)
        }

        lifecycleScope.launch {
            superAdminViewModel.finalChangePasswordState.collectLatest { st ->
                when (st) {
                    is SuperAdminViewModel.FinalChangePasswordState.Loading -> {
                        progress.isVisible = true
                        main.alpha = 0.5f
                        btnChange.isEnabled = false
                    }
                    is SuperAdminViewModel.FinalChangePasswordState.Success -> {
                        progress.isVisible = false
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        superAdminViewModel.resetFinalChangePasswordState()
                        dialog.dismiss()
                    }
                    is SuperAdminViewModel.FinalChangePasswordState.Error -> {
                        progress.isVisible = false
                        main.alpha = 1f
                        btnChange.isEnabled = true
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }



    // Simple dialog with TextInputLayouts (no extra XML needed)
// Fragment/SettingsFragment.kt

    private fun showAddSupervisorDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_add_supervisor)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        // Views
        val etName = dialog.findViewById<TextInputEditText>(R.id.etName)
        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = dialog.findViewById<TextInputEditText>(R.id.etPassword)
        val etArea = dialog.findViewById<TextInputEditText>(R.id.etArea)
        // NEW: Add phone number field
        val etPhone = dialog.findViewById<TextInputEditText>(R.id.etPhone)
        val tilPhone = dialog.findViewById<TextInputLayout>(R.id.tilPhone) // Assuming you have a TextInputLayout for it

        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val btnAdd = dialog.findViewById<Button>(R.id.btnAddSupervisor)
        val mainLayout = dialog.findViewById<LinearLayout>(R.id.llMain)

        // Optional: Update hints or input types if needed
        etPhone.inputType = InputType.TYPE_CLASS_PHONE
        tilPhone?.hint = "Phone (optional)"

        btnAdd.setOnClickListener {
            adminVm.addSupervisor(
                name = etName.text?.toString().orEmpty(),
                email = etEmail.text?.toString().orEmpty().ifBlank { null },
                password = etPassword.text?.toString().orEmpty(),
                areaCity = etArea.text?.toString().orEmpty(),
                phone = etPhone.text?.toString().orEmpty().ifBlank { null } // Pass phone number
            )
        }

        // Loading UI inside dialog
        viewLifecycleOwner.lifecycleScope.launch {
            adminVm.addSupervisorState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.AddSupervisorState.Loading -> {
                        progress.visibility = View.VISIBLE
                        mainLayout.alpha = 0.5f
                        btnAdd.isEnabled = false
                    }
                    else -> {
                        progress.visibility = View.GONE
                        mainLayout.alpha = 1f
                        btnAdd.isEnabled = true
                    }
                }
            }
        }

        // Success/Error handling
        viewLifecycleOwner.lifecycleScope.launch {
            adminVm.addSupervisorState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.AddSupervisorState.Success -> {
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        adminVm.resetAddSupervisorState()
                        dialog.dismiss()
                    }
                    is AdminViewModel.AddSupervisorState.Error -> {
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        // keep dialog open for corrections
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }

    private fun observeAddSupervisorState() {
        // no-op here; handled inside dialog for tight UX feedback
    }

    private fun showLogoutPopup() {
        val dialog = Dialog(context ?: return)
        dialog.setContentView(R.layout.logout_popup)

        val btnCancel = dialog.findViewById<Button>(R.id.btnCancel)
        val btnLogout = dialog.findViewById<Button>(R.id.btnLogout)

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnLogout.setOnClickListener {
            // Stop live tracking service
            val intent = Intent(requireContext(), LocationService::class.java)
            requireContext().stopService(intent)

            TokenManager.clear()
            val i = Intent(requireContext(), LoginActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            startActivity(i)
            requireActivity().finish()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun setupActionBar() {
        (activity as? AppCompatActivity)?.setSupportActionBar(binding.tbSettings.toolbar)
        binding.tbSettings.tvToolbar.text = getString(R.string.settings)
        (activity as? AppCompatActivity)?.supportActionBar?.apply {
            title = null
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }
        binding.tbSettings.toolbar.setNavigationOnClickListener { requireActivity().onBackPressed() }
    }

    private fun showAddStateAdminDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_add_admin) // <-- create XML
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etName = dialog.findViewById<TextInputEditText>(R.id.etName)
        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = dialog.findViewById<TextInputEditText>(R.id.etPassword)
        val etPhone = dialog.findViewById<TextInputEditText>(R.id.etPhone)
        val etState = dialog.findViewById<TextInputEditText>(R.id.etState)
        val btnAdd = dialog.findViewById<Button>(R.id.btnAddAdmin)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val main = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnAdd.setOnClickListener {
            superAdminViewModel.addAdmin(
                AddAdminRequest(
                    email = etEmail.text?.toString().orEmpty(),
                    name = etName.text?.toString().orEmpty(),
                    password = etPassword.text?.toString().orEmpty(),
                    phone = etPhone.text?.toString().orEmpty(),
                    state = etState.text?.toString().orEmpty()
                )
            )
        }

        lifecycleScope.launch {
            superAdminViewModel.addAdminState.collectLatest { st ->
                when (st) {
                    is SuperAdminViewModel.AddAdminState.Loading -> {
                        progress.isVisible = true
                        main.alpha = 0.5f
                        btnAdd.isEnabled = false
                    }
                    is SuperAdminViewModel.AddAdminState.Success -> {
                        progress.isVisible = false
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                        superAdminViewModel.resetAddAdminState()
                        dialog.dismiss()
                    }
                    is SuperAdminViewModel.AddAdminState.Error -> {
                        progress.isVisible = false
                        main.alpha = 1f
                        btnAdd.isEnabled = true
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }

    private fun showDeleteStateAdminDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_delete_admin) // <-- create XML
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val etName = dialog.findViewById<TextInputEditText>(R.id.etName)
        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etPhone = dialog.findViewById<TextInputEditText>(R.id.etPhone)
        val btnDelete = dialog.findViewById<Button>(R.id.btnDeleteAdmin)
        val progress = dialog.findViewById<ProgressBar>(R.id.progressBar)
        val main = dialog.findViewById<LinearLayout>(R.id.llMain)

        btnDelete.setOnClickListener {
            superAdminViewModel.deleteAdmin(
                name = etName.text?.toString().orEmpty(),
                email = etEmail.text?.toString().orEmpty().ifBlank { null },
                phone = etPhone.text?.toString().orEmpty().ifBlank { null }
            )
        }

        lifecycleScope.launch {
            superAdminViewModel.deleteAdminState.collectLatest { st ->
                when (st) {
                    is SuperAdminViewModel.DeleteAdminState.Loading -> {
                        progress.isVisible = true
                        main.alpha = 0.5f
                        btnDelete.isEnabled = false
                    }
                    is SuperAdminViewModel.DeleteAdminState.Success -> {
                        progress.isVisible = false
                        Toast.makeText(
                            requireContext(),
                            "${st.message}. Deleted by ${st.deletedBy}, contact used: ${st.contactUsed}",
                            Toast.LENGTH_LONG
                        ).show()
                        superAdminViewModel.resetDeleteAdminState()
                        dialog.dismiss()
                    }
                    is SuperAdminViewModel.DeleteAdminState.Error -> {
                        progress.isVisible = false
                        main.alpha = 1f
                        btnDelete.isEnabled = true
                        Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                    }
                    else -> Unit
                }
            }
        }

        dialog.show()
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
