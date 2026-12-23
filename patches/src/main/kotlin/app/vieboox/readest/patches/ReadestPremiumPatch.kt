package app.vieboox.readest.patches

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption
import java.io.DataInputStream
import java.security.MessageDigest

private const val LIB_PATH = "lib/arm64-v8a/libreadestlib.so"
private const val PATCH_RESOURCE = "readest_premium_patch.bin"
private const val EXPECTED_LIB_SHA256 = "f3504a83edddc88d5809117daf4771dc80be221140e64615af45ef152e64816d"
private const val PATCH_MAGIC = "RSTP1"

private val READEST_0_12_26 = Compatibility(
    packageName = "com.bilingify.readest",
    name = "Readest",
    description = "Readest e-book reader",
    apkFileType = ApkFileType.APK,
    appIconColor = 0x1F2937,
    targets = listOf(
        AppTarget(
            version = "0.12.26",
            versionCodes = mapOf(SupportedAbi.ARM64_V8A to 12026),
        ),
    ),
)

@Suppress("unused")
val readestPremiumPatch = patch(
    name = "Readest Premium",
    description = "Unlocks premium features, renames the app, and disables in-app update prompts.",
    default = true,
) {
    compatibleWith(READEST_0_12_26)

    val appName by stringOption(
        key = "appName",
        title = "App name",
        description = "Name shown on the launcher and in the task switcher.",
        default = "Readest Premium",
        required = true,
        validator = { !it.isNullOrBlank() && it.length <= 40 },
    )

    execute {
        val displayName = (appName ?: "Readest Premium").trim()
        val lib = resourceFile(LIB_PATH)
        if (!lib.isFile || lib.length() == 0L) {
            throw PatchException("This patch needs the arm64 Readest 0.12.26 APK ($LIB_PATH is missing).")
        }

        val original = lib.readBytes()
        val digest = MessageDigest.getInstance("SHA-256").digest(original)
        val actualSha = digest.joinToString("") { "%02x".format(it) }
        if (!actualSha.equals(EXPECTED_LIB_SHA256, ignoreCase = true)) {
            throw PatchException(
                "Unsupported Readest native library ($actualSha). " +
                    "Use the unmodified arm64 0.12.26 APK.",
            )
        }

        val stream = object {}.javaClass.classLoader.getResourceAsStream(PATCH_RESOURCE)
            ?: throw PatchException("Patch data resource $PATCH_RESOURCE is missing.")
        val patched = original.copyOf()
        DataInputStream(stream).use { input ->
            val magic = ByteArray(8)
            input.readFully(magic)
            if (String(magic, 0, 5, Charsets.US_ASCII) != PATCH_MAGIC) {
                throw PatchException("Patch data has an unexpected format.")
            }
            val count = readIntLE(input)
            if (count != 4) throw PatchException("Patch data has an unexpected asset count: $count")
            repeat(count) {
                val offset = readLongLE(input)
                val oldLength = readLongLE(input)
                val newLength = readLongLE(input)
                val lengthFieldOffset = readLongLE(input)
                if (offset < 0 || oldLength <= 0 || newLength <= 0 || newLength > oldLength ||
                    offset + oldLength > patched.size ||
                    lengthFieldOffset < 0 || lengthFieldOffset + 8 > patched.size
                ) {
                    throw PatchException("Patch data points outside the Readest native library.")
                }
                if (newLength > Int.MAX_VALUE) throw PatchException("Invalid replacement size.")
                val replacement = ByteArray(newLength.toInt())
                input.readFully(replacement)
                System.arraycopy(replacement, 0, patched, offset.toInt(), replacement.size)
                patched.fill(0, offset.toInt() + replacement.size, offset.toInt() + oldLength.toInt())
                putLongLE(patched, lengthFieldOffset.toInt(), newLength)
            }
            if (input.read() != -1) throw PatchException("Patch data has trailing bytes.")
        }
        lib.writeBytes(patched)

        resourceXml("res/values/strings.xml").use { strings ->
            strings.resource("app_name").text = displayName
            strings.resource("main_activity_title").text = displayName
        }
    }
}

private fun readIntLE(input: DataInputStream): Int {
    val b = ByteArray(4)
    input.readFully(b)
    return (b[0].toInt() and 0xff) or
        ((b[1].toInt() and 0xff) shl 8) or
        ((b[2].toInt() and 0xff) shl 16) or
        ((b[3].toInt() and 0xff) shl 24)
}

private fun readLongLE(input: DataInputStream): Long {
    val b = ByteArray(8)
    input.readFully(b)
    var value = 0L
    for (i in 0 until 8) value = value or ((b[i].toLong() and 0xff) shl (8 * i))
    return value
}

private fun putLongLE(target: ByteArray, offset: Int, value: Long) {
    for (i in 0 until 8) target[offset + i] = ((value ushr (8 * i)) and 0xff).toByte()
}
