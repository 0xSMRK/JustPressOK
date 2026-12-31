package justpressok.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoStoreTest {
    @Test fun noticesFilesThatWereCutOff() {
        val png = "...IDAT.....IEND1234".toByteArray(Charsets.US_ASCII)
        assertTrue(LogoStore.isComplete(png))
        assertFalse(LogoStore.isComplete(png.copyOf(png.size - 1)))
        assertFalse(LogoStore.isComplete(png.copyOf(5)))
        assertFalse(LogoStore.isComplete(ByteArray(0)))
    }
}
