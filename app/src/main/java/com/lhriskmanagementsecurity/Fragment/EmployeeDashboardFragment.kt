package com.lhriskmanagementsecurity.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.databinding.FragmentEmployeeDashboardBinding

class EmployeeDashboardFragment : Fragment() {

    private var _binding: FragmentEmployeeDashboardBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEmployeeDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Listen for scan result (keep your toast here)
        parentFragmentManager.setFragmentResultListener("qr_result", viewLifecycleOwner) { _, _ ->
            Toast.makeText(requireContext(), "Scan done ✅", Toast.LENGTH_SHORT).show()
        }

        // Open Profile — no profile passed from dashboard anymore
        binding.ivUserImg.setOnClickListener {
            findNavController().navigate(
                R.id.action_employeeDashboardFragment_to_profileFragment
            )
        }

        binding.btnScan.setOnClickListener {
            findNavController().navigate(R.id.action_employeeDashboardFragment_to_qrScanFragment)
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
