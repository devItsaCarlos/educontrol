package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.carlosdev.educontrol.databinding.ActivityNoticiasBinding
import com.carlosdev.educontrol.model.Noticia
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class NoticiasActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNoticiasBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var adapter: NoticiaAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNoticiasBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        binding.btnRegresar.setOnClickListener { finish() }

        configurarRecyclerView()
        cargarNoticias()
    }

    private fun configurarRecyclerView() {
        adapter = NoticiaAdapter(emptyList())
        binding.recyclerNoticias.layoutManager = LinearLayoutManager(this)
        binding.recyclerNoticias.adapter = adapter
    }

    private fun cargarNoticias() {
        // Escuchamos la colección "noticias" ordenadas por fecha
        db.collection("noticias")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { resultado ->
                val lista = mutableListOf<Noticia>()
                for (documento in resultado) {
                    val noticia = documento.toObject(Noticia::class.java).copy(id = documento.id)
                    lista.add(noticia)
                }
                adapter.actualizarLista(lista)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar los avisos", Toast.LENGTH_SHORT).show()
            }
    }
}