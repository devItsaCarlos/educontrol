package com.carlosdev.educontrol.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts // NUEVA IMPORTACIÓN NATIVA
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.carlosdev.educontrol.databinding.ActivityPerfilBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.carlosdev.educontrol.R
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONObject
import java.io.IOException

class PerfilActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPerfilBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    // SELECTOR NATIVO DE ANDROID
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            // Recorta la foto en círculo automáticamente
            Glide.with(this).load(uri).circleCrop().into(binding.imgAvatar)

            // Enviamos el archivo a Cloudinary
            subirImagenACloudinary(uri)
        } else {
            Toast.makeText(this, "Selección de imagen cancelada", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPerfilBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        binding.btnRegresar.setOnClickListener { finish() }

        binding.btnCerrarSesion.setOnClickListener {
            val prefs = getSharedPreferences("config", MODE_PRIVATE)
            prefs.edit().clear().apply()
            auth.signOut()
            val intent = android.content.Intent(this, LoginActivity::class.java)
            intent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // ABRIR GALERÍA AL TOCAR LA FOTO
        binding.imgAvatar.setOnClickListener {
            pickImage.launch("image/*")
        }

        cargarDatosUsuario()
    }

    // ENVÍO A CLOUDINARY USANDO OKHTTP
    private fun subirImagenACloudinary(uri: android.net.Uri) {
        val inputStream = contentResolver.openInputStream(uri)
        val bytes = inputStream?.readBytes() ?: return

        Toast.makeText(this, "Subiendo foto a la nube...", Toast.LENGTH_SHORT).show()

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "avatar.jpg", RequestBody.create("image/jpeg".toMediaTypeOrNull(), bytes))
            .addFormDataPart("upload_preset", "educontrol_images")
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/daw02qtms/image/upload")
            .post(requestBody)
            .build()

        val client = OkHttpClient()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(this@PerfilActivity, "Error de red al subir foto", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    val responseBody = response.body?.string()
                    val json = JSONObject(responseBody)
                    val urlSegura = json.getString("secure_url")

                    // 4. GUARDAR EN FIRESTORE
                    db.collection("usuarios").document(auth.currentUser!!.uid)
                        .update("fotoPerfil", urlSegura)
                        .addOnSuccessListener {
                            runOnUiThread {
                                Toast.makeText(this@PerfilActivity, "¡Foto de perfil actualizada!", Toast.LENGTH_SHORT).show()
                            }
                        }
                }
            }
        })
    }

    private fun cargarDatosUsuario() {
        val currentUser = auth.currentUser ?: return
        val userEmail = currentUser.email ?: ""
        binding.txtEmailPerfil.text = userEmail

        // Traemos los datos base (Foto, Nombre, Rol)
        db.collection("usuarios").document(currentUser.uid).get()
            .addOnSuccessListener { documento ->
                if (documento.exists()) {

                    val fotoPerfil = documento.getString("fotoPerfil") ?: ""
                    if (fotoPerfil.isNotEmpty()) {
                        Glide.with(this@PerfilActivity).load(fotoPerfil).circleCrop().into(binding.imgAvatar)
                    }

                    val nombre = documento.getString("nombre") ?: "Usuario"
                    val rol = documento.getString("rol") ?: "alumno"

                    binding.txtNombrePerfil.text = nombre
                    binding.chipRolPerfil.text = rol.replaceFirstChar { it.uppercase() }

                    if (rol == "docente") {
                        // --- VISTA DOCENTE ---
                        binding.chipRolPerfil.setChipBackgroundColorResource(R.color.tebaev_primary)
                        binding.layoutDocente.visibility = View.VISIBLE
                        binding.layoutAlumno.visibility = View.GONE

                        binding.txtTituloAcademico.text = "Datos del Plantel"
                        binding.txtPlantelDocente.text = documento.getString("plantel") ?: "Sin registrar"
                        binding.txtCctDocente.text = documento.getString("cct") ?: "Sin registrar"

                    } else {
                        // --- VISTA ALUMNO ---
                        binding.chipRolPerfil.setChipBackgroundColorResource(com.google.android.material.R.color.material_blue_grey_800)
                        binding.layoutAlumno.visibility = View.VISIBLE
                        binding.layoutDocente.visibility = View.GONE
                        binding.txtTituloAcademico.text = "Datos del Alumno"

                        // Textos de carga mientras Firebase busca el expediente
                        binding.txtGrupoAlumno.text = "Buscando..."
                        binding.txtMatriculaAlumno.text = "Consultando archivo..."

                        // Buscamos el expediente académico usando el correo
                        db.collection("alumnos")
                            .whereEqualTo("email", userEmail)
                            .get()
                            .addOnSuccessListener { resultados ->
                                if (!resultados.isEmpty) {
                                    // Tomamos el primer expediente que coincida
                                    val expediente = resultados.documents[0]

                                    val grupoReal = expediente.getString("grupo") ?: "Sin asignar"
                                    binding.txtGrupoAlumno.text = grupoReal

                                    val curp = expediente.getString("curp") ?: ""
                                    val matricula = expediente.getString("matricula") ?: ""

                                    val identificador = if (matricula.isNotEmpty() && curp.isNotEmpty()) {
                                        "$matricula / $curp"
                                    } else matricula.ifEmpty {
                                        curp.ifEmpty {
                                            "Pendiente de registro"
                                        }
                                    }

                                    binding.txtMatriculaAlumno.text = identificador
                                } else {
                                    binding.txtGrupoAlumno.text = "No enlazado"
                                    binding.txtMatriculaAlumno.text = "Pide a tu docente que registre tu correo"
                                }
                            }
                            .addOnFailureListener {
                                binding.txtMatriculaAlumno.text = "Error al conectar con el expediente"
                            }
                    }
                } else {
                    binding.txtNombrePerfil.text = "Perfil incompleto"
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error de red al cargar tu perfil", Toast.LENGTH_SHORT).show()
            }
    }
}