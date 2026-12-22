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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import tw.edu.pu.csim.tcyang.s1141222.ui.theme.S1141222Theme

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



private data class AnimalItem(
    val resId: Int,
    val label: String
)

@Composable
fun AnimalDoodleScreen(
    userName: String,
    modifier: Modifier = Modifier
) {
    val animals = remember {
        listOf(
            AnimalItem(R.drawable.fish, "幸福魚 (fish)"),
            AnimalItem(R.drawable.sheep, "喜樂羊 (sheep)"),
            AnimalItem(R.drawable.dove, "平安鴿 (dove)")
        )
    }
    var selectedAnimal by remember { mutableStateOf<AnimalItem?>(null) }
    var statusText by remember { mutableStateOf("請在畫布塗鴉，再按「辨識」") }

    val paths = remember { mutableStateListOf<Path>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }
    var redrawTrigger by remember { mutableIntStateOf(0) }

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
            Text(text = selectedAnimal?.let { "請畫出 ${it.label}" } ?: "上下捲動，點選動物")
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
                                statusText = "請畫出 ${animal.label}"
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
                Button(onClick = {
                    statusText = when {
                        paths.isEmpty() -> "尚未塗鴉"
                        selectedAnimal == null -> "請先點選左側動物"
                        else -> "已送出 ${selectedAnimal!!.label} 辨識"
                    }
                }) {
                    Text("辨識")
                }

                Button(onClick = {
                    paths.clear()
                    currentPath = null
                    redrawTrigger++
                    statusText = selectedAnimal?.let { "請畫出 ${it.label}" }
                        ?: "請在畫布塗鴉，再按「辨識」"
                }) {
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
                                val p = Path().apply { moveTo(offset.x, offset.y) }
                                currentPath = p
                                paths.add(p)
                                redrawTrigger++
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                currentPath?.lineTo(change.position.x, change.position.y)
                                redrawTrigger++
                            },
                            onDragEnd = {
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
                        style = Stroke(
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