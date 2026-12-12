package com.sahithi.kinora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.sahithi.kinora.ui.theme.KinoraColors

enum class Tab { HOME, SEARCH, MY_LIST }

/** Top navigation shared by Home, Search and My List. */
@Composable
fun TopBar(
    current: Tab,
    onTab: (Tab) -> Unit,
    onSwitchProfile: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: androidx.compose.ui.unit.Dp = ScreenPadding,
) {
    val profile by services().library.activeProfile.collectAsState()
    Row(
        modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("REELVANA", fontSize = 26.sp, fontWeight = FontWeight.Black, color = KinoraColors.Accent)
        Spacer(Modifier.width(24.dp))
        KinoraButton("Home", { onTab(Tab.HOME) }, icon = Icons.Filled.Home, selected = current == Tab.HOME)
        KinoraButton("Search", { onTab(Tab.SEARCH) }, icon = Icons.Filled.Search, selected = current == Tab.SEARCH)
        KinoraButton("My List", { onTab(Tab.MY_LIST) }, icon = Icons.Filled.Bookmarks, selected = current == Tab.MY_LIST)
        Spacer(Modifier.weight(1f))
        profile?.let { p ->
            val color = KinoraColors.ProfileColors[p.colorIndex % KinoraColors.ProfileColors.size]
            KinoraButton("${p.name} • Switch", onClick = onSwitchProfile)
            Box(Modifier.size(36.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                Text(p.name.take(1).uppercase(), color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
