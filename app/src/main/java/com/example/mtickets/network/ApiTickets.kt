package com.example.mtickets.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface ApiTickets {

    @GET("api/tickets")
    suspend fun listar(
        @Query("estado") estado: String?,
        @Query("prioridad") prioridad: String?,
        @Query("categoriaId") categoriaId: Long?,
        @Query("ubicacionId") ubicacionId: Long?,
        @Query("periodo") periodo: String?,
        @Query("q") q: String?
    ): List<TicketDto>

    @GET("api/tickets/{id}")
    suspend fun detalle(@Path("id") id: Long): TicketDetalleDto

    @POST("api/tickets")
    suspend fun crear(@Body body: CrearTicketRequest): TicketDto

    @PUT("api/tickets/{id}/gestion")
    suspend fun gestionar(@Path("id") id: Long, @Body body: GestionRequest): TicketDto

    @POST("api/tickets/{id}/iniciar")
    suspend fun iniciar(@Path("id") id: Long): TicketDto

    @POST("api/tickets/{id}/materiales")
    suspend fun materiales(@Path("id") id: Long, @Body body: TextoRequest): TicketDto

    @POST("api/tickets/{id}/solucion")
    suspend fun solucion(@Path("id") id: Long, @Body body: AccionesRequest): TicketDto

    @POST("api/tickets/{id}/devolver")
    suspend fun devolver(@Path("id") id: Long, @Body body: MotivoRequest): TicketDto

    @POST("api/tickets/{id}/cancelar")
    suspend fun cancelar(@Path("id") id: Long, @Body body: MotivoRequest): TicketDto

    @POST("api/tickets/{id}/confirmar")
    suspend fun confirmar(@Path("id") id: Long): TicketDto

    @POST("api/tickets/{id}/rechazar")
    suspend fun rechazar(@Path("id") id: Long, @Body body: MotivoRequest): TicketDto

    @POST("api/tickets/{id}/comentarios")
    suspend fun comentar(@Path("id") id: Long, @Body body: TextoRequest): ComentarioDto

    @Multipart
    @POST("api/tickets/{id}/evidencias")
    suspend fun subirEvidencia(
        @Path("id") id: Long,
        @Part("tipo") tipo: RequestBody,
        @Part archivo: MultipartBody.Part
    ): EvidenciaDto

    @Streaming
    @GET("api/evidencias/{id}/archivo")
    suspend fun archivo(@Path("id") id: Long): ResponseBody

    @GET("api/catalogos/categorias")
    suspend fun categorias(): List<CatalogoDto>

    @GET("api/catalogos/ubicaciones")
    suspend fun ubicaciones(): List<CatalogoDto>

    @POST("api/catalogos/categorias")
    suspend fun crearCategoria(@Body body: NombreRequest): CatalogoDto

    @PUT("api/catalogos/categorias/{id}")
    suspend fun actualizarCategoria(@Path("id") id: Long, @Body body: NombreRequest): CatalogoDto

    @DELETE("api/catalogos/categorias/{id}")
    suspend fun eliminarCategoria(@Path("id") id: Long)

    @POST("api/catalogos/ubicaciones")
    suspend fun crearUbicacion(@Body body: NombreRequest): CatalogoDto

    @PUT("api/catalogos/ubicaciones/{id}")
    suspend fun actualizarUbicacion(@Path("id") id: Long, @Body body: NombreRequest): CatalogoDto

    @DELETE("api/catalogos/ubicaciones/{id}")
    suspend fun eliminarUbicacion(@Path("id") id: Long)
}
