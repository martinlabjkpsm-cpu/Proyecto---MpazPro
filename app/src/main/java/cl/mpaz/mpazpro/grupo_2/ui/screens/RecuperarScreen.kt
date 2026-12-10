package cl.mpaz.mpazpro.grupo_2.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.mpaz.mpazpro.grupo_2.di.AppViewModelFactory
import cl.mpaz.mpazpro.grupo_2.domain.model.CampoUsuario
import cl.mpaz.mpazpro.grupo_2.ui.components.BarraSuperior
import cl.mpaz.mpazpro.grupo_2.ui.components.BotonPrincipal
import cl.mpaz.mpazpro.grupo_2.ui.components.CampoValidado
import cl.mpaz.mpazpro.grupo_2.ui.theme.AmarilloPista
import cl.mpaz.mpazpro.grupo_2.ui.theme.Verde
import cl.mpaz.mpazpro.grupo_2.ui.viewmodels.RecuperarViewModel

// Recuperar el PIN en 2 pasos. El código llega como notificación (recurso nativo, permiso POST_NOTIFICATIONS).
// Si el usuario no da el permiso, el código se muestra en pantalla para no dejarlo bloqueado.

@Composable
fun RecuperarScreen(
    onVolver: () -> Unit,
    viewModel: RecuperarViewModel = viewModel(factory = AppViewModelFactory.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current

    fun tienePermiso() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    // Pide el permiso de notificaciones y, con o sin él, solicita el código
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.pedirCodigo() }
    val enviarCodigo = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !tienePermiso()) {
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else viewModel.pedirCodigo()
    }

    Scaffold(topBar = { BarraSuperior("Recuperar PIN", onVolver = onVolver) }) { innerPadding ->
        Column(
            Modifier.padding(innerPadding).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                // Transición animada entre el paso 1 y el paso 2
                AnimatedContent(targetState = if (estado.listo) 3 else estado.paso, label = "pasoRecuperacion") { paso ->
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (paso) {
                            1 -> {
                                Text("Paso 1 de 2 · Escribe tu usuario y el correo de tu cuenta", style = MaterialTheme.typography.titleMedium)
                                CampoValidado(estado.usuario, viewModel::onUsuario, "Usuario", Icons.Filled.Person,
                                    estado.errores[CampoUsuario.USUARIO])
                                CampoValidado(estado.correo, viewModel::onCorreo, "Correo", Icons.Filled.Email,
                                    estado.errores[CampoUsuario.CORREO])
                                BotonPrincipal("Enviar código", enviarCodigo, cargando = estado.cargando)
                            }
                            2 -> {
                                Text("Paso 2 de 2 · Revisa tus notificaciones", style = MaterialTheme.typography.titleMedium)
                                if (!tienePermiso() && estado.codigoEnviado != null) {
                                    Card(colors = CardDefaults.cardColors(containerColor = AmarilloPista)) {
                                        Text("📩 Simulación de correo: tu código es ${estado.codigoEnviado}", Modifier.padding(12.dp))
                                    }
                                }
                                CampoValidado(estado.codigo, viewModel::onCodigo, "Código de 6 números", Icons.Filled.Password,
                                    estado.errores[CampoUsuario.CODIGO], soloNumeros = true)
                                CampoValidado(estado.pin, viewModel::onPin, "PIN nuevo", Icons.Filled.Lock,
                                    estado.errores[CampoUsuario.PIN], esPin = true)
                                CampoValidado(estado.confirmacion, viewModel::onConfirmacion, "Repite el PIN nuevo", Icons.Filled.Lock,
                                    estado.errores[CampoUsuario.CONFIRMACION], esPin = true)
                                BotonPrincipal("Cambiar PIN", viewModel::restablecer, cargando = estado.cargando)
                                TextButton(onClick = viewModel::volverAlPaso1) { Text("Pedir otro código") }
                            }
                            else -> {
                                Text("✓ Tu PIN se cambió correctamente", color = Verde, style = MaterialTheme.typography.titleMedium)
                                BotonPrincipal("Volver a iniciar sesión", onVolver)
                            }
                        }
                        AnimatedVisibility(visible = estado.errorGeneral != null) {
                            Text("⚠ ${estado.errorGeneral ?: ""}", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
