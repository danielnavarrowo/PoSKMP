package com.dnavarro.poskmp.util

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation.ThreePaneScaffoldNavigator
import androidx.compose.runtime.Composable
import com.dnavarro.poskmp.db.Products
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import org.jetbrains.compose.resources.getString
import org.w3c.dom.Element
import poskmp.shared.generated.resources.Res
import poskmp.shared.generated.resources.change_backup_path_dialog_title
import poskmp.shared.generated.resources.csv_empty_error
import poskmp.shared.generated.resources.csv_invalid_headers_error
import poskmp.shared.generated.resources.csv_no_header_error
import poskmp.shared.generated.resources.excel_empty_rows_error
import poskmp.shared.generated.resources.excel_invalid_headers_error
import poskmp.shared.generated.resources.excel_no_sheet_error
import poskmp.shared.generated.resources.excel_parse_error
import poskmp.shared.generated.resources.excel_read_error
import poskmp.shared.generated.resources.file_explorer_open_error
import poskmp.shared.generated.resources.json_empty_error
import poskmp.shared.generated.resources.json_invalid_structure_error
import poskmp.shared.generated.resources.json_no_valid_products_error
import poskmp.shared.generated.resources.json_parse_error
import poskmp.shared.generated.resources.save_file_dialog_title
import poskmp.shared.generated.resources.save_file_error
import poskmp.shared.generated.resources.select_file_dialog_title
import poskmp.shared.generated.resources.unsupported_file_format
import java.awt.FileDialog
import java.awt.Frame
import java.io.ByteArrayInputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipInputStream
import javax.swing.SwingUtilities
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.time.Duration.Companion.milliseconds

actual fun currentTimeMillis(): Long = System.currentTimeMillis()
actual fun generateUUID(): String = UUID.randomUUID().toString()

@Suppress("SameReturnValue")
actual fun isAndroid(): Boolean = false

@Suppress("SameReturnValue")
actual fun isDynamicColorSupported(): Boolean = false

private object JvmOsThemeDetector {
    private val osName = System.getProperty("os.name", "").lowercase()
    private val isWindows = osName.contains("win")
    private val isLinux = osName.contains("nux") || osName.contains("nix")

    @Volatile
    var lastDetectedDark: Boolean? = null
        private set

    private fun runCommandOutput(vararg command: String): String? {
        return try {
            val process = ProcessBuilder(*command)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(600, java.util.concurrent.TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                return null
            }
            if (process.exitValue() != 0) return null
            process.inputStream.bufferedReader().readText().trim()
        } catch (_: Throwable) {
            null
        }
    }

    private fun detectLinuxDark(): Boolean? {
        // 1. Check GNOME / GTK 4 color-scheme
        val colorScheme = runCommandOutput("gsettings", "get", "org.gnome.desktop.interface", "color-scheme")?.lowercase()
        if (colorScheme != null) {
            if (colorScheme.contains("prefer-dark")) return true
            if (colorScheme.contains("prefer-light")) return false
        }

        // 2. Check Freedesktop XDG Desktop Portal (works across GNOME, KDE Plasma, Hyprland, Sway, Cinnamon, etc.)
        val portalOut = runCommandOutput(
            "dbus-send",
            "--session",
            "--print-reply=literal",
            "--reply-timeout=400",
            "--dest=org.freedesktop.portal.Desktop",
            "/org/freedesktop/portal/desktop",
            "org.freedesktop.portal.Settings.Read",
            "string:org.freedesktop.appearance",
            "string:color-scheme"
        )?.lowercase()
        if (portalOut != null) {
            // 1 = Prefer dark, 2 = Prefer light, 0 = No preference
            if (portalOut.contains("uint32 1")) return true
            if (portalOut.contains("uint32 2")) return false
        }

        // 3. Check GNOME gtk-theme name if color-scheme was 'default'
        val gtkTheme = runCommandOutput("gsettings", "get", "org.gnome.desktop.interface", "gtk-theme")?.lowercase()
        if (!gtkTheme.isNullOrBlank()) {
            return gtkTheme.contains("dark")
        }

        // 4. Check KDE kdeglobals config file
        val userHome = System.getProperty("user.home")
        if (!userHome.isNullOrBlank()) {
            val kdeGlobals = File(userHome, ".config/kdeglobals")
            if (kdeGlobals.exists() && kdeGlobals.canRead()) {
                try {
                    val lines = kdeGlobals.readLines()
                    val colorSchemeLine = lines.firstOrNull {
                        it.trim().startsWith("ColorScheme=", ignoreCase = true) ||
                            it.trim().startsWith("LookAndFeelPackage=", ignoreCase = true)
                    }
                    if (colorSchemeLine != null) {
                        return colorSchemeLine.contains("dark", ignoreCase = true)
                    }
                } catch (_: Throwable) {}
            }
        }

        // 5. Check GTK_THEME environment variable
        val envGtk = System.getenv("GTK_THEME")?.lowercase()
        if (!envGtk.isNullOrBlank()) {
            return envGtk.contains("dark")
        }

        return null
    }

    private fun detectWindowsDark(): Boolean? {
        val out = runCommandOutput(
            "reg",
            "query",
            "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
            "/v",
            "AppsUseLightTheme"
        )?.lowercase()
        if (out != null && out.contains("appsuselighttheme")) {
            if (out.contains("0x0")) return true
            if (out.contains("0x1")) return false
        }
        return null
    }

    fun detectSystemDarkTheme(skikoFallback: Boolean): Boolean {
        val detected = when {
            isLinux -> detectLinuxDark()
            isWindows -> detectWindowsDark()
            else -> null
        } ?: when (org.jetbrains.skiko.currentSystemTheme) {
            org.jetbrains.skiko.SystemTheme.DARK -> true
            org.jetbrains.skiko.SystemTheme.LIGHT -> false
            org.jetbrains.skiko.SystemTheme.UNKNOWN -> skikoFallback
        }
        lastDetectedDark = detected
        return detected
    }
}

@Composable
actual fun rememberPlatformSystemDarkTheme(): Boolean {
    val skikoInDark = androidx.compose.foundation.isSystemInDarkTheme()
    val state = androidx.compose.runtime.produceState(
        initialValue = JvmOsThemeDetector.lastDetectedDark ?: skikoInDark,
        key1 = skikoInDark
    ) {
        while (true) {
            val detected = withContext(Dispatchers.IO) {
                JvmOsThemeDetector.detectSystemDarkTheme(skikoInDark)
            }
            if (value != detected) {
                value = detected
            }
            kotlinx.coroutines.delay(3000L.milliseconds)
        }
    }
    return state.value
}

@Suppress("EmptyMethod")
@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No-op on Desktop JVM
}

@Suppress("EmptyMethod")
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
actual fun <T> AdaptiveScaffoldPredictiveBackHandler(
    navigator: ThreePaneScaffoldNavigator<T>,
    backBehavior: BackNavigationBehavior,
) {
    // No-op on Desktop JVM
}

private object DesktopSoundPlayer {
    private val clips = java.util.concurrent.atomic.AtomicReferenceArray<javax.sound.sampled.Clip?>(SoundType.entries.size)
    private val playbackLock = Any()
    @Volatile
    private var activeClip: javax.sound.sampled.Clip? = null

    private val audioExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "POS-LowLatency-Audio").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY
        }
    }

    private fun getOrCreateClip(type: SoundType, bytes: ByteArray): javax.sound.sampled.Clip? {
        clips.get(type.ordinal)?.let { return it }
        synchronized(this) {
            clips.get(type.ordinal)?.let { return it }
            return try {
                val stream = javax.sound.sampled.AudioSystem.getAudioInputStream(
                    ByteArrayInputStream(bytes)
                )
                val clip = javax.sound.sampled.AudioSystem.getClip()
                clip.open(stream)
                clips.set(type.ordinal, clip)
                clip
            } catch (_: Exception) {
                null
            }
        }
    }

    fun preload(type: SoundType, bytes: ByteArray) {
        audioExecutor.execute {
            try {
                getOrCreateClip(type, bytes)
            } catch (_: Exception) {}
        }
    }

    fun play(type: SoundType, bytes: ByteArray) {
        audioExecutor.execute {
            try {
                val clip = clips.get(type.ordinal) ?: getOrCreateClip(type, bytes) ?: return@execute
                synchronized(playbackLock) {
                    val previous = activeClip
                    if (previous != null && previous !== clip && previous.isRunning) {
                        previous.stop()
                        previous.flush()
                        previous.framePosition = 0
                    }
                    if (clip.isRunning) {
                        clip.stop()
                        clip.flush()
                    }
                    clip.framePosition = 0
                    clip.start()
                    activeClip = clip
                }
            } catch (_: Exception) {}
        }
    }
}

actual fun preloadSoundAlert(type: SoundType, bytes: ByteArray) {
    DesktopSoundPlayer.preload(type, bytes)
}

actual fun playSoundAlert(type: SoundType, bytes: ByteArray) {
    DesktopSoundPlayer.play(type, bytes)
}

actual fun pickFile(
    allowedExtensions: List<String>,
    onFilePicked: (fileName: String, content: ByteArray) -> Unit,
    onError: (String) -> Unit
) {
    SwingUtilities.invokeLater {
        try {
            val title = runBlocking { getString(Res.string.select_file_dialog_title) }
            val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
            dialog.isVisible = true
            val file = dialog.file
            val directory = dialog.directory
            if (file != null && directory != null) {
                val selectedFile = File(directory, file)
                val extension = selectedFile.extension.lowercase()
                if (allowedExtensions.isEmpty() || allowedExtensions.any { it.equals(extension, ignoreCase = true) }) {
                    val bytes = selectedFile.readBytes()
                    onFilePicked(file, bytes)
                } else {
                    val err = runBlocking { getString(Res.string.unsupported_file_format, extension) }
                    onError(err)
                }
            }
        } catch (e: Exception) {
            val err = runBlocking { getString(Res.string.file_explorer_open_error, e.message ?: "") }
            onError(err)
        }
    }
}

actual fun pickSingleFile(
    allowedExtensions: List<String>,
    onFilePicked: (filePath: String) -> Unit,
    onError: (String) -> Unit
) {
    SwingUtilities.invokeLater {
        try {
            val title = runBlocking { getString(Res.string.select_file_dialog_title) }
            val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
            if (allowedExtensions.isNotEmpty()) {
                dialog.setFilenameFilter { _, name ->
                    val ext = name.substringAfterLast('.', "").lowercase()
                    allowedExtensions.any { it.equals(ext, ignoreCase = true) }
                }
            }
            dialog.isVisible = true
            val file = dialog.file
            val directory = dialog.directory
            if (file != null && directory != null) {
                val selectedFile = File(directory, file)
                val extension = selectedFile.extension.lowercase()
                if (allowedExtensions.isEmpty() || allowedExtensions.any { it.equals(extension, ignoreCase = true) }) {
                    onFilePicked(selectedFile.absolutePath)
                } else {
                    val err = runBlocking { getString(Res.string.unsupported_file_format, extension) }
                    onError(err)
                }
            }
        } catch (e: Exception) {
            val err = runBlocking { getString(Res.string.file_explorer_open_error, e.message ?: "") }
            onError(err)
        }
    }
}

actual fun saveFile(
    defaultFileName: String,
    content: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    SwingUtilities.invokeLater {
        try {
            val title = runBlocking { getString(Res.string.save_file_dialog_title) }
            val dialog = FileDialog(null as Frame?, title, FileDialog.SAVE)
            dialog.file = defaultFileName
            dialog.isVisible = true
            val file = dialog.file
            val directory = dialog.directory
            if (file != null && directory != null) {
                val destinationFile = File(directory, file)
                destinationFile.writeText(content, Charsets.UTF_8)
                onSuccess()
            }
        } catch (e: Exception) {
            val err = runBlocking { getString(Res.string.save_file_error, e.message ?: "") }
            onError(err)
        }
    }
}

actual fun pickDirectory(
    initialPath: String,
    onDirectoryPicked: (path: String) -> Unit,
    onError: (String) -> Unit
) {
    SwingUtilities.invokeLater {
        try {
            val chooser = javax.swing.JFileChooser().apply {
                fileSelectionMode = javax.swing.JFileChooser.DIRECTORIES_ONLY
                dialogTitle = runBlocking { getString(Res.string.change_backup_path_dialog_title) }
                isAcceptAllFileFilterUsed = false
                val initFile = File(initialPath).takeIf { it.exists() }
                    ?.let { if (it.isDirectory) it else it.parentFile }
                if (initFile != null && initFile.exists()) {
                    currentDirectory = initFile
                    selectedFile = initFile
                }
            }
            val result = chooser.showOpenDialog(null)
            if (result == javax.swing.JFileChooser.APPROVE_OPTION) {
                val selected = chooser.selectedFile
                if (selected != null) {
                    onDirectoryPicked(selected.absolutePath)
                }
            }
        } catch (e: Exception) {
            onError(e.message ?: "Error al seleccionar carpeta")
        }
    }
}

actual suspend fun parseImportFile(
    fileName: String,
    content: ByteArray
): List<Products> {
    return when (val extension = fileName.substringAfterLast(".", "").lowercase()) {
        "csv" -> parseCsvContent(content)
        "xlsx" -> parseXlsxContent(content)
        "json" -> parseJsonContent(content)
        else -> {
            val err = getString(Res.string.unsupported_file_format, extension)
            throw IllegalArgumentException(err)
        }
    }
}

private suspend fun parseCsvContent(content: ByteArray): List<Products> {
    val text = String(content, Charsets.UTF_8)
    val lines = text.split(Regex("\\r?\\n"))
    if (lines.isEmpty()) {
        val err = getString(Res.string.csv_empty_error)
        throw Exception(err)
    }
    
    val headerLine = lines.firstOrNull { it.trim().isNotEmpty() } ?: run {
        val err = getString(Res.string.csv_no_header_error)
        throw Exception(err)
    }
    val headerCols = parseCsvLine(headerLine).map { it.lowercase().trim() }
    
    val nameIndex = headerCols.indexOfFirst { it == "nombre" || it == "name" }
    val priceIndex = headerCols.indexOfFirst { it == "precio" || it == "price" || it == "precio_venta" }
    
    if (nameIndex == -1 || priceIndex == -1) {
        val err = getString(Res.string.csv_invalid_headers_error)
        throw Exception(err)
    }
    
    val idIndex = headerCols.indexOfFirst { it == "id" }
    val codesIndex = headerCols.indexOfFirst { it == "codigos" || it == "codigo" || it == "barcodes" || it == "barcode" }
    val costIndex = headerCols.indexOfFirst { it == "costo" || it == "cost" }
    val categoryIndex = headerCols.indexOfFirst { it == "categoria" || it == "category" }
    val activeIndex = headerCols.indexOfFirst { it == "activo" || it == "active" }
    val weightIndex = headerCols.indexOfFirst { it == "por_peso" || it == "by_weight" }
    val wholesaleIndex = headerCols.indexOfFirst { it == "precio_mayoreo" || it == "wholesale_price" }
    val deliveryIndex = headerCols.indexOfFirst { it == "precio_delivery" || it == "precio_domicilio" || it == "delivery_price" }
    val favoriteIndex = headerCols.indexOfFirst { it == "es_favorito" || it == "favorite" }
    val piezasIndex = headerCols.indexOfFirst { it == "piezas" || it == "pieces" }

    val products = mutableListOf<Products>()
    val startIndex = lines.indexOf(headerLine) + 1
    
    for (i in startIndex until lines.size) {
        val line = lines[i].trim()
        if (line.isEmpty()) continue
        
        val cols = parseCsvLine(line)
        if (cols.size <= maxOf(nameIndex, priceIndex)) continue
        
        val nombre = cols.getOrNull(nameIndex)?.trim() ?: continue
        if (nombre.isEmpty()) continue
        
        val precioStr = cols.getOrNull(priceIndex)?.trim() ?: "0"
        val precio = precioStr.toDoubleOrNull() ?: 0.0
        
        val id = if (idIndex != -1) cols.getOrNull(idIndex)?.trim()?.ifEmpty { generateUUID() } ?: generateUUID() else generateUUID()
        
        val codigos = if (codesIndex != -1) {
            val rawCodes = cols.getOrNull(codesIndex)?.trim() ?: "[]"
            if (rawCodes.startsWith("[")) rawCodes else "[\"$rawCodes\"]"
        } else "[]"
        
        val costo = if (costIndex != -1) cols.getOrNull(costIndex)?.toDoubleOrNull() ?: 0.0 else 0.0
        val category = if (categoryIndex != -1) cols.getOrNull(categoryIndex)?.trim() ?: "" else ""
        
        val active = if (activeIndex != -1) {
            val activeStr = cols.getOrNull(activeIndex)?.trim() ?: "1"
            if (activeStr == "1" || activeStr == "1.0" || activeStr.lowercase() == "true") 1L else 0L
        } else 1L
        
        val porPeso = if (weightIndex != -1) {
            val weightStr = cols.getOrNull(weightIndex)?.trim() ?: "0"
            if (weightStr == "1" || weightStr == "1.0" || weightStr.lowercase() == "true") 1L else 0L
        } else 0L
        
        val precioMayoreo = if (wholesaleIndex != -1) cols.getOrNull(wholesaleIndex)?.toDoubleOrNull() ?: 0.0 else 0.0
        val precioDelivery = if (deliveryIndex != -1) cols.getOrNull(deliveryIndex)?.toDoubleOrNull() ?: 0.0 else 0.0
        
        val esFavorito = if (favoriteIndex != -1) {
            val favStr = cols.getOrNull(favoriteIndex)?.trim() ?: "0"
            if (favStr == "1" || favStr == "1.0" || favStr.lowercase() == "true") 1L else 0L
        } else 0L
        
        val piezas = if (piezasIndex != -1) cols.getOrNull(piezasIndex)?.toDoubleOrNull() ?: 1.0 else 1.0

        products.add(
            Products(
                id = id,
                codigos = codigos,
                nombre = nombre,
                precio = precio,
                costo = costo,
                categoria = category,
                activo = active,
                por_peso = porPeso,
                precio_mayoreo = precioMayoreo,
                es_favorito = esFavorito,
                piezas = piezas,
                precio_delivery = precioDelivery,
                created_at = currentTimeMillis(),
                updated_at = currentTimeMillis(),
                sync_state = "PENDING_INSERT"
            )
        )
    }
    
    return products
}

private suspend fun parseXlsxContent(content: ByteArray): List<Products> {
    val sharedStrings = mutableListOf<String>()
    var sheetXmlBytes: ByteArray? = null

    try {
        withContext(Dispatchers.IO) {
            ZipInputStream(ByteArrayInputStream(content)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "xl/sharedStrings.xml") {
                        val entryBytes = zip.readBytes()
                        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(entryBytes))
                        val tList = doc.getElementsByTagName("t")
                        for (i in 0 until tList.length) {
                            sharedStrings.add(tList.item(i).textContent)
                        }
                    } else if (entry.name == "xl/worksheets/sheet1.xml") {
                        sheetXmlBytes = zip.readBytes()
                    }
                    entry = zip.nextEntry
                }
            }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        val err = getString(Res.string.excel_read_error, e.message ?: "")
        throw Exception(err)
    }

    if (sheetXmlBytes == null) {
        val err = getString(Res.string.excel_no_sheet_error)
        throw Exception(err)
    }

    val rows = mutableListOf<List<String>>()
    try {
        val doc = withContext(Dispatchers.IO) {
            DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(ByteArrayInputStream(sheetXmlBytes))
        }
        val rowList = doc.getElementsByTagName("row")
        for (i in 0 until rowList.length) {
            val rowEl = rowList.item(i) as Element
            val cellList = rowEl.getElementsByTagName("c")
            
            val rowData = mutableMapOf<Int, String>()
            var maxColIndex = -1
            for (j in 0 until cellList.length) {
                val cellEl = cellList.item(j) as Element
                val ref = cellEl.getAttribute("r")
                val colLetter = ref.filter { it.isLetter() }
                val colIndex = excelColLetterToIndex(colLetter)
                if (colIndex > maxColIndex) maxColIndex = colIndex
                
                val type = cellEl.getAttribute("t")
                val vEl = cellEl.getElementsByTagName("v").item(0)
                val rawValue = vEl?.textContent ?: ""
                
                val value = if (type == "s" && rawValue.isNotEmpty()) {
                    val idx = rawValue.toIntOrNull()
                    if (idx != null && idx in sharedStrings.indices) {
                        sharedStrings[idx]
                    } else {
                        rawValue
                    }
                } else {
                    rawValue
                }
                rowData[colIndex] = value
            }
            
            val rowCells = ArrayList<String>(maxColIndex + 1)
            for (col in 0..maxColIndex) {
                rowCells.add(rowData[col] ?: "")
            }
            rows.add(rowCells)
        }
    } catch (e: Exception) {
        val err = getString(Res.string.excel_parse_error, e.message ?: "")
        throw Exception(err)
    }

    if (rows.isEmpty()) {
        val err = getString(Res.string.excel_empty_rows_error)
        throw Exception(err)
    }

    val headerRow = rows.first()
    val headerCols = headerRow.map { it.lowercase().trim() }
    
    val nameIndex = headerCols.indexOfFirst { it == "nombre" || it == "name" }
    val priceIndex = headerCols.indexOfFirst { it == "precio" || it == "price" || it == "precio_venta" }
    
    if (nameIndex == -1 || priceIndex == -1) {
        val err = getString(Res.string.excel_invalid_headers_error)
        throw Exception(err)
    }
    
    val idIndex = headerCols.indexOfFirst { it == "id" }
    val codesIndex = headerCols.indexOfFirst { it == "codigos" || it == "codigo" || it == "barcodes" || it == "barcode" }
    val costIndex = headerCols.indexOfFirst { it == "costo" || it == "cost" }
    val categoryIndex = headerCols.indexOfFirst { it == "categoria" || it == "category" }
    val activeIndex = headerCols.indexOfFirst { it == "activo" || it == "active" }
    val weightIndex = headerCols.indexOfFirst { it == "por_peso" || it == "by_weight" }
    val wholesaleIndex = headerCols.indexOfFirst { it == "precio_mayoreo" || it == "wholesale_price" }
    val deliveryIndex = headerCols.indexOfFirst { it == "precio_delivery" || it == "precio_domicilio" || it == "delivery_price" }
    val favoriteIndex = headerCols.indexOfFirst { it == "es_favorito" || it == "favorite" }
    val piezasIndex = headerCols.indexOfFirst { it == "piezas" || it == "pieces" }

    val products = mutableListOf<Products>()
    for (i in 1 until rows.size) {
        val cols = rows[i]
        if (cols.size <= maxOf(nameIndex, priceIndex)) continue
        
        val nombre = cols.getOrNull(nameIndex)?.trim() ?: continue
        if (nombre.isEmpty()) continue
        
        val precioStr = cols.getOrNull(priceIndex)?.trim() ?: "0"
        val precio = precioStr.toDoubleOrNull() ?: 0.0
        
        val id = if (idIndex != -1) cols.getOrNull(idIndex)?.trim()?.ifEmpty { generateUUID() } ?: generateUUID() else generateUUID()
        
        val codigos = if (codesIndex != -1) {
            val rawCodes = cols.getOrNull(codesIndex)?.trim() ?: "[]"
            if (rawCodes.startsWith("[")) rawCodes else "[\"$rawCodes\"]"
        } else "[]"
        
        val costo = if (costIndex != -1) cols.getOrNull(costIndex)?.toDoubleOrNull() ?: 0.0 else 0.0
        val category = if (categoryIndex != -1) cols.getOrNull(categoryIndex)?.trim() ?: "" else ""
        
        val active = if (activeIndex != -1) {
            val activeStr = cols.getOrNull(activeIndex)?.trim() ?: "1"
            if (activeStr == "1" || activeStr == "1.0" || activeStr.lowercase() == "true") 1L else 0L
        } else 1L
        
        val porPeso = if (weightIndex != -1) {
            val weightStr = cols.getOrNull(weightIndex)?.trim() ?: "0"
            if (weightStr == "1" || weightStr == "1.0" || weightStr.lowercase() == "true") 1L else 0L
        } else 0L
        
        val precioMayoreo = if (wholesaleIndex != -1) cols.getOrNull(wholesaleIndex)?.toDoubleOrNull() ?: 0.0 else 0.0
        val precioDelivery = if (deliveryIndex != -1) cols.getOrNull(deliveryIndex)?.toDoubleOrNull() ?: 0.0 else 0.0
        
        val esFavorito = if (favoriteIndex != -1) {
            val favStr = cols.getOrNull(favoriteIndex)?.trim() ?: "0"
            if (favStr == "1" || favStr == "1.0" || favStr.lowercase() == "true") 1L else 0L
        } else 0L
        
        val piezas = if (piezasIndex != -1) cols.getOrNull(piezasIndex)?.toDoubleOrNull() ?: 1.0 else 1.0

        products.add(
            Products(
                id = id,
                codigos = codigos,
                nombre = nombre,
                precio = precio,
                costo = costo,
                categoria = category,
                activo = active,
                por_peso = porPeso,
                precio_mayoreo = precioMayoreo,
                es_favorito = esFavorito,
                piezas = piezas,
                precio_delivery = precioDelivery,
                created_at = currentTimeMillis(),
                updated_at = currentTimeMillis(),
                sync_state = "PENDING_INSERT"
            )
        )
    }
    
    return products
}

private fun excelColLetterToIndex(colLetter: String): Int {
    var index = 0
    for (char in colLetter) {
        index = index * 26 + (char - 'A' + 1)
    }
    return index - 1
}

private val importJsonParser = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    allowTrailingComma = true
}

private suspend fun parseJsonContent(content: ByteArray): List<Products> {
    val text = String(content, Charsets.UTF_8).trim()
    if (text.isEmpty()) {
        val err = getString(Res.string.json_empty_error)
        throw Exception(err)
    }

    val rootElement = try {
        importJsonParser.parseToJsonElement(text)
    } catch (e: Exception) {
        val err = getString(Res.string.json_parse_error, e.message ?: "")
        throw Exception(err)
    }

    val productObjects: List<JsonObject> = when (rootElement) {
        is JsonArray -> {
            rootElement.filterIsInstance<JsonObject>()
        }
        is JsonObject -> {
            val candidateKeys = listOf("products", "productos", "items", "data", "catalogo", "catalog")
            val arrayKey = candidateKeys.firstOrNull { rootElement[it] is JsonArray }
            if (arrayKey != null) {
                (rootElement[arrayKey] as JsonArray).filterIsInstance<JsonObject>()
            } else if (rootElement.findJsonString("nombre", "name", "title", "descripcion", "description") != null) {
                listOf(rootElement)
            } else {
                emptyList()
            }
        }
        else -> {
            val err = getString(Res.string.json_invalid_structure_error)
            throw Exception(err)
        }
    }

    if (productObjects.isEmpty()) {
        val err = getString(Res.string.json_no_valid_products_error)
        throw Exception(err)
    }

    val products = mutableListOf<Products>()
    for (obj in productObjects) {
        val nombre = obj.findJsonString("nombre", "name", "title", "descripcion", "description")?.trim() ?: continue
        if (nombre.isEmpty()) continue

        val precio = obj.findJsonDouble("precio", "price", "precio_venta", "precioVenta", "sale_price", "salePrice") ?: 0.0
        val id = obj.findJsonString("id", "uuid", "productId", "product_id")?.trim()?.ifEmpty { generateUUID() } ?: generateUUID()
        val codigos = parseJsonBarcodes(obj)
        val costo = obj.findJsonDouble("costo", "cost", "cost_price", "costPrice", "purchase_price", "purchasePrice") ?: 0.0
        val categoria = obj.findJsonString("categoria", "category", "department", "departamento", "grupo")?.trim() ?: ""
        val activo = obj.findJsonBooleanAsLong("activo", "active", "enabled", "is_active", "isActive", default = 1L)
        val porPeso = obj.findJsonBooleanAsLong("por_peso", "porPeso", "by_weight", "byWeight", "is_weighted", "isWeighted", "weighted", default = 0L)
        val precioMayoreo = obj.findJsonDouble("precio_mayoreo", "precioMayoreo", "wholesale_price", "wholesalePrice", "wholesale") ?: 0.0
        val precioDelivery = obj.findJsonDouble("precio_delivery", "precioDelivery", "delivery_price", "deliveryPrice", "precio_domicilio", "precioDomicilio") ?: 0.0
        val esFavorito = obj.findJsonBooleanAsLong("es_favorito", "esFavorito", "favorite", "is_favorite", "isFavorite", default = 0L)
        val piezas = obj.findJsonDouble("piezas", "pieces", "piezas_paquete", "piezasPorPaquete", "units") ?: 1.0

        products.add(
            Products(
                id = id,
                codigos = codigos,
                nombre = nombre,
                precio = precio,
                costo = costo,
                categoria = categoria,
                activo = activo,
                por_peso = porPeso,
                precio_mayoreo = precioMayoreo,
                es_favorito = esFavorito,
                piezas = piezas,
                precio_delivery = precioDelivery,
                created_at = currentTimeMillis(),
                updated_at = currentTimeMillis(),
                sync_state = "PENDING_INSERT"
            )
        )
    }

    if (products.isEmpty()) {
        val err = getString(Res.string.json_no_valid_products_error)
        throw Exception(err)
    }

    return products
}

private fun parseJsonBarcodes(obj: JsonObject): String {
    val element = obj.findJsonElement("codigos", "codigo", "barcodes", "barcode", "upc", "ean", "sku") ?: return "[]"
    return when (element) {
        is JsonArray -> {
            val list = element.mapNotNull { item ->
                when (item) {
                    is JsonPrimitive -> item.content.trim().ifEmpty { null }
                    else -> null
                }
            }
            if (list.isEmpty()) "[]" else "[${list.joinToString(",") { "\"$it\"" }}]"
        }
        is JsonPrimitive -> {
            val raw = element.content.trim()
            if (raw.isEmpty()) {
                "[]"
            } else if (raw.startsWith("[") && raw.endsWith("]")) {
                raw
            } else if (raw.contains(",") || raw.contains(";") || raw.contains("|")) {
                val parts = raw.split(Regex("[,;|]")).map { it.trim() }.filter { it.isNotEmpty() }
                if (parts.isEmpty()) "[]" else "[${parts.joinToString(",") { "\"$it\"" }}]"
            } else {
                "[\"$raw\"]"
            }
        }
        else -> "[]"
    }
}

private fun JsonObject.findJsonElement(vararg keys: String): JsonElement? {
    for (key in keys) {
        if (this.containsKey(key)) return this[key]
        val matchingKey = this.keys.firstOrNull { it.equals(key, ignoreCase = true) }
        if (matchingKey != null) return this[matchingKey]
    }
    return null
}

private fun JsonObject.findJsonString(vararg keys: String): String? {
    val el = findJsonElement(*keys) ?: return null
    return when (el) {
        is JsonPrimitive -> el.contentOrNull
        else -> null
    }
}

private fun JsonObject.findJsonDouble(vararg keys: String): Double? {
    val el = findJsonElement(*keys) ?: return null
    return when (el) {
        is JsonPrimitive -> el.doubleOrNull ?: el.content.toDoubleOrNull()
        else -> null
    }
}

private fun JsonObject.findJsonBooleanAsLong(vararg keys: String, default: Long): Long {
    val el = findJsonElement(*keys) ?: return default
    return when (el) {
        is JsonPrimitive -> {
            el.booleanOrNull?.let { if (it) 1L else 0L }
                ?: el.longOrNull
                ?: when (el.content.lowercase().trim()) {
                    "true", "1", "1.0", "si", "yes", "activo" -> 1L
                    "false", "0", "0.0", "no", "inactivo" -> 0L
                    else -> default
                }
        }
        else -> default
    }
}
