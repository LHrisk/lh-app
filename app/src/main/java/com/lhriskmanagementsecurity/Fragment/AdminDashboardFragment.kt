package com.lhriskmanagementsecurity.Fragment

import AdminViewModelFactory
import TrackingViewModel
import WeatherForecastResponse
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TableLayout
import android.widget.TableRow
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
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.lhriskmanagementsecurity.Adapter.RecentActivityAdapter
import com.lhriskmanagementsecurity.Adapter.SupervisorAdapter
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.ViewModal.AdminViewModel
import com.lhriskmanagementsecurity.ViewModal.SupervisorViewModel
import com.lhriskmanagementsecurity.ViewModal.SupervisorViewModelFactory
import com.lhriskmanagementsecurity.ViewModal.TrackingViewModelFactory
import com.lhriskmanagementsecurity.data.remote.AdminApi
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.SuperAdminApi
import com.lhriskmanagementsecurity.data.remote.SupervisorApi
import com.lhriskmanagementsecurity.data.repo.AdminRepository
import com.lhriskmanagementsecurity.data.remote.model.AdminDashboardResponse
import com.lhriskmanagementsecurity.data.remote.model.AdminStatsDto
import com.lhriskmanagementsecurity.data.remote.model.RecentActivity
import com.lhriskmanagementsecurity.data.remote.model.SiteIntelligenceResponse
import com.lhriskmanagementsecurity.data.remote.model.User
import com.lhriskmanagementsecurity.data.repo.SuperAdminRepository
import com.lhriskmanagementsecurity.data.repo.SupervisorRepository
import com.lhriskmanagementsecurity.databinding.FragmentAdminDashboardBinding
import com.lhriskmanagementsecurity.databinding.ViewStatTileBinding
import com.lhriskmanagementsecurity.ui.adapters.RecentActivityDetailAdapter_2
import com.lhriskmanagementsecurity.ui.adapters.UserDetailAdapter_2
import com.lhriskmanagementsecurity.viewmodel.SuperAdminViewModel
import com.lhriskmanagementsecurity.viewmodel.SuperAdminViewModelFactory
import io.noties.markwon.Markwon
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.image.ImagesPlugin
import io.noties.markwon.linkify.LinkifyPlugin
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import okhttp3.ResponseBody
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.lhriskmanagementsecurity.data.remote.TrackingApi
import com.lhriskmanagementsecurity.data.remote.model.AllSupervisorsResponse
import com.lhriskmanagementsecurity.data.remote.model.SupervisorHistoryResponse
import com.lhriskmanagementsecurity.data.remote.model.SupervisorLocationInfo
import com.lhriskmanagementsecurity.data.remote.model.LocationHistoryItem
import com.lhriskmanagementsecurity.data.remote.model.BasicResponse
import com.lhriskmanagementsecurity.data.remote.model.LocationRecord
import com.lhriskmanagementsecurity.data.repo.TrackingRepository
import com.lhriskmanagementsecurity.ui.adapters.HistoryAdapterTracking
import com.lhriskmanagementsecurity.ui.adapters.SupervisorAdapterTracking


class AdminDashboardFragment : Fragment() {

    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AdminViewModel by viewModels {
        AdminViewModelFactory(AdminRepository(ApiClient.create(AdminApi::class.java)))
    }

    private val supervisor_viewModel: SupervisorViewModel by viewModels {
        SupervisorViewModelFactory(
            SupervisorRepository(ApiClient.create(SupervisorApi::class.java))
        )
    }

    private val superAdminViewModel: SuperAdminViewModel by viewModels {
        SuperAdminViewModelFactory(SuperAdminRepository(ApiClient.create(SuperAdminApi::class.java)))
    }

    private lateinit var recentAdapter: RecentActivityAdapter
    private var supervisorsDialog: AlertDialog? = null

    private val trackingViewModel: TrackingViewModel by viewModels {
        TrackingViewModelFactory(TrackingRepository(ApiClient.create(TrackingApi::class.java)))
    }


    private lateinit var trackingAdapter: SupervisorAdapterTracking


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
        binding.btnShowSite.setOnClickListener { supervisor_viewModel.loadSites() }
        binding.btnGetWeatherForecast.setOnClickListener { showWeatherForecastDialog() }
        binding.btnGetSiteNewsIntelligence.setOnClickListener { showSiteIntelligenceDialog() }
        binding.btnGetAllSupervisorsLocation.setOnClickListener {
            trackingViewModel.getAllSupervisors()
        }


        //Observe Location
        viewLifecycleOwner.lifecycleScope.launch {
            trackingViewModel.state.collectLatest { st ->
                when (st) {
                    is TrackingViewModel.ResultState.Loading -> setLoading(true)
                    is TrackingViewModel.ResultState.Success -> {
                        setLoading(false)
                        when (val data = st.data) {
                            is AllSupervisorsResponse -> showSupervisorsLocationDialog(data.supervisors)
                            is SupervisorHistoryResponse -> showHistoryDialog(data.location_history)
                            is BasicResponse -> Snackbar.make(binding.root, data.message, Snackbar.LENGTH_LONG).show()
                        }
                    }
                    is TrackingViewModel.ResultState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                    }
                    else -> Unit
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
    }

    private fun showSupervisorsLocationDialog(supervisors: List<SupervisorLocationInfo>) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_supervisors_location, null)
        val rv = dialogView.findViewById<RecyclerView>(R.id.rvSupervisorsLocation)

        val adapter = SupervisorAdapterTracking(
            onItemClick = { trackingViewModel.getSupervisorHistory(it.supervisor_id, 24) },
            onLongClick = { trackingViewModel.testNotification() }
        )

        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        adapter.submit(supervisors)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("All Supervisors Live Location")
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }



//    private fun handleSupervisorsData(response: AllSupervisorsResponse) {
//        val supervisors = response.supervisors
//
//        if (supervisors.isNullOrEmpty()) {
//            Snackbar.make(binding.root, "No supervisors found", Snackbar.LENGTH_LONG).show()
//            return
//        }
//
//        // Show dialog
//    }


    private fun showHistoryDialog(list: List<LocationRecord>?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_admins_list, null)
        val rv = dialogView.findViewById<RecyclerView>(R.id.rvAdmins)

        val adapter = HistoryAdapterTracking()
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        // Map LocationRecord -> LocationHistoryItem
        val convertedList: List<LocationHistoryItem> = list?.map {
            LocationHistoryItem(
                timestamp = it.timestamp,
                coordinates = it.coordinates,
                active_sites = it.active_sites,
                entries = it.entries,
                exits = it.exits
            )
        } ?: emptyList()


        adapter.submit(convertedList)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Travel History (Last 24 hrs)")
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }




    private fun showSiteIntelligenceDialog() {
        val dialogView = layoutInflater.inflate(R.layout.view_two_inputs_dialog_2, null)
        val tilSite = dialogView.findViewById<TextInputLayout>(R.id.tilFirst)
        val etSite = dialogView.findViewById<TextInputEditText>(R.id.etFirst)
        val tilLocation = dialogView.findViewById<TextInputLayout>(R.id.tilSecond)
        val etLocation = dialogView.findViewById<TextInputEditText>(R.id.etSecond)

        tilSite.hint = "Site Name"
        tilLocation.hint = "Location"

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Get Site Intelligence Report")
            .setView(dialogView)
            .setPositiveButton("Fetch") { dialog, _ ->
                val site = etSite.text?.toString()?.trim().orEmpty()
                val location = etLocation.text?.toString()?.trim().orEmpty()

                if (site.isNotBlank() && location.isNotBlank()) {
                    superAdminViewModel.fetchSiteNewsIntelligence(site, location)
                } else {
                    Snackbar.make(binding.root, "Please enter both site and location", Snackbar.LENGTH_LONG).show()
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()

        // Observe ViewModel updates
        viewLifecycleOwner.lifecycleScope.launch {
            superAdminViewModel.siteIntelligenceState.collectLatest { st ->
                when (st) {
                    is SuperAdminViewModel.SiteIntelligenceState.Loading -> setLoading(true)
                    is SuperAdminViewModel.SiteIntelligenceState.Success -> {
                        setLoading(false)
                        showSiteIntelligenceResultDialog(st.data)
                        superAdminViewModel.resetSiteIntelligenceState()
                    }
                    is SuperAdminViewModel.SiteIntelligenceState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                        superAdminViewModel.resetSiteIntelligenceState()
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun showSiteIntelligenceResultDialog(data: SiteIntelligenceResponse) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_weather_forecast, null)
        val tvLocation = dialogView.findViewById<TextView>(R.id.tvLocation)
        val tvDate = dialogView.findViewById<TextView>(R.id.tvDate)
        val container = dialogView.findViewById<LinearLayout>(R.id.containerSections)

        // 🏷️ Header info
        tvLocation.text = "📍 ${data.site_name} (${data.location})"
        tvDate.text = "🕓 Generated: ${data.generated_at ?: "N/A"}"

        // 🧠 AI-generated report text (markdown, tables, etc.)
        val intelligenceText = data.intelligence ?: "No intelligence data available."
        val context = requireContext()

        // ✅ Create TextView for rendering markdown
        val textView = TextView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(0, 8, 0, 16)
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setLineSpacing(6f, 1f)
            movementMethod = android.text.method.LinkMovementMethod.getInstance()
        }

        // ✅ Configure Markwon correctly
        val markwon = io.noties.markwon.Markwon.builder(context)
            .usePlugin(io.noties.markwon.ext.tables.TablePlugin.create(context)) // handles table layout
            .usePlugin(io.noties.markwon.linkify.LinkifyPlugin.create())         // clickable URLs
            .usePlugin(io.noties.markwon.image.ImagesPlugin.create())            // inline images
            .build()

        // 🧩 Render markdown
        markwon.setMarkdown(textView, intelligenceText)

        // ✅ Wrap textView in a vertical ScrollView (text wraps automatically)
        // TablePlugin internally wraps wide tables in HorizontalScrollView automatically
        val scrollView = ScrollView(context)
        scrollView.addView(textView)
        container.addView(scrollView)

        // 🧠 Show dialog
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("🧠 Site News & Intelligence")
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .setNeutralButton("Share") { _, _ ->
                shareSiteIntelligenceText(data)
            }
            .show()
    }


    private fun shareSiteIntelligenceText(data: SiteIntelligenceResponse) {
        try {
            // 🧠 Preserve AI text exactly as received (Markdown included)
            val markdownText = data.intelligence ?: "No intelligence data available."

            val shareBody = buildString {
                appendLine("🧠 *Site Intelligence Report*")
                appendLine()
                appendLine("📍 **${data.site_name} (${data.location})**")
                appendLine("🕓 *Generated:* ${data.generated_at ?: "N/A"}")
                appendLine()
                appendLine(markdownText.trim())
                appendLine()
                appendLine("─────────────────────────────")
                appendLine("_Shared via LH Risk Management App 🌍_")
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Site Intelligence - ${data.site_name}")
                putExtra(Intent.EXTRA_TEXT, shareBody)
            }

            startActivity(Intent.createChooser(shareIntent, "Share Site Intelligence via"))
        } catch (e: Exception) {
            Snackbar.make(binding.root, "Error sharing text: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }


    private fun showWeatherForecastDialog() {
        val dialogView = layoutInflater.inflate(R.layout.view_three_inputs_dialog_2, null)
        val tilSite = dialogView.findViewById<TextInputLayout>(R.id.tilFirst)
        val etSite = dialogView.findViewById<TextInputEditText>(R.id.etFirst)
        val tilLocation = dialogView.findViewById<TextInputLayout>(R.id.tilSecond)
        val etLocation = dialogView.findViewById<TextInputEditText>(R.id.etSecond)
        val etDateDropdown = dialogView.findViewById<AutoCompleteTextView>(R.id.etThird)

        tilSite.hint = "Site Name"
        tilLocation.hint = "Location"
        etDateDropdown.hint = "Date"

        // 🔹 Only 3 dropdown options
        val dateOptions = listOf("today", "tomorrow", "📅 Select Date")
        etDateDropdown.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, dateOptions)
        )
        etDateDropdown.setText("today", false)

        // 🔹 Handle dropdown selections
        etDateDropdown.setOnItemClickListener { _, _, position, _ ->
            val selected = dateOptions[position]
            val today = LocalDate.now()

            when (selected) {
                "today" -> etDateDropdown.setText(today.format(DateTimeFormatter.ISO_DATE), false)
                "tomorrow" -> etDateDropdown.setText(today.plusDays(1).format(DateTimeFormatter.ISO_DATE), false)
                "📅 Select Date" -> {
                    val datePicker = MaterialDatePicker.Builder.datePicker()
                        .setTitleText("Select Date")
                        .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                        .build()

                    datePicker.addOnPositiveButtonClickListener { selection ->
                        val selectedDate = Instant.ofEpochMilli(selection)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        etDateDropdown.setText(selectedDate.format(DateTimeFormatter.ISO_DATE), false)
                    }

                    datePicker.show(parentFragmentManager, "DATE_PICKER")
                }
            }
        }

        // 🔹 Build the dialog
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Get Weather Forecast")
            .setView(dialogView)
            .setPositiveButton("Fetch") { dialog, _ ->
                val site = etSite.text?.toString()?.trim().orEmpty()
                val location = etLocation.text?.toString()?.trim().orEmpty()
                val date = etDateDropdown.text?.toString()?.trim().orEmpty()

                if (site.isNotBlank() && location.isNotBlank()) {
                    superAdminViewModel.fetchWeatherForecast(site, location, date)
                } else {
                    Snackbar.make(binding.root, "Please enter both site and location", Snackbar.LENGTH_LONG).show()
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()

        // 🔹 Observe ViewModel updates
        viewLifecycleOwner.lifecycleScope.launch {
            superAdminViewModel.weatherForecastState.collectLatest { st ->
                when (st) {
                    is SuperAdminViewModel.WeatherForecastState.Loading -> setLoading(true)
                    is SuperAdminViewModel.WeatherForecastState.Success -> {
                        setLoading(false)
                        showWeatherResultDialog(st.data)
                        superAdminViewModel.resetWeatherForecastState()
                    }
                    is SuperAdminViewModel.WeatherForecastState.Error -> {
                        setLoading(false)
                        Snackbar.make(binding.root, st.message, Snackbar.LENGTH_LONG).show()
                        superAdminViewModel.resetWeatherForecastState()
                    }
                    else -> Unit
                }
            }
        }
    }


    private fun showWeatherResultDialog(data: WeatherForecastResponse) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_weather_forecast, null)
        val tvLocation = dialogView.findViewById<TextView>(R.id.tvLocation)
        val tvDate = dialogView.findViewById<TextView>(R.id.tvDate)
        val container = dialogView.findViewById<LinearLayout>(R.id.containerSections)

        tvLocation.text = "📍 ${data.site_name} (${data.location})"
        tvDate.text = "🗓️ ${data.formatted_date ?: data.date}"

        val forecast = data.forecast ?: "No forecast data available."
        val parts = mutableListOf<String>()
        forecast.split(Regex("""\n---+\n""")).forEach { sect ->
            val sub = sect.split(Regex("(?=\\n### )|(?=### )"))
            parts.addAll(sub.map { it.trim() }.filter { it.isNotEmpty() })
        }

        for (part in parts) {
            when {
                part.contains("| Time", true) -> {
                    container.addView(makeSectionTitle("🕒 Hourly Weather Breakdown"))
                    container.addView(parseMarkdownTableToScrollableView(part))
                }

                part.contains("Sunrise", true) && part.contains("Sunset", true) -> {
                    container.addView(makeSectionTitle("🌅 Sunrise & Sunset"))
                    container.addView(makeParagraphView(part))
                }

                part.contains("Alerts", true) -> {
                    container.addView(makeSectionTitle("⚠️ Weather Alerts"))
                    container.addView(makeParagraphView(part))
                }

                part.contains("Recommendations", true) -> {
                    container.addView(makeSectionTitle("✅ Recommendations"))
                    container.addView(makeParagraphView(part))
                }

                else -> {
                    if (container.childCount == 0)
                        container.addView(makeSectionTitle("🌤️ Overview"))
                    container.addView(makeParagraphView(part))
                }
            }
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("🌦️ Weather Forecast")
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .setNeutralButton("Share Text") { _, _ ->
                shareWeatherForecastText(data)
            }
            .show()
    }

    // 📝 Share Weather Forecast as Text
    private fun shareWeatherForecastText(data: WeatherForecastResponse) {
        try {
            val markdownForecast = data.forecast ?: "No forecast data available."

            val shareBody = buildString {
                appendLine("🌦️ *Weather Forecast Report*")
                appendLine()
                appendLine("📍 **${data.site_name} (${data.location})**")
                appendLine("🗓️ *Date:* ${data.formatted_date ?: data.date}")
                appendLine()
                appendLine(markdownForecast.trim())
                appendLine()
                appendLine("─────────────────────────────")
                appendLine("_Shared via LH Risk Management App 🌍_")
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Weather Forecast - ${data.site_name}")
                putExtra(Intent.EXTRA_TEXT, shareBody)
            }

            startActivity(Intent.createChooser(shareIntent, "Share Weather Forecast via"))
        } catch (e: Exception) {
            Snackbar.make(binding.root, "Error sharing text: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }


    // ============================================================
// 🔹 Markdown Rendering (Markwon-based: tables, bold, links, etc.)
// ============================================================

    private fun makeParagraphView(markdown: String): View {
        val context = requireContext()

        // 📝 Create TextView to display markdown
        val textView = TextView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(0, 8, 0, 16)
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setLineSpacing(6f, 1f)
            movementMethod = android.text.method.LinkMovementMethod.getInstance()
        }

        // ✅ Proper Markwon setup
        val markwon = Markwon.builder(context)
            .usePlugin(TablePlugin.create(context))   // Handles markdown tables
            .usePlugin(LinkifyPlugin.create())        // Detects & links URLs
            .usePlugin(ImagesPlugin.create())         // Enables inline images
            .build()

        // Render markdown text directly into TextView
        markwon.setMarkdown(textView, markdown)

        // ✅ We return TextView directly (text wraps naturally)
        // Markwon’s TablePlugin automatically adds horizontal scrolling for tables.
        return textView
    }

    private fun makeSectionTitle(title: String): TextView = TextView(requireContext()).apply {
        text = title
        setTypeface(null, Typeface.BOLD)
        textSize = 15.5f
        setTextColor(Color.parseColor("#222222"))
        setPadding(0, 10, 0, 6)
    }

    private fun parseMarkdownTableToScrollableView(section: String): View {
        val h = HorizontalScrollView(requireContext())
        val table = TableLayout(requireContext())
        val lines =
            section.lines().filter { it.contains("|") && !it.matches(Regex("^\\s*\\|?-+\\|?.*")) }
        if (lines.isNotEmpty()) {
            val header = lines.first().split("|").map { it.trim() }.filter { it.isNotEmpty() }
            table.addView(makeTableRow(header, true, 16f))
            lines.drop(1).forEach {
                val cells = it.split("|").map { c -> c.trim() }.filter { c -> c.isNotEmpty() }
                if (cells.isNotEmpty()) table.addView(makeTableRow(cells, false, 13f))
            }
        }
        h.addView(table)
        return h
    }

    private fun makeTableRow(cells: List<String>, isHeader: Boolean, textSizeSp: Float): TableRow {
        val row = TableRow(requireContext())
        for (cell in cells) {
            val tv = TextView(requireContext()).apply {
                text = cell
                gravity = Gravity.CENTER
                setPadding(10, 8, 10, 8)
                setTextColor(if (isHeader) Color.BLACK else Color.DKGRAY)
                setTypeface(null, if (isHeader) Typeface.BOLD else Typeface.NORMAL)
                textSize = textSizeSp
            }
            row.addView(tv)
        }
        row.setBackgroundColor(if (isHeader) Color.parseColor("#E9F7FF") else Color.WHITE)
        return row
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

    private fun showHoursInputDialog(supervisorId: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_input_hours, null)
        val etHours = dialogView.findViewById<TextInputEditText>(R.id.etHours)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Enter Hours Back")
            .setView(dialogView)
            .setPositiveButton("Fetch") { dialog, _ ->
                val hoursBack = etHours.text?.toString()?.toIntOrNull()

                if (hoursBack == null || hoursBack <= 0) {
                    Snackbar.make(binding.root, "Please enter a valid number", Snackbar.LENGTH_LONG).show()
                    return@setPositiveButton
                }

                // ⬅️ CALL API DIRECTLY
                trackingViewModel.getSupervisorHistory(supervisorId, hoursBack)

                dialog.dismiss()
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

        // pass click lambda to adapter
        val adapter = SupervisorAdapter { supervisor ->
            supervisorsDialog?.dismiss()

            val supervisorId = supervisor.id ?: ""
            showHoursInputDialog(supervisorId)
        }


        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter
        rv.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))

        progress.isVisible = false
        tvError.isVisible = false

        supervisorsDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("All Field Officers")
            .setView(dialogView)
            .setPositiveButton("Search", null)  // prevent auto-close
            .setNegativeButton("Close", null)
            .show()

        supervisorsDialog?.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener {
            val areaCity = etAreaCity.text?.toString()?.trim().orEmpty().ifBlank { null }
            viewModel.fetchSupervisors(areaCity)
            progress.isVisible = true
        }

        // OBSERVE once and update the adapter & UI
        lifecycleScope.launch {
            viewModel.getSupervisorsState.collectLatest { st ->
                when (st) {
                    is AdminViewModel.GetSupervisorsState.Loading -> {
                        progress.isVisible = true
                        tvError.isVisible = false
                    }
                    is AdminViewModel.GetSupervisorsState.Success -> {
                        progress.isVisible = false
                        tvError.isVisible = false

                        // Debug log to ensure data present
                        android.util.Log.d("SUPERVISORS", "received supervisors list size = ${st.supervisors.supervisors?.size ?: 0}")

                        // submit safely
                        adapter.submitList(st.supervisors.supervisors ?: emptyList())
                    }
                    is AdminViewModel.GetSupervisorsState.Error -> {
                        progress.isVisible = false
                        tvError.isVisible = true
                        tvError.text = st.message
                        adapter.submitList(emptyList())
                    }
                    else -> Unit
                }
            }
        }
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

    override fun onDestroyView() {
        _binding = null
        supervisorsDialog?.dismiss()
        super.onDestroyView()
    }
}
