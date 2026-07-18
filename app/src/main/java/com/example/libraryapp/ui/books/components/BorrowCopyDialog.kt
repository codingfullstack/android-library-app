package com.example.libraryapp.ui.books.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.libraryapp.data.remote.dto.MemberDto
import com.example.libraryapp.data.remote.dto.ReservationDto
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

@Composable
fun BorrowCopyDialog(
    visible: Boolean,
    memberQuery: String,
    onMemberQueryChange: (String) -> Unit,
    selectedMember: MemberDto?,
    onSelectMember: (MemberDto) -> Unit,
    onClearSelectedMember: () -> Unit,
    dueDateInput: String,
    onDueDateInputChange: (String) -> Unit,
    noDueDate: Boolean,
    onNoDueDateChange: (Boolean) -> Unit,
    preferredReservation: ReservationDto?,
    overrideReservation: Boolean,
    onOverrideReservationChange: (Boolean) -> Unit,
    overrideReason: String,
    onOverrideReasonChange: (String) -> Unit,
    isSearchingMembers: Boolean,
    members: List<MemberDto>,
    onPatvirtinti: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val scrollState = rememberScrollState()

    fun isValidFutureDate(value: String): Boolean {
        return try {
            val parsed = LocalDate.parse(value, dateFormatter)
            parsed.isAfter(LocalDate.now())
        } catch (_: DateTimeParseException) {
            false
        }
    }

    fun formatApiDate(value: String?): String {
        if (value.isNullOrBlank()) return "-"

        return try {
            OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        } catch (_: Exception) {
            value
        }
    }

    val isDueDateValid = dueDateInput.isBlank() || isValidFutureDate(dueDateInput)

    val dueDateError = when {
        noDueDate -> null
        dueDateInput.isBlank() -> null
        !Regex("""\d{4}-\d{2}-\d{2}""").matches(dueDateInput) ->
            "Naudok formata YYYY-MM-DD"
        !isDueDateValid ->
            "Data turi būti vėlesnė nei šiandien"
        else -> null
    }

    val isOverrideCase = preferredReservation?.user_id != null &&
            selectedMember != null &&
            selectedMember.id != preferredReservation.user_id

    val canPatvirtinti = selectedMember != null &&
            (noDueDate || dueDateInput.isBlank() || dueDateError == null) &&
            (!isOverrideCase || (overrideReservation && overrideReason.isNotBlank()))

    val visibleMembers = remember(members, selectedMember) {
        buildList {
            selectedMember?.let { add(it) }
            addAll(members.filterNot { member -> member.id == selectedMember?.id })
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = screenHeight * 0.92f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Išduoti kopija",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(24.dp)
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(scrollState)
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        preferredReservation?.let { reservation ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFF6F3FF)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Aktyvi rezervacija", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        reservation.user?.name ?: "-",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text("Nario nr.: ${reservation.user?.membership_number ?: "-"}")
                                    reservation.expires_at?.takeIf { reservation.is_ready == true }?.let {
                                        Text("Atsiimti iki: ${formatApiDate(it)}")
                                    }
                                    reservation.ready_at?.takeIf { reservation.is_ready == true }?.let {
                                        Text("Paruošta nuo: ${formatApiDate(it)}")
                                    }
                                    reservation.pickup_branch?.name?.takeIf { reservation.is_ready == true }?.let {
                                        Text("Atsiimti: $it")
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = memberQuery,
                            onValueChange = onMemberQueryChange,
                            label = { Text("Ieškoti pagal vardą, el. paštą ar nario nr.") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = dueDateInput,
                            onValueChange = { newValue ->
                                if (newValue.all { it.isDigit() || it == '-' } && newValue.length <= 10) {
                                    onDueDateInputChange(newValue)
                                }
                            },
                            label = { Text("Grąžinimo data (YYYY-MM-DD)") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !noDueDate,
                            isError = dueDateError != null,
                            supportingText = {
                                dueDateError?.let { Text(it) }
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.CalendarToday,
                                    contentDescription = null
                                )
                            },
                            placeholder = {
                                Text("2026-04-30")
                            }
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = noDueDate,
                                onCheckedChange = { checked ->
                                    onNoDueDateChange(checked)
                                    if (checked) {
                                        onDueDateInputChange("")
                                    }
                                }
                            )
                            Text("Be limito")
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (isOverrideCase) {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Ši knyga turi aktyvią rezervaciją kitam nariui",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        "Jei tęsite išdavimą, tai bus rezervacijos override veiksmas ir bus įrašytas į auditą."
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Checkbox(
                                            checked = overrideReservation,
                                            onCheckedChange = onOverrideReservationChange
                                        )
                                        Text("Ignoruoti rezervacija")
                                    }
                                    OutlinedTextField(
                                        value = overrideReason,
                                        onValueChange = onOverrideReasonChange,
                                        label = { Text("Komentaras") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2
                                    )
                                }
                            }
                        }

                        if (isSearchingMembers) {
                            Text("Kraunami nariai...")
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Pasirinkite nari",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            visibleMembers.forEach { member ->
                                val isSelected = selectedMember?.id == member.id

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) Color(0xFF17875B) else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onSelectMember(member) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) Color(0xFFF5FBF8) else MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isSelected) Color(0xFFDFF1E9) else Color(0xFFF2F5F7),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = memberInitials(member.name),
                                                    color = if (isSelected) Color(0xFF17875B) else MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = member.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )

                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = Color(0xFFEAF7F2)
                                            ) {
                                                Text(
                                                    text = "Aktyvus narys",
                                                    color = Color(0xFF17875B),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }

                                            Text(
                                                text = "Nario nr.: ${member.membership_number ?: "-"}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )

                                            member.email?.let {
                                                MemberMetaRow(Icons.Filled.Email, it)
                                            }

                                            member.phone?.let {
                                                MemberMetaRow(Icons.Filled.Phone, it)
                                            }
                                        }

                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF17875B),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Uždaryti")
                        }

                        Button(
                            onClick = onPatvirtinti,
                            enabled = canPatvirtinti,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Išduoti kopija")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberMetaRow(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun memberInitials(name: String): String {
    return name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { part -> part.take(1).uppercase() }
        .ifBlank { "N" }
}




