package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.PanelRuntimeState
import com.example.util.LocaleHelper
import com.example.util.PackageValidationResult
import com.example.util.PackageValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Quotex Panel", appName)
  }

  @Test
  fun `bengali and english localization resolve cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val bnCtx = LocaleHelper.localizedContext(context, "bn")
    val enCtx = LocaleHelper.localizedContext(context, "en")

    assertEquals("প্যানেল", bnCtx.getString(R.string.nav_panel))
    assertEquals("Panel", enCtx.getString(R.string.nav_panel))
    assertEquals("WAIT", bnCtx.getString(R.string.overlay_signal_wait))
  }

  @Test
  fun `package validator rejects empty or invalid and accepts valid package names`() {
    assertEquals(PackageValidationResult.Empty, PackageValidator.validate("   "))
    assertEquals(PackageValidationResult.InvalidFormat, PackageValidator.validate("quotex"))
    assertEquals(PackageValidationResult.InvalidFormat, PackageValidator.validate("com.bad package"))

    val valid = PackageValidator.validate("  com.vendor.quotex_app  ")
    assertTrue(valid is PackageValidationResult.Valid)
    assertEquals("com.vendor.quotex_app", (valid as PackageValidationResult.Valid).normalizedPackage)
  }

  @Test
  fun `runtime state updates and resets cleanly`() {
    PanelRuntimeState.resetStopped()
    PanelRuntimeState.update { it.copy(isServiceRunning = true, remainingSeconds = 45) }
    assertEquals(true, PanelRuntimeState.status.value.isServiceRunning)
    assertEquals(45, PanelRuntimeState.status.value.remainingSeconds)

    PanelRuntimeState.resetStopped()
    assertEquals(false, PanelRuntimeState.status.value.isServiceRunning)
    assertEquals(60, PanelRuntimeState.status.value.remainingSeconds)
  }
}
