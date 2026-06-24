package com.carlosdev.educontrol.ui

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Alumno

class AlumnoAdapter(
    private val lista: List<Alumno>,
    private val onFavorito: (Alumno) -> Unit,
    private val onEliminar: (Alumno) -> Unit
) : RecyclerView.Adapter<AlumnoAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {

        val txtNombre: TextView = view.findViewById(R.id.txtNombreAlumno)
        val txtCurp: TextView = view.findViewById(R.id.txtCurpAlumno)
        val txtEstado: TextView = view.findViewById(R.id.txtEstado)
        val btnMenuAlumno: ImageView = view.findViewById(R.id.btnMenuAlumno)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_alumno, parent, false)
        return ViewHolder(view)
    }

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {

        val alumno = lista[position]

        holder.txtNombre.text = alumno.nombre + " " + alumno.apellidos
        holder.txtCurp.text = alumno.curp

        if (alumno.favorito) {
            holder.txtNombre.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_favorite, 0)
        } else {
            holder.txtNombre.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0)
        }

        if (alumno.activo) {
            holder.txtEstado.text = "ACTIVO"
            holder.txtEstado.setBackgroundResource(R.drawable.bg_estado_activo)
        } else {
            holder.txtEstado.text = "INACTIVO"
            holder.txtEstado.setBackgroundResource(R.drawable.bg_estado_inactivo)
        }

        // Menú
        holder.btnMenuAlumno.setOnClickListener { view ->

            val popup = PopupMenu(view.context, view)
            popup.menuInflater.inflate(R.menu.menu_alumno, popup.menu)

            popup.setOnMenuItemClickListener {

                when (it.itemId) {

                    R.id.menu_editar -> {
                        onFavorito(alumno)
                        true
                    }

                    R.id.menu_eliminar -> {
                        onEliminar(alumno)
                        true
                    }

                    else -> false
                }
            }
            // Cambiar el texto del menú según el estado de favorito
            val itemFavorito = popup.menu.findItem(R.id.menu_editar)
            itemFavorito.title = if (alumno.favorito) "Quitar de favoritos" else "Marcar como favorito"
            popup.show()
        }
    }

    override fun getItemCount(): Int = lista.size
}