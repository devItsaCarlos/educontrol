package com.carlosdev.educontrol.model

data class Noticia(
    val id: String = "",
    val titulo: String = "",
    val contenido: String = "",
    val autor: String = "Dirección TEBAEV",
    val fotoAutor: String = "",
    val urlImagen: String = "",
    val timestamp: Long = 0L
)