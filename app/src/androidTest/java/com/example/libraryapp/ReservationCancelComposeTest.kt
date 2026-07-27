package com.example.libraryapp

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.libraryapp.data.remote.dto.BookByQrDto
import com.example.libraryapp.data.remote.dto.ReservationDto
import com.example.libraryapp.ui.member.CancelReservationDialog
import com.example.libraryapp.ui.member.MemberReservationListCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReservationCancelComposeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun cancelButtonVisibilityFollowsCanCancel() {
        composeRule.setContent {
            MaterialTheme {
                MemberReservationListCard(
                    reservation = reservation(canCancel = true),
                    onOpenBook = {}
                )
            }
        }

        composeRule.onNodeWithText("Atsaukti rezervacija").assertExists()

        composeRule.setContent {
            MaterialTheme {
                MemberReservationListCard(
                    reservation = reservation(canCancel = false),
                    onOpenBook = {}
                )
            }
        }

        composeRule.onNodeWithText("Atsaukti rezervacija").assertDoesNotExist()
    }

    @Test
    fun cancelButtonShowsReservationScopedLoading() {
        composeRule.setContent {
            MaterialTheme {
                MemberReservationListCard(
                    reservation = reservation(id = 5, canCancel = true),
                    isCancelLoading = true,
                    onOpenBook = {}
                )
            }
        }

        composeRule.onNodeWithText("Atsaukiama...").assertExists()
    }

    @Test
    fun confirmationDialogRequiresExplicitConfirm() {
        var confirmed = 0
        var dismissed = 0

        composeRule.setContent {
            MaterialTheme {
                CancelReservationDialog(
                    reservation = reservation(canCancel = true),
                    isLoading = false,
                    onConfirm = { confirmed += 1 },
                    onDismiss = { dismissed += 1 }
                )
            }
        }

        composeRule.onNodeWithText("Atsaukti rezervacija?").assertExists()
        composeRule.onNodeWithText("Grizti").performClick()
        assertEquals(0, confirmed)
        assertEquals(1, dismissed)

        composeRule.setContent {
            MaterialTheme {
                CancelReservationDialog(
                    reservation = reservation(canCancel = true),
                    isLoading = false,
                    onConfirm = { confirmed += 1 },
                    onDismiss = { dismissed += 1 }
                )
            }
        }

        composeRule.onNodeWithText("Atsaukti").performClick()
        assertEquals(1, confirmed)
    }

    private fun reservation(
        id: Int = 1,
        canCancel: Boolean
    ): ReservationDto {
        return ReservationDto(
            id = id,
            library_id = 1,
            book_id = 7,
            user_id = 9,
            scope = "library",
            branch_id = null,
            status = "laukia",
            status_label = "Aktyvi",
            reserved_at = "2026-07-27T10:00:00Z",
            ready_at = null,
            expires_at = null,
            notes = null,
            is_pending = true,
            is_ready = false,
            is_current = true,
            can_cancel = canCancel,
            display_status = "Aktyvi",
            reservation_scope = "library",
            book = BookByQrDto(id = 7, title = "Test Book", subtitle = null, isbn = "123"),
            user = null,
            branch = null,
            pickup_branch = null,
            queuePosition = 1,
            queueSize = 3
        )
    }
}
