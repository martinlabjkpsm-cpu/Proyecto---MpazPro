package cl.mpaz.mpazpro.grupo_2.usuarios

import cl.mpaz.mpazpro.grupo_2.data.local.DatosIniciales
import cl.mpaz.mpazpro.grupo_2.data.local.Preferencias
import cl.mpaz.mpazpro.grupo_2.data.remote.microservicios.RecuperacionDto
import cl.mpaz.mpazpro.grupo_2.data.remote.microservicios.UsuarioDto
import cl.mpaz.mpazpro.grupo_2.data.remote.microservicios.UsuariosApi
import cl.mpaz.mpazpro.grupo_2.data.repository.MPazRepository
import cl.mpaz.mpazpro.grupo_2.domain.model.CampoUsuario
import cl.mpaz.mpazpro.grupo_2.domain.model.Rol
import cl.mpaz.mpazpro.grupo_2.nativo.ServicioAvisos
import cl.mpaz.mpazpro.grupo_2.nativo.ServicioFoto
import cl.mpaz.mpazpro.grupo_2.soporte.FakeDao
import cl.mpaz.mpazpro.grupo_2.ui.viewmodels.AdminViewModel
import cl.mpaz.mpazpro.grupo_2.ui.viewmodels.PerfilViewModel
import cl.mpaz.mpazpro.grupo_2.ui.viewmodels.RecuperarViewModel
import cl.mpaz.mpazpro.grupo_2.ui.viewmodels.RegistroViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.maps.shouldContainKey
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

// Registro, recuperación de PIN, perfil y administración: ViewModel y repositorio REALES,
// Room = FakeDao, ms-usuarios y recursos nativos = MockK. Corrutinas con reloj virtual (advanceUntilIdle).

@OptIn(ExperimentalCoroutinesApi::class)
class CuentaViewModelsTest : StringSpec({

    class Entorno(val scope: TestScope) {
        val dao = FakeDao()
        val api = mockk<UsuariosApi>()
        val avisos = mockk<ServicioAvisos>(relaxed = true)
        val foto = mockk<ServicioFoto>(relaxed = true).also { coEvery { it.cargar(any()) } returns null }
        val repo = MPazRepository(dao, mockk<Preferencias>(relaxed = true), usuariosApi = api)
        fun avanzar() = scope.advanceUntilIdle()
    }

    fun caso(cuerpo: suspend Entorno.() -> Unit) {
        Dispatchers.setMain(StandardTestDispatcher())
        try {
            runTest {
                val e = Entorno(this)
                DatosIniciales.cargarSiEstaVacia(e.dao)
                e.cuerpo()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    fun errorHttp(codigo: Int, mensaje: String) = HttpException(
        Response.error<Any>(codigo, """{"mensaje":"$mensaje"}""".toResponseBody("application/json".toMediaType()))
    )

    // ---------- Registro ----------

    "registro con datos inválidos marca cada campo y no llama al servidor" {
        caso {
            val vm = RegistroViewModel(repo)
            vm.onUsuario("Ab")
            vm.onCorreo("correo-malo")
            vm.registrar()
            avanzar()

            vm.estado.value.errores.keys shouldContainAll listOf(
                CampoUsuario.USUARIO, CampoUsuario.NOMBRE, CampoUsuario.CORREO, CampoUsuario.PIN, CampoUsuario.CONFIRMACION
            )
            coVerify(exactly = 0) { api.registrar(any()) }
        }
    }

    "si los PIN no coinciden se muestra el error en la confirmación" {
        caso {
            val vm = RegistroViewModel(repo)
            vm.onPin("1234")
            vm.onConfirmacion("4321")
            vm.estado.value.errores[CampoUsuario.CONFIRMACION] shouldBe "Los PIN no coinciden"
        }
    }

    "registro correcto queda registrado; si el usuario existe se muestra el mensaje del servidor" {
        caso {
            coEvery { api.registrar(match { it.usuario == "est03" }) } returns
                UsuarioDto(6, "est03", "Estudiante 03", "est03@mpaz.cl", Rol.ESTUDIANTE, true)
            coEvery { api.registrar(match { it.usuario == "est01" }) } throws errorHttp(409, "El usuario ya existe")

            val ok = RegistroViewModel(repo).apply {
                onUsuario("est03"); onNombre("Estudiante 03"); onCorreo("est03@mpaz.cl"); onPin("2222"); onConfirmacion("2222")
                registrar()
            }
            val repetido = RegistroViewModel(repo).apply {
                onUsuario("est01"); onNombre("Otro"); onCorreo("otro@mpaz.cl"); onPin("2222"); onConfirmacion("2222")
                registrar()
            }
            avanzar()

            ok.estado.value.registrado shouldBe true
            repetido.estado.value.errorGeneral shouldBe "El usuario ya existe"
        }
    }

    // ---------- Recuperar PIN ----------

    "pedir el código pasa al paso 2 y lo avisa con una notificación (recurso nativo)" {
        caso {
            coEvery { api.recuperar(any()) } returns RecuperacionDto("Código enviado", "654321", 0L)
            val vm = RecuperarViewModel(repo, avisos)
            vm.onUsuario("est01")
            vm.onCorreo("est01@mpaz.cl")
            vm.pedirCodigo()
            avanzar()

            vm.estado.value.paso shouldBe 2
            verify { avisos.mostrar(any(), match { it.contains("654321") }) }
        }
    }

    "un código con letras no se envía al servidor" {
        caso {
            val vm = RecuperarViewModel(repo, avisos)
            vm.onUsuario("est01")
            vm.onCodigo("12ab")
            vm.onPin("4321")
            vm.onConfirmacion("4321")
            vm.restablecer()
            avanzar()

            vm.estado.value.errores shouldContainKey CampoUsuario.CODIGO
            coVerify(exactly = 0) { api.restablecer(any()) }
        }
    }

    // ---------- Perfil ----------

    "el perfil exige el PIN actual y, con él, guarda los cambios" {
        caso {
            val docente = UsuarioDto(2, "docente01", "Docente 3.º A", "docente01@mpaz.cl", Rol.DOCENTE, true)
            coEvery { api.login(any()) } returns docente
            coEvery { api.listar() } returns listOf(docente)
            coEvery { api.perfil(2, any()) } returns UsuarioDto(2, "docente01", "Docente 3.º B", "docente01@mpaz.cl", Rol.DOCENTE, true)
            repo.iniciarSesion("docente01", "1234")

            val vm = PerfilViewModel(repo, foto)
            vm.onNombre("Docente 3.º B")
            vm.guardar()
            vm.estado.value.errores shouldContainKey CampoUsuario.PIN_ACTUAL

            vm.onPinActual("1234")
            vm.guardar()
            avanzar()
            vm.estado.value.mensaje shouldBe "✓ Perfil actualizado"
            repo.usuarioActual?.nombre shouldBe "Docente 3.º B"
        }
    }

    // ---------- Administrador ----------

    "el administrador no puede crear un usuario sin PIN, pero al editar el PIN es opcional" {
        caso {
            val vm = AdminViewModel(repo)
            vm.nuevo()
            vm.onUsuario("utp02"); vm.onNombre("UTP 2"); vm.onCorreo("utp02@mpaz.cl"); vm.onRol(Rol.UTP)
            vm.guardar()
            vm.form.value?.errores?.get(CampoUsuario.PIN) shouldBe "Escribe tu PIN"

            AdminViewModel.validar(vm.form.value!!.copy(id = 7, pin = "")).isEmpty() shouldBe true
        }
    }

    "al crear un usuario se cierra el formulario y se avisa" {
        caso {
            coEvery { api.crear(any()) } returns UsuarioDto(7, "utp02", "UTP 2", "utp02@mpaz.cl", Rol.UTP, true)
            val vm = AdminViewModel(repo)
            vm.nuevo()
            vm.onUsuario("utp02"); vm.onNombre("UTP 2"); vm.onCorreo("utp02@mpaz.cl"); vm.onRol(Rol.UTP); vm.onPin("1234")
            vm.guardar()
            avanzar()

            vm.form.value.shouldBeNull()
            vm.mensaje.value shouldBe "✓ Usuario utp02 creado"
            dao.buscarUsuario("utp02", "1234")?.rol shouldBe Rol.UTP
        }
    }
})
