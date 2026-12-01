package com.example.mtickets.data

import com.example.mtickets.network.CatalogoDto
import com.example.mtickets.network.ComentarioDto
import com.example.mtickets.network.EvidenciaDto
import com.example.mtickets.network.HistorialDto
import com.example.mtickets.network.ResponsableDto
import com.example.mtickets.network.TicketDetalleDto
import com.example.mtickets.network.TicketDto
import java.time.Instant

fun isoAMillis(texto: String?): Long? =
    texto?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }

fun TicketDto.aVista() = TicketVista(
    id = id.toInt(),
    codigo = codigo ?: "",
    titulo = titulo,
    descripcion = descripcion,
    categoriaId = categoria.id.toInt(),
    categoria = categoria.nombre,
    ubicacionId = ubicacion.id.toInt(),
    ubicacion = ubicacion.nombre,
    detalleUbicacion = detalleUbicacion ?: "",
    solicitanteId = solicitanteId.toInt(),
    solicitante = solicitante,
    cargoSolicitante = cargoSolicitante ?: "",
    prioridad = prioridad,
    estado = estado,
    responsableId = responsableId?.toInt(),
    responsable = responsable,
    materiales = materiales ?: "",
    fechaCreacion = isoAMillis(fechaCreacion) ?: 0L,
    fechaAsignacion = isoAMillis(fechaAsignacion),
    fechaSolucion = isoAMillis(fechaSolucion),
    fechaCierre = isoAMillis(fechaCierre)
)

fun CatalogoDto.aCategoria() = Categoria(id = id.toInt(), nombre = nombre)

fun CatalogoDto.aUbicacion() = Ubicacion(id = id.toInt(), nombre = nombre)

fun ResponsableDto.aUsuario() = Usuario(
    id = id.toInt(),
    nombre = nombre,
    cargo = cargo ?: "",
    correo = "",
    password = "",
    rol = rol
)

fun ComentarioDto.aVista() = ComentarioVista(
    id = id.toInt(),
    autor = autor,
    rol = rol,
    texto = texto,
    fecha = isoAMillis(fecha) ?: 0L
)

fun HistorialDto.aVista() = HistorialVista(
    estado = estado,
    usuario = usuario,
    fecha = isoAMillis(fecha) ?: 0L
)

fun EvidenciaDto.aVista() = EvidenciaVista(id = id, tipo = tipo)

fun TicketDetalleDto.aDetalle() = DetalleTicket(
    ticket = ticket.aVista(),
    comentarios = comentarios.map { it.aVista() },
    historial = historial.map { it.aVista() },
    evidencias = evidencias.map { it.aVista() }
)
