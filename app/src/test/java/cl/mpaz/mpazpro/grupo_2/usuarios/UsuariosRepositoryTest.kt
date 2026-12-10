package cl.mpaz.mpazpro.grupo_2.usuarios

import cl.mpaz.mpazpro.grupo_2.data.local.DatosIniciales
import cl.mpaz.mpazpro.grupo_2.data.local.Preferencias
import cl.mpaz.mpazpro.grupo_2.data.remote.microservicios.RecuperacionDto
import cl.mpaz.mpazpro.grupo_2.data.remote.microservicios.UsuarioDto
import cl.mpaz.mpazpro.grupo_2.data.remote.microservicios.UsuariosApi
import cl.mpaz.mpazpro.grupo_2.data.repository.MPazRepository
import cl.mpaz.mpazpro.grupo_2.domain.model.Resultado
import cl.mpaz.mpazpro.grupo_2.domain.model.Rol
import cl.mpaz.mpazpro.grupo_2.soporte.FakeDao
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// Repositorio + ms-usuarios (API interna), sin red:
// - Room: FakeDao en memoria con los DatosIniciales reales.
// - ms-usuarios: interfaz de Retrofit simulada con MockK.
// Se prueba qué hace la app con cada respuesta del servidor: éxito, error del negocio (4xx) y sin conexión.

class UsuariosRepositoryTest : StringSpec({

    /** Error HTTP con el mismo JSON que devuelve ManejadorErrores. */
    fun errorHttp(codigo: Int, mensaje: String) = HttpException(
        Response.error<Any>(codigo, """{"status":$codigo,"mensaje":"$mensaje"}""".toResponseBody("application/json".toMediaType()))
    )

    class Entorno {
        val dao = FakeDao()
        val api = mockk<UsuariosApi>()
        val repo = MPazRepository(dao, mockk<Preferencias>(relaxed = true), usuariosApi = api)
        suspend fun preparar() = DatosIniciales.cargarSiEstaVacia(dao)
    }

    val docente = UsuarioDto(2, "docente01", "Docente 3.º A", "docente01@mpaz.cl", Rol.DOCENTE, true)

    "login correcto en el servidor: entra y guarda una copia local con el PIN" {
        runTest {
            val e = Entorno().apply { preparar() }
            coEvery { e.api.login(any()) } returns docente.copy(nombre = "Docente actualizado")

            val u = e.repo.iniciarSesion("docente01", "1234")

            u?.rol shouldBe Rol.DOCENTE
            e.dao.buscarUsuario("docente01", "1234")?.nombre shouldBe "Docente actualizado"
        }
    }

    "si el servidor dice que el PIN es incorrecto (401) no entra, aunque Room tenga otro PIN" {
        runTest {
            val e = Entorno().apply { preparar() }
            coEvery { e.api.login(any()) } throws errorHttp(401, "Usuario o PIN incorrectos")

            e.repo.iniciarSesion("docente01", "1234").shouldBeNull()
            e.repo.usuarioActual.shouldBeNull()
        }
    }

    "sin conexión con ms-usuarios entra con la copia local de Room" {
        runTest {
            val e = Entorno().apply { preparar() }
            coEvery { e.api.login(any()) } throws IOException("sin red")

            e.repo.iniciarSesion("est01", "1111")?.usuario shouldBe "est01"
            e.repo.enLinea.value shouldBe false
        }
    }

    "registrar muestra el mensaje exacto del servidor cuando el usuario ya existe (409)" {
        runTest {
            val e = Entorno()
            coEvery { e.api.registrar(any()) } throws errorHttp(409, "El usuario ya existe")

            val r = e.repo.registrar("est01", "Otro", "otro@mpaz.cl", "2222")

            val error = r.shouldBeInstanceOf<Resultado.Error>()
            error.mensaje shouldBe "El usuario ya existe"
            error.sinConexion shouldBe false
        }
    }

    "registrar con éxito guarda el usuario nuevo en Room" {
        runTest {
            val e = Entorno()
            coEvery { e.api.registrar(any()) } returns UsuarioDto(6, "est03", "Estudiante 03", "est03@mpaz.cl", Rol.ESTUDIANTE, true)

            val r = e.repo.registrar("est03", "Estudiante 03", "est03@mpaz.cl", "2222")

            r.shouldBeInstanceOf<Resultado.Exito<*>>()
            e.dao.buscarUsuario("est03", "2222")?.id shouldBe 6
        }
    }

    "recuperar devuelve el código y restablecer cambia también el PIN local" {
        runTest {
            val e = Entorno().apply { preparar() }
            coEvery { e.api.recuperar(any()) } returns RecuperacionDto("Código enviado", "123456", 0L)
            coEvery { e.api.restablecer(any()) } returns Unit

            (e.repo.solicitarRecuperacion("est01", "est01@mpaz.cl") as Resultado.Exito<String>).dato shouldBe "123456"
            e.repo.restablecerPin("est01", "123456", "4321").shouldBeInstanceOf<Resultado.Exito<*>>()

            e.dao.buscarUsuario("est01", "4321")?.usuario shouldBe "est01"
        }
    }

    "editar el perfil actualiza la sesión actual" {
        runTest {
            val e = Entorno().apply { preparar() }
            coEvery { e.api.login(any()) } returns docente
            coEvery { e.api.perfil(2, any()) } returns docente.copy(nombre = "Docente 3.º B")
            e.repo.iniciarSesion("docente01", "1234")

            e.repo.actualizarPerfil("Docente 3.º B", "docente01@mpaz.cl", "1234", "")

            e.repo.usuarioActual?.nombre shouldBe "Docente 3.º B"
        }
    }

    "sincronizar usuarios trae los del servidor y conserva el PIN que ya había en Room" {
        runTest {
            val e = Entorno().apply { preparar() }
            coEvery { e.api.listar() } returns listOf(
                docente,
                UsuarioDto(5, "admin01", "Administración", "admin01@mpaz.cl", Rol.ADMINISTRADOR, true)
            )

            e.repo.sincronizarUsuarios() shouldBe true

            e.dao.usuarios().map { it.usuario }.sorted() shouldBe listOf("admin01", "docente01")
            e.dao.buscarUsuario("docente01", "1234")?.id shouldBe 2       // el PIN local se mantuvo
        }
    }

    "el administrador elimina un usuario en el servidor y en Room" {
        runTest {
            val e = Entorno().apply { preparar() }
            coEvery { e.api.eliminar(4) } returns Unit
            val est02 = e.dao.buscarPorUsuario("est02")!!

            e.repo.eliminarUsuario(est02).shouldBeInstanceOf<Resultado.Exito<*>>()

            coVerify { e.api.eliminar(4) }
            e.dao.buscarPorUsuario("est02").shouldBeNull()
        }
    }

    "si no se puede eliminar al último administrador, Room no cambia" {
        runTest {
            val e = Entorno().apply { preparar() }
            coEvery { e.api.eliminar(5) } throws errorHttp(409, "Debe quedar al menos un administrador activo")
            val admin = e.dao.buscarPorUsuario("admin01")!!

            val r = e.repo.eliminarUsuario(admin)

            (r as Resultado.Error).mensaje shouldBe "Debe quedar al menos un administrador activo"
            e.dao.buscarPorUsuario("admin01")?.id shouldBe 5
        }
    }
})
