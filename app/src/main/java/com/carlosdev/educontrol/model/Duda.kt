package com.carlosdev.educontrol.model

data class Duda(
    var id: String = "",
    val idGrupo: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    val autorUid: String = "",
    val autorNombre: String = "",
    val timestamp: Long = 0L,
    var estado: String = "PENDIENTE",
    val respuesta: String = ""
)