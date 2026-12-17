package com.movtery.zalithlauncher.ui.screens.content
import com.movtery.zalithlauncher.ui.components.DownloadModeSettingCard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private val VxEmerald = Color(0xFF10B981)
private val VxPanel = Color(0xFF161B22)
private val VxText = Color(0xFFE6EDF3)

/** Set this to a direct URL of an ARM64 ffmpeg binary/.so you trust. Left empty on purpose. */
private const val VX_FFMPEG_URL = ""

private fun vxToast(ctx: Context, msg: String) =
    Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()

private fun vxVersionInfo(v: Version): Pair<String, Boolean> {
    val f = File(v.getVersionPath(), "${v.getVersionName()}.json")
    val text = f.readText()
    val json = JSONObject(text)
    val mc = json.optString("inheritsFrom").ifEmpty { json.optString("id") }
    return mc to text.contains("fabric", ignoreCase = true)
}

private fun vxGet(url: String): String {
    val c = URL(url).openConnection() as HttpURLConnection
    c.setRequestProperty("User-Agent", "VoxelOS/1.0 (unofficial Zalith Launcher 2 fork)")
    c.connectTimeout = 15000; c.readTimeout = 30000
    return c.inputStream.bufferedReader().use { it.readText() }
}

private fun vxDownload(url: String, dest: File, onProgress: (Float) -> Unit) {
    val c = URL(url).openConnection() as HttpURLConnection
    c.setRequestProperty("User-Agent", "VoxelOS/1.0 (unofficial Zalith Launcher 2 fork)")
    c.connectTimeout = 15000; c.readTimeout = 60000
    val total = c.contentLengthLong.coerceAtLeast(1L)
    dest.parentFile?.mkdirs()
    val tmp = File(dest.parentFile, dest.name + ".part")
    c.inputStream.use { input ->
        tmp.outputStream().use { out ->
            val buf = ByteArray(16 * 1024)
            var done = 0L
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                done += n
                onProgress((done.toFloat() / total).coerceIn(0f, 1f))
            }
        }
    }
    if (dest.exists()) dest.delete()
    tmp.renameTo(dest)
}

private fun vxInstallMod(slug: String, mc: String, modsDir: File, onProgress: (Float) -> Unit) {
    val gv = URLEncoder.encode("[\"$mc\"]", "UTF-8")
    val ld = URLEncoder.encode("[\"fabric\"]", "UTF-8")
    val arr = JSONArray(vxGet("https://api.modrinth.com/v2/project/$slug/version?game_versions=$gv&loaders=$ld"))
    if (arr.length() == 0) throw IllegalStateException("$slug: no Fabric build for $mc")
    val files = arr.getJSONObject(0).getJSONArray("files")
    var file = files.getJSONObject(0)
    for (i in 0 until files.length()) {
        if (files.getJSONObject(i).optBoolean("primary")) { file = files.getJSONObject(i); break }
    }
    vxDownload(file.getString("url"), File(modsDir, file.getString("filename")), onProgress)
}

private fun vxZip(src: File, dest: File) {
    ZipOutputStream(dest.outputStream().buffered()).use { zip ->
        src.walkTopDown().filter { it.isFile }.forEach { f ->
            zip.putNextEntry(ZipEntry("saves/" + f.relativeTo(src).path.replace('\\', '/')))
            f.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }
}

@Composable
fun VoxelOSToolsCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val version by VersionsManager.currentVersion.collectAsState()
    var progress by remember { mutableStateOf<Float?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun run(label: String, block: suspend () -> String) {
        if (busy) return
        VoxelSoundManager.click(ctx)
        busy = true
        scope.launch {
            val msg = try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: Exception) {
                "$label failed: ${e.message}"
            }
            progress = null
            busy = false
            vxToast(ctx, msg)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .background(VxPanel, RoundedCornerShape(16.dp))
            .border(1.dp, VxEmerald.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("VoxelOS Tools", color = VxEmerald, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        DownloadModeSettingCard()
        Text(
            version?.getVersionName()?.let { "Version: $it" } ?: "Select a version first",
            color = VxText, fontSize = 13.sp
        )
        progress?.let {
            LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth(), color = VxEmerald)
        }

        val btnColors = ButtonDefaults.buttonColors(containerColor = VxEmerald, contentColor = Color(0xFF0D1117))

        Button(
            onClick = {
                val v = version ?: return@Button vxToast(ctx, "Select a version first")
                run("FPS Boost") {
                    val (mc, fabric) = vxVersionInfo(v)
                    if (!fabric) return@run "This version is not Fabric. Install Fabric first."
                    val mods = File(v.getGameDir(), "mods").also { it.mkdirs() }
                    val slugs = listOf("sodium", "lithium", "ferrite-core")
                    val ok = mutableListOf<String>()
                    val fail = mutableListOf<String>()
                    slugs.forEachIndexed { i, s ->
                        try {
                            vxInstallMod(s, mc, mods) { p ->
                                progress = (i + p) / slugs.size
                            }
                            ok += s
                        } catch (e: Exception) { fail += e.message ?: s }
                    }
                    progress = 1f
                    "Installed: ${ok.joinToString()}" + if (fail.isNotEmpty()) "\n" + fail.joinToString("\n") else ""
                }
            },
            enabled = !busy, colors = btnColors, modifier = Modifier.fillMaxWidth()
        ) { Text("Install FPS Boost Pack") }

        Button(
            onClick = {
                run("FFmpeg setup") {
                    val native = File(ctx.applicationInfo.nativeLibraryDir, "libffmpeg.so")
                    val target = File(ctx.filesDir, "ffmpeg/libffmpeg.so")
                    val path: String = when {
                        native.exists() -> native.absolutePath
                        target.exists() -> target.absolutePath
                        VX_FFMPEG_URL.isNotEmpty() -> {
                            vxDownload(VX_FFMPEG_URL, target) { progress = it }
                            target.setExecutable(true)
                            target.absolutePath
                        }
                        else -> return@run "libffmpeg.so not found and no download URL is set in VX_FFMPEG_URL."
                    }
                    withContext(Dispatchers.Main) {
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("ffmpeg path", path))
                    }
                    "FFmpeg path copied:\n$path"
                }
            },
            enabled = !busy, colors = btnColors, modifier = Modifier.fillMaxWidth()
        ) { Text("Setup FFmpeg (Replay / BBS)") }

        Button(
            onClick = {
                val v = version ?: return@Button vxToast(ctx, "Select a version first")
                run("Backup") {
                    val saves = File(v.getGameDir(), "saves")
                    if (!saves.exists() || saves.listFiles().isNullOrEmpty()) return@run "No worlds found in saves/."
                    val dir = File("/sdcard/Download/VoxelOS_Backups").also { it.mkdirs() }
                    val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
                    val out = File(dir, "${v.getVersionName()}_saves_$stamp.zip")
                    vxZip(saves, out)
                    "Backup saved:\n${out.absolutePath}"
                }
            },
            enabled = !busy, colors = btnColors, modifier = Modifier.fillMaxWidth()
        ) { Text("Quick World Backup") }
    }
}


private const val VX_GL4ES = "8b52d82d-8f6d-4d3a-a767-dc93f8b72fc7"

fun voxelApplyPotato(ctx: Context, v: Version, enabled: Boolean): String {
    val prefs = ctx.getSharedPreferences("voxelos_prefs", Context.MODE_PRIVATE)
    val cfg = v.getVersionConfig()
    val key = "potato_" + v.getVersionName()
    if (enabled) {
        if (!prefs.contains(key + "_saved")) {
            prefs.edit()
                .putString(key + "_renderer", cfg.renderer)
                .putInt(key + "_ram", cfg.ramAllocation)
                .putString(key + "_jvm", cfg.jvmArgs)
                .putBoolean(key + "_saved", true).apply()
        }
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val mi = android.app.ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalMb = (mi.totalMem / (1024 * 1024)).toInt()
        val ram = (totalMb * 0.4).toInt().coerceIn(768, 2048)
        cfg.renderer = VX_GL4ES
        cfg.ramAllocation = ram
        cfg.jvmArgs = "-XX:+UseSerialGC -Xss512k -XX:+DisableExplicitGC"
        cfg.save()
        return "Potato ON: GL4ES, RAM " + ram + "MB"
    } else {
        if (prefs.getBoolean(key + "_saved", false)) {
            cfg.renderer = prefs.getString(key + "_renderer", "") ?: ""
            cfg.ramAllocation = prefs.getInt(key + "_ram", -1)
            cfg.jvmArgs = prefs.getString(key + "_jvm", "") ?: ""
            cfg.save()
            prefs.edit().remove(key + "_saved").apply()
        }
        return "Potato OFF: original settings restored"
    }
}
