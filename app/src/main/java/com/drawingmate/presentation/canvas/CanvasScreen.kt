package com.drawingmate.presentation.canvas

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.toComposePathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke as DrawScopeStroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drawingmate.domain.model.Point
import com.drawingmate.domain.model.Stroke

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanvasScreen(
    viewModel: CanvasViewModel,
    userId: String,
    coupleId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val currentPoints = remember { mutableStateListOf<Point>() }
    var canvasSize by remember { mutableStateOf(Size.Zero) }

    val infiniteTransition = rememberInfiniteTransition()
    val wigglePhase by infiniteTransition.animateValue(
        initialValue = 0,
        targetValue = 4,
        typeConverter = Int.VectorConverter,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    LaunchedEffect(uiState.isSaveSuccess) {
        if (uiState.isSaveSuccess) {
            Toast.makeText(context, "그림이 성공적으로 등록되었습니다!", Toast.LENGTH_SHORT).show()
            viewModel.resetSaveSuccess()
            onBack()
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isQuizMode) "그림 퀴즈 출제하기" else "일일 미션 그리기", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Rounded.ArrowBack, contentDescription = "뒤로가기")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.undo() }) {
                    Icon(imageVector = Icons.Rounded.Undo, contentDescription = "되돌리기")
                }
                IconButton(onClick = { viewModel.redo() }) {
                    Icon(imageVector = Icons.Rounded.Redo, contentDescription = "다시실행")
                }
                IconButton(onClick = { viewModel.clearCanvas() }) {
                    Icon(imageVector = Icons.Rounded.Clear, contentDescription = "전체지우기")
                }
            }

            if (uiState.isQuizMode) {
                OutlinedTextField(
                    value = uiState.prompt,
                    onValueChange = { viewModel.changePrompt(it) },
                    label = { Text("제시어") },
                    placeholder = { Text("상대방이 맞출 제시어를 입력하세요") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            } else {
                Text(
                    text = "상단에 안내된 오늘의 미션을 자유롭게 그려보세요!",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(32.dp), spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color.White)
                    .border(3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(32.dp))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (canvasSize.width > 0 && canvasSize.height > 0) {
                                    currentPoints.clear()
                                    currentPoints.add(
                                        Point(
                                            x = offset.x / canvasSize.width,
                                            y = offset.y / canvasSize.height
                                        )
                                    )
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                if (canvasSize.width > 0 && canvasSize.height > 0) {
                                    val position = change.position
                                    currentPoints.add(
                                        Point(
                                            x = position.x / canvasSize.width,
                                            y = position.y / canvasSize.height
                                        )
                                    )
                                }
                            },
                            onDragEnd = {
                                if (currentPoints.isNotEmpty()) {
                                    val newStroke = Stroke(
                                        points = currentPoints.toList(),
                                        color = uiState.currentStrokeColor,
                                        width = uiState.currentStrokeWidth
                                    )
                                    viewModel.addStroke(newStroke)
                                    currentPoints.clear()
                                }
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    canvasSize = size

                    uiState.strokes.forEach { stroke ->
                        val path = createBezierPath(stroke.points, size)
                        drawPath(
                            path = path,
                            color = Color(stroke.color),
                            style = DrawScopeStroke(
                                width = stroke.width,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = android.graphics.DiscretePathEffect(
                                    20f + wigglePhase,
                                    3f + (wigglePhase * 0.5f)
                                ).toComposePathEffect()
                            )
                        )
                    }

                    if (currentPoints.isNotEmpty()) {
                        val path = createBezierPath(currentPoints.toList(), size)
                        drawPath(
                            path = path,
                            color = Color(uiState.currentStrokeColor),
                            style = DrawScopeStroke(
                                width = uiState.currentStrokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = android.graphics.DiscretePathEffect(
                                    20f + wigglePhase,
                                    3f + (wigglePhase * 0.5f)
                                ).toComposePathEffect()
                            )
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val colors = listOf(
                        0xFFFE5F55.toInt(),
                        0xFF7A86FF.toInt(),
                        0xFFFFB236.toInt(),
                        0xFF38D39F.toInt(),
                        0xFFBB86FC.toInt(),
                        0xFF1A1A1A.toInt()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        colors.forEach { colorVal ->
                            val isSelected = uiState.currentStrokeColor == colorVal
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorVal))
                                    .border(
                                        width = if (isSelected) 3.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { viewModel.changeColor(colorVal) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "두께",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Slider(
                            value = uiState.currentStrokeWidth,
                            onValueChange = { viewModel.changeWidth(it) },
                            valueRange = 4f..40f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = Color(uiState.currentStrokeColor),
                                activeTrackColor = Color(uiState.currentStrokeColor).copy(alpha = 0.5f)
                            )
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (uiState.isQuizMode && uiState.prompt.isBlank()) {
                        Toast.makeText(context, "제시어를 입력해주세요!", Toast.LENGTH_SHORT).show()
                    } else if (uiState.strokes.isEmpty()) {
                        Toast.makeText(context, "그림을 먼저 그려주세요!", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.submitDrawing(userId, coupleId)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(32.dp),
                enabled = !uiState.isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                } else {
                    Text(text = if (uiState.isQuizMode) "퀴즈 제출하기" else "미션 제출하기", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun createBezierPath(points: List<Point>, canvasSize: Size): Path {
    val path = Path()
    if (points.isEmpty()) return path
    val w = canvasSize.width
    val h = canvasSize.height
    
    val p0 = points.first()
    path.moveTo(p0.x * w, p0.y * h)
    
    if (points.size == 1) {
        path.lineTo(p0.x * w, p0.y * h)
        return path
    }
    
    for (i in 1 until points.size) {
        val prev = points[i - 1]
        val current = points[i]
        val midX = ((prev.x + current.x) / 2) * w
        val midY = ((prev.y + current.y) / 2) * h
        path.quadraticBezierTo(prev.x * w, prev.y * h, midX, midY)
    }
    val last = points.last()
    path.lineTo(last.x * w, last.y * h)
    return path
}
