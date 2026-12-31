package justpressok.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeButtonServiceTest {
    @Test
    fun `reacts to the home screen but not to the settings of the launcher`() {
        assertTrue(HomeButtonService.isHomeScreen("com.amazon.tv.launcher.ui.HomeActivity_vNext"))
        assertFalse(HomeButtonService.isHomeScreen("com.amazon.tv.launcher.ui.MainSettingsActivity"))
        assertFalse(HomeButtonService.isHomeScreen(null))
        assertTrue(HomeButtonService.isSettings("com.amazon.tv.launcher.ui.MainSettingsActivity"))
        assertFalse(HomeButtonService.isSettings("com.amazon.tv.launcher.ui.HomeActivity_vNext"))
    }
}
