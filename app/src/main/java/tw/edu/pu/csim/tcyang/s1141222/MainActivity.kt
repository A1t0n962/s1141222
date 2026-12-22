package tw.edu.pu.csim.tcyang.s1141222

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import tw.edu.pu.csim.tcyang.s1141222.ui.theme.S1141222Theme

private data class AnimalItem(
    val resId: Int,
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
            AnimalItem(R.drawable.fish, "幸福魚 (fish)"),
            AnimalItem(R.drawable.sheep, "喜樂羊 (sheep)"),
            AnimalItem(R.drawable.dove, "平安鴿 (dove)")
        )
    }
    var selectedAnimal by remember { mutableStateOf<AnimalItem?>(null) }
    var statusText by remember { mutableStateOf("請在畫布塗鴉，再按「辨識」") }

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
                    statusText = selectedAnimal?.let { "已選擇 ${it.label}" }
                        ?: "請先點選左側動物"
                }) {
                    Text("辨識")
                }

                Button(onClick = {
                    selectedAnimal = null
                    statusText = "請在畫布塗鴉，再按「辨識」"
                }) {
                    Text("清除")
                }

                Text(text = statusText)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .border(2.dp, Color.Blue)
            )
        }
    }
}