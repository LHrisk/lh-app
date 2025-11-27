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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.lhriskmanagementsecurity.Activity.MainActivity
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.ViewModal.LoginViewModal
import com.lhriskmanagementsecurity.ViewModal.LoginViewModelFactory
import com.lhriskmanagementsecurity.auth.TokenManager
import com.lhriskmanagementsecurity.data.repo.AuthRepository
import com.lhriskmanagementsecurity.databinding.FragmentLoginBinding
import com.lhriskmanagementsecurity.tracking.LocationService
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private var isGuardLogin = false

    private val viewModel: LoginViewModal by viewModels {
        LoginViewModelFactory(AuthRepository())
    }

    private val TAG = "LoginFragment"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val token = TokenManager.getAccessToken()
        if (!token.isNullOrBlank()) {
            startActivity(Intent(requireContext(), MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            })
            requireActivity().finish()
            return
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {

        binding.progress.isVisible = false

        setupTabs()

        binding.btnLogin.setOnClickListener {

            val input = binding.etUserEmail.text.toString().trim()
            val password = binding.etUserPass.text.toString().trim()

            Log.d(TAG, "Login button clicked. Mode = ${if (isGuardLogin) "GUARD" else "ADMIN"}")
            Log.d(TAG, "Entered username/name: $input")

            if (isGuardLogin) {
                // ----------------------------
                // GUARD LOGIN
                // ----------------------------
                val phone = binding.etPhone.text.toString().trim()

                if (input.isEmpty() || phone.isEmpty() || password.isEmpty()) {
                    showError("Guard name, phone, and password are required")
                    Log.e(TAG, "Guard login fields missing: name=$input, phone=$phone, pass=$password")
                    return@setOnClickListener
                }

                Log.d(TAG, "Sending GUARD login request → name=$input, phone=$phone")
                viewModel.guard_login(
                    name = input,
                    phone = phone,
                    password = password
                )

            } else {
                // ----------------------------
                // ADMIN / STAFF LOGIN
                // ----------------------------
                if (input.isEmpty() || password.isEmpty()) {
                    showError("Email and password are required")
                    Log.e(TAG, "Admin login fields missing: email=$input, password=$password")
                    return@setOnClickListener
                }

                Log.d(TAG, "Sending ADMIN login request → email=$input")
                viewModel.login(
                    username = input,
                    password = password
                )
            }
        }

        observeLoginStates()
    }

    private fun setupTabs() {
        binding.tabAdmin.setOnClickListener {
            isGuardLogin = false
            switchToAdminUI()
        }

        binding.tabGuard.setOnClickListener {
            isGuardLogin = true
            switchToGuardUI()
        }
    }

    private fun switchToAdminUI() {
        binding.tabAdmin.setBackgroundResource(R.drawable.tab_selected_background)
        binding.tabAdmin.setTextColor(requireContext().getColor(R.color.white))

        binding.tabGuard.setBackgroundResource(R.drawable.tab_unselected_background)
        binding.tabGuard.setTextColor(requireContext().getColor(R.color.et_stroke_grey))

        binding.tvLabelEmail.text = "Email"
        binding.tilEmail.hint = "Enter your email address"
        binding.phoneLayout.visibility = View.GONE
    }

    private fun switchToGuardUI() {
        binding.tabGuard.setBackgroundResource(R.drawable.tab_selected_background)
        binding.tabGuard.setTextColor(requireContext().getColor(R.color.white))

        binding.tabAdmin.setBackgroundResource(R.drawable.tab_unselected_background)
        binding.tabAdmin.setTextColor(requireContext().getColor(R.color.et_stroke_grey))

        binding.tvLabelEmail.text = "Guard Name"
        binding.tilEmail.hint = "Enter guard name"
        binding.phoneLayout.visibility = View.VISIBLE
    }

    private fun observeLoginStates() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collectLatest { state ->
                when (state) {

                    is LoginViewModal.UiState.Loading -> showLoading()

                    is LoginViewModal.UiState.Success -> {
                        hideLoading()
                        handleSuccess(state.token.accessToken, state.token.refreshToken, state.token.user?.role)
                    }

                    is LoginViewModal.UiState.Error -> {
                        hideLoading()
                        showError(state.message)
                    }

                    else -> Unit
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.login_state.collectLatest { state ->
                when (state) {

                    is LoginViewModal.LoginUiState.Loading -> showLoading()

                    is LoginViewModal.LoginUiState.Success -> {
                        hideLoading()
                        TokenManager.saveTokens(state.token.access_token, null)
                        goToMain()
                    }

                    is LoginViewModal.LoginUiState.Error -> {
                        hideLoading()
                        showError(state.message)
                    }

                    else -> Unit
                }
            }
        }
    }

    private fun showLoading() {
        binding.progress.isVisible = true
        binding.mainLayout.alpha = 0.5f
        binding.btnLogin.isEnabled = false
    }

    private fun hideLoading() {
        binding.progress.isVisible = false
        binding.mainLayout.alpha = 1f
        binding.btnLogin.isEnabled = true
    }

    private fun handleSuccess(access: String?, refresh: String?, role: String?) {
        if (access.isNullOrBlank()) {
            showError("Invalid access token")
            return
        }

        TokenManager.saveTokens(access, refresh)
        TokenManager.saveRoles(listOf(role ?: ""))

        // Start Live Tracking if Supervisor
        val appContext = requireActivity().applicationContext
        if (role == "SUPERVISOR") {
            val intent = Intent(appContext, LocationService::class.java)
            appContext.startForegroundService(intent)
        }

        goToMain()
    }


    private fun goToMain() {
        startActivity(Intent(requireContext(), MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        })
        requireActivity().finish()
    }

    private fun showError(msg: String) {
        Log.e(TAG, "Showing error dialog: $msg")
        Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
