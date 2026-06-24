package com.carlosdev.educontrol.model

data class Alumno(
    val curp: String = "",
    val nombre: String = "",
    val apellidos: String = "",
    val municipio: String = "",
    val localidad: String = "",
    val grupo: String = "",
    val activo: Boolean = true
) {
    val favorito: Boolean = false
}