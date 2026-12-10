package cl.mpaz.mpazpro.grupo_2.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.mpaz.mpazpro.grupo_2.data.local.UsuarioEntity
import cl.mpaz.mpazpro.grupo_2.data.repository.MPazRepository
import cl.mpaz.mpazpro.grupo_2.domain.model.CampoUsuario
import cl.mpaz.mpazpro.grupo_2.domain.model.Resultado
import cl.mpaz.mpazpro.grupo_2.domain.model.Rol
import cl.mpaz.mpazpro.grupo_2.domain.model.UsuarioFormEstado
import cl.mpaz.mpazpro.grupo_2.domain.model.conError
import cl.mpaz.mpazpro.grupo_2.utils.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Rol ADMINISTRADOR: CRUD de usuarios contra ms-usuarios.
// La lista se lee de Room (Flow) y se refresca desde el servidor al abrir la pantalla y después de cada cambio.

class AdminViewModel(private val repo: MPazRepository) : ViewModel() {

    val nombre: String = repo.usuarioActual?.nombre ?: ""
    val miId: Int = repo.usuarioActual?.id ?: -1

    val usuarios: StateFlow<List<UsuarioEntity>> = repo.usuarios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** null = el formulario está cerrado. */
    private val _form = MutableStateFlow<UsuarioFormEstado?>(null)
    val form: StateFlow<UsuarioFormEstado?> = _form.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    fun refrescar() {
        viewModelScope.launch {
            if (!repo.sincronizarUsuarios()) _mensaje.value = "Sin conexión: se muestran los usuarios guardados en el teléfono"
        }
    }

    fun mensajeMostrado() { _mensaje.value = null }

    fun nuevo() { _form.value = UsuarioFormEstado() }

    fun editar(u: UsuarioEntity) {
        _form.value = UsuarioFormEstado(id = u.id, usuario = u.usuario, nombre = u.nombre, correo = u.correo, rol = u.rol, activo = u.activo)
    }

    fun cerrarFormulario() { _form.value = null }

    fun onUsuario(valor: String) = cambiar { it.copy(usuario = valor.trim().lowercase()).revisar(CampoUsuario.USUARIO, Validaciones.usuario(valor.trim().lowercase())) }
    fun onNombre(valor: String) = cambiar { it.copy(nombre = valor).revisar(CampoUsuario.NOMBRE, Validaciones.nombre(valor)) }
    fun onCorreo(valor: String) = cambiar { it.copy(correo = valor.trim()).revisar(CampoUsuario.CORREO, Validaciones.correo(valor.trim())) }
    fun onRol(valor: Rol) = cambiar { it.copy(rol = valor) }
    fun onActivo(valor: Boolean) = cambiar { it.copy(activo = valor) }
    fun onPin(valor: String) {
        val v = valor.filter { it.isDigit() }.take(4)
        cambiar { it.copy(pin = v).revisar(CampoUsuario.PIN, errorPin(it.id, v)) }
    }

    fun guardar() {
        val f = _form.value ?: return
        val errores = validar(f)
        if (errores.isNotEmpty()) {
            _form.value = f.copy(errores = errores)
            return
        }
        viewModelScope.launch {
            _form.value = f.copy(cargando = true, errorGeneral = null)
            val u = UsuarioEntity(id = f.id, usuario = f.usuario, pin = "", nombre = f.nombre.trim(), rol = f.rol, correo = f.correo, activo = f.activo)
            when (val r = repo.guardarUsuario(u, f.pin)) {
                is Resultado.Exito -> {
                    _form.value = null
                    _mensaje.value = if (f.id == 0) "✓ Usuario ${r.dato.usuario} creado" else "✓ Cambios guardados"
                }
                is Resultado.Error -> _form.value = f.copy(cargando = false, errorGeneral = r.mensaje)
            }
        }
    }

    fun eliminar(u: UsuarioEntity) {
        viewModelScope.launch {
            _mensaje.value = when (val r = repo.eliminarUsuario(u)) {
                is Resultado.Exito -> "✓ Usuario ${u.usuario} eliminado"
                is Resultado.Error -> "⚠ ${r.mensaje}"
            }
        }
    }

    fun cerrarSesion() = repo.cerrarSesion()

    private fun cambiar(cambio: (UsuarioFormEstado) -> UsuarioFormEstado) {
        _form.update { actual -> actual?.let(cambio)?.copy(errorGeneral = null) }
    }

    private fun UsuarioFormEstado.revisar(campo: CampoUsuario, error: String?) = copy(errores = errores.conError(campo, error))

    companion object {
        /** Al crear el PIN es obligatorio; al editar, vacío significa "no cambiar". */
        fun errorPin(id: Int, pin: String): String? = if (id == 0) Validaciones.pin(pin) else Validaciones.pinOpcional(pin)

        fun validar(f: UsuarioFormEstado): Map<CampoUsuario, String> = buildMap {
            Validaciones.usuario(f.usuario)?.let { put(CampoUsuario.USUARIO, it) }
            Validaciones.nombre(f.nombre)?.let { put(CampoUsuario.NOMBRE, it) }
            Validaciones.correo(f.correo)?.let { put(CampoUsuario.CORREO, it) }
            errorPin(f.id, f.pin)?.let { put(CampoUsuario.PIN, it) }
        }
    }
}
