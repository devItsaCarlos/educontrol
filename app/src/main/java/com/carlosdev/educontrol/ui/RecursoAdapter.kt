package com.carlosdev.educontrol.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Recurso

class RecursoAdapter(
    private var listaRecursos: List<Recurso>,
    private val onItemClick: (Recurso) -> Unit
) : RecyclerView.Adapter<RecursoAdapter.RecursoViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecursoViewHolder {
        val vista = LayoutInflater.from(parent.context).inflate(R.layout.item_recurso, parent, false)
        return RecursoViewHolder(vista)
    }

    override fun onBindViewHolder(holder: RecursoViewHolder, position: Int) {
        holder.bind(listaRecursos[position], onItemClick)
    }

    override fun getItemCount(): Int = listaRecursos.size

    // Esta función permite cambiar los datos rápidamente cuando el usuario presiona los filtros
    fun actualizarLista(nuevaLista: List<Recurso>) {
        listaRecursos = nuevaLista
        notifyDataSetChanged()
    }

    class RecursoViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        private val txtTitulo = vista.findViewById<TextView>(R.id.txtTituloRecurso)
        private val txtDesc = vista.findViewById<TextView>(R.id.txtDescRecurso)
        private val imgTipo = vista.findViewById<ImageView>(R.id.imgTipoRecurso)

        fun bind(recurso: Recurso, onItemClick: (Recurso) -> Unit) {
            txtTitulo.text = recurso.titulo

            // Construimos un subtítulo combinando la materia y la descripción
            if (recurso.materia.isNotEmpty()) {
                txtDesc.text = "${recurso.materia} • ${recurso.descripcion}"
            } else {
                txtDesc.text = recurso.descripcion
            }

            // Cambiamos el ícono dinámicamente según el tipo de archivo
            if (recurso.tipo.lowercase() == "video") {
                imgTipo.setImageResource(android.R.drawable.ic_media_play)
            } else {
                imgTipo.setImageResource(android.R.drawable.ic_menu_agenda) // Genérico para PDF
            }

            // Avisamos a la pantalla cuando el usuario toque esta tarjeta
            itemView.setOnClickListener { onItemClick(recurso) }
        }
    }
}