package com.example.mtickets.viewmodel

import com.example.mtickets.MainDispatcherRule
import com.example.mtickets.data.AuthRepositorio
import com.example.mtickets.data.Categoria
import com.example.mtickets.data.Resultado
import com.example.mtickets.data.Rol
import com.example.mtickets.data.TicketsRepositorio
import com.example.mtickets.data.Ubicacion
import com.example.mtickets.network.UsuarioSesion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CatalogosViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val auth = mockk<AuthRepositorio>()
    private val repo = mockk<TicketsRepositorio>()

    private val admin = UsuarioSesion(1, "Carlos Rojas", "Encargado de TI", Rol.ADMINISTRADOR)
    private val solicitante = UsuarioSesion(4, "Andrea Vidal", "Docente", Rol.SOLICITANTE)

    private fun conListasBasicas() {
        every { auth.sesionActual() } returns admin
        coEvery { repo.categorias() } returns Resultado.Ok(listOf(Categoria(1, "Electricidad")))
        coEvery { repo.ubicaciones() } returns Resultado.Ok(listOf(Ubicacion(7, "Patio")))
    }

    @Test
    fun `validarNombreCatalogo revisa vacio, largo minimo y maximo`() {
        assertEquals("El nombre es obligatorio", validarNombreCatalogo("   "))
        assertEquals("Debe tener al menos 3 caracteres", validarNombreCatalogo("ab"))
        assertEquals("Máximo 100 caracteres", validarNombreCatalogo("a".repeat(101)))
        assertNull(validarNombreCatalogo("  Aseo  "))
    }

    @Test
    fun `el administrador carga categorias y ubicaciones al abrir`() {
        conListasBasicas()

        val vm = CatalogosViewModel(auth, repo)

        assertEquals(listOf(ItemCatalogo(1, "Electricidad")), vm.estado.value.categorias)
        assertEquals(listOf(ItemCatalogo(7, "Patio")), vm.estado.value.ubicaciones)
        assertFalse(vm.estado.value.cargando)
        assertEquals(vm.estado.value.categorias, vm.estado.value.items)
    }

    @Test
    fun `cambiar de pestana muestra las ubicaciones`() {
        conListasBasicas()
        val vm = CatalogosViewModel(auth, repo)

        vm.cambiarTipo(TipoCatalogo.UBICACION)

        assertEquals(listOf(ItemCatalogo(7, "Patio")), vm.estado.value.items)
    }

    @Test
    fun `quien no es administrador no consulta el servidor`() {
        every { auth.sesionActual() } returns solicitante

        val vm = CatalogosViewModel(auth, repo)

        assertFalse(vm.estado.value.esAdministrador)
        assertFalse(vm.estado.value.cargando)
        coVerify(exactly = 0) { repo.categorias() }
    }

    @Test
    fun `un error al cargar deja el mensaje y la marca de sesion vencida`() {
        every { auth.sesionActual() } returns admin
        coEvery { repo.categorias() } returns Resultado.Error("Tu sesión venció.", sesionVencida = true)
        coEvery { repo.ubicaciones() } returns Resultado.Ok(emptyList())

        val vm = CatalogosViewModel(auth, repo)

        assertEquals("Tu sesión venció.", vm.estado.value.error)
        assertTrue(vm.estado.value.sesionVencida)
    }

    @Test
    fun `un error solo en ubicaciones tambien se informa`() {
        every { auth.sesionActual() } returns admin
        coEvery { repo.categorias() } returns Resultado.Ok(emptyList())
        coEvery { repo.ubicaciones() } returns Resultado.Error("Sin conexión")

        val vm = CatalogosViewModel(auth, repo)

        assertEquals("Sin conexión", vm.estado.value.error)
    }

    @Test
    fun `crear categoria llama al servidor y recarga las listas`() {
        conListasBasicas()
        coEvery { repo.crearCategoria("Seguridad") } returns Resultado.Ok(Categoria(2, "Seguridad"))
        val vm = CatalogosViewModel(auth, repo)

        vm.crear("Seguridad")

        coVerify { repo.crearCategoria("Seguridad") }
        coVerify(exactly = 2) { repo.categorias() }
        assertEquals("Se agregó correctamente", vm.estado.value.mensaje)
        assertFalse(vm.estado.value.guardando)
    }

    @Test
    fun `crear con nombre invalido no llama al servidor`() {
        conListasBasicas()
        val vm = CatalogosViewModel(auth, repo)

        vm.crear("ab")

        assertEquals("Debe tener al menos 3 caracteres", vm.estado.value.error)
        coVerify(exactly = 0) { repo.crearCategoria(any()) }
    }

    @Test
    fun `crear ubicacion usa el endpoint de ubicaciones`() {
        conListasBasicas()
        coEvery { repo.crearUbicacion("Gimnasio") } returns Resultado.Ok(Ubicacion(8, "Gimnasio"))
        val vm = CatalogosViewModel(auth, repo)
        vm.cambiarTipo(TipoCatalogo.UBICACION)

        vm.crear("Gimnasio")

        coVerify { repo.crearUbicacion("Gimnasio") }
        coVerify(exactly = 0) { repo.crearCategoria(any()) }
    }

    @Test
    fun `editar categoria envia id y nombre nuevos`() {
        conListasBasicas()
        coEvery { repo.actualizarCategoria(1, "Eléctrico") } returns Resultado.Ok(Categoria(1, "Eléctrico"))
        val vm = CatalogosViewModel(auth, repo)

        vm.editar(1, "Eléctrico")

        coVerify { repo.actualizarCategoria(1, "Eléctrico") }
        assertEquals("Se actualizó correctamente", vm.estado.value.mensaje)
    }

    @Test
    fun `editar ubicacion usa el endpoint de ubicaciones`() {
        conListasBasicas()
        coEvery { repo.actualizarUbicacion(7, "Cancha") } returns Resultado.Ok(Ubicacion(7, "Cancha"))
        val vm = CatalogosViewModel(auth, repo)
        vm.cambiarTipo(TipoCatalogo.UBICACION)

        vm.editar(7, "Cancha")

        coVerify { repo.actualizarUbicacion(7, "Cancha") }
    }

    @Test
    fun `editar con nombre vacio no llama al servidor`() {
        conListasBasicas()
        val vm = CatalogosViewModel(auth, repo)

        vm.editar(1, " ")

        assertEquals("El nombre es obligatorio", vm.estado.value.error)
        coVerify(exactly = 0) { repo.actualizarCategoria(any(), any()) }
    }

    @Test
    fun `eliminar categoria y ubicacion llaman a su endpoint`() {
        conListasBasicas()
        coEvery { repo.eliminarCategoria(1) } returns Resultado.Ok(Unit)
        coEvery { repo.eliminarUbicacion(7) } returns Resultado.Ok(Unit)
        val vm = CatalogosViewModel(auth, repo)

        vm.eliminar(1)
        vm.cambiarTipo(TipoCatalogo.UBICACION)
        vm.eliminar(7)

        coVerify { repo.eliminarCategoria(1) }
        coVerify { repo.eliminarUbicacion(7) }
        assertEquals("Se eliminó correctamente", vm.estado.value.mensaje)
    }

    @Test
    fun `si el servidor rechaza eliminar muestra su mensaje y no recarga`() {
        conListasBasicas()
        coEvery { repo.eliminarCategoria(1) } returns
                Resultado.Error("No se puede eliminar: hay tickets que usan esta categoría")
        val vm = CatalogosViewModel(auth, repo)

        vm.eliminar(1)

        assertEquals("No se puede eliminar: hay tickets que usan esta categoría", vm.estado.value.error)
        assertFalse(vm.estado.value.guardando)
        coVerify(exactly = 1) { repo.categorias() }
    }

    @Test
    fun `mensajeMostrado limpia mensaje y error`() {
        conListasBasicas()
        val vm = CatalogosViewModel(auth, repo)
        vm.crear("a")

        vm.mensajeMostrado()

        assertEquals("", vm.estado.value.error)
        assertEquals("", vm.estado.value.mensaje)
    }
}
