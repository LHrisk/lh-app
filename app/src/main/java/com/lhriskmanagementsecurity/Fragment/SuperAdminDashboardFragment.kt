package com.lhriskmanagementsecurity.Fragment

import WeatherForecastResponse
import android.content.ContentValues
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BulletSpan
import android.text.style.StyleSpan
import android.view.*
import android.widget.*
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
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
import com.google.android.material.datepicker.MaterialDatePicker
import com.lhriskmanagementsecurity.ViewModal.SupervisorViewModel
import com.lhriskmanagementsecurity.ViewModal.SupervisorViewModelFactory
import com.lhriskmanagementsecurity.data.remote.SupervisorApi
import com.lhriskmanagementsecurity.data.remote.model.SiteIntelligenceResponse
import com.lhriskmanagementsecurity.data.repo.SupervisorRepository
import io.noties.markwon.Markwon
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.image.ImagesPlugin
import io.noties.markwon.linkify.LinkifyPlugin
import java.time.*
import java.time.format.DateTimeFormatter

class SuperAdminDashboardFragment : Fragment() {

    private var _binding: FragmentSuperAdminDashboardBinding? = null
    private val binding get() = _binding!!

    private val superAdminViewModel: SuperAdminViewModel by viewModels {
        SuperAdminViewModelFactory(SuperAdminRepository(ApiClient.create(SuperAdminApi::class.java)))
    }

    private val supervisor_viewModel: SupervisorViewModel by viewModels {
        SupervisorViewModelFactory(
            SupervisorRepository(ApiClient.create(SupervisorApi::class.java))
        )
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
                    binding.rvRecentActivities.adapter =
                        RecentActivityAdapter_2(data.recentActivity)

                    // ---- Stat Click Listeners ----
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
        binding.btnGetWeatherForecast.setOnClickListener { showWeatherForecastDialog() }
        binding.btnGetSiteNewsIntelligence.setOnClickListener { showSiteIntelligenceDialog() }
        binding.btnShowSite.setOnClickListener { supervisor_viewModel.loadSites() }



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
                        ).setAction(R.string.open) { openFile(st.uri) }.show()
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


    // ============================================================
    // 🔹 Weather Forecast Fetch Dialog (with Date Dropdown)
    // ============================================================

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


    // ============================================================
    // 🔹 Weather Forecast Result Dialog
    // ============================================================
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


    // 🖼️ Share Weather Forecast as Image
    private fun shareWeatherForecastImage(data: WeatherForecastResponse) {
        try {
            // Clean text for image rendering
            val text = """
            🌦️ Weather Forecast
            📍 ${data.site_name} (${data.location})
            🗓️ ${data.formatted_date ?: data.date}

            ${data.forecast?.replace(Regex("[*#|`]"), "") ?: "No forecast data available."}

            Shared via LH Risk Management App 🌍
        """.trimIndent()

            val paint = Paint().apply {
                color = Color.BLACK
                textSize = 36f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                isAntiAlias = true
            }

            val width = 1080
            val lines = text.split("\n")
            val height = 200 + lines.size * 60
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)

            var y = 100f
            for (line in lines) {
                canvas.drawText(line, 50f, y, paint)
                y += 60f
            }

            val resolver = requireContext().contentResolver
            val filename = "Weather_${System.currentTimeMillis()}.png"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/WeatherReports")
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                }

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                startActivity(Intent.createChooser(shareIntent, "Share Weather Report via"))
            } else {
                Snackbar.make(binding.root, "Unable to create image file", Snackbar.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Snackbar.make(binding.root, "Error: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }


    // ============================================================
    // 🔹 Markdown Rendering (simplified - removes markers)
    // ============================================================
    private fun renderMarkdownToTextView(markdown: String, tv: TextView) {
        var text = markdown.trim()
        text = text.replace(Regex("^###\\s+.*\\n?"), "")
        val lines = text.split("\n")
        val sb = SpannableStringBuilder()

        for ((index, rawLine) in lines.withIndex()) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                sb.append("\n")
                continue
            }
            when {
                line.startsWith("- ") || line.startsWith("* ") -> {
                    val content = line.substring(2).trim()
                    val start = sb.length
                    sb.append(content)
                    val end = sb.length
                    sb.setSpan(BulletSpan(25), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (index != lines.lastIndex) sb.append("\n")
                }

                line.matches(Regex("^\\d+\\..*")) -> {
                    val content = line.replaceFirst(Regex("^\\d+\\."), "").trim()
                    val start = sb.length
                    sb.append(content)
                    val end = sb.length
                    sb.setSpan(BulletSpan(25), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    if (index != lines.lastIndex) sb.append("\n")
                }

                else -> {
                    val start = sb.length
                    sb.append(line)
                    val end = sb.length
                    if (index != lines.lastIndex) sb.append("\n")
                }
            }
        }

        // Remove simple inline markers (bold/italic) to keep text clean
        applyInlineMarkdownStyles(sb)
        tv.text = sb
        tv.setLineSpacing(6f, 1f)
        tv.setTextColor(Color.DKGRAY)
        tv.textSize = 14f
    }

    /**
     * Simplified: remove markdown markers (** __ * _) so text is clean.
     * For richer rendering (bold/italics/tables/images) use Markwon library.
     */
    private fun applyInlineMarkdownStyles(sb: SpannableStringBuilder) {
        val cleaned = sb.toString()
            .replace(Regex("\\*\\*|__|\\*|_"), "")
        sb.clear()
        sb.append(cleaned)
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

    // ============================================================
    // 🔹 Other Existing Dashboard Features
    // ============================================================
    private fun showListDialog(title: String, type: String) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_admins_list, null)
        val rvList = dialogView.findViewById<RecyclerView>(R.id.rvAdmins)
        rvList.layoutManager = LinearLayoutManager(requireContext())

        val data = superAdminViewModel.dashboard.value ?: return
        when (type) {
            "USERS" -> rvList.adapter = UserDetailAdapter_2(data.users)
            "SUPERVISORS" -> rvList.adapter = UserDetailAdapter_2(
                data.supervisors.map {
                    com.lhriskmanagementsecurity.data.remote.model.User(
                        name = it.name,
                        contact = it.contact,
                        role = "Field Officers",
                        area = it.area
                    )
                }
            )
            "GUARDS" -> rvList.adapter = UserDetailAdapter_2(
                data.guards.map {
                    com.lhriskmanagementsecurity.data.remote.model.User(
                        name = it.name,
                        contact = it.contact,
                        role = "Supervisors",
                        area = it.area
                    )
                }
            )
            "SCANS" -> rvList.adapter = RecentActivityDetailAdapter_2(data.recentActivity)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun showDownloadDialog() {
        val dialogView = layoutInflater.inflate(R.layout.view_three_inputs_dialog, null)
        val etDays = dialogView.findViewById<TextInputEditText>(R.id.etFirst)
        val etArea = dialogView.findViewById<TextInputEditText>(R.id.etSecond)
        val etSite = dialogView.findViewById<TextInputEditText>(R.id.etThird)
        etDays.setText("7")

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Download Report")
            .setView(dialogView)
            .setPositiveButton("Download") { dialog, _ ->
                val days = etDays.text?.toString()?.toIntOrNull() ?: 7
                superAdminViewModel.fetchAreaWiseReport(
                    requireContext(),
                    days,
                    etArea.text.toString(),
                    etSite.text.toString()
                )
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showAllAdminsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_admins_list, null)
        val rvAdmins = dialogView.findViewById<RecyclerView>(R.id.rvAdmins)
        rvAdmins.layoutManager = LinearLayoutManager(requireContext())

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("All State Admins")
            .setView(dialogView)
            .setPositiveButton("Close", null)
            .show()

        viewLifecycleOwner.lifecycleScope.launch {
            superAdminViewModel.admins.collectLatest { admins ->
                rvAdmins.adapter = SuperAdminAdapter(admins)
            }
        }
        superAdminViewModel.fetchStateAdmins()
    }

    private fun setLoading(loading: Boolean) {
        binding.root.isEnabled = !loading
        binding.root.alpha = if (loading) 0.6f else 1f
        binding.progressBar.isVisible = loading
    }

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
                Snackbar.make(binding.root, "No app found to open file", Snackbar.LENGTH_LONG)
                    .show()
            }
    }

    private fun shareViewAsImage(view: View, filePrefix: String) {
        try {
            // 1️⃣ Measure and create bitmap from the rendered view
            val bitmap = Bitmap.createBitmap(
                view.width,
                view.height,
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(bitmap)
            view.draw(canvas)

            // 2️⃣ Save the bitmap as PNG to MediaStore
            val resolver = requireContext().contentResolver
            val fileName = "${filePrefix}_${System.currentTimeMillis()}.png"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LHRiskReports")
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }

                // 3️⃣ Launch share intent
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                startActivity(Intent.createChooser(shareIntent, "Share Report via"))
            } else {
                Snackbar.make(binding.root, "Error saving image", Snackbar.LENGTH_LONG).show()
            }

        } catch (e: Exception) {
            e.printStackTrace()
            Snackbar.make(binding.root, "Error sharing: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
