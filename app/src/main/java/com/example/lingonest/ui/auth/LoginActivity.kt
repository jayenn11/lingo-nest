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
import com.example.lingonest.databinding.ActivityLoginBinding
import com.example.lingonest.utils.applyBottomSystemBarPadding
import com.example.lingonest.utils.applyTopSystemBarPadding
import com.example.lingonest.utils.setStatusBarIconStyle
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (FirebaseAuth.getInstance().currentUser != null) {
            navigateToMain()
            return
        }

        enableEdgeToEdge()
        setStatusBarIconStyle(isLightBackground = false)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.layoutHeader.applyTopSystemBarPadding(extraTopDp = 24)
        binding.main.applyBottomSystemBarPadding()

        setupListeners()
        observeUiState()
    }

    private fun setupListeners() {
        binding.etEmail.doAfterTextChanged { viewModel.clearError() }
        binding.etPassword.doAfterTextChanged { viewModel.clearError() }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text?.toString().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            viewModel.login(email, password)
        }

        binding.tvGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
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
                            navigateToMain()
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
        binding.btnLogin.isEnabled = !isLoading
        binding.tvGoToRegister.isEnabled = !isLoading
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
