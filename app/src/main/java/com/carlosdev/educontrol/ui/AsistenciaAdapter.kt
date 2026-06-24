package com.carlosdev.educontrol.ui

import SesionAsistencia
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Alumno
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class AsistenciaAdapter(
    private var alumnos: List<Alumno>,
    private var sesiones: List<SesionAsistencia>,
    private val grupoId: String
) : RecyclerView.Adapter<AsistenciaAdapter.ViewHolder>() {

    // Variable para controlar si la tabla está bloqueada
    var isEditable = true

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val txtNombre: TextView = view.findViewById(R.id.txtNombreAlumno)
        val contenedorCeldas: LinearLayout = view.findViewById(R.id.llCeldas)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_fila_asistencia, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount() = alumnos.size

    fun actualizarDatos(nuevosAlumnos: List<Alumno>, nuevasSesiones: List<SesionAsistencia>) {
        this.alumnos = nuevosAlumnos
        this.sesiones = nuevasSesiones
        notifyDataSetChanged()
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val alumno = alumnos[position]
        holder.txtNombre.text = alumno.nombre

        holder.contenedorCeldas.removeAllViews()
        val inflater = LayoutInflater.from(holder.itemView.context)

        for (sesion in sesiones) {
            // Inflamos nuestra nueva celda con Checkboxes
            val celdaView = inflater.inflate(R.layout.item_celda_checkbox, holder.contenedorCeldas, false)

            val cbAsistencia = celdaView.findViewById<CheckBox>(R.id.cbAsistencia)
            val cbFalta = celdaView.findViewById<CheckBox>(R.id.cbFalta)

            // Configuramos el estado visual basado en si está bloqueado o no
            cbAsistencia.isEnabled = isEditable
            cbFalta.isEnabled = isEditable

            // Leemos el estado actual desde Firestore
            val estadoActual = sesion.asistencias?.get(alumno.curp)

            // Configuramos qué Checkbox está marcado sin disparar el Listener
            cbAsistencia.setOnCheckedChangeListener(null)
            cbFalta.setOnCheckedChangeListener(null)

            when (estadoActual) {
                true -> {
                    cbAsistencia.isChecked = true
                    cbFalta.isChecked = false
                }
                false -> {
                    cbAsistencia.isChecked = false
                    cbFalta.isChecked = true
                }
                null -> {
                    cbAsistencia.isChecked = false
                    cbFalta.isChecked = false
                }
            }

            // Referencia a Firestore para esta celda
            val ref = FirebaseFirestore.getInstance()
                .collection("grupos")
                .document(grupoId)
                .collection("sesiones_asistencia")
                .document(sesion.id)

            // Lógica del Checkbox de Asistencia
            cbAsistencia.setOnCheckedChangeListener { _, isChecked ->
                if (!isEditable) return@setOnCheckedChangeListener // Por si acaso

                if (isChecked) {
                    cbFalta.isChecked = false // Apagamos el otro
                    ref.update("asistencias.${alumno.curp}", true)
                } else if (!cbFalta.isChecked) {
                    ref.update("asistencias.${alumno.curp}", FieldValue.delete())
                }
            }

            // Lógica del Checkbox de Falta
            cbFalta.setOnCheckedChangeListener { _, isChecked ->
                if (!isEditable) return@setOnCheckedChangeListener // Por si acaso

                if (isChecked) {
                    cbAsistencia.isChecked = false // Apagamos el otro
                    ref.update("asistencias.${alumno.curp}", false)
                } else if (!cbAsistencia.isChecked) {
                    ref.update("asistencias.${alumno.curp}", FieldValue.delete())
                }
            }

            holder.contenedorCeldas.addView(celdaView)
        }
    }
}