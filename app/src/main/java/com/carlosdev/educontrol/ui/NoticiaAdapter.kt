package com.carlosdev.educontrol.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Noticia
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NoticiaAdapter(
    private var listaNoticias: List<Noticia>
) : RecyclerView.Adapter<NoticiaAdapter.NoticiaViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoticiaViewHolder {
        val vista = LayoutInflater.from(parent.context).inflate(R.layout.item_noticia, parent, false)
        return NoticiaViewHolder(vista)
    }

    override fun onBindViewHolder(holder: NoticiaViewHolder, position: Int) {
        holder.bind(listaNoticias[position])
    }

    override fun getItemCount(): Int = listaNoticias.size

    fun actualizarLista(nuevaLista: List<Noticia>) {
        listaNoticias = nuevaLista
        notifyDataSetChanged()
    }

    class NoticiaViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        private val txtTitulo = vista.findViewById<TextView>(R.id.txtTituloNoticia)
        private val txtFechaAutor = vista.findViewById<TextView>(R.id.txtFechaAutor)
        private val imgFotoAutor = vista.findViewById<ImageView>(R.id.imgFotoAutor)
        private val txtContenido = vista.findViewById<TextView>(R.id.txtContenidoNoticia)

        // 1. Vinculamos el ImageView de tu XML
        private val imgNoticia = vista.findViewById<ImageView>(R.id.imgNoticia)

        fun bind(noticia: Noticia) {
            txtTitulo.text = noticia.titulo
            txtContenido.text = noticia.contenido

            val sdf = SimpleDateFormat("dd 'de' MMMM", Locale.getDefault())
            val fechaStr = if (noticia.timestamp > 0) sdf.format(Date(noticia.timestamp)) else "Reciente"

            txtFechaAutor.text = "${noticia.autor} • $fechaStr"

            //Lógica para descargar y mostrar la imagen con Glide
            if (noticia.urlImagen.isNotEmpty()) {
                imgNoticia.visibility = View.VISIBLE

                Glide.with(itemView.context)
                    .load(noticia.urlImagen)
                    .centerCrop()
                    .into(imgNoticia)
            } else {
                // Si la noticia es puro texto, ocultamos la imagen para no dejar el hueco vacío
                imgNoticia.visibility = View.GONE
            }

            if (noticia.fotoAutor.isNotEmpty()) {
                imgFotoAutor.clearColorFilter()
                Glide.with(itemView.context).load(noticia.fotoAutor).circleCrop().into(imgFotoAutor)
            } else {
                imgFotoAutor.setImageResource(R.drawable.ic_profile)
            }

            // Lógica para expandir el texto
            var isExpanded = false
            itemView.setOnClickListener {
                isExpanded = !isExpanded
                if (isExpanded) {
                    txtContenido.maxLines = Integer.MAX_VALUE
                    txtContenido.ellipsize = null
                } else {
                    txtContenido.maxLines = 3
                    txtContenido.ellipsize = android.text.TextUtils.TruncateAt.END
                }
            }
        }
    }
}