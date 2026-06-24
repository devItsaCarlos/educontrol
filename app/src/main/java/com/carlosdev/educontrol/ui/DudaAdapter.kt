package com.carlosdev.educontrol.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Duda
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DudaAdapter(
    private val listaDudas: List<Duda>,
    private val onItemClick: (Duda) -> Unit,
    private val onItemLongClick: (Duda) -> Unit
) : RecyclerView.Adapter<DudaAdapter.DudaViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DudaViewHolder {
        val vista = LayoutInflater.from(parent.context).inflate(R.layout.item_duda, parent, false)
        return DudaViewHolder(vista)
    }

    override fun onBindViewHolder(holder: DudaViewHolder, position: Int) {
        // Le pasamos ambos listeners a la vista
        holder.bind(listaDudas[position], onItemClick, onItemLongClick)
    }

    override fun getItemCount(): Int = listaDudas.size

    class DudaViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        private val txtTitulo = vista.findViewById<TextView>(R.id.txtTituloDuda)
        private val txtInfoAutor = vista.findViewById<TextView>(R.id.txtInfoAutor)
        private val imgEstado = vista.findViewById<ImageView>(R.id.imgEstadoDuda)

        fun bind(duda: Duda, onItemClick: (Duda) -> Unit, onItemLongClick: (Duda) -> Unit) {
            txtTitulo.text = duda.titulo

            val sdf = SimpleDateFormat("dd 'de' MMM, hh:mm a", Locale.getDefault())
            val fechaFormateada = sdf.format(Date(duda.timestamp))

            txtInfoAutor.text = "${duda.autorNombre} • $fechaFormateada"

            if (duda.estado == "PENDIENTE") {
                imgEstado.setImageResource(android.R.drawable.ic_popup_sync)
                imgEstado.setColorFilter(ContextCompat.getColor(itemView.context, android.R.color.holo_red_dark))
            } else {
                imgEstado.setImageResource(android.R.drawable.checkbox_on_background)
                imgEstado.setColorFilter(ContextCompat.getColor(itemView.context, android.R.color.holo_green_dark))
            }

            // Clic normal para abrir los detalles
            itemView.setOnClickListener { onItemClick(duda) }

            // Clic largo para eliminar
            itemView.setOnLongClickListener {
                onItemLongClick(duda)
                true // El 'true' le dice a Android que ya consumimos este evento de clic largo
            }
        }
    }
}