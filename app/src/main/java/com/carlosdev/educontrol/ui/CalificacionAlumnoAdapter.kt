package com.carlosdev.educontrol.ui

import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Calificacion
import com.google.android.material.textfield.TextInputEditText
import kotlin.math.roundToInt

class CalificacionAlumnoAdapter(
    private var listaCalificaciones: List<Calificacion>
) : RecyclerView.Adapter<CalificacionAlumnoAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val txtNombre: TextView = view.findViewById(R.id.txtNombreAlumnoCalificar)
        val etP1: TextInputEditText = view.findViewById(R.id.etParcial1)
        val etP2: TextInputEditText = view.findViewById(R.id.etParcial2)
        val etEF: TextInputEditText = view.findViewById(R.id.etExamenFinal)
        val txtPP: TextView = view.findViewById(R.id.txtPP_Calculado)
        val txtPF: TextView = view.findViewById(R.id.txtPF_Calculado) // Añadimos la referencia al PF

        var watcherP1: TextWatcher? = null
        var watcherP2: TextWatcher? = null
        var watcherEF: TextWatcher? = null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calificacion_alumno, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val calificacion = listaCalificaciones[position]

        // 1. REMOVER TextWatchers
        holder.etP1.removeTextChangedListener(holder.watcherP1)
        holder.etP2.removeTextChangedListener(holder.watcherP2)
        holder.etEF.removeTextChangedListener(holder.watcherEF)

        // 2. ASIGNAR Valores
        holder.txtNombre.text = "${position + 1}. ${calificacion.nombreAlumno}"
        holder.etP1.setText(calificacion.p1)
        holder.etP2.setText(calificacion.p2)
        holder.etEF.setText(calificacion.ef)
        actualizarPromediosVisuales(holder, calificacion) // Actualiza PP y PF

        // 3. CREAR nuevos TextWatchers
        holder.watcherP1 = crearTextWatcher { texto ->
            calificacion.p1 = texto
            actualizarPromediosVisuales(holder, calificacion)
        }
        holder.watcherP2 = crearTextWatcher { texto ->
            calificacion.p2 = texto
            actualizarPromediosVisuales(holder, calificacion)
        }
        holder.watcherEF = crearTextWatcher { texto ->
            calificacion.ef = texto
            actualizarPromediosVisuales(holder, calificacion) // EF también dispara el cálculo ahora
        }

        // 4. AGREGAR TextWatchers
        holder.etP1.addTextChangedListener(holder.watcherP1)
        holder.etP2.addTextChangedListener(holder.watcherP2)
        holder.etEF.addTextChangedListener(holder.watcherEF)
    }

    override fun getItemCount() = listaCalificaciones.size

    // 🔥 EL CEREBRO DE LAS CALIFICACIONES 🔥
    private fun actualizarPromediosVisuales(holder: ViewHolder, calificacion: Calificacion) {
        val p1 = calificacion.p1.toFloatOrNull()
        val p2 = calificacion.p2.toFloatOrNull()
        val ef = calificacion.ef.toFloatOrNull()

        var ppFinal: Float? = null

        // Cálculo del Promedio Parcial (PP)
        if (p1 != null && p2 != null) {
            ppFinal = (p1 + p2) / 2
            holder.txtPP.text = String.format("%.1f", ppFinal)
        } else {
            holder.txtPP.text = "-"
        }

        // Cálculo del Promedio Final (PF)
        if (ppFinal != null && ef != null) {
            val promedioExacto = (ppFinal + ef) / 2

            val pfFinal = if (promedioExacto < 6.0) {
                5 // Regla de Plomo: Reprobado
            } else {
                promedioExacto.roundToInt() // Regla estándar de redondeo
            }

            holder.txtPF.text = pfFinal.toString()

            // Alerta visual: Rojo si reprueba, Verde oscuro si aprueba
            if (pfFinal < 6) {
                holder.txtPF.setTextColor(Color.parseColor("#D32F2F")) // Rojo
            } else {
                holder.txtPF.setTextColor(Color.parseColor("#388E3C")) // Verde
            }
        } else {
            holder.txtPF.text = "-"
            holder.txtPF.setTextColor(Color.GRAY)
        }
    }

    private fun crearTextWatcher(onTextChanged: (String) -> Unit): TextWatcher {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                onTextChanged(s?.toString()?.trim() ?: "")
            }
        }
    }

    fun obtenerCalificaciones(): List<Calificacion> {
        return listaCalificaciones
    }
}