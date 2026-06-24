package com.carlosdev.educontrol.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.carlosdev.educontrol.databinding.ActivityRecursosBinding
import com.carlosdev.educontrol.model.Recurso
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class RecursosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRecursosBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: RecursoAdapter
    private var listaOriginalRecursos = mutableListOf<Recurso>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecursosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        binding.btnRegresar.setOnClickListener { finish() }

        configurarRecyclerView()
        configurarFiltros()
        cargarRecursos()
    }

    private fun configurarRecyclerView() {
        adapter = RecursoAdapter(emptyList()) { recursoSeleccionado ->
            abrirEnlace(recursoSeleccionado.url)
        }
        binding.recyclerRecursos.layoutManager = LinearLayoutManager(this)
        binding.recyclerRecursos.adapter = adapter
    }

    private fun obtenerGrupoActivo(): String {
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        return prefs.getString("grupo_activo", "1A") ?: "1A"
    }
    private fun cargarRecursos() {
        val miGrupo = obtenerGrupoActivo()

        db.collection("recursos")
            .whereEqualTo("grupo", miGrupo)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { resultado ->
                listaOriginalRecursos.clear()
                for (documento in resultado) {
                    val recurso = documento.toObject(Recurso::class.java).copy(id = documento.id)
                    listaOriginalRecursos.add(recurso)
                }
                adapter.actualizarLista(listaOriginalRecursos)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar los recursos", Toast.LENGTH_SHORT).show()
            }
    }

    private fun configurarFiltros() {
        binding.chipGroupFiltros.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener

            // Usamos el ID del Chip seleccionado para filtrar nuestra lista original
            val listaFiltrada = when (checkedIds.first()) {
                binding.chipPdfs.id -> listaOriginalRecursos.filter { it.tipo.lowercase() == "pdf" }
                binding.chipVideos.id -> listaOriginalRecursos.filter { it.tipo.lowercase() == "video" }
                else -> listaOriginalRecursos // chipTodos
            }

            // Actualizamos el adaptador con la nueva lista filtrada
            adapter.actualizarLista(listaFiltrada)
        }
    }

    private fun abrirEnlace(url: String) {
        if (url.isNotEmpty() && (url.startsWith("http://") || url.startsWith("https://"))) {
            try {
                // Esto le dice a Android: "Abre este enlace con la app que creas más conveniente"
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "No hay una aplicación para abrir este enlace", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(this, "El enlace del recurso no es válido", Toast.LENGTH_SHORT).show()
        }
    }
}