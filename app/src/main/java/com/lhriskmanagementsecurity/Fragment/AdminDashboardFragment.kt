package com.lhriskmanagementsecurity.Fragment

import AdminViewModelFactory
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.lhriskmanagementsecurity.Adapter.RecentActivityAdapter
import com.lhriskmanagementsecurity.Adapter.SupervisorAdapter // NEW
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.ViewModal.AdminViewModel
import com.lhriskmanagementsecurity.data.remote.AdminApi
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.repo.AdminRepository
import com.lhriskmanagementsecurity.data.remote.model.AdminStatsDto
import com.lhriskmanagementsecurity.databinding.FragmentAdminDashboardBinding
import com.lhriskmanagementsecurity.databinding.ViewStatTileBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream

class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminViewModel by viewModels {
        AdminViewModelFactory(AdminRepository(ApiClient.create(AdminApi::class.java)))
    }

    private lateinit var recentAdapter: RecentActivityAdapter
    private var supervisorsDialog: AlertDialog? = null // To manage the supervisor dialog state

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Stats row = 4 tiles in order: total users, supervisors, guards, scans today
        setupStatsTiles()

        // Recycler
        recentAdapter = RecentActivityAdapter()
        binding.rvRecent.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = recentAdapter
            addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        }

        // Button: Area-wise report download
        binding.btnDownloadAreaReport.setOnClickListener { showDownloadDialog() }

        // NEW: Button to get all supervisors
        binding.btnGetAllSupervisors.setOnClickListener { showSupervisorsDialog() }

        // Observe dashboard
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.dashboardState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.DashboardState.Idle -> setLoading(false)
                    is AdminViewModel.DashboardState.Loading -> setLoading(true)
                    is AdminViewModel.DashboardState.Success -> {
                        setLoading(false)
                        renderStats(st.data.stats)
                        recentAdapter.submit(st.data.recentActivity)
                    }
                    is AdminViewModel.DashboardState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }

        // Observe downloads (reuse from admin VM)
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.downloadState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.DownloadState.Idle -> { /* no-op */ }
                    is AdminViewModel.DownloadState.Loading -> setLoading(true)
                    is AdminViewModel.DownloadState.Success -> {
                        setLoading(false)
                        Snackbar.make(binding.root, getString(R.string.report_saved, st.fileName), Snackbar.LENGTH_LONG)
                            .setAction(R.string.open) { openFile(st.uri) }
                            .show()
                        viewModel.resetDownloadState()
                    }
                    is AdminViewModel.DownloadState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                        viewModel.resetDownloadState()
                    }
                }
            }
        }

        // NEW: Observe GetSupervisorsState
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getSupervisorsState.collectLatest { state ->
                supervisorsDialog?.let { dialog ->
                    when (state) {
                        is AdminViewModel.GetSupervisorsState.Loading -> {
                            dialog.findViewById<ProgressBar>(R.id.progressBar)?.isVisible = true
                            dialog.findViewById<RecyclerView>(R.id.rvSupervisors)?.isVisible = false
                            dialog.findViewById<TextView>(R.id.tvError)?.isVisible = false
                        }
                        is AdminViewModel.GetSupervisorsState.Success -> {
                            dialog.findViewById<ProgressBar>(R.id.progressBar)?.isVisible = false
                            val adapter = dialog.findViewById<RecyclerView>(R.id.rvSupervisors)?.adapter as? SupervisorAdapter
                            adapter?.submitList(state.supervisors.supervisors)
                            dialog.findViewById<RecyclerView>(R.id.rvSupervisors)?.isVisible = true
                            if (state.supervisors.supervisors.isEmpty()) {
                                dialog.findViewById<TextView>(R.id.tvError)?.apply {
                                    text = "No supervisors found."
                                    isVisible = true
                                }
                            }
                        }
                        is AdminViewModel.GetSupervisorsState.Error -> {
                            dialog.findViewById<ProgressBar>(R.id.progressBar)?.isVisible = false
                            dialog.findViewById<RecyclerView>(R.id.rvSupervisors)?.isVisible = false
                            dialog.findViewById<TextView>(R.id.tvError)?.apply {
                                text = state.message
                                isVisible = true
                            }
                        }
                        is AdminViewModel.GetSupervisorsState.Idle -> {
                            // No-op or dismiss if needed
                        }
                    }
                }
            }
        }

        // Fetch dashboard data
        viewModel.loadDashboard()
    }

    // ... in AdminDashboardFragment.kt

    // ... inside the AdminDashboardFragment class

// In AdminDashboardFragment.kt

// In AdminDashboardFragment.kt

// In AdminDashboardFragment.kt, replace your existing showSupervisorsDialog() function
// with this corrected version.

// In AdminDashboardFragment.kt, replace your existing showSupervisorsDialog() function
// with this corrected version.

    private fun showSupervisorsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_supervisors_list, null)
        val recyclerView = dialogView.findViewById<RecyclerView>(R.id.rvSupervisors)
        val progressBar = dialogView.findViewById<ProgressBar>(R.id.progressBar)
        val tvError = dialogView.findViewById<TextView>(R.id.tvError)
        val etAreaCity = dialogView.findViewById<TextInputEditText>(R.id.etAreaCity)

        val supervisorsAdapter = SupervisorAdapter()
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = supervisorsAdapter
        recyclerView.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))

        progressBar.isVisible = false
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("All Field Officers")
            .setView(dialogView)
            .setPositiveButton("Search", null)
            .setNegativeButton("Cancel") { d, _ -> d.dismiss() }
            .create()

        val dialogScope = CoroutineScope(Dispatchers.Main + Job())

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val areaCity = etAreaCity.text?.toString()?.trim().orEmpty().ifBlank { null }
                viewModel.fetchSupervisors(areaCity = areaCity)
            }
        }

        dialogScope.launch {
            viewModel.getSupervisorsState.collectLatest { state ->
                when (state) {
                    is AdminViewModel.GetSupervisorsState.Loading -> {
                        progressBar.isVisible = true
                        recyclerView.isVisible = false
                        tvError.isVisible = false
                    }
                    is AdminViewModel.GetSupervisorsState.Success -> {
                        progressBar.isVisible = false
                        val supervisors = state.supervisors.supervisors
                        supervisorsAdapter.submitList(supervisors)
                        if (supervisors.isEmpty()) {
                            tvError.apply {
                                text = "No supervisors found."
                                isVisible = true
                            }
                            recyclerView.isVisible = false
                        } else {
                            recyclerView.isVisible = true
                            tvError.isVisible = false
                        }
                    }
                    is AdminViewModel.GetSupervisorsState.Error -> {
                        progressBar.isVisible = false
                        recyclerView.isVisible = false
                        tvError.apply {
                            text = state.message
                            isVisible = true
                        }
                        Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                    }
                    is AdminViewModel.GetSupervisorsState.Idle -> {
                        // Do nothing
                    }
                }
            }
        }

        dialog.setOnDismissListener {
            dialogScope.cancel()
        }

        dialog.show()

        // REMOVED: The initial viewModel.fetchSupervisors() call
    }

    private fun setupStatsTiles() {
        // We included 4 <include/> view_stat_tile. Bind labels once.
        val labels = listOf(
            getString(R.string.total_users),
            getString(R.string.total_supervisors),
            getString(R.string.total_guards),
            getString(R.string.scans_today)
        )
        var idx = 0
        binding.statsRow.children.forEach { view ->
            val tileBinding = ViewStatTileBinding.bind(view)
            tileBinding.tvStatLabel.text = labels[idx]
            tileBinding.tvStatValue.text = "—"
            idx++
        }
    }

    private fun renderStats(stats: AdminStatsDto) {
        val values = listOf(
            stats.totalUsers,
            stats.totalSupervisors,
            stats.totalGuards,
            stats.scansToday
        ).map { it.toString() }

        var idx = 0
        binding.statsRow.children.forEach { view ->
            val tileBinding = ViewStatTileBinding.bind(view)
            tileBinding.tvStatValue.text = values[idx]
            idx++
        }
    }

    private fun showDownloadDialog() {
        val dialogView = layoutInflater.inflate(R.layout.view_three_inputs_dialog, null)
        val tilDays = dialogView.findViewById<TextInputLayout>(R.id.tilFirst)
        val etDays = dialogView.findViewById<TextInputEditText>(R.id.etFirst)
        val tilArea = dialogView.findViewById<TextInputLayout>(R.id.tilSecond)
        val etArea = dialogView.findViewById<TextInputEditText>(R.id.etSecond)
        val tilSite = dialogView.findViewById<TextInputLayout>(R.id.tilThird) // Updated to tilSite
        val etSite = dialogView.findViewById<TextInputEditText>(R.id.etThird) // Updated to etSite

        tilDays.hint = getString(R.string.days_back_hint)
        tilArea.hint = getString(R.string.area_optional_hint)
        tilSite.hint = "Site (optional)" // New hint for the "site" parameter
        etDays.setText("7")

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.download_report_title)
            .setView(dialogView)
            .setPositiveButton(R.string.download) { dialog, _ ->
                val days = etDays.text?.toString()?.trim()?.toIntOrNull() ?: 7
                val area = etArea.text?.toString()?.trim().orEmpty().ifBlank { null }
                val site = etSite.text?.toString()?.trim().orEmpty().ifBlank { null } // Updated to site
                viewModel.fetchAreaWiseReportAndSave(days, area, site) { body, suggested -> // Updated call
                    saveExcelToDownloads(body, suggested)
                }
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
// ... rest of the file remains the same ...

    /** Save to Downloads; return content uri + final name */
    private fun saveExcelToDownloads(body: ResponseBody, suggestedFileName: String): Pair<Uri?, String?> {
        val mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        val fileName = if (suggestedFileName.endsWith(".xlsx", true)) suggestedFileName else "$suggestedFileName.xlsx"

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = requireContext().contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return Pair(null, null)
                resolver.openOutputStream(uri)?.use { out -> body.byteStream().copyTo(out) }
                values.clear(); values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Pair(uri, fileName)
            } else {
                val dir = requireContext().getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                if (dir?.exists() == false) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out -> body.byteStream().copyTo(out) }
                val authority = "${requireContext().packageName}.fileprovider"
                val uri = FileProvider.getUriForFile(requireContext(), authority, file)
                Pair(uri, fileName)
            }
        } catch (_: Exception) {
            Pair(null, null)
        }
    }

    private fun openFile(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(intent) }
            .onFailure { Snackbar.make(binding.root, getString(R.string.no_app_to_open), Snackbar.LENGTH_LONG).show() }
    }

    private fun setLoading(loading: Boolean) {
        binding.root.isEnabled = !loading
        binding.root.alpha = if (loading) 0.6f else 1f
        binding.progressBar.isVisible = loading
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
        supervisorsDialog?.dismiss()
    }
}