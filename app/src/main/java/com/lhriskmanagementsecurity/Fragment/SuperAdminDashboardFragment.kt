package com.lhriskmanagementsecurity.Fragment

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.SuperAdminApi
import com.lhriskmanagementsecurity.data.repo.SuperAdminRepository
import com.lhriskmanagementsecurity.databinding.FragmentSuperAdminDashboardBinding
import com.lhriskmanagementsecurity.ui.adapters.*
import com.lhriskmanagementsecurity.viewmodel.SuperAdminViewModel
import com.lhriskmanagementsecurity.viewmodel.SuperAdminViewModelFactory
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SuperAdminDashboardFragment : Fragment() {

    private var _binding: FragmentSuperAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private val superAdminViewModel: SuperAdminViewModel by viewModels {
        SuperAdminViewModelFactory(SuperAdminRepository(ApiClient.create(SuperAdminApi::class.java)))
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSuperAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        // Fetch dashboard data
        superAdminViewModel.fetchDashboardData()

        // Observe dashboard data and populate UI
        viewLifecycleOwner.lifecycleScope.launch {
            superAdminViewModel.dashboard.collectLatest { data ->
                if (data != null) {

                    // ---- Stats ----
                    binding.statUsers.tvStatLabel.text = "Users"
                    binding.statUsers.tvStatValue.text = data.stats.totalUsers.toString()

                    binding.statSupervisors.tvStatLabel.text = "Field Officers"
                    binding.statSupervisors.tvStatValue.text = data.stats.totalSupervisors.toString()

                    binding.statGuards.tvStatLabel.text = "Supervisors"
                    binding.statGuards.tvStatValue.text = data.stats.totalGuards.toString()

                    binding.statScans.tvStatLabel.text = "Scans Today"
                    binding.statScans.tvStatValue.text = data.stats.scansToday.toString()

                    // ---- Recent Activities ----
                    binding.rvRecentActivities.layoutManager = LinearLayoutManager(requireContext())
                    binding.rvRecentActivities.adapter = RecentActivityAdapter_2(data.recentActivity)

                    // ---- Stat Click Listeners (Full Detail Dialogs) ----
                    binding.statUsers.root.setOnClickListener {
                        showListDialog("All Users", "USERS")
                    }

                    binding.statSupervisors.root.setOnClickListener {
                        showListDialog("All Field Officers", "SUPERVISORS")
                    }

                    binding.statGuards.root.setOnClickListener {
                        showListDialog("All Supervisors", "GUARDS")
                    }

                    binding.statScans.root.setOnClickListener {
                        showListDialog("Recent Scans", "SCANS")
                    }
                }
            }
        }

        // Observe loading
        viewLifecycleOwner.lifecycleScope.launch {
            superAdminViewModel.loadingDashboard.collectLatest { loading ->
                binding.progressBar.isVisible = loading
            }
        }

        // Buttons
        binding.btnDownloadAreaReport.setOnClickListener { showDownloadDialog() }
        binding.btnGetAllAdmins.setOnClickListener { showAllAdminsDialog() }

        // Observe download events
        viewLifecycleOwner.lifecycleScope.launch {
            superAdminViewModel.downloadState.collectLatest { st ->
                when (st) {
                    is SuperAdminViewModel.DownloadState.Idle -> Unit
                    is SuperAdminViewModel.DownloadState.Loading -> setLoading(true)
                    is SuperAdminViewModel.DownloadState.Success -> {
                        setLoading(false)
                        Snackbar.make(
                            binding.root,
                            getString(R.string.report_saved, st.fileName),
                            Snackbar.LENGTH_LONG
                        ).setAction(R.string.open) { openFile(st.uri) }
                            .show()
                        superAdminViewModel.resetDownloadState()
                    }
                    is SuperAdminViewModel.DownloadState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                        superAdminViewModel.resetDownloadState()
                    }
                }
            }
        }
    }

    // =====================================
    // Dialog to show full data details
    // =====================================
    private fun showListDialog(title: String, type: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_admins_list, null)
        val rvList = dialogView.findViewById<RecyclerView>(R.id.rvAdmins)
        val progressBar = dialogView.findViewById<ProgressBar>(R.id.progressBarAdmins)
        progressBar.visibility = View.GONE
        rvList.layoutManager = LinearLayoutManager(requireContext())

        val data = superAdminViewModel.dashboard.value ?: return

        when (type) {
            "USERS" -> {
                rvList.adapter = UserDetailAdapter_2(data.users)
            }

            "SUPERVISORS" -> {
                rvList.adapter = UserDetailAdapter_2(
                    data.supervisors.map {
                        com.lhriskmanagementsecurity.data.remote.model.User(
                            name = it.name,
                            contact = it.contact,
                            role = "Field Officers",
                            area = it.area
                        )
                    }
                )
            }

            "GUARDS" -> {
                rvList.adapter = UserDetailAdapter_2(
                    data.guards.map {
                        com.lhriskmanagementsecurity.data.remote.model.User(
                            name = it.name,
                            contact = it.contact,
                            role = "Supervisors",
                            area = it.area
                        )
                    }
                )
            }

            "SCANS" -> {
                rvList.adapter = RecentActivityDetailAdapter_2(data.recentActivity)
            }
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }

    // =====================================
    // Download report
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

                superAdminViewModel.fetchAreaWiseReport(requireContext(), days, area, site)
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // =====================================
    // Helpers
    // =====================================
    private fun openFile(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(
                uri,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(intent) }
            .onFailure {
                Snackbar.make(
                    binding.root,
                    getString(R.string.no_app_to_open),
                    Snackbar.LENGTH_LONG
                ).show()
            }
    }

    private fun setLoading(loading: Boolean) {
        binding.root.isEnabled = !loading
        binding.root.alpha = if (loading) 0.6f else 1f
        binding.progressBar.isVisible = loading
    }

    private fun showAllAdminsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_admins_list, null)
        val rvAdmins = dialogView.findViewById<RecyclerView>(R.id.rvAdmins)
        val progressBar = dialogView.findViewById<ProgressBar>(R.id.progressBarAdmins)

        rvAdmins.layoutManager = LinearLayoutManager(requireContext())

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("All State Admins")
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .create()

        dialog.show()

        // Observe loading state
        viewLifecycleOwner.lifecycleScope.launch {
            superAdminViewModel.loading.collectLatest { loading ->
                progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            }
        }

        // Observe admins list
        viewLifecycleOwner.lifecycleScope.launch {
            superAdminViewModel.admins.collectLatest { admins ->
                rvAdmins.adapter = SuperAdminAdapter(admins)
            }
        }

        // Fetch admins
        superAdminViewModel.fetchStateAdmins()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
