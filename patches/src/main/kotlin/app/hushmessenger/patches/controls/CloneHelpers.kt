package app.hushmessenger.patches.controls

import app.morphe.patcher.patch.PatchException
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import org.w3c.dom.Document
import org.w3c.dom.Element

internal const val SHORTCUTS_DIRECTORIES = "res/xml*"
internal const val SETTINGS_LABEL = "hush_settings_label"
internal const val SETTINGS_LABEL_NAME = "HushMessenger"
internal const val DEFAULT_STRINGS = "res/values/strings.xml"
internal val MANIFEST_STRINGS: Map<String, Map<String, String>> = linkedMapOf(
    DEFAULT_STRINGS to linkedMapOf(SETTINGS_LABEL to "HushMessenger settings"),
    "res/values-vi/strings.xml" to linkedMapOf(SETTINGS_LABEL to "Cài đặt HushMessenger"),
    "res/values-zh-rTW/strings.xml" to linkedMapOf(SETTINGS_LABEL to "HushMessenger 設定"),
)

internal fun resolveShortcutsPath(decodedFiles: List<String>, readDocument: (String) -> Document): String {
    val candidates = decodedFiles.filter { it.startsWith("res/") && it.endsWith(".xml") && !it.startsWith("res/values") }
    val matches = candidates.filter { path -> runCatching { readDocument(path).documentElement.tagName == "shortcuts" }.getOrDefault(false) }
    return when {
        matches.size == 1 -> matches.single()
        matches.isEmpty() -> throw PatchException("Messenger clone: no shortcuts XML found in this APK.")
        else -> throw PatchException("Messenger clone: found ${matches.size} shortcuts files (${matches.joinToString()}). Expected exactly one.")
    }
}

private fun Element.children(tag: String) = (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }.filter { it.tagName == tag }
private fun Element.strings() = children("string")

internal fun Document.addStrings(strings: Map<String, String>) {
    val resources = documentElement
    if (resources?.tagName != "resources") throw PatchException("Messenger clone: a strings file has no resources element")
    val taken = resources.strings().map { it.getAttribute("name") }.toSet()
    strings.keys.firstOrNull { it in taken }?.let { throw PatchException("Messenger clone: the APK already has a string called $it") }
    for ((name, text) in strings) resources.appendChild(createElement("string").also { it.setAttribute("name", name); it.textContent = text })
}

internal fun Document.setString(name: String, text: String): Boolean {
    val string = documentElement?.strings()?.singleOrNull { it.getAttribute("name") == name } ?: return false
    string.textContent = text
    return true
}

internal fun com.android.tools.smali.dexlib2.iface.Method.hookId() =
    "$definingClass->$name(${parameterTypes.joinToString("")})$returnType"

internal fun Instruction.packageManagerCall(): String? {
    val method = (this as? ReferenceInstruction)?.reference as? MethodReference ?: return null
    val parameters = method.parameterTypes.map { it.toString() }
    val asked = when (opcode) {
        Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE -> parameters.takeIf { method.definingClass == "Landroid/content/pm/PackageManager;" }
        Opcode.INVOKE_STATIC, Opcode.INVOKE_STATIC_RANGE -> parameters.drop(1).takeIf { method.definingClass != "Landroid/content/pm/PackageManager;" && parameters.firstOrNull() == "Landroid/content/pm/PackageManager;" }
        else -> null
    } ?: return null
    return asked.joinToString("", "${method.name}(", ")") + method.returnType
}
