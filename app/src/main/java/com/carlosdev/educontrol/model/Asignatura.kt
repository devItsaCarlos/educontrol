package com.carlosdev.educontrol.model

data class Asignatura(
    var id: String = "",
    val nombre: String = "",
    val abreviatura: String = "",
    val grupo: String = "",
    val timestamp: Long = System.currentTimeMillis()
)