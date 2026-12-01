package com.example.mtickets.network

import com.example.mtickets.data.Estado
import com.example.mtickets.data.Prioridad
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TipoEvidencia
import com.example.mtickets.data.aDetalle
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContratoJsonTest {

    private val gson = Gson()

    @Test
    fun `la respuesta del login se lee completa`() {
        val json = """
            {"token":"abc","tipo":"Bearer",
             "usuario":{"id":1,"nombre":"Carlos Rojas","cargo":"Encargado de TI",
                        "correo":"ti@mpaz.test","rol":"ADMINISTRADOR","activo":true}}
        """
        val r = gson.fromJson(json, LoginResponse::class.java)

        assertEquals("abc", r.token)
        assertEquals(Rol.ADMINISTRADOR, r.usuario.rol)
        assertEquals("ti@mpaz.test", r.usuario.correo)
    }

    @Test
    fun `la lista de responsables se lee`() {
        val json = """[{"id":2,"nombre":"Luis Pérez","cargo":"Auxiliar","rol":"RESPONSABLE","activo":true}]"""
        val lista = gson.fromJson(json, Array<ResponsableDto>::class.java).toList()

        assertEquals("Luis Pérez", lista.single().nombre)
        assertEquals(Rol.RESPONSABLE, lista.single().rol)
    }

    @Test
    fun `el detalle de un ticket se lee y se convierte a la vista`() {
        val json = """
            {"ticket":{"id":5,"codigo":"MP-0005","titulo":"Proyector no enciende","descripcion":"No da imagen",
              "categoria":{"id":4,"nombre":"Proyector y audiovisual"},
              "ubicacion":{"id":1,"nombre":"Biblioteca"},"detalleUbicacion":null,
              "solicitanteId":4,"solicitante":"Andrea Vidal","cargoSolicitante":"Docente",
              "prioridad":"ALTA","estado":"ASIGNADO","responsableId":2,"responsable":"Luis Pérez",
              "materiales":null,"fechaCreacion":"2026-11-30T12:00:00Z","fechaAsignacion":"2026-11-30T13:00:00Z",
              "fechaSolucion":null,"fechaCierre":null},
             "comentarios":[{"id":1,"autorId":4,"autor":"Andrea Vidal","rol":"SOLICITANTE",
                             "texto":"Urge","fecha":"2026-11-30T12:05:00Z"}],
             "historial":[{"estado":"PENDIENTE","usuario":"Andrea Vidal","fecha":"2026-11-30T12:00:00Z"}],
             "evidencias":[{"id":9,"tipo":"PROBLEMA","nombreArchivo":"foto.jpg",
                            "fecha":"2026-11-30T12:00:00Z","url":"/api/evidencias/9/archivo"}]}
        """
        val dto = gson.fromJson(json, TicketDetalleDto::class.java)

        assertEquals(Estado.ASIGNADO, dto.ticket.estado)
        assertEquals(Prioridad.ALTA, dto.ticket.prioridad)
        assertNull(dto.ticket.detalleUbicacion)
        assertEquals(TipoEvidencia.PROBLEMA, dto.evidencias.single().tipo)

        val vista = dto.aDetalle()
        assertEquals("MP-0005", vista.ticket.codigo)
        assertEquals(Rol.SOLICITANTE, vista.comentarios.single().rol)
        assertEquals(Estado.PENDIENTE, vista.historial.single().estado)
        assertEquals(9L, vista.evidencias.single().id)
    }

    @Test
    fun `el error del backend se lee`() {
        val e = gson.fromJson("""{"status":409,"error":"Ya existe","fecha":"2026-11-30T12:00:00Z"}""", ErrorApi::class.java)

        assertEquals(409, e.status)
        assertEquals("Ya existe", e.error)
    }

    @Test
    fun `las peticiones guardan lo que se les entrega`() {
        assertEquals("a", NombreRequest("a").nombre)
        assertEquals("x", MotivoRequest("x").motivo)
        assertEquals("y", TextoRequest("y").texto)
        assertEquals("z", AccionesRequest("z").acciones)
        assertEquals("c@d.cl", LoginRequest("c@d.cl", "123456").correo)
        val g = GestionRequest(1, Prioridad.MEDIA, 2, Estado.ASIGNADO)
        assertEquals(Prioridad.MEDIA, g.prioridad)
        assertEquals("t", CrearTicketRequest("t", "d", 1, 2, null).titulo)
    }
}
