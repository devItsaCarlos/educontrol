package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.content.Intent
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.carlosdev.educontrol.databinding.ActivityRegisterDocenteBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterDocenteActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterDocenteBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    // Define aquí el dominio institucional permitido
    private val DOMINIO_INSTITUCIONAL = "@tebaev.edu.mx"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        binding = ActivityRegisterDocenteBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurarRegistro()

        binding.tvGoLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    private fun configurarRegistro() {
        binding.btnCreateAccount.setOnClickListener {
            val nombre = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim().lowercase() // Minúsculas para validar bien
            val password = binding.etPassword.text.toString().trim()
            val confirmPassword = binding.etConfirmPassword.text.toString().trim()

            // 1. Validaciones básicas
            if (nombre.isEmpty()) {
                binding.etName.error = "Ingrese su nombre"
                binding.etName.requestFocus()
                return@setOnClickListener
            }
            if (email.isEmpty()) {
                binding.etEmail.error = "Ingrese su correo"
                binding.etEmail.requestFocus()
                return@setOnClickListener
            }

            // 2. NUEVA VALIDACIÓN: Correo Institucional
            if (!email.endsWith(DOMINIO_INSTITUCIONAL)) {
                binding.etEmail.error = "Usa tu correo institucional ($DOMINIO_INSTITUCIONAL)"
                binding.etEmail.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty() || password.length < 6) {
                binding.etPassword.error = "Mínimo 6 caracteres"
                binding.etPassword.requestFocus()
                return@setOnClickListener
            }
            if (confirmPassword.isEmpty() || password != confirmPassword) {
                binding.etConfirmPassword.error = "Las contraseñas no coinciden"
                binding.etConfirmPassword.requestFocus()
                return@setOnClickListener
            }

            // 3. Crear usuario en Firebase
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val user = auth.currentUser
                        val uid = user!!.uid

                        // 4. Guardar datos en Firestore con el ROL asegurado
                        val usuario = hashMapOf(
                            "nombre" to nombre,
                            "email" to email,
                            "rol" to "docente",
                            "activo" to true
                        )

                        db.collection("usuarios").document(uid).set(usuario)
                            .addOnSuccessListener {
                                user.sendEmailVerification()
                                Toast.makeText(this, "Cuenta creada. Verifica tu correo institucional.", Toast.LENGTH_LONG).show()
                                auth.signOut() // Cerramos sesión para que obligue a verificar
                                startActivity(Intent(this, LoginActivity::class.java))
                                finish()
                            }
                            .addOnFailureListener {
                                Toast.makeText(this, "Error al guardar perfil", Toast.LENGTH_LONG).show()
                            }
                    } else {
                        Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
}