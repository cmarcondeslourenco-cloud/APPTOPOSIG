package com.example.topografia.ui.coleta

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.topografia.R
import com.example.topografia.ui.designsystem.TopoFieldTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GnssCollectionScreen(
    modifier: Modifier = Modifier,
    onCloseClicked: () -> Unit = {},
    onToolsClicked: () -> Unit = {},
    onMeasureClicked: () -> Unit = {},
    onMeasureSaveClicked: () -> Unit = {},
    onCodeSelectorClicked: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFE67E22),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "X",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "R",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 2.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.xtop),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .size(22.dp, 28.dp)
                            .background(Color(0xFFE04B4B), RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("GS", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(18.dp, 28.dp)
                            .background(Color.White, RoundedCornerShape(2.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "18:08",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1B262C),
                ),
            )
        },
        bottomBar = {
            BottomNavigationBar(
                onCloseClicked = onCloseClicked,
                onToolsClicked = onToolsClicked,
                onMeasureClicked = onMeasureClicked,
                onMeasureSaveClicked = onMeasureSaveClicked,
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(Color(0xFFE0E0E0)),
        ) {
            StatusOverlay()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFFF2F2F2)),
                contentAlignment = Alignment.Center,
            ) {
                // Mock Grid lines for the map
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 150f
                    for (i in 0..(size.width / step).toInt()) {
                        drawLine(Color.Gray.copy(alpha = 0.2f), Offset(i * step, 0f), Offset(i * step, size.height), strokeWidth = 1f)
                    }
                    for (i in 0..(size.height / step).toInt()) {
                        drawLine(Color.Gray.copy(alpha = 0.2f), Offset(0f, i * step), Offset(size.width, i * step), strokeWidth = 1f)
                    }
                }

                // Rover Real-time Cursor (Modern Directional Arrow)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .padding(4.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            
                            // Glowing Outer Ring
                            drawCircle(
                                color = Color.Red.copy(alpha = 0.1f),
                                radius = w * 0.45f
                            )
                            
                            // Arrow Path (Modern Aircraft-style pointer)
                            val arrowPath = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w / 2, h * 0.1f) // Nose
                                lineTo(w * 0.85f, h * 0.9f) // Right Wing
                                lineTo(w / 2, h * 0.75f) // Tail Notch
                                lineTo(w * 0.15f, h * 0.9f) // Left Wing
                                close()
                            }

                            // Drop shadow/outline
                            drawPath(
                                path = arrowPath,
                                color = Color.Black.copy(alpha = 0.3f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f)
                            )
                            
                            // Main body
                            drawPath(
                                path = arrowPath,
                                color = Color.Red
                            )
                            
                            // Highlight line for 3D effect
                            drawLine(
                                color = Color.White.copy(alpha = 0.5f),
                                start = Offset(w / 2, h * 0.15f),
                                end = Offset(w / 2, h * 0.7f),
                                strokeWidth = 2f
                            )

                            // Inner white border
                            drawPath(
                                path = arrowPath,
                                color = Color.White,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                            )
                        }
                    }
                    Surface(
                        color = Color.Red,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.padding(top = 0.dp),
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = "ROVER",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "Google",
                    modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.Gray.copy(alpha = 0.4f),
                    fontWeight = FontWeight.Bold,
                )
            }

            ControlPanel(onCodeSelectorClicked = onCodeSelectorClicked)

            SelectionBar()
        }
    }
}

@Composable
fun StatusOverlay(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF2B3A42))
            .padding(vertical = 8.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text("H0.000m", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("V0.000m", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFE04B4B),
                modifier = Modifier.size(24.dp),
            ) {}
            Text(
                text = stringResource(R.string.sem_solucao),
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = stringResource(R.string.gdop),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("0.00", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    Box(modifier = Modifier.size(2.dp, 12.dp).background(Color.White))
                    Box(
                        modifier = Modifier
                            .size(12.dp, 2.dp)
                            .background(Color.White)
                            .align(Alignment.TopCenter),
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp, 2.dp)
                            .background(Color.White)
                            .align(Alignment.Center),
                    )
                }
            }
        }
    }
}

@Composable
fun ControlPanel(
    modifier: Modifier = Modifier,
    onCodeSelectorClicked: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFE0E0E0))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    text = stringResource(R.string.ponto_label),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.width(80.dp),
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    color = Color(0xFF388E3C),
                    shape = RoundedCornerShape(2.dp),
                ) {
                    Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(start = 12.dp)) {
                        Text("2", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .fillMaxHeight()
                        .background(Color(0xFFF57C00)),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(48.dp),
            ) {
                Text(
                    text = stringResource(R.string.codigo_label),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.width(80.dp),
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.Gray),
                    shape = RoundedCornerShape(2.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize())
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    modifier = Modifier
                        .width(60.dp)
                        .fillMaxHeight()
                        .clickable(onClick = onCodeSelectorClicked),
                    color = Color(0xFF2B3A42),
                    shape = RoundedCornerShape(2.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(">", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .width(140.dp)
                .height(108.dp),
            color = Color(0xFF1A1A1A),
            shape = RoundedCornerShape(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("H", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(40.dp, 10.dp).background(Color(0xFF888888)))
                    Box(modifier = Modifier.size(2.dp, 32.dp).background(Color.White))
                    Text("1.800", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        painterResource(android.R.drawable.arrow_up_float),
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Box(modifier = Modifier.size(1.dp, 16.dp).background(Color.White))
                    Icon(
                        painterResource(android.R.drawable.arrow_down_float),
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SelectionBar(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF2B3A42))
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(id = android.R.drawable.arrow_down_float),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(32.dp)
                .padding(horizontal = 12.dp),
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(32.dp)
                .background(Color.Gray.copy(alpha = 0.5f)),
        )
        Icon(
            painter = painterResource(id = android.R.drawable.ic_menu_mylocation),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(32.dp)
                .padding(horizontal = 12.dp),
        )
        Text(
            text = stringResource(R.string.ponto_label),
            color = Color.White,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun BottomNavigationBar(
    modifier: Modifier = Modifier,
    onCloseClicked: () -> Unit = {},
    onToolsClicked: () -> Unit = {},
    onMeasureClicked: () -> Unit = {},
    onMeasureSaveClicked: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF000000))
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BottomNavItem(
            icon = {
                Icon(
                    painter = painterResource(id = android.R.drawable.ic_menu_revert),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            },
            label = stringResource(R.string.fechar),
            onClick = onCloseClicked,
        )

        BottomNavItem(
            icon = {
                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Column {
                        Row {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .padding(1.dp)
                                    .background(Color.White),
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .padding(1.dp)
                                    .background(Color.White),
                            )
                        }
                        Row {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .padding(1.dp)
                                    .background(Color.White),
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .padding(1.dp)
                                    .background(Color.White),
                            )
                        }
                    }
                }
            },
            label = stringResource(R.string.ferram),
            onClick = onToolsClicked,
        )

        BottomNavItem(
            icon = {
                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(Color.Transparent, RoundedCornerShape(50))
                            .border(2.dp, Color.White, RoundedCornerShape(50)),
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .background(Color.White, RoundedCornerShape(50)),
                    )
                }
            },
            label = stringResource(R.string.medicao),
            onClick = onMeasureClicked,
        )

        BottomNavItem(
            icon = {
                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(Color.Transparent)
                            .border(2.dp, Color.White),
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .background(Color.White, RoundedCornerShape(50)),
                    )
                }
            },
            label = stringResource(R.string.medir_salvar),
            onClick = onMeasureSaveClicked,
        )
    }
}

@Composable
fun BottomNavItem(
    icon: @Composable () -> Unit,
    label: String,
    onClick: () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        icon()
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun GnssCollectionScreenPreview() {
    TopoFieldTheme {
        GnssCollectionScreen()
    }
}
