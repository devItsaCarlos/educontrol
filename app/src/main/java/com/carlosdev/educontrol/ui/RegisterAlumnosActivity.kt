package com.carlosdev.educontrol.ui

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.carlosdev.educontrol.databinding.ActivityRegisterAlumnosBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterAlumnosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterAlumnosBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        binding = ActivityRegisterAlumnosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurarSelectorGrupo()

        binding.btnRegister.setOnClickListener {
            ejecutarRegistro()
        }
    }

    private fun configurarSelectorGrupo() {
        // Lista de grupos del Telebachillerato
        val grupos = arrayOf("1A", "2A", "3A", "4A", "5A", "6A")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, grupos)
        binding.actvGroup.setAdapter(adapter)
    }

    private fun ejecutarRegistro() {
        val curp = binding.etCurp.text.toString().trim().uppercase()
        val nombre = binding.etName.text.toString().trim()
        val apellidos = binding.etLastName.text.toString().trim()

        // Datos recuperados del antiguo módulo
        val municipio = binding.etMunicipio.text.toString().trim()
        val localidad = binding.etLocalidad.text.toString().trim()

        val grupo = binding.actvGroup.text.toString()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        // Validación incluyendo los nuevos campos
        if (curp.length != 18 || nombre.isEmpty() || municipio.isEmpty() || localidad.isEmpty() || grupo.isEmpty() || email.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos correctamente", Toast.LENGTH_SHORT).show()
            return
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: ""

                    // 1. Perfil para la colección 'usuarios' (Control de Login)
                    val perfilUsuario = hashMapOf(
                        "nombre" to nombre,
                        "email" to email,
                        "rol" to "alumno",
                        "activo" to true
                    )

                    // 2. Perfil para la colección 'alumnos' (Gestión del Docente)
                    val perfilAcademico = hashMapOf(
                        "curp" to curp,
                        "nombre" to nombre,
                        "apellidos" to apellidos,
                        "municipio" to municipio,
                        "localidad" to localidad,
                        "grupo" to grupo,
                        "email" to email,
                        "favorito" to false,
                        "activo" to true
                    )

                    val batch = db.batch()
                    val refUsuario = db.collection("usuarios").document(uid)
                    val refAlumno = db.collection("alumnos").document(curp)

                    /*batch.set(refUsuario, perfilUsuario)
                    batch.set(refAlumno, perfilAcademico)*/
                    // Referencia 1: Usuarios (por UID)
                    batch.set(db.collection("usuarios").document(uid), perfilUsuario)

                    // Referencia 2: Alumnos (por CURP)
                    batch.set(db.collection("alumnos").document(curp), perfilAcademico)
                    batch.commit().addOnSuccessListener {
                        auth.currentUser?.sendEmailVerification()
                        Toast.makeText(this, "Registro exitoso. Verifica tu correo.", Toast.LENGTH_LONG).show()
                        auth.signOut()

                        val intent = Intent(this, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(intent)
                        finish()
                    }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Error al sincronizar datos: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }
}