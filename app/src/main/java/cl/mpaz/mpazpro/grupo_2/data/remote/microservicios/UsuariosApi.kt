package cl.mpaz.mpazpro.grupo_2.data.remote.microservicios

import cl.mpaz.mpazpro.grupo_2.data.local.UsuarioEntity
import cl.mpaz.mpazpro.grupo_2.domain.model.Rol
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// ms-usuarios, puerto 8082 (API interna). Login, registro, recuperación de PIN, perfil y CRUD del administrador.
// Si el servidor responde 400/401/403/404/409, Retrofit lanza HttpException y el repositorio
// lee el "mensaje" del JSON de error para mostrarlo en la pantalla.

interface UsuariosApi {

    @POST("auth/login")
    suspend fun login(@Body req: LoginRequest): UsuarioDto

    @POST("auth/registro")
    suspend fun registrar(@Body req: RegistroRequest): UsuarioDto

    @POST("auth/recuperar")
    suspend fun recuperar(@Body req: RecuperarRequest): RecuperacionDto

    @POST("auth/restablecer")
    suspend fun restablecer(@Body req: RestablecerRequest)

    @GET("usuarios")
    suspend fun listar(): List<UsuarioDto>

    @POST("usuarios")
    suspend fun crear(@Body req: UsuarioAdminRequest): UsuarioDto

    @PUT("usuarios/{id}")
    suspend fun actualizar(@Path("id") id: Int, @Body req: UsuarioAdminRequest): UsuarioDto

    @DELETE("usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Int)

    @PUT("usuarios/{id}/perfil")
    suspend fun perfil(@Path("id") id: Int, @Body req: PerfilRequest): UsuarioDto
}

// ---------- JSON de ms-usuarios (mismos nombres de campo que el servidor) ----------

/** El servidor nunca envía el PIN: la app lo conserva solo en Room para poder entrar sin conexión. */
data class UsuarioDto(
    val id: Int,
    val usuario: String,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    val activo: Boolean
)

data class LoginRequest(val usuario: String, val pin: String)
data class RegistroRequest(val usuario: String, val nombre: String, val correo: String, val pin: String)
data class RecuperarRequest(val usuario: String, val correo: String)
data class RecuperacionDto(val mensaje: String, val codigo: String, val expiraEn: Long)
data class RestablecerRequest(val usuario: String, val codigo: String, val pinNuevo: String)
data class PerfilRequest(val nombre: String, val correo: String, val pinActual: String, val pinNuevo: String)
data class UsuarioAdminRequest(
    val usuario: String, val nombre: String, val correo: String,
    val rol: Rol, val pin: String, val activo: Boolean
)

/** Cuerpo de los errores de los microservicios (ManejadorErrores). */
data class ErrorServidor(val status: Int? = null, val mensaje: String? = null, val campos: Map<String, String>? = null)

fun UsuarioDto.aEntidad(pin: String = "") = UsuarioEntity(
    id = id, usuario = usuario, pin = pin, nombre = nombre, rol = rol, correo = correo, activo = activo
)
