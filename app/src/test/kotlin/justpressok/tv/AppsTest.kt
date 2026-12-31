package justpressok.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppsTest {
    @Test
    fun `usual banners and icons fit`() {
        assertTrue(Apps.fits(320, 180))
        assertTrue(Apps.fits(1920, 1080))
    }

    @Test
    fun `a plain colour without a size fits`() = assertTrue(Apps.fits(-1, -1))

    @Test
    fun `huge pictures do not fit, also beyond the range of Int`() {
        assertFalse(Apps.fits(6000, 5000))
        assertFalse(Apps.fits(70_000, 70_000))
    }
}
