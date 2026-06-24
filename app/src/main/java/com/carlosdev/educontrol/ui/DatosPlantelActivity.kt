package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.carlosdev.educontrol.databinding.ActivityDatosPlantelBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class DatosPlantelActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDatosPlantelBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDatosPlantelBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        binding.btnRegresar.setOnClickListener {
            finish()
        }

        binding.btnGuardarPlantel.setOnClickListener {
            guardarDatos()
        }

        cargarDatosActuales()
    }

    private fun cargarDatosActuales() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("usuarios").document(uid).get()
            .addOnSuccessListener { documento ->
                if (documento.exists()) {
                    // Si ya existen datos, los mostramos en las cajas de texto
                    val plantelActual = documento.getString("plantel") ?: ""
                    val cctActual = documento.getString("cct") ?: ""

                    binding.edtNombrePlantel.setText(plantelActual)
                    binding.edtCct.setText(cctActual)
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "No se pudieron cargar los datos actuales", Toast.LENGTH_SHORT).show()
            }
    }

    private fun guardarDatos() {
        val nombrePlantel = binding.edtNombrePlantel.text.toString().trim()
        val cct = binding.edtCct.text.toString().trim().uppercase() // Forzamos mayúsculas para la clave

        if (nombrePlantel.isEmpty()) {
            binding.inputLayoutNombrePlantel.error = "Ingresa el nombre del plantel"
            return
        } else {
            binding.inputLayoutNombrePlantel.error = null
        }

        if (cct.isEmpty()) {
            binding.inputLayoutCct.error = "Ingresa la clave del centro de trabajo"
            return
        } else {
            binding.inputLayoutCct.error = null
        }

        val uid = auth.currentUser?.uid ?: return

        // Bloqueamos el botón temporalmente para evitar múltiples clics
        binding.btnGuardarPlantel.isEnabled = false
        binding.btnGuardarPlantel.text = "Guardando..."

        // Actualizamos solo los campos específicos en Firestore
        val actualizaciones = mapOf(
            "plantel" to nombrePlantel,
            "cct" to cct
        )

        db.collection("usuarios").document(uid).update(actualizaciones)
            .addOnSuccessListener {
                Toast.makeText(this, "Datos del plantel actualizados", Toast.LENGTH_SHORT).show()
                finish() // Cerramos la pantalla al terminar
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_SHORT).show()
                binding.btnGuardarPlantel.isEnabled = true
                binding.btnGuardarPlantel.text = "Guardar Cambios"
            }
    }
}