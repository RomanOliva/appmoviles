package com.example.mtickets.network

import com.example.mtickets.data.Estado
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TipoEvidencia

data class LoginRequest(val correo: String, val password: String)

data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val cargo: String?,
    val correo: String?,
    val rol: Rol,
    val activo: Boolean
)

data class LoginResponse(val token: String, val tipo: String?, val usuario: UsuarioDto)

data class ResponsableDto(
    val id: Long,
    val nombre: String,
    val cargo: String?,
    val rol: Rol,
    val activo: Boolean
)

data class CatalogoDto(val id: Long, val nombre: String)

data class TicketDto(
    val id: Long,
    val codigo: String?,
    val titulo: String,
    val descripcion: String,
    val categoria: CatalogoDto,
    val ubicacion: CatalogoDto,
    val detalleUbicacion: String?,
    val solicitanteId: Long,
    val solicitante: String,
    val cargoSolicitante: String?,
    val prioridad: Prioridad?,
    val estado: Estado,
    val responsableId: Long?,
    val responsable: String?,
    val materiales: String?,
    val fechaCreacion: String?,
    val fechaAsignacion: String?,
    val fechaSolucion: String?,
    val fechaCierre: String?
)

data class ErrorApi(val status: Int?, val error: String?)

data class CrearTicketRequest(
    val titulo: String,
    val descripcion: String,
    val categoriaId: Long,
    val ubicacionId: Long,
    val detalleUbicacion: String?
)

data class GestionRequest(
    val categoriaId: Long,
    val prioridad: Prioridad?,
    val responsableId: Long?,
    val estado: Estado
)

data class NombreRequest(val nombre: String)

data class MotivoRequest(val motivo: String)

data class TextoRequest(val texto: String)

data class AccionesRequest(val acciones: String)

data class ComentarioDto(
    val id: Long,
    val autorId: Long,
    val autor: String,
    val rol: Rol,
    val texto: String,
    val fecha: String?
)

data class HistorialDto(val estado: Estado, val usuario: String, val fecha: String?)

data class EvidenciaDto(
    val id: Long,
    val tipo: TipoEvidencia,
    val nombreArchivo: String?,
    val fecha: String?,
    val url: String?
)

data class TicketDetalleDto(
    val ticket: TicketDto,
    val comentarios: List<ComentarioDto>,
    val historial: List<HistorialDto>,
    val evidencias: List<EvidenciaDto>
)
