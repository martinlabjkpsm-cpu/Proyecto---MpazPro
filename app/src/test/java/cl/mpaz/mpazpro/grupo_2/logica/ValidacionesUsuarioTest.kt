package cl.mpaz.mpazpro.grupo_2.logica

import cl.mpaz.mpazpro.grupo_2.utils.Validaciones
import io.kotest.core.spec.style.StringSpec
import io.kotest.data.forAll
import io.kotest.data.row
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

// Validaciones de los formularios de cuenta (registro, recuperación, perfil y administrador).
// Viven fuera de la UI, por eso se prueban sin pantalla. Herramienta: Kotest con tablas de datos.

class ValidacionesUsuarioTest : StringSpec({

    "nombre: obligatorio, entre 3 y 60 caracteres" {
        Validaciones.nombre("") shouldBe "Escribe el nombre"
        Validaciones.nombre("Al") shouldBe "Mínimo 3 caracteres"
        Validaciones.nombre("a".repeat(61)) shouldBe "Máximo 60 caracteres"
        Validaciones.nombre("Estudiante 03").shouldBeNull()
    }

    "correo: debe tener formato válido" {
        forAll(
            row("", "Escribe el correo"),
            row("est01", "Correo no válido (ej: nombre@mpaz.cl)"),
            row("est01@", "Correo no válido (ej: nombre@mpaz.cl)"),
            row("est01@mpaz", "Correo no válido (ej: nombre@mpaz.cl)"),
            row("est01@mpaz.cl", null),
            row("rocio.saez@duocuc.cl", null)
        ) { correo, esperado -> Validaciones.correo(correo) shouldBe esperado }
    }

    "confirmar PIN: debe coincidir" {
        Validaciones.confirmarPin("1234", "").shouldBe("Repite el PIN")
        Validaciones.confirmarPin("1234", "4321") shouldBe "Los PIN no coinciden"
        Validaciones.confirmarPin("1234", "1234").shouldBeNull()
    }

    "PIN opcional: vacío es válido, si se escribe debe tener 4 números" {
        Validaciones.pinOpcional("").shouldBeNull()
        Validaciones.pinOpcional("12") shouldBe "El PIN tiene 4 números"
        Validaciones.pinOpcional("2222").shouldBeNull()
    }

    "código de recuperación: 6 números" {
        Validaciones.codigo("") shouldBe "Escribe el código que te llegó"
        Validaciones.codigo("12345") shouldBe "El código tiene 6 números"
        Validaciones.codigo("12a456") shouldBe "El código tiene 6 números"
        Validaciones.codigo("123456").shouldBeNull()
    }
})
