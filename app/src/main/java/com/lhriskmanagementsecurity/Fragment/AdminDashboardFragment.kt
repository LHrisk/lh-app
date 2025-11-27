package com.lhriskmanagementsecurity.Fragment

import AdminViewModelFactory
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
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
import com.lhriskmanagementsecurity.Adapter.SupervisorAdapter
import com.lhriskmanagementsecurity.Adapter.SupervisorHistoryAdapter
import com.lhriskmanagementsecurity.Adapter.SupervisorTrackingAdapter
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.ViewModal.AdminViewModel
import com.lhriskmanagementsecurity.ViewModal.TrackingViewModel
import com.lhriskmanagementsecurity.ViewModal.TrackingViewModelFactory
import com.lhriskmanagementsecurity.auth.TokenManager
import com.lhriskmanagementsecurity.data.remote.AdminApi
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.TrackingApi
import com.lhriskmanagementsecurity.data.repo.AdminRepository
import com.lhriskmanagementsecurity.data.remote.model.AdminDashboardResponse
import com.lhriskmanagementsecurity.data.remote.model.AdminStatsDto
import com.lhriskmanagementsecurity.data.remote.model.AllSupervisorsTrackingResponse
import com.lhriskmanagementsecurity.data.remote.model.RecentActivity
import com.lhriskmanagementsecurity.data.remote.model.SupervisorHistoryResponse
import com.lhriskmanagementsecurity.data.remote.model.SupervisorTrackingItem
import com.lhriskmanagementsecurity.data.remote.model.User
import com.lhriskmanagementsecurity.data.repo.TrackingRepository
import com.lhriskmanagementsecurity.databinding.FragmentAdminDashboardBinding
import com.lhriskmanagementsecurity.databinding.ViewStatTileBinding
import com.lhriskmanagementsecurity.ui.adapters.RecentActivityDetailAdapter_2
import com.lhriskmanagementsecurity.ui.adapters.UserDetailAdapter_2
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
    private var supervisorsDialog: AlertDialog? = null

    private val trackingViewModel: TrackingViewModel by viewModels {
        TrackingViewModelFactory(
            TrackingRepository(ApiClient.create(TrackingApi::class.java))
        )
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupStatsTiles()

        // ---- Recent Activities ----
        recentAdapter = RecentActivityAdapter()
        binding.rvRecent.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = recentAdapter
            addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        }

        // ---- Buttons ----
        binding.btnDownloadAreaReport.setOnClickListener { showDownloadDialog() }
        binding.btnGetAllSupervisors.setOnClickListener { showSupervisorsDialog() }
        binding.btnGetAllSupervisorsTracking.setOnClickListener {
            trackingViewModel.getAllSupervisorsTracking()
        }


        viewLifecycleOwner.lifecycleScope.launch {
            trackingViewModel.supervisorHistoryState.collectLatest { st ->
                when (st) {
                    is TrackingViewModel.SupervisorHistoryState.Loading -> setLoading(true)
                    is TrackingViewModel.SupervisorHistoryState.Success -> {
                        setLoading(false)
                        showSupervisorHistoryDialog(st.data)
                    }
                    is TrackingViewModel.SupervisorHistoryState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                    else -> {}
                }
            }
        }



        viewLifecycleOwner.lifecycleScope.launch {
            trackingViewModel.allSupervisorsTrackingState.collectLatest { st ->
                when (st) {
                    is TrackingViewModel.AllSupervisorsTrackingState.Idle -> {}
                    is TrackingViewModel.AllSupervisorsTrackingState.Loading -> setLoading(true)
                    is TrackingViewModel.AllSupervisorsTrackingState.Success -> {
                        setLoading(false)
                        showTrackingDialog(st.data)
                    }
                    is TrackingViewModel.AllSupervisorsTrackingState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }


        //Observer fcm token upload result
        viewLifecycleOwner.lifecycleScope.launch {
            trackingViewModel.registerState.collectLatest { st ->
                when (st) {

                    is TrackingViewModel.RegisterState.Loading -> {
                        Log.d("FCM", "Uploading token...")
                    }

                    is TrackingViewModel.RegisterState.Success -> {
                        Snackbar.make(binding.root, "Device registered for notifications", Snackbar.LENGTH_SHORT).show()
                        trackingViewModel.resetState()
                    }

                    is TrackingViewModel.RegisterState.Error -> {
                        Snackbar.make(binding.root, "FCM Registration Failed: ${st.message}", Snackbar.LENGTH_LONG).show()
                        trackingViewModel.resetState()
                    }
                    else -> {}
                }
            }
        }


        // ---- Observe Dashboard ----
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.dashboardState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.DashboardState.Idle -> setLoading(false)
                    is AdminViewModel.DashboardState.Loading -> setLoading(true)
                    is AdminViewModel.DashboardState.Success -> {
                        setLoading(false)
                        renderStats(st.data.stats)
                        recentAdapter.submit(st.data.recentActivity)
                        setupStatClicks(st.data)
                    }
                    is AdminViewModel.DashboardState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }

        // ---- Observe Download ----
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.downloadState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.DownloadState.Idle -> {}
                    is AdminViewModel.DownloadState.Loading -> setLoading(true)
                    is AdminViewModel.DownloadState.Success -> {
                        setLoading(false)
                        Snackbar.make(
                            binding.root,
                            getString(R.string.report_saved, st.fileName),
                            Snackbar.LENGTH_LONG
                        ).setAction(R.string.open) { openFile(st.uri) }.show()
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

        viewModel.loadDashboard()

        val token = TokenManager.getFcmToken()
        if (!token.isNullOrBlank()) {
            trackingViewModel.registerFcmToken(token)
        }

    }

    // =====================================
    // 🔥 Clickable Stat Tiles
    // =====================================
    private fun setupStatClicks(data: AdminDashboardResponse) {
        val tiles = binding.statsRow.children.toList()

        // Supervisors list
        tiles.getOrNull(0)?.setOnClickListener {
            showUserListDialog("All Field Officers", data.supervisors.map {
                User(name = it.name, contact = it.contact, role = "Field Officers", area = "")
            })
        }

        // Guards list
        tiles.getOrNull(1)?.setOnClickListener {
            showUserListDialog("All Supervisors", data.guards.map {
                User(name = it.name, contact = it.contact, role = "Supervisors", area = "")
            })
        }

        // Scans list
        tiles.getOrNull(2)?.setOnClickListener {
            showRecentActivityDialog(data.recentActivity)
        }
    }

    // =====================================
    // 🔥 Dialog for User List (Supervisors/Guards)
    // =====================================
    private fun showUserListDialog(title: String, users: List<User>) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_admins_list, null)
        val rvList = dialogView.findViewById<RecyclerView>(R.id.rvAdmins)
        val progressBar = dialogView.findViewById<ProgressBar>(R.id.progressBarAdmins)

        progressBar.isVisible = false
        rvList.layoutManager = LinearLayoutManager(requireContext())
        rvList.adapter = UserDetailAdapter_2(users)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }

    // =====================================
    // 🔥 Dialog for Recent Activity List
    // =====================================
    private fun showRecentActivityDialog(activityList: List<RecentActivity>) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_admins_list, null)
        val rvList = dialogView.findViewById<RecyclerView>(R.id.rvAdmins)
        val progressBar = dialogView.findViewById<ProgressBar>(R.id.progressBarAdmins)

        progressBar.isVisible = false
        rvList.layoutManager = LinearLayoutManager(requireContext())
        rvList.adapter = RecentActivityDetailAdapter_2(activityList)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Recent Activities")
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }

    // =====================================
    // Supervisors Dialog (Search)
    // =====================================

    private fun showHoursDialog(supervisorId: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_hours_input, null)
        val etHours = dialogView.findViewById<TextInputEditText>(R.id.etHours)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Enter Hours Back")
            .setView(dialogView)
            .setPositiveButton("Fetch") { _, _ ->
                val hours = etHours.text?.toString()?.trim()?.toIntOrNull() ?: 24
                trackingViewModel.fetchSupervisorHistory(supervisorId, hours)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }



    private fun showSupervisorsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_supervisors_list, null)
        val rv = dialogView.findViewById<RecyclerView>(R.id.rvSupervisors)
        val progress = dialogView.findViewById<ProgressBar>(R.id.progressBar)
        val tvError = dialogView.findViewById<TextView>(R.id.tvError)
        val etAreaCity = dialogView.findViewById<TextInputEditText>(R.id.etAreaCity)

        val adapter = SupervisorAdapter { selectedSupervisor ->
            supervisorsDialog?.dismiss()  // Close list

            showHoursDialog(selectedSupervisor.id)  // 👉 New hours dialog
        }

        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter
        rv.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))

        progress.isVisible = false
        tvError.isVisible = false

        supervisorsDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("All Field Officers")
            .setView(dialogView)
            .setPositiveButton("Search") { _, _ ->
                val areaCity = etAreaCity.text?.toString()?.trim().orEmpty().ifBlank { null }
                viewModel.fetchSupervisors(areaCity)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    // =====================================
    // Stats Setup
    // =====================================
    private fun setupStatsTiles() {
        val labels = listOf(
            getString(R.string.total_supervisors),
            getString(R.string.total_guards),
            getString(R.string.scans_today)
        )
        val visibleTiles = binding.statsRow.children.take(labels.size).toList()
        visibleTiles.forEachIndexed { idx, view ->
            val tileBinding = ViewStatTileBinding.bind(view)
            tileBinding.tvStatLabel.text = labels[idx]
            tileBinding.tvStatValue.text = "—"
        }
        binding.statsRow.children.drop(labels.size).forEach { it.isVisible = false }
    }

    private fun renderStats(stats: AdminStatsDto) {
        val values = listOf(
            stats.totalSupervisors,
            stats.totalGuards,
            stats.scansToday
        ).map { it.toString() }

        binding.statsRow.children.take(values.size).forEachIndexed { idx, view ->
            val tileBinding = ViewStatTileBinding.bind(view)
            tileBinding.tvStatValue.text = values[idx]
        }
    }

    // =====================================
    // Download Area-wise Report
    // =====================================
    private fun showDownloadDialog() {
        val dialogView = layoutInflater.inflate(R.layout.view_three_inputs_dialog, null)
        val tilDays = dialogView.findViewById<TextInputLayout>(R.id.tilFirst)
        val etDays = dialogView.findViewById<TextInputEditText>(R.id.etFirst)
        val tilArea = dialogView.findViewById<TextInputLayout>(R.id.tilSecond)
        val etArea = dialogView.findViewById<TextInputEditText>(R.id.etSecond)
        val tilSite = dialogView.findViewById<TextInputLayout>(R.id.tilThird)
        val etSite = dialogView.findViewById<TextInputEditText>(R.id.etThird)

        tilDays.hint = getString(R.string.days_back_hint)
        tilArea.hint = getString(R.string.area_optional_hint)
        tilSite.hint = "Site (optional)"
        etDays.setText("7")

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.download_report_title)
            .setView(dialogView)
            .setPositiveButton(R.string.download) { dialog, _ ->
                val days = etDays.text?.toString()?.trim()?.toIntOrNull() ?: 7
                val area = etArea.text?.toString()?.trim().orEmpty().ifBlank { null }
                val site = etSite.text?.toString()?.trim().orEmpty().ifBlank { null }

                viewModel.fetchAreaWiseReportAndSave(days, area, site) { body, suggested ->
                    saveExcelToDownloads(body, suggested)
                }
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // =====================================
    // Helpers
    // =====================================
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

    private fun showTrackingDialog(data: AllSupervisorsTrackingResponse) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_supervisor_tracking, null)
        val rvList = dialogView.findViewById<RecyclerView>(R.id.rvSupervisorTracking)
        val progressBar = dialogView.findViewById<ProgressBar>(R.id.progressBarTracking)

        progressBar.isVisible = false

        rvList.layoutManager = LinearLayoutManager(requireContext())
        rvList.adapter = SupervisorTrackingAdapter(data.supervisors)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Real-time Supervisor Tracking (${data.total_supervisors})")
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun showSupervisorHistoryDialog(data: SupervisorHistoryResponse) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_supervisor_history, null)
        val rv = dialogView.findViewById<RecyclerView>(R.id.rvHistory)

        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = SupervisorHistoryAdapter(data.locationHistory)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("${data.supervisor.name} (Last ${data.hoursBack} hrs)")
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }



    override fun onDestroyView() {
        _binding = null
        supervisorsDialog?.dismiss()
        super.onDestroyView()
    }
}
