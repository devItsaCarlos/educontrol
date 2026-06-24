package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Calificacion
import com.google.firebase.firestore.FirebaseFirestore

class CapturaCalificacionesActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private lateinit var adapter: CalificacionAlumnoAdapter
    private val listaDatos = mutableListOf<Calificacion>()

    private var asignaturaId = ""
    private var asignaturaNombre = ""
    private var grupoActivo = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_captura_calificaciones)

        // 1. Recibimos los datos de la materia y grupo que el usuario tocó
        asignaturaId = intent.getStringExtra("ASIGNATURA_ID") ?: ""
        asignaturaNombre = intent.getStringExtra("ASIGNATURA_NOMBRE") ?: ""
        grupoActivo = intent.getStringExtra("GRUPO") ?: ""

        // Configuramos los textos de arriba
        findViewById<TextView>(R.id.txtAsignaturaTitulo).text = asignaturaNombre
        findViewById<TextView>(R.id.txtGrupoSubtitulo).text = "Grupo: $grupoActivo"

        // 2. Preparamos el RecyclerView
        val recycler = findViewById<RecyclerView>(R.id.rvAlumnosCalificar)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = CalificacionAlumnoAdapter(listaDatos)
        recycler.adapter = adapter

        // 3. Cargamos los datos de Firebase
        cargarAlumnosYNotas()

        // 4. Botón de guardar notas (Usando Batch para guardar todos de golpe)
        findViewById<ImageButton>(R.id.btnGuardarNotas).setOnClickListener {
            guardarCalificacionesEnFirebase()
        }
    }

    private fun cargarAlumnosYNotas() {
        // A. Primero buscamos a todos los alumnos de este grupo
        db.collection("alumnos")
            .whereEqualTo("grupo", grupoActivo)
            .get()
            .addOnSuccessListener { alumnosSnap ->
                listaDatos.clear()

                for (doc in alumnosSnap) {
                    val curp = doc.getString("curp") ?: ""
                    val nombre = doc.getString("nombre") ?: ""
                    val apellidos = doc.getString("apellidos") ?: ""
                    // Creamos el molde vacío para cada alumno
                    listaDatos.add(Calificacion(curp, "$nombre $apellidos", "", "", ""))
                }

                // B. Ahora buscamos si ya había notas guardadas para esta materia
                db.collection("calificaciones")
                    .whereEqualTo("asignaturaId", asignaturaId)
                    .whereEqualTo("grupo", grupoActivo)
                    .get()
                    .addOnSuccessListener { califSnap ->

                        for (doc in califSnap) {
                            val curp = doc.getString("alumnoCurp") ?: ""

                            // Buscamos a este alumno en nuestra lista para rellenar sus datos
                            val alumnoMatch = listaDatos.find { it.alumnoCurp == curp }
                            if (alumnoMatch != null) {
                                // Firestore guarda números, los convertimos a String para el EditText
                                val p1 = doc.getDouble("p1")?.toString()?.removeSuffix(".0") ?: ""
                                val p2 = doc.getDouble("p2")?.toString()?.removeSuffix(".0") ?: ""
                                val ef = doc.getDouble("ef")?.toString()?.removeSuffix(".0") ?: ""

                                alumnoMatch.p1 = p1
                                alumnoMatch.p2 = p2
                                alumnoMatch.ef = ef
                            }
                        }

                        // Refrescamos la pantalla con los datos combinados
                        adapter.notifyDataSetChanged()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar alumnos", Toast.LENGTH_SHORT).show()
            }
    }

    private fun guardarCalificacionesEnFirebase() {
        val listaFinal = adapter.obtenerCalificaciones()
        val batch = db.batch() // Usamos Batch para enviar todas juntas

        for (calif in listaFinal) {
            // Generamos nuestro ID compuesto
            val idCompuesto = "${calif.alumnoCurp}_${asignaturaId}"
            val docRef = db.collection("calificaciones").document(idCompuesto)

            // Convertimos los textos a números. Si están vacíos, mandamos 'null' a Firestore
            val p1Float = calif.p1.toFloatOrNull()
            val p2Float = calif.p2.toFloatOrNull()
            val efFloat = calif.ef.toFloatOrNull()

            var ppFloat: Float? = null
            if (p1Float != null && p2Float != null) {
                ppFloat = (p1Float + p2Float) / 2
            }

            var pfInt: Int? = null
            if (ppFloat != null && efFloat != null) {
                val promedioExacto = (ppFloat + efFloat) / 2
                pfInt = if (promedioExacto < 6.0) 5 else Math.round(promedioExacto)
            }

            val data = hashMapOf(
                "alumnoCurp" to calif.alumnoCurp,
                "nombreAlumno" to calif.nombreAlumno,
                "asignaturaId" to asignaturaId,
                "grupo" to grupoActivo,
                "p1" to p1Float,
                "p2" to p2Float,
                "pp" to ppFloat,
                "ef" to efFloat,
                "pf" to pfInt,
                "timestamp" to System.currentTimeMillis()
            )

            batch.set(docRef, data) // Agregamos la instrucción a nuestro paquete (batch)
        }

        // Ejecutamos todas las escrituras a la vez
        batch.commit()
            .addOnSuccessListener {
                Toast.makeText(this, "Calificaciones guardadas con éxito", Toast.LENGTH_LONG).show()
                finish() // Cerramos la pantalla y volvemos atrás
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}