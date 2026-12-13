@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kiko.tracker.ui.screens

import androidx.activity.compose.BackHandler
import com.kiko.tracker.ui.components.KikoHeader
import com.kiko.tracker.ui.components.KikoLoadingIndicator
import com.kiko.tracker.ui.components.headerEdgeEnd
import com.kiko.tracker.ui.components.headerEdgeStart
import com.kiko.tracker.ui.components.HeaderTitleSubtitle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kiko.tracker.data.api.AnimeForumFilter
import com.kiko.tracker.data.api.ForumTopic
import com.kiko.tracker.data.model.MediaItem
import com.kiko.tracker.data.model.ReviewEntry
import com.kiko.tracker.data.model.ReviewFilter
import com.kiko.tracker.data.model.ReviewFilterState
import com.kiko.tracker.data.model.ReviewListState
import com.kiko.tracker.data.model.ReviewPage
import com.kiko.tracker.data.model.ReviewQuery
import com.kiko.tracker.data.model.ReviewSort
import com.kiko.tracker.data.model.ReviewReactionEmojis
import com.kiko.tracker.data.model.ReviewVerdictTags
import com.kiko.tracker.data.model.ScoreStats
import com.kiko.tracker.data.model.displayTitle
import com.kiko.tracker.data.model.verdict
import com.kiko.tracker.data.model.onSentiment
import com.kiko.tracker.data.model.verdictColor
import com.kiko.tracker.data.model.verdictIcon
import com.kiko.tracker.ui.components.kikoFilterChipColors
import com.kiko.tracker.ui.components.rememberBelowAnchorTooltipPositionProvider
import com.kiko.tracker.ui.theme.LocalKikoColors
import com.kiko.tracker.ui.theme.kikoCircleShape
import com.kiko.tracker.ui.theme.kikoClickable
import com.kiko.tracker.ui.theme.kikoCorner
import com.kiko.tracker.ui.theme.kikoPillShape

// Bottom sheet opened from
// shows that title's community
// 1-10), scraped from MAL's
// aggregate mean, never the
// A sheet rather than
// Dialogs.kt/DetailScreen.kt: a quick look
// around, so it doesn't
@Composable fun ScoreStatsSheet(
    item: MediaItem, onDismiss: () -> Unit,
    onLoad: ((ScoreStats) -> Unit, () -> Unit) -> Unit,
) {
    val c = LocalKikoColors.current
    var stats by remember(item.id, item.type) { mutableStateOf<ScoreStats?>(null) }
    var loading by remember(item.id, item.type) { mutableStateOf(true) }
    LaunchedEffect(item.id, item.type) { loading = true; onLoad({ stats = it }, { loading = false }) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceContainerLow) {
        Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState())) {
            Text("Score Stats", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(item.title, style = MaterialTheme.typography.headlineSmall, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp, bottom = 20.dp))
            when {
                loading && stats == null -> Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    KikoLoadingIndicator(color = c.primary, size = 28.dp)
                }
                stats == null || stats!!.total == 0 -> Text("No score data yet.", color = c.muted, fontSize = 12.sp)
                else -> {
                    Text("${stats!!.total} vote${if (stats!!.total == 1) "" else "s"}", color = c.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 16.dp))
                    CommunityScoreDistributionChart(stats!!, c)
                }
            }
        }
    }
}

// Full "Reviews" page opened from Detail's Reviews row "See more" (see
// TopScreen.ReviewList). Mirrors the controls on MAL's own Reviews page:
//  - One Sort & filter sheet, opened from the filter icon in the top bar (badged with the number of active
//    filters): Sort by Suggested / Most voted / Newest / Oldest, the three verdicts and four categories (each
//    tap-cycling include -> exclude -> off the way MAL's chips do), plus the Preliminary, Spoiler and
//    My Friends only toggles.
//  - Write a review: a FAB at the bottom right; Back to top sits at the bottom left.
//  - "Showing N of M": MAL's "Filtered Results" line.
// Reviews arrive 20 a page and the next page loads as the end comes into view. Every change of sort or filter is
// a fresh request to MAL (it does the filtering), and an answer for an older query is dropped if the person has
// already moved on.
//
// Tapping a review opens the full ReviewScreen on top of this page (reviewOpen outranks it in Navigation.kt)
// rather than dismissing it, so this composable is torn down and rebuilt when that happens — initialState
// (query, every page loaded so far, how to continue) and initialScroll seed it back to exactly where it was
// instead of a fresh "loading" state, and onSaveState / onLeaveScroll capture both on that same teardown.
//
// Rows are grouped tonal rows (big outer corners, tight inner ones, a 2dp gap instead of dividers) — same look
// as Clubs / Settings / Detail info rows.
@Composable fun ReviewListScreen(
    item: MediaItem, onBack: () -> Unit,
    // (query, page, onResult, onError): one page of reviews for a query.
    onLoadPage: (ReviewQuery, Int, (ReviewPage) -> Unit, (String) -> Unit) -> Unit,
    onOpenReview: (ReviewEntry) -> Unit,
    onWriteReview: () -> Unit = {},
    // Only titles in the user's list as Watching/Reading, Completed, On Hold or Dropped can be reviewed.
    canWriteReview: Boolean = true,
    // "My Friends only" reads the signed-in MAL website session; without one the switch is shown but disabled.
    canFilterFriends: Boolean = false,
    initialState: ReviewListState? = null,
    onSaveState: (ReviewListState) -> Unit = {},
    initialScroll: Int = 0,
    onLeaveScroll: (Int) -> Unit = {},
) {
    val c = LocalKikoColors.current
    BackHandler(onBack = onBack)
    var query by remember(item.id, item.type) { mutableStateOf(initialState?.query ?: ReviewQuery()) }
    var reviews by remember(item.id, item.type) { mutableStateOf(initialState?.reviews.orEmpty()) }
    var nextPage by remember(item.id, item.type) { mutableStateOf(initialState?.nextPage ?: 1) }
    var hasMore by remember(item.id, item.type) { mutableStateOf(initialState?.hasMore ?: false) }
    var matched by remember(item.id, item.type) { mutableStateOf(initialState?.matched ?: -1) }
    var total by remember(item.id, item.type) { mutableStateOf(initialState?.total ?: -1) }
    var loading by remember(item.id, item.type) { mutableStateOf(initialState == null) }
    var loadingMore by remember(item.id, item.type) { mutableStateOf(false) }
    var error by remember(item.id, item.type) { mutableStateOf<String?>(null) }
    var filterOpen by remember { mutableStateOf(false) }
    // Bumped by every request: an answer that comes back after the query changed (or the page was left) is ignored.
    var requestId by remember { mutableStateOf(0) }
    val loadPage by rememberUpdatedState(onLoadPage)
    val scrollState = rememberScrollState(initial = initialScroll)
    val scope = rememberCoroutineScope()
    val showGoToTop by remember { derivedStateOf { scrollState.value > 600 } }

    fun fetch(q: ReviewQuery, page: Int) {
        requestId += 1
        val id = requestId
        if (page == 1) loading = true else loadingMore = true
        error = null
        loadPage(q, page, { result ->
            if (id == requestId) {
                val seen = if (page == 1) emptySet<Int>() else reviews.map { it.malId }.toSet()
                reviews = if (page == 1) result.reviews else reviews + result.reviews.filter { it.malId !in seen }
                nextPage = page + 1
                hasMore = result.hasMore && result.reviews.isNotEmpty()
                if (result.matched >= 0) matched = result.matched
                if (result.total >= 0) total = result.total
                loading = false
                loadingMore = false
            }
        }, { message ->
            if (id == requestId) { error = message; loading = false; loadingMore = false }
        })
    }

    fun applyQuery(q: ReviewQuery) {
        if (q == query) return
        query = q
        reviews = emptyList(); nextPage = 1; hasMore = false; matched = -1
        scope.launch { scrollState.scrollTo(0) }
        fetch(q, 1)
    }

    // First open without anything cached (the Detail row hadn't loaded, or failed): fetch page 1.
    LaunchedEffect(item.id, item.type) { if (initialState == null) fetch(query, 1) }
    // Next page as the end comes into view. Emits the page to fetch (or -1), so each page triggers once.
    LaunchedEffect(item.id, item.type) {
        snapshotFlow {
            val nearEnd = scrollState.maxValue - scrollState.value < 900
            if (nearEnd && hasMore && !loading && !loadingMore && error == null) nextPage else -1
        }.distinctUntilChanged().collect { page -> if (page > 0) fetch(query, page) }
    }
    DisposableEffect(item.id, item.type) {
        onDispose {
            requestId += 1
            onSaveState(ReviewListState(query, reviews, nextPage, hasMore, matched, total))
            onLeaveScroll(scrollState.value)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = KikoHeader.BackTop, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.headerEdgeStart()) { Icon(Icons.Rounded.ArrowBack, "Back", tint = c.ink, modifier = Modifier.size(24.dp)) }
            HeaderTitleSubtitle("Reviews", item.displayTitle(), Modifier.weight(1f))
            IconButton(onClick = { filterOpen = true }, modifier = Modifier.headerEdgeEnd()) {
                BadgedBox(badge = {
                    if (query.filterCount > 0) Badge(containerColor = c.primary, contentColor = c.onPrimary) { Text(query.filterCount.toString(), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }) {
                    Icon(Icons.Rounded.Tune, "Sort and filter", tint = c.primary, modifier = Modifier.size(24.dp))
                }
            }
        }
        // MAL's "Filtered Results: N / M".
        val countLine = when {
            matched < 0 -> null
            query.filterCount > 0 && total >= 0 && matched != total -> "$matched of $total ${if (total == 1) "review" else "reviews"} match"
            else -> "$matched ${if (matched == 1) "review" else "reviews"}"
        }
        // Count (MAL's "Filtered Results") with a quick way out of the filters, shown even while loading or when
        // nothing matches so a filter that came back empty can be backed out of right there.
        if (countLine != null || query.filterCount > 0) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(countLine.orEmpty(), color = c.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                if (query.filterCount > 0) {
                    TextButton(onClick = { applyQuery(ReviewQuery(sort = query.sort)) }, colors = ButtonDefaults.textButtonColors(contentColor = c.primary)) { Text("Clear filters", fontSize = 12.sp) }
                }
            }
        }
        Box(Modifier.weight(1f)) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 14.dp).padding(bottom = if (showGoToTop || canWriteReview) 90.dp else 24.dp)) {
                    when {
                        loading && reviews.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                            KikoLoadingIndicator(color = c.primary, size = 28.dp)
                        }
                        error != null && reviews.isEmpty() -> Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(error.orEmpty(), color = c.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                            TextButton(onClick = { fetch(query, 1) }, colors = ButtonDefaults.textButtonColors(contentColor = c.primary)) { Text("Try again") }
                        }
                        reviews.isEmpty() -> Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (query.filterCount > 0) "No reviews match these filters." else "No reviews yet.", color = c.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                            if (query.filterCount > 0) {
                                TextButton(onClick = { applyQuery(ReviewQuery(sort = query.sort)) }, colors = ButtonDefaults.textButtonColors(contentColor = c.primary)) { Text("Clear filters") }
                            }
                        }
                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                reviews.forEachIndexed { i, rev ->
                                    key(rev.malId) { ReviewListItem(rev, forumGroupShape(i, reviews.size), onClick = { onOpenReview(rev) }) }
                                }
                            }
                            // Footer: the next page loading, a failed page's retry, or nothing at the end of the list.
                            when {
                                loadingMore -> Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) { KikoLoadingIndicator(color = c.primary, size = 24.dp) }
                                error != null -> Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(error.orEmpty(), color = c.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                                    TextButton(onClick = { fetch(query, nextPage) }, colors = ButtonDefaults.textButtonColors(contentColor = c.primary)) { Text("Try again") }
                                }
                            }
                        }
                    }
                }
                GoToTopButton(
                    visible = showGoToTop,
                    onClick = { scope.launch { scrollState.animateScrollTo(0) } },
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 20.dp),
                )
                // Only titles in the user's list can be reviewed (canWriteReview).
                if (canWriteReview) {
                    ExtendedFloatingActionButton(
                        onClick = onWriteReview,
                        containerColor = c.primary, contentColor = c.onPrimary,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                        icon = { Icon(Icons.Rounded.Edit, null) },
                        text = { Text("Write a review", fontWeight = FontWeight.Bold) },
                    )
                }
            }
        }
    }
    if (filterOpen) {
        ReviewFilterSheet(
            query = query, canFilterFriends = canFilterFriends,
            onApply = { applyQuery(it); filterOpen = false },
            onDismiss = { filterOpen = false },
        )
    }
}

// Sort + MAL's Filter panel as one sheet. Edits a draft; "Show reviews" applies it in one request instead of one per tap.
@Composable private fun ReviewFilterSheet(query: ReviewQuery, canFilterFriends: Boolean, onApply: (ReviewQuery) -> Unit, onDismiss: () -> Unit) {
    val c = LocalKikoColors.current
    var draft by remember { mutableStateOf(query) }
    ModalBottomSheet(
        onDismissRequest = onDismiss, containerColor = c.surfaceContainerLow,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Text("Sort & filter", style = MaterialTheme.typography.headlineSmall, color = c.ink, modifier = Modifier.padding(bottom = 16.dp))
            Text("Sort by", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ReviewSort.entries.forEach { option ->
                    FilterChip(selected = draft.sort == option, onClick = { draft = draft.copy(sort = option) }, label = { Text(option.label) }, colors = kikoFilterChipColors())
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Tap a chip once to include it, twice to leave it out.", color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp))
            ReviewFilterGroup("Your feelings", ReviewFilter.entries.filter { it.isVerdict }, draft) { draft = it }
            Spacer(Modifier.height(14.dp))
            ReviewFilterGroup("Categories", ReviewFilter.entries.filter { !it.isVerdict }, draft) { draft = it }
            Spacer(Modifier.height(10.dp))
            ReviewToggleRow("Preliminary reviews", "Written before the title finished", draft.preliminary) { draft = draft.copy(preliminary = it) }
            ReviewToggleRow("Reviews with spoilers", "Marked as containing spoilers", draft.spoilers) { draft = draft.copy(spoilers = it) }
            ReviewToggleRow(
                "My friends only", if (canFilterFriends) "Only reviews written by people on your MAL friends list" else "Needs your MyAnimeList website login (Profile)",
                draft.friendsOnly && canFilterFriends, enabled = canFilterFriends,
            ) { draft = draft.copy(friendsOnly = it) }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { draft = ReviewQuery(sort = draft.sort) }, enabled = draft.filterCount > 0,
                    colors = ButtonDefaults.textButtonColors(contentColor = c.primary),
                ) { Text("Reset") }
                Spacer(Modifier.weight(1f))
                Button(onClick = { onApply(draft) }, colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)) { Text("Show reviews") }
            }
        }
    }
}

@Composable private fun ReviewFilterGroup(title: String, filters: List<ReviewFilter>, draft: ReviewQuery, onChange: (ReviewQuery) -> Unit) {
    val c = LocalKikoColors.current
    Text(title, color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        filters.forEach { f ->
            val state = draft.stateOf(f)
            val mark: (@Composable () -> Unit)? = when (state) {
                ReviewFilterState.Off -> null
                ReviewFilterState.Include -> { { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(FilterChipDefaults.IconSize)) } }
                ReviewFilterState.Exclude -> { { Icon(Icons.Rounded.Close, null, modifier = Modifier.size(FilterChipDefaults.IconSize)) } }
            }
            FilterChip(
                selected = state != ReviewFilterState.Off,
                onClick = { onChange(draft.withFilter(f, state.next())) },
                label = { Text(f.label, textDecoration = if (state == ReviewFilterState.Exclude) TextDecoration.LineThrough else null) },
                leadingIcon = mark,
                colors = if (state == ReviewFilterState.Exclude) FilterChipDefaults.filterChipColors(
                    selectedContainerColor = c.danger.copy(alpha = 0.16f), selectedLabelColor = c.danger, selectedLeadingIconColor = c.danger,
                ) else kikoFilterChipColors(),
            )
        }
    }
}

@Composable private fun ReviewToggleRow(title: String, subtitle: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val c = LocalKikoColors.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(kikoCorner(14.dp))).kikoClickable(scale = 0.99f, enabled = enabled) { onChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = if (enabled) c.ink else c.muted, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 1.dp))
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled, colors = SwitchDefaults.colors(checkedThumbColor = c.onPrimary, checkedTrackColor = c.primary))
    }
}

// "See more" sheet from Detail's Recent Forum Discussion row —
// same sheet-over-current-screen shape the old Reviews tray had, except the row above
// only ever shows a 2-item preview (parseDetailForumDiscussion's own
// limit), so this always re-fetches the full per-title /forum
// listing rather than reading back an already-complete cached list.
// The three FilterChips mirror MAL's own "All Topics | Episodes
// | Other" tab strip on that page (see AnimeForumFilter) —
// switching one re-runs onLoad with the new filter, which
// LibraryViewModel.loadForumDiscussionList caches per-filter so flipping back
// to a tab already viewed this sheet-visit doesn't re-hit the
// network. Tapping a topic opens the full ForumTopicScreen on
// top of this sheet (see onOpenTopic at the Navigation.kt call
// site) the same way the Reviews page's onOpenReview does, rather
// than dismissing it — reusing DetailForumDiscussionRow itself so the
// row here looks identical to the preview it's expanding.
@Composable fun ForumDiscussionListSheet(
    item: MediaItem, onDismiss: () -> Unit,
    onLoad: (AnimeForumFilter, (List<ForumTopic>) -> Unit, () -> Unit) -> Unit,
    onOpenTopic: (Int, String) -> Unit,
) {
    val c = LocalKikoColors.current
    var filter by remember(item.id, item.type) { mutableStateOf(AnimeForumFilter.All) }
    var topics by remember(item.id, item.type) { mutableStateOf<List<ForumTopic>>(emptyList()) }
    var loading by remember(item.id, item.type) { mutableStateOf(true) }
    LaunchedEffect(item.id, item.type, filter) {
        loading = true
        topics = emptyList()
        onLoad(filter, { topics = it }, { loading = false })
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surfaceContainerLow) {
        Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState())) {
            Text("Forum", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(item.title, style = MaterialTheme.typography.headlineSmall, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp, bottom = 16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                AnimeForumFilter.entries.forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) }, colors = kikoFilterChipColors())
                }
            }
            when {
                loading && topics.isEmpty() -> Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    KikoLoadingIndicator(color = c.primary, size = 28.dp)
                }
                topics.isEmpty() -> Text("No topics yet.", color = c.muted, fontSize = 12.sp)
                else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    topics.forEachIndexed { i, topic ->
                        DetailForumDiscussionRow(topic) { onOpenTopic(topic.id, topic.title) }
                        if (i < topics.lastIndex) HorizontalDivider(thickness = 1.dp, color = c.outlineVariant)
                    }
                }
            }
        }
    }
}

// Full-width counterpart to
// DetailScreen's 260dp-wide ReviewCard, for
// the vertical list on ReviewListScreen. One tonal row of a grouped list —
// pass forumGroupShape(index, count) for the big-outer / tight-inner corners.
@Composable fun ReviewListItem(entry: ReviewEntry, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(kikoCorner(18.dp)), onClick: () -> Unit) {
    val c = LocalKikoColors.current
    Column(
        Modifier.fillMaxWidth().clip(shape).background(c.surfaceContainer).kikoClickable(scale = 0.98f, onClick = onClick).padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (entry.userImage.isNotBlank()) {
                AsyncImage(model = entry.userImage, contentDescription = entry.username, contentScale = ContentScale.Crop, modifier = Modifier.size(34.dp).clip(kikoCircleShape()).background(c.warm))
            } else {
                Box(Modifier.size(34.dp).clip(kikoCircleShape()).background(c.warm), contentAlignment = Alignment.Center) {
                    Text(entry.username.take(1).uppercase().ifBlank { "?" }, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.onSecondaryContainer)
                }
            }
            Column(Modifier.weight(1f).padding(start = 10.dp, end = 8.dp)) {
                Text(entry.username, color = c.ink, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (entry.date.isNotBlank()) Text(entry.date, color = c.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 1.dp))
            }
            if (entry.score > 0) ReviewScoreChip(entry.score)
        }
        val verdict = entry.verdict()
        val otherTags = entry.tags.filterNot { it in ReviewVerdictTags }
        if (verdict != null || entry.isSpoiler || otherTags.isNotEmpty()) {
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                verdict?.let { VerdictChip(it, showLabel = true) }
                if (entry.isSpoiler) SpoilerChip(showLabel = true)
                otherTags.forEach { ReviewTagChip(it) }
            }
        }
        Text(entry.review, color = c.muted, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 8, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
        ReviewReactions(entry, Modifier.padding(top = 10.dp))
    }
}

// Shared review labels — flat inline "icon + text" with no container, the same plain metadata treatment the
// rest of the app uses (star + score, layers + entry count, eye + views). The sentiment color tints the
// icon and text; no pill backgrounds. Used by the Reviews list, the Detail preview cards (compact = true)
// and the full review page. Verdict and spoiler labels spell out their name (showLabel); the icon-only
// form (with a long-press tooltip) is still there for any spot that wants it.
@Composable private fun ReviewChip(compact: Boolean, content: @Composable RowScope.() -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, content = content)
}

// Long-press (or hover) tooltip naming an icon-only element.
@Composable private fun NameTooltip(name: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = rememberBelowAnchorTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(name) } },
        state = rememberTooltipState(),
        modifier = modifier,
        content = content,
    )
}

// showLabel = true adds the verdict's name next to the icon (used on the full review page, where there's room
// and the reader has opened that one review); otherwise icon-only with the name as a long-press tooltip.
@Composable fun VerdictChip(verdict: String, compact: Boolean = false, showLabel: Boolean = false) {
    val tint = verdictColor(verdict, LocalKikoColors.current)
    if (showLabel) {
        ReviewChip(compact) {
            Icon(verdictIcon(verdict), null, tint = tint, modifier = Modifier.size(if (compact) 12.dp else 15.dp))
            Text(verdict, color = tint, fontWeight = FontWeight.Bold, fontSize = if (compact) 11.sp else 12.sp, lineHeight = if (compact) 14.sp else TextUnit.Unspecified, maxLines = 1, modifier = Modifier.padding(start = if (compact) 4.dp else 5.dp))
        }
    } else {
        NameTooltip(verdict) {
            ReviewChip(compact) {
                Icon(verdictIcon(verdict), verdict, tint = tint, modifier = Modifier.size(if (compact) 12.dp else 15.dp))
            }
        }
    }
}

// Same look as the rating in My List rows: a plain yellow star and the bold number, no chip background.
@Composable fun ReviewScoreChip(score: Int, compact: Boolean = false) {
    val c = LocalKikoColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(if (compact) 12.dp else 14.dp))
        Text(score.toString(), color = c.ink, fontWeight = FontWeight.Bold, fontSize = if (compact) 13.sp else 14.sp, modifier = Modifier.padding(start = 3.dp))
    }
}

@Composable fun SpoilerChip(compact: Boolean = false, showLabel: Boolean = false) {
    val tint = LocalKikoColors.current.danger
    if (showLabel) {
        ReviewChip(compact) {
            Icon(Icons.Rounded.VisibilityOff, null, tint = tint, modifier = Modifier.size(if (compact) 12.dp else 15.dp))
            Text("Contains spoilers", color = tint, fontWeight = FontWeight.Bold, fontSize = if (compact) 11.sp else 12.sp, lineHeight = if (compact) 14.sp else TextUnit.Unspecified, maxLines = 1, modifier = Modifier.padding(start = if (compact) 4.dp else 5.dp))
        }
    } else {
        NameTooltip("Contains spoilers") {
            ReviewChip(compact) {
                Icon(Icons.Rounded.VisibilityOff, "Contains spoilers", tint = tint, modifier = Modifier.size(if (compact) 12.dp else 15.dp))
            }
        }
    }
}

// Plain muted text, like the "Anime · Challenge" detail line on stack rows.
@Composable fun ReviewTagChip(text: String, compact: Boolean = false) {
    val c = LocalKikoColors.current
    Text(text, color = c.muted, fontSize = if (compact) 11.sp else 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

// MAL reactions for a review: the three most-used emojis, then the total number of
// reactions — same readout as the preview ReviewCard on the detail page, shared by the
// "See more" page (ReviewListItem) and the full ReviewScreen. Draws nothing when MAL
// reported no reactions for the review.
@Composable fun ReviewReactions(entry: ReviewEntry, modifier: Modifier = Modifier, emojiSize: androidx.compose.ui.unit.TextUnit = 13.sp, countSize: androidx.compose.ui.unit.TextUnit = 12.sp) {
    val c = LocalKikoColors.current
    val topEmojis: List<String> = entry.reactionCounts
        .mapIndexed { i, n -> Pair(i, n) }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
        .take(3)
        .mapNotNull { ReviewReactionEmojis.getOrNull(it.first) }
    val totalReactions = if (entry.reactionCounts.isNotEmpty()) entry.reactionCounts.sum() else entry.reactionScore
    if (topEmojis.isEmpty() || totalReactions <= 0) return
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(topEmojis.joinToString(""), fontSize = emojiSize)
        Text(totalReactions.toString(), color = c.muted, fontSize = countSize, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
    }
}