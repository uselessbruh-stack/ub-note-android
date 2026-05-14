package com.ubnote.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.ubnote.app.databinding.ActivityLoginBinding
import com.ubnote.app.viewmodel.NoteViewModel

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: NoteViewModel by viewModels()
    private var isSignInMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
        checkUserSession()
    }

    private fun checkUserSession() {
        if (viewModel.isUserSignedIn()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    private fun setupListeners() {
        binding.btnToggleAuth.setOnClickListener {
            toggleAuthMode()
        }

        binding.btnSubmit.setOnClickListener {
            handleAuthSubmit()
        }
    }

    private fun toggleAuthMode() {
        isSignInMode = !isSignInMode
        if (isSignInMode) {
            binding.tvAuthSubtitle.text = getString(R.string.auth_welcome)
            binding.tilName.visibility = View.GONE
            binding.tilConfirmPassword.visibility = View.GONE
            binding.btnSubmit.text = getString(R.string.sign_in)
            binding.tvToggleLabel.text = getString(R.string.no_account)
            binding.btnToggleAuth.text = getString(R.string.sign_up)
        } else {
            binding.tvAuthSubtitle.text = getString(R.string.auth_welcome_new)
            binding.tilName.visibility = View.VISIBLE
            binding.tilConfirmPassword.visibility = View.VISIBLE
            binding.btnSubmit.text = getString(R.string.sign_up)
            binding.tvToggleLabel.text = getString(R.string.have_account)
            binding.btnToggleAuth.text = getString(R.string.sign_in)
        }
        binding.tvError.visibility = View.GONE
    }

    private fun handleAuthSubmit() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty() || (!isSignInMode && name.isEmpty())) {
            showError(getString(R.string.auth_error_empty))
            return
        }

        if (!isSignInMode && password != confirmPassword) {
            showError(getString(R.string.auth_error_mismatch))
            return
        }

        if (password.length < 6) {
            showError(getString(R.string.auth_error_short_password))
            return
        }

        setLoading(true)

        if (isSignInMode) {
            viewModel.signInWithEmail(email, password) { success, message ->
                runOnUiThread {
                    setLoading(false)
                    if (success) {
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    } else {
                        showError(message ?: getString(R.string.auth_failed))
                    }
                }
            }
        } else {
            viewModel.signUpWithEmail(email, password, name) { success, message ->
                if (success) {
                    runOnUiThread {
                        setLoading(false)
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    }
                } else {
                    runOnUiThread {
                        setLoading(false)
                        showError(message ?: getString(R.string.auth_failed))
                    }
                }
            }
        }
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnSubmit.isEnabled = !isLoading
        binding.btnToggleAuth.isEnabled = !isLoading
    }
}
