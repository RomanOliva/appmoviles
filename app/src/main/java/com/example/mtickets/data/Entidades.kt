package com.example.mtickets.data

data class Usuario(
    val id: Int = 0,
    val nombre: String,
    val cargo: String,
    val correo: String,
    val password: String,
    val rol: Rol
)

data class Categoria(
    val id: Int = 0,
    val nombre: String
)

data class Ubicacion(
    val id: Int = 0,
    val nombre: String
)

data class TicketVista(
    val id: Int,
    val codigo: String,
    val titulo: String,
    val descripcion: String,
    val categoriaId: Int,
    val categoria: String,
    val ubicacionId: Int,
    val ubicacion: String,
    val detalleUbicacion: String,
    val solicitanteId: Int,
    val solicitante: String,
    val cargoSolicitante: String,
    val prioridad: Prioridad?,
    val estado: Estado,
    val responsableId: Int?,
    val responsable: String?,
    val materiales: String,
    val fechaCreacion: Long,
    val fechaAsignacion: Long?,
    val fechaSolucion: Long?,
    val fechaCierre: Long?
)

data class ComentarioVista(
    val id: Int,
    val autor: String,
    val rol: Rol,
    val texto: String,
    val fecha: Long
)

data class HistorialVista(
    val estado: Estado,
    val usuario: String,
    val fecha: Long
)

data class EvidenciaVista(
    val id: Long,
    val tipo: TipoEvidencia
)

data class DetalleTicket(
    val ticket: TicketVista,
    val comentarios: List<ComentarioVista>,
    val historial: List<HistorialVista>,
    val evidencias: List<EvidenciaVista>
)
