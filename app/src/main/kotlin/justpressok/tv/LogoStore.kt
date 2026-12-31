package justpressok.tv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

/** Keeps the picked logos on the device, one PNG file per tile. */
class LogoStore(context: Context) {
    private val folder = File(context.filesDir, "logos")

    /** Returns the name of the new file once it is written completely, or null if that failed. */
    fun save(logo: Bitmap): String? {
        folder.mkdirs()
        val name = "${UUID.randomUUID()}.png"
        val file = File(folder, name)
        val written = try {
            FileOutputStream(file).use {
                val done = logo.compress(Bitmap.CompressFormat.PNG, 100, it)
                // The stick may lose power at any time.
                it.fd.sync()
                done
            }
        } catch (_: IOException) {
            false
        }
        if (!written) file.delete()
        return name.takeIf { written }
    }

    /** Null if there is no logo or its file is missing or broken. The tile then looks as without a logo. */
    fun load(name: String?): Bitmap? {
        if (name == null || !isName(name)) return null
        val data = try {
            File(folder, name).readBytes()
        } catch (_: IOException) {
            return null
        }
        // Android decodes a cut off file as well and leaves the rest empty.
        return if (isComplete(data)) BitmapFactory.decodeByteArray(data, 0, data.size) else null
    }

    fun delete(name: String?) {
        if (name != null && isName(name)) File(folder, name).delete()
    }

    companion object {
        private val NAME = Regex("[0-9A-Za-z-]+\\.png")

        /** Only names like those from [save], so that a name never points outside the folder. */
        fun isName(name: String) = NAME.matches(name)

        /** Every PNG ends with an IEND chunk: its name and a checksum of four bytes. */
        fun isComplete(png: ByteArray) =
            png.size >= 8 && String(png, png.size - 8, 4, Charsets.US_ASCII) == "IEND"
    }
}
