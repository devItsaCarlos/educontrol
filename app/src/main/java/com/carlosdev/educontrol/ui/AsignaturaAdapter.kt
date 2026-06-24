package com.carlosdev.educontrol.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Asignatura

class AsignaturaAdapter(
    private var listaAsignaturas: List<Asignatura>,
    private val onEliminarClick: (Asignatura) -> Unit,
    private val onMateriaClick: (Asignatura) -> Unit // 🔥 Aquí está el parámetro que faltaba
) : RecyclerView.Adapter<AsignaturaAdapter.AsignaturaViewHolder>() {

    // Variable para controlar si se pueden borrar materias
    var isEditable = true

    class AsignaturaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtAbreviatura: TextView = itemView.findViewById(R.id.txtAbreviaturaItem)
        val txtNombre: TextView = itemView.findViewById(R.id.txtNombreItem)
        val btnEliminar: ImageButton = itemView.findViewById(R.id.btnEliminarItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AsignaturaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_asignatura, parent, false)
        return AsignaturaViewHolder(view)
    }

    override fun onBindViewHolder(holder: AsignaturaViewHolder, position: Int) {
        val asignatura = listaAsignaturas[position]

        holder.txtAbreviatura.text = asignatura.abreviatura
        holder.txtNombre.text = asignatura.nombre

        // Controlamos la visibilidad del botón de eliminar
        if (isEditable) {
            holder.btnEliminar.visibility = View.VISIBLE
        } else {
            holder.btnEliminar.visibility = View.GONE
        }

        holder.btnEliminar.setOnClickListener {
            onEliminarClick(asignatura)
        }

        // Convertimos toda la tarjeta en un botón que nos lleva a calificar
        holder.itemView.setOnClickListener {
            if (!isEditable) {
                // Solo viaja a la otra pantalla si ya se bloqueó la edición
                onMateriaClick(asignatura)
            } else {
                Toast.makeText(holder.itemView.context, "Bloquea las materias para calificar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun getItemCount(): Int {
        return listaAsignaturas.size
    }
}