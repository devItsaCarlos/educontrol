package com.carlosdev.educontrol.ui

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Alumno
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.firebase.auth.FirebaseAuth

class AlumnosActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    private lateinit var auth: FirebaseAuth




    // RecyclerView
    private lateinit var recycler: RecyclerView
    private lateinit var alumnoAdapter: AlumnoAdapter
    private val listaAlumnos = mutableListOf<Alumno>()

    // Estado vacío
    private lateinit var tvEmpty: TextView


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_alumnos)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.alumnosActivity)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        inicializarVistas()
        verificarRolYAcceso()
        configurarRecyclerView()
        /*recycler.layoutAnimation =
            android.view.animation.AnimationUtils.loadLayoutAnimation(this, R.anim.item_anim)*/

    }

    private fun inicializarVistas() {
        auth = FirebaseAuth.getInstance()
        recycler = findViewById(R.id.recyclerAlumnos)
        tvEmpty = findViewById(R.id.tvEmpty)

        val tvGrupoActivo = findViewById<TextView>(R.id.tvGrupoActivo)
        tvGrupoActivo.text = "Grupo activo: ${obtenerGrupoActivo()}"
    }

    private fun configurarRecyclerView() {
        recycler.layoutManager = LinearLayoutManager(this)
        alumnoAdapter = AlumnoAdapter(
            listaAlumnos,
            { alumno -> cambiarEstadoFavorito(alumno) },
            { alumno -> eliminarAlumno(alumno) }
        )

        recycler.adapter = alumnoAdapter
        recycler.alpha = 0f
        recycler.animate()
            .alpha(1f)
            .setDuration(400)
            .start()
    }

    // Obtener grupo activo
    private fun obtenerGrupoActivo(): String {
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        return prefs.getString("grupo_activo", "") ?: ""
    }

    private fun eliminarAlumno(alumno: Alumno) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar alumno")
            .setMessage("¿Estás seguro de eliminar a ${alumno.nombre}?")
            .setPositiveButton("Eliminar") { _, _ ->
                db.collection("alumnos")
                    .document(alumno.curp)
                    .delete()
                    .addOnSuccessListener {
                        com.google.android.material.snackbar.Snackbar
                            .make(recycler, "Alumno eliminado", com.google.android.material.snackbar.Snackbar.LENGTH_SHORT)
                            .show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }


    // Cargamos los alumnos del grupo activo
    private fun cargarAlumnos() {

        val grupoActivo = obtenerGrupoActivo()

        if (grupoActivo.isEmpty()) {
            com.google.android.material.snackbar.Snackbar
                .make(recycler, "No hay grupo activo", com.google.android.material.snackbar.Snackbar.LENGTH_SHORT)
                .show()
            return
        }

        db.collection("alumnos")
            .whereEqualTo("grupo", grupoActivo)
            .addSnapshotListener { resultado, error ->

                if (error != null) {
                    com.google.android.material.snackbar.Snackbar
                        .make(recycler, "Error al cargar alumnos", com.google.android.material.snackbar.Snackbar.LENGTH_SHORT)
                        .show()
                    return@addSnapshotListener
                }

                listaAlumnos.clear()

                resultado?.forEach { documento ->
                    val alumno = documento.toObject(Alumno::class.java)
                    if (alumno.nombre.isNotEmpty()) {
                        listaAlumnos.add(alumno)
                    }
                }
                alumnoAdapter.notifyDataSetChanged()
                recycler.scheduleLayoutAnimation()

                if (listaAlumnos.isEmpty()) {
                    tvEmpty.visibility = View.VISIBLE
                    recycler.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    recycler.visibility = View.VISIBLE
                }
            }
    }
    private fun verificarRolYAcceso() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("usuarios").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val rol = document.getString("rol")
                    if (rol == "docente" || rol == "admin") {
                        cargarAlumnos() // Carga directa si tiene permiso
                    } else {
                        Toast.makeText(this, "Acceso restringido", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            }
    }

    private fun cambiarEstadoFavorito(alumno: Alumno) {
        val nuevoEstado = !alumno.favorito

        db.collection("alumnos").document(alumno.curp)
            .update("favorito", nuevoEstado)
            .addOnSuccessListener {
                val mensaje = if (nuevoEstado) "Añadido a favoritos" else "Quitado de favoritos"
                Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al actualizar favorito", Toast.LENGTH_SHORT).show()
            }
    }

}