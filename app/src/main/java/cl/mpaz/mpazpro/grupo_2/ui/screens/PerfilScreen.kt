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
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.mpaz.mpazpro.grupo_2.di.AppViewModelFactory
import cl.mpaz.mpazpro.grupo_2.domain.model.CampoUsuario
import cl.mpaz.mpazpro.grupo_2.ui.components.AvatarCamara
import cl.mpaz.mpazpro.grupo_2.ui.components.BarraSuperior
import cl.mpaz.mpazpro.grupo_2.ui.components.BotonPrincipal
import cl.mpaz.mpazpro.grupo_2.ui.components.CampoValidado
import cl.mpaz.mpazpro.grupo_2.ui.theme.Verde
import cl.mpaz.mpazpro.grupo_2.ui.viewmodels.PerfilViewModel

// "Mi perfil" (los 4 roles): foto con la cámara, nombre, correo y cambio de PIN.

@Composable
fun PerfilScreen(
    onVolver: () -> Unit,
    viewModel: PerfilViewModel = viewModel(factory = AppViewModelFactory.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val foto by viewModel.foto.collectAsStateWithLifecycle()

    Scaffold(topBar = { BarraSuperior("Mi perfil", onVolver = onVolver) }) { innerPadding ->
        Column(
            Modifier.padding(innerPadding).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarCamara(foto = foto, onFoto = viewModel::guardarFoto)
            Text("@${estado.usuario} · ${estado.rol?.name ?: ""}", style = MaterialTheme.typography.titleMedium)

            Card(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampoValidado(estado.nombre, viewModel::onNombre, "Nombre", Icons.Filled.Badge,
                        estado.errores[CampoUsuario.NOMBRE])
                    CampoValidado(estado.correo, viewModel::onCorreo, "Correo", Icons.Filled.Email,
                        estado.errores[CampoUsuario.CORREO])
                    CampoValidado(estado.pinNuevo, viewModel::onPinNuevo, "PIN nuevo (opcional)", Icons.Filled.LockReset,
                        estado.errores[CampoUsuario.PIN], esPin = true)
                    CampoValidado(estado.pinActual, viewModel::onPinActual, "PIN actual (para confirmar)", Icons.Filled.Lock,
                        estado.errores[CampoUsuario.PIN_ACTUAL], esPin = true)

                    AnimatedVisibility(visible = estado.mensaje != null) {
                        Text(estado.mensaje ?: "", color = Verde)
                    }
                    AnimatedVisibility(visible = estado.errorGeneral != null) {
                        Text("⚠ ${estado.errorGeneral ?: ""}", color = MaterialTheme.colorScheme.error)
                    }
                    BotonPrincipal("Guardar cambios", viewModel::guardar, cargando = estado.cargando)
                }
            }
        }
    }
}
