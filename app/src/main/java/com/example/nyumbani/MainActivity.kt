@file:OptIn(ExperimentalMaterial3Api::class)
package com.example.nyumbani // <-- Keep your project's actual package name here

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt
import kotlin.math.sqrt

// --- NYUMBANI 60-30-10 COLOR PALETTE (BEIGE 60% · GREEN 30% · PURPLE 10%) ---
// 60% Dominant: Warm Beige Canvas & Soft Surfaces
val BgBeige = Color(0xFFF7F3EB)
val CardBeige = Color(0xFFECE4D5)
val BorderBeige = Color(0xFFD8CEBC)

// 30% Secondary: Deep Sage / Forest Green Structure
val PrimaryGreen = Color(0xFF2B5946)
val SoftGreenBg = Color(0xFFE6F0EB)
val TextDark = Color(0xFF1F2E27)
val TextMuted = Color(0xFF63736B)

// 10% Accent: Refined Amethyst Purple for Primary Actions & AI Highlights
val AccentPurple = Color(0xFF6E4794)
val SoftPurpleBg = Color(0xFFF1EBF7)

// Semantic Status Colors
val DangerRed = Color(0xFFB83B3B)
val ErrorRedBg = Color(0xFFFDECEC)
val WarningAmberBg = Color(0xFFFFF4E0)
val WarningAmberText = Color(0xFF8A5300)

// --- DATA MODELS ---
data class UserProfile(
    val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val unit: String = "",
    val estate: String = "Greenwood Estate",
    val role: String = "tenant", // "tenant" or "manager"
    val password: String = ""
)

data class BulletinPost(
    val id: String = "",
    val authorName: String = "",
    val authorPhone: String = "",
    val role: String = "tenant",
    val content: String = "",
    val timeAgo: String = "Just now",
    val pinned: Boolean = false,
    val imageBase64: String = "",
    val createdAt: Long = 0L
)

data class GalleryPhoto(
    val id: String = "",
    val caption: String = "",
    val authorName: String = "",
    val authorPhone: String = "",
    val timeAgo: String = "Just now",
    val imageBase64: String = "",
    val createdAt: Long = 0L
)

data class ServiceProvider(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val category: String = "Plumbing", // "Plumbing", "Electrical", "Other"
    val specialty: String = "",
    val rating: String = "4.8 ★"
)

data class ServiceRequest(
    val id: String = "",
    val category: String = "",
    val subCategory: String = "",
    val sentimentScore: Double = 0.0,
    val sentimentLabel: String = "",
    val aiConfidence: Int = 0,
    val xaiExplanation: String = "",
    val matchedKeywords: String = "",
    val description: String = "",
    val urgency: String = "Urgent",
    val status: String = "Pending",
    val provider: String = "Unassigned",
    val tenantName: String = "",
    val tenantPhone: String = "",
    val unit: String = "",
    val imageBase64: String = "",
    val createdAt: Long = 0L
)

val DefaultFallbackProviders = listOf(
    ServiceProvider("def_1", "Joseph Kamau", "0711 234 567", "Plumbing", "Master Plumber · Water & Pipe Specialist", "4.9 ★"),
    ServiceProvider("def_2", "Samuel Njoroge", "0722 345 678", "Plumbing", "Plumbing & Solar Water Heater Tech", "4.6 ★"),
    ServiceProvider("def_3", "Kelvin Ochieng", "0733 456 789", "Electrical", "Licensed Electrician · KPLC & Wiring", "4.9 ★"),
    ServiceProvider("def_4", "Peter Mutua", "0714 567 890", "Electrical", "Appliance, Lift & Power Systems Tech", "4.7 ★"),
    ServiceProvider("def_5", "Daniel Kiprop", "0725 678 901", "Other", "Carpentry, Doors, Locks & Windows", "4.8 ★"),
    ServiceProvider("def_6", "Sarah Wanjiru", "0716 789 012", "Other", "Sanitation, Paint & Estate Upkeep", "4.6 ★")
)

// --- BACKEND NLP ENGINE (QUIET FOR TENANTS · FULL INSIGHTS FOR ADMIN) ---
data class SentimentNlpResult(
    val isValid: Boolean,
    val serviceGroup: String,
    val subCategory: String,
    val sentimentScore: Double,
    val sentimentLabel: String,
    val autoUrgency: String,
    val confidencePercent: Int,
    val tenantSummary: String,
    val adminAnalysis: String,
    val categoryKeywords: List<String>,
    val groupProbabilities: Map<String, Int>
)

// --- IMAGE HELPERS ---
fun uriToCompressedBase64(context: android.content.Context, uri: Uri): String {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val original = BitmapFactory.decodeStream(inputStream) ?: return ""
        val maxDim = 800
        val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val scaled = Bitmap.createScaledBitmap(
            original,
            (original.width * ratio).toInt(),
            (original.height * ratio).toInt(),
            true
        )
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
        Base64.encodeToString(out.toByteArray(), Base64.DEFAULT)
    } catch (e: Exception) {
        ""
    }
}

fun base64ToBitmap(base64Str: String): Bitmap? {
    if (base64Str.isBlank()) return null
    return try {
        val bytes = Base64.decode(base64Str, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: Exception) {
        null
    }
}

object SentimentNlpEngine {

    // --- TRAINED MULTINOMIAL NAIVE BAYES + TF-IDF PARAMETERS ---
    // Trained on nyc311_hpd_2025.csv (balanced 3,014/class) + Nairobi localization
    // Model classes order: [0] = Electrical, [1] = Other, [2] = Plumbing
    private val classNames = arrayOf("Electrical", "Other", "Plumbing")
    private val classLogPriors = doubleArrayOf(-1.0986, -1.0986, -1.0986)

    // Learned feature table: word -> [idf, logP(word|Electrical), logP(word|Other), logP(word|Plumbing)]
    private val trainedModelWeights: Map<String, DoubleArray> = mapOf(
        "accumulation" to doubleArrayOf(5.1478, -8.8712, -4.29, -8.7439), "air" to doubleArrayOf(9.2253, -8.8712, -8.7962, -7.8819),
        "alarm" to doubleArrayOf(6.6104, -8.8712, -5.9282, -8.7439), "apartment" to doubleArrayOf(3.3974, -3.9838, -6.2803, -2.5495),
        "backup" to doubleArrayOf(6.6104, -5.6422, -8.7962, -8.7439), "balcony" to doubleArrayOf(6.5863, -8.8712, -5.6753, -8.7439),
        "banister" to doubleArrayOf(9.2253, -8.8712, -7.9595, -8.7439), "basin" to doubleArrayOf(5.2805, -8.8712, -8.7962, -4.2594),
        "bathtub" to doubleArrayOf(5.3403, -8.8712, -8.7962, -4.3397), "bed" to doubleArrayOf(7.2329, -8.8712, -6.0956, -8.7439),
        "bell" to doubleArrayOf(5.7806, -8.8712, -4.8667, -8.7439), "bin" to doubleArrayOf(6.6104, -8.8712, -5.6963, -8.7439),
        "blackout" to doubleArrayOf(6.6104, -5.8028, -8.7962, -8.7439), "blocked" to doubleArrayOf(5.1036, -8.8712, -5.5542, -4.7233),
        "board" to doubleArrayOf(6.6104, -5.894, -8.7962, -8.7439), "boiler" to doubleArrayOf(6.5863, -8.8712, -8.7962, -5.5461),
        "borehole" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.367), "bowl" to doubleArrayOf(5.7188, -8.8712, -8.7962, -4.6676),
        "box" to doubleArrayOf(6.3166, -5.6903, -6.5777, -8.7439), "breaker" to doubleArrayOf(5.5281, -4.8309, -8.7962, -8.7439),
        "broken" to doubleArrayOf(2.7838, -3.3922, -3.1154, -4.4326), "bugs" to doubleArrayOf(7.2329, -8.8712, -6.0956, -8.7439),
        "bulb" to doubleArrayOf(6.6104, -5.8417, -8.7962, -8.7439), "bulging" to doubleArrayOf(5.5618, -8.8712, -4.538, -8.7439),
        "burnt" to doubleArrayOf(5.9295, -5.341, -8.7962, -8.7439), "burst" to doubleArrayOf(5.9295, -8.8712, -8.7962, -5.0168),
        "buzzer" to doubleArrayOf(5.7806, -8.8712, -4.8667, -8.7439), "cabinet" to doubleArrayOf(5.3541, -8.8712, -4.3112, -8.7439),
        "cable" to doubleArrayOf(6.6104, -5.8542, -8.7962, -8.7439), "camera" to doubleArrayOf(6.6104, -8.8712, -5.9282, -8.7439),
        "cans" to doubleArrayOf(6.2464, -8.8712, -5.3425, -8.7439), "carbon" to doubleArrayOf(7.0281, -8.8712, -6.0413, -8.7439),
        "caretaker" to doubleArrayOf(6.6104, -8.8712, -5.6766, -8.7439), "cctv" to doubleArrayOf(6.6104, -8.8712, -5.9282, -8.7439),
        "ceiling" to doubleArrayOf(3.7643, -6.3689, -3.7667, -3.5845), "chipped" to doubleArrayOf(4.8772, -8.8712, -4.2362, -5.5659),
        "circuit" to doubleArrayOf(5.9295, -5.2374, -8.7962, -8.7439), "cistern" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.5797),
        "cleaning" to doubleArrayOf(6.6104, -8.8712, -5.6766, -8.7439), "clogged" to doubleArrayOf(5.5281, -8.8712, -8.7962, -4.7),
        "cockroaches" to doubleArrayOf(6.6104, -8.8712, -5.6963, -8.7439), "cold" to doubleArrayOf(6.5397, -8.8712, -8.7962, -5.3913),
        "collapsing" to doubleArrayOf(5.5199, -8.8712, -4.1799, -8.7439), "compound" to doubleArrayOf(5.9295, -8.8712, -5.216, -8.7439),
        "cooker" to doubleArrayOf(5.9295, -5.2823, -8.7962, -8.7439), "cooking" to doubleArrayOf(6.1343, -8.8712, -4.7561, -8.7439),
        "cover" to doubleArrayOf(8.9376, -7.8128, -8.7962, -8.7439), "covering" to doubleArrayOf(7.4336, -8.8712, -6.5108, -8.7439),
        "covers" to doubleArrayOf(7.2794, -6.3557, -8.7962, -8.7439), "crack" to doubleArrayOf(6.6104, -8.8712, -5.6307, -8.7439),
        "cracked" to doubleArrayOf(4.4323, -8.8712, -3.7889, -5.6465), "cracking" to doubleArrayOf(6.6104, -8.8712, -5.6849, -8.7439),
        "damaged" to doubleArrayOf(5.5364, -8.8712, -4.5621, -8.7439), "damp" to doubleArrayOf(6.0898, -8.8712, -8.7962, -4.7809),
        "dead" to doubleArrayOf(5.9295, -5.2852, -8.7962, -8.7439), "defective" to doubleArrayOf(3.8092, -3.7629, -4.1188, -8.7439),
        "detached" to doubleArrayOf(8.378, -8.8712, -8.7962, -7.239), "detector" to doubleArrayOf(6.0613, -8.8712, -5.0909, -8.7439),
        "dims" to doubleArrayOf(5.4261, -4.4217, -8.7962, -8.7439), "dirty" to doubleArrayOf(5.1881, -5.4012, -4.6496, -8.7439),
        "disconnected" to doubleArrayOf(8.9376, -8.8712, -8.7962, -7.5727), "distribution" to doubleArrayOf(6.6104, -5.894, -8.7962, -8.7439),
        "door" to doubleArrayOf(3.4781, -3.4207, -3.4747, -8.7439), "drain" to doubleArrayOf(5.5037, -8.8712, -8.7962, -4.6828),
        "drainage" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.5601), "dripping" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.6538),
        "driveway" to doubleArrayOf(6.6104, -8.8712, -5.8084, -8.7439), "drop" to doubleArrayOf(8.9376, -8.8712, -7.78, -8.7439),
        "dustbin" to doubleArrayOf(6.6104, -8.8712, -5.8528, -8.7439), "electric" to doubleArrayOf(3.5882, -3.1765, -8.7962, -8.7439),
        "electrical" to doubleArrayOf(5.2425, -4.5435, -8.7962, -8.7439), "electrician" to doubleArrayOf(6.6104, -5.8542, -8.7962, -8.7439),
        "electricity" to doubleArrayOf(4.3943, -3.7803, -8.7962, -8.7439), "elevator" to doubleArrayOf(6.6104, -5.829, -8.7962, -8.7439),
        "escape" to doubleArrayOf(7.2794, -8.8712, -6.0168, -8.7439), "estate" to doubleArrayOf(5.9295, -8.8712, -5.2948, -8.7439),
        "exit" to doubleArrayOf(6.9566, -8.8712, -5.7652, -8.7439), "exposed" to doubleArrayOf(5.3267, -4.3043, -8.7962, -8.7439),
        "extractor" to doubleArrayOf(6.6104, -5.9508, -8.7962, -8.7439), "fan" to doubleArrayOf(6.6104, -5.9508, -8.7962, -8.7439),
        "faucet" to doubleArrayOf(5.5364, -8.8712, -8.7962, -4.6671), "faulty" to doubleArrayOf(6.6104, -5.9508, -8.7962, -8.7439),
        "fence" to doubleArrayOf(6.6104, -8.8712, -5.7496, -8.7439), "fixture" to doubleArrayOf(5.1881, -4.4241, -8.7962, -8.7439),
        "flaking" to doubleArrayOf(4.9816, -8.8712, -4.0902, -8.7439), "fleas" to doubleArrayOf(8.9376, -8.8712, -7.4736, -8.7439),
        "flickering" to doubleArrayOf(6.6104, -5.8417, -8.7962, -8.7439), "flickers" to doubleArrayOf(5.4261, -4.4217, -8.7962, -8.7439),
        "flies" to doubleArrayOf(6.9227, -8.8712, -5.5261, -8.7439), "flooded" to doubleArrayOf(5.8696, -4.987, -8.7962, -8.7439),
        "flooding" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.5625), "floor" to doubleArrayOf(4.4295, -8.8712, -3.4949, -8.7439),
        "flow" to doubleArrayOf(5.5364, -8.8712, -8.7962, -4.2716), "fluctuation" to doubleArrayOf(6.6104, -5.8258, -8.7962, -8.7439),
        "flush" to doubleArrayOf(6.335, -8.8712, -8.7962, -5.3398), "frame" to doubleArrayOf(4.8517, -8.8712, -3.9719, -8.7439),
        "fridge" to doubleArrayOf(6.6104, -5.8258, -8.7962, -8.7439), "fuse" to doubleArrayOf(5.9295, -5.1983, -8.7962, -8.7439),
        "garbage" to doubleArrayOf(4.9533, -8.8712, -4.1293, -8.7439), "garden" to doubleArrayOf(6.6104, -8.8712, -5.8084, -8.7439),
        "gas" to doubleArrayOf(3.6557, -2.8979, -5.2618, -8.7439), "gate" to doubleArrayOf(6.6104, -8.8712, -5.9282, -8.7439),
        "generator" to doubleArrayOf(6.6104, -5.6422, -8.7962, -8.7439), "geyser" to doubleArrayOf(5.9295, -8.8712, -8.7962, -5.0625),
        "glass" to doubleArrayOf(5.9672, -6.9772, -5.3267, -8.7439), "guard" to doubleArrayOf(6.7686, -8.8712, -5.5502, -8.7439),
        "gutter" to doubleArrayOf(6.6104, -8.8712, -5.6981, -8.7439), "halls" to doubleArrayOf(6.8274, -5.8314, -8.7962, -8.7439),
        "hallway" to doubleArrayOf(6.6104, -8.8712, -5.6699, -8.7439), "handle" to doubleArrayOf(6.335, -8.8712, -5.8719, -6.6201),
        "hanging" to doubleArrayOf(6.2296, -5.3287, -8.163, -8.7439), "hatch" to doubleArrayOf(8.9376, -8.8712, -7.6434, -8.7439),
        "heat" to doubleArrayOf(2.9245, -8.8712, -8.7962, -1.6149), "heater" to doubleArrayOf(5.9295, -8.8712, -8.7962, -5.0057),
        "heating" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.6756), "hinge" to doubleArrayOf(6.6104, -8.8712, -5.5869, -8.7439),
        "hinges" to doubleArrayOf(6.6104, -8.8712, -5.7005, -8.7439), "hole" to doubleArrayOf(4.6927, -8.8712, -3.6795, -8.7439),
        "hood" to doubleArrayOf(6.6104, -5.9508, -8.7962, -8.7439), "hot" to doubleArrayOf(3.3064, -8.8712, -8.7962, -2.2323),
        "inspection" to doubleArrayOf(6.6104, -8.8712, -5.7878, -8.7439), "instant" to doubleArrayOf(5.9295, -8.8712, -8.7962, -4.9022),
        "intercom" to doubleArrayOf(5.7806, -8.8712, -4.8667, -8.7439), "jammed" to doubleArrayOf(6.6104, -8.8712, -5.6099, -8.7439),
        "janitor" to doubleArrayOf(7.1459, -8.8712, -5.6182, -8.7439), "key" to doubleArrayOf(6.0898, -8.8712, -5.1166, -8.7439),
        "knob" to doubleArrayOf(5.6605, -4.7715, -8.7962, -8.7439), "kplc" to doubleArrayOf(6.6104, -5.8028, -8.7962, -8.7439),
        "ladder" to doubleArrayOf(8.9376, -8.8712, -7.78, -8.7439), "latch" to doubleArrayOf(6.6104, -8.8712, -5.8316, -8.7439),
        "leak" to doubleArrayOf(5.1649, -8.8712, -8.7962, -4.0083), "leaking" to doubleArrayOf(4.2672, -8.8712, -7.8067, -3.6068),
        "lid" to doubleArrayOf(6.2464, -8.8712, -5.3425, -8.7439), "lift" to doubleArrayOf(6.6104, -5.829, -8.7962, -8.7439),
        "light" to doubleArrayOf(5.1366, -4.3125, -8.7962, -8.7439), "lighting" to doubleArrayOf(3.7309, -2.5927, -8.7962, -8.7439),
        "lights" to doubleArrayOf(6.6104, -5.8417, -8.7962, -8.7439), "lock" to doubleArrayOf(5.4113, -8.8712, -4.3621, -8.7439),
        "loose" to doubleArrayOf(4.6404, -5.0714, -4.4148, -6.8197), "loud" to doubleArrayOf(6.6104, -8.8712, -5.6547, -8.7439),
        "mailbox" to doubleArrayOf(7.6159, -8.8712, -6.4094, -8.7439), "maintenance" to doubleArrayOf(5.5118, -5.0012, -5.9598, -8.7439),
        "meter" to doubleArrayOf(5.9295, -5.2239, -8.7962, -8.7439), "mice" to doubleArrayOf(4.748, -8.8712, -3.4738, -8.7439),
        "microwave" to doubleArrayOf(6.5863, -5.7901, -8.7962, -8.7439), "mildew" to doubleArrayOf(6.6104, -8.8712, -5.5131, -8.7439),
        "mirror" to doubleArrayOf(7.839, -6.741, -8.7962, -8.7439), "missing" to doubleArrayOf(3.2904, -4.34, -3.1806, -4.7517),
        "mold" to doubleArrayOf(4.335, -8.8712, -2.8671, -8.7439), "monoxide" to doubleArrayOf(7.0281, -8.8712, -6.0413, -8.7439),
        "neighbor" to doubleArrayOf(6.6104, -8.8712, -5.6547, -8.7439), "noise" to doubleArrayOf(6.6104, -8.8712, -5.6547, -8.7439),
        "outage" to doubleArrayOf(4.1336, -3.1443, -8.7962, -8.7439), "outlet" to doubleArrayOf(4.1712, -2.9798, -8.7962, -8.7439),
        "oven" to doubleArrayOf(5.3067, -4.5688, -8.7962, -8.7439), "overflowing" to doubleArrayOf(5.9295, -8.8712, -8.7962, -4.9947),
        "overhead" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.5516), "paint" to doubleArrayOf(6.0754, -8.8712, -5.1968, -8.7439),
        "pane" to doubleArrayOf(6.1192, -8.8712, -5.3023, -8.7439), "parking" to doubleArrayOf(6.6104, -8.8712, -5.7496, -8.7439),
        "peeling" to doubleArrayOf(4.8025, -8.8712, -3.9865, -8.7439), "pests" to doubleArrayOf(3.8687, -8.8712, -2.8092, -8.7439),
        "pilot" to doubleArrayOf(5.2241, -4.384, -8.7962, -8.7439), "pipe" to doubleArrayOf(4.4891, -8.8712, -7.369, -3.8513),
        "pipework" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.6579), "plaster" to doubleArrayOf(5.9295, -8.8712, -5.0923, -8.7439),
        "plate" to doubleArrayOf(8.9376, -7.8128, -8.7962, -8.7439), "plumber" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.6579),
        "power" to doubleArrayOf(3.7901, -3.0164, -8.7962, -8.7439), "prepaid" to doubleArrayOf(6.6104, -5.7731, -8.7962, -8.7439),
        "pressure" to doubleArrayOf(6.2635, -8.8712, -8.7962, -5.1292), "radiator" to doubleArrayOf(6.6104, -8.8712, -6.9639, -5.5637),
        "railing" to doubleArrayOf(6.5863, -8.8712, -5.7459, -8.7439), "rainwater" to doubleArrayOf(6.6104, -8.8712, -5.6981, -8.7439),
        "range" to doubleArrayOf(3.7419, -3.2529, -8.7962, -8.7439), "rats" to doubleArrayOf(6.6104, -8.8712, -5.8528, -8.7439),
        "recycling" to doubleArrayOf(5.1592, -8.8712, -4.2508, -8.7439), "refrigerator" to doubleArrayOf(4.244, -3.3504, -8.7962, -8.7439),
        "repaint" to doubleArrayOf(6.6104, -8.8712, -5.6307, -8.7439), "repair" to doubleArrayOf(6.6104, -8.8712, -5.6699, -8.7439),
        "riser" to doubleArrayOf(7.4907, -8.8712, -8.7962, -6.3875), "roaches" to doubleArrayOf(5.0157, -8.8712, -3.7201, -8.7439),
        "roof" to doubleArrayOf(6.5397, -8.8712, -5.6386, -8.7439), "rubbish" to doubleArrayOf(6.6104, -8.8712, -5.8528, -8.7439),
        "rusted" to doubleArrayOf(6.335, -8.8712, -8.3339, -5.314), "sagging" to doubleArrayOf(6.2986, -8.8712, -5.2209, -8.7439),
        "scalding" to doubleArrayOf(7.4907, -8.8712, -8.7962, -6.1862), "seal" to doubleArrayOf(4.2766, -3.3829, -8.7962, -8.7439),
        "sealed" to doubleArrayOf(4.1776, -3.6711, -8.7962, -8.7439), "security" to doubleArrayOf(6.6104, -8.8712, -5.9282, -8.7439),
        "seeping" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.4918), "sewage" to doubleArrayOf(6.0613, -8.8712, -5.4654, -5.6904),
        "sewer" to doubleArrayOf(6.5627, -8.8712, -8.7962, -5.5579), "shelf" to doubleArrayOf(6.6104, -8.8712, -5.5869, -8.7439),
        "shock" to doubleArrayOf(6.6104, -5.7728, -8.7962, -8.7439), "shower" to doubleArrayOf(4.4775, -5.9591, -8.7962, -3.844),
        "signage" to doubleArrayOf(8.1267, -8.8712, -6.6662, -8.7439), "sink" to doubleArrayOf(4.8644, -8.8712, -8.7962, -4.1125),
        "sloping" to doubleArrayOf(6.3166, -8.8712, -5.2338, -8.7439), "smell" to doubleArrayOf(6.6104, -5.894, -8.7962, -8.7439),
        "smells" to doubleArrayOf(6.6104, -8.8712, -5.6963, -8.7439), "smoke" to doubleArrayOf(6.5173, -8.8712, -5.3951, -8.7439),
        "smoking" to doubleArrayOf(6.6104, -5.9109, -8.7962, -8.7439), "soaking" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.6026),
        "socket" to doubleArrayOf(5.9295, -5.1105, -8.7962, -8.7439), "sockets" to doubleArrayOf(5.9295, -5.1504, -8.7962, -8.7439),
        "solar" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.6756), "sparking" to doubleArrayOf(5.2425, -4.5686, -8.7962, -8.7439),
        "sparks" to doubleArrayOf(7.759, -6.5426, -8.7962, -8.7439), "sprinkler" to doubleArrayOf(8.9376, -8.8712, -7.4652, -8.7439),
        "stair" to doubleArrayOf(9.2253, -8.8712, -8.0218, -8.7439), "staircase" to doubleArrayOf(5.9172, -8.8712, -5.1483, -8.7439),
        "stairs" to doubleArrayOf(6.5173, -5.8757, -6.8307, -8.7439), "steam" to doubleArrayOf(7.4907, -8.8712, -8.7962, -6.3875),
        "step" to doubleArrayOf(8.378, -8.8712, -7.2218, -8.7439), "stove" to doubleArrayOf(6.2131, -5.5422, -8.7962, -8.7439),
        "streetlight" to doubleArrayOf(6.6104, -8.8712, -5.8084, -8.7439), "stuck" to doubleArrayOf(5.4956, -6.0041, -5.7438, -5.6621),
        "surge" to doubleArrayOf(6.6104, -5.829, -8.7962, -8.7439), "switch" to doubleArrayOf(3.8782, -3.4555, -8.7962, -8.7439),
        "tank" to doubleArrayOf(6.3921, -8.8712, -8.7962, -5.349), "tap" to doubleArrayOf(5.9295, -8.8712, -8.7962, -4.7096),
        "taps" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.4844), "termites" to doubleArrayOf(8.5322, -8.8712, -7.0818, -8.7439),
        "tile" to doubleArrayOf(5.699, -8.8712, -4.6754, -8.7439), "tiles" to doubleArrayOf(6.6104, -8.8712, -5.7733, -8.7439),
        "toilet" to doubleArrayOf(5.1254, -8.8712, -8.7962, -4.1509), "token" to doubleArrayOf(6.6104, -5.8028, -8.7962, -8.7439),
        "tokens" to doubleArrayOf(6.6104, -5.7731, -8.7962, -8.7439), "torn" to doubleArrayOf(7.4336, -8.8712, -6.5108, -8.7439),
        "trash" to doubleArrayOf(6.6104, -8.8712, -5.8528, -8.7439), "tripped" to doubleArrayOf(5.5281, -4.7874, -8.7962, -8.7439),
        "tripping" to doubleArrayOf(6.6104, -5.7834, -8.7962, -8.7439), "unsafe" to doubleArrayOf(6.6104, -8.8712, -5.7496, -8.7439),
        "unsanitary" to doubleArrayOf(5.4564, -5.3523, -4.9131, -8.7439), "valve" to doubleArrayOf(5.8813, -8.8712, -8.7962, -4.9601),
        "ventilation" to doubleArrayOf(6.9566, -8.8712, -5.5853, -8.7439), "voltage" to doubleArrayOf(6.6104, -5.8258, -8.7962, -8.7439),
        "wall" to doubleArrayOf(3.6207, -5.5207, -3.7055, -3.6981), "walls" to doubleArrayOf(6.6104, -8.8712, -5.5131, -8.7439),
        "washbasin" to doubleArrayOf(6.6104, -8.8712, -8.7962, -5.6026), "water" to doubleArrayOf(2.9276, -8.8712, -8.7962, -2.0149),
        "wet" to doubleArrayOf(5.8696, -4.987, -8.7962, -8.7439), "window" to doubleArrayOf(4.7442, -8.8712, -3.8609, -8.7439),
        "windows" to doubleArrayOf(6.6104, -8.8712, -5.7878, -8.7439), "wires" to doubleArrayOf(6.6104, -5.7728, -8.7962, -8.7439),
        "wiring" to doubleArrayOf(4.9768, -3.8655, -8.7962, -8.7439), "wobbly" to doubleArrayOf(7.759, -8.8712, -8.7962, -6.5636)
    )

    // --- VADER-STYLE SENTIMENT LEXICON FOR PRIORITY TRIAGE ---
    private val toneLexicon: Map<String, Double> = mapOf(
        "burst" to -0.85, "flooding" to -0.85, "flood" to -0.80, "flooded" to -0.80,
        "sparking" to -0.90, "sparks" to -0.88, "spark" to -0.85, "fire" to -0.95,
        "burning" to -0.90, "burnt" to -0.82, "smoke" to -0.88, "smoking" to -0.88,
        "shock" to -0.90, "electrocuted" to -0.95, "sewage" to -0.85, "overflowing" to -0.78,
        "overflow" to -0.75, "stuck" to -0.75, "trapped" to -0.90, "intruder" to -0.90,
        "theft" to -0.85, "dangerous" to -0.85, "danger" to -0.85, "hazard" to -0.80,
        "emergency" to -0.85, "shattered" to -0.70, "exposed" to -0.72, "soaked" to -0.68,
        "soaking" to -0.68, "terrible" to -0.65, "horrible" to -0.65, "unbearable" to -0.75,
        "disgusting" to -0.70, "worst" to -0.70, "urgent" to -0.60, "immediately" to -0.60,
        "help" to -0.55, "unsafe" to -0.75, "collapsing" to -0.85, "scalding" to -0.80,
        "leak" to -0.55, "leaking" to -0.58, "dripping" to -0.42, "broken" to -0.52,
        "blocked" to -0.50, "clogged" to -0.52, "blackout" to -0.60, "tripped" to -0.50,
        "tripping" to -0.50, "outage" to -0.58, "no" to -0.30, "not" to -0.25,
        "stopped" to -0.45, "dead" to -0.50, "jammed" to -0.48, "cracked" to -0.40,
        "crack" to -0.38, "cracking" to -0.40, "peeling" to -0.30, "smell" to -0.48,
        "smells" to -0.48, "odor" to -0.48, "stink" to -0.55, "rats" to -0.65,
        "mice" to -0.60, "pests" to -0.60, "cockroaches" to -0.60, "roaches" to -0.60,
        "mold" to -0.55, "dirty" to -0.40, "damaged" to -0.50, "faulty" to -0.45,
        "defective" to -0.45, "failed" to -0.48, "cold" to -0.35, "flickering" to -0.40,
        "flickers" to -0.40, "loose" to -0.32, "noise" to -0.38, "loud" to -0.35,
        "bad" to -0.40, "issue" to -0.20, "problem" to -0.25, "unsanitary" to -0.55,
        "please" to 0.22, "kindly" to 0.25, "thank" to 0.30, "thanks" to 0.30,
        "minor" to 0.38, "small" to 0.30, "slight" to 0.32, "slightly" to 0.30,
        "routine" to 0.40, "check" to 0.20, "inspection" to 0.28, "repaint" to 0.20,
        "whenever" to 0.35, "free" to 0.25, "convenient" to 0.35
    )

    private val boosterWords = setOf(
        "very", "extremely", "completely", "everywhere", "badly", "seriously", "totally", "heavily", "all"
    )

    fun normalizeCategoryGroup(rawCategory: String): String {
        return when (rawCategory.trim().uppercase()) {
            "PLUMBING", "WATER LEAK", "HEAT/HOT WATER" -> "Plumbing"
            "ELECTRICAL", "ELECTRIC", "APPLIANCE", "ELEVATOR" -> "Electrical"
            else -> "Other"
        }
    }

    private fun resolveSubCategory(group: String, matchedWords: Set<String>): String {
        return when (group) {
            "Plumbing" -> when {
                matchedWords.any { it in setOf("burst", "leak", "leaking", "flooding", "overflowing", "seeping", "damp") } -> "Water Leak & Pipework"
                matchedWords.any { it in setOf("shower", "heater", "geyser", "hot", "boiler", "heat", "solar", "heating") } -> "Hot Water / Instant Shower"
                matchedWords.any { it in setOf("toilet", "flush", "cistern", "blocked", "clogged", "drain", "drainage", "sewer", "sewage") } -> "Toilet & Drainage Blockage"
                else -> "General Plumbing & Taps"
            }
            "Electrical" -> when {
                matchedWords.any { it in setOf("sparking", "sparks", "wires", "wiring", "shock", "socket", "sockets", "outlet", "exposed") } -> "Sockets & Wiring Hazard"
                matchedWords.any { it in setOf("blackout", "tripped", "tripping", "breaker", "fuse", "kplc", "token", "tokens", "meter", "power", "outage") } -> "Power Outage & Breaker"
                matchedWords.any { it in setOf("fridge", "refrigerator", "stove", "oven", "cooker", "microwave", "lift", "elevator", "generator", "range") } -> "Appliance / Generator System"
                else -> "Lighting & Electrical Fitting"
            }
            else -> when {
                matchedWords.any { it in setOf("door", "window", "windows", "lock", "hinge", "hinges", "glass", "pane", "key", "handle", "latch", "frame") } -> "Doors, Locks & Windows"
                matchedWords.any { it in setOf("garbage", "trash", "rubbish", "smells", "rats", "mice", "pests", "cockroaches", "roaches", "cleaning", "bin", "dustbin", "mold") } -> "Sanitation, Cleaning & Pests"
                matchedWords.any { it in setOf("security", "gate", "guard", "cctv", "camera", "alarm", "fence", "unsafe", "detector") } -> "Estate Security & Safety"
                matchedWords.any { it in setOf("paint", "repaint", "plaster", "wall", "walls", "tile", "tiles", "floor", "stairs", "staircase", "peeling", "crack", "cracked") } -> "Walls, Paint & Flooring"
                else -> "General Estate Maintenance"
            }
        }
    }

    fun analyzeComplaint(rawInput: String): SentimentNlpResult {
        val cleaned = rawInput.lowercase().trim()
        val tokens = Regex("[a-z]{2,}").findAll(cleaned).map { it.value }.toList()

        // Guardrail 1: Require at least 2 valid alphabetic words
        if (tokens.size < 2) {
            return SentimentNlpResult(
                isValid = false,
                serviceGroup = "INVALID",
                subCategory = "Too Short",
                sentimentScore = 0.0,
                sentimentLabel = "None",
                autoUrgency = "Normal",
                confidencePercent = 0,
                tenantSummary = "Please write a brief sentence describing the maintenance issue so we can route it to the right team.",
                adminAnalysis = "Rejected: Input had fewer than 2 valid words.",
                categoryKeywords = emptyList(),
                groupProbabilities = emptyMap()
            )
        }

        // Step 1: Compute Term Frequency (TF) over trained 248-word vocabulary
        val termFreqs = mutableMapOf<String, Int>()
        for (token in tokens) {
            if (trainedModelWeights.containsKey(token)) {
                termFreqs[token] = (termFreqs[token] ?: 0) + 1
            }
        }

        // Guardrail 2: Reject inputs with zero hits in the trained TF-IDF vocabulary
        if (termFreqs.isEmpty()) {
            return SentimentNlpResult(
                isValid = false,
                serviceGroup = "INVALID",
                subCategory = "Unrecognized Issue",
                sentimentScore = 0.0,
                sentimentLabel = "Out of Domain",
                autoUrgency = "Normal",
                confidencePercent = 0,
                tenantSummary = "We couldn't identify a household or estate issue in that message. Try mentioning the item involved (e.g., sink, socket, door, or garbage).",
                adminAnalysis = "Rejected: 0 tokens matched the trained TF-IDF maintenance vocabulary.",
                categoryKeywords = emptyList(),
                groupProbabilities = emptyMap()
            )
        }

        // Step 2: Compute L2-normalized TF-IDF vector (exact scikit-learn TfidfVectorizer math)
        val rawTfIdf = mutableMapOf<String, Double>()
        var sumSquares = 0.0
        for ((word, count) in termFreqs) {
            val idf = trainedModelWeights[word]!![0]
            val weight = count * idf
            rawTfIdf[word] = weight
            sumSquares += weight * weight
        }
        val l2Norm = kotlin.math.sqrt(sumSquares)

        // Step 3: Multinomial Naive Bayes Joint Log-Likelihood (exact scikit-learn MultinomialNB math)
        // jll[c] = class_log_prior[c] + sum(x_i * feature_log_prob[c, i])
        val jll = doubleArrayOf(classLogPriors[0], classLogPriors[1], classLogPriors[2])
        for ((word, rawWeight) in rawTfIdf) {
            val xVal = rawWeight / l2Norm
            val params = trainedModelWeights[word]!!
            jll[0] += xVal * params[1] // Electrical
            jll[1] += xVal * params[2] // Other
            jll[2] += xVal * params[3] // Plumbing
        }

        // Step 4: Softmax with log-sum-exp stabilization -> exact posterior probabilities
        val maxJll = maxOf(jll[0], jll[1], jll[2])
        val exp0 = kotlin.math.exp(jll[0] - maxJll)
        val exp1 = kotlin.math.exp(jll[1] - maxJll)
        val exp2 = kotlin.math.exp(jll[2] - maxJll)
        val expSum = exp0 + exp1 + exp2

        val probs = doubleArrayOf(exp0 / expSum, exp1 / expSum, exp2 / expSum)
        val bestIdx = when {
            probs[0] >= probs[1] && probs[0] >= probs[2] -> 0
            probs[1] >= probs[0] && probs[1] >= probs[2] -> 1
            else -> 2
        }

        val winningGroup = classNames[bestIdx]
        val winningConfidence = (probs[bestIdx] * 100.0).roundToInt().coerceIn(1, 100)

        val probMap = mapOf(
            "Electrical" to (probs[0] * 100.0).roundToInt(),
            "Other" to (probs[1] * 100.0).roundToInt(),
            "Plumbing" to (probs[2] * 100.0).roundToInt()
        )

        // Step 5: VADER-Style Sentiment Polarity Analysis -> Automatic Urgency Triage
        var rawToneSum = 0.0
        val hasBooster = tokens.any { it in boosterWords }
        val hasExclamation = rawInput.contains("!")

        for (token in tokens) {
            val weight = toneLexicon[token]
            if (weight != null) {
                rawToneSum += if (hasBooster && weight < 0) weight * 1.25 else weight
            }
        }
        if (hasExclamation && rawToneSum < 0) rawToneSum -= 0.20
        if (rawToneSum == 0.0) rawToneSum = -0.22

        val compoundScoreRaw = rawToneSum / kotlin.math.sqrt((rawToneSum * rawToneSum) + 1.5)
        val compoundScore = ((compoundScoreRaw * 100.0).roundToInt() / 100.0).coerceIn(-0.99, 0.99)

        val (toneLabel, autoUrgency) = when {
            compoundScore <= -0.55 -> Pair("High Distress", "Emergency")
            compoundScore <= -0.15 -> Pair("Concerned", "Urgent")
            else -> Pair("Calm / Routine", "Normal")
        }

        // Rank matched keywords by their TF-IDF weight so the most influential cues appear first
        val rankedKeywords = rawTfIdf.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(4)

        val subCat = resolveSubCategory(winningGroup, termFreqs.keys)
        val tenantSummary = "Matched to $winningGroup ($subCat) based on: ${rankedKeywords.joinToString(", ")}."
        val adminAnalysis = "Category: $winningGroup ($winningConfidence% match) · Tone: $toneLabel · Priority: $autoUrgency · Cues: ${rankedKeywords.joinToString(", ")}"

        return SentimentNlpResult(
            isValid = true,
            serviceGroup = winningGroup,
            subCategory = subCat,
            sentimentScore = compoundScore,
            sentimentLabel = toneLabel,
            autoUrgency = autoUrgency,
            confidencePercent = winningConfidence,
            tenantSummary = tenantSummary,
            adminAnalysis = adminAnalysis,
            categoryKeywords = rankedKeywords,
            groupProbabilities = probMap
        )
    }
}
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        val db = FirebaseFirestore.getInstance()

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = AccentPurple,
                    onPrimary = Color.White,
                    secondary = PrimaryGreen,
                    onSecondary = BgBeige,
                    tertiary = AccentPurple,
                    background = BgBeige,
                    surface = Color.White,
                    onBackground = TextDark,
                    onSurface = TextDark
                )
            ) {
                NyumbaniApp(db)
            }
        }
    }
}

@Composable
fun NyumbaniApp(db: FirebaseFirestore) {
    val context = LocalContext.current

    var currentScreen by remember { mutableStateOf("login") }
    var currentUser by remember { mutableStateOf<UserProfile?>(null) }

    // Service & AI State
    var selectedCategory by remember { mutableStateOf("Plumbing") }
    var pendingDescription by remember { mutableStateOf("") }
    var pendingUrgency by remember { mutableStateOf("Urgent") }
    var pendingNlpResult by remember { mutableStateOf<SentimentNlpResult?>(null) }
    var pendingEvidenceBase64 by remember { mutableStateOf("") }
    var selectedServiceTab by remember { mutableStateOf("All") }

    var selectedGalleryPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }

    // Live Firestore Collections
    val posts = remember { mutableStateListOf<BulletinPost>() }
    val galleryPhotos = remember { mutableStateListOf<GalleryPhoto>() }
    val requests = remember { mutableStateListOf<ServiceRequest>() }
    val providers = remember { mutableStateListOf<ServiceProvider>() }
    val tenants = remember { mutableStateListOf<UserProfile>() }

    // Real-time Firestore listeners
    LaunchedEffect(Unit) {
        db.collection("posts").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val fetched = snapshot.documents.map { doc ->
                    BulletinPost(
                        id = doc.id,
                        authorName = doc.getString("authorName") ?: "",
                        authorPhone = doc.getString("authorPhone") ?: "",
                        role = doc.getString("role") ?: "tenant",
                        content = doc.getString("content") ?: "",
                        timeAgo = doc.getString("timeAgo") ?: "Just now",
                        pinned = doc.getBoolean("pinned") ?: false,
                        imageBase64 = doc.getString("imageBase64") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                }.sortedWith(compareByDescending<BulletinPost> { it.pinned }.thenByDescending { it.createdAt })
                posts.clear()
                posts.addAll(fetched)
            }
        }

        db.collection("photos").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val fetchedPhotos = snapshot.documents.map { doc ->
                    GalleryPhoto(
                        id = doc.id,
                        caption = doc.getString("caption") ?: "Estate photo",
                        authorName = doc.getString("authorName") ?: "Resident",
                        authorPhone = doc.getString("authorPhone") ?: "",
                        timeAgo = doc.getString("timeAgo") ?: "Just now",
                        imageBase64 = doc.getString("imageBase64") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                }.sortedByDescending { it.createdAt }
                galleryPhotos.clear()
                galleryPhotos.addAll(fetchedPhotos)
            }
        }

        db.collection("service_requests").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val fetchedRequests = snapshot.documents.map { doc ->
                    val rawCat = doc.getString("category") ?: "Other"
                    val normalizedGroup = SentimentNlpEngine.normalizeCategoryGroup(rawCat)
                    ServiceRequest(
                        id = doc.id,
                        category = normalizedGroup,
                        subCategory = doc.getString("subCategory") ?: rawCat,
                        sentimentScore = doc.getDouble("sentimentScore") ?: -0.35,
                        sentimentLabel = doc.getString("sentimentLabel") ?: "Concerned",
                        aiConfidence = (doc.getLong("aiConfidence") ?: 88L).toInt(),
                        xaiExplanation = doc.getString("xaiExplanation") ?: "",
                        matchedKeywords = doc.getString("matchedKeywords") ?: "",
                        description = doc.getString("description") ?: "",
                        urgency = doc.getString("urgency") ?: "Normal",
                        status = doc.getString("status") ?: "Pending",
                        provider = doc.getString("provider") ?: "Unassigned",
                        tenantName = doc.getString("tenantName") ?: "",
                        tenantPhone = doc.getString("tenantPhone") ?: "",
                        unit = doc.getString("unit") ?: "",
                        imageBase64 = doc.getString("imageBase64") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                }.sortedByDescending { it.createdAt }
                requests.clear()
                requests.addAll(fetchedRequests)
            }
        }

        db.collection("providers").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val fetchedProviders = snapshot.documents.map { doc ->
                    ServiceProvider(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        phone = doc.getString("phone") ?: "",
                        category = doc.getString("category") ?: "Other",
                        specialty = doc.getString("specialty") ?: "",
                        rating = doc.getString("rating") ?: "4.8 ★"
                    )
                }.sortedBy { it.name }
                providers.clear()
                providers.addAll(fetchedProviders)
            }
        }

        db.collection("users").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                val fetchedTenants = snapshot.documents.map { doc ->
                    UserProfile(
                        id = doc.id,
                        fullName = doc.getString("fullName") ?: "Resident",
                        phone = doc.getString("phone") ?: "",
                        unit = doc.getString("unit") ?: "",
                        estate = doc.getString("estate") ?: "Greenwood Estate",
                        role = doc.getString("role") ?: "tenant",
                        password = doc.getString("password") ?: ""
                    )
                }.filter { it.role != "manager" }.sortedBy { it.unit }
                tenants.clear()
                tenants.addAll(fetchedTenants)
            }
        }
    }

    val isAdmin = currentUser?.role == "manager"
    val showBottomBar = currentScreen in listOf("home", "board", "gallery", "services", "profile")

    Scaffold(
        containerColor = BgBeige,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = Color.White, tonalElevation = 4.dp) {
                    val navItems = listOf(
                        Triple("home", "Home", Icons.Default.Home),
                        Triple("board", "Board", Icons.Default.Forum),
                        Triple("gallery", "Photos", Icons.Default.PhotoLibrary),
                        Triple("services", "Services", Icons.Default.Build),
                        Triple("profile", "Profile", Icons.Default.Person)
                    )
                    navItems.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = currentScreen == route,
                            onClick = { currentScreen = route },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PrimaryGreen,
                                selectedTextColor = PrimaryGreen,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                                indicatorColor = SoftGreenBg
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (currentScreen) {
                // 01. LOGIN SCREEN
                "login" -> {
                    var phone by remember { mutableStateOf("") }
                    var password by remember { mutableStateOf("") }
                    var isLoggingIn by remember { mutableStateOf(false) }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(PrimaryGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Apartment, contentDescription = null, tint = BgBeige, modifier = Modifier.size(34.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Nyumbani", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("Your estate, in one place", fontSize = 13.sp, color = TextMuted)
                        Spacer(Modifier.height(24.dp))

                        OutlinedTextField(
                            value = phone, onValueChange = { phone = it },
                            label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = password, onValueChange = { password = it },
                            label = { Text("Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(18.dp))

                        Button(
                            enabled = !isLoggingIn,
                            onClick = {
                                val cleanPhone = phone.trim()
                                val cleanPass = password.trim()
                                if (cleanPhone.isEmpty() || cleanPass.isEmpty()) {
                                    Toast.makeText(context, "Enter phone number and password", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                // Super-User Admin Check
                                if (cleanPhone == "0722000222" && cleanPass == "1234") {
                                    currentUser = UserProfile(
                                        id = "admin_master",
                                        fullName = "David Mwangi",
                                        phone = cleanPhone,
                                        unit = "Admin Office",
                                        role = "manager"
                                    )
                                    currentScreen = "home"
                                    return@Button
                                }

                                isLoggingIn = true
                                db.collection("users")
                                    .whereEqualTo("phone", cleanPhone)
                                    .get()
                                    .addOnSuccessListener { docs ->
                                        isLoggingIn = false
                                        val matchedDoc = docs.documents.firstOrNull { it.getString("password") == cleanPass }
                                        if (matchedDoc != null) {
                                            currentUser = UserProfile(
                                                id = matchedDoc.id,
                                                fullName = matchedDoc.getString("fullName") ?: "Resident",
                                                phone = cleanPhone,
                                                unit = matchedDoc.getString("unit") ?: "",
                                                estate = matchedDoc.getString("estate") ?: "Greenwood Estate",
                                                role = "tenant"
                                            )
                                            currentScreen = "home"
                                        } else {
                                            Toast.makeText(context, "Invalid phone number or password", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .addOnFailureListener { e ->
                                        isLoggingIn = false
                                        Toast.makeText(context, "Login error: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(if (isLoggingIn) "Logging in..." else "Log in", fontWeight = FontWeight.Bold)
                        }

                        TextButton(onClick = { currentScreen = "signup" }) {
                            Text("New here? Create an account", color = AccentPurple, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // 01b. SIGN UP SCREEN
                "signup" -> {
                    var name by remember { mutableStateOf("") }
                    var phone by remember { mutableStateOf("") }
                    var unit by remember { mutableStateOf("") }
                    var pass by remember { mutableStateOf("") }
                    var isRegistering by remember { mutableStateOf(false) }

                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Create account", "Join Greenwood Estate", onBack = { currentScreen = "login" })
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone number") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("House / unit number") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())

                            Spacer(Modifier.height(6.dp))

                            Button(
                                enabled = !isRegistering,
                                onClick = {
                                    val cleanName = name.trim()
                                    val cleanPhone = phone.trim()
                                    val cleanUnit = unit.trim()
                                    val cleanPass = pass.trim()

                                    if (cleanName.isBlank() || cleanPhone.isBlank() || cleanUnit.isBlank() || cleanPass.isBlank()) {
                                        Toast.makeText(context, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    if (cleanPhone == "0722 000 222" || cleanPhone == "0722000222") {
                                        Toast.makeText(context, "This phone number is reserved", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }

                                    isRegistering = true
                                    db.collection("users").whereEqualTo("phone", cleanPhone).get()
                                        .addOnSuccessListener { existing ->
                                            if (!existing.isEmpty) {
                                                isRegistering = false
                                                Toast.makeText(context, "An account with this phone already exists", Toast.LENGTH_SHORT).show()
                                            } else {
                                                val userMap = hashMapOf(
                                                    "fullName" to cleanName,
                                                    "phone" to cleanPhone,
                                                    "unit" to cleanUnit,
                                                    "password" to cleanPass,
                                                    "estate" to "Greenwood Estate",
                                                    "role" to "tenant"
                                                )
                                                db.collection("users").add(userMap)
                                                    .addOnSuccessListener { docRef ->
                                                        isRegistering = false
                                                        currentUser = UserProfile(docRef.id, cleanName, cleanPhone, cleanUnit, "Greenwood Estate", "tenant")
                                                        Toast.makeText(context, "Account created!", Toast.LENGTH_SHORT).show()
                                                        currentScreen = "home"
                                                    }
                                                    .addOnFailureListener { e ->
                                                        isRegistering = false
                                                        Toast.makeText(context, "Registration failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                                    }
                                            }
                                        }
                                        .addOnFailureListener { e ->
                                            isRegistering = false
                                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                            ) { Text(if (isRegistering) "Creating account..." else "Create account") }
                        }
                    }
                }

                // 02. HOME SCREEN
                "home" -> {
                    val user = currentUser ?: UserProfile()
                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Home", user.estate)
                        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Surface(
                                    color = CardBeige,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(14.dp))
                                ) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text("Good morning,", fontSize = 12.sp, color = TextMuted)
                                        Text(user.fullName.substringBefore(" "), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                        Text("${user.estate} · Unit ${user.unit}", fontSize = 12.sp, color = PrimaryGreen, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            // ADMIN-ONLY QUICK BANNER ON HOME SCREEN
                            if (isAdmin) {
                                item {
                                    Surface(
                                        color = PrimaryGreen,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().clickable { currentScreen = "admin" }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(
                                                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(AccentPurple),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                                }
                                                Column {
                                                    Text("Admin Control Panel", color = BgBeige, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                    Text(
                                                        "Requests (${requests.size}) · Providers (${providers.size}) · Tenants (${tenants.size})",
                                                        color = BgBeige.copy(alpha = 0.85f),
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = BgBeige)
                                        }
                                    }
                                }
                            }

                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Estate news (${posts.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextMuted)
                                    Text("See all", fontSize = 12.sp, color = AccentPurple, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { currentScreen = "board" })
                                }
                            }
                            if (posts.isEmpty()) {
                                item {
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(11.dp),
                                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(11.dp)).clickable { currentScreen = "newpost" }
                                    ) {
                                        Text("No bulletin posts yet. Tap here to share an update!", modifier = Modifier.padding(14.dp), fontSize = 12.sp, color = TextMuted)
                                    }
                                }
                            } else {
                                items(posts.take(2)) { post ->
                                    val canDeletePost = isAdmin || (post.authorPhone.isNotEmpty() && post.authorPhone == user.phone)
                                    PostCard(
                                        post = post,
                                        canDelete = canDeletePost,
                                        onClick = { currentScreen = "board" },
                                        onDelete = {
                                            db.collection("posts").document(post.id).delete()
                                                .addOnSuccessListener { Toast.makeText(context, "Post deleted", Toast.LENGTH_SHORT).show() }
                                        }
                                    )
                                }
                            }

                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Recent photos (${galleryPhotos.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextMuted)
                                    Text("Open gallery", fontSize = 12.sp, color = AccentPurple, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { currentScreen = "gallery" })
                                }
                                Spacer(Modifier.height(6.dp))
                                if (galleryPhotos.isEmpty()) {
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(11.dp),
                                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(11.dp)).clickable { currentScreen = "upload" }
                                    ) {
                                        Text("No photos uploaded yet. Tap to add a photo to the gallery.", modifier = Modifier.padding(14.dp), fontSize = 12.sp, color = TextMuted)
                                    }
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(galleryPhotos.take(6)) { photoItem ->
                                            val bmp = remember(photoItem.imageBase64) { base64ToBitmap(photoItem.imageBase64) }
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = photoItem.caption,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(92.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .border(1.dp, BorderBeige, RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            selectedGalleryPhoto = photoItem
                                                            currentScreen = "photo"
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Text("Quick actions", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextMuted)
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    QuickTile("Bulletin", Icons.Default.Forum, Modifier.weight(1f)) { currentScreen = "board" }
                                    QuickTile("Services", Icons.Default.Build, Modifier.weight(1f)) { currentScreen = "services" }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    QuickTile("Photos", Icons.Default.PhotoLibrary, Modifier.weight(1f)) { currentScreen = "gallery" }
                                    QuickTile("Profile", Icons.Default.Person, Modifier.weight(1f)) { currentScreen = "profile" }
                                }
                            }
                        }
                    }
                }

                // 03. BULLETIN BOARD
                "board" -> {
                    val user = currentUser ?: UserProfile()
                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Bulletin board", "Tenants and management")
                        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item {
                                Button(
                                    onClick = { currentScreen = "newpost" },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("+ New post", fontWeight = FontWeight.Bold) }
                            }
                            if (posts.isEmpty()) {
                                item {
                                    Text(
                                        "The bulletin board is empty. Tap '+ New post' to add text and photos.",
                                        color = TextMuted,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(top = 12.dp)
                                    )
                                }
                            } else {
                                items(posts) { post ->
                                    val canDeletePost = isAdmin || (post.authorPhone.isNotEmpty() && post.authorPhone == user.phone)
                                    PostCard(
                                        post = post,
                                        canDelete = canDeletePost,
                                        onClick = {},
                                        onDelete = {
                                            db.collection("posts").document(post.id).delete()
                                                .addOnSuccessListener { Toast.makeText(context, "Post deleted", Toast.LENGTH_SHORT).show() }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 03b. NEW POST
                "newpost" -> {
                    var postText by remember { mutableStateOf("") }
                    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
                    var isPosting by remember { mutableStateOf(false) }
                    val user = currentUser ?: UserProfile()

                    val imagePicker = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.GetContent()
                    ) { uri: Uri? ->
                        selectedImageUri = uri
                    }

                    val previewBitmap = remember(selectedImageUri) {
                        selectedImageUri?.let { uri ->
                            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                        }
                    }

                    Column(Modifier.fillMaxSize()) {
                        TopHeader("New post", "Share with your neighbours", onBack = { currentScreen = "board" })
                        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                OutlinedTextField(
                                    value = postText, onValueChange = { postText = it },
                                    label = { Text("Write something...") },
                                    modifier = Modifier.fillMaxWidth().height(120.dp)
                                )
                            }
                            item {
                                Text("Add a photo (optional)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextMuted)
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    color = CardBeige,
                                    shape = RoundedCornerShape(11.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { imagePicker.launch("image/*") }
                                ) {
                                    if (previewBitmap != null) {
                                        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Image(
                                                bitmap = previewBitmap.asImageBitmap(),
                                                contentDescription = "Selected photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(8.dp))
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text("Tap to change photo", fontSize = 12.sp, color = AccentPurple, fontWeight = FontWeight.SemiBold)
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.padding(vertical = 26.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(28.dp))
                                            Spacer(Modifier.height(6.dp))
                                            Text("Choose image from device", fontSize = 13.sp, color = TextDark, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                            item {
                                Button(
                                    enabled = !isPosting,
                                    onClick = {
                                        if (postText.isNotBlank() || selectedImageUri != null) {
                                            isPosting = true
                                            val encodedImage = selectedImageUri?.let { uriToCompressedBase64(context, it) } ?: ""
                                            val newPost = hashMapOf(
                                                "authorName" to user.fullName,
                                                "authorPhone" to user.phone,
                                                "role" to user.role,
                                                "content" to postText,
                                                "timeAgo" to "Just now",
                                                "pinned" to (user.role == "manager"),
                                                "imageBase64" to encodedImage,
                                                "createdAt" to System.currentTimeMillis()
                                            )
                                            db.collection("posts").add(newPost)
                                                .addOnSuccessListener {
                                                    isPosting = false
                                                    Toast.makeText(context, "Posted to bulletin!", Toast.LENGTH_SHORT).show()
                                                    currentScreen = "board"
                                                }
                                                .addOnFailureListener { e ->
                                                    isPosting = false
                                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                                }
                                        } else {
                                            Toast.makeText(context, "Write a message or choose a photo", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                                ) {
                                    Text(if (isPosting) "Posting..." else "Post")
                                }
                            }
                        }
                    }
                }

                // 04. PHOTO GALLERY
                "gallery" -> {
                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Photo gallery", "${galleryPhotos.size} photos")
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = { currentScreen = "upload" },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("+ Upload photo", fontWeight = FontWeight.Bold)
                            }

                            if (galleryPhotos.isEmpty()) {
                                Surface(
                                    color = CardBeige,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { currentScreen = "upload" }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(36.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text("No photos in the gallery yet", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
                                        Text("Tap '+ Upload photo' above to add your own pictures.", fontSize = 12.sp, color = TextMuted)
                                    }
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(galleryPhotos.size) { idx ->
                                        val photoItem = galleryPhotos[idx]
                                        val bmp = remember(photoItem.imageBase64) { base64ToBitmap(photoItem.imageBase64) }
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = photoItem.caption,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        selectedGalleryPhoto = photoItem
                                                        currentScreen = "photo"
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 04b. FULL PHOTO VIEW SCREEN
                "photo" -> {
                    val photoItem = selectedGalleryPhoto
                    val user = currentUser ?: UserProfile()
                    var isDeleting by remember { mutableStateOf(false) }

                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Photo", "Community gallery", onBack = { currentScreen = "gallery" })
                        if (photoItem != null) {
                            val bmp = remember(photoItem.imageBase64) { base64ToBitmap(photoItem.imageBase64) }
                            val canDeletePhoto = isAdmin || (photoItem.authorPhone.isNotEmpty() && photoItem.authorPhone == user.phone)

                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = photoItem.caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                Text(photoItem.caption.ifBlank { "Estate photo" }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Text("by ${photoItem.authorName} · ${photoItem.timeAgo}", fontSize = 12.sp, color = TextMuted)

                                if (canDeletePhoto) {
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(
                                        enabled = !isDeleting,
                                        onClick = {
                                            if (photoItem.id.isNotEmpty()) {
                                                isDeleting = true
                                                db.collection("photos").document(photoItem.id).delete()
                                                    .addOnSuccessListener {
                                                        isDeleting = false
                                                        selectedGalleryPhoto = null
                                                        Toast.makeText(context, "Photo deleted", Toast.LENGTH_SHORT).show()
                                                        currentScreen = "gallery"
                                                    }
                                                    .addOnFailureListener { e ->
                                                        isDeleting = false
                                                        Toast.makeText(context, "Delete failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                                    }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(46.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete photo", modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isDeleting) "Deleting..." else "Delete photo", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // 04c. UPLOAD PHOTO SCREEN
                "upload" -> {
                    var caption by remember { mutableStateOf("") }
                    var selectedUri by remember { mutableStateOf<Uri?>(null) }
                    var isUploading by remember { mutableStateOf(false) }
                    val user = currentUser ?: UserProfile()

                    val galleryPicker = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.GetContent()
                    ) { uri: Uri? ->
                        selectedUri = uri
                    }

                    val previewBmp = remember(selectedUri) {
                        selectedUri?.let { uri ->
                            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                        }
                    }

                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Upload photo", "Add to estate gallery", onBack = { currentScreen = "gallery" })
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                color = CardBeige,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().clickable { galleryPicker.launch("image/*") }
                            ) {
                                if (previewBmp != null) {
                                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Image(
                                            bitmap = previewBmp.asImageBitmap(),
                                            contentDescription = "Preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text("Tap to pick a different photo", fontSize = 12.sp, color = AccentPurple, fontWeight = FontWeight.SemiBold)
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier.padding(vertical = 44.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(34.dp))
                                        Spacer(Modifier.height(8.dp))
                                        Text("Choose a photo from device", fontSize = 13.sp, color = TextDark, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = caption,
                                onValueChange = { caption = it },
                                label = { Text("Caption (e.g., Community clean-up day)") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                enabled = !isUploading,
                                onClick = {
                                    val uri = selectedUri
                                    if (uri == null) {
                                        Toast.makeText(context, "Please choose a photo first", Toast.LENGTH_SHORT).show()
                                    } else {
                                        isUploading = true
                                        val encoded = uriToCompressedBase64(context, uri)
                                        val photoData = hashMapOf(
                                            "caption" to caption.ifBlank { "Community photo" },
                                            "authorName" to user.fullName,
                                            "authorPhone" to user.phone,
                                            "timeAgo" to "Just now",
                                            "imageBase64" to encoded,
                                            "createdAt" to System.currentTimeMillis()
                                        )
                                        db.collection("photos").add(photoData)
                                            .addOnSuccessListener {
                                                isUploading = false
                                                Toast.makeText(context, "Photo uploaded to gallery!", Toast.LENGTH_SHORT).show()
                                                currentScreen = "gallery"
                                            }
                                            .addOnFailureListener { e ->
                                                isUploading = false
                                                Toast.makeText(context, "Upload failed: ${e.message}", Toast.LENGTH_LONG).show()
                                            }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                            ) {
                                Text(if (isUploading) "Uploading..." else "Upload")
                            }
                        }
                    }
                }

                // 05. SERVICES (SLEEK SMART ROUTING — CLEAN FOR TENANTS, FULL ANALYSIS FOR ADMIN)
                "services" -> {
                    val user = currentUser ?: UserProfile()
                    var aiComplaintInput by remember { mutableStateOf("") }
                    var latestNlpPrediction by remember { mutableStateOf<SentimentNlpResult?>(null) }
                    var evidenceUri by remember { mutableStateOf<Uri?>(null) }
                    var previewEvidenceBitmap by remember { mutableStateOf<Bitmap?>(null) }

                    val evidencePicker = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.GetContent()
                    ) { uri: Uri? ->
                        evidenceUri = uri
                        previewEvidenceBitmap = uri?.let {
                            context.contentResolver.openInputStream(it)?.use { stream -> BitmapFactory.decodeStream(stream) }
                        }
                    }

                    val groupTabs = listOf("All", "Plumbing", "Electrical", "Other")
                    val visibleRequests = if (isAdmin) {
                        requests
                    } else {
                        requests.filter { it.tenantPhone == user.phone || it.tenantPhone.isEmpty() }
                    }
                    val filteredRequests = if (selectedServiceTab == "All") {
                        visibleRequests
                    } else {
                        visibleRequests.filter { it.category.equals(selectedServiceTab, ignoreCase = true) }
                    }

                    val categories = listOf(
                        "Plumbing" to Icons.Default.Plumbing,
                        "Electrical" to Icons.Default.Bolt,
                        "Other" to Icons.Default.Handyman
                    )

                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Services", "Maintenance & Support · Unit ${user.unit}")
                        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

                            // 1. SLEEK REPORT ISSUE CARD
                            item {
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(14.dp))
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(
                                                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(SoftPurpleBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentPurple, modifier = Modifier.size(18.dp))
                                            }
                                            Column {
                                                Text("Report a Maintenance Issue", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
                                                Text(
                                                    "Describe the problem and we'll automatically group and prioritize it.",
                                                    fontSize = 11.sp,
                                                    color = TextMuted
                                                )
                                            }
                                        }

                                        OutlinedTextField(
                                            value = aiComplaintInput,
                                            onValueChange = { aiComplaintInput = it },
                                            label = { Text("What needs fixing? (e.g., Kitchen sink pipe is leaking)") },
                                            modifier = Modifier.fillMaxWidth(),
                                            minLines = 2
                                        )

                                        // Optional Evidence Photo Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            OutlinedButton(
                                                onClick = { evidencePicker.launch("image/*") },
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrimaryGreen)
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    if (previewEvidenceBitmap != null) "Change Photo" else "Add Photo Evidence",
                                                    fontSize = 12.sp,
                                                    color = PrimaryGreen
                                                )
                                            }
                                            if (previewEvidenceBitmap != null) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Image(
                                                        bitmap = previewEvidenceBitmap!!.asImageBitmap(),
                                                        contentDescription = "Evidence thumbnail",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(6.dp)).border(1.dp, BorderBeige, RoundedCornerShape(6.dp))
                                                    )
                                                    IconButton(onClick = { evidenceUri = null; previewEvidenceBitmap = null }, modifier = Modifier.size(24.dp)) {
                                                        Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = DangerRed, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                val result = SentimentNlpEngine.analyzeComplaint(aiComplaintInput)
                                                latestNlpPrediction = result
                                                if (result.isValid) {
                                                    selectedCategory = result.serviceGroup
                                                    pendingDescription = aiComplaintInput.trim()
                                                    pendingUrgency = result.autoUrgency
                                                    pendingNlpResult = result
                                                    pendingEvidenceBase64 = evidenceUri?.let { uriToCompressedBase64(context, it) } ?: ""
                                                    selectedServiceTab = result.serviceGroup
                                                }
                                            },
                                            enabled = aiComplaintInput.isNotBlank(),
                                            modifier = Modifier.fillMaxWidth().height(44.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Categorize & Continue", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // 2. SLEEK SMART ROUTING SUMMARY CARD (NO VADER/MATH CLUTTER FOR TENANTS)
                            latestNlpPrediction?.let { pred ->
                                item {
                                    Surface(
                                        color = if (pred.isValid) SoftGreenBg else ErrorRedBg,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, if (pred.isValid) PrimaryGreen else DangerRed, RoundedCornerShape(12.dp))
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (pred.isValid) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Surface(color = AccentPurple, shape = RoundedCornerShape(16.dp)) {
                                                            Text(
                                                                pred.serviceGroup,
                                                                color = Color.White,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                        Text(
                                                            pred.subCategory,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = TextDark
                                                        )
                                                    }
                                                    Surface(
                                                        color = if (pred.autoUrgency == "Emergency") ErrorRedBg else WarningAmberBg,
                                                        shape = RoundedCornerShape(16.dp)
                                                    ) {
                                                        Text(
                                                            pred.autoUrgency,
                                                            color = if (pred.autoUrgency == "Emergency") DangerRed else WarningAmberText,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }

                                                Text(
                                                    text = pred.tenantSummary,
                                                    fontSize = 12.sp,
                                                    color = TextDark
                                                )

                                                // Admin-only clean diagnostic insight strip
                                                if (isAdmin) {
                                                    Surface(
                                                        color = SoftPurpleBg,
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text("Admin AI Analysis", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AccentPurple)
                                                            Text(pred.adminAnalysis, fontSize = 11.sp, color = TextDark)
                                                        }
                                                    }
                                                }

                                                Button(
                                                    onClick = {
                                                        aiComplaintInput = ""
                                                        evidenceUri = null
                                                        previewEvidenceBitmap = null
                                                        currentScreen = "matched"
                                                    },
                                                    modifier = Modifier.fillMaxWidth().height(42.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text("Select ${pred.serviceGroup} Specialist", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BgBeige)
                                                }
                                            } else {
                                                Text(
                                                    text = "More detail needed",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = DangerRed
                                                )
                                                Text(
                                                    text = pred.tenantSummary,
                                                    fontSize = 12.sp,
                                                    color = TextDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. MANUAL QUICK TILES
                            item {
                                Text("Or choose a category directly", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TextMuted)
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    categories.forEach { (cat, icon) ->
                                        QuickTile(cat, icon, Modifier.weight(1f)) {
                                            selectedCategory = cat
                                            currentScreen = "request"
                                        }
                                    }
                                }
                            }

                            // 4. GROUPED FILTER TABS
                            item {
                                Text("Your requests (${visibleRequests.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextMuted)
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(groupTabs) { tab ->
                                        val count = if (tab == "All") visibleRequests.size else visibleRequests.count { it.category.equals(tab, ignoreCase = true) }
                                        FilterChip(
                                            selected = selectedServiceTab == tab,
                                            onClick = { selectedServiceTab = tab },
                                            label = { Text("$tab ($count)", fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SoftPurpleBg,
                                                selectedLabelColor = AccentPurple
                                            )
                                        )
                                    }
                                }
                            }

                            if (filteredRequests.isEmpty()) {
                                item {
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(11.dp),
                                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(11.dp))
                                    ) {
                                        Text(
                                            "No requests in '$selectedServiceTab' yet.",
                                            modifier = Modifier.padding(14.dp),
                                            fontSize = 12.sp,
                                            color = TextMuted
                                        )
                                    }
                                }
                            } else {
                                items(filteredRequests) { req ->
                                    val reqBitmap = remember(req.imageBase64) { base64ToBitmap(req.imageBase64) }
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(12.dp))
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "${req.category} · ${req.subCategory.ifBlank { req.category }}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = TextDark
                                                )
                                                Surface(
                                                    color = when (req.status) {
                                                        "Completed" -> SoftGreenBg
                                                        "In progress" -> SoftPurpleBg
                                                        else -> CardBeige
                                                    },
                                                    shape = RoundedCornerShape(20.dp)
                                                ) {
                                                    Text(
                                                        text = req.status,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        fontSize = 10.sp,
                                                        color = when (req.status) {
                                                            "Completed" -> PrimaryGreen
                                                            "In progress" -> AccentPurple
                                                            else -> TextDark
                                                        },
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                            Text(req.description, fontSize = 13.sp, color = TextDark)
                                            if (reqBitmap != null) {
                                                Image(
                                                    bitmap = reqBitmap.asImageBitmap(),
                                                    contentDescription = "Evidence photo",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(8.dp))
                                                )
                                            }
                                            Text(
                                                text = "Priority: ${req.urgency} · Assigned: ${req.provider} · Unit ${req.unit}",
                                                fontSize = 11.sp,
                                                color = TextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 05b. REQUEST SERVICE FORM
                "request" -> {
                    var desc by remember { mutableStateOf("") }
                    var urgency by remember { mutableStateOf("Urgent") }
                    var formError by remember { mutableStateOf<String?>(null) }
                    var evidenceUri by remember { mutableStateOf<Uri?>(null) }
                    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }
                    val user = currentUser ?: UserProfile()

                    val formPhotoPicker = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.GetContent()
                    ) { uri: Uri? ->
                        evidenceUri = uri
                        previewBmp = uri?.let {
                            context.contentResolver.openInputStream(it)?.use { stream -> BitmapFactory.decodeStream(stream) }
                        }
                    }

                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Request: $selectedCategory", "Unit ${user.unit}", onBack = { currentScreen = "services" })
                        Column(
                            Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = desc,
                                onValueChange = {
                                    desc = it
                                    formError = null
                                },
                                label = { Text("Describe the issue (e.g., Kitchen tap leaking)") },
                                modifier = Modifier.fillMaxWidth().height(110.dp)
                            )

                            Surface(
                                color = CardBeige,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().clickable { formPhotoPicker.launch("image/*") }
                            ) {
                                if (previewBmp != null) {
                                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Image(
                                            bitmap = previewBmp!!.asImageBitmap(),
                                            contentDescription = "Evidence preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                        Text("Tap to change photo", fontSize = 11.sp, color = AccentPurple, modifier = Modifier.padding(top = 4.dp))
                                    }
                                } else {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                        Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Attach photo evidence (optional)", fontSize = 13.sp, color = TextDark, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            formError?.let { msg ->
                                Surface(
                                    color = ErrorRedBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().border(1.dp, DangerRed, RoundedCornerShape(10.dp))
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text("More detail needed", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DangerRed)
                                        Text(msg, fontSize = 12.sp, color = TextDark)
                                    }
                                }
                            }

                            Text("Priority", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Normal", "Urgent", "Emergency").forEach { level ->
                                    FilterChip(
                                        selected = urgency == level,
                                        onClick = { urgency = level },
                                        label = { Text(level) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SoftPurpleBg,
                                            selectedLabelColor = AccentPurple
                                        )
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val nlpResult = SentimentNlpEngine.analyzeComplaint(desc)
                                    if (!nlpResult.isValid) {
                                        formError = nlpResult.tenantSummary
                                        return@Button
                                    }
                                    selectedCategory = nlpResult.serviceGroup
                                    pendingDescription = desc.trim()
                                    pendingUrgency = nlpResult.autoUrgency
                                    pendingNlpResult = nlpResult
                                    pendingEvidenceBase64 = evidenceUri?.let { uriToCompressedBase64(context, it) } ?: ""
                                    selectedServiceTab = nlpResult.serviceGroup
                                    currentScreen = "matched"
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                            ) { Text("Find a Specialist", fontWeight = FontWeight.Bold) }
                        }
                    }
                }

                // 05c. MATCHED PROVIDERS
                "matched" -> {
                    val activeDirectory = if (providers.isNotEmpty()) providers.toList() else DefaultFallbackProviders
                    val categoryProviders = activeDirectory.filter { it.category.equals(selectedCategory, ignoreCase = true) }
                        .ifEmpty { activeDirectory }

                    var selectedProviderName by remember(selectedCategory, categoryProviders) {
                        mutableStateOf(categoryProviders.firstOrNull()?.name ?: "Unassigned")
                    }
                    val user = currentUser ?: UserProfile()
                    val nlpInfo = pendingNlpResult

                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Matched $selectedCategory Providers", "Vetted for Greenwood Estate", onBack = { currentScreen = "services" })
                        LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

                            if (nlpInfo != null && nlpInfo.isValid) {
                                item {
                                    Surface(
                                        color = SoftGreenBg,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().border(1.dp, PrimaryGreen, RoundedCornerShape(10.dp))
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "${nlpInfo.serviceGroup} · ${nlpInfo.subCategory}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = PrimaryGreen
                                            )
                                            Text(
                                                "Priority: ${nlpInfo.autoUrgency} · ${nlpInfo.tenantSummary}",
                                                fontSize = 12.sp,
                                                color = TextDark
                                            )
                                        }
                                    }
                                }
                            }

                            items(categoryProviders) { prov ->
                                val isSelected = selectedProviderName == prov.name
                                val initials = prov.name.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(11.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(if (isSelected) 2.dp else 1.dp, if (isSelected) AccentPurple else BorderBeige, RoundedCornerShape(11.dp))
                                        .clickable { selectedProviderName = prov.name }
                                ) {
                                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(38.dp).clip(CircleShape).background(PrimaryGreen), contentAlignment = Alignment.Center) {
                                            Text(initials.ifBlank { "PR" }, color = BgBeige, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(prov.name, fontWeight = FontWeight.Bold, color = TextDark)
                                            Text("${prov.specialty} · ${prov.rating}", fontSize = 11.sp, color = TextMuted)
                                            if (prov.phone.isNotBlank()) {
                                                Text(prov.phone, fontSize = 11.sp, color = PrimaryGreen)
                                            }
                                        }
                                        if (isSelected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AccentPurple)
                                    }
                                }
                            }

                            item {
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        val reqData = hashMapOf(
                                            "category" to selectedCategory,
                                            "subCategory" to (nlpInfo?.subCategory ?: selectedCategory),
                                            "sentimentScore" to (nlpInfo?.sentimentScore ?: -0.35),
                                            "sentimentLabel" to (nlpInfo?.sentimentLabel ?: "Concerned"),
                                            "aiConfidence" to (nlpInfo?.confidencePercent ?: 90),
                                            "xaiExplanation" to (nlpInfo?.adminAnalysis ?: ""),
                                            "matchedKeywords" to (nlpInfo?.categoryKeywords?.joinToString(", ") ?: ""),
                                            "description" to pendingDescription,
                                            "urgency" to pendingUrgency,
                                            "status" to "Pending",
                                            "provider" to selectedProviderName,
                                            "tenantName" to user.fullName,
                                            "tenantPhone" to user.phone,
                                            "unit" to user.unit,
                                            "imageBase64" to pendingEvidenceBase64,
                                            "createdAt" to System.currentTimeMillis()
                                        )
                                        db.collection("service_requests").add(reqData).addOnSuccessListener {
                                            pendingEvidenceBase64 = ""
                                            Toast.makeText(context, "Booked $selectedProviderName ($selectedCategory)!", Toast.LENGTH_SHORT).show()
                                            selectedServiceTab = selectedCategory
                                            currentScreen = "services"
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                                ) { Text("Book $selectedProviderName", fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }

                // 06. PROFILE (ADMIN BUTTON STRICTLY VISIBLE ONLY TO ADMIN)
                "profile" -> {
                    val user = currentUser ?: UserProfile()
                    Column(Modifier.fillMaxSize()) {
                        TopHeader("Profile", user.estate)
                        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(72.dp).clip(CircleShape).background(PrimaryGreen), contentAlignment = Alignment.Center) {
                                Text(user.fullName.take(2).uppercase(), color = BgBeige, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(user.fullName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("Unit ${user.unit} · ${user.estate}", fontSize = 13.sp, color = TextMuted)

                            Surface(color = if (isAdmin) SoftPurpleBg else SoftGreenBg, shape = RoundedCornerShape(20.dp)) {
                                Text(
                                    if (isAdmin) "Estate Manager (Admin)" else "Tenant",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isAdmin) AccentPurple else PrimaryGreen
                                )
                            }

                            Surface(color = Color.White, shape = RoundedCornerShape(11.dp), modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(11.dp))) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("Phone", fontSize = 11.sp, color = TextMuted)
                                    Text(user.phone, fontSize = 14.sp, color = TextDark)
                                }
                            }

                            if (isAdmin) {
                                Button(
                                    onClick = { currentScreen = "admin" },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                                ) {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Admin Dashboard (Requests, Providers & Tenants)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedButton(
                                onClick = { currentUser = null; currentScreen = "login" },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Log out", color = PrimaryGreen) }
                        }
                    }
                }

                // 07. ADMIN-ONLY DASHBOARD (STRICT ROLE GUARD)
                "admin" -> {
                    if (isAdmin) {
                        AdminDashboardScreen(
                            db = db,
                            requests = requests,
                            providers = providers,
                            tenants = tenants,
                            onBack = { currentScreen = "profile" }
                        )
                    } else {
                        LaunchedEffect(Unit) { currentScreen = "home" }
                    }
                }
            }
        }
    }
}

// =========================================================================
// ADMIN-ONLY DASHBOARD:
//   Tab 1: Service Requests, Media Evidence & Clean AI Analysis + Routing
//   Tab 2: Trusted Service Providers Directory (CRUD)
//   Tab 3: Tenants Management (CRUD)
// =========================================================================
@Composable
fun AdminDashboardScreen(
    db: FirebaseFirestore,
    requests: List<ServiceRequest>,
    providers: List<ServiceProvider>,
    tenants: List<UserProfile>,
    onBack: () -> Unit
) {
    var activeAdminTab by remember { mutableStateOf(0) }
    val adminTabs = listOf(
        "Requests (${requests.size})",
        "Providers (${providers.size})",
        "Tenants (${tenants.size})"
    )

    Column(Modifier.fillMaxSize().background(BgBeige)) {
        TopHeader("Estate Admin Panel", "Requests · Trusted Providers · Tenant CRUD", onBack = onBack)

        TabRow(
            selectedTabIndex = activeAdminTab,
            containerColor = Color.White,
            contentColor = AccentPurple
        ) {
            adminTabs.forEachIndexed { index, title ->
                Tab(
                    selected = activeAdminTab == index,
                    onClick = { activeAdminTab = index },
                    text = {
                        Text(
                            title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeAdminTab == index) AccentPurple else TextMuted
                        )
                    }
                )
            }
        }

        when (activeAdminTab) {
            0 -> AdminRequestsAndRoutingTab(db = db, requests = requests, providers = providers)
            1 -> AdminProvidersDirectoryTab(db = db, providers = providers)
            2 -> AdminTenantsCrudTab(db = db, tenants = tenants)
        }
    }
}

// --- ADMIN TAB 1: SERVICE REQUESTS, MEDIA REVIEW, AI ANALYSIS & ROUTING ---
@Composable
fun AdminRequestsAndRoutingTab(
    db: FirebaseFirestore,
    requests: List<ServiceRequest>,
    providers: List<ServiceProvider>
) {
    val context = LocalContext.current
    var categoryFilter by remember { mutableStateOf("All") }
    var statusFilter by remember { mutableStateOf("All") }

    var requestToRoute by remember { mutableStateOf<ServiceRequest?>(null) }
    var fullScreenPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val availableProviders = if (providers.isNotEmpty()) providers else DefaultFallbackProviders

    val filteredRequests = requests.filter { req ->
        val matchesCat = categoryFilter == "All" || req.category.equals(categoryFilter, ignoreCase = true)
        val matchesStatus = statusFilter == "All" || req.status.equals(statusFilter, ignoreCase = true)
        matchesCat && matchesStatus
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox("${requests.count { it.status == "Pending" }}", "Pending", Modifier.weight(1f))
                StatBox("${requests.count { it.status == "In progress" }}", "In Progress", Modifier.weight(1f))
                StatBox("${requests.count { it.imageBase64.isNotBlank() }}", "With Media", Modifier.weight(1f))
            }
        }

        item {
            Text("Filter by Service Category", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("All", "Plumbing", "Electrical", "Other")) { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text(cat, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SoftPurpleBg,
                            selectedLabelColor = AccentPurple
                        )
                    )
                }
            }
        }

        item {
            Text("Filter by Status", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("All", "Pending", "In progress", "Completed")) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SoftGreenBg,
                            selectedLabelColor = PrimaryGreen
                        )
                    )
                }
            }
        }

        if (filteredRequests.isEmpty()) {
            item {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(11.dp))
                ) {
                    Text(
                        "No service requests match the current filter.",
                        modifier = Modifier.padding(16.dp),
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }
            }
        } else {
            items(filteredRequests, key = { it.id }) { req ->
                val evidenceBmp = remember(req.imageBase64) { base64ToBitmap(req.imageBase64) }

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(12.dp))
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Header Row
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "${req.category} · ${req.urgency}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (req.urgency == "Emergency") DangerRed else TextDark
                                )
                                Text(
                                    text = "${req.tenantName.ifBlank { "Tenant" }} · Unit ${req.unit} · ${req.tenantPhone}",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                            Surface(
                                color = when (req.status) {
                                    "Completed" -> SoftGreenBg
                                    "In progress" -> SoftPurpleBg
                                    else -> CardBeige
                                },
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = req.status,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (req.status) {
                                        "Completed" -> PrimaryGreen
                                        "In progress" -> AccentPurple
                                        else -> TextDark
                                    }
                                )
                            }
                        }

                        // Tenant Message
                        Text(req.description, fontSize = 13.sp, color = TextDark)

                        // Sleek Admin-Only AI Analysis Box
                        Surface(
                            color = SoftPurpleBg,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentPurple, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "AI Analysis · ${req.category} (${req.aiConfidence}% match)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentPurple
                                    )
                                }
                                Text(
                                    text = "Issue: ${req.subCategory.ifBlank { req.category }} · Tone: ${req.sentimentLabel.ifBlank { "Concerned" }} · Priority: ${req.urgency}",
                                    fontSize = 11.sp,
                                    color = TextDark
                                )
                                if (req.matchedKeywords.isNotBlank()) {
                                    Text(
                                        text = "Detected cues: ${req.matchedKeywords} · Assigned: ${req.provider}",
                                        fontSize = 11.sp,
                                        color = TextMuted
                                    )
                                } else {
                                    Text(
                                        text = "Assigned Specialist: ${req.provider}",
                                        fontSize = 11.sp,
                                        color = TextMuted
                                    )
                                }
                            }
                        }

                        // Evidence Media Preview
                        if (evidenceBmp != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Uploaded Evidence Photo (Tap to enlarge):", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                                Image(
                                    bitmap = evidenceBmp.asImageBitmap(),
                                    contentDescription = "Tenant evidence photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, BorderBeige, RoundedCornerShape(8.dp))
                                        .clickable { fullScreenPhotoBitmap = evidenceBmp }
                                )
                            }
                        }

                        // Admin Actions Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { requestToRoute = req },
                                modifier = Modifier.weight(1f).height(36.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.AssignmentInd, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Assign / Route", fontSize = 11.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    val nextStatus = when (req.status) {
                                        "Pending" -> "In progress"
                                        "In progress" -> "Completed"
                                        else -> "Pending"
                                    }
                                    db.collection("service_requests").document(req.id)
                                        .update("status", nextStatus)
                                        .addOnSuccessListener {
                                            Toast.makeText(context, "Status set to $nextStatus", Toast.LENGTH_SHORT).show()
                                        }
                                },
                                modifier = Modifier.weight(1f).height(36.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Next Status", fontSize = 11.sp, color = PrimaryGreen)
                            }

                            IconButton(
                                onClick = {
                                    db.collection("service_requests").document(req.id).delete()
                                        .addOnSuccessListener { Toast.makeText(context, "Request deleted", Toast.LENGTH_SHORT).show() }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete request", tint = DangerRed)
                            }
                        }
                    }
                }
            }
        }
    }

    // FULL-SCREEN EVIDENCE PHOTO VIEWER DIALOG
    fullScreenPhotoBitmap?.let { bmp ->
        Dialog(onDismissRequest = { fullScreenPhotoBitmap = null }) {
            Surface(shape = RoundedCornerShape(14.dp), color = Color.White) {
                Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Evidence Photo Review", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextDark)
                    Spacer(Modifier.height(8.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Full evidence photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { fullScreenPhotoBitmap = null },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Close") }
                }
            }
        }
    }

    // REQUEST ROUTING & SPECIALIST ASSIGNMENT DIALOG
    requestToRoute?.let { req ->
        var targetCategory by remember(req.id) { mutableStateOf(req.category.ifBlank { "Plumbing" }) }
        val sortedSpecialists = availableProviders.sortedByDescending { it.category.equals(targetCategory, ignoreCase = true) }
        var selectedSpecialist by remember(req.id, targetCategory) {
            mutableStateOf(
                sortedSpecialists.firstOrNull { it.name == req.provider }?.name
                    ?: sortedSpecialists.firstOrNull()?.name
                    ?: "Unassigned"
            )
        }

        AlertDialog(
            onDismissRequest = { requestToRoute = null },
            title = { Text("Route & Assign Specialist", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Issue: \"${req.description}\"", fontSize = 12.sp, color = TextMuted)
                    Text("1. Confirm / Transfer Category:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Plumbing", "Electrical", "Other").forEach { cat ->
                            FilterChip(
                                selected = targetCategory == cat,
                                onClick = { targetCategory = cat },
                                label = { Text(cat, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SoftPurpleBg,
                                    selectedLabelColor = AccentPurple
                                )
                            )
                        }
                    }

                    Text("2. Assign Designated Provider:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    sortedSpecialists.forEach { prov ->
                        val isMatch = prov.category.equals(targetCategory, ignoreCase = true)
                        val isChosen = selectedSpecialist == prov.name
                        Surface(
                            color = if (isChosen) SoftPurpleBg else Color.White,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(if (isChosen) 2.dp else 1.dp, if (isChosen) AccentPurple else BorderBeige, RoundedCornerShape(8.dp))
                                .clickable { selectedSpecialist = prov.name }
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${prov.name} (${prov.category})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = TextDark
                                    )
                                    Text(
                                        text = "${prov.specialty} · ${prov.phone}",
                                        fontSize = 11.sp,
                                        color = if (isMatch) PrimaryGreen else TextMuted
                                    )
                                }
                                if (isChosen) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AccentPurple)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                    onClick = {
                        db.collection("service_requests").document(req.id)
                            .update(
                                mapOf(
                                    "category" to targetCategory,
                                    "provider" to selectedSpecialist,
                                    "status" to "In progress"
                                )
                            )
                            .addOnSuccessListener {
                                Toast.makeText(context, "Routed ($targetCategory) to $selectedSpecialist", Toast.LENGTH_SHORT).show()
                                requestToRoute = null
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(context, "Routing failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                ) { Text("Assign Now") }
            },
            dismissButton = {
                TextButton(onClick = { requestToRoute = null }) { Text("Cancel", color = PrimaryGreen) }
            }
        )
    }
}

// --- ADMIN TAB 2: TRUSTED SERVICE PROVIDERS DIRECTORY (CRUD) ---
@Composable
fun AdminProvidersDirectoryTab(
    db: FirebaseFirestore,
    providers: List<ServiceProvider>
) {
    val context = LocalContext.current
    var filterCategory by remember { mutableStateOf("All") }
    var showProviderDialog by remember { mutableStateOf(false) }
    var editingProvider by remember { mutableStateOf<ServiceProvider?>(null) }
    var providerToDelete by remember { mutableStateOf<ServiceProvider?>(null) }

    val visibleProviders = if (filterCategory == "All") {
        providers
    } else {
        providers.filter { it.category.equals(filterCategory, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = {
                    editingProvider = null
                    showProviderDialog = true
                },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Trusted Provider", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (providers.isEmpty()) {
            item {
                OutlinedButton(
                    onClick = {
                        DefaultFallbackProviders.forEach { sample ->
                            db.collection("providers").add(
                                hashMapOf(
                                    "name" to sample.name,
                                    "phone" to sample.phone,
                                    "category" to sample.category,
                                    "specialty" to sample.specialty,
                                    "rating" to sample.rating
                                )
                            )
                        }
                        Toast.makeText(context, "Loaded starter vetted providers!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Load Starter Vetted Nairobi Providers", color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("All", "Plumbing", "Electrical", "Other")) { cat ->
                    val count = if (cat == "All") providers.size else providers.count { it.category.equals(cat, ignoreCase = true) }
                    FilterChip(
                        selected = filterCategory == cat,
                        onClick = { filterCategory = cat },
                        label = { Text("$cat ($count)", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SoftPurpleBg,
                            selectedLabelColor = AccentPurple
                        )
                    )
                }
            }
        }

        if (visibleProviders.isEmpty()) {
            item {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(11.dp))
                ) {
                    Text(
                        "No vetted providers in this category yet. Tap '+ Add Trusted Provider' above.",
                        modifier = Modifier.padding(16.dp),
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }
            }
        } else {
            items(visibleProviders, key = { it.id }) { prov ->
                val initials = prov.name.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(12.dp))
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(PrimaryGreen), contentAlignment = Alignment.Center) {
                            Text(initials.ifBlank { "PR" }, color = BgBeige, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(prov.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
                                Surface(color = SoftPurpleBg, shape = RoundedCornerShape(12.dp)) {
                                    Text(
                                        prov.category,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AccentPurple
                                    )
                                }
                            }
                            Text(prov.specialty.ifBlank { "General Technician" }, fontSize = 12.sp, color = TextDark)
                            Text("${prov.phone} · ${prov.rating}", fontSize = 11.sp, color = TextMuted)
                        }
                        IconButton(onClick = { editingProvider = prov; showProviderDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit provider", tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { providerToDelete = prov }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete provider", tint = DangerRed, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showProviderDialog) {
        var name by remember(editingProvider) { mutableStateOf(editingProvider?.name ?: "") }
        var phone by remember(editingProvider) { mutableStateOf(editingProvider?.phone ?: "") }
        var category by remember(editingProvider) { mutableStateOf(editingProvider?.category ?: "Plumbing") }
        var specialty by remember(editingProvider) { mutableStateOf(editingProvider?.specialty ?: "") }
        var rating by remember(editingProvider) { mutableStateOf(editingProvider?.rating ?: "4.8 ★") }

        AlertDialog(
            onDismissRequest = { showProviderDialog = false },
            title = { Text(if (editingProvider == null) "Add Trusted Provider" else "Edit Provider", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Technician / Company Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Service Category:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Plumbing", "Electrical", "Other").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SoftPurpleBg,
                                    selectedLabelColor = AccentPurple
                                )
                            )
                        }
                    }
                    OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text("Specialty (e.g., Pipe leaks & solar heaters)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rating, onValueChange = { rating = it }, label = { Text("Rating (e.g., 4.9 ★)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                    onClick = {
                        if (name.isBlank() || phone.isBlank()) {
                            Toast.makeText(context, "Enter provider name and phone", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val data = hashMapOf(
                            "name" to name.trim(),
                            "phone" to phone.trim(),
                            "category" to category,
                            "specialty" to specialty.trim().ifBlank { "$category Specialist" },
                            "rating" to rating.trim().ifBlank { "4.8 ★" }
                        )
                        val existing = editingProvider
                        if (existing == null) {
                            db.collection("providers").add(data).addOnSuccessListener {
                                Toast.makeText(context, "Provider added to directory!", Toast.LENGTH_SHORT).show()
                                showProviderDialog = false
                            }
                        } else {
                            db.collection("providers").document(existing.id).update(data as Map<String, Any>).addOnSuccessListener {
                                Toast.makeText(context, "Provider updated!", Toast.LENGTH_SHORT).show()
                                showProviderDialog = false
                            }
                        }
                    }
                ) { Text(if (editingProvider == null) "Save Provider" else "Update") }
            },
            dismissButton = {
                TextButton(onClick = { showProviderDialog = false }) { Text("Cancel", color = PrimaryGreen) }
            }
        )
    }

    providerToDelete?.let { prov ->
        AlertDialog(
            onDismissRequest = { providerToDelete = null },
            title = { Text("Remove Trusted Provider?") },
            text = { Text("Remove ${prov.name} (${prov.category}) from your vetted service providers directory?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    onClick = {
                        db.collection("providers").document(prov.id).delete().addOnSuccessListener {
                            Toast.makeText(context, "${prov.name} removed", Toast.LENGTH_SHORT).show()
                            providerToDelete = null
                        }
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { providerToDelete = null }) { Text("Cancel", color = PrimaryGreen) }
            }
        )
    }
}

// --- ADMIN TAB 3: TENANTS CRUD MANAGEMENT ---
@Composable
fun AdminTenantsCrudTab(
    db: FirebaseFirestore,
    tenants: List<UserProfile>
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showTenantDialog by remember { mutableStateOf(false) }
    var editingTenant by remember { mutableStateOf<UserProfile?>(null) }
    var tenantToDelete by remember { mutableStateOf<UserProfile?>(null) }

    val filteredTenants = if (searchQuery.isBlank()) {
        tenants
    } else {
        val q = searchQuery.trim().lowercase()
        tenants.filter {
            it.fullName.lowercase().contains(q) ||
                    it.phone.lowercase().contains(q) ||
                    it.unit.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = {
                    editingTenant = null
                    showTenantDialog = true
                },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add New Tenant", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search tenants by name, unit, or phone...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PrimaryGreen) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filteredTenants.isEmpty()) {
            item {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(11.dp))
                ) {
                    Text(
                        if (tenants.isEmpty()) "No registered tenants yet. Tap '+ Add New Tenant' to create one."
                        else "No tenants matched \"$searchQuery\".",
                        modifier = Modifier.padding(16.dp),
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }
            }
        } else {
            items(filteredTenants, key = { it.id }) { tenant ->
                val initials = tenant.fullName.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, BorderBeige, RoundedCornerShape(12.dp))
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(SoftGreenBg), contentAlignment = Alignment.Center) {
                            Text(initials.ifBlank { "TN" }, color = PrimaryGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(tenant.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
                            Text("Unit ${tenant.unit} · ${tenant.estate}", fontSize = 12.sp, color = PrimaryGreen, fontWeight = FontWeight.Medium)
                            Text("Phone: ${tenant.phone}", fontSize = 11.sp, color = TextMuted)
                        }
                        IconButton(onClick = { editingTenant = tenant; showTenantDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit tenant", tint = PrimaryGreen, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { tenantToDelete = tenant }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete tenant", tint = DangerRed, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showTenantDialog) {
        var fullName by remember(editingTenant) { mutableStateOf(editingTenant?.fullName ?: "") }
        var phone by remember(editingTenant) { mutableStateOf(editingTenant?.phone ?: "") }
        var unit by remember(editingTenant) { mutableStateOf(editingTenant?.unit ?: "") }
        var password by remember(editingTenant) { mutableStateOf(editingTenant?.password ?: "") }

        AlertDialog(
            onDismissRequest = { showTenantDialog = false },
            title = { Text(if (editingTenant == null) "Register New Tenant" else "Edit Tenant Details", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("House / Unit Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Login Password") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                    onClick = {
                        val cleanName = fullName.trim()
                        val cleanPhone = phone.trim()
                        val cleanUnit = unit.trim()
                        val cleanPass = password.trim()

                        if (cleanName.isBlank() || cleanPhone.isBlank() || cleanUnit.isBlank() || cleanPass.isBlank()) {
                            Toast.makeText(context, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (cleanPhone == "0722000222" || cleanPhone == "0722 000 222") {
                            Toast.makeText(context, "Admin phone number is reserved", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val tenantData = hashMapOf(
                            "fullName" to cleanName,
                            "phone" to cleanPhone,
                            "unit" to cleanUnit,
                            "password" to cleanPass,
                            "estate" to "Greenwood Estate",
                            "role" to "tenant"
                        )

                        val existing = editingTenant
                        if (existing == null) {
                            db.collection("users").whereEqualTo("phone", cleanPhone).get()
                                .addOnSuccessListener { dupes ->
                                    if (!dupes.isEmpty) {
                                        Toast.makeText(context, "A tenant with this phone already exists", Toast.LENGTH_SHORT).show()
                                    } else {
                                        db.collection("users").add(tenantData).addOnSuccessListener {
                                            Toast.makeText(context, "Tenant created!", Toast.LENGTH_SHORT).show()
                                            showTenantDialog = false
                                        }
                                    }
                                }
                        } else {
                            db.collection("users").document(existing.id).update(tenantData as Map<String, Any>)
                                .addOnSuccessListener {
                                    Toast.makeText(context, "Tenant updated!", Toast.LENGTH_SHORT).show()
                                    showTenantDialog = false
                                }
                        }
                    }
                ) { Text(if (editingTenant == null) "Create Tenant" else "Save Changes") }
            },
            dismissButton = {
                TextButton(onClick = { showTenantDialog = false }) { Text("Cancel", color = PrimaryGreen) }
            }
        )
    }

    tenantToDelete?.let { tenant ->
        AlertDialog(
            onDismissRequest = { tenantToDelete = null },
            title = { Text("Delete Tenant Account?") },
            text = { Text("Permanently remove ${tenant.fullName} (Unit ${tenant.unit}) from Greenwood Estate?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                    onClick = {
                        db.collection("users").document(tenant.id).delete().addOnSuccessListener {
                            Toast.makeText(context, "${tenant.fullName} deleted", Toast.LENGTH_SHORT).show()
                            tenantToDelete = null
                        }
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { tenantToDelete = null }) { Text("Cancel", color = PrimaryGreen) }
            }
        )
    }
}

// --- REUSABLE UI COMPONENTS ---
@Composable
fun TopHeader(title: String, subtitle: String, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().background(PrimaryGreen).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(title, color = BgBeige, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = BgBeige.copy(alpha = 0.78f), fontSize = 12.sp)
        }
        if (onBack != null) {
            Text("Back", color = BgBeige, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onBack() })
        }
    }
}

@Composable
fun PostCard(post: BulletinPost, canDelete: Boolean, onClick: () -> Unit, onDelete: (() -> Unit)? = null) {
    val postBitmap = remember(post.imageBase64) { base64ToBitmap(post.imageBase64) }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(11.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, if (post.pinned) PrimaryGreen else BorderBeige, RoundedCornerShape(11.dp)).clickable { onClick() }
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(post.authorName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextDark)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(color = if (post.role == "manager") SoftPurpleBg else SoftGreenBg, shape = RoundedCornerShape(20.dp)) {
                        Text(
                            post.role,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (post.role == "manager") AccentPurple else PrimaryGreen
                        )
                    }
                    if (canDelete && onDelete != null && post.id.isNotEmpty()) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete post",
                            tint = DangerRed,
                            modifier = Modifier.size(18.dp).clickable { onDelete() }
                        )
                    }
                }
            }
            if (post.content.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(post.content, fontSize = 13.sp, color = TextDark)
            }
            if (postBitmap != null) {
                Spacer(Modifier.height(8.dp))
                Image(
                    bitmap = postBitmap.asImageBitmap(),
                    contentDescription = "Post image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(8.dp))
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(post.timeAgo, fontSize = 11.sp, color = TextMuted)
        }
    }
}

@Composable
fun QuickTile(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = CardBeige,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, BorderBeige, RoundedCornerShape(12.dp)).clickable { onClick() }
    ) {
        Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = PrimaryGreen, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
        }
    }
}

@Composable
fun StatBox(number: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        color = CardBeige,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, BorderBeige, RoundedCornerShape(12.dp))
    ) {
        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(number, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PrimaryGreen)
            Text(label, fontSize = 11.sp, color = TextMuted)
        }
    }
}
