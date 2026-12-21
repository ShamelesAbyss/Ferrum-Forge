package com.shamelessabyss.ferrumforge

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shamelessabyss.ferrumforge.ui.ProjectFileTabs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProjectFilePickerUiTest {
    @get:Rule val rule = createComposeRule()

    @Test fun narrowPickerFiltersAndOpensOneResultFromKeyboard() {
        val longPath = "src/generated/one/unusually-long-submodule-name-with-details.rs"
        val paths = listOf("src/main.rs", "src/parser.rs", longPath)
        val active = mutableStateOf(paths.first())
        rule.setContent {
            MaterialTheme {
                Box(Modifier.width(260.dp)) {
                    ProjectFileTabs("test", paths, paths, active.value,
                        onOpenFile = { active.value = it }, onCloseTab = {}, onCreateFile = {}, isBusy = false)
                }
            }
        }
        rule.onNodeWithText("Files").performClick()
        rule.onNodeWithText("Find project file").performTextInput("generated details")
        rule.onNodeWithText("One result.", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Find project file").performImeAction()
        rule.onNodeWithText("Project files").assertDoesNotExist()
        rule.onNodeWithContentDescription("Open tab $longPath").assertIsSelected().assertIsDisplayed()
    }
}
