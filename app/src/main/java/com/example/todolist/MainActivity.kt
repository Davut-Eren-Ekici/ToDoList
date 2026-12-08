package com.example.todolist

import android.content.Context
import android.os.Bundle
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

// Tek bir görevin bilgileri
data class Gorev(val id: Int, val baslik: String, val tamamlandi: Boolean = false)

// Görevleri telefona JSON olarak kaydeder
fun gorevleriKaydet(context: Context, gorevler: List<Gorev>) {
    val dizi = JSONArray()
    gorevler.forEach {
        dizi.put(
            JSONObject()
                .put("id", it.id)
                .put("baslik", it.baslik)
                .put("tamamlandi", it.tamamlandi)
        )
    }
    context.getSharedPreferences("gorevler", Context.MODE_PRIVATE)
        .edit()
        .putString("liste", dizi.toString())
        .apply()
}

// Kaydedilen görevleri geri okur
fun gorevleriYukle(context: Context): List<Gorev> {
    val metin = context.getSharedPreferences("gorevler", Context.MODE_PRIVATE)
        .getString("liste", null) ?: return emptyList()
    val dizi = JSONArray(metin)
    return List(dizi.length()) { i ->
        val nesne = dizi.getJSONObject(i)
        Gorev(nesne.getInt("id"), nesne.getString("baslik"), nesne.getBoolean("tamamlandi"))
    }
}

// Uygulamanın renkleri
private val Lacivert = Color(0xFF1F2A5C)
private val Mercan = Color(0xFFFF6B5E)

private val AcikTema = lightColorScheme(
    primary = Lacivert, background = Color(0xFFF3F5FB),
    surface = Color.White, onSurface = Color(0xFF171C33)
)
private val KoyuTema = darkColorScheme(
    primary = Color(0xFFAFBCFF), background = Color(0xFF0F1328),
    surface = Color(0xFF1B2140), onSurface = Color(0xFFE8EAF6)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) KoyuTema else AcikTema) {
                GorevEkrani()
            }
        }
    }
}

@Composable
fun GorevEkrani() {
    val context = LocalContext.current
    val gorevler = remember {
        mutableStateListOf<Gorev>().apply { addAll(gorevleriYukle(context)) }
    }
    var yeniGorev by remember { mutableStateOf("") }
    var sonrakiId by remember {
        mutableIntStateOf((gorevler.maxOfOrNull { it.id } ?: -1) + 1)
    }

    // Liste her değiştiğinde otomatik kaydet
    LaunchedEffect(gorevler.toList()) {
        gorevleriKaydet(context, gorevler)
    }

    var onayGoster by remember { mutableStateOf(false) }

    if (onayGoster) {
        AlertDialog(
            onDismissRequest = { onayGoster = false },
            title = { Text("Tümünü temizle") },
            text = { Text("Bütün görevler silinecek. Bu işlem geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    gorevler.clear()
                    onayGoster = false
                }) { Text("Temizle", color = Mercan) }
            },
            dismissButton = {
                TextButton(onClick = { onayGoster = false }) { Text("Vazgeç") }
            }
        )
    }

    Scaffold(
        topBar = {
            Baslik(
                biten = gorevler.count { it.tamamlandi },
                toplam = gorevler.size,
                onTemizle = { onayGoster = true }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier.navigationBarsPadding().imePadding().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = yeniGorev,
                    onValueChange = { yeniGorev = it },
                    placeholder = { Text("Ne yapacaksın?") },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                FloatingActionButton(
                    onClick = {
                        if (yeniGorev.isNotBlank()) {
                            gorevler.add(Gorev(sonrakiId++, yeniGorev.trim()))
                            yeniGorev = ""
                        }
                    },
                    containerColor = Mercan,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Text("+", fontSize = 28.sp)
                }
            }
        }
    ) { innerPadding ->
        if (gorevler.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Listen boş. İlk görevini aşağıdan ekle.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(gorevler, key = { it.id }) { gorev ->
                    GorevSatiri(
                        gorev = gorev,
                        onDurumDegisti = { secili ->
                            val sira = gorevler.indexOf(gorev)
                            gorevler[sira] = gorev.copy(tamamlandi = secili)
                        },
                        onSil = { gorevler.remove(gorev) }
                    )
                }
            }
        }
    }
}

// Üstteki lacivert alan ve ilerleme çubuğu
@Composable
fun Baslik(biten: Int, toplam: Int, onTemizle: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Lacivert, RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .statusBarsPadding()
            .padding(24.dp)
    ) {
        Text("Görevlerim", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text("$toplam görevin $biten tanesi tamam", color = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { if (toplam == 0) 0f else biten.toFloat() / toplam },
            color = Mercan,
            trackColor = Color.White.copy(alpha = 0.2f),
            modifier = Modifier.fillMaxWidth().height(10.dp)
        )
        // Buton yalnızca listede görev varken görünür
        if (toplam > 0) {
            TextButton(onClick = onTemizle, modifier = Modifier.align(Alignment.End)) {
                Text("Tümünü temizle", color = Color.White)
            }
        }
    }
}

@Composable
fun GorevSatiri(gorev: Gorev, onDurumDegisti: (Boolean) -> Unit, onSil: () -> Unit) {
    Surface(
        onClick = { onDurumDegisti(!gorev.tamamlandi) },
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = gorev.tamamlandi,
                onCheckedChange = onDurumDegisti,
                colors = CheckboxDefaults.colors(checkedColor = Mercan)
            )
            Text(
                text = gorev.baslik,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(
                    alpha = if (gorev.tamamlandi) 0.5f else 1f
                ),
                textDecoration = if (gorev.tamamlandi) TextDecoration.LineThrough else null,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onSil) { Text("✕", color = Mercan) }
        }
    }
}