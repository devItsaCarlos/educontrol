package com.carlosdev.educontrol.ui

import SesionAsistencia
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.model.Alumno
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.view.View
import android.widget.Button
import com.carlosdev.educontrol.utils.ConcentradoExcelManager
import java.io.File
import java.io.FileOutputStream
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.google.android.material.bottomnavigation.BottomNavigationView



class AsistenciasActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    private val listaAlumnos = mutableListOf<Alumno>()
    private val listaSesiones = mutableListOf<SesionAsistencia>()

    private lateinit var adapter: AsistenciaAdapter

    private var isLocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //enableEdgeToEdge()
        setContentView(R.layout.activity_asistencias)

        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        val grupoActual = obtenerGrupoActivo()
        isLocked = prefs.getBoolean("bloqueado_$grupoActual", false)

        /*ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }*/

        val btnAgregarSesion = findViewById<ImageButton>(R.id.btnAgregarSesion)
        val btnGenerarReporte = findViewById<ImageButton>(R.id.btnGenerarReporte)
        val btnGuardar = findViewById<ImageButton>(R.id.btnGuardarAsistencias)
        val btnEditar = findViewById<ImageButton>(R.id.btnEditarAsistencias)
        val recycler = findViewById<RecyclerView>(R.id.recyclerAlumnosAsistencia)

        val btnExportarExcel = findViewById<Button>(R.id.btnExportarExcelAsistencias)
        btnExportarExcel.setOnClickListener {
            if (!isLocked) {
                Toast.makeText(this, "⚠ Debes BLOQUEAR la tabla para exportar el concentrado oficial.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            val opcionesCiclo = arrayOf("Agosto - Enero (Semestres 1, 3, 5)", "Febrero - Julio (Semestres 2, 4, 6)")

            AlertDialog.Builder(this)
                .setTitle("¿Qué ciclo deseas exportar?")
                .setSingleChoiceItems(opcionesCiclo, -1) { dialog, which ->
                    val esCicloAgostoEnero = (which == 0)
                    // Le pasamos su decisión al motor de Excel
                    ConcentradoExcelManager.generarConcentradoAsistencias(this, obtenerGrupoActivo(), esCicloAgostoEnero)
                    dialog.dismiss()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        adapter = AsistenciaAdapter(
            listaAlumnos,
            listaSesiones,
            obtenerGrupoActivo()
        )

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter
        aplicarBloqueo(isLocked)

        btnGuardar.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Guardar Asistencias")
                .setMessage("¿Estás seguro? Al guardar se bloqueará la edición y creación de sesiones para este grupo.")
                .setPositiveButton("Guardar y Bloquear") { _, _ ->
                    aplicarBloqueo(true)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        btnEditar.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Habilitar Edición")
                .setMessage("¿Estás seguro de abrir la tabla? Al habilitar la edición podrás modificar las asistencias y agregar nuevas columnas.")
                .setPositiveButton("Habilitar") { _, _ ->
                    aplicarBloqueo(false)
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        btnGenerarReporte.setOnClickListener {
            if (!isLocked) {
                // Si NO está bloqueado, no permitimos el reporte
                Toast.makeText(this, "⚠ Debes GUARDAR y BLOQUEAR la tabla antes de generar el reporte PDF.", Toast.LENGTH_LONG).show()
            } else {
                // Si está bloqueado, procedemos con el reporte
                AlertDialog.Builder(this)
                    .setTitle("Exportar reporte")
                    .setMessage("¿Estás seguro de exportar un gráfico de asistencias?")
                    .setPositiveButton("Aceptar") { _, _ ->
                        analizarDatosYGenerarReporte()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }




        btnAgregarSesion.setOnClickListener {
            crearSesion()
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation)

        bottomNav.menu.findItem(R.id.nav_asistencias)?.isChecked = true

        // Manejar los clics del menú
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    finish()
                    true
                }
                R.id.nav_foro -> {
                    startActivity(Intent(this, ForoActivity::class.java))
                    true
                }
                R.id.nav_asistencias -> {
                    true
                }
                else -> false
            }
        }

        mostrarGrupo()
        cargarSesiones()
        cargarAlumnos()
        //generar100AlumnosDePrueba()
        //eliminar100AlumnosDePrueba()
    }

    // Obtener grupo activo
    private fun obtenerGrupoActivo(): String {
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        return prefs.getString("grupo_activo", "") ?: ""
    }

    // Crear nueva sesión
    /*private fun crearSesion() {

        val grupoId = obtenerGrupoActivo()

        if (grupoId.isEmpty()) {
            Toast.makeText(this, "No hay grupo activo", Toast.LENGTH_SHORT).show()
            return
        }

        val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val hora = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

        val data = hashMapOf(
            "fecha" to fecha,
            "hora" to hora,
            "timestamp" to System.currentTimeMillis(),
            "asistencias" to hashMapOf<String, Boolean>()
        )

        db.collection("grupos")
            .document(grupoId)
            .collection("sesiones_asistencia")
            .add(data)
            .addOnSuccessListener {
                Toast.makeText(this, "Sesión creada", Toast.LENGTH_SHORT).show()
                cargarSesiones()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al crear sesión", Toast.LENGTH_SHORT).show()
            }
    }*/
    private fun crearSesion() {

        val grupoId = obtenerGrupoActivo()

        if (grupoId.isEmpty()) {
            Toast.makeText(this, "No hay grupo activo", Toast.LENGTH_SHORT).show()
            return
        }

        // 1. Obtenemos la fecha de hoy solo para que el calendario se abra en el día actual
        val calendario = java.util.Calendar.getInstance()
        val yearActual = calendario.get(java.util.Calendar.YEAR)
        val mesActual = calendario.get(java.util.Calendar.MONTH)
        val diaActual = calendario.get(java.util.Calendar.DAY_OF_MONTH)

        // 2. Creamos y mostramos el selector de fecha
        val datePickerDialog = android.app.DatePickerDialog(
            this,
            { _, yearSeleccionado, monthSeleccionado, daySeleccionado ->

                // 3. Una vez que el usuario elige la fecha y da "Aceptar", la formateamos a "yyyy-MM-dd"
                val fechaElegida = String.format(
                    java.util.Locale.getDefault(),
                    "%04d-%02d-%02d",
                    yearSeleccionado,
                    monthSeleccionado + 1, // En Java/Kotlin los meses empiezan en 0, por eso sumamos 1
                    daySeleccionado
                )

                // La hora la seguimos tomando del sistema, ya que para pasar lista la hora exacta es secundaria
                val hora = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())

                // 4. Preparamos tus datos con la fecha elegida manualmente
                val data = hashMapOf(
                    "fecha" to fechaElegida,
                    "hora" to hora,
                    "timestamp" to System.currentTimeMillis(),
                    "asistencias" to hashMapOf<String, Boolean>()
                )

                // 5. Guardamos en Firestore
                db.collection("grupos")
                    .document(grupoId)
                    .collection("sesiones_asistencia")
                    .add(data)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Sesión creada para el $fechaElegida", Toast.LENGTH_SHORT).show()
                        cargarSesiones()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Error al crear sesión", Toast.LENGTH_SHORT).show()
                    }
            },
            yearActual,
            mesActual,
            diaActual
        )

        datePickerDialog.show()
    }

    // Mostrar grupo en UI
    private fun mostrarGrupo() {
        val grupo = obtenerGrupoActivo()
        val txtGrupo = findViewById<TextView>(R.id.txtGrupoActivo)
        txtGrupo.text = "Grupo: $grupo"
    }

    // Cargar sesiones (COLUMNAS)
    private fun cargarSesiones() {

        val grupoId = obtenerGrupoActivo()
        if (grupoId.isEmpty()) return

        db.collection("grupos")
            .document(grupoId)
            .collection("sesiones_asistencia")
            .orderBy("timestamp")
            .get()
            .addOnSuccessListener { result ->

                val contenedor = findViewById<LinearLayout>(R.id.llColumnas)
                contenedor.removeAllViews()

                listaSesiones.clear()

                // Columna fija de "Alumnos"
                agregarColumnaAlumnos(contenedor)

                for (doc in result) {

                    val sesion = doc.toObject(SesionAsistencia::class.java)
                    sesion.id = doc.id

                    listaSesiones.add(sesion)

                    agregarColumnaUI(contenedor, sesion)
                }

                adapter.notifyDataSetChanged()
            }
    }

    // Crear UI de cada columna
    private fun agregarColumnaUI(
        contenedor: LinearLayout,
        sesion: SesionAsistencia
    ) {

        val view = layoutInflater.inflate(R.layout.item_columna, contenedor, false)

        val txtFecha = view.findViewById<TextView>(R.id.txtFecha)
        val txtHora = view.findViewById<TextView>(R.id.txtHora)
        val btnEliminar = view.findViewById<ImageButton>(R.id.btnEliminarSesion)

        txtFecha.text = sesion.fecha
        txtHora.text = sesion.hora

        // Si la tabla está bloqueada, ocultamos el botón de eliminar sesión
        if (isLocked) {
            btnEliminar.visibility = View.GONE
        } else {
            btnEliminar.visibility = View.VISIBLE
        }

        // ELIMINAR SESIÓN
        btnEliminar.setOnClickListener {

            AlertDialog.Builder(this)
                .setTitle("Eliminar sesión")
                .setMessage("¿Seguro que quieres eliminar esta asistencia?")
                .setPositiveButton("Eliminar") { _, _ ->

                    db.collection("grupos")
                        .document(obtenerGrupoActivo())
                        .collection("sesiones_asistencia")
                        .document(sesion.id)
                        .delete()
                        .addOnSuccessListener {
                            Toast.makeText(this, "Sesión eliminada", Toast.LENGTH_SHORT).show()
                            cargarSesiones()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Error al eliminar", Toast.LENGTH_SHORT).show()
                        }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        contenedor.addView(view)
    }

    // Columna fija "Alumnos"
    private fun agregarColumnaAlumnos(contenedor: LinearLayout) {
        val view = layoutInflater.inflate(R.layout.item_columna_alumno, contenedor, false)
        contenedor.addView(view)
    }

    // Cargar alumnos (FILAS)
    private fun cargarAlumnos() {

        val grupoId = obtenerGrupoActivo()
        if (grupoId.isEmpty()) return

        db.collection("alumnos")
            .whereEqualTo("grupo", grupoId)
            .get()
            .addOnSuccessListener { result ->

                listaAlumnos.clear()

                for (doc in result) {
                    val alumno = doc.toObject(Alumno::class.java)
                    listaAlumnos.add(alumno)
                }

                adapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar alumnos", Toast.LENGTH_SHORT).show()
            }
    }



    // Analizar datos para el PDF y Gráficos
    private fun analizarDatosYGenerarReporte() {
        if (listaSesiones.isEmpty() || listaAlumnos.isEmpty()) {
            Toast.makeText(this, "No hay datos suficientes para generar un reporte.", Toast.LENGTH_SHORT).show()
            return
        }

        val totalSesiones = listaSesiones.size
        val listaResumen = mutableListOf<ResumenAlumno>()

        var alumnosSanos = 0
        var alumnosEnRiesgo = 0

        for (alumno in listaAlumnos) {
            var asistencias = 0

            for (sesion in listaSesiones) {
                // Contamos las asistencias
                if (sesion.asistencias?.get(alumno.curp) == true) {
                    asistencias++
                }
            }

            // Calculamos faltas y porcentaje
            val inasistencias = totalSesiones - asistencias
            val porcentaje = if (totalSesiones > 0) (asistencias.toFloat() / totalSesiones) * 100 else 0f

            // Clasificamos al alumno (Ej. menos del 80% es riesgo)
            if (porcentaje >= 80f) {
                alumnosSanos++
            } else {
                alumnosEnRiesgo++
            }

            // Guardamos nombre y apellidos como pediste
            val nombreCompleto = "${alumno.nombre} ${alumno.apellidos}"
            listaResumen.add(ResumenAlumno(nombreCompleto, asistencias, inasistencias, porcentaje))
        }

        generarPDFCompleto(listaResumen, totalSesiones, alumnosSanos, alumnosEnRiesgo)
    }


    /*private fun generarPDF(estadisticas: Map<String, Int>, totalSesiones: Int) {
        // 1. Iniciar el motor de PDF de Android
        val pdfDocument = PdfDocument()
        val paint = Paint()
        val titlePaint = Paint()

        // Crear una página tamaño A4 estándar (en puntos tipográficos)
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        // 2. Dibujar Encabezado y Textos
        titlePaint.textSize = 24f
        titlePaint.isFakeBoldText = true
        titlePaint.color = Color.BLACK
        // Puedes personalizar este texto con el nombre de tu app
        canvas.drawText("Reporte de Asistencias - EduControl", 40f, 60f, titlePaint)

        paint.textSize = 14f
        canvas.drawText("Total de clases impartidas: $totalSesiones", 40f, 100f, paint)

        // 3. Crear el gráfico en memoria (El "lienzo invisible")
        val barChart = BarChart(this)

        val entries = ArrayList<BarEntry>()
        val labels = ArrayList<String>()
        var index = 0f

        // Transformar nuestro Mapa de datos al formato que requiere la gráfica
        for ((nombre, asistencias) in estadisticas) {
            entries.add(BarEntry(index, asistencias.toFloat()))

            // Extraemos solo el primer nombre para que los textos no se amontonen en el eje X
            val nombreCorto = if (nombre.contains(" ")) nombre.substringBefore(" ") else nombre
            labels.add(nombreCorto)
            index++
        }

        val dataSet = BarDataSet(entries, "Asistencias por Alumno")
        dataSet.color = Color.parseColor("#4CAF50") // Un verde agradable a la vista
        dataSet.valueTextSize = 12f

        val formatoEntero = object : com.github.mikephil.charting.formatter.ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return value.toInt().toString()
            }
        }

        // Aplicarlo a los números sobre las barras
        dataSet.valueFormatter = formatoEntero

        // Aplicarlo al eje Y (el eje izquierdo)
        barChart.axisLeft.valueFormatter = formatoEntero
        barChart.axisLeft.granularity = 1f // Fuerza a que los saltos en la regla sean de 1 en 1

        val barData = BarData(dataSet)
        barChart.data = barData

        // Configuración estética de la gráfica
        barChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        barChart.xAxis.granularity = 1f
        barChart.xAxis.labelRotationAngle = -45f
        barChart.xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
        barChart.axisLeft.axisMinimum = 0f
        barChart.axisLeft.axisMaximum = totalSesiones.toFloat() // El máximo es el total de clases
        barChart.axisRight.isEnabled = false // Ocultamos el eje derecho para mayor limpieza
        barChart.description.isEnabled = false
        val anchoDinamico = maxOf(500, estadisticas.size * 40)
        // 4. Convertir la gráfica a Imagen (Bitmap)
        // Le damos un tamaño de 500x400 pixeles
        /*barChart.measure(
            View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY)
        )
        barChart.layout(0, 0, 500, 400)

        val chartBitmap = Bitmap.createBitmap(500, 400, Bitmap.Config.ARGB_8888)*/
        barChart.measure(
            View.MeasureSpec.makeMeasureSpec(anchoDinamico, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY)
        )
        barChart.layout(0, 0, anchoDinamico, 400)

        val chartBitmap = Bitmap.createBitmap(anchoDinamico, 400, Bitmap.Config.ARGB_8888)
        val chartCanvas = Canvas(chartBitmap)
        barChart.draw(chartCanvas)

        // 5. Pegar la imagen en el PDF
        canvas.drawBitmap(chartBitmap, 40f, 150f, paint)
        pdfDocument.finishPage(page)

        // 6. Guardar el archivo físico en la carpeta de Descargas del teléfono
        try {
            // En Android moderno (API 29+), escribir en la carpeta de Descargas pública está permitido
            val file = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Reporte_Asistencias.pdf"
            )
            pdfDocument.writeTo(FileOutputStream(file))
            Toast.makeText(this, "PDF guardado exitosamente en tus Descargas", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error al guardar el PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }

        // Siempre cerrar el documento para liberar memoria
        pdfDocument.close()
    }
    private fun generar100AlumnosDePrueba() {
        val grupoId = obtenerGrupoActivo() // Toma el grupo que tengas seleccionado, ej: "1A"

        if (grupoId.isEmpty()) {
            Toast.makeText(this, "Selecciona un grupo primero", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Generando 100 alumnos... espera", Toast.LENGTH_LONG).show()

        val batch = db.batch() // Agrupa las 100 peticiones en una sola transacción

        for (i in 1..100) {
            val curpFalsa = "CURPTEST${1000 + i}VER" // Genera CURPs como CURPTEST1001VER
            val docRef = db.collection("alumnos").document(curpFalsa)

            // Usamos tu Data Class directamente
            val alumnoFalso = Alumno(
                curp = curpFalsa,
                nombre = "NombreAlumno $i",
                apellidos = "ApellidoPrueba $i",
                municipio = "Xalapa", // Dato estático de prueba
                localidad = "Centro", // Dato estático de prueba
                grupo = grupoId,
                activo = true
                // Nota: 'favorito' ya se inicializa en false por defecto en tu modelo
            )

            batch.set(docRef, alumnoFalso)
        }

        batch.commit().addOnSuccessListener {
            Toast.makeText(this, "¡100 Alumnos creados con éxito!", Toast.LENGTH_SHORT).show()
            cargarAlumnos() // Refresca tu RecyclerView automáticamente
        }.addOnFailureListener {
            Toast.makeText(this, "Error al generar: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }
    private fun eliminar100AlumnosDePrueba() {
        Toast.makeText(this, "La pereza triunfa... eliminando 100 alumnos", Toast.LENGTH_LONG).show()

        val batch = db.batch()

        for (i in 1..100) {
            val curpFalsa = "CURPTEST${1000 + i}VER" // El mismo ID exacto que usamos para crearlos
            val docRef = db.collection("alumnos").document(curpFalsa)

            batch.delete(docRef) // Le decimos al batch que destruya este documento
        }

        batch.commit().addOnSuccessListener {
            Toast.makeText(this, "¡100 Alumnos eliminados con éxito!", Toast.LENGTH_SHORT).show()
            cargarAlumnos() // Refresca tu RecyclerView para que desaparezcan de la pantalla
        }.addOnFailureListener {
            Toast.makeText(this, "Error al eliminar: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }
}*/

    private fun aplicarBloqueo(bloqueado: Boolean) {
        isLocked = bloqueado
        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        val grupoActual = obtenerGrupoActivo()
        prefs.edit().putBoolean("bloqueado_$grupoActual", bloqueado).apply()

        val btnGuardar = findViewById<ImageButton>(R.id.btnGuardarAsistencias)
        val btnEditar = findViewById<ImageButton>(R.id.btnEditarAsistencias)
        val btnAgregar = findViewById<ImageButton>(R.id.btnAgregarSesion)
        val btnExcel = findViewById<Button>(R.id.btnExportarExcelAsistencias)

        if (bloqueado) {
            btnGuardar.visibility = View.GONE
            btnEditar.visibility = View.VISIBLE
            btnAgregar.visibility = View.GONE
            btnExcel.visibility = View.VISIBLE
            adapter.isEditable = false
            Toast.makeText(this, "Tabla bloqueada para reportes", Toast.LENGTH_SHORT).show()
        } else {
            btnGuardar.visibility = View.VISIBLE
            btnEditar.visibility = View.GONE
            btnAgregar.visibility = View.VISIBLE
            btnExcel.visibility = View.GONE
            adapter.isEditable = true
            Toast.makeText(this, "Edición habilitada", Toast.LENGTH_SHORT).show()
        }

        adapter.notifyDataSetChanged()
        cargarSesiones()
    }

    private fun generarPDFCompleto(
        listaResumen: List<ResumenAlumno>,
        totalSesiones: Int,
        sanos: Int,
        enRiesgo: Int
    ) {
        val pdfDocument = PdfDocument()
        val paint = Paint()
        val titlePaint = Paint()
        val redTextPaint = Paint()

        // Configuramos la fuente roja para los alumnos en riesgo
        redTextPaint.color = Color.RED
        redTextPaint.textSize = 12f
        redTextPaint.isFakeBoldText = true

        // --- PÁGINA 1: RESUMEN Y ALARMAS ---
        val pageInfo1 = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page1 = pdfDocument.startPage(pageInfo1)
        val canvas1 = page1.canvas

        titlePaint.textSize = 24f
        titlePaint.isFakeBoldText = true
        canvas1.drawText("Reporte General de Asistencias", 40f, 60f, titlePaint)

        paint.textSize = 14f
        canvas1.drawText("Total de clases impartidas: $totalSesiones", 40f, 90f, paint)

        // 1. Crear el Gráfico Circular (PieChart)
        val pieChart = PieChart(this)
        val pieEntries = ArrayList<PieEntry>()

        // Dejamos los textos cortos para la leyenda
        if (sanos > 0) pieEntries.add(PieEntry(sanos.toFloat(), "Sanos"))
        if (enRiesgo > 0) pieEntries.add(PieEntry(enRiesgo.toFloat(), "En Riesgo"))

        val pieDataSet = PieDataSet(pieEntries, "")
        pieDataSet.setColors(Color.parseColor("#4CAF50"), Color.parseColor("#F44336")) // Verde y Rojo
        pieDataSet.valueTextSize = 14f
        pieDataSet.valueTextColor = Color.BLACK

        val formatoEntero = object : com.github.mikephil.charting.formatter.ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return value.toInt().toString()
            }
        }
        pieDataSet.valueFormatter = formatoEntero

        pieChart.data = PieData(pieDataSet)
        pieChart.description.isEnabled = false
        pieChart.setUsePercentValues(false)

        // Apaga por completo las letras blancas encimadas dentro del gráfico
        pieChart.setDrawEntryLabels(false)

        // Configuración de la leyenda
        val legend = pieChart.legend
        legend.verticalAlignment = com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.BOTTOM
        legend.horizontalAlignment = com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.CENTER
        legend.orientation = com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL
        legend.setDrawInside(false)
        legend.textSize = 12f

        pieChart.measure(
            View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY)
        )
        pieChart.layout(0, 0, 300, 300)
        val pieBitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        pieChart.draw(Canvas(pieBitmap))

        // Dibujamos el PieChart centrado arriba
        canvas1.drawBitmap(pieBitmap, 147f, 120f, paint)

        // 2. Tabla de Alumnos en Riesgo (Texto Rojo)
        titlePaint.textSize = 18f
        titlePaint.color = Color.RED
        canvas1.drawText("⚠ ALUMNOS EN RIESGO DE REPROBAR POR FALTAS:", 40f, 460f, titlePaint)

        var posY = 490f
        val alumnosPeligro = listaResumen.filter { it.porcentaje < 80f }

        if (alumnosPeligro.isEmpty()) {
            paint.color = Color.parseColor("#4CAF50")
            canvas1.drawText("¡Excelente! Ningún alumno está en riesgo.", 40f, posY, paint)
        } else {
            for (alumno in alumnosPeligro) {
                val textoAlerta = "- ${alumno.nombreCompleto} tuvo $totalSesiones clases, pero solo asistió a ${alumno.asistencias} (${alumno.asistencias}/$totalSesiones)."
                canvas1.drawText(textoAlerta, 40f, posY, redTextPaint)
                posY += 20f // Salto de línea

                // Si la lista es muy larga, evitamos que se salga de la hoja
                if (posY > 800f) {
                    canvas1.drawText("... y otros más (lista truncada).", 40f, posY, redTextPaint)
                    break
                }
            }
        }
        pdfDocument.finishPage(page1)

        // --- PÁGINA 2: GRÁFICA DE BARRAS APILADAS ---
        val pageInfo2 = PdfDocument.PageInfo.Builder(595, 842, 2).create()
        val page2 = pdfDocument.startPage(pageInfo2)
        val canvas2 = page2.canvas

        titlePaint.color = Color.BLACK
        canvas2.drawText("Detalle de Asistencias e Inasistencias por Alumno", 40f, 60f, titlePaint)

        val barChart = BarChart(this)
        val entries = ArrayList<BarEntry>()
        val labels = ArrayList<String>()
        var index = 0f

        for (alumno in listaResumen) {
            // AQUÍ ESTÁ EL TRUCO PARA BARRAS APILADAS: Pasamos un FloatArray
            entries.add(BarEntry(index, floatArrayOf(alumno.asistencias.toFloat(), alumno.inasistencias.toFloat())))

            val nombreCorto = if (alumno.nombreCompleto.contains(" ")) alumno.nombreCompleto.substringBefore(" ") else alumno.nombreCompleto
            labels.add(nombreCorto)
            index++
        }

        val barDataSet = BarDataSet(entries, "")
        // Asignamos colores: Verde para el índice 0 (Asistencias), Rojo para el 1 (Faltas)
        barDataSet.setColors(Color.parseColor("#4CAF50"), Color.parseColor("#F44336"))
        barDataSet.stackLabels = arrayOf("Asistencias", "Faltas")
        barDataSet.valueTextSize = 10f

        // Reutilizamos el formateador de enteros creado arriba para las barras
        barDataSet.valueFormatter = formatoEntero

        barChart.data = BarData(barDataSet)
        barChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        barChart.xAxis.granularity = 1f
        barChart.xAxis.labelRotationAngle = -45f
        barChart.xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
        barChart.axisLeft.granularity = 1f
        barChart.axisRight.isEnabled = false
        barChart.description.isEnabled = false

        // Ajuste dinámico de ancho
        val anchoDinamico = maxOf(500, listaResumen.size * 45)
        barChart.measure(
            View.MeasureSpec.makeMeasureSpec(anchoDinamico, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY)
        )
        barChart.layout(0, 0, anchoDinamico, 400)

        val chartBitmap = Bitmap.createBitmap(anchoDinamico, 400, Bitmap.Config.ARGB_8888)
        barChart.draw(Canvas(chartBitmap))

        // Pegar y escalar en la página 2
        val anchoDisponible = 515f
        val proporcion = anchoDisponible / chartBitmap.width
        val altoEscalado = chartBitmap.height * proporcion
        val srcRect = android.graphics.Rect(0, 0, chartBitmap.width, chartBitmap.height)
        val destRect = android.graphics.RectF(40f, 100f, 40f + anchoDisponible, 100f + altoEscalado)

        canvas2.drawBitmap(chartBitmap, srcRect, destRect, paint)
        pdfDocument.finishPage(page2)

        // --- GUARDAR DOCUMENTO ---
        try {
            val timestamp = System.currentTimeMillis()
            val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Reporte_Integral_Asistencias_$timestamp.pdf")
            pdfDocument.writeTo(FileOutputStream(file))
            Toast.makeText(this, "PDF Integral guardado en Descargas", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error al guardar el PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }

        pdfDocument.close()
    }


}
data class ResumenAlumno(
    val nombreCompleto: String,
    val asistencias: Int,
    val inasistencias: Int,
    val porcentaje: Float
)