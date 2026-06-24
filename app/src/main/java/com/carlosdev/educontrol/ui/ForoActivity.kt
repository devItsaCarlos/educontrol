package com.carlosdev.educontrol.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.databinding.ActivityForoBinding
import com.carlosdev.educontrol.model.Duda
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import android.app.AlertDialog
import com.google.firebase.auth.FirebaseAuth

class ForoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForoBinding
    private lateinit var db: FirebaseFirestore

    private lateinit var auth: FirebaseAuth

    private lateinit var adapter: DudaAdapter
    private val listaDudas = mutableListOf<Duda>()

    // Por defecto, cuando el maestro entra, quiere ver lo que falta por responder
    private var filtroActual = "PENDIENTE"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inicializar Firestore
        db = FirebaseFirestore.getInstance()

        auth = FirebaseAuth.getInstance()

        // Configuraciones visuales y lógicas
        configurarNavegacion()
        configurarRecyclerView()
        configurarFiltros()

        // --- NUEVA LÓGICA: VERIFICACIÓN DE ROL PARA EL ALUMNO ---
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        val rolUsuario = prefs.getString("rol_usuario", "alumno")

        if (rolUsuario == "alumno") {
            binding.fabNuevaDuda.visibility = android.view.View.VISIBLE
            binding.bottomNavigation.menu.findItem(R.id.nav_asistencias).isVisible = false
            binding.fabNuevaDuda.setOnClickListener {
                startActivity(Intent(this, CrearDudaActivity::class.java))
            }
        } else {
            binding.fabNuevaDuda.visibility = android.view.View.GONE
            binding.bottomNavigation.menu.findItem(R.id.nav_asistencias).isVisible = true
        }

        // Validar el grupo y cargar datos
        val grupoActivo = obtenerGrupoActivo()

        if (grupoActivo.isNotEmpty() && grupoActivo != "Sin grupo") {
            binding.txtTituloForo.text = "Foro: $grupoActivo"
            cargarDudas()
        } else {
            binding.txtTituloForo.text = "Selecciona un grupo"
            Toast.makeText(this, "Por favor, selecciona un grupo en Inicio", Toast.LENGTH_LONG).show()
        }
    }

    // Leemos el grupo activo guardado en las preferencias
    private fun obtenerGrupoActivo(): String {
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        return prefs.getString("grupo_activo", "") ?: ""
    }

    private fun configurarRecyclerView() {
        adapter = DudaAdapter(listaDudas,
            onItemClick = { dudaSeleccionada ->
                // Clic corto: Abrir detalles
                val intent = Intent(this, DetalleDudaActivity::class.java)
                intent.putExtra("DUDA_ID", dudaSeleccionada.id)
                startActivity(intent)
            },
            onItemLongClick = { dudaSeleccionada ->
                // Clic largo: Intentar borrar
                intentarBorrarDuda(dudaSeleccionada)
            }
        )

        binding.recyclerDudas.layoutManager = LinearLayoutManager(this)
        binding.recyclerDudas.adapter = adapter
    }

    private fun configurarFiltros() {
        // Detectamos cuando el usuario toca un Chip diferente (Pendientes, Resueltas, Todas)
        binding.chipGroupFiltros.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener

            filtroActual = when (checkedIds[0]) {
                R.id.chipPendientes -> "PENDIENTE"
                R.id.chipResueltas -> "RESUELTA"
                R.id.chipTodas -> "TODAS"
                else -> "PENDIENTE"
            }

            // Refrescamos la lista con el nuevo filtro
            cargarDudas()
        }
    }

    private fun cargarDudas() {
        val grupoActivo = obtenerGrupoActivo()
        if (grupoActivo.isEmpty() || grupoActivo == "Sin grupo") return

        // 1. Armamos la consulta base (Filtrar por grupo y ordenar por fecha más reciente)
        var query: Query = db.collection("dudas")
            .whereEqualTo("idGrupo", grupoActivo)
            .orderBy("timestamp", Query.Direction.DESCENDING)

        // 2. Si el filtro NO es "TODAS", le agregamos la condición extra de estado
        if (filtroActual != "TODAS") {
            query = query.whereEqualTo("estado", filtroActual)
        }

        // 3. Ejecutamos la consulta en Firestore
        query.get()
            .addOnSuccessListener { resultado ->
                listaDudas.clear()

                for (documento in resultado) {
                    val duda = documento.toObject(Duda::class.java)
                    duda.id = documento.id // Guardamos el ID del documento
                    listaDudas.add(duda)
                }

                // Le avisamos al adaptador que dibuje los nuevos datos
                adapter.notifyDataSetChanged()

                if (listaDudas.isEmpty()) {
                    Toast.makeText(this, "No hay dudas en la pestaña $filtroActual", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { error ->
                Toast.makeText(this, "Error de red: ${error.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun configurarNavegacion() {
        binding.bottomNavigation.menu.findItem(R.id.nav_foro)?.isChecked = true

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                        startActivity(Intent(this, HomeActivity::class.java))
                        true
                }
                R.id.nav_foro -> {
                    true // Ya estamos aquí
                }
                R.id.nav_asistencias -> {
                    startActivity(Intent(this, AsistenciasActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }
    private fun intentarBorrarDuda(duda: Duda) {
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        val rolUsuario = prefs.getString("rol_usuario", "alumno")
        if (rolUsuario == "docente") {
            mostrarDialogoEliminar(duda)
        } else {
            Toast.makeText(this, "Solo el docente puede eliminar publicaciones", Toast.LENGTH_SHORT).show()
        }
    }

    private fun mostrarDialogoEliminar(duda: Duda) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar duda")
            .setMessage("¿Estás seguro de que deseas eliminar la duda '${duda.titulo}'? Esta acción no se puede deshacer.")
            .setPositiveButton("Eliminar") { _, _ ->

                // Borramos el documento de Firestore usando su ID
                db.collection("dudas").document(duda.id).delete()
                    .addOnSuccessListener {
                        Toast.makeText(this, "Duda eliminada correctamente", Toast.LENGTH_SHORT).show()
                        cargarDudas() // Refrescamos la lista automáticamente
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error al eliminar: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}