package cl.mpaz.mpazpro.grupo_2.ui.viewmodels

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mpaz.mpazpro.grupo_2.data.repository.MPazRepository
import cl.mpaz.mpazpro.grupo_2.domain.model.CampoUsuario
import cl.mpaz.mpazpro.grupo_2.domain.model.PerfilEstado
import cl.mpaz.mpazpro.grupo_2.domain.model.Resultado
import cl.mpaz.mpazpro.grupo_2.domain.model.conError
import cl.mpaz.mpazpro.grupo_2.nativo.ServicioFoto
import cl.mpaz.mpazpro.grupo_2.utils.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// "Mi perfil" para los 4 roles: nombre, correo, PIN (exige el actual) y foto con la cámara.

class PerfilViewModel(
    private val repo: MPazRepository,
    private val fotoPerfil: ServicioFoto
) : ViewModel() {

    private val usuarioId = repo.usuarioActual?.id ?: -1

    private val _estado = MutableStateFlow(
        repo.usuarioActual.let { u ->
            PerfilEstado(usuario = u?.usuario ?: "", rol = u?.rol, nombre = u?.nombre ?: "", correo = u?.correo ?: "")
        }
    )
    val estado: StateFlow<PerfilEstado> = _estado.asStateFlow()

    private val _foto = MutableStateFlow<Bitmap?>(null)
    val foto: StateFlow<Bitmap?> = _foto.asStateFlow()

    init {
        viewModelScope.launch { _foto.value = fotoPerfil.cargar(usuarioId) }
    }

    fun guardarFoto(nueva: Bitmap) {
        _foto.value = nueva
        viewModelScope.launch { fotoPerfil.guardar(usuarioId, nueva) }
    }

    fun onNombre(valor: String) {
        _estado.update { it.copy(nombre = valor, errores = it.errores.conError(CampoUsuario.NOMBRE, Validaciones.nombre(valor)), mensaje = null, errorGeneral = null) }
    }

    fun onCorreo(valor: String) {
        val v = valor.trim()
        _estado.update { it.copy(correo = v, errores = it.errores.conError(CampoUsuario.CORREO, Validaciones.correo(v)), mensaje = null, errorGeneral = null) }
    }

    fun onPinActual(valor: String) {
        val v = valor.filter { it.isDigit() }.take(4)
        _estado.update { it.copy(pinActual = v, errores = it.errores.conError(CampoUsuario.PIN_ACTUAL, Validaciones.pin(v)), mensaje = null, errorGeneral = null) }
    }

    fun onPinNuevo(valor: String) {
        val v = valor.filter { it.isDigit() }.take(4)
        _estado.update { it.copy(pinNuevo = v, errores = it.errores.conError(CampoUsuario.PIN, Validaciones.pinOpcional(v)), mensaje = null, errorGeneral = null) }
    }

    fun guardar() {
        val e = _estado.value
        val errores: Map<CampoUsuario, String> = buildMap {
            Validaciones.nombre(e.nombre)?.let { put(CampoUsuario.NOMBRE, it) }
            Validaciones.correo(e.correo)?.let { put(CampoUsuario.CORREO, it) }
            Validaciones.pin(e.pinActual)?.let { put(CampoUsuario.PIN_ACTUAL, it) }
            Validaciones.pinOpcional(e.pinNuevo)?.let { put(CampoUsuario.PIN, it) }
        }
        if (errores.isNotEmpty()) {
            _estado.update { it.copy(errores = errores) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null, mensaje = null) }
            when (val r = repo.actualizarPerfil(e.nombre.trim(), e.correo, e.pinActual, e.pinNuevo)) {
                is Resultado.Exito -> _estado.update {
                    it.copy(cargando = false, nombre = r.dato.nombre, correo = r.dato.correo,
                        pinActual = "", pinNuevo = "", mensaje = "✓ Perfil actualizado")
                }
                is Resultado.Error -> _estado.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
            }
        }
    }
}
