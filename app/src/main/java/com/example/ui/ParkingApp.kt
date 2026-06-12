package com.example.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RecordEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedWriter
import java.io.OutputStreamWriter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParkingApp(viewModel: ParkingViewModel) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsState()
    val allRecords by viewModel.allRecords.collectAsState()
    val stats by viewModel.stats.collectAsState()

    // Export launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            exportToCsv(context, uri, allRecords)
        } else {
            Toast.makeText(context, "Exportación cancelada", Toast.LENGTH_SHORT).show()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val screen = currentScreen) {
            is Screen.Main -> {
                MainScreen(
                    viewModel = viewModel,
                    stats = stats,
                    allRecords = allRecords,
                    onExport = {
                        if (allRecords.isEmpty()) {
                            Toast.makeText(context, "No hay datos para exportar", Toast.LENGTH_SHORT).show()
                        } else {
                            val defaultName = "parking_y_locales_${System.currentTimeMillis() / 1000}.csv"
                            exportLauncher.launch(defaultName)
                        }
                    },
                    onAddRecord = {
                        viewModel.navigateTo(Screen.AddEdit(null))
                    }
                )
            }
            is Screen.AddEdit -> {
                AddEditScreen(
                    recordId = screen.recordId,
                    viewModel = viewModel,
                    allRecords = allRecords,
                    onBack = {
                        viewModel.navigateTo(Screen.Main)
                    }
                )
            }
        }
    }
}

@Composable
fun MainScreen(
    viewModel: ParkingViewModel,
    stats: Stats,
    allRecords: List<RecordEntity>,
    onExport: () -> Unit,
    onAddRecord: () -> Unit
) {
    val parkingQuery by viewModel.parkingQuery.collectAsState()
    val localQuery by viewModel.localQuery.collectAsState()
    val maintenanceQuery by viewModel.maintenanceQuery.collectAsState()

    val parkingResults by viewModel.parkingResults.collectAsState()
    val localResults by viewModel.localResults.collectAsState()
    val maintenanceResults by viewModel.maintenanceResults.collectAsState()

    var showDeleteConfirmDialogForRecord by remember { mutableStateOf<RecordEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddRecord,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier
                    .padding(16.dp)
                    .testTag("add_record_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Agregar Registro Nuevo",
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Añadir", fontWeight = FontWeight.Bold)
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gestión de Parking",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = "PANEL DE CONTROL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = onExport,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFF064E3B), // Dark green background matching emerald theme
                        contentColor = Color(0xFFA7F3D0)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("export_excel_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Exportar a Excel",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Exportar",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Outer scroll for the dashboard sections
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                // Section 1: Dashboard Counter Statistics
                item {
                    Text(
                        text = "Resumen de Registros",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatCard(
                            title = "Aptos. Añadidos",
                            count = stats.apartmentsCount,
                            color = Color(0xFF60A5FA), // Light Blue
                            icon = Icons.Default.Home,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "Locales Añadidos",
                            count = stats.localsCount,
                            color = Color(0xFF34D399), // Emerald
                            icon = Icons.Default.ShoppingCart,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            title = "En Mant.",
                            count = stats.maintenanceCount,
                            color = Color(0xFFFBBF24), // Amber
                            icon = Icons.Default.Build,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Section 2: Three Independent Searchers
                item {
                    Text(
                        text = "Búsqueda de Registros",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                    Text(
                        text = "Filtros e identificadores independientes por sección",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                // Searcher 1: parking/Apartamento
                item {
                    SearchSection(
                        query = parkingQuery,
                        onQueryChange = { viewModel.setParkingQuery(it) },
                        label = "Buscador de Aparcamiento",
                        placeholder = "Ingrese número de parking...",
                        testTag = "search_parking",
                        badgeBackground = Color(0xFF60A5FA), // Elegant Light Blue
                        badgeText = "Aparcamientos"
                    )
                }

                if (parkingQuery.isNotBlank()) {
                    if (parkingResults.isEmpty()) {
                        item {
                            EmptySearchResultPrompt(query = parkingQuery, category = "Aparcamiento")
                        }
                    } else {
                        items(parkingResults, key = { it.id }) { record ->
                            RecordDetailCard(
                                record = record,
                                onEdit = { viewModel.navigateTo(Screen.AddEdit(record.id)) },
                                onDelete = { showDeleteConfirmDialogForRecord = record }
                            )
                        }
                    }
                }

                // Searcher 2: Locales
                item {
                    SearchSection(
                        query = localQuery,
                        onQueryChange = { viewModel.setLocalQuery(it) },
                        label = "Buscador de Local",
                        placeholder = "Ingrese número de local...",
                        testTag = "search_local",
                        badgeBackground = Color(0xFF34D399), // Elegant Emerald Green
                        badgeText = "Locales"
                    )
                }

                if (localQuery.isNotBlank()) {
                    if (localResults.isEmpty()) {
                        item {
                            EmptySearchResultPrompt(query = localQuery, category = "Local")
                        }
                    } else {
                        items(localResults, key = { it.id }) { record ->
                            RecordDetailCard(
                                record = record,
                                onEdit = { viewModel.navigateTo(Screen.AddEdit(record.id)) },
                                onDelete = { showDeleteConfirmDialogForRecord = record }
                            )
                        }
                    }
                }

                // Searcher 3: Mantenimiento
                item {
                    SearchSection(
                        query = maintenanceQuery,
                        onQueryChange = { viewModel.setMaintenanceQuery(it) },
                        label = "Buscador de Mantenimiento",
                        placeholder = "Ingrese número de mantenimiento...",
                        testTag = "search_maintenance",
                        badgeBackground = Color(0xFFFBBF24), // Elegant Amber Yellow
                        badgeText = "Mantenimiento"
                    )
                }

                if (maintenanceQuery.isNotBlank()) {
                    if (maintenanceResults.isEmpty()) {
                        item {
                            EmptySearchResultPrompt(query = maintenanceQuery, category = "Mantenimiento")
                        }
                    } else {
                        items(maintenanceResults, key = { it.id }) { record ->
                            RecordDetailCard(
                                record = record,
                                onEdit = { viewModel.navigateTo(Screen.AddEdit(record.id)) },
                                onDelete = { showDeleteConfirmDialogForRecord = record }
                            )
                        }
                    }
                }

                // Default info / display list of recent records when no search query is typed in
                if (parkingQuery.isBlank() && localQuery.isBlank() && maintenanceQuery.isBlank()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Escriba un número en los buscadores independientes de arriba para ver filtros específicos de registros.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (allRecords.isNotEmpty()) {
                        item {
                            Text(
                                text = "Historial Completo de Registros (${allRecords.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                        }

                        items(allRecords, key = { it.id }) { record ->
                            RecordDetailCard(
                                record = record,
                                onEdit = { viewModel.navigateTo(Screen.AddEdit(record.id)) },
                                onDelete = { showDeleteConfirmDialogForRecord = record }
                            )
                        }
                    } else {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No hay registros guardados en el sistema.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Use el botón 'Añadir' para registrar el primero.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Deletion confirmation Dialog
    if (showDeleteConfirmDialogForRecord != null) {
        val recordToDelete = showDeleteConfirmDialogForRecord!!
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialogForRecord = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Confirmar Eliminación")
                }
            },
            text = {
                Text(
                    text = "¿Está completamente seguro de eliminar el registro de ${recordToDelete.category} " +
                            "número '${recordToDelete.number}' de ${recordToDelete.fullName}? Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteRecord(recordToDelete)
                        showDeleteConfirmDialogForRecord = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Borrar", color = Color.White)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirmDialogForRecord = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun StatCard(
    title: String,
    count: Int,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.12f)
        ),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(color.copy(alpha = 0.2f), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = color,
                    fontSize = 24.sp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SearchSection(
    query: String,
    onQueryChange: (String) -> Unit,
    label: String,
    placeholder: String,
    testTag: String,
    badgeBackground: Color,
    badgeText: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Box(
                modifier = Modifier
                    .background(badgeBackground.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeBackground,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(placeholder) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Limpiar Búsqueda",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = badgeBackground,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp)
        )
    }
}

@Composable
fun EmptySearchResultPrompt(query: String, category: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "No se encontraron coincidencias para '$query' en $category.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordDetailCard(
    record: RecordEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val categoryColor = when (record.category) {
        "Aparcamiento" -> Color(0xFF60A5FA)
        "Local" -> Color(0xFF34D399)
        "Mantenimiento" -> Color(0xFFFBBF24)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("record_card_${record.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = categoryColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = categoryColor.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "ID #${record.category.take(1).uppercase()}-${record.number}",
                            style = MaterialTheme.typography.labelSmall,
                            color = categoryColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Subtype Badge
                val badgeColor = when (record.registrationType) {
                    "Propietario" -> Color(0xFF60A5FA)
                    "Inquilino" -> Color(0xFF34D399)
                    "En Mantenimiento" -> Color(0xFFFBBF24)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .background(
                            color = badgeColor.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = badgeColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = record.registrationType.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outline
            )

            // Contact Info
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoItemRow(
                    icon = Icons.Default.Person,
                    label = "Persona",
                    value = record.fullName,
                    valueColor = Color.White
                )
                InfoItemRow(
                    icon = Icons.Default.Phone,
                    label = "Contacto",
                    value = record.phoneNumber,
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                InfoItemRow(
                    icon = Icons.Default.Email,
                    label = "Correo Electrónico",
                    value = record.email,
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Llave Seguridad",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (record.securityKey) "✅ Sí" else "❌ No",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tipo Mando",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Mando ${record.remoteControlType}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // TT Lock Active and Modes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (record.ttLockActive) Icons.Default.CheckCircle else Icons.Default.Info,
                    contentDescription = null,
                    tint = if (record.ttLockActive) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Alta TT Lock: ",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (record.ttLockActive) "Registrado" else "No Registrado",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (record.ttLockActive) Color(0xFF34D399) else Color(0xFFEF4444),
                    fontWeight = FontWeight.Bold
                )
            }

            if (record.ttLockActive && record.ttLockModes.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Modos de Acceso TT Lock:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    record.ttLockModes.split(",").forEach { mode ->
                        if (mode.trim().isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = mode.trim(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outline
            )

            // Actions Block
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("edit_button_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Modificar",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onDelete,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF7F1D1D).copy(alpha = 0.6f),
                        contentColor = Color(0xFFFEE2E2)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("delete_button_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Eliminar",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun InfoItemRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    recordId: Long?,
    viewModel: ParkingViewModel,
    allRecords: List<RecordEntity>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isEditMode = recordId != null
    var recordToEdit = if (isEditMode) allRecords.find { it.id == recordId } else null

    // Form inputs state
    var selectedCategory by remember { mutableStateOf(recordToEdit?.category ?: "Aparcamiento") }
    var number by remember { mutableStateOf(recordToEdit?.number ?: "") }
    var selectedType by remember { mutableStateOf(recordToEdit?.registrationType ?: "Propietario") }
    var fullName by remember { mutableStateOf(recordToEdit?.fullName ?: "") }
    var phoneNumber by remember { mutableStateOf(recordToEdit?.phoneNumber ?: "") }
    var email by remember { mutableStateOf(recordToEdit?.email ?: "") }
    var securityKey by remember { mutableStateOf(recordToEdit?.securityKey ?: false) }
    var selectedRemoteControl by remember { mutableStateOf(recordToEdit?.remoteControlType ?: "1") }
    var ttLockActive by remember { mutableStateOf(recordToEdit?.ttLockActive ?: false) }

    // TT Lock Modes: options is a set
    val ttLockModeList = listOf("Aplicación", "Llave magnética", "Huella dactilar", "Contraseña")
    val initialSelectedModes = recordToEdit?.ttLockModes?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()
    val selectedTTLockModes = remember { mutableStateOf(initialSelectedModes) }

    // Error states
    var numberError by remember { mutableStateOf(false) }
    var fullNameError by remember { mutableStateOf(false) }
    var phoneNumberError by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Modificar Registro" else "Agregar Registro",
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Volver Atrás",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.testTag("add_edit_appbar")
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Category Selector
            Text(
                text = "Categoría del Registro",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Aparcamiento", "Local", "Mantenimiento").forEach { item ->
                    val isSelected = selectedCategory == item
                    val itemColor = when (item) {
                        "Aparcamiento" -> Color(0xFF03A9F4)
                        "Local" -> Color(0xFF4CAF50)
                        "Mantenimiento" -> Color(0xFFFF9800)
                        else -> MaterialTheme.colorScheme.primary
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedCategory = item
                                // Set record type defaults automatically if category matches
                                if (item == "Mantenimiento") {
                                    selectedType = "En Mantenimiento"
                                } else if (selectedType == "En Mantenimiento") {
                                    selectedType = "Propietario"
                                }
                            }
                            .testTag("category_chip_$item"),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) itemColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) itemColor.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = when (item) {
                                    "Aparcamiento" -> Icons.Default.Home
                                    "Local" -> Icons.Default.ShoppingCart
                                    else -> Icons.Default.Build
                                },
                                contentDescription = null,
                                tint = if (isSelected) itemColor else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) itemColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f))

            // Form Inputs
            Text(
                text = "Datos de Identificación y Contacto",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Number field
            OutlinedTextField(
                value = number,
                onValueChange = {
                    number = it
                    numberError = it.isBlank()
                },
                label = { Text("Número (Identificador)") },
                placeholder = { Text("Ej. 105, L-2, M-16") },
                isError = numberError,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_number"),
                shape = RoundedCornerShape(12.dp)
            )
            if (numberError) {
                Text(
                    "El número identificador es obligatorio.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // Record Type Dropdown/Selector (Propietario / Inquilino / En Mantenimiento)
            Text(
                text = "Tipo de Registro",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val types = if (selectedCategory == "Mantenimiento") {
                    listOf("En Mantenimiento")
                } else {
                    listOf("Propietario", "Inquilino")
                }

                if (!types.contains(selectedType)) {
                    selectedType = types.first()
                }

                types.forEach { type ->
                    val isTypeSelected = selectedType == type
                    FilterChip(
                        selected = isTypeSelected,
                        onClick = { selectedType = type },
                        label = { Text(type) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("type_chip_$type")
                    )
                }
            }

            // Person Name
            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    fullNameError = it.isBlank()
                },
                label = { Text("Nombre Completo de la Persona") },
                placeholder = { Text("Ej. Juan Pérez") },
                isError = fullNameError,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_fullname"),
                shape = RoundedCornerShape(12.dp)
            )
            if (fullNameError) {
                Text(
                    "El nombre completo es obligatorio.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // Phone
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = {
                    phoneNumber = it
                    phoneNumberError = it.isBlank()
                },
                label = { Text("Número de Móvil") },
                placeholder = { Text("Ej. +34 600 000 000") },
                isError = phoneNumberError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_phone"),
                shape = RoundedCornerShape(12.dp)
            )
            if (phoneNumberError) {
                Text(
                    "El número de móvil es obligatorio.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // Email
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    emailError = it.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(it).matches()
                },
                label = { Text("Correo Electrónico") },
                placeholder = { Text("Ej. juan@correo.com") },
                isError = emailError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_email"),
                shape = RoundedCornerShape(12.dp)
            )
            if (emailError) {
                Text(
                    if (email.isBlank()) "El correo electrónico es obligatorio." else "Formato de correo no válido.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f))

            // Extra Settings
            Text(
                text = "Seguridad y Accesorios",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Llave de Seguridad Toggle Row
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Llave de seguridad física",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Indica si posee llave de repuesto física",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Switch(
                        checked = securityKey,
                        onCheckedChange = { securityKey = it },
                        modifier = Modifier.testTag("switch_security_key")
                    )
                }
            }

            // Remote Control Selector (Opciones: 1, 2, 3)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Tipo de Mando",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("1", "2", "3").forEach { type ->
                        val isRemoteSelected = selectedRemoteControl == type
                        OutlinedButton(
                            onClick = { selectedRemoteControl = type },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("remote_chip_$type"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isRemoteSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                            ),
                            border = BorderStroke(
                                width = if (isRemoteSelected) 2.dp else 1.dp,
                                color = if (isRemoteSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
                            )
                        ) {
                            Text(
                                text = "Mando $type",
                                fontWeight = FontWeight.Bold,
                                color = if (isRemoteSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Alta TT Lock Switch Column
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (ttLockActive) Color(0xFF2E7D32) else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Alta TT Lock activa",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Registrado en el sistema inteligente",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = ttLockActive,
                            onCheckedChange = { ttLockActive = it },
                            modifier = Modifier.testTag("switch_ttlock_active")
                        )
                    }

                    // Display TT Lock Options Chip Group if active
                    AnimatedVisibility(
                        visible = ttLockActive,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.padding(bottom = 12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f)
                            )

                            Text(
                                "Modos de Acceso TT Lock (Múltiple)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ttLockModeList.forEach { mode ->
                                    val contains = selectedTTLockModes.value.contains(mode)
                                    FilterChip(
                                        selected = contains,
                                        onClick = {
                                            val currentSet = selectedTTLockModes.value.toMutableSet()
                                            if (contains) {
                                                currentSet.remove(mode)
                                            } else {
                                                currentSet.add(mode)
                                            }
                                            selectedTTLockModes.value = currentSet
                                        },
                                        label = { Text(mode) },
                                        leadingIcon = if (contains) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        modifier = Modifier.testTag("mode_chip_$mode")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons Save/Cancel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_cancel"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancelar", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        // Validate inputs
                        val numBlank = number.isBlank()
                        val nameBlank = fullName.isBlank()
                        val phoneBlank = phoneNumber.isBlank()
                        val mailInvalid = email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()

                        numberError = numBlank
                        fullNameError = nameBlank
                        phoneNumberError = phoneBlank
                        emailError = mailInvalid

                        if (!numBlank && !nameBlank && !phoneBlank && !mailInvalid) {
                            val modesString = selectedTTLockModes.value.joinToString(",")
                            if (isEditMode && recordToEdit != null) {
                                viewModel.updateRecord(
                                    recordToEdit.copy(
                                        category = selectedCategory,
                                        number = number,
                                        registrationType = selectedType,
                                        fullName = fullName,
                                        phoneNumber = phoneNumber,
                                        email = email,
                                        securityKey = securityKey,
                                        remoteControlType = selectedRemoteControl,
                                        ttLockModes = if (ttLockActive) modesString else "",
                                        ttLockActive = ttLockActive
                                    )
                                )
                                Toast.makeText(context, "Registro modificado con éxito", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.insertRecord(
                                    RecordEntity(
                                        category = selectedCategory,
                                        number = number,
                                        registrationType = selectedType,
                                        fullName = fullName,
                                        phoneNumber = phoneNumber,
                                        email = email,
                                        securityKey = securityKey,
                                        remoteControlType = selectedRemoteControl,
                                        ttLockModes = if (ttLockActive) modesString else "",
                                        ttLockActive = ttLockActive
                                    )
                                )
                                Toast.makeText(context, "Registro agregado con éxito", Toast.LENGTH_SHORT).show()
                            }
                            viewModel.clearSearchQueries()
                            onBack()
                        } else {
                            Toast.makeText(context, "Por favor complete los campos obligatorios", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_submit"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isEditMode) "Actualizar" else "Guardar",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Robust asynchronous CSV writer method that consumes Uri from standard Intent.ACTION_CREATE_DOCUMENT
 */
fun exportToCsv(context: Context, uri: Uri, records: List<RecordEntity>) {
    try {
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            BufferedWriter(OutputStreamWriter(outputStream, "UTF-8")).use { writer ->
                // Write standard UTF-8 BOM so Excel opens special characters correctly
                writer.write('\ufeff'.code)

                // Write header line
                writer.write("Número (Identificador),Categoría,Tipo de Registro,Nombre Completo,Teléfono Móvil,Correo Electrónico,Llave de Seguridad,Tipo de Mando,Alta TT Lock Active,Modos de Acceso TT Lock\n")

                // Write record loops
                records.forEach { record ->
                    val securityStr = if (record.securityKey) "Sí" else "No"
                    val ttActiveStr = if (record.ttLockActive) "Sí" else "No"
                    val cleanModes = record.ttLockModes.replace(",", "; ") // separation for cell inside spreadsheet

                    val row = listOf(
                        record.number,
                        record.category,
                        record.registrationType,
                        record.fullName,
                        record.phoneNumber,
                        record.email,
                        securityStr,
                        "Mando ${record.remoteControlType}",
                        ttActiveStr,
                        cleanModes
                    ).joinToString(",") { cell ->
                        // Wrap in double quotes and escape quotes to protect CSV structure
                        val escaped = cell.replace("\"", "\"\"")
                        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n") || escaped.contains("\r")) {
                            "\"$escaped\""
                        } else {
                            escaped
                        }
                    }
                    writer.write(row)
                    writer.write("\n")
                }
                writer.flush()
                Toast.makeText(context, "Exportado con éxito a local!", Toast.LENGTH_LONG).show()
            }
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Error al guardar archivo: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
    }
}
