package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.SakugaPost
import com.example.ui.SakugaViewModel
import com.example.ui.components.PostGridSkeleton
import com.example.ui.components.PaginationLoadingSpinner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: SakugaViewModel,
    onNavigateToSaved: () -> Unit,
    onPostClick: (SakugaPost) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Responsive breakpoints for different device sizes
        // Compact: phones (< 600dp), Medium: small tablets (600-899dp), Expanded: large tablets/desktops (>= 900dp)
        val isCompact = maxWidth < 600.dp
        val isMedium = maxWidth >= 600.dp && maxWidth < 900.dp
        val isExpanded = maxWidth >= 900.dp
        
        when {
            isExpanded -> TabletHomeScreen(viewModel, onNavigateToSaved, onPostClick, columns = GridCells.Fixed(4))
            isMedium -> TabletHomeScreen(viewModel, onNavigateToSaved, onPostClick, columns = GridCells.Fixed(3))
            else -> MobileHomeScreen(viewModel, onNavigateToSaved, onPostClick)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileHomeScreen(
    viewModel: SakugaViewModel,
    onNavigateToSaved: () -> Unit,
    onPostClick: (SakugaPost) -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val posts by viewModel.posts.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    
    var expandedFilters by remember { mutableStateOf(false) }

    val sortOptions = listOf(
        "Date" to "date",
        "Source" to "source",
        "Source Asc" to "source_asc",
        "Post ID" to "id",
        "ID Desc" to "id_desc",
        "Score" to "score",
        "Score Asc" to "score_asc",
        "Size MP" to "mpixels",
        "Size MP Asc" to "mpixels_asc",
        "Random" to "random"
    )

    val ratingOptions = listOf(
        "All Ratings" to "all",
        "Safe" to "safe",
        "Questionable" to "questionable",
        "Explicit" to "explicit"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Search Bar Area with improved touch targets
        val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
        var isSearchFocused by remember { mutableStateOf(false) }
        val recentSearches by viewModel.recentSearches.collectAsState()
        val suggestions by viewModel.autocompleteSuggestions.collectAsState()
        val popularTags by viewModel.popularTags.collectAsState()
        val selectedTags by viewModel.selectedTags.collectAsState()

        // Enhanced Search Bar with better visual hierarchy
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .testTag("search_bar_input"),
                        placeholder = { Text("Search tags, artists...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        leadingIcon = { 
                            Icon(
                                Icons.Default.Search, 
                                contentDescription = null, 
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            ) 
                        },
                        trailingIcon = { 
                            if (searchQuery.isNotEmpty() || selectedTags.isNotEmpty()) {
                                IconButton(
                                    onClick = { 
                                        viewModel.updateSearchQuery("")
                                        viewModel.clearSelectedTags()
                                        viewModel.search("") 
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("clear_search_button")
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } 
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { 
                            val q = searchQuery.trim()
                            if (q.isNotEmpty()) {
                                val words = q.split("\\s+".toRegex()).filter { it.isNotEmpty() }
                                val tags = words.filter { !it.contains(":") && !it.contains("*") }
                                val coalescedTags = com.example.data.TagClassifier.coalesceSearchWords(tags)
                                coalescedTags.forEach { tag ->
                                    viewModel.addSelectedTag(tag)
                                }
                                val filters = words.filter { it.contains(":") || it.contains("*") }
                                viewModel.updateSearchQuery(filters.joinToString(" "))
                            }
                            isSearchFocused = false
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        })
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Filter button with enhanced visual feedback
                    FilledIconButton(
                        onClick = { expandedFilters = !expandedFilters },
                        colors = FilledIconButtonDefaults.iconButtonColors(
                            containerColor = if (expandedFilters) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("toggle_filters_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Toggle Filters",
                            tint = if (expandedFilters) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                
                // Quick access saved button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onNavigateToSaved,
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            Icons.Default.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Saved Feed",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Interactive selected tag chips row
                if (selectedTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("selected_tags_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        selectedTags.forEach { tag ->
                            val displayName = remember(tag) {
                                tag.split('_').joinToString(" ") { word ->
                                    word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                                }
                            }
                            
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1E293B)) // dark gray-slate background
                                    .testTag("tag_chip_$tag"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Text part is clickable to edit
                                Box(
                                    modifier = Modifier
                                        .clickable {
                                            viewModel.editSelectedTag(tag)
                                            isSearchFocused = true
                                        }
                                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                                ) {
                                    Text(
                                        text = displayName,
                                        color = Color(0xFFF1F5F9), // light text
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .height(16.dp)
                                        .width(1.dp)
                                        .background(Color(0xFF334155))
                                )
                                
                                // Close button part is clickable to remove
                                IconButton(
                                    onClick = {
                                        viewModel.removeSelectedTag(tag)
                                    },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .padding(4.dp)
                                        .testTag("remove_tag_button_$tag")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove tag $tag",
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Clickable Shortcut Popular Tags Horizontal scroll bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    popularTags.forEach { tag ->
                        val isSelected = selectedTags.contains(tag.name.lowercase())
                        val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        
                        val displayName = remember(tag.name) {
                            tag.name.split('_')
                                .joinToString(" ") { word ->
                                    word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                                }
                        }
                        
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(bgColor)
                                .clickable { 
                                    if (isSelected) {
                                        viewModel.removeSelectedTag(tag.name)
                                    } else {
                                        viewModel.addSelectedTag(tag.name)
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = displayName,
                                color = textColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                              )
                        }
                    }
                }

                if (expandedFilters) {
                    val sortOrder by viewModel.sortOrder.collectAsState()
                    val ratingFilter by viewModel.ratingFilter.collectAsState()
                    val postsLimit by viewModel.postsLimit.collectAsState()
                    val isSoloKa by viewModel.isSoloKa.collectAsState()

                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    FilterDropdown(
                                        label = "Sort by",
                                        selectedValue = sortOrder,
                                        options = sortOptions,
                                        onValueChange = { viewModel.updateSortOrder(it) }
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    FilterDropdown(
                                        label = "Rating",
                                        selectedValue = ratingFilter,
                                        options = ratingOptions,
                                        onValueChange = { viewModel.updateRatingFilter(it) }
                                    )
                                }
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = postsLimit,
                                    onValueChange = { viewModel.updatePostsLimit(it) },
                                    label = { Text("Posts Limit", fontSize = 11.sp) },
                                    modifier = Modifier.weight(1.1f),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedContainerColor = Color.Transparent
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            viewModel.commitPostsLimitSearch()
                                            keyboardController?.hide()
                                        }
                                    ),
                                    trailingIcon = {
                                        IconButton(
                                            modifier = Modifier.size(36.dp),
                                            onClick = { 
                                                viewModel.commitPostsLimitSearch()
                                                keyboardController?.hide()
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowForward, 
                                                contentDescription = "Apply limit",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    textStyle = TextStyle(fontSize = 13.sp)
                                )
                                
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                        .clickable { viewModel.toggleSoloKa(!isSoloKa) }
                                        .padding(horizontal = 8.dp)
                                ) {
                                    Checkbox(
                                        checked = isSoloKa,
                                        onCheckedChange = { viewModel.toggleSoloKa(it) }
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        "Solo KA", 
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Text(
                                text = "Booru Cheat Sheet Shortcuts",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val helperChips = listOf(
                                    "Score >= 10" to "score:>=10",
                                    "Exclude Sibling Clips" to "parent:none",
                                    "Only HD (1080p)" to "width:>=1920",
                                    "Web Animation" to "web_animation",
                                    "Remove Sound" to "-sound",
                                    "Yutapon Cubes" to "yutapon_cubes"
                                )
                                helperChips.forEach { (label, searchSuffix) ->
                                    AssistChip(
                                        onClick = {
                                            val currentQuery = searchQuery.trim()
                                            val newQuery = if (currentQuery.contains(searchSuffix)) {
                                                currentQuery 
                                            } else if (currentQuery.isEmpty()) {
                                                searchSuffix
                                            } else {
                                                "$currentQuery $searchSuffix"
                                            }
                                            viewModel.updateSearchQuery(newQuery)
                                            viewModel.search(newQuery)
                                        },
                                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isLoading && posts.isEmpty()) {
                    PostGridSkeleton(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        itemCount = 6,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(posts) { post ->
                            PostItem(post = post, viewModel = viewModel, onClick = { onPostClick(post) })
                        }
                        if (posts.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                LaunchedEffect(posts.size) {
                                    viewModel.loadMore()
                                }
                                if (isLoading) {
                                    PaginationLoadingSpinner(text = "Loading more Sakuga clips...")
                                }
                            }
                        }
                    }
                }
            }

            if (isSearchFocused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                        .clickable { 
                            isSearchFocused = false 
                            focusManager.clearFocus()
                        }
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(max = 300.dp)
                        .align(Alignment.TopCenter),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (searchQuery.isEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                  Text(
                                    text = "Recent Searches",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (recentSearches.isNotEmpty()) {
                                    TextButton(onClick = { viewModel.clearSearchHistory() }) {
                                        Text(
                                            text = "Clear All",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            if (recentSearches.isEmpty()) {
                                Text(
                                    text = "No recent searches yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 4.dp)
                                ) {
                                    recentSearches.forEach { term ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.background)
                                                .clickable {
                                                    viewModel.search(term)
                                                    isSearchFocused = false
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = term,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            val typedWord = remember(searchQuery) {
                                searchQuery.trim().split("\\s+".toRegex())
                                    .filter { !it.contains(":") && !it.contains("*") }
                                    .lastOrNull() ?: ""
                            }
                            val correction = remember(typedWord) {
                                com.example.data.TagClassifier.getCorrectionForAlias(typedWord)
                            }

                            Text(
                                text = "Tag Predictions",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // 1. Alias correction row at the top (if present)
                                if (correction != null) {
                                    val (alias, target) = correction
                                    if (!selectedTags.contains(target)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.addSuggestionToQuery(target)
                                                    isSearchFocused = false
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                }
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                                .padding(vertical = 10.dp, horizontal = 12.dp)
                                                .testTag("correction_row_$alias"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.TrendingUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = alias,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "→",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = target,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                            }
                                        }
                                    }
                                }

                                if (suggestions.isEmpty() && correction == null) {
                                    Text(
                                        text = "No suggestions found.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                } else {
                                    suggestions.forEach { tag ->
                                        val cat = com.example.data.SakugaTagCategory.fromId(tag.type)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.addSuggestionToQuery(tag.name)
                                                    isSearchFocused = false
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                }
                                                .padding(vertical = 8.dp, horizontal = 12.dp)
                                                .testTag("suggestion_row_${tag.name}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f, fill = false)
                                            ) {
                                                Icon(
                                                    Icons.Default.Search,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                BoldMatchingText(
                                                    text = tag.name,
                                                    highlight = typedWord,
                                                    colorSelector = {
                                                        Color(if (isSystemInDarkTheme()) cat.darkColorHex else cat.lightColorHex)
                                                    }
                                                )
                                            }
                                            Surface(
                                                color = Color(cat.darkColorHex),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "${tag.count} • ${cat.displayName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.Black,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BoldMatchingText(
    text: String,
    highlight: String,
    colorSelector: @Composable () -> Color
) {
    val annotatedString = remember(text, highlight) {
        androidx.compose.ui.text.buildAnnotatedString {
            val h = highlight.lowercase().trim()
            if (h.isEmpty()) {
                append(text)
            } else {
                var startIndex = 0
                val textLower = text.lowercase()
                while (startIndex < text.length) {
                    val index = textLower.indexOf(h, startIndex)
                    if (index == -1) {
                        append(text.substring(startIndex))
                        break
                    } else {
                        if (index > startIndex) {
                            append(text.substring(startIndex, index))
                        }
                        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Black))
                        append(text.substring(index, index + h.length))
                        pop()
                        startIndex = index + h.length
                    }
                }
            }
        }
    }
    Text(
        text = annotatedString,
        style = MaterialTheme.typography.bodyLarge,
        color = colorSelector(),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun PostItem(post: SakugaPost, viewModel: SakugaViewModel, onClick: () -> Unit) {
    val isDark = isSystemInDarkTheme()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.2f)
            ) {
                AsyncImage(
                    model = post.previewUrl,
                    contentDescription = "Post preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Play Icon Overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = "Play",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                // Render beautiful categorised colorful tag chips
                val tagsList = remember(post.tags) {
                    post.tags.split(" ").filter { it.isNotEmpty() }.take(3)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (tagsList.isEmpty()) {
                        Text(
                            text = "UNKNOWN",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            maxLines = 1
                        )
                    } else {
                        tagsList.forEach { tag ->
                            val parsed = viewModel.getTagCategoryAndInfo(tag)
                            val category = parsed.first
                            val colorVal = if (isDark) category.darkColorHex else category.lightColorHex
                            val categoryColor = Color(colorVal)

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(categoryColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = tag.replace("_", " "),
                                    color = categoryColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Score: ${post.score}",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                val extSizeText = if (post.fileExt != null) "${post.fileExt.uppercase()} • ID: ${post.id}" else "ID: ${post.id}"
                Text(
                    text = extSizeText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun FilterDropdown(
    label: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onValueChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedCard(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            ),
            border = CardDefaults.outlinedCardBorder()
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val displayName = options.find { it.second == selectedValue }?.first ?: selectedValue
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            options.forEach { (displayName, codeValue) ->
                DropdownMenuItem(
                    text = { Text(displayName, fontSize = 14.sp) },
                    onClick = {
                        onValueChange(codeValue)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabletHomeScreen(
    viewModel: SakugaViewModel,
    onNavigateToSaved: () -> Unit,
    onPostClick: (SakugaPost) -> Unit,
    columns: GridCells = GridCells.Adaptive(minSize = 210.dp)
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val posts by viewModel.posts.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    
    val recentSearches by viewModel.recentSearches.collectAsState()
    val suggestions by viewModel.autocompleteSuggestions.collectAsState()
    val popularTags by viewModel.popularTags.collectAsState()
    val selectedTags by viewModel.selectedTags.collectAsState()

    val sortOrder by viewModel.sortOrder.collectAsState()
    val ratingFilter by viewModel.ratingFilter.collectAsState()
    val postsLimit by viewModel.postsLimit.collectAsState()
    val isSoloKa by viewModel.isSoloKa.collectAsState()

    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var isSearchFocused by remember { mutableStateOf(false) }

    val sortOptions = listOf(
        "Date" to "date",
        "Source" to "source",
        "Source Asc" to "source_asc",
        "Post ID" to "id",
        "ID Desc" to "id_desc",
        "Score" to "score",
        "Score Asc" to "score_asc",
        "Size MP" to "mpixels",
        "Size MP Asc" to "mpixels_asc",
        "Random" to "random"
    )

    val ratingOptions = listOf(
        "All Ratings" to "all",
        "Safe" to "safe",
        "Questionable" to "questionable",
        "Explicit" to "explicit"
    )

    Row(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Left Panel: Search & Filter sidebar with responsive width
        val sidebarWidth = if (columns.toString().contains("Fixed(4)")) 360.dp else 320.dp
        
        Surface(
            modifier = Modifier
                .width(sidebarWidth)
                .fillMaxHeight(),
            color = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
            tonalElevation = 2.dp,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Enhanced header with better visual hierarchy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sakuga Board",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    // Quick saved feed button in sidebar header
                    IconButton(
                        onClick = onNavigateToSaved,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Default.PlayCircle,
                            contentDescription = "Saved Feed",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                // Enhanced Search Box with better focus state
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isSearchFocused = it.isFocused }
                        .testTag("search_bar_input_tablet"),
                    placeholder = { Text("Search tags, artists...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingIcon = { 
                        Icon(
                            Icons.Default.Search, 
                            contentDescription = null, 
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        ) 
                    },
                    trailingIcon = { 
                        if (searchQuery.isNotEmpty() || selectedTags.isNotEmpty()) {
                            IconButton(
                                onClick = { 
                                    viewModel.updateSearchQuery("")
                                    viewModel.clearSelectedTags()
                                    viewModel.search("") 
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } 
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedBorderColor = Color.Transparent,
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { 
                        val q = searchQuery.trim()
                        if (q.isNotEmpty()) {
                            val words = q.split("\\s+".toRegex()).filter { it.isNotEmpty() }
                            val tags = words.filter { !it.contains(":") && !it.contains("*") }
                            val coalescedTags = com.example.data.TagClassifier.coalesceSearchWords(tags)
                            coalescedTags.forEach { tag ->
                                viewModel.addSelectedTag(tag)
                            }
                            val filters = words.filter { it.contains(":") || it.contains("*") }
                            viewModel.updateSearchQuery(filters.joinToString(" "))
                        }
                        isSearchFocused = false
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    })
                )

                // Suggestions inline under search textfield
                if (isSearchFocused || searchQuery.isNotEmpty()) {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (searchQuery.isEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recent Searches",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (recentSearches.isNotEmpty()) {
                                        TextButton(onClick = { viewModel.clearSearchHistory() }) {
                                            Text("Clear", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                if (recentSearches.isEmpty()) {
                                    Text("No recent searches.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    recentSearches.forEach { term ->
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.search(term)
                                                    isSearchFocused = false
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                }
                                                .padding(vertical = 6.dp)
                                        )
                                    }
                                }
                            } else {
                                val typedWord = searchQuery.trim().split("\\s+".toRegex())
                                    .filter { !it.contains(":") && !it.contains("*") }
                                    .lastOrNull() ?: ""
                                val correction = com.example.data.TagClassifier.getCorrectionForAlias(typedWord)

                                if (correction != null) {
                                    val (alias, target) = correction
                                    if (!selectedTags.contains(target)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.addSuggestionToQuery(target)
                                                    isSearchFocused = false
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                }
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                                .padding(vertical = 8.dp, horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.TrendingUp, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("$alias → $target", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }

                                if (suggestions.isEmpty() && correction == null) {
                                    Text("No suggestions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    suggestions.take(5).forEach { tag ->
                                        val cat = com.example.data.SakugaTagCategory.fromId(tag.type)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.addSuggestionToQuery(tag.name)
                                                    isSearchFocused = false
                                                    keyboardController?.hide()
                                                    focusManager.clearFocus()
                                                }
                                                .padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f, fill = false)
                                            ) {
                                                Icon(Icons.Default.Search, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                BoldMatchingText(text = tag.name, highlight = typedWord) {
                                                    Color(if (isSystemInDarkTheme()) cat.darkColorHex else cat.lightColorHex)
                                                }
                                            }
                                            Surface(
                                                color = Color(cat.darkColorHex),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "${tag.count}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.Black,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Customize Feed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Dropdowns: Sort and Rating
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterDropdown(
                        label = "Sort by",
                        selectedValue = sortOrder,
                        options = sortOptions,
                        onValueChange = { viewModel.updateSortOrder(it) }
                    )

                    FilterDropdown(
                        label = "Rating",
                        selectedValue = ratingFilter,
                        options = ratingOptions,
                        onValueChange = { viewModel.updateRatingFilter(it) }
                    )
                }

                // Limit field + Solo KA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = postsLimit,
                        onValueChange = { viewModel.updatePostsLimit(it) },
                        label = { Text("Limit", fontSize = 10.sp) },
                        modifier = Modifier.weight(1.1f),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                viewModel.commitPostsLimitSearch()
                                keyboardController?.hide()
                            }
                        ),
                        trailingIcon = {
                            IconButton(
                                modifier = Modifier.size(32.dp),
                                onClick = { 
                                    viewModel.commitPostsLimitSearch()
                                    keyboardController?.hide()
                                }
                            ) {
                                Icon(Icons.Default.ArrowForward, "Apply", modifier = Modifier.size(16.dp))
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        textStyle = TextStyle(fontSize = 12.sp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(0.9f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            .clickable { viewModel.toggleSoloKa(!isSoloKa) }
                            .padding(horizontal = 4.dp)
                    ) {
                        Checkbox(
                            checked = isSoloKa,
                            onCheckedChange = { viewModel.toggleSoloKa(it) }
                        )
                        Text("Solo KA", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }

                // Booru Operators Shortcuts
                Text(
                    text = "Cheat Sheet Filters",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val helperChips = listOf(
                    "Score >= 10" to "score:>=10",
                    "Exclude Siblings" to "parent:none",
                    "Only HD" to "width:>=1920",
                    "Web Animation" to "web_animation",
                    "Remove Sound" to "-sound",
                    "Yutapon Cubes" to "yutapon_cubes"
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    helperChips.forEach { (label, searchSuffix) ->
                        AssistChip(
                            onClick = {
                                val currentQuery = searchQuery.trim()
                                val newQuery = if (currentQuery.contains(searchSuffix)) {
                                    currentQuery 
                                } else if (currentQuery.isEmpty()) {
                                    searchSuffix
                                } else {
                                    "$currentQuery $searchSuffix"
                                }
                                viewModel.updateSearchQuery(newQuery)
                                viewModel.search(newQuery)
                            },
                            label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }
        }

        // Divider line between sidebar and content
        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        // Right Content Panel
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // Title Bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sakuga Commentary Feed",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Button(
                    onClick = onNavigateToSaved,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Text("Saved Feed", fontWeight = FontWeight.Bold)
                }
            }

            // A: Selected tag chips
            if (selectedTags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    selectedTags.forEach { tag ->
                        val displayName = remember(tag) {
                            tag.split('_').joinToString(" ") { word ->
                                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B)),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clickable {
                                        viewModel.editSelectedTag(tag)
                                        isSearchFocused = true
                                    }
                                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            ) {
                                Text(displayName, color = Color(0xFFF1F5F9), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            IconButton(
                                onClick = { viewModel.removeSelectedTag(tag) },
                                modifier = Modifier.size(24.dp).padding(4.dp)
                            ) {
                                Icon(Icons.Default.Close, "Remove", tint = Color(0xFF94A3B8), modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }

            // B: Popular shortcut tags scrollbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                popularTags.forEach { tag ->
                    val isSelected = selectedTags.contains(tag.name.lowercase())
                    val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    
                    val displayName = remember(tag.name) {
                        tag.name.split('_').joinToString(" ") { word ->
                            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        }
                    }
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .clickable { 
                                if (isSelected) viewModel.removeSelectedTag(tag.name) else viewModel.addSelectedTag(tag.name)
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(displayName, color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // C: Grid content with responsive columns
            if (isLoading && posts.isEmpty()) {
                PostGridSkeleton(
                    columns = columns,
                    itemCount = 8,
                    contentPadding = PaddingValues(bottom = 16.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = columns,
                    contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(posts) { post ->
                        PostItem(post = post, viewModel = viewModel, onClick = { onPostClick(post) })
                    }
                    if (posts.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LaunchedEffect(posts.size) {
                                viewModel.loadMore()
                            }
                            if (isLoading) {
                                PaginationLoadingSpinner(text = "Loading more Sakuga clips...")
                            }
                        }
                    }
                }
            }
        }
    }
}
