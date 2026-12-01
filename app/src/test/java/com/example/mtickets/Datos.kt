package com.example.mtickets

import com.example.mtickets.data.Estado
import com.example.mtickets.data.TicketVista
import com.example.mtickets.network.CatalogoDto
import com.example.mtickets.network.TicketDto

fun ticketVista(id: Int = 1, estado: Estado = Estado.PENDIENTE) = TicketVista(
    id = id, codigo = "MP-000$id", titulo = "Proyector no enciende", descripcion = "No da imagen",
    categoriaId = 4, categoria = "Proyector y audiovisual", ubicacionId = 1, ubicacion = "Biblioteca",
    detalleUbicacion = "", solicitanteId = 4, solicitante = "Andrea Vidal", cargoSolicitante = "Docente",
    prioridad = null, estado = estado, responsableId = null, responsable = null, materiales = "",
    fechaCreacion = 0L, fechaAsignacion = null, fechaSolucion = null, fechaCierre = null
)

fun ticketDto(id: Long = 1, responsableId: Long? = null) = TicketDto(
    id = id, codigo = "MP-000$id", titulo = "Proyector no enciende", descripcion = "No da imagen",
    categoria = CatalogoDto(4, "Proyector y audiovisual"), ubicacion = CatalogoDto(1, "Biblioteca"),
    detalleUbicacion = null, solicitanteId = 4, solicitante = "Andrea Vidal", cargoSolicitante = null,
    prioridad = null, estado = Estado.PENDIENTE, responsableId = responsableId,
    responsable = null, materiales = null,
    fechaCreacion = "2026-11-30T12:00:00Z", fechaAsignacion = null, fechaSolucion = null, fechaCierre = null
)

fun detalleTicket(id: Int = 1, estado: Estado = Estado.PENDIENTE, evidencias: List<com.example.mtickets.data.EvidenciaVista> = emptyList()) =
    com.example.mtickets.data.DetalleTicket(
        ticket = ticketVista(id, estado),
        comentarios = emptyList(),
        historial = emptyList(),
        evidencias = evidencias
    )
