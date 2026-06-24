package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.carlosdev.educontrol.databinding.ActivityLoginBinding
import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
//Firebase
import com.google.firebase.auth.FirebaseAuth
import kotlin.jvm.java
//Notificaciones
import com.onesignal.OneSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val ONESIGNAL_APP_ID = "80535289-53fd-43f3-b992-0326826ad836"
        OneSignal.initWithContext(this, ONESIGNAL_APP_ID)

        CoroutineScope(Dispatchers.IO).launch {
            OneSignal.Notifications.requestPermission(true)
        }

        enableEdgeToEdge()
        val prefs = getSharedPreferences("config_app", MODE_PRIVATE)
        val modoOscuroActivo = prefs.getBoolean("modo_oscuro", false)
        AppCompatDelegate.setDefaultNightMode(if (modoOscuroActivo) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        // Inicialización de Firebase
        auth = FirebaseAuth.getInstance()
        configurarLogin()
        binding.btnRegister.setOnClickListener {

            val intent = Intent(this, SeleccionRol::class.java)
            startActivity(intent)

        }
        //Recuperación de contraseña

        binding.tvForgotPassword.setOnClickListener {
            val intent = Intent(this, RecuperarPasswordActivity::class.java)
            startActivity(intent)
        }
    }

    private fun configurarLogin() {

        binding.btnLogin.setOnClickListener {

            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isEmpty()) {
                binding.etEmail.error = "Ingrese su correo"
                binding.etEmail.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                binding.etPassword.error = "Ingrese su contraseña"
                binding.etPassword.requestFocus()
                return@setOnClickListener
            }

           /* Toast.makeText(this, "Login correcto (simulado)", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)
            finish()*/
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->

                    if (task.isSuccessful) {

                        val user = auth.currentUser

                        if (user != null && user.isEmailVerified) {

                            Toast.makeText(this, "Bienvenido", Toast.LENGTH_SHORT).show()

                            val intent = Intent(this, HomeActivity::class.java)
                            startActivity(intent)
                            finish()

                        } else {

                            Toast.makeText(
                                this,
                                "Verifica tu correo antes de iniciar sesión",
                                Toast.LENGTH_LONG
                            ).show()

                            auth.signOut()
                        }

                    } else {

                        Toast.makeText(
                            this,
                            "Error: ${task.exception?.message}",
                            Toast.LENGTH_LONG
                        ).show()

                    }
                }
        }
    }

    // Función para mantener la sesión abierta si el usuario ya se logueó y cierra la app
    override fun onStart() {
        super.onStart()

        val currentUser = auth.currentUser

        if (currentUser != null && currentUser.isEmailVerified) {

            val intent = Intent(this, HomeActivity::class.java)
            startActivity(intent)
            finish()

        }
    }

}