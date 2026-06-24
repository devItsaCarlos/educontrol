package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.carlosdev.educontrol.databinding.ActivityDetalleDudaBinding
import com.carlosdev.educontrol.model.Duda
import com.google.firebase.firestore.FirebaseFirestore

class DetalleDudaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetalleDudaBinding
    private lateinit var db: FirebaseFirestore
    private var dudaId: String = ""
    private var rolUsuario: String = "alumno"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetalleDudaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        // Leemos quién está usando la app
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        rolUsuario = prefs.getString("rol_usuario", "alumno") ?: "alumno"

        // Recuperamos el ID que enviamos desde el ForoActivity
        dudaId = intent.getStringExtra("DUDA_ID") ?: ""

        if (dudaId.isNotEmpty()) {
            obtenerDatosDuda()
        } else {
            Toast.makeText(this, "Error al cargar la información", Toast.LENGTH_SHORT).show()
            finish()
        }

        binding.btnEnviarRespuesta.setOnClickListener {
            guardarRespuesta()
        }
    }

    private fun obtenerDatosDuda() {
        db.collection("dudas").document(dudaId).get()
            .addOnSuccessListener { documento ->
                if (documento.exists()) {
                    val duda = documento.toObject(Duda::class.java)
                    if (duda != null) {

                        // Llenamos la información de la pregunta
                        binding.txtDetalleAutor.text = "Preguntado por: ${duda.autorNombre}"
                        binding.txtDetalleTitulo.text = duda.titulo
                        binding.txtDetalleDescripcion.text = duda.descripcion

                        // Adaptamos la vista según el rol
                        configurarVistaPorRol(duda)
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al conectar con la base de datos", Toast.LENGTH_SHORT).show()
            }
    }

    private fun configurarVistaPorRol(duda: Duda) {
        if (rolUsuario == "alumno") {
            // VISTA ALUMNO: Ocultamos controles de edición
            binding.inputLayoutRespuesta.visibility = View.GONE
            binding.btnEnviarRespuesta.visibility = View.GONE

            // Mostramos el texto de lectura
            binding.txtRespuestaOficial.visibility = View.VISIBLE

            if (duda.estado == "RESUELTA" && duda.respuesta.isNotEmpty()) {
                binding.txtEtiquetaRespuesta.text = "Respuesta del Profesor:"
                binding.txtRespuestaOficial.text = duda.respuesta
                // Le quitamos las itálicas por si estaban puestas
                binding.txtRespuestaOficial.setTypeface(null, android.graphics.Typeface.NORMAL)
            } else {
                binding.txtEtiquetaRespuesta.text = "Estado:"
                binding.txtRespuestaOficial.text = "El profesor aún no ha respondido a esta duda. Vuelve más tarde."
                // Ponemos el texto en itálica para que parezca un aviso
                binding.txtRespuestaOficial.setTypeface(null, android.graphics.Typeface.ITALIC)
            }

        } else {
            // VISTA DOCENTE: Mostramos controles de edición
            binding.inputLayoutRespuesta.visibility = View.VISIBLE
            binding.btnEnviarRespuesta.visibility = View.VISIBLE

            // Ocultamos el texto de lectura del alumno
            binding.txtRespuestaOficial.visibility = View.GONE

            binding.txtEtiquetaRespuesta.text = "Redactar Respuesta Oficial:"

            // Si ya tenía respuesta previa, se la precargamos para que pueda editarla
            if (duda.respuesta.isNotEmpty()) {
                binding.edtRespuesta.setText(duda.respuesta)
                binding.btnEnviarRespuesta.text = "Actualizar Respuesta"
            }
        }
    }

    private fun guardarRespuesta() {
        val textoRespuesta = binding.edtRespuesta.text.toString().trim()

        if (textoRespuesta.isEmpty()) {
            binding.inputLayoutRespuesta.error = "La respuesta no puede ir vacía"
            return
        } else {
            binding.inputLayoutRespuesta.error = null
        }

        val actualizaciones = mapOf(
            "respuesta" to textoRespuesta,
            "estado" to "RESUELTA"
        )

        db.collection("dudas").document(dudaId)
            .update(actualizaciones)
            .addOnSuccessListener {
                Toast.makeText(this, "Respuesta publicada en el foro", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "No se pudo guardar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}