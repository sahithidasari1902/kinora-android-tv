package com.sahithi.kinora.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.sahithi.kinora.data.repo.MediaItem
import com.sahithi.kinora.data.repo.MediaType
import com.sahithi.kinora.data.repo.SortOption
import com.sahithi.kinora.data.repo.UiState
import com.sahithi.kinora.ui.components.EmptyBox
import com.sahithi.kinora.ui.components.ErrorBox
import com.sahithi.kinora.ui.components.KinoraButton
import com.sahithi.kinora.ui.components.LoadingBox
import com.sahithi.kinora.ui.components.PosterCard
import com.sahithi.kinora.ui.components.ScreenPadding
import com.sahithi.kinora.ui.components.Tab
import com.sahithi.kinora.ui.components.TopBar
import com.sahithi.kinora.ui.components.kinoraViewModel
import com.sahithi.kinora.ui.theme.KinoraColors
import java.util.Calendar

@Composable
fun SearchScreen(onTab: (Tab) -> Unit, onSwitchProfile: () -> Unit, onOpen: (MediaItem) -> Unit) {
    val vm = kinoraViewModel { SearchViewModel(it.media) }
    val filters by vm.filters.collectAsState()
    val results by vm.results.collectAsState()
    val genres by vm.genres.collectAsState()
    val keyboard = LocalSoftwareKeyboardController.current
    val fieldFocus = remember { FocusRequester() }
    val thisYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().background(KinoraColors.Background),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                TopBar(Tab.SEARCH, onTab, onSwitchProfile, horizontalPadding = 0.dp)
                BasicTextField(
                    value = filters.query,
                    onValueChange = vm::setQuery,
                    singleLine = true,
                    textStyle = TextStyle(color = KinoraColors.TextPrimary, fontSize = 22.sp),
                    cursorBrush = SolidColor(KinoraColors.Accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(fieldFocus),
                    decorationBox = { inner ->
                        Box(
                            Modifier.fillMaxWidth()
                                .background(KinoraColors.Surface, RoundedCornerShape(12.dp))
                                .border(2.dp, KinoraColors.Accent, RoundedCornerShape(12.dp))
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            if (filters.query.isEmpty()) Text("Search movies and TV shows…", color = KinoraColors.TextSecondary, fontSize = 22.sp)
                            inner()
                        }
                    },
                )
                LaunchedEffect(Unit) { runCatching { fieldFocus.requestFocus() } }

                FilterRow("Type") {
                    item { KinoraButton("All", { vm.setType(null) }, selected = filters.type == null) }
                    item { KinoraButton("Movies", { vm.setType(MediaType.MOVIE) }, selected = filters.type == MediaType.MOVIE) }
                    item { KinoraButton("TV Shows", { vm.setType(MediaType.TV) }, selected = filters.type == MediaType.TV) }
                }
                FilterRow("Genre") {
                    item { KinoraButton("Any", { vm.setGenre(null) }, selected = filters.genre == null) }
                    val visible = genres.filter { filters.type == null || it.type == filters.type }
                    items(visible, key = { "${it.type}-${it.id}" }) { g ->
                        val label = if (filters.type == null) "${g.name} (${if (g.type == MediaType.MOVIE) "Movie" else "TV"})" else g.name
                        KinoraButton(label, { vm.setGenre(g) }, selected = filters.genre == g)
                    }
                }
                FilterRow("Year") {
                    item { KinoraButton("Any", { vm.setYear(null) }, selected = filters.year == null) }
                    items((thisYear downTo thisYear - 15).toList()) { y ->
                        KinoraButton(y.toString(), { vm.setYear(y) }, selected = filters.year == y)
                    }
                }
                FilterRow("Rating") {
                    listOf(null to "Any", 6.0 to "6+", 7.0 to "7+", 8.0 to "8+").forEach { (r, label) ->
                        item { KinoraButton(label, { vm.setMinRating(r) }, selected = filters.minRating == r) }
                    }
                    item { Text("   Sort:", color = KinoraColors.TextSecondary, style = MaterialTheme.typography.titleMedium) }
                    items(SortOption.entries) { s ->
                        KinoraButton(s.label, { vm.setSort(s) }, selected = filters.sort == s)
                    }
                }
                Text(
                    if (filters.query.isBlank()) "Browse with filters, or type to search" else "Results for \"${filters.query}\"",
                    style = MaterialTheme.typography.titleLarge, color = KinoraColors.TextPrimary,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }

        when (val r = results) {
            UiState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) { LoadingBox(label = "Searching…") }
            is UiState.Error -> item(span = { GridItemSpan(maxLineSpan) }) { ErrorBox(r.message, onRetry = vm::retry) }
            is UiState.Success ->
                if (r.data.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyBox("No titles match. Try another word or remove some filters.")
                } else items(r.data, key = { "${it.type}-${it.id}" }) { item ->
                    PosterCard(item, onClick = { onOpen(item) })
                }
        }
    }
}

@Composable
private fun FilterRow(label: String, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = KinoraColors.TextSecondary, modifier = Modifier.width(90.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp), content = content)
    }
}
