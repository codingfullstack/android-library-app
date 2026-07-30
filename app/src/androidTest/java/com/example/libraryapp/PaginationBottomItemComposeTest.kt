package com.example.libraryapp

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.libraryapp.data.pagination.PaginationState
import com.example.libraryapp.ui.common.paginationBottomItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PaginationBottomItemComposeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun visibleBottomItemDoesNotCallLoadMoreAgainOnRecomposition() {
        var loadMoreCalls = 0

        composeRule.setContent {
            var recompositions by remember { mutableIntStateOf(0) }
            val pagination = PaginationState(
                items = listOf("A"),
                filters = Unit,
                currentPage = 1,
                lastPage = 2,
                nextPage = 2
            )

            MaterialTheme {
                LazyColumn {
                    item {
                        androidx.compose.material3.Button(
                            onClick = { recompositions += 1 }
                        ) {
                            androidx.compose.material3.Text("Recompose $recompositions")
                        }
                    }
                    item {
                        androidx.compose.material3.Text("A")
                    }
                    paginationBottomItem(
                        pagination = pagination,
                        onLoadMore = { loadMoreCalls += 1 },
                        onRetry = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(1, loadMoreCalls)

        repeat(3) {
            composeRule.onNodeWithText("Recompose $it").performClick()
            composeRule.waitForIdle()
        }

        assertEquals(1, loadMoreCalls)
    }

    @Test
    fun paginationErrorShowsRetryWithoutClearingContent() {
        var retryCalls = 0

        composeRule.setContent {
            val pagination = PaginationState(
                items = listOf("A"),
                filters = Unit,
                currentPage = 1,
                lastPage = 2,
                nextPage = 2,
                paginationError = "Network failed"
            )

            MaterialTheme {
                LazyColumn {
                    item {
                        androidx.compose.material3.Text("A")
                    }
                    paginationBottomItem(
                        pagination = pagination,
                        onLoadMore = {},
                        onRetry = { retryCalls += 1 }
                    )
                }
            }
        }

        composeRule.onNodeWithText("A").assertExists()
        composeRule.onNodeWithText("Network failed").assertExists()
        composeRule.onNodeWithText("Bandyti dar karta").performClick()

        assertEquals(1, retryCalls)
    }
}
