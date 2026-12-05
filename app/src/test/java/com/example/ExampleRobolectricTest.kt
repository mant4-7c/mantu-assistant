package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.commands.LocalCommandOutcome
import com.example.commands.LocalCommandProcessor
import com.example.data.DiagnosticLogger
import com.example.model.AssistantSettings
import com.example.voice.WakePhraseDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name and developer credit match Mantu Assistant`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Mantu Assistant", context.getString(R.string.app_name))
        assertEquals("(Developed by Mantu)", context.getString(R.string.app_credit))
    }

    @Test
    fun `startup greeting uses saved user name or defaults to Mantu`() {
        val custom = AssistantSettings(userName = "Ravi", isLoggedIn = true)
        assertEquals("Hey Ravi, your assistant is ready", custom.buildStartupGreeting())

        val blank = AssistantSettings(userName = "   ", isLoggedIn = true)
        assertEquals("Hey Mantu, your assistant is ready", blank.buildStartupGreeting())
    }

    @Test
    fun `wake phrase detector handles exact phrase, variants, and inline commands`() {
        val exact = WakePhraseDetector.detect("Hey Mantu Assistant")
        assertTrue(exact.detected)
        assertEquals("", exact.inlineCommand)

        val inline = WakePhraseDetector.detect("hey mantu assistant turn on flashlight")
        assertTrue(inline.detected)
        assertEquals("turn on flashlight", inline.inlineCommand)

        val shortVariant = WakePhraseDetector.detect("Hey Mantu, open Wi-Fi settings")
        assertTrue(shortVariant.detected)
        assertEquals("open Wi-Fi settings", shortVariant.inlineCommand)

        val nonWake = WakePhraseDetector.detect("What is the capital of Karnataka?")
        assertFalse(nonWake.detected)
    }

    @Test
    fun `quick action commands resolve directly to device intents`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val processor = LocalCommandProcessor(context, DiagnosticLogger())

        val alarm = processor.tryExecute("Set alarm") as LocalCommandOutcome.Handled
        assertEquals("DEVICE_ALARM", alarm.intentType)

        val flash = processor.tryExecute("Toggle flashlight") as LocalCommandOutcome.Handled
        assertEquals("DEVICE_FLASHLIGHT", flash.intentType)

        val weather = processor.tryExecute("Check weather") as LocalCommandOutcome.Handled
        assertEquals("DEVICE_WEATHER", weather.intentType)

        val settings = processor.tryExecute("Open system settings") as LocalCommandOutcome.Handled
        assertEquals("DEVICE_SETTINGS", settings.intentType)
    }
}
