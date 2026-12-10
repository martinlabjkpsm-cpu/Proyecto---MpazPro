package cl.mpaz.mpazpro.grupo_2.ui.screens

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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.mpaz.mpazpro.grupo_2.di.AppViewModelFactory
import cl.mpaz.mpazpro.grupo_2.domain.model.CampoUsuario
import cl.mpaz.mpazpro.grupo_2.ui.components.BarraSuperior
import cl.mpaz.mpazpro.grupo_2.ui.components.BotonPrincipal
import cl.mpaz.mpazpro.grupo_2.ui.components.CampoValidado
import cl.mpaz.mpazpro.grupo_2.ui.viewmodels.RegistroViewModel

// Formulario de registro: 5 campos con ícono, mensaje y color de error (CampoValidado).
// La validación vive en RegistroViewModel + Validaciones, no en la pantalla.

@Composable
fun RegistroScreen(
    onVolver: () -> Unit,
    onRegistrado: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = AppViewModelFactory.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    // Cuando el servidor confirma el registro, vuelve al login
    LaunchedEffect(estado.registrado) { if (estado.registrado) onRegistrado() }

    Scaffold(topBar = { BarraSuperior("Crear cuenta", onVolver = onVolver) }) { innerPadding ->
        Column(
            Modifier.padding(innerPadding).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Las cuentas nuevas son de estudiante. El administrador puede cambiar el rol.",
                style = MaterialTheme.typography.bodyMedium)
            Card(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoValidado(estado.usuario, viewModel::onUsuario, "Usuario (minúsculas y números)", Icons.Filled.Person,
                        estado.errores[CampoUsuario.USUARIO])
                    CampoValidado(estado.nombre, viewModel::onNombre, "Nombre completo", Icons.Filled.Badge,
                        estado.errores[CampoUsuario.NOMBRE])
                    CampoValidado(estado.correo, viewModel::onCorreo, "Correo", Icons.Filled.Email,
                        estado.errores[CampoUsuario.CORREO])
                    CampoValidado(estado.pin, viewModel::onPin, "PIN (4 números)", Icons.Filled.Lock,
                        estado.errores[CampoUsuario.PIN], esPin = true)
                    CampoValidado(estado.confirmacion, viewModel::onConfirmacion, "Repite el PIN", Icons.Filled.Lock,
                        estado.errores[CampoUsuario.CONFIRMACION], esPin = true)

                    AnimatedVisibility(visible = estado.errorGeneral != null) {
                        Text("⚠ ${estado.errorGeneral ?: ""}", color = MaterialTheme.colorScheme.error)
                    }
                    BotonPrincipal("Crear cuenta", viewModel::registrar, cargando = estado.cargando)
                }
            }
        }
    }
}
