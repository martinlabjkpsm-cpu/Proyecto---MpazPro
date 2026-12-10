package cl.mpaz.mpazpro.grupo_2.domain.model

import cl.mpaz.mpazpro.grupo_2.data.local.PreguntaEntity

// Formulario Login
data class LoginEstado(
    val usuario: String = "",
    val pin: String = "",
    val recordar: Boolean = false,
    val errorUsuario: String? = null,
    val errorPin: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val rolIngresado: Rol? = null
)

// Formulario Asignar actividad (docente)
data class AsignarEstado(
    val intentos: String = "",
    val asignado: Boolean = true,
    val errorIntentos: String? = null,
    val guardado: Boolean = false
)

// Formulario  Revisión UTP (aprobar o rechazar)
data class RevisionEstado(
    val contenidoId: Int? = null,
    val observacion: String = "",
    val errorObservacion: String? = null,
    val preguntas: List<PreguntaEntity> = emptyList(),   // la UTP revisa también las preguntas
    val errorAprobacion: String? = null                   // no se aprueba un contenido incompleto
)

// Formulario  Responder una pregunta (estudiante)
data class ActividadEstado(
    val indice: Int = 0,
    val seleccion: Int? = null,
    val errorSeleccion: String? = null,
    val comprobada: Boolean = false,
    val respuestas: List<Int> = emptyList(),
    val terminada: Boolean = false,
    val correctas: Int = 0,
    val revision: List<RevisionPregunta> = emptyList(),   // respuestas para revisar al terminar
    val mostrarCorrectas: Boolean = true,                  // si se revela la alternativa correcta
    val intentosRestantes: Int? = null                     // solo en la prueba final
)

// Formulario Validación del informe (docente)
data class ValidacionEstado(
    val comentario: String = "",
    val revisado: Boolean = false,
    val errorComentario: String? = null,
    val errorRevisado: String? = null,
    val validado: Boolean = false,
    val fechaValidacion: Long? = null,        // cuándo se validó
    val intentosNuevos: Int = 0,              // intentos llegados después de validar
    val mensajeExportacion: String? = null    // resultado de la descarga CSV
)

// Formulario Contenido (docente propone o corrige un objetivo)
enum class CampoContenido { ASIGNATURA, UNIDAD, EJE, CODIGO, OBJETIVO, EXPLICACION, EJEMPLO, RECURSO }

data class ContenidoFormEstado(
    val id: Int = 0,
    val asignatura: String = "",
    val unidad: String = "",
    val eje: String = "",
    val codigoOa: String = "",
    val objetivo: String = "",
    val explicacion: String = "",
    val ejemplo: String = "",
    val recurso: String = "",
    val estado: Estado = Estado.PENDIENTE,
    val observacionUtp: String = "",
    val errores: Map<CampoContenido, String> = emptyMap(),
    val errorPreguntas: String? = null,
    val guardado: Boolean = false
)

// Formulario Pregunta (desafío o prueba final de un objetivo)
enum class CampoPregunta { ENUNCIADO, OPCION_A, OPCION_B, OPCION_C, CORRECTA, AYUDA }

data class PreguntaFormEstado(
    val tipo: TipoActividad = TipoActividad.DESAFIO,
    val enunciado: String = "",
    val opcionA: String = "",
    val opcionB: String = "",
    val opcionC: String = "",
    val correcta: Int? = null,
    val dificultad: Int = 1,
    val ayuda: String = "",
    val intentado: Boolean = false,          // los errores se muestran después del primer "Agregar"
    val errores: Map<CampoPregunta, String> = emptyMap()
)

// ---------- Usuarios: registro, recuperación, perfil y administración ----------

enum class CampoUsuario { USUARIO, NOMBRE, CORREO, PIN, CONFIRMACION, PIN_ACTUAL, CODIGO }

/** Agrega o quita el error de un campo (null = el campo quedó correcto). */
fun Map<CampoUsuario, String>.conError(campo: CampoUsuario, error: String?): Map<CampoUsuario, String> =
    if (error == null) this - campo else this + (campo to error)

data class RegistroEstado(
    val usuario: String = "",
    val nombre: String = "",
    val correo: String = "",
    val pin: String = "",
    val confirmacion: String = "",
    val errores: Map<CampoUsuario, String> = emptyMap(),
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val registrado: Boolean = false
)

data class RecuperarEstado(
    val paso: Int = 1,                 // 1: pedir el código · 2: escribir el código y el PIN nuevo
    val usuario: String = "",
    val correo: String = "",
    val codigo: String = "",
    val pin: String = "",
    val confirmacion: String = "",
    val codigoEnviado: String? = null, // se muestra en pantalla si el teléfono no permite notificaciones
    val errores: Map<CampoUsuario, String> = emptyMap(),
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val listo: Boolean = false
)

data class PerfilEstado(
    val usuario: String = "",
    val rol: Rol? = null,
    val nombre: String = "",
    val correo: String = "",
    val pinActual: String = "",
    val pinNuevo: String = "",
    val errores: Map<CampoUsuario, String> = emptyMap(),
    val mensaje: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false
)

data class UsuarioFormEstado(
    val id: Int = 0,                   // 0 = usuario nuevo
    val usuario: String = "",
    val nombre: String = "",
    val correo: String = "",
    val rol: Rol = Rol.ESTUDIANTE,
    val pin: String = "",              // al editar, vacío = no cambiar
    val activo: Boolean = true,
    val errores: Map<CampoUsuario, String> = emptyMap(),
    val errorGeneral: String? = null,
    val cargando: Boolean = false
)
