package com.example.listamercado

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listamercado.ui.theme.ListaMercadoTheme

// Modelo de datos actualizado
data class Producto(
    val id: Int,
    val nombre: String,
    var cantidad: Int = 1,
    var estaSeleccionado: Boolean = false,
    var comprado: Boolean = false // Nuevo campo para tachar
)

enum class Pantalla { EDITOR, RESUMEN }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ListaMercadoTheme {
                AppNavegacion()
            }
        }
    }
}

@Composable
fun AppNavegacion() {
    var pantallaActual by remember { mutableStateOf(Pantalla.EDITOR) }
    var listaProductos by remember { mutableStateOf(listOf<Producto>()) }
    var idCounter by remember { mutableIntStateOf(0) }

    when (pantallaActual) {
        Pantalla.EDITOR -> {
            PantallaEdicion(
                productos = listaProductos,
                onAdd = { nombre ->
                    listaProductos = listaProductos + Producto(idCounter++, nombre)
                },
                onDelete = { id -> listaProductos = listaProductos.filter { it.id != id } },
                onToggle = { id, check ->
                    listaProductos = listaProductos.map { if (it.id == id) it.copy(estaSeleccionado = check) else it }
                },
                onUpdateCant = { id, delta ->
                    listaProductos = listaProductos.map {
                        if (it.id == id && (it.cantidad + delta) > 0) it.copy(cantidad = it.cantidad + delta) else it
                    }
                },
                onGenerar = { pantallaActual = Pantalla.RESUMEN }
            )
        }
        Pantalla.RESUMEN -> {
            PantallaResumen(
                // Solo pasamos los que se seleccionaron en la edición
                productosSeleccionados = listaProductos.filter { it.estaSeleccionado },
                onVolver = { pantallaActual = Pantalla.EDITOR },
                onCompradoToggle = { id ->
                    listaProductos = listaProductos.map {
                        if (it.id == id) it.copy(comprado = !it.comprado) else it
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaEdicion(
    productos: List<Producto>,
    onAdd: (String) -> Unit,
    onDelete: (Int) -> Unit,
    onToggle: (Int, Boolean) -> Unit,
    onUpdateCant: (Int, Int) -> Unit,
    onGenerar: () -> Unit
) {
    var nuevoNombre by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Editor de Lista") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onGenerar) {
                Icon(Icons.Default.Check, null)
                Spacer(Modifier.width(8.dp))
                Text("Ir a Comprar")
            }
        }
    ) { p ->
        Column(modifier = Modifier.padding(p).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = nuevoNombre,
                    onValueChange = { nuevoNombre = it },
                    label = { Text("¿Qué falta comprar?") },
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { if(nuevoNombre.isNotBlank()){ onAdd(nuevoNombre); nuevoNombre="" } }) {
                    Icon(Icons.Default.Add, "Agregar")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn {
                items(productos, key = { it.id }) { prod ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = prod.estaSeleccionado, onCheckedChange = { onToggle(prod.id, it) })
                            Column(Modifier.weight(1f)) {
                                Text(prod.nombre, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { onUpdateCant(prod.id, -1) }) { Text("-") }
                                    Text("${prod.cantidad}")
                                    TextButton(onClick = { onUpdateCant(prod.id, 1) }) { Text("+") }
                                }
                            }
                            IconButton(onClick = { onDelete(prod.id) }) {
                                Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaResumen(
    productosSeleccionados: List<Producto>,
    onVolver: () -> Unit,
    onCompradoToggle: (Int) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lista de Mandado") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Regresar")
                    }
                }
            )
        }
    ) { p ->
        if (productosSeleccionados.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("No hay nada seleccionado.")
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(p).padding(16.dp)) {
                item {
                    Text("Toca el producto para tacharlo:", fontSize = 14.sp, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(8.dp))
                }
                items(productosSeleccionados, key = { it.id }) { prod ->
                    ListItem(
                        modifier = Modifier.clickable { onCompradoToggle(prod.id) },
                        headlineContent = {
                            Text(
                                text = prod.nombre,
                                fontSize = 18.sp,
                                // AQUÍ ESTÁ LA MAGIA DEL TACHADO
                                textDecoration = if (prod.comprado) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (prod.comprado) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        leadingContent = {
                            // Cambia el icono si ya está comprado
                            Icon(
                                if (prod.comprado) Icons.Default.Check else Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = if (prod.comprado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        },
                        trailingContent = {
                            Text("Cant: ${prod.cantidad}", fontWeight = FontWeight.Bold)
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}