package com.example.topografia.ui.points

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.topografia.Point
import com.example.topografia.R
import com.example.topografia.ui.designsystem.TopoFieldTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PointListScreen(
    modifier: Modifier = Modifier,
    points: List<Point> = emptyList(),
    onImport: () -> Unit = {},
    onExport: () -> Unit = {},
    onBulkEdit: () -> Unit = {},
    onPointClicked: (Point) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredPoints = points.filter { 
        it.name.contains(searchQuery, ignoreCase = true) || 
        it.code.contains(searchQuery, ignoreCase = true) 
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.planilha_pontos), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onBulkEdit) {
                        Icon(Icons.Default.EditNote, contentDescription = stringResource(R.string.edicao_massa))
                    }
                }
            )
        },
        bottomBar = {
            PointListActions(onImport, onExport)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            // Search Bar
            SearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier.padding(16.dp)
            )

            // Table Header
            PointListHeader()

            // List
            if (filteredPoints.isEmpty()) {
                EmptyState()
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredPoints) { point ->
                        PointRow(point, onClick = { onPointClicked(point) })
                    }
                }
            }
        }
    }
}

@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.buscar_pontos), fontSize = 14.sp) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) {
            { IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, contentDescription = null) } }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
fun PointListHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("NOME", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.5f))
        Text("NORTE (N)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(2f), textAlign = TextAlign.End)
        Text("ESTE (E)", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(2f), textAlign = TextAlign.End)
        Text("DESC", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

@Composable
fun PointRow(point: Point, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.5f)) {
                Text(point.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Z: ${point.elevation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = String.format(Locale.US, "%.3f", point.norte),
                modifier = Modifier.weight(2f),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = String.format(Locale.US, "%.3f", point.este),
                modifier = Modifier.weight(2f),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.bodyMedium
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = point.code,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PointListActions(
    onImport: () -> Unit,
    onExport: () -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onImport,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.importar))
            }
            Button(
                onClick = onExport,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.FileUpload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.exportar))
            }
        }
    }
}

@Composable
fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.FilterListOff,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.outline
        )
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.sem_pontos_filtro),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PointListScreenPreview() {
    val samplePoints = listOf(
        Point(name = "M001", norte = 7540200.123, este = 320500.456, elevation = 850.12, code = "DIVISA"),
        Point(name = "M002", norte = 7540215.789, este = 320512.111, elevation = 851.45, code = "DIVISA"),
        Point(name = "E01", norte = 7540250.000, este = 320550.000, elevation = 855.00, code = "EIXO"),
        Point(name = "P001", norte = 7540265.432, este = 320560.876, elevation = 856.22, code = "CERCA"),
        Point(name = "P002", norte = 7540280.999, este = 320575.555, elevation = 857.88, code = "CERCA")
    )
    TopoFieldTheme {
        PointListScreen(points = samplePoints)
    }
}
