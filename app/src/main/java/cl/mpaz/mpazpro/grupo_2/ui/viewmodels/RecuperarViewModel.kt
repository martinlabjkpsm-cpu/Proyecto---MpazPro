package cl.mpaz.mpazpro.grupo_2.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mpaz.mpazpro.grupo_2.data.repository.MPazRepository
import cl.mpaz.mpazpro.grupo_2.domain.model.CampoUsuario
import cl.mpaz.mpazpro.grupo_2.domain.model.RecuperarEstado
import cl.mpaz.mpazpro.grupo_2.domain.model.Resultado
import cl.mpaz.mpazpro.grupo_2.domain.model.conError
import cl.mpaz.mpazpro.grupo_2.nativo.ServicioAvisos
import cl.mpaz.mpazpro.grupo_2.utils.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Recuperar el PIN en dos pasos:
// 1) usuario + correo -> ms-usuarios genera un código de 6 dígitos, que llega como NOTIFICACIÓN (recurso nativo)
//    simulando el correo; 2) código + PIN nuevo -> ms-usuarios cambia el PIN.

class RecuperarViewModel(
    private val repo: MPazRepository,
    private val avisos: ServicioAvisos
) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarEstado())
    val estado: StateFlow<RecuperarEstado> = _estado.asStateFlow()

    fun onUsuario(valor: String) {
        val v = valor.trim().lowercase()
        _estado.update { it.copy(usuario = v, errores = it.errores.conError(CampoUsuario.USUARIO, Validaciones.usuario(v)), errorGeneral = null) }
    }

    fun onCorreo(valor: String) {
        val v = valor.trim()
        _estado.update { it.copy(correo = v, errores = it.errores.conError(CampoUsuario.CORREO, Validaciones.correo(v)), errorGeneral = null) }
    }

    fun onCodigo(valor: String) {
        val v = valor.filter { it.isDigit() }.take(6)
        _estado.update { it.copy(codigo = v, errores = it.errores.conError(CampoUsuario.CODIGO, Validaciones.codigo(v)), errorGeneral = null) }
    }

    fun onPin(valor: String) {
        val v = valor.filter { it.isDigit() }.take(4)
        _estado.update { it.copy(pin = v, errores = it.errores.conError(CampoUsuario.PIN, Validaciones.pin(v)), errorGeneral = null) }
    }

    fun onConfirmacion(valor: String) {
        val v = valor.filter { it.isDigit() }.take(4)
        _estado.update { it.copy(confirmacion = v, errores = it.errores.conError(CampoUsuario.CONFIRMACION, Validaciones.confirmarPin(it.pin, v)), errorGeneral = null) }
    }

    fun pedirCodigo() {
        val e = _estado.value
        val errores: Map<CampoUsuario, String> = buildMap {
            Validaciones.usuario(e.usuario)?.let { put(CampoUsuario.USUARIO, it) }
            Validaciones.correo(e.correo)?.let { put(CampoUsuario.CORREO, it) }
        }
        if (errores.isNotEmpty()) {
            _estado.update { it.copy(errores = errores) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            when (val r = repo.solicitarRecuperacion(e.usuario, e.correo)) {
                is Resultado.Exito -> {
                    avisos.mostrar("Código de recuperación MPAZ PRO", "Tu código es ${r.dato}. Vence en 10 minutos.")
                    _estado.update { it.copy(cargando = false, paso = 2, codigoEnviado = r.dato) }
                }
                is Resultado.Error -> _estado.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
            }
        }
    }

    fun restablecer() {
        val e = _estado.value
        val errores: Map<CampoUsuario, String> = buildMap {
            Validaciones.codigo(e.codigo)?.let { put(CampoUsuario.CODIGO, it) }
            Validaciones.pin(e.pin)?.let { put(CampoUsuario.PIN, it) }
            Validaciones.confirmarPin(e.pin, e.confirmacion)?.let { put(CampoUsuario.CONFIRMACION, it) }
        }
        if (errores.isNotEmpty()) {
            _estado.update { it.copy(errores = errores) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            when (val r = repo.restablecerPin(e.usuario, e.codigo, e.pin)) {
                is Resultado.Exito -> _estado.update { it.copy(cargando = false, listo = true) }
                is Resultado.Error -> _estado.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
            }
        }
    }

    fun volverAlPaso1() {
        _estado.update { it.copy(paso = 1, codigo = "", pin = "", confirmacion = "", errores = emptyMap(), errorGeneral = null) }
    }
}
