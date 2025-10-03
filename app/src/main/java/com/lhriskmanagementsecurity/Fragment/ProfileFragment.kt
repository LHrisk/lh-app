package com.lhriskmanagementsecurity.Fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.ViewModal.ProfileViewModel
import com.lhriskmanagementsecurity.ViewModal.ProfileViewModelFactory
import com.lhriskmanagementsecurity.data.remote.model.GuardProfile
import com.lhriskmanagementsecurity.data.repo.ProfileRepository
import com.lhriskmanagementsecurity.databinding.FragmentProfileBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels {
        ProfileViewModelFactory(ProfileRepository())
    }

    private var navigatedBack = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupActionBar()

        // Show loader immediately while we fire the API
        showLoading(true)
        viewModel.loadProfile()

        // Observe state and bind UI
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collectLatest { state ->
                when (state) {
                    is ProfileViewModel.UiState.Idle -> {
                        // no-op
                    }
                    is ProfileViewModel.UiState.Loading -> {
                        showLoading(true)
                    }
                    is ProfileViewModel.UiState.Success -> {
                        showLoading(false)
                        bindProfile(state.profile)
                    }
                    is ProfileViewModel.UiState.Error -> {
                        showLoading(false)
                        // toast + go back to previous screen
                        if (!navigatedBack) {
                            navigatedBack = true
                            Toast.makeText(requireContext(), "Failed to fetch profile", Toast.LENGTH_LONG).show()
                            // Navigate back safely
                            findNavController().popBackStack()
                        }
                    }
                }
            }
        }
    }

    private fun showLoading(show: Boolean) {
        binding.progressOverlay.isVisible = show
    }

    private fun bindProfile(p: GuardProfile) {
        binding.usserName.text = p.name
        binding.userEmail.text = p.email
        binding.txtName.text = p.name
        binding.txtEmail.text = p.email
        binding.designationWithCampus.text = p.role
        binding.todaysScans.text = p.todayScans.toString()
        binding.totalScans.text = p.totalScans.toString()

        // map other fields as needed (role, lastLoginAt, todayScans, totalScans, etc.)
        // e.g. binding.userRole.text = p.role
    }

    private fun setupActionBar() {
        (activity as? AppCompatActivity)?.setSupportActionBar(binding.tbProfile.toolbar)
        binding.tbProfile.tvToolbar.text = getString(R.string.profile)

        (activity as? AppCompatActivity)?.supportActionBar?.apply {
            title = null
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }
        binding.tbProfile.toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
