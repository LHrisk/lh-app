package com.lhriskmanagementsecurity.Fragment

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
import androidx.core.content.FileProvider
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.lhriskmanagementsecurity.Adapter.GuardsAdapter
import com.lhriskmanagementsecurity.Adapter.SiteAdapter
import com.lhriskmanagementsecurity.Adapter.SupervisorRecentAdapter
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.ViewModal.SupervisorViewModel
import com.lhriskmanagementsecurity.ViewModal.SupervisorViewModelFactory
import com.lhriskmanagementsecurity.ViewModal.TrackingViewModel
import com.lhriskmanagementsecurity.ViewModal.TrackingViewModelFactory
import com.lhriskmanagementsecurity.auth.TokenManager
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.SupervisorApi
import com.lhriskmanagementsecurity.data.remote.TrackingApi
import com.lhriskmanagementsecurity.data.remote.model.Guard
import com.lhriskmanagementsecurity.data.repo.SupervisorRepository
import com.lhriskmanagementsecurity.data.remote.model.SupervisorStatsDto
import com.lhriskmanagementsecurity.data.repo.TrackingRepository
import com.lhriskmanagementsecurity.databinding.DialogGuardListBinding
import com.lhriskmanagementsecurity.databinding.DialogSiteListBinding
import com.lhriskmanagementsecurity.databinding.FragmentSupervisorDashboardBinding
import com.lhriskmanagementsecurity.databinding.ViewStatTileBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream
import com.google.android.gms.location.*
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import com.lhriskmanagementsecurity.data.remote.model.CurrentStatusResponse
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay


class SupervisorDashboardFragment : Fragment() {

    private var _binding: FragmentSupervisorDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var siteAdapter: SiteAdapter
    private lateinit var guardsAdapter: GuardsAdapter

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var locationJob: Job? = null

    private val viewModel: SupervisorViewModel by viewModels {
        SupervisorViewModelFactory(
            SupervisorRepository(ApiClient.create(SupervisorApi::class.java))
        )
    }

    private val trackingViewModel: TrackingViewModel by viewModels {
        TrackingViewModelFactory(
            TrackingRepository(ApiClient.create(TrackingApi::class.java))
        )
    }



    private lateinit var recentAdapter: SupervisorRecentAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSupervisorDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Buttons
        binding.btnAddBuilding.setOnClickListener { showAddBuildingDialog() }
        binding.btnDownloadReport.setOnClickListener { showDownloadDialog() }
        binding.btnShowSite.setOnClickListener { viewModel.loadSites() }
        binding.btnShowGaurds.setOnClickListener { viewModel.loadGuards() }
        binding.btnGetCurrentStatus.setOnClickListener {
            trackingViewModel.getCurrentStatus()
        }

        // Stats tiles (labels)
        setupStatsTiles()

        // Recycler
        recentAdapter = SupervisorRecentAdapter()
        binding.rvRecent.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = recentAdapter
            addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        }

        // Initialize the new guards adapter
        guardsAdapter = GuardsAdapter()

        viewLifecycleOwner.lifecycleScope.launch {
            trackingViewModel.currentStatusState.collectLatest { st ->
                when (st) {
                    is TrackingViewModel.CurrentStatusState.Idle -> {}
                    is TrackingViewModel.CurrentStatusState.Loading -> setLoading(true)
                    is TrackingViewModel.CurrentStatusState.Success -> {
                        setLoading(false)
                        showCurrentStatusDialog(st.data)
                    }
                    is TrackingViewModel.CurrentStatusState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }


        //location

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext())

        startLocationUpdates()   // 🔥 auto-start location updates

        viewLifecycleOwner.lifecycleScope.launch {
            trackingViewModel.locationState.collectLatest { st ->
                when (st) {
                    is TrackingViewModel.LocationState.Idle -> {}
                    is TrackingViewModel.LocationState.Loading -> setLoading(true)
                    is TrackingViewModel.LocationState.Success -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                    is TrackingViewModel.LocationState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }


        // Observe the guards state
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.guardsState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.GuardsState.Idle -> { /* no-op */ }
                    is SupervisorViewModel.GuardsState.Loading -> setLoading(true)
                    is SupervisorViewModel.GuardsState.Success -> {
                        setLoading(false)
                        showGuardsDialog(st.data.guards)
                    }
                    is SupervisorViewModel.GuardsState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }

        // Initialize the new site adapter
        siteAdapter = SiteAdapter()

        // Observe the new sites state
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.sitesState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.SitesState.Idle -> { /* no-op */ }
                    is SupervisorViewModel.SitesState.Loading -> setLoading(true)
                    is SupervisorViewModel.SitesState.Success -> {
                        setLoading(false)
                        showSitesDialog(st.data.sites)
                    }
                    is SupervisorViewModel.SitesState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }

        // Observe the new sites state
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.sitesState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.SitesState.Idle -> { /* no-op */ }
                    is SupervisorViewModel.SitesState.Loading -> setLoading(true)
                    is SupervisorViewModel.SitesState.Success -> {
                        setLoading(false)
                        // TODO: Handle the successful response, e.g., update a list
                        Snackbar.make(binding.root, "Found ${st.data.sites.size} sites", Snackbar.LENGTH_LONG).show()
                    }
                    is SupervisorViewModel.SitesState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }

        // Observe dashboard
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.dashboardState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.DashboardState.Idle -> setLoading(false)
                    is SupervisorViewModel.DashboardState.Loading -> setLoading(true)
                    is SupervisorViewModel.DashboardState.Success -> {
                        setLoading(false)
                        renderStats(st.data.statistics)
                        recentAdapter.submit(st.data.recentScans)
                    }
                    is SupervisorViewModel.DashboardState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }

        // Observe report downloads (existing)
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.downloadState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.DownloadState.Idle -> { /* no-op */ }
                    is SupervisorViewModel.DownloadState.Loading -> setLoading(true)
                    is SupervisorViewModel.DownloadState.Success -> {
                        setLoading(false)
                        Snackbar.make(binding.root, getString(R.string.report_saved, st.fileName), Snackbar.LENGTH_LONG)
                            .setAction(R.string.open) { openFile(st.uri) }
                            .show()
                        viewModel.resetDownloadState()
                    }
                    is SupervisorViewModel.DownloadState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                        viewModel.resetDownloadState()
                    }
                }
            }
        }

        // Observe add building state
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.addBuildingState.collectLatest { st ->
                when (st) {
                    is SupervisorViewModel.AddBuildingState.Idle -> { /* no-op */ }
                    is SupervisorViewModel.AddBuildingState.Loading -> setLoading(true)
                    // In SupervisorDashboardFragment.kt

// Inside the `viewLifecycleOwner.lifecycleScope.launch` block
                    is SupervisorViewModel.AddBuildingState.Success -> {
                        setLoading(false)
                        val snackbar = Snackbar.make(binding.root, R.string.building_added_success, Snackbar.LENGTH_LONG)
                        snackbar.addCallback(object : Snackbar.Callback() {
                            override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                                super.onDismissed(transientBottomBar, event)
                                // Reset the state only after the Snackbar is dismissed
                                viewModel.resetAddBuildingState()
                                viewModel.loadDashboard() // Refresh dashboard
                            }
                        })
                        snackbar.show()
                    }
                    is SupervisorViewModel.AddBuildingState.Error -> {
                        setLoading(false)
                        val snackbar = Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG)
                        snackbar.addCallback(object : Snackbar.Callback() {
                            override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                                super.onDismissed(transientBottomBar, event)
                                viewModel.resetAddBuildingState()
                            }
                        })
                        snackbar.show()
                    }
                }
            }
        }

        // Kick off dashboard load
        viewModel.loadDashboard()

    }

    // Add a new method to show the dialog with guards
    private fun showGuardsDialog(guards: List<Guard>) {
        val dialogBinding = DialogGuardListBinding.inflate(layoutInflater)
        guardsAdapter.submitList(guards)

        dialogBinding.rvGuards.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = guardsAdapter
            addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("My Guards")
            .setView(dialogBinding.root)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun setupStatsTiles() {
        val labels = listOf(
            getString(R.string.assigned_guards),
            getString(R.string.qr_locations),
            getString(R.string.today_scans),
            getString(R.string.this_week_scans)
        )
        var idx = 0
        binding.statsRow.children.forEach { view ->
            val tile = ViewStatTileBinding.bind(view)
            tile.tvStatLabel.text = labels[idx]
            tile.tvStatValue.text = "—"
            idx++
        }
    }


    private fun showSitesDialog(sites: List<com.lhriskmanagementsecurity.data.remote.model.SiteWrapper>) { // Change type here
        val dialogBinding = DialogSiteListBinding.inflate(layoutInflater)
        val dialogView = dialogBinding.root

        siteAdapter.submitList(sites)
        dialogBinding.rvSites.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = siteAdapter
            addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("My Sites")
            .setView(dialogView)
            .setPositiveButton("OK", null)
            .show()
    }
    private fun renderStats(stats: SupervisorStatsDto) {
        val values = listOf(
            stats.assignedGuards,
            stats.qrLocations,
            stats.todayScans,
            stats.thisWeekScans
        ).map { it.toString() }

        var idx = 0
        binding.statsRow.children.forEach { view ->
            val tile = ViewStatTileBinding.bind(view)
            tile.tvStatValue.text = values[idx]
            idx++
        }
    }

    private fun showDownloadDialog() {
        val dialogView = layoutInflater.inflate(R.layout.view_two_inputs_dialog, null)
        val tilDays = dialogView.findViewById<TextInputLayout>(R.id.tilFirst)
        val etDays = dialogView.findViewById<TextInputEditText>(R.id.etFirst)
        val tilBuilding = dialogView.findViewById<TextInputLayout>(R.id.tilSecond)
        val etBuilding = dialogView.findViewById<TextInputEditText>(R.id.etSecond)

        tilDays.hint = getString(R.string.days_back_hint)
        tilBuilding.hint = getString(R.string.building_name_optional_hint)
        etDays.setText("7")

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.download_report_title)
            .setView(dialogView)
            .setPositiveButton(R.string.download) { dialog, _ ->
                val days = etDays.text?.toString()?.trim()?.toIntOrNull() ?: 7
                val building = etBuilding.text?.toString()?.trim().orEmpty().ifBlank { null }

                viewModel.fetchExcelAndThenSave(days, building) { body, suggested ->
                    saveExcelToDownloads(body, suggested)
                }
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /** Save ResponseBody to Downloads and return (uri, finalName) */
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
        binding.progressBar?.isVisible = loading
    }

    private fun showAddBuildingDialog() {
        val dialogView = layoutInflater.inflate(R.layout.view_text_input_dialog, null)
        val til = dialogView.findViewById<TextInputLayout>(R.id.tilInput)
        val et = dialogView.findViewById<TextInputEditText>(R.id.etInput)

        til.hint = getString(R.string.building_name_hint)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.add_building_title)
            .setView(dialogView)
            .setPositiveButton(R.string.add) { dialog, _ ->
                val name = et.text?.toString()?.trim().orEmpty()
                if (name.isNotEmpty()) {
                    viewModel.addBuilding(name)
                    dialog.dismiss()
                } else {
                    til.error = getString(R.string.building_name_required)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun startLocationUpdates() {
        locationJob?.cancel()

        locationJob = viewLifecycleOwner.lifecycleScope.launch {
            while (true) {

                if (ActivityCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED &&
                    ActivityCompat.checkSelfPermission(
                        requireContext(),
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    ActivityCompat.requestPermissions(
                        requireActivity(),
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ),
                        1001
                    )
                    return@launch
                }

                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null) {
                        trackingViewModel.updateLocation(loc.latitude, loc.longitude)
                        Log.d("LOCATION_UPDATE", "Sent: ${loc.latitude}, ${loc.longitude}")
                    }
                }

                delay(30000) // ⏱ send every 30 seconds
            }
        }
    }

    private fun showCurrentStatusDialog(data: CurrentStatusResponse) {
        val active = if (data.current_status.active_sites.isEmpty())
            "No active sites"
        else
            data.current_status.active_sites.joinToString(", ")

        val lastLat = data.current_status.coordinates.lat
        val lastLng = data.current_status.coordinates.lng

        val message = """
        Supervisor: ${data.supervisor_name}
        
        🟩 Active Sites:
        $active
        
        📍 Last Location:
        Lat: $lastLat
        Lng: $lastLng
        
        ⏱ Last Updated:
        ${data.current_status.timestamp}
    """.trimIndent()

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Current Status")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }


    override fun onDestroyView() {
        locationJob?.cancel()
        _binding = null
        super.onDestroyView()
    }
}
