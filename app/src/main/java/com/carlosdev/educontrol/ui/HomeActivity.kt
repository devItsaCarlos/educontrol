package com.carlosdev.educontrol.ui

import android.content.Intent
import android.os.Bundle
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.carlosdev.educontrol.R
import com.carlosdev.educontrol.databinding.ActivityHomeBinding
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
//FireStore
import com.google.firebase.firestore.FirebaseFirestore
//Screen de alumnos
import com.carlosdev.educontrol.ui.AlumnosActivity
import androidx.core.content.edit
import kotlin.jvm.java
import com.bumptech.glide.Glide

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    /*lateinit var txtGrupo: TextView

    lateinit var txtAlumnos: TextView*/


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("config_app", MODE_PRIVATE)
        val modoOscuroActivo = prefs.getBoolean("modo_oscuro", false)
        AppCompatDelegate.setDefaultNightMode(if (modoOscuroActivo) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        // Binding
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inicializando Firebase
        auth = FirebaseAuth.getInstance()

        //Inicializando Firestore
        db = FirebaseFirestore.getInstance()

        //Inicializando variables de grupo y alumnos para el dashboard

        /*txtAlumnos = findViewById(R.id.txtAlumnos)*/

        val grupoActivo = obtenerGrupoActivo()

        binding.txtGrupo.text = grupoActivo

        cargarCantidadAlumnos(grupoActivo)

        verificarRolUsuario()

        //Botón Alumnos
        binding.cardAlumnos.setOnClickListener {
            startActivity(Intent(this, AlumnosActivity::class.java))
        }
        // Botón Calificaciones
        binding.cardCalificaciones.setOnClickListener {
            startActivity(Intent(this, CalificacionesActivity::class.java))
        }
        // Botón del Perfil (esquina superior izquierda)
        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, PerfilActivity::class.java))
        }

        // Menú desplegable superior derecho
        binding.btnMenu.setOnClickListener { view ->
            val popup = android.widget.PopupMenu(this, view)
            popup.menuInflater.inflate(R.menu.dropdown_menu, popup.menu)

            // LÓGICA DE SEGURIDAD POR ROL
            // Extraemos el rol guardado en las preferencias
            val prefs = getSharedPreferences("config", MODE_PRIVATE)
            val rol = prefs.getString("rol_usuario", "alumno")

            // Si NO es docente, desaparecemos la opción de Datos del Plantel
            if (rol != "docente") {
                popup.menu.findItem(R.id.menu_datos_plantel).isVisible = false
            }


            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_ajustes -> {
                        startActivity(Intent(this, AjustesActivity::class.java))
                        true
                    }
                    R.id.menu_noticias -> {
                        startActivity(Intent(this, NoticiasActivity::class.java))
                        true
                    }
                    R.id.menu_datos_plantel -> {
                        startActivity(Intent(this, DatosPlantelActivity::class.java))
                        true
                    }
                    R.id.menu_archivos -> {
                        startActivity(Intent(this, RecursosActivity::class.java))
                        true
                    }
                    else -> false
                }
            }

            popup.show()
        }

        binding.cardGrupo.setOnClickListener { view ->

            val popup = PopupMenu(this, view)

            popup.menuInflater.inflate(R.menu.menu_grupos, popup.menu)

            popup.setOnMenuItemClickListener { item ->

                val grupo = when (item.itemId) {
                    R.id.grupo_1A -> "1A"
                    R.id.grupo_2A -> "2A"
                    R.id.grupo_3A -> "3A"
                    R.id.grupo_4A -> "4A"
                    R.id.grupo_5A -> "5A"
                    R.id.grupo_6A -> "6A"
                    else -> ""
                }

                if (grupo.isNotEmpty()) {
                    guardarGrupo(grupo)
                    actualizarDashboard()
                }

                true
            }

            popup.show()
        }
        // Menú inferior
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    Toast.makeText(this, "Home seleccionado", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.nav_foro -> {
                    startActivity(Intent(this, ForoActivity::class.java))
                    true
                }
                R.id.nav_asistencias -> {
                    val intent = Intent(this, AsistenciasActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    startActivity(intent)
                    true
                }
                else -> false
            }
        }


    }

    fun guardarGrupo(grupo: String) {
        val prefs = getSharedPreferences("config", MODE_PRIVATE)

        prefs.edit {
            putString("grupo_activo", grupo)
        }

        Toast.makeText(this,"Grupo activo: $grupo",Toast.LENGTH_SHORT).show()
    }
    private fun obtenerGrupoActivo(): String {

        val prefs = getSharedPreferences("config", MODE_PRIVATE)

        return prefs.getString("grupo_activo", "Sin grupo") ?: "Sin grupo"

    }

    private fun cargarCantidadAlumnos(grupo:String){

        db.collection("alumnos")
            .whereEqualTo("grupo", grupo)
            .get()
            .addOnSuccessListener { resultado ->

                val cantidad = resultado.size()

                binding.txtAlumnos.text = "$cantidad alumnos"
            }
    }
    private fun actualizarDashboard(){

        val grupoActivo = obtenerGrupoActivo()

        if (grupoActivo == "Sin grupo") {
            binding.txtGrupo.text = "Selecciona grupo"
            binding.txtAlumnos.text = "0 alumnos"
        } else {
            binding.txtGrupo.text = grupoActivo
            cargarCantidadAlumnos(grupoActivo)
        }

    }

    // Función que verifica el rol del usuario logeado y determina que opciones habilitadas tiene
    private fun verificarRolUsuario() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("usuarios").document(uid).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {

                    // LÓGICA DE FOTO DE PERFIL
                    val fotoPerfil = document.getString("fotoPerfil") ?: ""
                    if (fotoPerfil.isNotEmpty()) {
                        // Si tiene foto, limpiamos cualquier filtro y cargamos la imagen en círculo
                        binding.btnProfile.clearColorFilter()
                        Glide.with(this@HomeActivity)
                            .load(fotoPerfil)
                            .circleCrop()
                            .into(binding.btnProfile)
                    } else {
                        // Si NO tiene foto, le asignamos el color por defecto del sistema al icono vectorizado
                        binding.btnProfile.setImageResource(R.drawable.ic_profile)
                        binding.btnProfile.setColorFilter(
                            androidx.core.content.ContextCompat.getColor(this@HomeActivity, R.color.tebaev_primary)
                        )
                    }



                    val rol = document.getString("rol") ?: "alumno"
                    val grupoDelAlumno = document.getString("grupo") ?: "1A" // Leemos su grupo

                    // Guardamos el rol
                    val prefs = getSharedPreferences("config", MODE_PRIVATE).edit()
                    prefs.putString("rol_usuario", rol)

                    // SI ES ALUMNO, le auto-asignamos su grupo activo para que no tenga que elegirlo
                    if (rol == "alumno") {
                        prefs.putString("grupo_activo", grupoDelAlumno)
                    }
                    prefs.apply()

                    when (rol) {
                        "alumno" -> mostrarVistaAlumno(grupoDelAlumno)
                        "docente" -> mostrarVistaDocente()
                        "admin" -> mostrarVistaAdmin()
                        else -> mostrarVistaAlumno(grupoDelAlumno)
                    }
                } else {
                    crearUsuarioPorDefecto(uid)
                }
            }
    }
    // Funciones de la condición de rol

    // BLOQUEO TOTAL PARA EL ALUMNO
    private fun mostrarVistaAlumno(grupo: String) {
        // 1. Apagamos las tarjetas de gestión
        binding.cardAlumnos.visibility = android.view.View.GONE
        binding.cardGrupo.visibility = android.view.View.GONE
        binding.cardCalificaciones.visibility = android.view.View.GONE

        // 2. Apagamos el ícono de "Asistencias" en la barra inferior
        val menu = binding.bottomNavigation.menu
        val itemAsistencias = menu.findItem(R.id.nav_asistencias)
        if (itemAsistencias != null) {
            itemAsistencias.isVisible = false
        }

        // 3. Configuramos la cabecera
        binding.cardDashboard.visibility = android.view.View.VISIBLE
        binding.txtGrupo.text = grupo
        binding.txtAlumnos.text = "Módulo de Estudiante"

        // 4. Encendemos su tarjeta exclusiva de promedios
        binding.cardPromedios.visibility = android.view.View.VISIBLE
        cargarPromediosAlumno()
    }

    // LÓGICA PARA DESCARGAR EL PROMEDIO (pf)
    private fun cargarPromediosAlumno() {
        // Tomamos el correo con el que el alumno inició sesión
        val userEmail = auth.currentUser?.email ?: return

        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        val grupoAlumno = prefs.getString("grupo_activo", "") ?: ""

        binding.layoutPromediosContainer.removeAllViews()

        if (grupoAlumno.isEmpty()) {
            agregarFilaPromedio("Error", "Alumno sin grupo asignado")
            return
        }

        // Buscamos la CURP del alumno en su expediente usando su correo
        db.collection("alumnos")
            .whereEqualTo("email", userEmail)
            .get()
            .addOnSuccessListener { alumnosSnap ->
                if (alumnosSnap.isEmpty) {
                    agregarFilaPromedio("Error", "Expediente no encontrado")
                    return@addOnSuccessListener
                }

                // Extraemos la CURP real del alumno
                val curpAlumno = alumnosSnap.documents[0].getString("curp") ?: ""

                // Buscamos TODAS las materias de su grupo
                db.collection("asignaturas")
                    .whereEqualTo("grupo", grupoAlumno)
                    .get()
                    .addOnSuccessListener { asignaturasSnap ->
                        if (asignaturasSnap.isEmpty) {
                            agregarFilaPromedio("Sin asignaturas", "Pendiente...")
                            return@addOnSuccessListener
                        }

                        // Buscamos las calificaciones cruzando con el campo 'alumnoCurp'
                        db.collection("calificaciones")
                            .whereEqualTo("alumnoCurp", curpAlumno)
                            .get()
                            .addOnSuccessListener { calificacionesSnap ->

                                // Emparejamos la materia con su calificación
                                for (materiaDoc in asignaturasSnap) {
                                    val idMateria = materiaDoc.id
                                    val nombreMateria = materiaDoc.getString("nombre") ?: "Desconocida"

                                    val califDelAlumno = calificacionesSnap.documents.find {
                                        it.getString("asignaturaId") == idMateria
                                    }

                                    if (califDelAlumno != null) {
                                        // Usamos getDouble() porque en Firestore son números
                                        val p1 = califDelAlumno.getDouble("p1")
                                        val p2 = califDelAlumno.getDouble("p2")
                                        val ef = califDelAlumno.getDouble("ef")

                                        // Si existen los 3 campos numéricos, hacemos el cálculo matemático
                                        if (p1 != null && p2 != null && ef != null) {
                                            val promedioParcial = (p1 + p2) / 2.0
                                            var promedioFinal = (promedioParcial + ef) / 2.0

                                            // Regla de reprobación oficial
                                            if (promedioFinal < 6.0) {
                                                promedioFinal = 5.0
                                            }

                                            // Redondeamos a 1 decimal
                                            val pfRedondeado = Math.round(promedioFinal * 10.0) / 10.0

                                            agregarFilaPromedio(nombreMateria, "$pfRedondeado")
                                        } else {
                                            // Documento existe, pero le falta capturar algún parcial o EF
                                            agregarFilaPromedio(nombreMateria, "Pendiente...")
                                        }
                                    } else {
                                        // El maestro aún no lo califica en esta materia
                                        agregarFilaPromedio(nombreMateria, "Pendiente...")
                                    }
                                }
                            }
                            .addOnFailureListener {
                                agregarFilaPromedio("Error", "No se cargaron calificaciones")
                            }
                    }
                    .addOnFailureListener {
                        agregarFilaPromedio("Error", "No se cargaron las materias")
                    }
            }
            .addOnFailureListener {
                agregarFilaPromedio("Error", "Fallo al verificar identidad")
            }
    }

    //DIBUJADO DINÁMICO DE LA INTERFAZ
    private fun agregarFilaPromedio(materia: String, promedio: String) {
        // Creamos una fila horizontal (Layout)
        val fila = android.widget.LinearLayout(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            )
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 12)
        }

        // Texto alineado a la izquierda (Nombre de la materia)
        val txtMateria = TextView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = materia
            textSize = 16f
            setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.black))
        }

        // Texto alineado a la derecha (Promedio final)
        val txtPromedio = TextView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT)
            text = promedio
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            if (promedio.lowercase() == "pendiente...") {
                setTextColor(android.graphics.Color.GRAY)
            } else {
                setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.tebaev_primary))
            }
        }

        // Inyectamos los textos en la fila, y la fila en la Tarjeta
        fila.addView(txtMateria)
        fila.addView(txtPromedio)
        binding.layoutPromediosContainer.addView(fila)
    }
    private fun mostrarVistaDocente() {

        binding.cardAlumnos.visibility = android.view.View.VISIBLE
        binding.cardGrupo.visibility = android.view.View.VISIBLE
        binding.cardDashboard.visibility = android.view.View.VISIBLE
        binding.bottomNavigation.menu.findItem(R.id.nav_asistencias).isVisible = true

    }
    private fun mostrarVistaAdmin() {

        binding.cardAlumnos.visibility = android.view.View.VISIBLE
        binding.cardGrupo.visibility = android.view.View.VISIBLE

        Toast.makeText(this, "Modo administrador", Toast.LENGTH_SHORT).show()

    }
// Esta función crea usuarios que no estén en el documento usuarios
private fun crearUsuarioPorDefecto(uid: String) {
    val grupoAsignado = "1A" // Grupo por defecto para nuevas cuentas

    getSharedPreferences("config", MODE_PRIVATE).edit()
        .putString("rol_usuario", "alumno")
        .putString("grupo_activo", grupoAsignado)
        .apply()

    val usuario = hashMapOf(
        "nombre" to "Usuario Nuevo",
        "email" to auth.currentUser?.email,
        "rol" to "alumno",
        "grupo" to grupoAsignado
    )

    db.collection("usuarios")
        .document(uid)
        .set(usuario)
        .addOnSuccessListener {
            mostrarVistaAlumno(grupoAsignado)
        }
}

    private fun cerrarSesion() {
        auth.signOut() // Cierra sesión en Firebase
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNavigation.menu.findItem(R.id.nav_home)?.isChecked = true
    }
}