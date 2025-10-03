package com.lhriskmanagementsecurity.Fragment

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.GuardApi
import com.lhriskmanagementsecurity.databinding.FragmentQrScanBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import retrofit2.HttpException
import kotlin.coroutines.resume

class QrScanFragment : Fragment() {

    companion object { private const val TAG = "QrScan" }

    private var _binding: FragmentQrScanBinding? = null
    private val binding get() = _binding!!
    private lateinit var barcodeView: DecoratedBarcodeView
    private var handled = false

    // Request CAMERA + FINE LOCATION together
    private val permsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
            val camOk = res[Manifest.permission.CAMERA] == true
            val locOk = res[Manifest.permission.ACCESS_FINE_LOCATION] == true
            Log.d(TAG, "Permissions result: camera=$camOk, fineLocation=$locOk")
            if (camOk && locOk) {
                startScanning()
            } else {
                Toast.makeText(requireContext(), "Camera/Location permission denied", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQrScanBinding.inflate(inflater, container, false)
        barcodeView = binding.barcodeScanner
        return binding.root
    }

    override fun onResume() {
        super.onResume()
        val cam = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val loc = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        Log.d(TAG, "onResume: cameraGranted=$cam, locationGranted=$loc")
        if (cam && loc) {
            startScanning()
        } else {
            permsLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION))
        }
        barcodeView.resume()
    }

    override fun onPause() {
        barcodeView.pause()
        super.onPause()
    }

    private fun startScanning() {
        Log.d(TAG, "startScanning(): setting decodeContinuous callback")
        barcodeView.decodeContinuous(object : BarcodeCallback {
            override fun barcodeResult(result: BarcodeResult) {
                if (handled) {
                    Log.d(TAG, "barcodeResult: ignored duplicate due to handled flag")
                    return
                }
                handled = true
                Log.d(TAG, "barcodeResult: raw='${result.text}'")
                submitScan(result.text)
            }
        })
    }

    private fun submitScan(rawText: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            showLoading(true)
            barcodeView.pause()

            // 1) Parse qr_id, supporting GUARD_QR_<id> style and others
            val parsed = parseQrIds(rawText)
            Log.d(TAG, "parseQrIds -> primary='${parsed.primary}', fallback='${parsed.fallback ?: "<none>"}'")
            if (parsed.primary.isBlank()) {
                Toast.makeText(requireContext(), "Invalid QR. Please rescan.", Toast.LENGTH_LONG).show()
                showLoading(false)
                handled = false
                barcodeView.resume()
                return@launch
            }

            // 2) Get current location
            val loc = getCurrentLocationOrNull()
            Log.d(TAG, "getCurrentLocationOrNull -> ${loc?.latitude}, ${loc?.longitude}")
            if (loc == null) {
                Toast.makeText(requireContext(), "Location unavailable. Enable GPS and rescan.", Toast.LENGTH_LONG).show()
                showLoading(false)
                handled = false
                barcodeView.resume()
                return@launch
            }

            // 3) Call API with fallback logic
            val ok = callScanApiWithFallback(parsed, loc.latitude, loc.longitude)

            // 4) UI outcome
            if (ok) {
                Toast.makeText(requireContext(), "Successfully scanned the QR and updated location", Toast.LENGTH_LONG).show()
                Log.d(TAG, "scan API success -> popBackStack")
                showLoading(false)
                findNavController().popBackStack()
            } else {
                Toast.makeText(requireContext(), "Failed to scan QR. Please rescan.", Toast.LENGTH_LONG).show()
                Log.d(TAG, "scan API failed -> resume scanner for rescan")
                showLoading(false)
                handled = false
                barcodeView.resume()
            }
        }
    }

    /**
     * Calls /guard/scan with primary ID (usually the part after GUARD_QR_).
     * If that fails with a client/server error, tries the fallback (the full token) once.
     */
    private suspend fun callScanApiWithFallback(ids: ParsedIds, lat: Double, lng: Double): Boolean {
        return withContext(Dispatchers.IO) {
            val api = ApiClient.create(GuardApi::class.java)

            // Attempt 1: primary (stripped)
            try {
                Log.d(TAG, "API call #1: /guard/scan qr_id=${ids.primary} lat=$lat lng=$lng (Authorization attached)")
                api.scan(qrId = ids.primary, deviceLat = lat, deviceLng = lng).let { resp ->
                    Log.d(TAG, "API #1 response: code=${resp.code()} ok=${resp.isSuccessful} err=${resp.errorBody()?.string() ?: "<none>"}")
                    if (resp.isSuccessful) return@withContext true
                }
            } catch (e: Exception) {
                Log.e(TAG, "API #1 exception", e)
            }

            // Attempt 2: fallback (full token) if available
            val fb = ids.fallback ?: return@withContext false
            try {
                Log.d(TAG, "API call #2 (fallback): /guard/scan qr_id=$fb lat=$lat lng=$lng")
                api.scan(qrId = fb, deviceLat = lat, deviceLng = lng).let { resp ->
                    Log.d(TAG, "API #2 response: code=${resp.code()} ok=${resp.isSuccessful} err=${resp.errorBody()?.string() ?: "<none>"}")
                    return@withContext resp.isSuccessful
                }
            } catch (e: Exception) {
                Log.e(TAG, "API #2 exception", e)
            }

            false
        }
    }

    // --- QR parsing helpers ---------------------------------------------------

    private data class ParsedIds(val primary: String, val fallback: String?)

    /**
     * Accepts:
     *  - "GUARD_QR_<id>"  -> primary = <id>, fallback = full token
     *  - URL ...?qr_id=XYZ -> primary = XYZ
     *  - "qr_id=XYZ"       -> primary = XYZ
     *  - JSON {"qr_id":"XYZ"} -> primary = XYZ
     *  - plain token       -> primary = token
     */
    private fun parseQrIds(raw: String): ParsedIds {
        val trimmed = raw.trim()

        // Pattern: GUARD_QR_<id>
        val guardPrefix = "GUARD_QR_"
        if (trimmed.startsWith(guardPrefix, ignoreCase = true) && trimmed.length > guardPrefix.length) {
            val stripped = trimmed.substring(guardPrefix.length)
                .takeWhile { it != ' ' && it != '\n' && it != '\t' }
            return ParsedIds(primary = stripped, fallback = trimmed)
        }

        // URL / query style
        trimmed.substringAfter("qr_id=", missingDelimiterValue = "")
            .takeIf { it.isNotEmpty() }
            ?.let { q ->
                val id = q.takeWhile { ch -> ch != '&' && ch != ' ' && ch != '\n' }
                return ParsedIds(primary = id, fallback = null)
            }

        // key=value start
        if (trimmed.startsWith("qr_id=")) {
            return ParsedIds(primary = trimmed.removePrefix("qr_id=").trim(), fallback = null)
        }

        // JSON
        """"qr_id"\s*:\s*"([^"]+)"""".toRegex().find(trimmed)?.groupValues?.getOrNull(1)?.let { id ->
            return ParsedIds(primary = id, fallback = null)
        }

        // Fallback: whole token
        return ParsedIds(primary = trimmed.take(128), fallback = null)
    }

    // --- Location + misc helpers ---------------------------------------------

    private suspend fun getCurrentLocationOrNull(): Location? {
        val fused = LocationServices.getFusedLocationProviderClient(requireContext())
        val token = CancellationTokenSource()

        // Try quick high-accuracy single fix (timeout ~3s)
        val current = withTimeoutOrNull(3000) {
            Log.d(TAG, "getCurrentLocation(PRIORITY_HIGH_ACCURACY) ...")
            fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token).awaitOrNull()
        }
        if (current != null) return current

        Log.d(TAG, "current null, using lastLocation ...")
        return fused.lastLocation.awaitOrNull()
    }

    // Task<T> -> suspend helper
    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitOrNull(): T? =
        suspendCancellableCoroutine { cont ->
            addOnSuccessListener { cont.resume(it) {} }
            addOnFailureListener { cont.resume(null) {} }
            addOnCanceledListener { cont.resume(null) {} }
        }

    private fun showLoading(show: Boolean) {
        binding.loadingOverlay.visibility = if (show) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
