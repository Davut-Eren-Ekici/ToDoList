package com.example.todolist

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Tek bir görevin bilgileri
data class Gorev(val id: Int, val baslik: String, val tamamlandi: Boolean = false)

// ---------- Kayıt işlemleri ----------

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

fun gorevleriYukle(context: Context): List<Gorev> {
    val metin = context.getSharedPreferences("gorevler", Context.MODE_PRIVATE)
        .getString("liste", null) ?: return emptyList()
    val dizi = JSONArray(metin)
    return List(dizi.length()) { i ->
        val nesne = dizi.getJSONObject(i)
        Gorev(nesne.getInt("id"), nesne.getString("baslik"), nesne.getBoolean("tamamlandi"))
    }
}

// ---------- Renkler ----------

private val Ana = Color(0xFF4263EB)
private val AnaAcik = Color(0xFF748FFC)
private const val KULLANICI_ADI = "Davut"

private val AcikTema = lightColorScheme(
    primary = Ana,
    onPrimary = Color.White,
    background = Color(0xFFF6F7FB),
    surface = Color.White,
    onSurface = Color(0xFF1B1F3B),
    onSurfaceVariant = Color(0xFF6B7194),
    outline = Color(0xFFE3E6F0)
)

private val KoyuTema = darkColorScheme(
    primary = AnaAcik,
    onPrimary = Color(0xFF0E1330),
    background = Color(0xFF14172B),
    surface = Color(0xFF1E2238),
    onSurface = Color(0xFFEDEFFA),
    onSurfaceVariant = Color(0xFF9AA0C4),
    outline = Color(0xFF2E3354)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) KoyuTema else AcikTema) {
                GorevEkrani()
            }
        }
    }
}

// ---------- Ana ekran ----------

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
    var onayGoster by remember { mutableStateOf(false) }

    // Liste her değiştiğinde otomatik kaydet
    LaunchedEffect(gorevler.toList()) {
        gorevleriKaydet(context, gorevler)
    }

    val ekle = {
        if (yeniGorev.isNotBlank()) {
            gorevler.add(Gorev(sonrakiId++, yeniGorev.trim()))
            yeniGorev = ""
        }
    }

    if (onayGoster) {
        AlertDialog(
            onDismissRequest = { onayGoster = false },
            title = { Text("Tümünü temizle") },
            text = { Text("Bütün görevler silinecek. Bu işlem geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    gorevler.clear()
                    onayGoster = false
                }) { Text("Temizle") }
            },
            dismissButton = {
                TextButton(onClick = { onayGoster = false }) { Text("Vazgeç") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { Ust(gorevler.count { it.tamamlandi }, gorevler.size) },
        bottomBar = {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = yeniGorev,
                    onValueChange = { yeniGorev = it },
                    placeholder = { Text("Yeni görev ekle") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                FilledIconButton(
                    onClick = ekle,
                    enabled = yeniGorev.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(56.dp)
                ) {
                    Text("+", fontSize = 26.sp)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Görevler",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (gorevler.isNotEmpty()) {
                        TextButton(onClick = { onayGoster = true }) {
                            Text(
                                "Tümünü temizle",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (gorevler.isEmpty()) {
                item { BosDurum() }
            }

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

// ---------- Parçalar ----------

// Üst bölüm: tarih, karşılama, profil dairesi ve ilerleme kartı
@Composable
fun Ust(biten: Int, toplam: Int) {
    val tarih = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM, EEEE", Locale("tr", "TR")))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tarih,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Merhaba, $KULLANICI_ADI",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            // Profil fotoğrafı için ayrılan alan (bir sonraki adımda fotoğraf gelecek)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    KULLANICI_ADI.first().uppercase(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        IlerlemeKarti(biten, toplam)
    }
}

@Composable
fun IlerlemeKarti(biten: Int, toplam: Int) {
    val oran = if (toplam == 0) 0f else biten.toFloat() / toplam
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(Ana, AnaAcik)),
                RoundedCornerShape(24.dp)
            )
            .padding(20.dp)
    ) {
        Text(
            "Günlük ilerleme",
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.85f)
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "$biten",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                " / $toplam görev tamamlandı",
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(bottom = 7.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { oran },
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.25f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
fun GorevSatiri(gorev: Gorev, onDurumDegisti: (Boolean) -> Unit, onSil: () -> Unit) {
    val renkler = MaterialTheme.colorScheme
    Surface(
        onClick = { onDurumDegisti(!gorev.tamamlandi) },
        shape = RoundedCornerShape(16.dp),
        color = renkler.surface,
        border = BorderStroke(1.dp, renkler.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Yuvarlak onay işareti
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (gorev.tamamlandi) renkler.primary else Color.Transparent)
                    .border(
                        2.dp,
                        if (gorev.tamamlandi) renkler.primary
                        else renkler.onSurfaceVariant.copy(alpha = 0.4f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (gorev.tamamlandi) {
                    Text(
                        "✓",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = renkler.onPrimary
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = gorev.baslik,
                fontSize = 16.sp,
                color = if (gorev.tamamlandi) renkler.onSurfaceVariant else renkler.onSurface,
                textDecoration = if (gorev.tamamlandi) TextDecoration.LineThrough else null,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp)
            )
            IconButton(onClick = onSil) {
                Text("✕", fontSize = 14.sp, color = renkler.onSurfaceVariant.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
fun BosDurum() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("✓", fontSize = 28.sp, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Henüz görev yok",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Aşağıdaki alandan ilk görevini ekle.",
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}