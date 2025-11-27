package com.lhriskmanagementsecurity.Fragment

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
import android.widget.ScrollView
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.core.content.FileProvider
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.datepicker.MaterialDatePicker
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
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.SuperAdminApi
import com.lhriskmanagementsecurity.data.remote.SupervisorApi
import com.lhriskmanagementsecurity.data.remote.model.Guard
import com.lhriskmanagementsecurity.data.remote.model.SiteIntelligenceResponse
import com.lhriskmanagementsecurity.data.repo.SupervisorRepository
import com.lhriskmanagementsecurity.data.remote.model.SupervisorStatsDto
import com.lhriskmanagementsecurity.data.repo.SuperAdminRepository
import com.lhriskmanagementsecurity.databinding.DialogGuardListBinding
import com.lhriskmanagementsecurity.databinding.DialogSiteListBinding
import com.lhriskmanagementsecurity.databinding.FragmentSupervisorDashboardBinding
import com.lhriskmanagementsecurity.databinding.ViewStatTileBinding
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
import WeatherForecastResponse
import android.util.Log
import com.google.android.gms.location.LocationResult
import com.lhriskmanagementsecurity.data.remote.TrackingApi
import com.lhriskmanagementsecurity.data.remote.model.UpdateLocationRequest
import com.lhriskmanagementsecurity.tracking.LocationService
import kotlinx.coroutines.Dispatchers

class SupervisorDashboardFragment : Fragment() {

    private var _binding: FragmentSupervisorDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var siteAdapter: SiteAdapter
    private lateinit var guardsAdapter: GuardsAdapter



    private val viewModel: SupervisorViewModel by viewModels {
        SupervisorViewModelFactory(
            SupervisorRepository(ApiClient.create(SupervisorApi::class.java))
        )
    }

    private val superAdminViewModel: SuperAdminViewModel by viewModels {
        SuperAdminViewModelFactory(SuperAdminRepository(ApiClient.create(SuperAdminApi::class.java)))
    }

    private lateinit var recentAdapter: SupervisorRecentAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSupervisorDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        requestPermissions(
            arrayOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ), 101
        )

        // Start Live Tracking when Supervisor Dashboard Opens
        startSupervisorTracking()


        // Buttons
        binding.btnAddBuilding.setOnClickListener { showAddBuildingDialog() }
        binding.btnDownloadReport.setOnClickListener { showDownloadDialog() }
        binding.btnShowSite.setOnClickListener { viewModel.loadSites() }
        binding.btnShowGaurds.setOnClickListener { viewModel.loadGuards() }
        binding.btnGetWeatherForecast.setOnClickListener { showWeatherForecastDialog() }
        binding.btnGetSiteNewsIntelligence.setOnClickListener { showSiteIntelligenceDialog() }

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

    private fun startSupervisorTracking() {
        val ctx = activity?.applicationContext ?: return
        val intent = Intent(ctx, LocationService::class.java)
        ctx.startForegroundService(intent)
    }


    private fun sendLocationToServer(lat: Double, lng: Double) {
        val api = ApiClient.create(TrackingApi::class.java)

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                api.updateLocation(UpdateLocationRequest(lat, lng))
                Log.d("LocationService", "Location sent → $lat,$lng")
            } catch (e: Exception) {
                Log.e("LocationService", "Failed: ${e.message}")
            }
        }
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

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
