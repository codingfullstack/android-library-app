package com.example.libraryapp

import com.example.libraryapp.data.remote.dto.UserDto
import com.example.libraryapp.ui.home.staffGreetingRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeGreetingTest {
    @Test
    fun adminUserMapsToAdminGreetingRole() {
        val user = user(role = "administratorius")

        assertEquals("Admin", user.staffGreetingRole())
    }

    @Test
    fun unknownRoleDoesNotUseTemporaryTeamFallback() {
        val user = user(role = null)

        assertNull(user.staffGreetingRole())
    }

    private fun user(role: String?): UserDto {
        return UserDto(
            id = 1,
            library_id = 1,
            library_name = "Biblioteka",
            branch_id = null,
            branch_name = null,
            name = "Test User",
            email = "test@example.com",
            role = role,
            phone = null,
            membership_number = null,
            is_active = true
        )
    }
}
