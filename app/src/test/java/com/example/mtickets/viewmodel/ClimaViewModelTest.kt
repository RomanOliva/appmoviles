package com.example.mtickets.viewmodel

import com.example.mtickets.MainDispatcherRule
import com.example.mtickets.data.Clima
import com.example.mtickets.data.ClimaActual
import com.example.mtickets.data.ClimaDia
import com.example.mtickets.data.ClimaRepositorio
import com.example.mtickets.data.Resultado
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ClimaViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repo = mockk<ClimaRepositorio>()

    private val clima = Clima(
        actual = ClimaActual(22.4, 40, 11.0, "Despejado"),
        dias = listOf(ClimaDia("2026-11-30", "Despejado", 28.0, 12.0, 0))
    )

    @Test
    fun `al abrir consulta el clima y lo muestra`() {
        coEvery { repo.santiago() } returns Resultado.Ok(clima)

        val vm = ClimaViewModel(repo)

        assertEquals(clima, vm.estado.value.clima)
        assertFalse(vm.estado.value.cargando)
        assertEquals("", vm.estado.value.error)
    }

    @Test
    fun `un error deja el mensaje sin clima`() {
        coEvery { repo.santiago() } returns Resultado.Error("No se pudo conectar con el servidor.")

        val vm = ClimaViewModel(repo)

        assertEquals("No se pudo conectar con el servidor.", vm.estado.value.error)
        assertNull(vm.estado.value.clima)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun `reintentar despues de un error carga el clima`() {
        coEvery { repo.santiago() } returnsMany listOf(Resultado.Error("Falló"), Resultado.Ok(clima))
        val vm = ClimaViewModel(repo)

        vm.cargar()

        assertNotNull(vm.estado.value.clima)
        assertEquals("", vm.estado.value.error)
        coVerify(exactly = 2) { repo.santiago() }
    }
}
