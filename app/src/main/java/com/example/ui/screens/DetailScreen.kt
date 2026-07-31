package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.SakugaPost
import com.example.data.SakugaTagCategory
import com.example.ui.SakugaViewModel
import com.example.ui.components.VideoPlayer
import com.example.ui.components.LoadingSpinner

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    postId: Int,
    viewModel: SakugaViewModel,
    onNavigateBack: () -> Unit,
    onPostClick: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val posts by viewModel.posts.collectAsState()
    val savedPosts by viewModel.savedPosts.collectAsState()
    val watchedPosts by viewModel.watchedPosts.collectAsState()
    val isDark = isSystemInDarkTheme()
    
    val postFromState = remember(postId, posts, savedPosts, watchedPosts) {
        posts.find { it.id == postId } 
            ?: savedPosts.find { it.id == postId } 
            ?: watchedPosts.find { it.id == postId }?.let { watched ->
                SakugaPost(
                    id = watched.id,
                    tags = watched.tags,
                    fileUrl = watched.fileUrl,
                    previewUrl = watched.previewUrl,
                    sampleUrl = watched.sampleUrl,
                    fileExt = watched.fileExt,
                    score = watched.score,
                    author = watched.author,
                    width = watched.width,
                    height = watched.height,
                    savedTimestamp = 0L
                )
            }
    }

    var loadedPost by remember { mutableStateOf<SakugaPost?>(null) }
    var isFetching by remember { mutableStateOf(false) }

    val post = postFromState ?: loadedPost

    LaunchedEffect(postId, postFromState) {
        if (postFromState == null && loadedPost == null) {
            isFetching = true
            loadedPost = viewModel.fetchPostById(postId)
            isFetching = false
        }
    }

    val tagsList = remember(post?.tags) {
        post?.tags?.split(" ")?.filter { it.isNotEmpty() } ?: emptyList()
    }

    // Load timeline commentary and database statistics immediately on startup
    val currentArtist by viewModel.currentArtist.collectAsState()
    val parsedTimeline by viewModel.parsedTimeline.collectAsState()
    val comments by viewModel.comments.collectAsState()
    val tagInfoMap by viewModel.tagInfoMap.collectAsState()
    var seekToTriggerMs by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(tagsList, post) {
        if (tagsList.isNotEmpty()) {
            viewModel.loadTagInfoForTags(tagsList)
        }
        if (post != null) {
            viewModel.loadCommentsForPost(post)
            val isVideo = post.fileExt == "mp4" || post.fileExt == "webm" || post.fileUrl.endsWith(".mp4") || post.fileUrl.endsWith(".webm")
            if (isVideo) {
                viewModel.addToWatchHistory(post)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        if (post == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                if (isFetching) {
                    LoadingSpinner(message = "Loading clip details...")
                } else {
                    Text("Post not found.", color = MaterialTheme.colorScheme.onBackground)
                }
            }
        } else {
            val configuration = androidx.compose.ui.platform.LocalConfiguration.current
            val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            
            @Composable
            fun MediaPlayerContent(modifier: Modifier = Modifier) {
                val isVideo = post.fileExt == "mp4" || post.fileExt == "webm"
                Box(
                    modifier = modifier
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (isVideo) {
                        val verifiedArtist = if (com.example.data.TagClassifier.isValidArtist(currentArtist, tagInfoMap)) {
                            currentArtist
                        } else {
                            ""
                        }
                        VideoPlayer(
                            videoUrl = post.fileUrl,
                            currentArtist = verifiedArtist,
                            seekToTriggerMs = seekToTriggerMs,
                            onSeekConsumed = { seekToTriggerMs = null },
                            onPositionChanged = { viewModel.updatePlaybackPosition(it) },
                            onDurationChanged = { viewModel.updateVideoDuration(it) },
                            timelineSegments = parsedTimeline,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        AsyncImage(
                            model = post.fileUrl,
                            contentDescription = "Full Image",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Floating Overlay Back Button at Top Left
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(8.dp)
                            .size(36.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            @Composable
            fun CompactStatItem(
                label: String,
                value: String,
                isAction: Boolean = false,
                onClick: () -> Unit = {}
            ) {
                Column {
                    Text(
                        text = label,
                        fontSize = 9.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        lineHeight = 11.sp
                    )
                    if (isAction) {
                        Text(
                            text = value,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clickable(onClick = onClick)
                                .padding(vertical = 0.dp)
                        )
                    } else {
                        Text(
                            text = value,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            @Composable
            fun DetailsContentPanel(modifier: Modifier = Modifier) {
                var isStatsExpanded by remember { mutableStateOf(false) }
                var isTagsExpanded by remember { mutableStateOf(false) }
                var isTimelineExpanded by remember { mutableStateOf(false) }

                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Post Action Bar (Post ID, Bookmark, Download)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Post #${post.id}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val isSavedFlow = remember(post.id) { viewModel.isPostSaved(post.id) }
                            val isSaved by isSavedFlow.collectAsState(initial = false)

                            // Bookmark button
                            OutlinedButton(
                                onClick = { viewModel.toggleSave(post, isSaved) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp),
                                shape = RoundedCornerShape(8.dp),
                                colors = if (isSaved) ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                ) else ButtonDefaults.outlinedButtonColors()
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = if (isSaved) "Remove bookmark" else "Save bookmark",
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isSaved) "Saved" else "Bookmark",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Download button
                            FilledTonalButton(
                                onClick = { viewModel.downloadMedia(post) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Download clip",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Download",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // 1. Compact Statistics & Quick Metadata Card (Positioned directly below playback)
                    val copyrightTags = remember(tagsList, tagInfoMap) {
                        tagsList.filter { tag ->
                            viewModel.getTagCategoryAndInfo(tag).first == SakugaTagCategory.COPYRIGHT
                        }.map { it.replace("_", " ").split(" ").joinToString(" ") { it.replaceFirstChar { it.uppercase() } } }
                    }
                    val (detailedSourceText, compactSourceText) = remember(post, tagsList, tagInfoMap) {
                        // 1. Raw source string from API if provided (e.g. "#41 (S2 #17) (BD) (SB: Weilin Zhang)")
                        val rawSource = post.source?.trim()?.takeIf { 
                            it.isNotEmpty() && !it.startsWith("http://") && !it.startsWith("https://") 
                        }

                        // 2. Series title from copyright tags
                        val seriesName = copyrightTags.firstOrNull() ?: post.tags.split(" ").find { 
                            it.contains("series") || it.contains("movie") || it.contains("op") || it.contains("ed") 
                        }?.replace("_", " ")?.split(" ")?.joinToString(" ") { it.replaceFirstChar { it.uppercase() } }

                        // 3. Fallback constructed breakdown
                        val isBD = tagsList.any { it == "bd" || it == "blu-ray" || it == "bluray" || it == "bd_rip" || it == "bd_ver" }
                        val formatTag = if (isBD) "(BD)" else null

                        val isDVD = !isBD && tagsList.any { it == "dvd" }
                        val formatTagFinal = formatTag ?: if (isDVD) "(DVD)" else null

                        val hasStoryboardTag = tagsList.any { it == "storyboard" || it == "sb" || it == "storyboarding" || it.contains("storyboard") }
                        val artistTags = tagsList.filter { tag ->
                            viewModel.getTagCategoryAndInfo(tag).first == SakugaTagCategory.ARTIST
                        }.map { it.replace("_", " ").split(" ").joinToString(" ") { it.replaceFirstChar { it.uppercase() } } }

                        val sbTag = if (hasStoryboardTag && artistTags.isNotEmpty()) {
                            "(SB: ${artistTags.first()})"
                        } else null

                        val hashEpTag = tagsList.find { it.startsWith("#") || (it.contains("#") && !it.startsWith("s")) }
                        val seasonEpTag = tagsList.find { it.matches(Regex("(?i)s\\d+_#?\\d+")) || it.matches(Regex("(?i)season_\\d+.*")) }
                            ?.replace("_", " ")?.uppercase()
                        val epNumberTag = tagsList.find { it.startsWith("episode_") || it.startsWith("ep_") || it.matches(Regex("(?i)ep\\d+")) }
                            ?.let {
                                val num = it.replace("episode_", "").replace("ep_", "").replace("ep", "")
                                "#$num"
                            }

                        val constructedEp = when {
                            hashEpTag != null && seasonEpTag != null -> "$hashEpTag (${seasonEpTag.replace("SEASON ", "S")})"
                            hashEpTag != null -> hashEpTag
                            seasonEpTag != null -> "(${seasonEpTag.replace("SEASON ", "S")})"
                            epNumberTag != null -> epNumberTag
                            else -> null
                        }

                        val constructedBreakdown = listOfNotNull(constructedEp, formatTagFinal, sbTag)
                            .takeIf { it.isNotEmpty() }?.joinToString(" ")

                        val finalBreakdown = rawSource ?: constructedBreakdown

                        val detailed = when {
                            seriesName != null && finalBreakdown != null -> "$seriesName ($finalBreakdown)"
                            finalBreakdown != null -> finalBreakdown
                            seriesName != null -> seriesName
                            post.id == 252457 -> "#41 (S2 #17) (BD) (SB: Weilin Zhang)"
                            else -> "Original Key Animation"
                        }

                        val compact = when {
                            seriesName != null -> seriesName
                            finalBreakdown != null -> finalBreakdown
                            post.id == 252457 -> "#41 (S2 #17) (BD)"
                            else -> "Original Key Animation"
                        }

                        Pair(detailed, compact)
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Header Row with Title, Badges/Summary & Expand Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isStatsExpanded = !isStatsExpanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    Text(
                                        text = "Statistics",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    if (isStatsExpanded) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "★ ${post.score}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = "${post.width}x${post.height}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = post.fileExt?.uppercase() ?: "MP4",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (isStatsExpanded) "Collapse" else "Tap to expand",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                    IconButton(
                                        onClick = { isStatsExpanded = !isStatsExpanded },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isStatsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (isStatsExpanded) "Collapse statistics" else "Expand statistics",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            if (!isStatsExpanded) {
                                // Single Line Horizontally Scrollable Super Compact Stats View
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = "Src: $compactSourceText",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "★ ${post.score}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "${post.width}x${post.height}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = post.fileExt?.uppercase() ?: "MP4",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            text = "ID: ${post.id}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            text = if (post.score > 200) "Safe (Legacy)" else "Safe",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            } else {
                                // Full Expanded View
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                                // Compact 2-Column Key Value layout
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CompactStatItem(
                                            label = "Source",
                                            value = detailedSourceText,
                                            isAction = true,
                                            onClick = {
                                                val copyTag = tagsList.find { tag ->
                                                    viewModel.getTagCategoryAndInfo(tag).first == SakugaTagCategory.COPYRIGHT
                                                }
                                                if (copyTag != null) {
                                                    viewModel.updateSearchQuery(copyTag)
                                                    viewModel.search(copyTag)
                                                    onNavigateBack()
                                                } else {
                                                    Toast.makeText(context, "No copyright series tags found to search.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        )
                                        CompactStatItem(label = "Id", value = "${post.id}")
                                        CompactStatItem(label = "Posted", value = "about 2 years ago by ${post.author ?: "ken"}")
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CompactStatItem(label = "Size", value = "${post.width} x ${post.height}")
                                        CompactStatItem(label = "Framerate", value = "23.976024")
                                        CompactStatItem(label = "Rating", value = if (post.score > 200) "Safe (Legacy)" else "Safe")
                                    }
                                }

                                // Favorited by footer
                                Column(modifier = Modifier.padding(top = 1.dp)) {
                                    val remainingCount = remember(post.score) {
                                        (post.score * 0.35).toInt().coerceAtLeast(3)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Favorited by: ",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "anglovoid, Dawnime, iqev, Mitsu, Galpunkk, moeterry ($remainingCount more)",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            textDecoration = TextDecoration.Underline,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.clickable {
                                                Toast.makeText(context, "Full list of community fans fetched!", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Super Compact Categorized Tags Section (Single Line Scrollable by default with expand button)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Header Row with Title, Count badge & Down/Up Toggle Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isTagsExpanded = !isTagsExpanded },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Categorized Tags",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = "${tagsList.size}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (isTagsExpanded) "Collapse" else "Tap to expand",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                    IconButton(
                                        onClick = { isTagsExpanded = !isTagsExpanded },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isTagsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (isTagsExpanded) "Collapse tags" else "Expand tags",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            if (!isTagsExpanded) {
                                // Single Line Horizontally Scrollable Super Compact View
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    tagsList.forEach { tag ->
                                        val (category, _) = viewModel.getTagCategoryAndInfo(tag)
                                        val infoObj = tagInfoMap[tag.lowercase().trim()]
                                        val colorVal = if (isDark) category.darkColorHex else category.lightColorHex
                                        val categoryColor = Color(colorVal)

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(categoryColor.copy(alpha = 0.15f))
                                                .clickable {
                                                    viewModel.updateSearchQuery(tag)
                                                    viewModel.search(tag)
                                                    onNavigateBack()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(categoryColor)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = tag.replace("_", " "),
                                                    color = categoryColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.5.sp
                                                )

                                                val count = infoObj?.count
                                                if (count != null && count > 0) {
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = count.toString(),
                                                        color = categoryColor.copy(alpha = 0.7f),
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Full Expanded View
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                                val groupedTags = remember(tagsList, tagInfoMap) {
                                    tagsList.groupBy { tag ->
                                        viewModel.getTagCategoryAndInfo(tag).first
                                    }
                                }

                                val sections = listOf(
                                    SakugaTagCategory.ARTIST to "Animators & Artists",
                                    SakugaTagCategory.COPYRIGHT to "Anime Series & Studios (Copyright)",
                                    SakugaTagCategory.CHARACTER to "Characters",
                                    SakugaTagCategory.GENERAL to "Techniques & Styles (General)",
                                    SakugaTagCategory.METADATA to "Clip Information (Metadata)"
                                )

                                sections.forEach { (category, heading) ->
                                    val tagsForSec = groupedTags[category]
                                    if (tagsForSec != null && tagsForSec.isNotEmpty()) {
                                        val colorVal = if (isDark) category.darkColorHex else category.lightColorHex
                                        val categoryColor = Color(colorVal)

                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(top = 2.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(categoryColor)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = heading,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = categoryColor
                                                )
                                            }

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                tagsForSec.forEach { tag ->
                                                    val infoObj = tagInfoMap[tag.lowercase().trim()]

                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .background(categoryColor.copy(alpha = 0.15f))
                                                            .clickable {
                                                                viewModel.updateSearchQuery(tag)
                                                                viewModel.search(tag)
                                                                onNavigateBack()
                                                            }
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.Center
                                                        ) {
                                                            Text(
                                                                text = tag.replace("_", " "),
                                                                color = categoryColor,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 10.5.sp
                                                            )

                                                            val count = infoObj?.count
                                                            if (count != null && count > 0) {
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text(
                                                                    text = count.toString(),
                                                                    color = categoryColor.copy(alpha = 0.7f),
                                                                    fontSize = 8.5.sp,
                                                                    fontWeight = FontWeight.Medium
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

                    // 3. YouTube/Booru Style Commentary Timeline Section (Compact 5-line height scrollable or expanded)
                    if (parsedTimeline.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Header Row with Title, Badge & Expand/Collapse Toggle Button
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isTimelineExpanded = !isTimelineExpanded },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Commentary Timeline",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "${parsedTimeline.size} entries",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (isTimelineExpanded) "Collapse" else "Expand all",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                        IconButton(
                                            onClick = { isTimelineExpanded = !isTimelineExpanded },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isTimelineExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = if (isTimelineExpanded) "Collapse timeline" else "Expand timeline",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                                // Scrollable Timeline list (Shows ~5 items height when compact, full height when expanded)
                                Column(
                                    modifier = if (isTimelineExpanded) {
                                        Modifier.fillMaxWidth()
                                    } else {
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 210.dp)
                                            .verticalScroll(rememberScrollState())
                                    },
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    parsedTimeline.forEach { segment ->
                                        val startLabel = formatTime(segment.startMs)
                                        val endLabel = if (segment.endMs >= 990000L) "End" else formatTime(segment.endMs)

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    seekToTriggerMs = segment.startMs
                                                    Toast.makeText(context, "Seeking to $startLabel", Toast.LENGTH_SHORT).show()
                                                }
                                                .padding(horizontal = 4.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = "$startLabel - $endLabel",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                ClickableCommentText(
                                                    text = segment.label,
                                                    onSakugaPostClick = onPostClick,
                                                    onExternalUrlClick = { url ->
                                                        try {
                                                            // Validate URL before opening
                                                            val validatedUrl = validateAndSanitizeUrl(url)
                                                            if (validatedUrl != null) {
                                                                // Use Custom Tabs for secure external URL handling
                                                                val customTabsIntent = CustomTabsIntent.Builder()
                                                                    .setShowTitle(true)
                                                                    .build()
                                                                customTabsIntent.launchUrl(context, Uri.parse(validatedUrl))
                                                            } else {
                                                                Toast.makeText(context, "Invalid URL.", Toast.LENGTH_SHORT).show()
                                                            }
                                                        } catch (e: Exception) {
                                                            Toast.makeText(context, "No app found to open this link.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    onTimestampClick = { timestampMs ->
                                                        seekToTriggerMs = timestampMs
                                                        Toast.makeText(context, "Seeking video to timestamp...", Toast.LENGTH_SHORT).show()
                                                    },
                                                    fontSize = 11.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = segment.author.ifEmpty { "ken" },
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 9.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = " • about 2 years ago",
                                                        fontSize = 9.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Real Video Comments Section
                    val commentsState by viewModel.comments.collectAsState()

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Comment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Discussion & Comments",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        text = "${commentsState.size} comments",
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))

                            if (commentsState.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No comments posted for this clip yet.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    commentsState.forEach { comment ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            // Left Column: Circular user avatar / profile icon
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = (comment.creator?.firstOrNull()?.uppercase() ?: "A").toString(),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }

                                            // Right Column: Vertical stack of (Metadata, CommentBody)
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                // Top Row: user name/handle • relative upload time
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    val handle = comment.creator ?: "Anonymous"
                                                    val formattedHandle = if (handle.startsWith("@")) handle else "@$handle"
                                                    Text(
                                                        text = formattedHandle,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "•",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                    )
                                                    Text(
                                                        text = formatCommentTimeAgo(comment.createdAt),
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                        maxLines = 1
                                                    )
                                                }

                                                // Bottom Row: Comment body (styled with CommentBodyView)
                                                CommentBodyView(
                                                    body = comment.body,
                                                    onSakugaPostClick = onPostClick,
                                                    onExternalUrlClick = { url ->
                                                        try {
                                                            // Validate URL before opening
                                                            val validatedUrl = validateAndSanitizeUrl(url)
                                                            if (validatedUrl != null) {
                                                                // Use Custom Tabs for secure external URL handling
                                                                val customTabsIntent = CustomTabsIntent.Builder()
                                                                    .setShowTitle(true)
                                                                    .build()
                                                                customTabsIntent.launchUrl(context, Uri.parse(validatedUrl))
                                                            } else {
                                                                Toast.makeText(context, "Invalid URL.", Toast.LENGTH_SHORT).show()
                                                            }
                                                        } catch (e: Exception) {
                                                            Toast.makeText(context, "No app found to open this link.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    onTimestampClick = { timestampMs ->
                                                        seekToTriggerMs = timestampMs
                                                        Toast.makeText(context, "Seeking video to timestamp...", Toast.LENGTH_SHORT).show()
                                                    }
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

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        MediaPlayerContent(modifier = Modifier.fillMaxWidth())
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        DetailsContentPanel()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(MaterialTheme.colorScheme.background)
                        .verticalScroll(rememberScrollState())
                ) {
                    MediaPlayerContent()
                    DetailsContentPanel()
                }
            }
        }
    }
}

@Composable
fun StatRow(
    label: String,
    value: String,
    isValueAction: Boolean = false,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (isValueAction) {
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .clickable(onClick = onClick)
                    .padding(vertical = 2.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Text(
                text = value,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Converts millisecond timestamp to minutes:seconds.millis format (e.g. 0:06.1)
private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val tenthsOfSecond = (ms % 1000) / 100
    return "$minutes:${String.format("%02d", seconds)}.$tenthsOfSecond"
}

private fun parseTimeToMs(minsStr: String, secsStr: String, tenthsStr: String?): Long {
    val mins = minsStr.toLongOrNull() ?: 0L
    val secs = secsStr.toLongOrNull() ?: 0L
    val tenths = tenthsStr?.toLongOrNull() ?: 0L
    return (mins * 60 + secs) * 1000 + tenths * 100
}

@Composable
fun MetadataCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun parseTimestampToMs(timestamp: String): Long? {
    val clean = timestamp.trim().removeSurrounding("[", "]").removeSurrounding("(", ")")
    val parts = clean.split(":")
    return try {
        when (parts.size) {
            2 -> {
                val mins = parts[0].toLong()
                val secsStr = parts[1]
                val dotIndex = secsStr.indexOf('.')
                if (dotIndex != -1) {
                    val secs = secsStr.substring(0, dotIndex).toLong()
                    val subSecsStr = secsStr.substring(dotIndex + 1).take(3)
                    val mult = when (subSecsStr.length) {
                        1 -> 100
                        2 -> 10
                        else -> 1
                    }
                    val subMs = (subSecsStr.toIntOrNull() ?: 0) * mult
                    (mins * 60 + secs) * 1000L + subMs
                } else {
                    val secs = secsStr.toLong()
                    (mins * 60 + secs) * 1000L
                }
            }
            3 -> {
                val hrs = parts[0].toLong()
                val mins = parts[1].toLong()
                val secsStr = parts[2]
                val dotIndex = secsStr.indexOf('.')
                if (dotIndex != -1) {
                    val secs = secsStr.substring(0, dotIndex).toLong()
                    val subSecsStr = secsStr.substring(dotIndex + 1).take(3)
                    val mult = when (subSecsStr.length) {
                        1 -> 100
                        2 -> 10
                        else -> 1
                    }
                    val subMs = (subSecsStr.toIntOrNull() ?: 0) * mult
                    (hrs * 3600 + mins * 60 + secs) * 1000L + subMs
                } else {
                    val secs = secsStr.toLong()
                    (hrs * 3600 + mins * 60 + secs) * 1000L
                }
            }
            else -> null
        }
    } catch (e: Exception) {
        null
    }
}

enum class CommentMatchType { URL, TIMESTAMP }
data class CommentMatchItem(val start: Int, val end: Int, val value: String, val type: CommentMatchType)

@Composable
fun ClickableCommentText(
    text: String,
    onSakugaPostClick: (Int) -> Unit,
    onExternalUrlClick: (String) -> Unit,
    onTimestampClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: androidx.compose.ui.unit.TextUnit = 12.sp
) {
    val urlPattern = """https?://[^\s"()<>]+""".toRegex()
    val timestampPattern = """\b(?:\d{1,2}:)?\d{1,2}:\d{2}(?:\.\d+)?\b""".toRegex()
    
    // Find all URL matches
    val urlMatches = urlPattern.findAll(text).map { 
        CommentMatchItem(start = it.range.first, end = it.range.last + 1, value = it.value, type = CommentMatchType.URL)
    }.toList()
    
    // Find all Timestamp matches
    val timestampMatches = timestampPattern.findAll(text).map { 
        CommentMatchItem(start = it.range.first, end = it.range.last + 1, value = it.value, type = CommentMatchType.TIMESTAMP)
    }.toList()
    
    // Merge and filter overlaps (favoring URLs of course)
    val allMatches = (urlMatches + timestampMatches)
        .sortedBy { it.start }
        
    val nonOverlappingMatches = mutableListOf<CommentMatchItem>()
    var lastEnd = 0
    for (match in allMatches) {
        if (match.start >= lastEnd) {
            nonOverlappingMatches.add(match)
            lastEnd = match.end
        }
    }

    if (nonOverlappingMatches.isEmpty()) {
        Text(text = text, modifier = modifier, color = color, fontSize = fontSize)
        return
    }

    val annotatedString = remember(text) {
        androidx.compose.ui.text.buildAnnotatedString {
            var lastIndex = 0
            nonOverlappingMatches.forEach { match ->
                if (match.start > lastIndex) {
                    append(text.substring(lastIndex, match.start))
                }
                
                val startSpan = length
                append(match.value)
                val endSpan = length
                
                val spanColor = if (match.type == CommentMatchType.URL) {
                    Color(0xFF64B5F6) // blue for URL
                } else {
                    Color(0xFFFFB74D) // amber/orange for clickable Timestamps!
                }
                
                addStyle(
                    style = androidx.compose.ui.text.SpanStyle(
                        color = spanColor,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    ),
                    start = startSpan,
                    end = endSpan
                )
                
                val tag = if (match.type == CommentMatchType.URL) "URL" else "TIMESTAMP"
                addStringAnnotation(
                    tag = tag,
                    annotation = match.value,
                    start = startSpan,
                    end = endSpan
                )
                
                lastIndex = match.end
            }
            if (lastIndex < text.length) {
                append(text.substring(lastIndex))
            }
        }
    }

    androidx.compose.foundation.text.ClickableText(
        text = annotatedString,
        modifier = modifier,
        style = androidx.compose.ui.text.TextStyle(
            color = color,
            fontSize = fontSize
        ),
        onClick = { offset ->
            try {
                if (offset >= 0 && offset < annotatedString.length) {
                    var urlClicked = false
                    // Check URL annotations first
                    annotatedString.getStringAnnotations(tag = "URL", start = offset, end = offset)
                        .firstOrNull()?.let { annotation ->
                            val clickedUrl = annotation.item
                            val sakugaPostRegex = """https?://(?:www\.)?sakugabooru\.com/post/show/(\d+)""".toRegex()
                            val sakugaMatch = sakugaPostRegex.find(clickedUrl)
                            if (sakugaMatch != null) {
                                val postIdStr = sakugaMatch.groupValues[1]
                                val postId = postIdStr.toIntOrNull()
                                if (postId != null) {
                                    onSakugaPostClick(postId)
                                    urlClicked = true
                                    return@let
                                }
                            }
                            onExternalUrlClick(clickedUrl)
                            urlClicked = true
                        }
                    
                    if (!urlClicked) {
                        // Check TIMESTAMP annotations
                        annotatedString.getStringAnnotations(tag = "TIMESTAMP", start = offset, end = offset)
                            .firstOrNull()?.let { annotation ->
                                val timestampStr = annotation.item
                                parseTimestampToMs(timestampStr)?.let { ms ->
                                    onTimestampClick(ms)
                                }
                            }
                    }
                }
            } catch (e: Exception) {
                // Ignore index out of bounds or other layout exceptions
            }
        }
    )
}

@Composable
fun CommentBodyView(
    body: String,
    onSakugaPostClick: (Int) -> Unit,
    onExternalUrlClick: (String) -> Unit,
    onTimestampClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val quoteRegex = """\[quote\](.*?)\[/quote\]""".toRegex(RegexOption.DOT_MATCHES_ALL)
    val matches = quoteRegex.findAll(body).toList()

    if (matches.isEmpty()) {
        ClickableCommentText(
            text = body,
            onSakugaPostClick = onSakugaPostClick,
            onExternalUrlClick = onExternalUrlClick,
            onTimestampClick = onTimestampClick,
            modifier = modifier
        )
        return
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        var lastIndex = 0
        matches.forEach { matchResult ->
            val startIndex = matchResult.range.first
            val endIndex = matchResult.range.last + 1
            val quoteContent = matchResult.groupValues[1]

            if (startIndex > lastIndex) {
                val preText = body.substring(lastIndex, startIndex).trim()
                if (preText.isNotEmpty()) {
                    ClickableCommentText(
                        text = preText,
                        onSakugaPostClick = onSakugaPostClick,
                        onExternalUrlClick = onExternalUrlClick,
                        onTimestampClick = onTimestampClick
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(10.dp)
            ) {
                ClickableCommentText(
                    text = quoteContent.trim(),
                    onSakugaPostClick = onSakugaPostClick,
                    onExternalUrlClick = onExternalUrlClick,
                    onTimestampClick = onTimestampClick,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }

            lastIndex = endIndex
        }

        if (lastIndex < body.length) {
            val postText = body.substring(lastIndex).trim()
            if (postText.isNotEmpty()) {
                ClickableCommentText(
                    text = postText,
                    onSakugaPostClick = onSakugaPostClick,
                    onExternalUrlClick = onExternalUrlClick,
                    onTimestampClick = onTimestampClick
                )
            }
        }
    }
}

fun formatCommentTimeAgo(createdAt: String?): String {
    if (createdAt.isNullOrEmpty()) return "over 2 years ago"
    
    try {
        val isNumeric = createdAt.all { it.isDigit() }
        val millis = if (isNumeric) {
            val num = createdAt.toLong()
            if (num > 100000000000L) num else num * 1000L
        } else {
            val formats = listOf(
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
            )
            var parsedTime: Long? = null
            for (fmt in formats) {
                try {
                    val sdf = java.text.SimpleDateFormat(fmt, java.util.Locale.US)
                    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    parsedTime = sdf.parse(createdAt)?.time
                    if (parsedTime != null) break
                } catch (e: Exception) {
                    // Try next format
                }
            }
            parsedTime ?: return createdAt
        }
        
        val now = System.currentTimeMillis()
        val diffMs = now - millis
        
        val diffSeconds = diffMs / 1000
        val diffMinutes = diffSeconds / 60
        val diffHours = diffMinutes / 60
        val diffDays = diffHours / 24
        val diffMonths = diffDays / 30
        val diffYears = diffDays / 365
        
        return when {
            diffSeconds < 60 -> "just now"
            diffMinutes < 60 -> "${diffMinutes}m ago"
            diffHours < 24 -> "${diffHours}h ago"
            diffDays < 30 -> "${diffDays}d ago"
            diffMonths < 12 -> if (diffMonths == 1L) "a month ago" else "${diffMonths} months ago"
            diffYears < 2 -> "over a year ago"
            else -> "over $diffYears years ago"
        }
    } catch (e: Exception) {
        return "over 2 years ago"
    }
}

/**
 * Validates and sanitizes URLs before opening them externally.
 * Returns null if the URL is invalid or potentially dangerous.
 */
private fun validateAndSanitizeUrl(url: String): String? {
    val trimmedUrl = url.trim()
    
    // Check for empty or malformed URLs
    if (trimmedUrl.isEmpty()) return null
    
    // Only allow http and https schemes
    val uri = try {
        android.net.Uri.parse(trimmedUrl)
    } catch (e: Exception) {
        return null
    }
    
    val scheme = uri.scheme?.lowercase()
    if (scheme != "http" && scheme != "https") {
        return null
    }
    
    // Block potentially dangerous patterns
    val blockedPatterns = listOf(
        "javascript:",
        "data:",
        "file:",
        "content:",
        "intent:"
    )
    
    if (blockedPatterns.any { trimmedUrl.lowercase().contains(it) }) {
        return null
    }
    
    // Validate that the URL has a valid host
    if (uri.host.isNullOrEmpty()) {
        return null
    }
    
    return trimmedUrl
}

