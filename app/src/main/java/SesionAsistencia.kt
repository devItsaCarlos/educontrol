data class SesionAsistencia(
    var id: String = "",
    val fecha: String = "",
    val hora: String = "",
    val timestamp: Long = 0,
    var asistencias: MutableMap<String, Boolean> = mutableMapOf()
)