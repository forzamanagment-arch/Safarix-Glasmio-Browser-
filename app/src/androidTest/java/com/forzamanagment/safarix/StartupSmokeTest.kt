package com.forzamanagment.safarix

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.core.app.ActivityScenario
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertFalse

@RunWith(AndroidJUnit4::class)
class StartupSmokeTest {
    @Test
    fun mainActivitySurvivesInitialComposition() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            Thread.sleep(5000)
            scenario.onActivity { activity ->
                assertFalse("MainActivity finished during startup", activity.isFinishing)
                assertFalse("MainActivity was destroyed during startup", activity.isDestroyed)
            }
        }
    }
}
