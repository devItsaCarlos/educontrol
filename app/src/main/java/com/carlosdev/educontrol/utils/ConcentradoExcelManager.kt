package com.carlosdev.educontrol.utils

import android.content.Context
import android.os.Environment
import android.widget.Toast
import com.carlosdev.educontrol.model.Alumno
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import org.apache.poi.ss.usermodel.*
import org.apache.poi.ss.util.CellRangeAddress
import org.apache.poi.xssf.usermodel.XSSFCellStyle
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object ConcentradoExcelManager {

    private const val MAX_ALUMNOS = 35

    data class EstilosExcel(
        val titulo: XSSFCellStyle,
        val header: XSSFCellStyle,
        val subHeader: XSSFCellStyle,
        val dataCentrado: XSSFCellStyle,
        val dataIzquierda: XSSFCellStyle
    )

    // =========================================================================================
    // MODULO 1: CONCENTRADO DE CALIFICACIONES
    // =========================================================================================
    fun generarConcentradoCalificaciones(context: Context, grupoId: String) {
        val db = FirebaseFirestore.getInstance()

        db.collection("asignaturas").whereEqualTo("grupo", grupoId).orderBy("timestamp").get().addOnSuccessListener { asignaturasSnap ->
            val listaAsignaturasIds = asignaturasSnap.documents.map { it.id }
            val listaAsignaturasNombres = asignaturasSnap.documents.map { it.getString("abreviatura") ?: "MATERIA" }

            db.collection("alumnos").whereEqualTo("grupo", grupoId).get().addOnSuccessListener { alumnosSnap ->
                val listaAlumnos = alumnosSnap.documents.mapNotNull { it.toObject(Alumno::class.java) }.sortedBy { it.apellidos }

                db.collection("calificaciones").whereEqualTo("grupo", grupoId).get().addOnSuccessListener { calificacionesSnap ->
                    val mapaCalificaciones = mutableMapOf<String, DocumentSnapshot>()
                    for (doc in calificacionesSnap) {
                        mapaCalificaciones["${doc.getString("alumnoCurp")}_${doc.getString("asignaturaId")}"] = doc
                    }

                    construirArchivoExcelCalificaciones(context, grupoId, listaAsignaturasIds, listaAsignaturasNombres, listaAlumnos, mapaCalificaciones)
                }
            }
        }.addOnFailureListener {
            Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun construirArchivoExcelCalificaciones(
        context: Context, grupo: String, asignaturasIds: List<String>, asignaturasNombres: List<String>,
        alumnos: List<Alumno>, mapaCalificaciones: Map<String, DocumentSnapshot>
    ) {
        try {
            val workbook = XSSFWorkbook()
            val sheet = workbook.createSheet("Calificaciones $grupo")
            configurarHojaImpresion(sheet)
            val estilos = crearEstilos(workbook)

            escribirEncabezadosEscuela(sheet, grupo, "CONCENTRADO DE CALIFICACIONES", estilos.titulo)

            crearCeldaFusionadaConBorde(sheet, 4, 7, 0, 0, "NP", estilos.header)
            crearCeldaFusionadaConBorde(sheet, 4, 5, 1, 3, "NOMBRE DE ALUMNOS", estilos.header)
            crearCeldaFusionadaConBorde(sheet, 6, 7, 1, 1, "A. PATERNO", estilos.subHeader)
            crearCeldaFusionadaConBorde(sheet, 6, 7, 2, 2, "A. MATERNO", estilos.subHeader)
            crearCeldaFusionadaConBorde(sheet, 6, 7, 3, 3, "* NOMBRE", estilos.subHeader)

            var colIndex = 4
            for (materia in asignaturasNombres) {
                crearCeldaFusionadaConBorde(sheet, 4, 4, colIndex, colIndex + 4, materia, estilos.header)
                crearCeldaFusionadaConBorde(sheet, 5, 5, colIndex, colIndex + 4, "CALIFICACIONES", estilos.subHeader)
                crearCeldaFusionadaConBorde(sheet, 6, 6, colIndex, colIndex + 1, "PARCIALES", estilos.subHeader)
                crearCeldaFusionadaConBorde(sheet, 7, 7, colIndex, colIndex, "I", estilos.subHeader)
                crearCeldaFusionadaConBorde(sheet, 7, 7, colIndex + 1, colIndex + 1, "II", estilos.subHeader)
                crearCeldaFusionadaConBorde(sheet, 6, 7, colIndex + 2, colIndex + 2, "PP", estilos.subHeader)
                crearCeldaFusionadaConBorde(sheet, 6, 7, colIndex + 3, colIndex + 3, "EF", estilos.subHeader)
                crearCeldaFusionadaConBorde(sheet, 6, 7, colIndex + 4, colIndex + 4, "PF", estilos.subHeader)
                colIndex += 5
            }

            for (numeroLista in 1..MAX_ALUMNOS) {
                val rowIndex = 7 + numeroLista
                val row = sheet.createRow(rowIndex)
                val alumno = alumnos.getOrNull(numeroLista - 1)

                row.createCell(0).apply { setCellValue(numeroLista.toDouble()); cellStyle = estilos.dataCentrado }

                if (alumno != null) {
                    val apellidos = alumno.apellidos.trim().split("\\s+".toRegex())
                    row.createCell(1).apply { setCellValue(apellidos.getOrNull(0)?.uppercase() ?: ""); cellStyle = estilos.dataIzquierda }
                    row.createCell(2).apply { setCellValue(if (apellidos.size > 1) apellidos.drop(1).joinToString(" ").uppercase() else ""); cellStyle = estilos.dataIzquierda }
                    row.createCell(3).apply { setCellValue(alumno.nombre.uppercase()); cellStyle = estilos.dataIzquierda }

                    var currentCalifCol = 4
                    for (asignaturaId in asignaturasIds) {
                        val docCalif = mapaCalificaciones["${alumno.curp}_${asignaturaId}"]
                        row.createCell(currentCalifCol).apply { docCalif?.getDouble("p1")?.let { setCellValue(it) }; cellStyle = estilos.dataCentrado }
                        row.createCell(currentCalifCol + 1).apply { docCalif?.getDouble("p2")?.let { setCellValue(it) }; cellStyle = estilos.dataCentrado }
                        row.createCell(currentCalifCol + 2).apply { docCalif?.getDouble("pp")?.let { setCellValue(it) }; cellStyle = estilos.dataCentrado }
                        row.createCell(currentCalifCol + 3).apply { docCalif?.getDouble("ef")?.let { setCellValue(it) }; cellStyle = estilos.dataCentrado }
                        row.createCell(currentCalifCol + 4).apply { docCalif?.getLong("pf")?.let { setCellValue(it.toDouble()) }; cellStyle = estilos.dataCentrado }
                        currentCalifCol += 5
                    }
                } else {
                    row.createCell(1).apply { setCellValue(""); cellStyle = estilos.dataIzquierda }
                    row.createCell(2).apply { setCellValue(""); cellStyle = estilos.dataIzquierda }
                    row.createCell(3).apply { setCellValue(""); cellStyle = estilos.dataIzquierda }
                    for (c in 4 until colIndex) row.createCell(c).apply { setCellValue(""); cellStyle = estilos.dataCentrado }
                }
            }

            sheet.setColumnWidth(0, 4 * 256); sheet.setColumnWidth(1, 16 * 256); sheet.setColumnWidth(2, 16 * 256); sheet.setColumnWidth(3, 20 * 256)
            for (i in 4 until colIndex) sheet.setColumnWidth(i, 4 * 256)

            guardarArchivo(context, workbook, "Calificaciones_Oficial_$grupo.xlsx")

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // =========================================================================================
    // MODULO 2: CONCENTRADO DE ASISTENCIAS, *CANCELADO POR DIRECCIÓN GENERAL*
    // =========================================================================================
    fun generarConcentradoAsistencias(context: Context, grupoId: String, esCicloAgostoEnero: Boolean) {
        val db = FirebaseFirestore.getInstance()

        db.collection("asignaturas").whereEqualTo("grupo", grupoId).get().addOnSuccessListener { asigSnap ->
            val totalAsignaturas = asigSnap.size()

            db.collection("alumnos").whereEqualTo("grupo", grupoId).get().addOnSuccessListener { alumSnap ->
                val listaAlumnos = alumSnap.documents.mapNotNull { it.toObject(Alumno::class.java) }.sortedBy { it.apellidos }

                db.collection("calificaciones").whereEqualTo("grupo", grupoId).get().addOnSuccessListener { califSnap ->
                    val conteoCalifPorAlumno = mutableMapOf<String, Int>()
                    for (doc in califSnap) {
                        val curp = doc.getString("alumnoCurp") ?: continue
                        conteoCalifPorAlumno[curp] = (conteoCalifPorAlumno[curp] ?: 0) + 1
                    }

                    db.collection("grupos").document(grupoId).collection("sesiones_asistencia").get().addOnSuccessListener { asistSnap ->
                        construirArchivoExcelAsistencias(context, grupoId, listaAlumnos, asistSnap.documents, conteoCalifPorAlumno, totalAsignaturas, esCicloAgostoEnero)
                    }
                }
            }
        }.addOnFailureListener {
            Toast.makeText(context, "Error: ${it.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun construirArchivoExcelAsistencias(
        context: Context, grupo: String, alumnos: List<Alumno>, asistenciasDocs: List<DocumentSnapshot>,
        conteoCalifPorAlumno: Map<String, Int>, totalAsignaturas: Int, esCicloAgostoEnero: Boolean
    ) {
        try {
            val workbook = XSSFWorkbook()
            val sheet = workbook.createSheet("Asistencias $grupo")
            configurarHojaImpresion(sheet)
            val estilos = crearEstilos(workbook)

            escribirEncabezadosEscuela(sheet, grupo, "CONCENTRADO DE ASISTENCIAS", estilos.titulo)

            crearCeldaFusionadaConBorde(sheet, 4, 7, 0, 0, "NP", estilos.header)
            crearCeldaFusionadaConBorde(sheet, 4, 5, 1, 3, "NOMBRE DE ALUMNOS", estilos.header)
            crearCeldaFusionadaConBorde(sheet, 6, 7, 1, 1, "A. PATERNO", estilos.subHeader)
            crearCeldaFusionadaConBorde(sheet, 6, 7, 2, 2, "A. MATERNO", estilos.subHeader)
            crearCeldaFusionadaConBorde(sheet, 6, 7, 3, 3, "* NOMBRE", estilos.subHeader)

            val fechasPorMesNum = mutableMapOf<String, MutableSet<String>>()
            val asistenciasPorAlumnoYMes = mutableMapOf<String, MutableMap<String, Int>>()
            val faltasPorAlumnoYMes = mutableMapOf<String, MutableMap<String, Int>>()

            for (doc in asistenciasDocs) {
                val fecha = doc.getString("fecha") ?: continue
                val partes = fecha.split("-")

                if (partes.size >= 3) {
                    val mesNum = partes[1]
                    fechasPorMesNum.getOrPut(mesNum) { mutableSetOf() }.add(fecha)

                    val mapaAsistencias = doc.get("asistencias") as? Map<String, Boolean> ?: emptyMap()

                    for ((curp, asistio) in mapaAsistencias) {
                        if (asistio) {
                            val mapAsist = asistenciasPorAlumnoYMes.getOrPut(curp) { mutableMapOf() }
                            mapAsist[mesNum] = (mapAsist[mesNum] ?: 0) + 1
                        } else {
                            val mapFalta = faltasPorAlumnoYMes.getOrPut(curp) { mutableMapOf() }
                            mapFalta[mesNum] = (mapFalta[mesNum] ?: 0) + 1
                        }
                    }
                }
            }

            val nombresMeses = mapOf("01" to "ENE", "02" to "FEB", "03" to "MAR", "04" to "ABR", "05" to "MAY", "06" to "JUN", "07" to "JUL", "08" to "AGO", "09" to "SEP", "10" to "OCT", "11" to "NOV", "12" to "DIC")
            val mesesMostrar = if (esCicloAgostoEnero) {
                listOf("08", "09", "10", "11", "12", "01")
            } else {
                listOf("02", "03", "04", "05", "06", "07")
            }

            var attCol = 4
            val totalColumnasAsistencia = (mesesMostrar.size) * 2 + 3 + 3
            crearCeldaFusionadaConBorde(sheet, 4, 4, attCol, attCol + totalColumnasAsistencia - 1, "ASISTENCIAS Y FALTAS", estilos.header)

            var granTotalSesiones = 0
            for (mesNum in mesesMostrar) {
                val sesiones = fechasPorMesNum[mesNum]?.size ?: 0
                granTotalSesiones += sesiones
                val nombreMes = nombresMeses[mesNum] ?: mesNum
                val tituloMes = if (sesiones > 0) "$nombreMes $sesiones" else nombreMes

                crearCeldaFusionadaConBorde(sheet, 5, 6, attCol, attCol + 1, tituloMes, estilos.subHeader)
                crearCeldaFusionadaConBorde(sheet, 7, 7, attCol, attCol, "A", estilos.subHeader)
                crearCeldaFusionadaConBorde(sheet, 7, 7, attCol + 1, attCol + 1, "F", estilos.subHeader)
                attCol += 2
            }

            crearCeldaFusionadaConBorde(sheet, 5, 6, attCol, attCol + 2, "TOTAL $granTotalSesiones", estilos.subHeader)
            crearCeldaFusionadaConBorde(sheet, 7, 7, attCol, attCol, "A", estilos.subHeader)
            crearCeldaFusionadaConBorde(sheet, 7, 7, attCol + 1, attCol + 1, "F", estilos.subHeader)
            crearCeldaFusionadaConBorde(sheet, 7, 7, attCol + 2, attCol + 2, "%", estilos.subHeader)
            attCol += 3

            crearCeldaFusionadaConBorde(sheet, 5, 7, attCol, attCol + 2, "OBSERVACIONES", estilos.subHeader)

            for (numeroLista in 1..MAX_ALUMNOS) {
                val rowIndex = 7 + numeroLista
                val row = sheet.createRow(rowIndex)
                val alumno = alumnos.getOrNull(numeroLista - 1)

                row.createCell(0).apply { setCellValue(numeroLista.toDouble()); cellStyle = estilos.dataCentrado }

                if (alumno != null) {
                    val apellidos = alumno.apellidos.trim().split("\\s+".toRegex())
                    row.createCell(1).apply { setCellValue(apellidos.getOrNull(0)?.uppercase() ?: ""); cellStyle = estilos.dataIzquierda }
                    row.createCell(2).apply { setCellValue(if (apellidos.size > 1) apellidos.drop(1).joinToString(" ").uppercase() else ""); cellStyle = estilos.dataIzquierda }
                    row.createCell(3).apply { setCellValue(alumno.nombre.uppercase()); cellStyle = estilos.dataIzquierda }

                    var tempAttCol = 4
                    var alumnoTotalAsist = 0
                    var alumnoTotalFaltas = 0

                    for (mesNum in mesesMostrar) {
                        val asis = asistenciasPorAlumnoYMes[alumno.curp]?.get(mesNum) ?: 0
                        val falta = faltasPorAlumnoYMes[alumno.curp]?.get(mesNum) ?: 0
                        alumnoTotalAsist += asis
                        alumnoTotalFaltas += falta
                        row.createCell(tempAttCol).apply { if(asis>0) setCellValue(asis.toDouble()) else setCellValue("-"); cellStyle = estilos.dataCentrado }
                        row.createCell(tempAttCol + 1).apply { if(falta>0) setCellValue(falta.toDouble()) else setCellValue("-"); cellStyle = estilos.dataCentrado }
                        tempAttCol += 2
                    }

                    val porcentaje = if (granTotalSesiones > 0) ((alumnoTotalAsist.toDouble() / granTotalSesiones.toDouble()) * 100).roundToInt() else 0

                    row.createCell(tempAttCol).apply { setCellValue(alumnoTotalAsist.toDouble()); cellStyle = estilos.dataCentrado }
                    row.createCell(tempAttCol + 1).apply { setCellValue(alumnoTotalFaltas.toDouble()); cellStyle = estilos.dataCentrado }
                    row.createCell(tempAttCol + 2).apply { setCellValue("$porcentaje%"); cellStyle = estilos.dataCentrado }
                    tempAttCol += 3

                    val materiasCalificadas = conteoCalifPorAlumno[alumno.curp] ?: 0
                    val materiasFaltantes = totalAsignaturas - materiasCalificadas
                    var observacion = ""

                    if (totalAsignaturas > 0 && materiasFaltantes > totalAsignaturas / 2) {
                        observacion = "BAJA"
                    } else if (granTotalSesiones > 0 && porcentaje < 80) {
                        observacion = "REPITE"
                    }

                    crearCeldaFusionadaConBorde(sheet, rowIndex, rowIndex, tempAttCol, tempAttCol + 2, observacion, estilos.dataCentrado)

                } else {
                    row.createCell(1).apply { setCellValue(""); cellStyle = estilos.dataIzquierda }
                    row.createCell(2).apply { setCellValue(""); cellStyle = estilos.dataIzquierda }
                    row.createCell(3).apply { setCellValue(""); cellStyle = estilos.dataIzquierda }
                    for (c in 4 until attCol + 3) row.createCell(c).apply { setCellValue(""); cellStyle = estilos.dataCentrado }
                }
            }

            sheet.setColumnWidth(0, 4 * 256); sheet.setColumnWidth(1, 16 * 256); sheet.setColumnWidth(2, 16 * 256); sheet.setColumnWidth(3, 20 * 256)
            for (i in 4 until attCol + 3) sheet.setColumnWidth(i, 5 * 256)

            guardarArchivo(context, workbook, "Asistencias_Oficial_$grupo.xlsx")

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // =========================================================================================
    // UTILIDADES INTERNAS REUTILIZABLES
    // =========================================================================================

    private fun configurarHojaImpresion(sheet: Sheet) {
        val printSetup = sheet.printSetup
        printSetup.landscape = true
        sheet.autobreaks = true
        printSetup.fitWidth = 1
        printSetup.fitHeight = 0
    }

    private fun crearEstilos(workbook: XSSFWorkbook): EstilosExcel {
        val styleTitulo = workbook.createCellStyle().apply { setFont(workbook.createFont().apply { bold = true; fontHeightInPoints = 10.toShort() }) } as XSSFCellStyle
        val styleHeader = workbook.createCellStyle().apply {
            setFont(workbook.createFont().apply { bold = true; fontHeightInPoints = 8.toShort() })
            alignment = HorizontalAlignment.CENTER; verticalAlignment = VerticalAlignment.CENTER
            fillForegroundColor = IndexedColors.GREY_25_PERCENT.index; fillPattern = FillPatternType.SOLID_FOREGROUND
            borderTop = BorderStyle.THIN; borderBottom = BorderStyle.THIN; borderLeft = BorderStyle.THIN; borderRight = BorderStyle.THIN; wrapText = true
        } as XSSFCellStyle
        val styleSubHeader = workbook.createCellStyle().apply { cloneStyleFrom(styleHeader); setFont(workbook.createFont().apply { bold = true; fontHeightInPoints = 7.toShort() }) } as XSSFCellStyle
        val styleDataCentrado = workbook.createCellStyle().apply {
            alignment = HorizontalAlignment.CENTER; verticalAlignment = VerticalAlignment.CENTER
            borderTop = BorderStyle.THIN; borderBottom = BorderStyle.THIN; borderLeft = BorderStyle.THIN; borderRight = BorderStyle.THIN
        } as XSSFCellStyle
        val styleDataIzquierda = workbook.createCellStyle().apply { cloneStyleFrom(styleDataCentrado); alignment = HorizontalAlignment.LEFT } as XSSFCellStyle

        return EstilosExcel(styleTitulo, styleHeader, styleSubHeader, styleDataCentrado, styleDataIzquierda)
    }

    private fun escribirEncabezadosEscuela(sheet: Sheet, grupo: String, tituloDocumento: String, styleTitulo: XSSFCellStyle) {
        val gradoNum = grupo.take(1)
        val letraGrupo = grupo.drop(1)
        val semestreStr = when (gradoNum) {
            "1" -> "PRIMERO"; "2" -> "SEGUNDO"; "3" -> "TERCERO"
            "4" -> "CUARTO"; "5" -> "QUINTO"; "6" -> "SEXTO"
            else -> "DESCONOCIDO"
        }
        crearCeldaFusionadaConBorde(sheet, 0, 0, 0, 3, "TELEBACHILLERATO: \"ESPERANZA MALOTA\"", styleTitulo)
        crearCeldaFusionadaConBorde(sheet, 0, 0, 6, 9, "CLAVE: 30ETH0592Y", styleTitulo)
        crearCeldaFusionadaConBorde(sheet, 0, 0, 12, 15, "PERIODO ESCOLAR: 2025-2026", styleTitulo)
        sheet.createRow(1).createCell(0).apply { setCellValue(tituloDocumento); cellStyle = styleTitulo }
        sheet.createRow(2).createCell(0).apply { setCellValue("SEMESTRE: $semestreStr"); cellStyle = styleTitulo }
        sheet.createRow(3).createCell(0).apply { setCellValue("GRUPO: \"$letraGrupo\""); cellStyle = styleTitulo }
    }

    private fun crearCeldaFusionadaConBorde(sheet: Sheet, rowStart: Int, rowEnd: Int, colStart: Int, colEnd: Int, value: String, style: XSSFCellStyle) {
        for (r in rowStart..rowEnd) {
            var row = sheet.getRow(r) ?: sheet.createRow(r)
            for (c in colStart..colEnd) row.createCell(c).cellStyle = style
        }
        sheet.getRow(rowStart).getCell(colStart).setCellValue(value)
        if (rowStart != rowEnd || colStart != colEnd) sheet.addMergedRegion(CellRangeAddress(rowStart, rowEnd, colStart, colEnd))
    }

    private fun guardarArchivo(context: Context, workbook: XSSFWorkbook, nombreArchivo: String) {
        try {
            val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
            val fechaActual = sdf.format(Date())
            val nombreLimpio = nombreArchivo.replace(".xlsx", "")
            val nombreUnico = "${nombreLimpio}_$fechaActual.xlsx"

            val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), nombreUnico)
            val outputStream = FileOutputStream(file)
            workbook.write(outputStream)
            workbook.close()
            outputStream.close()

            Toast.makeText(context, "¡Documento guardado:\n$nombreUnico!", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}