package com.lhriskmanagementsecurity.Fragment

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.databinding.FragmentOTPVerificationBinding

class OTPVerificationFragment : Fragment() {

    private var _binding: FragmentOTPVerificationBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOTPVerificationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupActionBar()

        binding.btnConfirm.setOnClickListener{
            val navOptions = NavOptions.Builder()
                .setPopUpTo(R.id.OTPVerificationFragment, true)
                .build()
            findNavController().navigate(
                R.id.action_OTPVerificationFragment_to_loginFragment,
                null,
                navOptions
            )
        }

        setupEditText(binding.otp1, nextView = binding.otp2, prevView = null)
        setupEditText(binding.otp2, nextView = binding.otp3, prevView = binding.otp1)
        setupEditText(binding.otp3, nextView = binding.otp4, prevView = binding.otp2)
        setupEditText(binding.otp4, nextView = null, prevView = binding.otp3)
    }

    private fun setupEditText(currentView: EditText, nextView: EditText?, prevView: EditText?) {
        currentView.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (s?.length == 1) {
                    changeOtpBoxBg(currentView, R.color.otp_blue_bg, R.color.dark_blue)
                    nextView?.requestFocus()
                } else if (s?.length == 0) {
                    if (currentView.hasFocus()) {
                        changeOtpBoxBg(currentView, R.color.otp_blue_bg, R.color.dark_blue)
                    } else {
                        changeOtpBoxBg(currentView, R.color.otp_grey_bg, R.color.light_grey)
                    }
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        currentView.setOnKeyListener { v, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_DEL && event.action == KeyEvent.ACTION_DOWN) {
                if (currentView.text.isEmpty() && prevView != null) {
                    prevView.text.clear()
                    prevView.requestFocus()
                    return@setOnKeyListener true
                }
            }
            false
        }

        currentView.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                changeOtpBoxBg(currentView, R.color.otp_blue_bg, R.color.dark_blue)
            } else {
                if (currentView.text.isEmpty()) {
                    changeOtpBoxBg(currentView, R.color.otp_grey_bg, R.color.light_grey)
                } else {
                    changeOtpBoxBg(currentView, R.color.otp_blue_bg, R.color.dark_blue)
                }
            }
        }

        // Initial state setup
        if (currentView.text.isEmpty()) {
            changeOtpBoxBg(currentView, R.color.otp_grey_bg, R.color.light_grey)
        } else {
            changeOtpBoxBg(currentView, R.color.otp_blue_bg, R.color.dark_blue)
        }
    }

    private fun changeOtpBoxBg(currentView: EditText, otpBg: Int, viewBg: Int) {
        currentView.backgroundTintList = ColorStateList.valueOf(resources.getColor(otpBg))
        when (currentView) {
            binding.otp1 -> binding.vOtp1.background = resources.getDrawable(viewBg, null)
            binding.otp2 -> binding.vOtp2.background = resources.getDrawable(viewBg, null)
            binding.otp3 -> binding.vOtp3.background = resources.getDrawable(viewBg, null)
            binding.otp4 -> binding.vOtp4.background = resources.getDrawable(viewBg, null)
        }
    }

    private fun setupActionBar() {
        (activity as AppCompatActivity).setSupportActionBar(binding.tbOtpVerification.toolbar)
        binding.tbOtpVerification.tvToolbar.text = resources.getString(R.string.otp_verification)

        val actionBar = (activity as AppCompatActivity).supportActionBar

        actionBar?.apply {
            title = null
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_back_btn)
        }
        binding.tbOtpVerification.toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressed()
        }

    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}