package com.muhil.music.ui.screens.profile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muhil.music.domain.model.IsaiPreferences
import com.muhil.music.domain.model.IsaiProfile
import com.muhil.music.ui.components.GoldGradientButton
import com.muhil.music.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IsaiProfileScreen(
    initial: IsaiProfile?,
    onSave: (IsaiProfile) -> Unit,
    onExit: () -> Unit,
    editing: Boolean
) {
    var firstName by remember(initial) { mutableStateOf(initial?.firstName.orEmpty()) }
    var lastName by remember(initial) { mutableStateOf(initial?.lastName.orEmpty()) }
    var languages by remember(initial) { mutableStateOf(initial?.languages ?: emptySet()) }
    var artists by remember(initial) { mutableStateOf(initial?.favoriteArtists?.joinToString(", ").orEmpty()) }
    var actors by remember(initial) { mutableStateOf(initial?.favoriteActors?.joinToString(", ").orEmpty()) }
    var dataSaver by remember(initial) { mutableStateOf(initial?.dataSaver ?: true) }
    val value = IsaiProfile(firstName.trim(), lastName.trim(), languages, IsaiPreferences.parseNames(artists),
        IsaiPreferences.parseNames(actors), dataSaver)
    val fieldColors = OutlinedTextFieldDefaults.colors(focusedContainerColor = IsaiGlassFill,
        unfocusedContainerColor = IsaiGlassFill, focusedBorderColor = GoldPrimary,
        unfocusedBorderColor = IsaiGlassEdge, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
    Column(Modifier.fillMaxSize().background(isaiBackdrop()).verticalScroll(rememberScrollState()).padding(24.dp)) {
        TextButton(onClick = onExit) { Text(if (editing) "Back" else "Sign out") }
        Text(if (editing) "Your listening preferences" else "Make Isai yours", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text("Choose what you enjoy. Your profile stays on this device, linked to your account.", color = TextSecondary)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(firstName, { firstName = it.take(80) }, label = { Text("First name") },
            modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors, shape = RoundedCornerShape(16.dp))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(lastName, { lastName = it.take(80) }, label = { Text("Last name (optional)") },
            modifier = Modifier.fillMaxWidth(), singleLine = true, colors = fieldColors, shape = RoundedCornerShape(16.dp))
        Spacer(Modifier.height(20.dp))
        Text("Music languages", fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IsaiPreferences.languages.forEach { language ->
                FilterChip(selected = language in languages, onClick = {
                    languages = if (language in languages) languages - language else languages + language
                }, label = { Text(language) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldPrimary, selectedLabelColor = BgBlack))
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(artists, { artists = it.take(1200) }, label = { Text("Favourite singers and artists (optional)") },
            supportingText = { Text("Separate names with commas.") }, modifier = Modifier.fillMaxWidth(),
            colors = fieldColors, shape = RoundedCornerShape(16.dp))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(actors, { actors = it.take(1200) }, label = { Text("Favourite film actors (optional)") },
            modifier = Modifier.fillMaxWidth(), colors = fieldColors, shape = RoundedCornerShape(16.dp))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().isaiGlassPanel().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Data saver", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Text("Keep searches and playback offline; use cached lyrics only.", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = dataSaver, onCheckedChange = { dataSaver = it })
        }
        Spacer(Modifier.height(24.dp))
        GoldGradientButton(if (editing) "Save preferences" else "Continue to Isai", onClick = { onSave(value) },
            modifier = Modifier.fillMaxWidth(), enabled = value.completed)
        Spacer(Modifier.height(10.dp))
        if (!value.completed) Text("Enter your first name and select at least one music language.", color = TextSecondary)
    }
}
