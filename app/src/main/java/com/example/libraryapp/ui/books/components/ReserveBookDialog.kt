package com.example.libraryapp.ui.books.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.libraryapp.data.remote.dto.BranchDto
import com.example.libraryapp.data.remote.dto.MemberDto

@Composable
fun ReserveBookDialog(
    visible: Boolean,
    memberQuery: String,
    onMemberQueryChange: (String) -> Unit,
    expiresAt: String,
    onExpiresAtChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    scope: String,
    onScopeChange: (String) -> Unit,
    selectedBranchId: Int?,
    onBranchSelected: (Int?) -> Unit,
    branchOptions: List<BranchDto>,
    isStaff: Boolean,
    staffBranchName: String?,
    isSearchingMembers: Boolean,
    members: List<MemberDto>,
    selectedMember: MemberDto?,
    onMemberSelected: (MemberDto) -> Unit,
    onClearSelectedMember: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    var isSelectingMember by remember { mutableStateOf(selectedMember == null) }
    var scopeExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(selectedMember) {
        if (selectedMember != null) {
            isSelectingMember = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            if (isSelectingMember) {
                MemberPickerContent(
                    memberQuery = memberQuery,
                    onMemberQueryChange = onMemberQueryChange,
                    isSearchingMembers = isSearchingMembers,
                    members = members,
                    onMemberSelected = { member ->
                        onMemberSelected(member)
                        isSelectingMember = false
                    },
                    onBack = {
                        if (selectedMember == null) {
                            onDismiss()
                        } else {
                            isSelectingMember = false
                        }
                    }
                )
            } else {
                ReservationFormContent(
                    selectedMember = selectedMember,
                    expiresAt = expiresAt,
                    onExpiresAtChange = onExpiresAtChange,
                    notes = notes,
                    onNotesChange = onNotesChange,
                    scope = scope,
                    onScopeChange = onScopeChange,
                    selectedBranchId = selectedBranchId,
                    onBranchSelected = onBranchSelected,
                    branchOptions = branchOptions,
                    isStaff = isStaff,
                    staffBranchName = staffBranchName,
                    scopeExpanded = scopeExpanded,
                    onScopeExpandedChange = { scopeExpanded = it },
                    onChangeMember = {
                        onClearSelectedMember()
                        isSelectingMember = true
                    },
                    onConfirm = onConfirm,
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun ReservationFormContent(
    selectedMember: MemberDto?,
    expiresAt: String,
    onExpiresAtChange: (String) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    scope: String,
    onScopeChange: (String) -> Unit,
    selectedBranchId: Int?,
    onBranchSelected: (Int?) -> Unit,
    branchOptions: List<BranchDto>,
    isStaff: Boolean,
    staffBranchName: String?,
    scopeExpanded: Boolean,
    onScopeExpandedChange: (Boolean) -> Unit,
    onChangeMember: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Rezervuoti nariui",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        SelectedMemberCard(
            member = selectedMember,
            onChangeMember = onChangeMember
        )

        CompactDateField(
            value = expiresAt,
            onValueChange = onExpiresAtChange
        )

        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = { Text("Pastaba (nebutina)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        Text(
            text = "Rezervacijos apimtis",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        ScopeDropdown(
            scope = scope,
            onScopeChange = onScopeChange,
            selectedBranchId = selectedBranchId,
            onBranchSelected = onBranchSelected,
            branchOptions = branchOptions,
            isStaff = isStaff,
            staffBranchName = staffBranchName,
            expanded = scopeExpanded,
            onExpandedChange = onScopeExpandedChange
        )

        Button(
            onClick = onConfirm,
            enabled = selectedMember != null && (scope != "branch" || isStaff || selectedBranchId != null),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00866A))
        ) {
            Text("Rezervuoti")
        }

        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Uzdaryti")
        }
    }
}

@Composable
private fun MemberPickerContent(
    memberQuery: String,
    onMemberQueryChange: (String) -> Unit,
    isSearchingMembers: Boolean,
    members: List<MemberDto>,
    onMemberSelected: (MemberDto) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Atgal"
                )
            }
            Text(
                text = "Pasirinkti nari",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedTextField(
            value = memberQuery,
            onValueChange = onMemberQueryChange,
            label = { Text("Ieskoti pagal varda, el. pasta, nr.") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp)
        )

        if (isSearchingMembers) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(members) { member ->
                MemberResultCard(
                    member = member,
                    onClick = { onMemberSelected(member) }
                )
            }
        }
    }
}

@Composable
private fun SelectedMemberCard(
    member: MemberDto?,
    onChangeMember: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Pasirinktas narys",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F7F8)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (member != null) {
                    MemberAvatar(name = member.name)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = member.membership_number ?: "-",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = Color(0xFF00866A),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Narys nepasirinktas",
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onChangeMember,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(if (member == null) "Pasirinkti nari" else "Keisti nari")
        }
    }
}

@Composable
private fun MemberResultCard(
    member: MemberDto,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFB)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MemberAvatar(name = member.name)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "MEM: ${member.membership_number ?: "-"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = member.email ?: "-",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MemberAvatar(name: String) {
    val initials = name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "?" }

    Surface(
        shape = CircleShape,
        color = Color(0xFFDDF5EA),
        modifier = Modifier.size(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF00866A)
            )
        }
    }
}

@Composable
private fun CompactDateField(
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.all { it.isDigit() || it == '-' } && input.length <= 10) {
                onValueChange(input)
            }
        },
        label = { Text("Galioja iki") },
        trailingIcon = {
            Icon(
                imageVector = Icons.Filled.CalendarToday,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(10.dp)
    )
}

@Composable
private fun ScopeDropdown(
    scope: String,
    onScopeChange: (String) -> Unit,
    selectedBranchId: Int?,
    onBranchSelected: (Int?) -> Unit,
    branchOptions: List<BranchDto>,
    isStaff: Boolean,
    staffBranchName: String?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit
) {
    val selectedTitle = if (scope == "branch") {
        if (isStaff) "Tik mano filiale" else "Konkretus filialas"
    } else {
        "Visoje bibliotekoje"
    }
    val selectedSubtitle = if (scope == "branch") {
        if (isStaff) {
            staffBranchName?.let { "Filialas: $it" } ?: "Jusu priskirtas filialas"
        } else {
            branchOptions.firstOrNull { it.id == selectedBranchId }?.name ?: "Pasirinkite filiala"
        }
    } else {
        "Skaitytojas gali buti pakviestas pasiimti knyga is bet kurio sios bibliotekos filialo."
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExpandedChange(!expanded) },
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFB)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (scope == "branch") Icons.Filled.Business else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4B5563),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = selectedSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (expanded) {
            ScopeOption(
                selected = scope == "branch",
                title = if (isStaff) "Tik mano filiale" else "Konkretus filialas",
                subtitle = if (isStaff) {
                    staffBranchName?.let { "Filialas: $it" } ?: "Jusu priskirtas filialas"
                } else {
                    branchOptions.firstOrNull { it.id == selectedBranchId }?.name ?: "Pasirinkite filiala"
                },
                onClick = {
                    onScopeChange("branch")
                    if (isStaff) onBranchSelected(null)
                }
            )

            if (scope == "branch" && !isStaff) {
                branchOptions.forEach { branch ->
                    ScopeOption(
                        selected = selectedBranchId == branch.id,
                        title = branch.name,
                        subtitle = null,
                        onClick = { onBranchSelected(branch.id) }
                    )
                }
            }

            ScopeOption(
                selected = scope == "library",
                title = "Visoje bibliotekoje",
                subtitle = "Skaitytojas gali buti pakviestas pasiimti knyga is bet kurio sios bibliotekos filialo.",
                onClick = {
                    onScopeChange("library")
                    onBranchSelected(null)
                }
            )
        }
    }
}

@Composable
private fun ScopeOption(
    selected: Boolean,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F7F8)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(
                        if (selected) Color(0xFF00866A) else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MaterialTheme.colorScheme.surface, CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
