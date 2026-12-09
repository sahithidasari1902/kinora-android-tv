package com.sahithi.kinora.ui.profiles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.sahithi.kinora.data.local.ProfileEntity
import com.sahithi.kinora.ui.components.KinoraButton
import com.sahithi.kinora.ui.components.services
import com.sahithi.kinora.ui.theme.KinoraColors
import kotlinx.coroutines.launch

/**
 * "Who's watching?" — shown on every launch. Profiles are local only (no accounts).
 * Select = click, delete = long-press (with confirmation).
 */
@Composable
fun ProfilesScreen(onProfileChosen: () -> Unit) {
    val library = services().library
    val profiles by library.profiles.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<ProfileEntity?>(null) }
    val firstFocus = remember { FocusRequester() }

    Box(Modifier.fillMaxSize().background(KinoraColors.Background), contentAlignment = Alignment.Center) {
        when {
            creating -> CreateProfileForm(
                nextColor = (profiles?.size ?: 0) % KinoraColors.ProfileColors.size,
                onCancel = { creating = false },
                onCreate = { name, color ->
                    scope.launch {
                        library.createProfile(name, color)
                        creating = false
                    }
                },
            )
            toDelete != null -> ConfirmDelete(
                profile = toDelete!!,
                onConfirm = {
                    val p = toDelete!!
                    scope.launch { library.deleteProfile(p); toDelete = null }
                },
                onCancel = { toDelete = null },
            )
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Who's watching?", style = MaterialTheme.typography.displayMedium, color = KinoraColors.TextPrimary)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (profiles.isNullOrEmpty()) "Create a profile to get started"
                    else "Choose a profile • long-press OK to delete",
                    style = MaterialTheme.typography.bodyLarge, color = KinoraColors.TextSecondary,
                )
                Spacer(Modifier.height(40.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    items(profiles.orEmpty(), key = { it.id }) { profile ->
                        ProfileTile(
                            name = profile.name,
                            color = KinoraColors.ProfileColors[profile.colorIndex % KinoraColors.ProfileColors.size],
                            initial = profile.name.take(1).uppercase(),
                            modifier = if (profile == profiles?.firstOrNull()) Modifier.focusRequester(firstFocus) else Modifier,
                            onClick = { library.selectProfile(profile); onProfileChosen() },
                            onLongClick = { toDelete = profile },
                        )
                    }
                    if ((profiles?.size ?: 0) < 6) {
                        item {
                            ProfileTile(
                                name = "Add profile",
                                color = KinoraColors.SurfaceHigh,
                                icon = true,
                                modifier = if (profiles.isNullOrEmpty()) Modifier.focusRequester(firstFocus) else Modifier,
                                onClick = { creating = true },
                            )
                        }
                    }
                }
                LaunchedEffect(profiles) { if (profiles != null) runCatching { firstFocus.requestFocus() } }
            }
        }
    }
}

@Composable
private fun ProfileTile(
    name: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    initial: String = "",
    icon: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier.size(140.dp),
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(20.dp)),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.1f),
            colors = ClickableSurfaceDefaults.colors(containerColor = color, focusedContainerColor = color),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(4.dp, Color.White), shape = RoundedCornerShape(20.dp)),
            ),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (icon) Icon(Icons.Filled.Add, contentDescription = "Add profile", modifier = Modifier.size(56.dp), tint = Color.White)
                else Text(initial, fontSize = 64.sp, color = Color.White)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(name, style = MaterialTheme.typography.titleMedium, color = KinoraColors.TextPrimary)
    }
}

@Composable
private fun CreateProfileForm(nextColor: Int, onCancel: () -> Unit, onCreate: (String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var color by remember { mutableIntStateOf(nextColor) }
    val fieldFocus = remember { FocusRequester() }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) error = "Please enter a name" else onCreate(trimmed.take(20), color)
    }

    Column(Modifier.width(620.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("New profile", style = MaterialTheme.typography.headlineLarge, color = KinoraColors.TextPrimary)
        Spacer(Modifier.height(24.dp))
        BasicTextField(
            value = name,
            onValueChange = { name = it.take(20); error = null },
            singleLine = true,
            textStyle = TextStyle(color = KinoraColors.TextPrimary, fontSize = 24.sp),
            cursorBrush = SolidColor(KinoraColors.Accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth().focusRequester(fieldFocus),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth()
                        .background(KinoraColors.Surface, RoundedCornerShape(12.dp))
                        .border(2.dp, KinoraColors.Accent, RoundedCornerShape(12.dp))
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    if (name.isEmpty()) Text("Profile name", color = KinoraColors.TextSecondary, fontSize = 24.sp)
                    inner()
                }
            },
        )
        error?.let { Text(it, color = KinoraColors.Accent, modifier = Modifier.padding(top = 8.dp)) }
        Spacer(Modifier.height(24.dp))
        Text("Colour", style = MaterialTheme.typography.titleMedium, color = KinoraColors.TextSecondary)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            KinoraColors.ProfileColors.forEachIndexed { index, c ->
                Surface(
                    onClick = { color = index },
                    modifier = Modifier.size(52.dp),
                    shape = ClickableSurfaceDefaults.shape(CircleShape),
                    colors = ClickableSurfaceDefaults.colors(containerColor = c, focusedContainerColor = c),
                    scale = ClickableSurfaceDefaults.scale(focusedScale = 1.2f),
                    border = ClickableSurfaceDefaults.border(
                        focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = CircleShape),
                    ),
                ) {
                    if (index == color) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White)
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            KinoraButton("Create", onClick = { submit() }, selected = true)
            KinoraButton("Cancel", onClick = onCancel)
        }
    }
    LaunchedEffect(Unit) { runCatching { fieldFocus.requestFocus() } }
}

@Composable
private fun ConfirmDelete(profile: ProfileEntity, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val focus = remember { FocusRequester() }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Delete \"${profile.name}\"?", style = MaterialTheme.typography.headlineLarge, color = KinoraColors.TextPrimary)
        Spacer(Modifier.height(12.dp))
        Text(
            "Its My List and viewing progress will also be removed.",
            style = MaterialTheme.typography.bodyLarge, color = KinoraColors.TextSecondary,
        )
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            KinoraButton("Cancel", onClick = onCancel, modifier = Modifier.focusRequester(focus))
            KinoraButton("Delete", onClick = onConfirm, selected = true)
        }
    }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}
