package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.carlosdev.educontrol.databinding.ActivityCrearDudaBinding
import com.carlosdev.educontrol.model.Duda
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CrearDudaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCrearDudaBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCrearDudaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        binding.btnPublicarDuda.setOnClickListener {
            validarYPublicar()
        }
    }

    private fun validarYPublicar() {
        val titulo = binding.edtTituloDuda.text.toString().trim()
        val descripcion = binding.edtDescDuda.text.toString().trim()

        if (titulo.isEmpty()) {
            binding.inputLayoutTituloDuda.error = "Escribe un título"
            return
        } else {
            binding.inputLayoutTituloDuda.error = null
        }

        if (descripcion.isEmpty()) {
            binding.inputLayoutDescDuda.error = "Explica tu duda"
            return
        } else {
            binding.inputLayoutDescDuda.error = null
        }

        // Obtener datos del contexto local
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        val grupoActivo = prefs.getString("grupo_activo", "") ?: ""
        val currentUser = auth.currentUser

        if (grupoActivo.isEmpty() || currentUser == null) {
            Toast.makeText(this, "Error de sesión o grupo no seleccionado", Toast.LENGTH_SHORT).show()
            return
        }

        // Bloquear el botón para evitar dobles clics
        binding.btnPublicarDuda.isEnabled = false
        binding.btnPublicarDuda.text = "Publicando..."

        // Consultamos el nombre del usuario (puedes omitir este bloque si ya guardas el nombre en SharedPreferences)
        db.collection("usuarios").document(currentUser.uid).get()
            .addOnSuccessListener { documento ->
                val nombreAutor = documento.getString("nombre") ?: "Alumno"
                subirDudaAFirestore(grupoActivo, currentUser.uid, nombreAutor, titulo, descripcion)
            }
            .addOnFailureListener {
                // Si falla la consulta del nombre, usamos el correo o un genérico
                subirDudaAFirestore(grupoActivo, currentUser.uid, "Alumno", titulo, descripcion)
            }
    }

    private fun subirDudaAFirestore(
        grupo: String,
        uid: String,
        nombre: String,
        titulo: String,
        descripcion: String
    ) {
        val nuevaDuda = Duda(
            id = "", // Firestore generará esto automáticamente al usar .add()
            idGrupo = grupo,
            titulo = titulo,
            descripcion = descripcion,
            autorUid = uid,
            autorNombre = nombre,
            timestamp = System.currentTimeMillis(),
            estado = "PENDIENTE",
            respuesta = ""
        )

        db.collection("dudas")
            .add(nuevaDuda)
            .addOnSuccessListener {
                Toast.makeText(this, "¡Pregunta publicada!", Toast.LENGTH_SHORT).show()
                finish() // Cierra la pantalla y regresa al foro
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al publicar: ${e.message}", Toast.LENGTH_LONG).show()
                binding.btnPublicarDuda.isEnabled = true
                binding.btnPublicarDuda.text = "Publicar Pregunta"
            }
    }
}