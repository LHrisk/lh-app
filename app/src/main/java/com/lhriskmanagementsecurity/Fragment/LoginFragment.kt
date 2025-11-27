package com.lhriskmanagementsecurity.Fragment

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.lhriskmanagementsecurity.Activity.MainActivity
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.ViewModal.LoginViewModal
import com.lhriskmanagementsecurity.ViewModal.LoginViewModelFactory
import com.lhriskmanagementsecurity.ViewModal.TrackingViewModel
import com.lhriskmanagementsecurity.ViewModal.TrackingViewModelFactory
import com.lhriskmanagementsecurity.auth.TokenManager
import com.lhriskmanagementsecurity.data.remote.ApiClient
import com.lhriskmanagementsecurity.data.remote.TrackingApi
import com.lhriskmanagementsecurity.data.repo.AuthRepository
import com.lhriskmanagementsecurity.data.repo.TrackingRepository
import com.lhriskmanagementsecurity.databinding.FragmentLoginBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LoginViewModal by viewModels {
        LoginViewModelFactory(AuthRepository())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ✅ Skip login if already authenticated
        val token = TokenManager.getAccessToken()
        if (!token.isNullOrBlank()) {
            Log.d("LoginFragment", "Existing token found. Redirecting to MainActivity.")
            startActivity(Intent(requireContext(), MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            })
            requireActivity().finish()
            return
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.progress?.isVisible = false

        binding.btnLogin.setOnClickListener {
            val username = binding.etUserEmail.text?.toString()?.trim().orEmpty()
            val password = binding.etUserPass.text?.toString()?.trim().orEmpty()

            Log.d("LoginFragment", "Login clicked. username=$username (password hidden)")
            viewModel.login(username, password)
        }

        binding.txtResetPassword.setOnClickListener {
            findNavController().navigate(R.id.action_loginFragment_to_resetPasswordFragment)
        }

        // Observe state
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collectLatest { state ->
                when (state) {
                    is LoginViewModal.UiState.Idle -> {
                        Log.d("LoginFragment", "State = Idle")
                        binding.progress?.isVisible = false
                        binding.mainLayout?.alpha = 1f
                        binding.btnLogin.isEnabled = true
                    }
                    is LoginViewModal.UiState.Loading -> {
                        Log.d("LoginFragment", "State = Loading")
                        binding.progress?.isVisible = true
                        binding.mainLayout?.alpha = 0.5f
                        binding.btnLogin.isEnabled = false
                    }
                    is LoginViewModal.UiState.Success -> {
                        Log.d("LoginFragment", "State = Success")

                        binding.progress?.isVisible = false
                        binding.mainLayout?.alpha = 1f
                        binding.btnLogin.isEnabled = true

                        val access = state.token.accessToken ?: ""
                        val refresh = state.token.refreshToken
                        if (access.isBlank()) {
                            Log.e("LoginFragment", "Success but accessToken is null/blank")
                            MaterialAlertDialogBuilder(requireContext())
                                .setTitle("Login Error")
                                .setMessage("Could not read access token from server response.")
                                .setPositiveButton("OK", null)
                                .show()
                            return@collectLatest
                        }

                        // ✅ Save tokens
                        TokenManager.saveTokens(access, refresh)

                        // ✔ Get FCM token
                        val fcmToken = TokenManager.getFcmToken()

                        if (!fcmToken.isNullOrBlank()) {
                            val trackingVM = TrackingViewModelFactory(
                                TrackingRepository(ApiClient.create(TrackingApi::class.java))
                            ).create(TrackingViewModel::class.java)

                            trackingVM.registerFcmToken(fcmToken)
                        }


                        // ✅ Save roles (GuardDto.role is a String; wrap as list)
                        val roleStr = state.token.user?.role
                        val roles: List<String> =
                            if (!roleStr.isNullOrBlank()) listOf(roleStr)
                            else TokenManager.extractRolesFromAccessToken(access)
                        TokenManager.saveRoles(roles)

                        // ✅ Go to MainActivity and clear auth stack
                        startActivity(Intent(requireContext(), MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        })
                        requireActivity().finish()
                    }
                    is LoginViewModal.UiState.Error -> {
                        Log.e("LoginFragment", "State = Error: ${state.message}")
                        binding.progress?.isVisible = false
                        binding.mainLayout?.alpha = 1f
                        binding.btnLogin.isEnabled = true

                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Login Failed")
                            .setMessage(state.message)
                            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                            .show()

                        Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
