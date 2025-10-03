package com.lhriskmanagementsecurity.Fragment

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.lhriskmanagementsecurity.R
import com.lhriskmanagementsecurity.databinding.FragmentChangePasswordBinding

class ChangePasswordFragment : Fragment() {

    private var _binding: FragmentChangePasswordBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        _binding = FragmentChangePasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupActionBar()

        binding.btnConfirm.setOnClickListener {
            Toast.makeText(context, "Password change Successfully", Toast.LENGTH_SHORT).show()
            requireActivity().onBackPressed()
        }
    }

    private fun setupActionBar() {
        (activity as? AppCompatActivity)?.setSupportActionBar(binding.tbNewPassword.toolbar)
        binding.tbNewPassword.tvToolbar.text = getString(R.string.change_password)

        val actionBar = (activity as? AppCompatActivity)?.supportActionBar

        actionBar?.apply {
            title = null
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }
        binding.tbNewPassword.toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressed()
        }

    }
}