/*
 * Copyright (C) 2025 AxionOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.android.axion.axthemestore.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.axion.axthemestore.R
import com.android.axion.axthemestore.data.model.Theme
import com.android.axion.axthemestore.data.model.ThemeInstallState
import com.android.axion.axthemestore.ui.components.AsyncNetworkImage
import com.android.axion.axthemestore.ui.components.BackGesturePreview
import com.android.axion.axthemestore.ui.components.BatteryStylePreview
import com.android.axion.axthemestore.ui.components.ThemeCard
import com.android.axion.axthemestore.ui.components.ThemePackagePreview
import com.android.axion.axthemestore.viewmodel.ThemeStoreUiState
import com.android.axion.axthemestore.viewmodel.ThemeStoreViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeStoreScreen(
    viewModel: ThemeStoreViewModel,
    onThemeClick: (Theme) -> Unit,
    onNavigateToInstalledComponents: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeStates by viewModel.themeStates.collectAsStateWithLifecycle()
    
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    var expandedSections by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val browseListState = rememberLazyListState()
    
    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isSearchActive) {
                SearchScreen(
                    viewModel = viewModel,
                    searchQuery = searchQuery,
                    onSearchChange = { 
                        searchQuery = it
                        viewModel.searchThemes(it)
                    },
                    onBack = { 
                        isSearchActive = false
                        searchQuery = ""
                        viewModel.searchThemes("")
                    },
                    themes = viewModel.getFilteredThemes(),
                    themeStates = themeStates,
                    onThemeClick = onThemeClick
                )
            } else {
                BrowseScreen(
                    uiState = uiState,
                    themeStates = themeStates,
                    onSearchClick = { isSearchActive = true },
                    onRefresh = { viewModel.loadThemes(forceRefresh = true) },
                    onThemeClick = onThemeClick,
                    listState = browseListState,
                    expandedSections = expandedSections,
                    onToggleSection = { id ->
                        expandedSections = ArrayList(
                            if (id in expandedSections) expandedSections - id else expandedSections + id
                        )
                    },
                    onNavigateToInstalledComponents = onNavigateToInstalledComponents
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryThemesScreen(
    categoryId: String,
    viewModel: ThemeStoreViewModel,
    onThemeClick: (Theme) -> Unit,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val themeStates by viewModel.themeStates.collectAsStateWithLifecycle()
    
    val category = uiState.categories.find { it.id == categoryId }
    val categoryName = themeCategoryTitle(categoryId)?.let { stringResource(it) }
        ?: category?.name ?: stringResource(R.string.themes)
    
    val categoryThemes = if (categoryId == "local") {
        uiState.themes.filter { it.isLocal }
    } else {
        uiState.themes.filter { it.category == categoryId }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = categoryName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> {
                    LoadingState()
                }
                uiState.error != null -> {
                    ErrorState(
                        message = uiState.error!!,
                        onRetry = { viewModel.loadThemes(forceRefresh = true) }
                    )
                }
                categoryThemes.isEmpty() -> {
                    EmptyState(isSearching = false)
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(categoryThemes, key = { it.id }) { theme ->
                            ThemeCard(
                                theme = theme,
                                installState = themeStates[theme.id] ?: ThemeInstallState.NotInstalled,
                                onClick = { onThemeClick(theme) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchScreen(
    viewModel: ThemeStoreViewModel,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onBack: () -> Unit,
    themes: List<Theme>,
    themeStates: Map<String, ThemeInstallState>,
    onThemeClick: (Theme) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back)
                )
            }
            
            TextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                placeholder = { 
                    Text(
                        stringResource(R.string.search_themes),
                        style = MaterialTheme.typography.bodyLarge
                    ) 
                },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
            
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.clear)
                    )
                }
            }
        }
        
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        
        if (themes.isEmpty() && searchQuery.isNotEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.no_results_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (searchQuery.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(themes, key = { it.id }) { theme ->
                    ThemeListItem(
                        theme = theme,
                        installState = themeStates[theme.id] ?: ThemeInstallState.NotInstalled,
                        onClick = { onThemeClick(theme) }
                    )
                }
            }
        } else {
            val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
            
            if (searchHistory.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Text(
                            text = stringResource(R.string.no_recent_searches),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.recent_searches),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        TextButton(onClick = { viewModel.clearSearchHistory() }) {
                            Text(stringResource(R.string.clear_all))
                        }
                    }
                    
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(searchHistory) { query ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSearchChange(query) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = query,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.removeSearchHistoryItem(query) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.remove),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowseScreen(
    uiState: ThemeStoreUiState,
    themeStates: Map<String, ThemeInstallState>,
    onSearchClick: () -> Unit,
    onRefresh: () -> Unit,
    onThemeClick: (Theme) -> Unit,
    listState: LazyListState,
    expandedSections: List<String>,
    onToggleSection: (String) -> Unit,
    onNavigateToInstalledComponents: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.themes),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.weight(1f))
            
            IconButton(onClick = onNavigateToInstalledComponents) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = stringResource(R.string.installed_components)
                )
            }
            
            IconButton(onClick = onSearchClick) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(R.string.search)
                )
            }
            
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.refresh)
                )
            }
        }
        
        when {
            uiState.isLoading -> {
                LoadingState()
            }
            uiState.error != null -> {
                ErrorState(
                    message = uiState.error!!,
                    onRetry = onRefresh
                )
            }
            else -> {
                if (uiState.themes.isEmpty()) {
                    EmptyState(isSearching = false)
                } else {
                    val themesByCategory = remember(uiState.themes) {
                        uiState.themes.groupBy { it.category }
                    }
                    val installedThemes = remember(uiState.themes, themeStates) {
                        uiState.themes.filter { theme ->
                            theme.isLocal || themeStates[theme.id] is ThemeInstallState.Installed ||
                                themeStates[theme.id] is ThemeInstallState.InstalledInactive
                        }
                    }
                    val featuredThemes = remember(uiState.themes) {
                        uiState.themes.shuffled().take(SECTION_PREVIEW_LIMIT)
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    ) {
                        themeSection(
                            id = "featured",
                            title = { stringResource(R.string.featured) },
                            icon = Icons.Default.Star,
                            themes = featuredThemes,
                            themeStates = themeStates,
                            expanded = false,
                            onToggleSection = onToggleSection,
                            onThemeClick = onThemeClick,
                        )
                        themeSection(
                            id = "installed",
                            title = { stringResource(R.string.installed) },
                            icon = Icons.Default.Layers,
                            themes = installedThemes,
                            themeStates = themeStates,
                            expanded = "installed" in expandedSections,
                            onToggleSection = onToggleSection,
                            onThemeClick = onThemeClick,
                        )
                        uiState.categories.filterNot { it.id == "local" }.forEach { category ->
                            val id = "category:${category.id}"
                            themeSection(
                                id = id,
                                title = {
                                    themeCategoryTitle(category.id)?.let { stringResource(it) }
                                        ?: category.name
                                },
                                icon = themeCategoryIcon(category.id),
                                themes = themesByCategory[category.id].orEmpty(),
                                themeStates = themeStates,
                                expanded = id in expandedSections,
                                onToggleSection = onToggleSection,
                                onThemeClick = onThemeClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val SECTION_PREVIEW_LIMIT = 3
private val SECTION_PLACEMENT_SPEC = tween<IntOffset>(durationMillis = 260)

private fun LazyListScope.themeSection(
    id: String,
    title: @Composable () -> String,
    icon: ImageVector,
    themes: List<Theme>,
    themeStates: Map<String, ThemeInstallState>,
    expanded: Boolean,
    onToggleSection: (String) -> Unit,
    onThemeClick: (Theme) -> Unit,
) {
    if (themes.isEmpty()) return

    val expandable = themes.size > SECTION_PREVIEW_LIMIT
    val visibleThemes = if (expanded) themes else themes.take(SECTION_PREVIEW_LIMIT)

    item(key = "$id:header", contentType = "section_header") {
        val action = when {
            !expandable -> null
            expanded -> stringResource(R.string.collapse_theme_section)
            else -> stringResource(R.string.show_more_themes, themes.size - SECTION_PREVIEW_LIMIT)
        }
        val headerClick = if (action != null) {
            Modifier.clickable(role = Role.Button, onClickLabel = action) { onToggleSection(id) }
        } else {
            Modifier
        }
        Surface(
            modifier = Modifier
                .animateItem(fadeInSpec = null, placementSpec = SECTION_PLACEMENT_SPEC, fadeOutSpec = null)
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 2.dp),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .then(headerClick)
                    .semantics { heading() }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = title(),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (action != null) {
                    val rotation by animateFloatAsState(
                        targetValue = if (expanded) 180f else 0f,
                        animationSpec = tween(durationMillis = 220),
                        label = "Section chevron rotation",
                    )
                    Box(
                        modifier = Modifier.size(36.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp).rotate(rotation),
                        )
                    }
                }
            }
        }
    }
    itemsIndexed(
        visibleThemes,
        key = { _, theme -> "$id:theme:${theme.id}" },
        contentType = { _, _ -> "theme_row" },
    ) { index, theme ->
        val shape = if (index == visibleThemes.lastIndex) {
            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
        } else {
            RoundedCornerShape(6.dp)
        }
        ThemeListItem(
            theme = theme,
            installState = themeStates[theme.id] ?: ThemeInstallState.NotInstalled,
            onClick = { onThemeClick(theme) },
            modifier = Modifier.animateItem(
                fadeInSpec = tween(durationMillis = 140, delayMillis = 120),
                placementSpec = SECTION_PLACEMENT_SPEC,
                fadeOutSpec = tween(durationMillis = 95),
            ).padding(bottom = 2.dp),
            shape = shape,
        )
    }
}

@Composable
private fun ThemeListItem(
    theme: Theme,
    installState: ThemeInstallState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp),
    shape: Shape = MaterialTheme.shapes.medium,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ThemeThumbnail(theme, installState)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = theme.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (theme.description.isNotBlank()) {
                    Text(
                        text = theme.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val stateLabel = when (installState) {
                    is ThemeInstallState.Installed -> R.string.active
                    is ThemeInstallState.InstalledInactive -> R.string.theme_status_installed
                    else -> null
                }
                if (stateLabel != null) {
                    Text(
                        text = stringResource(stateLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeThumbnail(theme: Theme, installState: ThemeInstallState) {
    val context = LocalContext.current
    val packageName = theme.overlays.firstOrNull()?.packageName.orEmpty()
    val previewId = remember(context, packageName) {
        getLocalPreviewResId(context, packageName)
    }
    val imageUrl = theme.previewImages.firstOrNull { it.isNotBlank() }
    val installed = installState is ThemeInstallState.Installed ||
        installState is ThemeInstallState.InstalledInactive

    Box(
        modifier = Modifier.size(54.dp).clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        val fallback: @Composable () -> Unit = {
            when {
                theme.category == "battery_style" ->
                    BatteryStylePreview(packageName, Modifier.fillMaxSize())
                theme.category == "back_gesture" ->
                    BackGesturePreview(Modifier.fillMaxSize())
                installed && packageName.isNotEmpty() ->
                    ThemePackagePreview(packageName, Modifier.fillMaxSize(), showSingleIcon = true)
                else -> Icon(
                    imageVector = themeCategoryIcon(theme.category),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        when {
            previewId != null -> Image(
                painter = painterResource(previewId),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
            )
            imageUrl != null -> AsyncNetworkImage(
                url = imageUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                errorContent = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { fallback() }
                },
            )
            else -> fallback()
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LoadingIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.loading_themes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.failed_to_load_themes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onRetry) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun EmptyState(isSearching: Boolean) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isSearching) Icons.Default.SearchOff else Icons.Default.Inbox,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(if (isSearching) R.string.no_themes_found else R.string.no_themes_available),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    if (isSearching) R.string.try_different_search
                    else R.string.check_back_later
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val sPreviewMapCache = mutableMapOf<String, String>()

private fun getLocalPreviewResId(context: android.content.Context, packageName: String): Int? {
    if (sPreviewMapCache.isEmpty()) {
        try {
            val entries = context.resources.getStringArray(R.array.overlay_preview_map)
            for (entry in entries) {
                val parts = entry.split("|", limit = 2)
                if (parts.size == 2) sPreviewMapCache[parts[0]] = parts[1]
            }
        } catch (_: Exception) {}
    }
    val prefix = sPreviewMapCache[packageName] ?: return null
    return (1..4).firstNotNullOfOrNull { index ->
        context.resources.getIdentifier("${prefix}_$index", "drawable", context.packageName)
            .takeIf { it != 0 }
    }
}
