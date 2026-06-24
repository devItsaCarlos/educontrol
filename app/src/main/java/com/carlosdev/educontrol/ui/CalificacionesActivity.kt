package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.carlosdev.educontrol.databinding.ActivityCalificacionesBinding
import com.carlosdev.educontrol.model.Asignatura
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore
import android.content.Intent
import com.carlosdev.educontrol.utils.ConcentradoExcelManager

class CalificacionesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCalificacionesBinding
    private lateinit var db: FirebaseFirestore // 1. Declaración global
    private var grupoActivo: String = ""
    private lateinit var adapter: AsignaturaAdapter
    private val listaAsignaturas = mutableListOf<Asignatura>()

    private var isLocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCalificacionesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        grupoActivo = obtenerGrupoActivo()

        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        isLocked = prefs.getBoolean("bloqueado_asignaturas_$grupoActivo", false)

        configurarUI()

        binding.btnGuardarAsignatura.setOnClickListener {
            guardarNuevaAsignatura()
        }

        adapter = AsignaturaAdapter(
            listaAsignaturas = listaAsignaturas,
            onEliminarClick = { asignaturaAEliminar ->
                mostrarDialogoEliminar(asignaturaAEliminar)
            },
            onMateriaClick = { asignaturaSeleccionada ->
                // ¡El puente a nuestra nueva pantalla!
                val intent = Intent(this, CapturaCalificacionesActivity::class.java)
                intent.putExtra("ASIGNATURA_ID", asignaturaSeleccionada.id)
                intent.putExtra("ASIGNATURA_NOMBRE", asignaturaSeleccionada.nombre)
                intent.putExtra("GRUPO", grupoActivo)
                startActivity(intent)
            }
        )
        binding.rvAsignaturas.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        binding.rvAsignaturas.adapter = adapter

        aplicarBloqueo(isLocked)
        binding.btnBloquearAsignaturas.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Bloquear Asignaturas")
                .setMessage("¿Estás seguro? Al bloquear, ya no podrás agregar ni eliminar materias. Se habilitará el panel para calificar a los alumnos.")
                .setPositiveButton("Bloquear") { _, _ ->
                    aplicarBloqueo(true)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        binding.btnExportarExcel.setOnClickListener {

            // 1. Validar que las asignaturas estén bloqueadas (y por ende, listas para calificar)
            if (!isLocked) {
                Toast.makeText(
                    this,
                    "⚠ Debes BLOQUEAR las asignaturas antes de exportar el concentrado.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener // Corta la ejecución aquí
            }

            // 2. Validar que el grupo tenga materias registradas
            if (listaAsignaturas.isEmpty()) {
                Toast.makeText(
                    this,
                    "⚠ No hay asignaturas registradas para este grupo.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            // 3. Si pasa las validaciones, pedir confirmación final
            MaterialAlertDialogBuilder(this)
                .setTitle("Exportar Concentrado")
                .setMessage("¿Estás seguro de generar el archivo Excel con las calificaciones del grupo $grupoActivo?")
                .setPositiveButton("Generar Excel") { _, _ ->
                    // Llamamos a nuestra clase constructora de Excels
                    ConcentradoExcelManager.generarConcentradoCalificaciones(this, grupoActivo)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        binding.btnEditarAsignaturas.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Desbloquear Asignaturas")
                .setMessage("¿Estás seguro de abrir la tabla? Podrás agregar y eliminar materias nuevamente.")
                .setPositiveButton("Desbloquear") { _, _ ->
                    aplicarBloqueo(false)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    private fun aplicarBloqueo(bloqueado: Boolean) {
        isLocked = bloqueado
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        prefs.edit().putBoolean("bloqueado_asignaturas_$grupoActivo", bloqueado).apply()

        if (bloqueado) {
            binding.layoutFormularioAsignatura.visibility = View.GONE
            binding.btnBloquearAsignaturas.visibility = View.GONE
            binding.btnEditarAsignaturas.visibility = View.VISIBLE
            adapter.isEditable = false
        } else {
            binding.layoutFormularioAsignatura.visibility = View.VISIBLE
            binding.btnBloquearAsignaturas.visibility = View.VISIBLE
            binding.btnEditarAsignaturas.visibility = View.GONE
            adapter.isEditable = true
        }
        adapter.notifyDataSetChanged()
    }

    private fun obtenerGrupoActivo(): String {
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        return prefs.getString("grupo_activo", "Sin grupo") ?: "Sin grupo"
    }

    private fun configurarUI() {
        if (grupoActivo == "Sin grupo" || grupoActivo.isEmpty()) {
            binding.txtGrupoActivo.text = "Atención: Sin Grupo Seleccionado"
            binding.layoutGestionAsignaturas.visibility = View.GONE
            binding.layoutSinGrupo.visibility = View.VISIBLE
        } else {
            binding.txtGrupoActivo.text = "Grupo activo: $grupoActivo"
            binding.layoutSinGrupo.visibility = View.GONE
            binding.layoutGestionAsignaturas.visibility = View.VISIBLE

            cargarAsignaturasDelGrupo(grupoActivo)
        }
    }

    private fun guardarNuevaAsignatura() {
        val nombre = binding.etNombreAsignatura.text.toString().trim()
        val abreviatura = binding.etAbreviaturaAsignatura.text.toString().trim().uppercase()

        if (nombre.isEmpty() || abreviatura.isEmpty()) {
            Toast.makeText(this, "Por favor llena ambos campos", Toast.LENGTH_SHORT).show()
            return
        }

        val nuevaAsignatura = hashMapOf(
            "nombre" to nombre,
            "abreviatura" to abreviatura,
            "grupo" to grupoActivo,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("asignaturas")
            .add(nuevaAsignatura)
            .addOnSuccessListener { documentReference ->
                Toast.makeText(this, "Asignatura guardada con éxito", Toast.LENGTH_SHORT).show()

                binding.etNombreAsignatura.text?.clear()
                binding.etAbreviaturaAsignatura.text?.clear()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun cargarAsignaturasDelGrupo(grupo: String) {
        db.collection("asignaturas")
            .whereEqualTo("grupo", grupo)
            .orderBy("timestamp")
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Toast.makeText(this, "Error al cargar: ${e.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                // Vaciamos la lista principal directamente, igual que en AlumnosActivity
                listaAsignaturas.clear()

                for (document in snapshots!!) {
                    val asignatura = document.toObject(Asignatura::class.java)
                    asignatura.id = document.id
                    listaAsignaturas.add(asignatura)
                }


                adapter.notifyDataSetChanged()
                binding.rvAsignaturas.scheduleLayoutAnimation() // Opcional, para que se vea bonito
            }
    }

    private fun mostrarDialogoEliminar(asignatura: Asignatura) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Eliminar Asignatura")
            .setMessage("¿Estás seguro de eliminar la asignatura '${asignatura.nombre}' (${asignatura.abreviatura})?")
            .setPositiveButton("Aceptar") { dialog, _ ->
                // Si toca Aceptar, procedemos a borrarla de Firestore
                eliminarAsignatura(asignatura)
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                // Si toca Cancelar, solo cerramos el diálogo y no pasa nada
                dialog.dismiss()
            }
            .show()
    }
    private fun eliminarAsignatura(asignatura: Asignatura) {
        // 1. Primero buscamos todas las calificaciones "hijas" de esta materia
        db.collection("calificaciones")
            .whereEqualTo("asignaturaId", asignatura.id)
            .get()
            .addOnSuccessListener { snapshot ->

                // 2. Preparamos el "paquete" de eliminación (Batch)
                val batch = db.batch()

                // A. Agregamos al paquete la instrucción de borrar la materia principal
                val asignaturaRef = db.collection("asignaturas").document(asignatura.id)
                batch.delete(asignaturaRef)

                // B. Recorremos todas las calificaciones encontradas y las agregamos al paquete de borrado
                for (doc in snapshot) {
                    batch.delete(doc.reference)
                }

                // 3. Ejecutamos la orden de destrucción masiva
                batch.commit()
                    .addOnSuccessListener {
                        Toast.makeText(this, "Asignatura y sus calificaciones eliminadas", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error al eliminar en cascada: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al buscar calificaciones a borrar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}