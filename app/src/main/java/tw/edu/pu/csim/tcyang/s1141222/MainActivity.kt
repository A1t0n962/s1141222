package tw.edu.pu.csim.tcyang.s1141222

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke as ComposeStroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import tw.edu.pu.csim.tcyang.s1141222.ui.theme.S1141222Theme

private data class AnimalItem(
    val resId: Int,
    val code: String,
    val label: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            S1141222Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AnimalDoodleScreen(
                        userName = "施宇力",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun AnimalDoodleScreen(
    userName: String,
    modifier: Modifier = Modifier
) {
    val animals = remember {
        listOf(
            AnimalItem(R.drawable.fish, "fish", "幸福魚 (fish)"),
            AnimalItem(R.drawable.sheep, "sheep", "喜樂羊 (sheep)"),
            AnimalItem(R.drawable.dove, "dove", "平安鴿 (dove)")
        )
    }

    var selectedAnimal by remember { mutableStateOf<AnimalItem?>(animals.first()) }
    var statusText by remember { mutableStateOf("請先塗鴉") }
    var isRecognizing by remember { mutableStateOf(false) }

    val paths = remember { mutableStateListOf<Path>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }

    val inkStrokes = remember { mutableStateListOf<Ink.Stroke>() }
    val currentStrokePoints = remember { mutableStateListOf<Ink.Point>() }

    var redrawTrigger by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier
                .width(210.dp)
                .fillMaxHeight()
                .padding(end = 12.dp)
        ) {
            Text(text = "動物塗鴉 ($userName)")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = selectedAnimal?.let { "請畫出 ${it.label}" } ?: "上下捲動，點選動物"
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(animals, key = { it.resId }) { animal ->
                    val isSelected = selectedAnimal?.resId == animal.resId
                    Image(
                        painter = painterResource(id = animal.resId),
                        contentDescription = animal.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) Color.Blue else Color.Gray
                            )
                            .clickable {
                                selectedAnimal = animal
                                if (inkStrokes.isEmpty() && currentStrokePoints.isEmpty()) {
                                    statusText = "請先塗鴉"
                                }
                            }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    enabled = !isRecognizing,
                    onClick = {
                        if (inkStrokes.isEmpty()) {
                            statusText = "請先塗鴉"
                            return@Button
                        }

                        val targetCode = selectedAnimal?.code
                        val ink = Ink.builder().apply {
                            inkStrokes.forEach { addStroke(it) }
                        }.build()

                        isRecognizing = true
                        statusText = "辨識中..."

                        scope.launch {
                            val predictedLabel = try {
                                recognizeSketch(ink)
                            } catch (e: Exception) {
                                "辨識失敗: ${e.message ?: "未知錯誤"}"
                            }
                            statusText = if (predictedLabel.startsWith("辨識失敗:")) {
                                predictedLabel
                            } else {
                                formatRecognitionMessage(targetCode, predictedLabel)
                            }
                            isRecognizing = false
                        }
                    }
                ) {
                    Text("辨識")
                }

                Button(
                    enabled = !isRecognizing,
                    onClick = {
                        paths.clear()
                        currentPath = null
                        inkStrokes.clear()
                        currentStrokePoints.clear()
                        redrawTrigger++
                        statusText = "請先塗鴉"
                    }
                ) {
                    Text("清除")
                }

                Text(text = statusText)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .border(2.dp, Color.Blue)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val now = System.currentTimeMillis()
                                val p = Path().apply { moveTo(offset.x, offset.y) }
                                currentPath = p
                                paths.add(p)

                                currentStrokePoints.clear()
                                currentStrokePoints.add(Ink.Point.create(offset.x, offset.y, now))
                                redrawTrigger++
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val now = System.currentTimeMillis()
                                currentPath?.lineTo(change.position.x, change.position.y)
                                currentStrokePoints.add(
                                    Ink.Point.create(change.position.x, change.position.y, now)
                                )
                                redrawTrigger++
                            },
                            onDragEnd = {
                                if (currentStrokePoints.isNotEmpty()) {
                                    val stroke = Ink.Stroke.builder().apply {
                                        currentStrokePoints.forEach { addPoint(it) }
                                    }.build()
                                    inkStrokes.add(stroke)
                                    currentStrokePoints.clear()
                                }
                                currentPath = null
                                redrawTrigger++
                            },
                            onDragCancel = {
                                currentStrokePoints.clear()
                                currentPath = null
                                redrawTrigger++
                            }
                        )
                    }
            ) {
                val _tick = redrawTrigger
                paths.forEach { path ->
                    drawPath(
                        path = path,
                        color = Color.Black,
                        style = ComposeStroke(
                            width = 8f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}

private suspend fun ensureAutodrawModelDownloaded(): DigitalInkRecognitionModel {
    val modelId = DigitalInkRecognitionModelIdentifier.fromLanguageTag("zxx-Zsym-x-autodraw")
        ?: error("找不到 zxx-Zsym-x-autodraw 模型")
    val model = DigitalInkRecognitionModel.builder(modelId).build()
    val remoteModelManager = RemoteModelManager.getInstance()
    val isDownloaded = remoteModelManager.isModelDownloaded(model).await()
    if (!isDownloaded) {
        remoteModelManager.download(model, DownloadConditions.Builder().build()).await()
    }
    return model
}

private suspend fun recognizeSketch(ink: Ink): String = withContext(Dispatchers.IO) {
    val model = ensureAutodrawModelDownloaded()
    val recognizer = DigitalInkRecognition.getClient(
        DigitalInkRecognizerOptions.builder(model).build()
    )
    try {
        val result = recognizer.recognize(ink).await()
        result.candidates.firstOrNull()?.text ?: "unknown"
    } finally {
        recognizer.close()
    }
}

private fun formatRecognitionMessage(
    targetCode: String?,
    predictedLabel: String
): String {
    val cleanPred = predictedLabel.trim()
    if (targetCode == null) return "辨識結果: $cleanPred"
    return if (cleanPred.equals(targetCode, ignoreCase = true)) {
        "辨識結果: $cleanPred，答對了！"
    } else {
        "辨識結果: $cleanPred，與題目不符！"
    }
}