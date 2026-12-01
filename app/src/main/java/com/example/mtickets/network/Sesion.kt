package com.example.mtickets.network

import android.content.Context
import com.example.mtickets.data.Rol

data class UsuarioSesion(val id: Int, val nombre: String, val cargo: String, val rol: Rol)

interface SesionStore {
    fun token(): String?
    fun usuario(): UsuarioSesion?
    fun guardar(token: String, usuario: UsuarioSesion)
    fun cerrar()
}

class SesionPrefs(context: Context) : SesionStore {

    private val prefs = context.getSharedPreferences("sesion_mtickets", Context.MODE_PRIVATE)

    override fun token(): String? = prefs.getString("token", null)

    override fun usuario(): UsuarioSesion? {
        val id = prefs.getInt("id", -1)
        val rol = prefs.getString("rol", null)?.let { runCatching { Rol.valueOf(it) }.getOrNull() }
        if (id < 0 || rol == null || token() == null) return null
        return UsuarioSesion(
            id = id,
            nombre = prefs.getString("nombre", "") ?: "",
            cargo = prefs.getString("cargo", "") ?: "",
            rol = rol
        )
    }

    override fun guardar(token: String, usuario: UsuarioSesion) {
        prefs.edit()
            .putString("token", token)
            .putInt("id", usuario.id)
            .putString("nombre", usuario.nombre)
            .putString("cargo", usuario.cargo)
            .putString("rol", usuario.rol.name)
            .apply()
    }

    override fun cerrar() {
        prefs.edit().clear().apply()
    }
}
