package cl.mpaz.mpazpro.grupo_2.domain.model

// Resultado de una operación con el servidor de usuarios.
// Es una clase sellada (sealed): el `when` de quien la recibe debe cubrir Exito y Error,
// así ningún error queda sin mostrar en la pantalla.

sealed class Resultado<out T> {
    data class Exito<out T>(val dato: T) : Resultado<T>()

    /** sinConexion = true cuando el servidor no respondió (sin red, apagado o sin configurar). */
    data class Error(val mensaje: String, val sinConexion: Boolean = false) : Resultado<Nothing>()
}

/** Transforma el dato si fue un éxito; si fue un error, lo deja pasar tal cual. */
inline fun <T, R> Resultado<T>.mapear(transformar: (T) -> R): Resultado<R> = when (this) {
    is Resultado.Exito -> Resultado.Exito(transformar(dato))
    is Resultado.Error -> this
}
