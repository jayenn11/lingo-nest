package com.example.lingonest.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.lingonest.MainActivity
import com.example.lingonest.databinding.ActivityRegisterBinding
import com.example.lingonest.utils.applyBottomSystemBarPadding
import com.example.lingonest.utils.applyTopSystemBarPadding
import com.example.lingonest.utils.setStatusBarIconStyle
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setStatusBarIconStyle(isLightBackground = false)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.layoutHeader.applyTopSystemBarPadding(extraTopDp = 12)
        binding.main.applyBottomSystemBarPadding()

        setupListeners()
        observeUiState()
    }

    private fun setupListeners() {
        binding.etName.doAfterTextChanged { viewModel.clearError() }
        binding.etEmail.doAfterTextChanged { viewModel.clearError() }
        binding.etPassword.doAfterTextChanged { viewModel.clearError() }
        binding.etConfirmPassword.doAfterTextChanged { viewModel.clearError() }

        binding.btnBack.setOnClickListener { finish() }
        binding.tvGoToLogin.setOnClickListener { finish() }

        binding.btnRegister.setOnClickListener {
            val nama = binding.etName.text?.toString().orEmpty()
            val email = binding.etEmail.text?.toString().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            val confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()
            viewModel.register(nama, email, password, confirmPassword)
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is AuthUiState.Idle -> {
                            setLoading(false)
                            binding.tvError.visibility = View.GONE
                        }
                        is AuthUiState.Loading -> {
                            setLoading(true)
                            binding.tvError.visibility = View.GONE
                        }
                        is AuthUiState.Success -> {
                            setLoading(false)
                            val intent = Intent(this@RegisterActivity, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }
                            startActivity(intent)
                            finish()
                        }
                        is AuthUiState.Error -> {
                            setLoading(false)
                            binding.tvError.text = state.message
                            binding.tvError.visibility = View.VISIBLE
                        }
                    }
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnRegister.isEnabled = !isLoading
        binding.btnBack.isEnabled = !isLoading
        binding.tvGoToLogin.isEnabled = !isLoading
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
    }
}
