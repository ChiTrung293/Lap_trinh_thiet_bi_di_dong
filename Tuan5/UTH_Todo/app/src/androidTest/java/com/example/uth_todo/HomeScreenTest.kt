package com.example.uth_todo

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.uth_todo.ui.screens.HomeScreen
import com.example.uth_todo.ui.theme.UTH_TodoTheme
import com.example.uth_todo.ui.viewmodel.HomeViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testHomeScreenDisplay() {
        val homeViewModel = HomeViewModel().apply {
            useFallbackData()
        }
        composeTestRule.setContent {
            UTH_TodoTheme {
                HomeScreen(homeViewModel = homeViewModel)
            }
        }

        composeTestRule.onNodeWithText("Tiến độ hôm nay", substring = true).assertExists()
        composeTestRule.onNodeWithText("Việc hôm nay", substring = true).assertExists()
        composeTestRule.onNodeWithText("Học tập", substring = true).assertExists()
        composeTestRule.onNodeWithText("Cuộc sống", substring = true).assertExists()
    }
}
