package com.example.topografia.ui.home

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.topografia.*
import com.example.topografia.ui.designsystem.TopoColors
import com.example.topografia.ui.designsystem.TopoDimens
import java.text.SimpleDateFormat
import java.util.*
import kotlin.time.Duration.Companion.seconds

data class HomeModuleItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isPrimary: Boolean = false,
    val onClick: (Context) -> Unit
)

@Composable
fun HomeScreen(
    obraAtiva: Obra?,
    onAbrirConfiguracoes: () -> Unit
) {
    val context = LocalContext.current
    var horaAtual by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            horaAtual = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            kotlinx.coroutines.delay(1.seconds)
        }
    }

    val modules = remember {
        listOf(
            HomeModuleItem(
                title = "COLETA & MAPA",
                subtitle = "Mapa operacional e levantamento",
                icon = Icons.Outlined.CenterFocusStrong,
                isPrimary = true,
                onClick = { ctx ->
                    ctx.startActivity(Intent(ctx, UnifiedMapActivity::class.java).apply {
                        putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.TOPOGRAFIA.name)
                    })
                }
            ),
            HomeModuleItem(
                title = "PROJETOS / OBRAS",
                subtitle = "Gerenciar obras e cadernos",
                icon = Icons.Outlined.FolderSpecial,
                onClick = { ctx ->
                    ctx.startActivity(Intent(ctx, SigActivity::class.java).apply {
                        putExtra("abrir_projetos", true)
                        putExtra("abrir_mapa", false)
                    })
                }
            ),
            HomeModuleItem(
                title = "GNSS / RTK",
                subtitle = "Base, Rover e enlace UHF",
                icon = Icons.Outlined.SettingsInputAntenna,
                onClick = { ctx ->
                    ctx.startActivity(Intent(ctx, ConfiguracaoBaseRoverActivity::class.java))
                }
            ),
            HomeModuleItem(
                title = "CADERNETA",
                subtitle = "Tabela P, N, E, Z e códigos",
                icon = Icons.Outlined.TableChart,
                onClick = { ctx ->
                    ctx.startActivity(Intent(ctx, CadernetaObraActivity::class.java))
                }
            ),
            HomeModuleItem(
                title = "CÓDIGOS",
                subtitle = "Biblioteca topográfica",
                icon = Icons.Outlined.BookmarkBorder,
                onClick = { ctx ->
                    ctx.startActivity(Intent(ctx, ListaCodigosActivity::class.java))
                }
            ),
            HomeModuleItem(
                title = "SIG & MAPAS",
                subtitle = "Camadas vetoriais e feições",
                icon = Icons.Outlined.Layers,
                onClick = { ctx ->
                    ctx.startActivity(Intent(ctx, SigActivity::class.java).apply {
                        putExtra("abrir_projetos", false)
                        putExtra("abrir_mapa", true)
                    })
                }
            ),
            HomeModuleItem(
                title = "TERRAPLENAGEM",
                subtitle = "Cálculo de corte e aterro",
                icon = Icons.Outlined.Terrain,
                onClick = { ctx ->
                    ctx.startActivity(Intent(ctx, TerraplenagemActivity::class.java))
                }
            ),
            HomeModuleItem(
                title = "DIVISÃO ÁREAS",
                subtitle = "Desmembramentos e COGO",
                icon = Icons.Outlined.CallSplit,
                onClick = { ctx ->
                    ctx.startActivity(Intent(ctx, DivisaoAreasActivity::class.java))
                }
            ),
            HomeModuleItem(
                title = "ASSISTENTE IA",
                subtitle = "Apoio e cálculos de campo",
                icon = Icons.Outlined.Psychology,
                onClick = { ctx ->
                    ctx.startActivity(
                        Intent(ctx, AssistenteOperacionalActivity::class.java).putExtra(
                            AssistenteOperacionalActivity.EXTRA_MODULO,
                            ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO.name
                        )
                    )
                }
            ),
            HomeModuleItem(
                title = "CONFIGURAÇÃO",
                subtitle = "Parâmetros e tolerâncias",
                icon = Icons.Outlined.Tune,
                onClick = { onAbrirConfiguracoes() }
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TopoColors.Background)
    ) {
        // Barra Superior Técnica
        Surface(
            color = TopoColors.BackgroundDarker,
            modifier = Modifier
                .fillMaxWidth()
                .height(TopoDimens.TopBarHeight),
            border = BorderStroke(1.dp, TopoColors.SurfaceBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Marca e Indicador
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(TopoColors.IndustrialAmber, RoundedCornerShape(2.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "TOPO FIELD",
                        color = TopoColors.TextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        " PRO",
                        color = TopoColors.IndustrialAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }

                Spacer(Modifier.weight(1f))

                // Status da Obra Ativa
                Surface(
                    color = TopoColors.Surface,
                    shape = RoundedCornerShape(TopoDimens.RadiusSmall),
                    border = BorderStroke(1.dp, TopoColors.SurfaceBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "OBRA: ",
                            color = TopoColors.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            obraAtiva?.nome ?: "NENHUMA SELECIONADA",
                            color = if (obraAtiva != null) TopoColors.TechnicalCyan else TopoColors.IndustrialAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(14.dp))

                // Relógio Técnico
                Text(
                    horaAtual,
                    color = TopoColors.TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Grade de Módulos (Adaptável para Tablet e Celular)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(modules) { item ->
                    HomeModuleCard(item = item, onClick = { item.onClick(context) })
                }
            }
        }
    }
}

@Composable
fun HomeModuleCard(
    item: HomeModuleItem,
    onClick: () -> Unit
) {
    val bgColor = if (item.isPrimary) TopoColors.SurfaceRaised else TopoColors.Surface
    val borderColor = if (item.isPrimary) TopoColors.IndustrialAmber else TopoColors.SurfaceBorder
    val iconColor = if (item.isPrimary) TopoColors.IndustrialAmber else TopoColors.TechnicalCyan

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(TopoDimens.RadiusMedium),
        border = BorderStroke(if (item.isPrimary) 2.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(105.dp)
            .clip(RoundedCornerShape(TopoDimens.RadiusMedium))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    item.icon,
                    contentDescription = item.title,
                    tint = iconColor,
                    modifier = Modifier.size(32.dp)
                )

                if (item.isPrimary) {
                    Box(
                        modifier = Modifier
                            .background(TopoColors.IndustrialAmber, RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "CAMPO",
                            color = TopoColors.TextOnAccent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Column {
                Text(
                    text = item.title,
                    color = TopoColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    color = TopoColors.TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
