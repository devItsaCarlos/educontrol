package com.carlosdev.educontrol.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.carlosdev.educontrol.databinding.ActivitySeleccionRolBinding

class SeleccionRol : AppCompatActivity() {

    private lateinit var binding: ActivitySeleccionRolBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Usamos ViewBinding para inflar el XML de selección de rol
        binding = ActivitySeleccionRolBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        configurarNavegacion()
    }

    private fun configurarNavegacion() {

        // CAMINO 1: Registro de Estudiante
        binding.cardEstudiante.setOnClickListener {
            val intent = Intent(this, RegisterAlumnosActivity::class.java)
            startActivity(intent)
        }

        // CAMINO 2: Registro de Docente
        binding.cardDocente.setOnClickListener {
            val intent = Intent(this, RegisterDocenteActivity::class.java)
            startActivity(intent)
        }

        // ACCIÓN SECUNDARIA: Regresar al Login
        binding.btnVolverLogin.setOnClickListener {
            // finish() cierra esta pantalla y te devuelve al Login que ya estaba abierto
            finish()
        }
    }
}