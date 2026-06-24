package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.carlosdev.educontrol.databinding.ActivityAjustesBinding
import com.google.firebase.auth.FirebaseAuth

class AjustesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAjustesBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAjustesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        val prefs = getSharedPreferences("config_app", MODE_PRIVATE)

        binding.btnRegresar.setOnClickListener { finish() }

        // 1. Cargar el estado actual de los interruptores guardados en memoria
        val modoOscuroActivo = prefs.getBoolean("modo_oscuro", false)
        val notificacionesActivas = prefs.getBoolean("notificaciones", true) // Por defecto encendidas

        binding.switchModoOscuro.isChecked = modoOscuroActivo
        binding.switchNotificaciones.isChecked = notificacionesActivas

        // 2. Configurar la acción del Modo Oscuro
        binding.switchModoOscuro.setOnCheckedChangeListener { _, isChecked ->
            // Guardamos la preferencia
            prefs.edit().putBoolean("modo_oscuro", isChecked).apply()

            // Aplicamos el tema inmediatamente
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        // 3. Configurar la acción de las notificaciones (Aún sin lógica de servidor)
        binding.switchNotificaciones.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("notificaciones", isChecked).apply()
            val estado = if (isChecked) "activadas" else "desactivadas"
            Toast.makeText(this, "Notificaciones $estado", Toast.LENGTH_SHORT).show()
        }

        // 4. Configurar el cambio de contraseña
        binding.btnCambiarPassword.setOnClickListener {
            solicitarCambioPassword()
        }
    }

    private fun solicitarCambioPassword() {
        val email = auth.currentUser?.email

        if (email.isNullOrEmpty()) {
            Toast.makeText(this, "No se encontró el correo de tu cuenta", Toast.LENGTH_SHORT).show()
            return
        }

        // Mostramos un diálogo de confirmación para evitar envíos por accidente
        AlertDialog.Builder(this)
            .setTitle("Cambiar contraseña")
            .setMessage("¿Deseas enviar un enlace de recuperación al correo: $email?")
            .setPositiveButton("Enviar enlace") { _, _ ->
                enviarCorreoRecuperacion(email)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun enviarCorreoRecuperacion(email: String) {
        // Bloqueamos el botón temporalmente
        binding.btnCambiarPassword.isEnabled = false

        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                Toast.makeText(this, "Enlace enviado. Revisa tu bandeja de entrada o spam.", Toast.LENGTH_LONG).show()
                binding.btnCambiarPassword.isEnabled = true
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al enviar el correo. Intenta más tarde.", Toast.LENGTH_LONG).show()
                binding.btnCambiarPassword.isEnabled = true
            }
    }
}