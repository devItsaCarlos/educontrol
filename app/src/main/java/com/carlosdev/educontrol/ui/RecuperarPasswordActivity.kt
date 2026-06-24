package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.carlosdev.educontrol.databinding.ActivityRecuperarPasswordBinding
import com.google.firebase.auth.FirebaseAuth

class RecuperarPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRecuperarPasswordBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRecuperarPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        auth = FirebaseAuth.getInstance()

        // Regresar al Login
        binding.btnRegresar.setOnClickListener {
            finish()
        }

        // Enviar el correo de recuperación
        binding.btnEnviar.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()

            if (email.isEmpty()) {
                binding.tilEmail.error = "Por favor, ingresa tu correo electrónico"
                binding.etEmail.requestFocus()
                return@setOnClickListener
            }

            // Quitamos el error si el usuario ya escribió algo
            binding.tilEmail.error = null

            // Enviamos la petición a Firebase
            auth.sendPasswordResetEmail(email)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(
                            this,
                            "¡Listo! Revisa tu bandeja de entrada para restablecer tu contraseña.",
                            Toast.LENGTH_LONG
                        ).show()

                        finish()
                    } else {
                        Toast.makeText(
                            this,
                            "Error: No pudimos encontrar este correo asociado a una cuenta.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }
    }
}