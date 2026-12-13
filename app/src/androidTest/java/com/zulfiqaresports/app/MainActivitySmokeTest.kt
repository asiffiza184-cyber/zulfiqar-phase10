package com.zulfiqaresports.app

import android.view.WindowManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeLaunchesWithPrimaryRecordWorkflowAndSecureWindow() {
        composeRule.onNodeWithText("DATABASE COLLECTOR").assertIsDisplayed()
        composeRule.onNodeWithText("Create a new record").assertIsDisplayed()
        composeRule.onNodeWithText("NEW RECORD", substring = true).assertIsDisplayed()

        val flags = composeRule.activity.window.attributes.flags
        assertTrue(
            "Private screen protection must be active on app launch",
            (flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        )
    }

    @Test
    fun settingsOpensAndExposesLocalDataAndBackupControls() {
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("ZFQ CONTROL CENTER · Manage your offline-first workspace")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Server management").assertIsDisplayed()
        composeRule.onNodeWithText("Local database").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Backup & restore").performScrollTo().assertIsDisplayed()
    }


    @Test
    fun backupScreenExplainsPortableAndInstallBoundRecovery() {
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Backup & restore").performScrollTo().performClick()
        composeRule.onNodeWithText("Automatic local backup").assertIsDisplayed()
        composeRule.onNodeWithText("PORTABLE ENCRYPTED BACKUP").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("RUN BACKUP NOW").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("SELECT BACKUP TO RESTORE").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("DATABASE ENCRYPTION STATUS").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun localDatabaseScreenStatesOfflineStorageClearly() {
        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Local database").performScrollTo().performClick()
        composeRule.onNodeWithText("OFFLINE STORAGE ACTIVE").assertIsDisplayed()
        composeRule.onNodeWithText("Your ZFQ data stored on this device").assertIsDisplayed()
        composeRule.onNodeWithText("Database engine").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Room + SQLite").assertExists()
    }
}
