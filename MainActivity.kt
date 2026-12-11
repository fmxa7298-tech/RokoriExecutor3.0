package com.teahack.rokoriexecutor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.luaj.vm2.Globals
import org.luaj.vm2.LuaError
import org.luaj.vm2.LuaValue
import org.luaj.vm2.Varargs
import org.luaj.vm2.lib.VarArgFunction
import org.luaj.vm2.lib.jse.JsePlatform
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.Executors
import java.util.concurrent.Future

private val Bg = Color(0xFF050907)
private val Panel = Color(0xFF0B1710)
private val Green = Color(0xFF39FF82)
private val Muted = Color(0xFF91B99D)
private val Border = Color(0xFF1C7040)
private val Red = Color(0xFFFF6868)

private data class ScriptDoc(val name: String, val code: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ExecutorScreen() }
    }
}

@Composable
private fun ExecutorScreen() {
    val context = LocalContext.current
    val docs = remember {
        mutableStateListOf(
            ScriptDoc(
                "main.lua",
                "-- ROKORI EXECUTOR 3.0\n-- Local Lua sandbox: this does not connect to Rokori.\n\n" +
                    "print(\"Hello from Executor 3.0!\")\n" +
                    "local player = \"Guest\"\n" +
                    "print(\"Welcome, \" .. player)\n"
            )
        )
    }
    var selected by remember { mutableIntStateOf(0) }
    var output by remember { mutableStateOf("ROKORI EXECUTOR 3.0 READY\nLocal Lua sandbox initialized.") }
    var status by remember { mutableStateOf("IDLE") }
    var busy by remember { mutableStateOf(false) }
    var runFuture by remember { mutableStateOf<Future<*>?>(null) }
    val worker = remember { Executors.newSingleThreadExecutor { task ->
        Thread(task, "local-lua-worker").apply { isDaemon = true }
    } }

    val current = docs.getOrNull(selected) ?: docs.first()
    fun updateCode(value: String) {
        docs[selected] = current.copy(code = value)
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    val code = BufferedReader(InputStreamReader(it)).readText()
                    val filename = uri.lastPathSegment?.substringAfterLast('/')?.take(32)
                        ?.ifBlank { "opened.lua" } ?: "opened.lua"
                    docs.add(ScriptDoc(filename, code))
                    selected = docs.lastIndex
                    output = ">> Opened $filename"
                } ?: error("Could not read selected file")
            }.onFailure { output = "OPEN ERROR: ${it.message}" }
        }
    }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(current.code) }
                    ?: error("Could not write selected file")
                output = ">> Saved ${current.name}"
            }.onFailure { output = "SAVE ERROR: ${it.message}" }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Green,
        onBackground = Green, onSurface = Green
    )) {
        Column(
            Modifier.fillMaxSize().background(Bg).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ROKORI EXECUTOR", color = Green, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Text("VERSION 3.0  •  LUA WORKSPACE", color = Muted, fontSize = 10.sp)
                }
                Surface(color = Color(0xFF103A22), shape = RoundedCornerShape(50)) {
                    Text("● $status", color = Green, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                }
            }

            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                docs.forEachIndexed { index, doc ->
                    FilterChip(
                        selected = selected == index,
                        onClick = { selected = index },
                        label = { Text(doc.name, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF14532D),
                            selectedLabelColor = Green,
                            labelColor = Muted
                        )
                    )
                }
                IconButton(onClick = {
                    docs.add(ScriptDoc("script${docs.size + 1}.lua", "-- New Lua script\nprint(\"New script\")\n"))
                    selected = docs.lastIndex
                }) {
                    Icon(Icons.Default.Add, "New script", tint = Green)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedButton(
                    onClick = { openLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Green)
                ) {
                    Icon(Icons.Default.FolderOpen, null)
                    Spacer(Modifier.width(4.dp))
                    Text("OPEN", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = { saveLauncher.launch(current.name.ifBlank { "script.lua" }) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Green)
                ) {
                    Icon(Icons.Default.Save, null)
                    Spacer(Modifier.width(4.dp))
                    Text("SAVE", fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = {
                        if (docs.size > 1) {
                            docs.removeAt(selected)
                            selected = (selected - 1).coerceAtLeast(0)
                        } else {
                            updateCode("")
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Red)
                ) {
                    Icon(Icons.Default.Delete, null)
                    Text("CLEAR", fontSize = 11.sp)
                }
            }

            Text("SCRIPT EDITOR  /  ${current.name}", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = current.code,
                onValueChange = { updateCode(it) },
                modifier = Modifier.weight(1.25f).fillMaxWidth(),
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = Green, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Green, unfocusedBorderColor = Border,
                    cursorColor = Green, focusedTextColor = Green, unfocusedTextColor = Green
                ),
                shape = RoundedCornerShape(10.dp),
                placeholder = { Text("Write Lua code here...", color = Muted) }
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (current.code.isBlank() || busy) return@Button
                        busy = true
                        status = "RUNNING"
                        output = ">> Running ${current.name} in local Lua sandbox...\n"
                        val snapshot = current.code
                        runFuture = worker.submit {
                            val result = runLuaSandbox(snapshot)
                            android.os.Handler(context.mainLooper).post {
                                output = result
                                busy = false
                                status = "IDLE"
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF087A3B), contentColor = Color.White)
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Text(" EXECUTE")
                }
                OutlinedButton(
                    onClick = {
                        runFuture?.cancel(true)
                        busy = false
                        status = "STOP REQUESTED"
                        output += "\n>> Stop requested. Cancellation is best-effort."
                    },
                    enabled = busy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Red)
                ) {
                    Icon(Icons.Default.Stop, null)
                    Text(" STOP")
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("CONSOLE", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { output = "Console cleared." }) {
                    Text("CLEAR OUTPUT", color = Muted, fontSize = 10.sp)
                }
            }
            Column(
                Modifier.weight(0.8f).fillMaxWidth()
                    .background(Panel, RoundedCornerShape(10.dp))
                    .padding(11.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(output, color = Green, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
            Text(
                "Standalone Lua only. No game injection, exploit functions, or Rokori account access.",
                color = Muted, fontSize = 9.sp, lineHeight = 13.sp
            )
        }
    }
}

private fun runLuaSandbox(code: String): String {
    val log = StringBuilder()
    val globals: Globals = JsePlatform.standardGlobals()

    // Restrict the embedded Lua environment: no filesystem, process, package or Java bridge.
    globals.set("os", LuaValue.NIL)
    globals.set("io", LuaValue.NIL)
    globals.set("luajava", LuaValue.NIL)
    globals.set("package", LuaValue.NIL)
    globals.set("require", LuaValue.NIL)
    globals.set("dofile", LuaValue.NIL)
    globals.set("loadfile", LuaValue.NIL)

    globals.set("print", object : VarArgFunction() {
        override fun invoke(args: Varargs): Varargs {
            val values = (1..args.narg()).map { args.arg(it).tojstring() }
            log.append(values.joinToString("\t")).append('\n')
            return LuaValue.NONE
        }
    })

    return try {
        globals.load(code, "local-script").call()
        if (log.isEmpty()) ">> Script completed. No print output." else log.toString().trimEnd()
    } catch (error: LuaError) {
        log.append("LUA ERROR: ").append(error.message ?: "Unknown Lua error")
        log.toString().trimEnd()
    } catch (error: Exception) {
        log.append("ERROR: ").append(error.message ?: error.javaClass.simpleName)
        log.toString().trimEnd()
    }
}
