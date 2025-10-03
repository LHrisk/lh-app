package com.lhriskmanagementsecurity.Fragment

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.databinding.FragmentResetPasswordBinding

class ResetPasswordFragment : Fragment() {

    private var _binding: FragmentResetPasswordBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentResetPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupActionBar()
        setUpButton()
        setUpClickListner()
    }

    private fun setUpClickListner(){
        binding.sendLink.setOnClickListener{
            val navOptions = NavOptions.Builder()
                .setPopUpTo(R.id.resetPasswordFragment, true)
                .build()
            findNavController().navigate(
                R.id.action_resetPasswordFragment_to_OTPVerificationFragment,
                null,
                navOptions
            )
        }
    }

    private fun setUpButton(){
        binding.etUserEmail.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {}

            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {
                val linkText = p0.toString()
                val isTextNotEmpty = linkText.isNotEmpty()

                binding.sendLink.isEnabled = isTextNotEmpty
                binding.sendLink.isClickable = isTextNotEmpty

                if (isTextNotEmpty) {
                    binding.sendLink.background = ContextCompat.getDrawable(requireContext(),
                        R.drawable.bg_button
                    )
                    binding.sendLink.setTextColor(ContextCompat.getColor(requireContext(),
                        R.color.white
                    ))
                } else {
                    binding.sendLink.background = ContextCompat.getDrawable(requireContext(),
                        R.drawable.bg_btn_disabbled
                    )
                    binding.sendLink.setTextColor(ContextCompat.getColor(requireContext(),
                        R.color.grey
                    ))
                }
            }

            override fun afterTextChanged(p0: Editable?) {}
        })
    }

    private fun setupActionBar() {
        (activity as? AppCompatActivity)?.setSupportActionBar(binding.tbResetPassword.toolbar)
        binding.tbResetPassword.tvToolbar.text = resources.getString(R.string.reset_password)

        val actionBar = (activity as? AppCompatActivity)?.supportActionBar

        actionBar?.apply {
            title = null
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.arrow_left)
        }
        binding.tbResetPassword.toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressed()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}