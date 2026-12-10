package cl.mpaz.mpazpro.grupo_2.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mpaz.mpazpro.grupo_2.data.repository.MPazRepository
import cl.mpaz.mpazpro.grupo_2.domain.model.CampoUsuario
import cl.mpaz.mpazpro.grupo_2.domain.model.RegistroEstado
import cl.mpaz.mpazpro.grupo_2.domain.model.Resultado
import cl.mpaz.mpazpro.grupo_2.domain.model.conError
import cl.mpaz.mpazpro.grupo_2.utils.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Registro de cuenta nueva (siempre ESTUDIANTE). Cada campo se valida al escribir con Validaciones,
// fuera de la pantalla; el servidor (ms-usuarios) valida de nuevo y avisa si el usuario o el correo ya existen.

class RegistroViewModel(private val repo: MPazRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroEstado())
    val estado: StateFlow<RegistroEstado> = _estado.asStateFlow()

    fun onUsuario(valor: String) {
        val v = valor.trim().lowercase()
        _estado.update { it.copy(usuario = v, errores = it.errores.conError(CampoUsuario.USUARIO, Validaciones.usuario(v)), errorGeneral = null) }
    }

    fun onNombre(valor: String) {
        _estado.update { it.copy(nombre = valor, errores = it.errores.conError(CampoUsuario.NOMBRE, Validaciones.nombre(valor)), errorGeneral = null) }
    }

    fun onCorreo(valor: String) {
        val v = valor.trim()
        _estado.update { it.copy(correo = v, errores = it.errores.conError(CampoUsuario.CORREO, Validaciones.correo(v)), errorGeneral = null) }
    }

    fun onPin(valor: String) {
        val v = valor.filter { it.isDigit() }.take(4)
        _estado.update { it.copy(pin = v, errores = it.errores.conError(CampoUsuario.PIN, Validaciones.pin(v)), errorGeneral = null) }
    }

    fun onConfirmacion(valor: String) {
        val v = valor.filter { it.isDigit() }.take(4)
        _estado.update { it.copy(confirmacion = v, errores = it.errores.conError(CampoUsuario.CONFIRMACION, Validaciones.confirmarPin(it.pin, v)), errorGeneral = null) }
    }

    fun registrar() {
        val e = _estado.value
        val errores = validar(e)
        if (errores.isNotEmpty()) {
            _estado.update { it.copy(errores = errores) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            when (val r = repo.registrar(e.usuario, e.nombre.trim(), e.correo, e.pin)) {
                is Resultado.Exito -> _estado.update { it.copy(cargando = false, registrado = true) }
                is Resultado.Error -> _estado.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
            }
        }
    }

    companion object {
        fun validar(e: RegistroEstado): Map<CampoUsuario, String> = buildMap {
            Validaciones.usuario(e.usuario)?.let { put(CampoUsuario.USUARIO, it) }
            Validaciones.nombre(e.nombre)?.let { put(CampoUsuario.NOMBRE, it) }
            Validaciones.correo(e.correo)?.let { put(CampoUsuario.CORREO, it) }
            Validaciones.pin(e.pin)?.let { put(CampoUsuario.PIN, it) }
            Validaciones.confirmarPin(e.pin, e.confirmacion)?.let { put(CampoUsuario.CONFIRMACION, it) }
        }
    }
}
