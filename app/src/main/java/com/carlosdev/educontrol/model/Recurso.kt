package com.carlosdev.educontrol.model

data class Recurso(
    val id: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    val tipo: String = "",
    val url: String = "",
    val materia: String = "",
    val timestamp: Long = 0L
)