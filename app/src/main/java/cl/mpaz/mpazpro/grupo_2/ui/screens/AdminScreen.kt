package cl.mpaz.mpazpro.grupo_2.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.mpaz.mpazpro.grupo_2.data.local.UsuarioEntity
import cl.mpaz.mpazpro.grupo_2.di.AppViewModelFactory
import cl.mpaz.mpazpro.grupo_2.domain.model.CampoUsuario
import cl.mpaz.mpazpro.grupo_2.domain.model.Rol
import cl.mpaz.mpazpro.grupo_2.ui.components.BarraSuperior
import cl.mpaz.mpazpro.grupo_2.ui.components.BotonPrincipal
import cl.mpaz.mpazpro.grupo_2.ui.components.CampoValidado
import cl.mpaz.mpazpro.grupo_2.ui.components.EtiquetaEstado
import cl.mpaz.mpazpro.grupo_2.ui.theme.Rojo
import cl.mpaz.mpazpro.grupo_2.ui.viewmodels.AdminViewModel

// Rol ADMINISTRADOR: lista de usuarios (LazyColumn de Card) con crear, editar, desactivar y eliminar.
// Cada acción va a ms-usuarios (POST, PUT, DELETE) y la lista se actualiza sola desde Room.

@Composable
fun AdminScreen(
    onSalir: () -> Unit,
    onPerfil: () -> Unit,
    viewModel: AdminViewModel = viewModel(factory = AppViewModelFactory.Factory)
) {
    LaunchedEffect(Unit) { viewModel.refrescar() }
    val usuarios by viewModel.usuarios.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    var porEliminar by remember { mutableStateOf<UsuarioEntity?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(mensaje) {
        mensaje?.let { snackbar.showSnackbar(it); viewModel.mensajeMostrado() }
    }

    Scaffold(
        topBar = { BarraSuperior("Administración · ${viewModel.nombre}", onSalir = { viewModel.cerrarSesion(); onSalir() }, onPerfil = onPerfil) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = viewModel::nuevo, icon = { Icon(Icons.Filled.PersonAdd, null) }, text = { Text("Nuevo usuario") })
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { innerPadding ->
        LazyColumn(
            Modifier.padding(innerPadding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text("${usuarios.size} usuarios", style = MaterialTheme.typography.titleMedium) }
            items(usuarios, key = { it.id }) { u ->
                TarjetaUsuario(
                    u = u,
                    esYo = u.id == viewModel.miId,
                    onEditar = { viewModel.editar(u) },
                    onEliminar = { porEliminar = u },
                    modifier = Modifier.animateItem()   // animación al agregar, quitar o reordenar
                )
            }
        }
    }

    form?.let { FormularioUsuario(viewModel) }

    porEliminar?.let { u ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("¿Eliminar a ${u.usuario}?") },
            text = { Text("Se borrará la cuenta del servidor. Esta acción no se puede deshacer.") },
            confirmButton = { TextButton(onClick = { viewModel.eliminar(u); porEliminar = null }) { Text("Eliminar", color = Rojo) } },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun TarjetaUsuario(u: UsuarioEntity, esYo: Boolean, onEditar: () -> Unit, onEliminar: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(u.nombre, style = MaterialTheme.typography.titleMedium)
                Text("@${u.usuario} · ${u.correo}", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EtiquetaEstado(u.rol.name, MaterialTheme.colorScheme.primary)
                    if (!u.activo) EtiquetaEstado("Desactivado", Rojo)
                }
            }
            IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar ${u.usuario}") }
            // Nadie se elimina a sí mismo
            if (!esYo) IconButton(onClick = onEliminar) { Icon(Icons.Filled.Delete, contentDescription = "Eliminar ${u.usuario}", tint = Rojo) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormularioUsuario(viewModel: AdminViewModel) {
    val f by viewModel.form.collectAsStateWithLifecycle()
    val form = f ?: return
    AlertDialog(
        onDismissRequest = viewModel::cerrarFormulario,
        title = { Text(if (form.id == 0) "Nuevo usuario" else "Editar ${form.usuario}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoValidado(form.usuario, viewModel::onUsuario, "Usuario", Icons.Filled.Person, form.errores[CampoUsuario.USUARIO])
                CampoValidado(form.nombre, viewModel::onNombre, "Nombre", Icons.Filled.Badge, form.errores[CampoUsuario.NOMBRE])
                CampoValidado(form.correo, viewModel::onCorreo, "Correo", Icons.Filled.Email, form.errores[CampoUsuario.CORREO])
                CampoValidado(form.pin, viewModel::onPin, if (form.id == 0) "PIN (4 números)" else "PIN nuevo (vacío = no cambiar)",
                    Icons.Filled.Lock, form.errores[CampoUsuario.PIN], esPin = true)
                Text("Rol", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Rol.entries.forEach { rol ->
                        FilterChip(selected = form.rol == rol, onClick = { viewModel.onRol(rol) }, label = { Text(rol.name) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cuenta activa", Modifier.weight(1f))
                    Switch(checked = form.activo, onCheckedChange = viewModel::onActivo)
                }
                AnimatedVisibility(visible = form.errorGeneral != null) {
                    Text("⚠ ${form.errorGeneral ?: ""}", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { BotonPrincipal("Guardar", viewModel::guardar, cargando = form.cargando) },
        dismissButton = { TextButton(onClick = viewModel::cerrarFormulario) { Text("Cancelar") } }
    )
}
