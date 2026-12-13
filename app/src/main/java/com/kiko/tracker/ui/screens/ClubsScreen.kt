@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kiko.tracker.ui.screens

import com.kiko.tracker.ui.components.KikoErrorState
import com.kiko.tracker.ui.components.KikoHeader
import com.kiko.tracker.ui.components.KikoSectionLoading
import com.kiko.tracker.ui.components.KikoLoadingIndicator
import com.kiko.tracker.ui.components.KikoLoadingRow
import com.kiko.tracker.util.openInBrowser
import android.net.Uri
import android.widget.Toast
import com.kiko.tracker.data.api.ClubMembership
import com.kiko.tracker.data.api.MalSessionCookie
import com.kiko.tracker.data.api.MalSessionExpired
import com.kiko.tracker.data.api.MalSocialApi
import com.kiko.tracker.ui.theme.kikoPillShape
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.kiko.tracker.ui.components.KikoPullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.browser.customtabs.CustomTabsIntent
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.kiko.tracker.data.api.ClubMember
import com.kiko.tracker.data.api.ClubPost
import com.kiko.tracker.data.api.ClubsApi
import com.kiko.tracker.data.api.ClubCategory
import com.kiko.tracker.data.api.ClubPicture
import com.kiko.tracker.data.api.ClubPictureDetail
import com.kiko.tracker.data.api.ClubRelation
import com.kiko.tracker.data.api.ClubSort
import com.kiko.tracker.data.api.ClubsPage
import com.kiko.tracker.data.api.ForumTopic
import com.kiko.tracker.data.model.MediaType
import com.kiko.tracker.ui.components.kikoFilterChipColors
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kiko.tracker.data.api.MalClub
import com.kiko.tracker.data.model.CommunityTab
import com.kiko.tracker.data.model.next
import com.kiko.tracker.ui.components.Avatar
import com.kiko.tracker.ui.components.ExpandableSearchHeader
import com.kiko.tracker.ui.components.Pill
import com.kiko.tracker.ui.theme.LocalKikoColors
import com.kiko.tracker.ui.theme.StaggeredItem
import com.kiko.tracker.ui.theme.kikoCircleShape
import com.kiko.tracker.ui.theme.kikoClickable
import com.kiko.tracker.ui.theme.kikoCorner
import com.kiko.tracker.viewmodel.LibraryViewModel

// Clubs tab — browse/search
// (same approach as StacksApi:
// being shut down, so
@Composable fun ClubsScreen(vm: LibraryViewModel, onOpenClub: (MalClub) -> Unit) {
    val c = LocalKikoColors.current
    val context = LocalContext.current
    val api = remember { ClubsApi() }
    // Query/results/pagination live on the
    // so they — and
    // coming back, instead of
    var query by remember { mutableStateOf(vm.clubsQuery) }
    // Search bar starts collapsed
    // (see ExpandableSearchHeader), instead of
    var searchExpanded by remember { mutableStateOf(false) }
    var filterOpen by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(vm.clubsList.isEmpty()) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Blank query browses MAL's
    // query hits the search
    fun runSearch(q: String) {
        scope.launch {
            // MAL answers a 1-2 character search with a 404, so say what it wants instead of "Could not load".
            if (q.isNotBlank() && q.trim().length < 3) { error = "MAL needs at least 3 characters to search clubs"; return@launch }
            loading = true; error = null
            runCatching { api.search(q, 1, vm.clubsSort, vm.clubsCategory) }
                .onSuccess { vm.setClubsResults(q, it) }
                .onFailure { error = it.message ?: "Could not load clubs"; vm.setClubsResults(q, ClubsPage(emptyList(), false)) }
            loading = false
        }
    }
    // Only fetch on a
    // (or switching tabs and
    // its scroll position gets
    LaunchedEffect(vm.signedIn) { if (vm.signedIn && vm.clubsList.isEmpty() && vm.clubsQuery.isBlank()) runSearch("") }

    // "See more" reveals 10
    // to MAL for another
    fun showMore() {
        scope.launch {
            if (vm.clubsVisibleCount >= vm.clubsList.size && vm.clubsHasMore && !loadingMore) {
                loadingMore = true
                val next = vm.clubsPage + 1
                runCatching { api.search(vm.clubsQuery, next, vm.clubsSort, vm.clubsCategory) }
                    .onSuccess { vm.appendClubsResults(it, next) }
                loadingMore = false
            }
            vm.revealMoreClubs(vm.clubsVisibleCount + 10)
        }
    }

    // Restore the scroll position
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = vm.clubsScrollIndex, initialFirstVisibleItemScrollOffset = vm.clubsScrollOffset)
    val showGoToTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 600 } }
    val visibleClubs = remember(vm.clubsList, vm.clubsVisibleCount) { vm.clubsList.take(vm.clubsVisibleCount) }
    val canShowMore = vm.clubsVisibleCount < vm.clubsList.size || vm.clubsHasMore
    val openClub: (MalClub) -> Unit = { club ->
        vm.saveClubsScroll(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        onOpenClub(club)
    }

    KikoPullToRefreshBox(isRefreshing = loading, onRefresh = { runSearch(vm.clubsQuery) }, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = if (showGoToTop) 90.dp else 24.dp)) {
            item {
                ExpandableSearchHeader(
                    current = vm.communityTab,
                    options = CommunityTab.entries.toList(),
                    labelFor = { it.label },
                    onSelect = { vm.selectCommunityTab(context, it) },
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = { if (vm.signedIn) runSearch(query) },
                    onClear = { query = ""; if (vm.signedIn) runSearch("") },
                    expanded = searchExpanded,
                    onExpandedChange = { expanded -> searchExpanded = expanded; if (!expanded) { query = vm.clubsQuery } },
                    hint = "Find clubs…",
                    horizontalPadding = 0.dp,
                    edgeBleed = 14.dp,
                    switchDescription = "Switch between Forums, Clubs, Reviews and Blogs",
                ) { Avatar(vm.malProfile?.picture.orEmpty(), vm.malProfile?.name.orEmpty(), showUpdateBadge = vm.updateInfo != null, size = 33.dp, circle = true) { rect -> vm.profileDrawerOpen = true; vm.profileMenuAnchor = rect } }
                if (vm.signedIn) {
                    // Same section title as the Forums board list: primary, bold 14sp, 20dp in from the edge.
                    val filtersActive = vm.clubsSort != ClubSort.LastComment || vm.clubsCategory != ClubCategory.All
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (vm.clubsQuery.isBlank()) "Popular Clubs" else "Results",
                            color = c.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { filterOpen = true }) {
                            BadgedBox(badge = { if (filtersActive) Badge(containerColor = c.primary) }) {
                                Icon(Icons.Rounded.Tune, "Sort and filter", tint = c.primary)
                            }
                        }
                    }
                    error?.let { Text(it, color = c.danger, fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp)) }
                }
            }
            if (vm.authChecked && !vm.signedIn) {
                item { Text("Sign in from Profile to browse MAL clubs", color = c.muted, modifier = Modifier.fillMaxWidth().padding(top = 40.dp), textAlign = TextAlign.Center) }
            } else if (!loading && vm.clubsList.isEmpty() && error == null) {
                item { Text("No clubs found.", color = c.muted, modifier = Modifier.fillMaxWidth().padding(top = 40.dp), textAlign = TextAlign.Center) }
            }
            if (loading && visibleClubs.isEmpty()) {
                item { KikoSectionLoading() }
            } else {
                // Tonal grouped rows (same family as the forum board / topic lists): big outer corners on the first and
                // last row, tight ones between, a 2dp gap instead of divider lines.
                itemsIndexed(visibleClubs, key = { _, club -> club.id }) { index, club ->
                    StaggeredItem(index, modifier = Modifier.padding(bottom = if (index < visibleClubs.lastIndex) 2.dp else 0.dp)) {
                        ClubRow(club, forumGroupShape(index, visibleClubs.size)) { openClub(club) }
                    }
                }
            }
            if (visibleClubs.isNotEmpty() && canShowMore) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        if (loadingMore) {
                            KikoLoadingIndicator(color = c.primary, size = 28.dp)
                        } else {
                            TextButton(onClick = { showMore() }, colors = ButtonDefaults.textButtonColors(contentColor = c.primary)) { Text("See more") }
                        }
                    }
                }
            }
        }
        GoToTopButton(
            visible = showGoToTop,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 20.dp),
        )
        if (filterOpen) {
            ClubFilterSheet(
                sort = vm.clubsSort, category = vm.clubsCategory,
                onApply = { newSort, newCategory ->
                    filterOpen = false
                    if (newSort != vm.clubsSort || newCategory != vm.clubsCategory) {
                        vm.setClubsFilter(newSort, newCategory)
                        if (vm.signedIn) runSearch(vm.clubsQuery)
                    }
                },
                onDismiss = { filterOpen = false },
            )
        }
    }
}

// One club row in
// a bigger thumbnail and
// single truncated line.
@Composable fun ClubRow(club: MalClub, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(kikoCorner(20.dp)), onClick: () -> Unit) {
    val c = LocalKikoColors.current
    Row(Modifier.fillMaxWidth().clip(shape).background(c.surfaceContainerHigh).kikoClickable(scale = 0.98f, onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (club.image.isNotBlank()) {
            AsyncImage(model = club.image, contentDescription = club.name, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.size(width = 84.dp, height = 118.dp).clip(RoundedCornerShape(kikoCorner(18.dp))).background(c.warm))
        } else {
            Box(Modifier.size(width = 84.dp, height = 118.dp).clip(RoundedCornerShape(kikoCorner(18.dp))).background(c.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Groups, null, tint = c.onPrimaryContainer, modifier = Modifier.size(30.dp))
            }
        }
        Column(Modifier.weight(1f).padding(start = 16.dp, end = 6.dp)) {
            Text(club.name.ifBlank { "Unnamed club" }, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (club.description.isNotBlank()) {
                Text(club.description, color = c.muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Groups, null, tint = c.muted, modifier = Modifier.size(13.dp))
                Text(formatExact(club.members), color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(start = 5.dp))
                if (club.president.isNotBlank()) Text("  ·  ${club.president}", color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (club.lastComment.isNotBlank()) {
                Text("Last comment ${club.lastComment}", color = c.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = c.muted)
    }
}

private enum class ClubTab(val label: String) { Couch("Couch"), Forum("Forum"), Photos("Photos"), Members("Members"), Cabinet("Cabinet") }

// Remembers which tab of a club was open, so coming back from a topic / profile / title opened out of it lands
// where it left off instead of on the Couch.
private val clubTabMemory = mutableMapOf<Int, ClubTab>()

// Sort + category sheet of the club list. MAL's header sort links and category dropdown, in one place like the
// Reviews page's sheet. Edits a draft; "Show clubs" applies it as one request.
@Composable private fun ClubFilterSheet(sort: ClubSort, category: ClubCategory, onApply: (ClubSort, ClubCategory) -> Unit, onDismiss: () -> Unit) {
    val c = LocalKikoColors.current
    var draftSort by remember { mutableStateOf(sort) }
    var draftCategory by remember { mutableStateOf(category) }
    ModalBottomSheet(
        onDismissRequest = onDismiss, containerColor = c.surfaceContainerLow,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Text("Sort & filter", style = MaterialTheme.typography.headlineSmall, color = c.ink, modifier = Modifier.padding(bottom = 16.dp))
            Text("Sort by", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ClubSort.entries.forEach { option ->
                    FilterChip(selected = draftSort == option, onClick = { draftSort = option }, label = { Text(option.label) }, colors = kikoFilterChipColors())
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Category", color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text("MAL only applies a category to searches, so type at least 3 letters in the search bar too.", color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp, bottom = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ClubCategory.entries.forEach { option ->
                    FilterChip(selected = draftCategory == option, onClick = { draftCategory = option }, label = { Text(option.label) }, colors = kikoFilterChipColors())
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { draftSort = ClubSort.LastComment; draftCategory = ClubCategory.All },
                    enabled = draftSort != ClubSort.LastComment || draftCategory != ClubCategory.All,
                    colors = ButtonDefaults.textButtonColors(contentColor = c.primary),
                ) { Text("Reset") }
                Spacer(Modifier.weight(1f))
                Button(onClick = { onApply(draftSort, draftCategory) }, colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)) { Text("Show clubs") }
            }
        }
    }
}

// One tonal row of a grouped list (big outer corners, tight inner ones, a 2dp gap instead of dividers) — the same
// look as the forum topic rows and the Reviews list.
@Composable private fun ClubTonalRow(index: Int, count: Int, onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    val c = LocalKikoColors.current
    Row(
        Modifier.fillMaxWidth().padding(bottom = if (index < count - 1) 2.dp else 0.dp)
            .clip(forumGroupShape(index, count)).background(c.surfaceContainerHigh)
            .then(if (onClick != null) Modifier.kikoClickable(scale = 0.98f, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, content = content,
    )
}

@Composable private fun ClubSectionTitle(text: String) {
    val c = LocalKikoColors.current
    Text(text, color = c.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp))
}

@Composable private fun ClubAvatar(name: String, image: String, size: androidx.compose.ui.unit.Dp, onClick: (() -> Unit)? = null) {
    val c = LocalKikoColors.current
    val base = Modifier.size(size).clip(kikoCircleShape()).background(c.warm).let { if (onClick != null) it.kikoClickable(onClick = onClick) else it }
    if (image.isNotBlank()) {
        AsyncImage(model = image, contentDescription = name, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = base)
    } else {
        Box(base, contentAlignment = Alignment.Center) {
            Text(name.take(1).uppercase().ifBlank { "?" }, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = c.onSecondaryContainer)
        }
    }
}

// A Couch comment / picture comment as a tonal row: avatar + name + time, then the body with its formatting
// (spoilers, italics, links) rendered.
@Composable private fun ClubPostRow(post: ClubPost, index: Int, count: Int, onOpenUser: (String, String?) -> Unit, onOpenProfileLink: (MalProfileLink) -> Unit) {
    val c = LocalKikoColors.current
    val openUser = { onOpenUser(post.username, post.avatar.ifBlank { null }) }
    Row(
        Modifier.fillMaxWidth().padding(bottom = if (index < count - 1) 2.dp else 0.dp)
            .clip(forumGroupShape(index, count)).background(c.surfaceContainerHigh).padding(14.dp),
    ) {
        ClubAvatar(post.username, post.avatar, 38.dp, onClick = openUser)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(post.username.ifBlank { "Unknown" }, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = c.ink, modifier = Modifier.kikoClickable(onClick = openUser))
                if (post.postedLabel.isNotBlank()) Text("  ·  ${post.postedLabel}", color = c.muted, fontSize = 11.sp)
            }
            ForumBody(post.body, modifier = Modifier.padding(top = 3.dp), onOpenProfileLink = onOpenProfileLink, background = c.surfaceContainerHigh)
        }
    }
}

/** M3 small top app bar pinned over the club banner: transparent with white icons at first, then page-colored with the title once the banner has scrolled away. */
@Composable
private fun ClubTopBar(title: String, url: String, onBack: () -> Unit, onReport: () -> Unit, progress: () -> Float, modifier: Modifier = Modifier) {
    val c = LocalKikoColors.current
    val p = progress()
    val iconColor = androidx.compose.ui.graphics.lerp(Color.White, c.ink, p)
    TopAppBar(
        modifier = modifier,
        // The screen host already applies the status-bar inset above this page.
        windowInsets = WindowInsets(top = 0.dp),
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp, letterSpacing = 0.sp)) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back") } },
        actions = {
            if (url.isNotBlank()) ShareMoreMenu(title = title, shareUrl = url) { dismiss ->
                DropdownMenuItem(text = { Text("Report club") }, leadingIcon = { Icon(Icons.Rounded.Flag, null) }, onClick = { dismiss(); onReport() })
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = c.background.copy(alpha = p),
            scrolledContainerColor = c.background.copy(alpha = p),
            navigationIconContentColor = iconColor,
            titleContentColor = c.ink.copy(alpha = p),
            actionIconContentColor = iconColor,
        ),
    )
}

// Full club page: banner, facts, join / leave, then MAL's club sections as tabs —
// Couch (about + comments), Forum (the club's own discussion board), Photos (club pictures), Members, and Cabinet
// (staff, club type, related anime / manga / characters).
@Composable fun ClubDetailScreen(
    club: MalClub, onBack: () -> Unit,
    onOpenCharacter: (Int) -> Unit = {}, onOpenPerson: (Int) -> Unit = {}, onOpenCompany: (Int) -> Unit = {},
    onOpenTitle: (Int, MediaType) -> Unit = { _, _ -> },
    onOpenTopic: (Int, String) -> Unit = { _, _ -> },
    onOpenUser: (String, String?) -> Unit = { _, _ -> },
) {
    val c = LocalKikoColors.current
    val context = LocalContext.current
    val api = remember { ClubsApi() }
    val scope = rememberCoroutineScope()
    // Join / leave / comment need the website session; the buttons only appear for a connected account.
    val signedIn = remember { MalSessionCookie(context).has() }
    var membership by remember(club.id) { mutableStateOf<ClubMembership?>(null) }
    var membershipBusy by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var couchReload by remember(club.id) { mutableIntStateOf(0) }
    LaunchedEffect(club.id) {
        if (signedIn) runCatching { MalSocialApi(context).clubMembership(club.id) }.onSuccess { membership = it }
    }
    fun runMembership(join: Boolean) {
        if (membershipBusy) return
        membershipBusy = true
        scope.launch {
            val social = MalSocialApi(context)
            runCatching { if (join) social.joinClub(club.id) else social.leaveClub(club.id) }
                .onSuccess { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); runCatching { social.clubMembership(club.id) }.onSuccess { m -> membership = m }; couchReload++ }
                .onFailure {
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    Toast.makeText(context, if (it is MalSessionExpired) "Your MAL login expired. Reconnect from Profile and try again." else it.message ?: "That didn't work", Toast.LENGTH_LONG).show()
                }
            membershipBusy = false
        }
    }
    var full by remember(club.id) { mutableStateOf(club) }
    var loading by remember(club.id) { mutableStateOf(true) }
    LaunchedEffect(club.id) {
        loading = true
        // The list row only carries what the club list prints, so the page scrape fills in image, category,
        // staff, relations and the full description; a blank result keeps what the list had.
        runCatching { api.fetchClub(club.id) }
            .onSuccess { fetched -> full = fetched.copy(description = fetched.description.ifBlank { club.description }, president = club.president, lastComment = club.lastComment) }
        loading = false
    }

    BackHandler(onBack = onBack)
    var tab by remember(club.id) { mutableStateOf(clubTabMemory[club.id] ?: ClubTab.Couch) }
    // Dispatches a tapped character/person/company link inside a club description or comment.
    val onOpenProfileLink: (MalProfileLink) -> Unit = { link ->
        when (link) {
            is MalProfileLink.Character -> onOpenCharacter(link.malId)
            is MalProfileLink.Person -> onOpenPerson(link.malId)
            is MalProfileLink.Company -> onOpenCompany(link.malId)
        }
    }

    val clubListState = rememberLazyListState()
    val clubDensity = androidx.compose.ui.platform.LocalDensity.current
    // 0 while the banner is behind the bar -> 1 once it has scrolled away (same fade idea as the anime/manga detail page).
    val clubBarProgress by remember {
        derivedStateOf {
            if (clubListState.firstVisibleItemIndex > 0) 1f
            else with(clubDensity) { ((clubListState.firstVisibleItemScrollOffset - 40.dp.toPx()) / 56.dp.toPx()).coerceIn(0f, 1f) }
        }
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state = clubListState, contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Box {
                    if (full.image.isNotBlank()) {
                        AsyncImage(model = full.image, contentDescription = full.name, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(160.dp).background(c.surfaceLow))
                    } else {
                        Box(Modifier.fillMaxWidth().height(160.dp).background(c.primaryContainer))
                    }
                    Box(Modifier.fillMaxWidth().height(160.dp).background(Color.Black.copy(alpha = .35f)))
                    // Back / share / report live in the pinned ClubTopBar overlay below.
                    Text(
                        full.name.ifBlank { "Club" }, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 16.dp, end = 14.dp),
                    )
                }
                Column(Modifier.padding(horizontal = 14.dp)) {
                    if (loading) KikoLoadingRow(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), color = c.primary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 16.dp)) {
                        Pill("${formatExact(full.members)} members", c.surfaceLow, c.muted)
                        if (full.category.isNotBlank()) Pill(full.category, c.surfaceLow, c.muted)
                        if (full.access.isNotBlank()) Pill(full.access, c.surfaceLow, c.muted)
                        if (full.created.isNotBlank()) Pill("Created ${full.created}", c.surfaceLow, c.muted)
                    }
                    membership?.let { m ->
                        if (m.joined || m.canJoin) {
                            Row(Modifier.padding(top = 14.dp)) {
                                if (m.joined) {
                                    FilledTonalButton(onClick = { confirmLeave = true }, enabled = !membershipBusy, shape = kikoPillShape(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)) {
                                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Joined", fontWeight = FontWeight.Medium)
                                    }
                                } else {
                                    Button(
                                        onClick = { runMembership(true) }, enabled = !membershipBusy, shape = kikoPillShape(),
                                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary), contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                                    ) {
                                        if (membershipBusy) KikoLoadingIndicator(color = c.onPrimary, size = 18.dp)
                                        else { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Join club", fontWeight = FontWeight.Medium) }
                                    }
                                }
                            }
                        }
                    }
                    // Segmented tab switcher, matching the rest of the app.
                    Row(Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(kikoCorner(16.dp))).background(c.surfaceContainerHigh).padding(4.dp)) {
                        ClubTab.entries.forEach { t ->
                            val selected = tab == t
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(kikoCorner(12.dp))).background(if (selected) c.secondaryContainer else Color.Transparent).kikoClickable { tab = t; clubTabMemory[club.id] = t }.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(t.label, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, color = if (selected) c.onSecondaryContainer else c.muted) }
                        }
                    }
                }
            }
            item {
                AnimatedContent(tab, transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) }, label = "club-tab", modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) { t ->
                    when (t) {
                        ClubTab.Couch -> ClubCouchSection(club.id, full, canComment = membership?.canComment == true, externalReload = couchReload, onOpenBrowser = { context.openInBrowser(full.url) }, onOpenProfileLink = onOpenProfileLink, onOpenUser = onOpenUser)
                        ClubTab.Forum -> ClubForumSection(club.id, onOpenTopic = onOpenTopic)
                        ClubTab.Photos -> ClubPhotosSection(club.id, canAdd = membership?.joined == true, onAdd = { context.openInBrowser("https://myanimelist.net/editclub.php?cid=${club.id}&action=picture") }, onOpenUser = onOpenUser, onOpenProfileLink = onOpenProfileLink)
                        ClubTab.Members -> ClubMembersSection(club.id, onOpenUser = onOpenUser)
                        ClubTab.Cabinet -> ClubCabinetSection(
                            full, loading, onOpenUser = onOpenUser,
                            onOpenTitle = onOpenTitle, onOpenCharacter = onOpenCharacter,
                            onReport = { context.openInBrowser("https://myanimelist.net/modules.php?go=report&type=club&id=${club.id}") },
                        )
                    }
                }
            }
        }
        if (confirmLeave) {
            AlertDialog(
                onDismissRequest = { confirmLeave = false }, containerColor = c.surfaceContainerHigh,
                title = { Text("Leave this club?", color = c.ink) },
                text = { Text("You'll leave ${full.name.ifBlank { "the club" }} on MyAnimeList.", color = c.muted, fontSize = 14.sp) },
                confirmButton = { TextButton(onClick = { confirmLeave = false; runMembership(false) }) { Text("Leave", color = c.danger) } },
                dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Stay", color = c.muted) } },
            )
        }
        ClubTopBar(
            title = full.name.ifBlank { "Club" },
            url = full.url,
            onBack = onBack,
            onReport = { context.openInBrowser("https://myanimelist.net/modules.php?go=report&type=club&id=${club.id}") },
            progress = { clubBarProgress },
            modifier = Modifier.align(Alignment.TopStart),
        )
    }
}

// Couch = the club's description and its comment wall (MAL's "Club Comments"), 20 a page like the site.
@Composable private fun ClubCouchSection(
    clubId: Int, club: MalClub, canComment: Boolean, externalReload: Int, onOpenBrowser: () -> Unit,
    onOpenProfileLink: (MalProfileLink) -> Unit = {}, onOpenUser: (String, String?) -> Unit = { _, _ -> },
) {
    val c = LocalKikoColors.current
    val api = remember { ClubsApi() }
    val scope = rememberCoroutineScope()
    var posts by remember(clubId) { mutableStateOf<List<ClubPost>>(emptyList()) }
    var page by remember(clubId) { mutableStateOf(1) }
    var hasMore by remember(clubId) { mutableStateOf(false) }
    var loading by remember(clubId) { mutableStateOf(true) }
    var loadingMore by remember(clubId) { mutableStateOf(false) }
    var error by remember(clubId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(clubId) { mutableStateOf(0) }
    LaunchedEffect(clubId, reloadKey, externalReload) {
        loading = true; error = null
        runCatching { api.fetchCouch(clubId, 1) }
            .onSuccess { posts = it.items; hasMore = it.hasMore; page = 1 }
            .onFailure { error = it.message ?: "Could not load the Couch" }
        loading = false
    }
    fun loadMore() {
        if (loadingMore) return
        loadingMore = true
        scope.launch {
            val next = page + 1
            runCatching { api.fetchCouch(clubId, next) }
                .onSuccess { result ->
                    posts = posts + result.items.filter { n -> posts.none { it.username == n.username && it.postedLabel == n.postedLabel && it.body == n.body } }
                    hasMore = result.hasMore && result.items.isNotEmpty(); page = next
                }
                .onFailure { hasMore = false }
            loadingMore = false
        }
    }
    Column {
        if (club.description.isNotBlank()) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(kikoCorner(24.dp))).background(c.surfaceContainerHigh).padding(18.dp)) {
                ForumBody(club.description, onOpenProfileLink = onOpenProfileLink, background = c.surfaceContainerHigh)
            }
            Spacer(Modifier.height(6.dp))
        }
        ClubSectionTitle("Comments")
        if (canComment) ClubCommentBox(clubId, onPosted = { reloadKey++ })
        when {
            loading -> Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) { KikoLoadingIndicator(color = c.primary, size = 30.dp) }
            error != null -> KikoErrorState(error!!, onRetry = { reloadKey++ })
            posts.isEmpty() -> {
                Text("No comments here yet.", color = c.muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp))
                Button(onClick = onOpenBrowser, enabled = club.url.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary)) {
                    Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open club room")
                }
            }
            else -> {
                Column {
                    posts.forEachIndexed { index, post -> ClubPostRow(post, index, posts.size, onOpenUser, onOpenProfileLink) }
                }
                if (hasMore) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        if (loadingMore) KikoLoadingIndicator(color = c.primary, size = 28.dp)
                        else TextButton(onClick = { loadMore() }, colors = ButtonDefaults.textButtonColors(contentColor = c.primary)) { Text("Load more") }
                    }
                }
            }
        }
    }
}

// Forum = the club's own discussion board (MAL's "Club Discussion", forum/?clubid=N). Rows are the app's usual
// forum topic rows and open the in-app topic screen.
@Composable private fun ClubForumSection(clubId: Int, onOpenTopic: (Int, String) -> Unit) {
    val c = LocalKikoColors.current
    val api = remember { ClubsApi() }
    val scope = rememberCoroutineScope()
    var topics by remember(clubId) { mutableStateOf<List<ForumTopic>>(emptyList()) }
    var hasMore by remember(clubId) { mutableStateOf(false) }
    var loading by remember(clubId) { mutableStateOf(true) }
    var loadingMore by remember(clubId) { mutableStateOf(false) }
    var error by remember(clubId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(clubId) { mutableStateOf(0) }
    LaunchedEffect(clubId, reloadKey) {
        loading = true; error = null
        runCatching { api.fetchForum(clubId, 0) }
            .onSuccess { topics = it.items; hasMore = it.hasMore }
            .onFailure { error = it.message ?: "Could not load the club forum" }
        loading = false
    }
    fun loadMore() {
        if (loadingMore) return
        loadingMore = true
        scope.launch {
            runCatching { api.fetchForum(clubId, topics.size) }
                .onSuccess { result ->
                    val seen = topics.map { it.id }.toSet()
                    val fresh = result.items.filter { it.id !in seen }
                    topics = topics + fresh; hasMore = result.hasMore && fresh.isNotEmpty()
                }
                .onFailure { hasMore = false }
            loadingMore = false
        }
    }
    Column {
        when {
            loading -> KikoSectionLoading()
            error != null -> KikoErrorState(error!!, onRetry = { reloadKey++ })
            topics.isEmpty() -> Text("No discussions in this club yet.", color = c.muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 30.dp), textAlign = TextAlign.Center)
            else -> {
                topics.forEachIndexed { index, topic ->
                    Box(Modifier.padding(bottom = if (index < topics.lastIndex) 2.dp else 0.dp)) {
                        ForumTopicRow(topic, forumGroupShape(index, topics.size)) { onOpenTopic(topic.id, topic.title) }
                    }
                }
                if (hasMore) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        if (loadingMore) KikoLoadingIndicator(color = c.primary, size = 28.dp)
                        else TextButton(onClick = { loadMore() }, colors = ButtonDefaults.textButtonColors(contentColor = c.primary)) { Text("Load more") }
                    }
                }
            }
        }
    }
}

// Photos = MAL's "Club Pictures": a thumbnail grid; a tap opens the full picture with its caption and comments.
// Uploading needs MAL's own form, so "Add picture" (members only) hands off to the browser.
@Composable private fun ClubPhotosSection(clubId: Int, canAdd: Boolean, onAdd: () -> Unit, onOpenUser: (String, String?) -> Unit, onOpenProfileLink: (MalProfileLink) -> Unit) {
    val c = LocalKikoColors.current
    val api = remember { ClubsApi() }
    var pictures by remember(clubId) { mutableStateOf<List<ClubPicture>>(emptyList()) }
    var loading by remember(clubId) { mutableStateOf(true) }
    var error by remember(clubId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(clubId) { mutableStateOf(0) }
    var open by remember(clubId) { mutableStateOf<ClubPicture?>(null) }
    LaunchedEffect(clubId, reloadKey) {
        loading = true; error = null
        runCatching { api.fetchPictures(clubId) }
            .onSuccess { pictures = it }
            .onFailure { error = it.message ?: "Could not load the pictures" }
        loading = false
    }
    Column {
        if (canAdd) {
            FilledTonalButton(onClick = onAdd, shape = kikoPillShape(), modifier = Modifier.padding(bottom = 12.dp)) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Add picture", fontWeight = FontWeight.Medium)
            }
        }
        when {
            loading -> KikoSectionLoading()
            error != null -> KikoErrorState(error!!, onRetry = { reloadKey++ })
            pictures.isEmpty() -> Text("No pictures in this club yet.", color = c.muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 30.dp), textAlign = TextAlign.Center)
            else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                pictures.chunked(3).forEach { rowPictures ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowPictures.forEach { pic ->
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(kikoCorner(16.dp))).background(c.surfaceContainerHigh).kikoClickable(scale = 0.97f) { open = pic },
                            ) {
                                AsyncImage(model = pic.thumb, contentDescription = pic.caption.ifBlank { "Club picture" }, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                if (pic.comments > 0) {
                                    Row(
                                        Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(kikoPillShape()).background(Color.Black.copy(alpha = .55f)).padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.ChatBubble, null, tint = Color.White, modifier = Modifier.size(11.dp))
                                        Text("${pic.comments}", color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                                    }
                                }
                            }
                        }
                        repeat(3 - rowPictures.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
    open?.let { pic -> ClubPictureDialog(clubId, pic, onDismiss = { open = null }, onOpenUser = onOpenUser, onOpenProfileLink = onOpenProfileLink) }
}

// Full-screen look at one club picture: the image, its caption, and MAL's "Picture Comments".
@Composable private fun ClubPictureDialog(clubId: Int, pic: ClubPicture, onDismiss: () -> Unit, onOpenUser: (String, String?) -> Unit, onOpenProfileLink: (MalProfileLink) -> Unit) {
    val c = LocalKikoColors.current
    val api = remember { ClubsApi() }
    var detail by remember(pic.id) { mutableStateOf<ClubPictureDetail?>(null) }
    var failed by remember(pic.id) { mutableStateOf(false) }
    var reloadKey by remember(pic.id) { mutableStateOf(0) }
    LaunchedEffect(pic.id, reloadKey) {
        failed = false
        runCatching { api.fetchPicture(clubId, pic.id) }
            .onSuccess { detail = it }
            .onFailure { failed = true }
    }
    val caption = detail?.caption?.ifBlank { pic.caption } ?: pic.caption
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = c.background) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close", tint = c.ink) }
                    Text(caption.ifBlank { "Club picture" }, color = c.ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 12.dp))
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp).padding(bottom = 28.dp)) {
                    AsyncImage(
                        model = detail?.image?.ifBlank { pic.thumb } ?: pic.thumb, contentDescription = caption.ifBlank { "Club picture" },
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).clip(RoundedCornerShape(kikoCorner(20.dp))).background(c.surfaceContainerHigh),
                    )
                    if (caption.isNotBlank()) Text(caption, color = c.ink, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp))
                    val comments = detail?.comments.orEmpty()
                    when {
                        failed && detail == null -> KikoErrorState("Could not load this picture's comments", onRetry = { reloadKey++ })
                        detail == null -> KikoSectionLoading()
                        else -> {
                            ClubSectionTitle(if (comments.isEmpty()) "No comments yet" else "Comments (${comments.size})")
                            comments.forEachIndexed { index, post -> ClubPostRow(post, index, comments.size, onOpenUser, onOpenProfileLink) }
                        }
                    }
                }
            }
        }
    }
}

// Cabinet = staff, the club type, and the anime / manga / characters the club is related to (MAL's sidebar),
// plus a way to report the club. Staff and relations open in-app.
@Composable private fun ClubCabinetSection(
    club: MalClub, loading: Boolean, onOpenUser: (String, String?) -> Unit,
    onOpenTitle: (Int, MediaType) -> Unit, onOpenCharacter: (Int) -> Unit, onReport: () -> Unit,
) {
    val c = LocalKikoColors.current
    Column {
        ClubSectionTitle("Staff")
        when {
            loading && club.staff.isEmpty() -> KikoSectionLoading()
            club.staff.isEmpty() -> Text("No staff listed for this club.", color = c.muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp), textAlign = TextAlign.Center)
            else -> club.staff.forEachIndexed { index, staff ->
                ClubTonalRow(index, club.staff.size, onClick = { onOpenUser(staff.username, null) }) {
                    ClubAvatar(staff.username, "", 38.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(staff.username.ifBlank { "Unknown" }, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.ink)
                        if (staff.role.isNotBlank()) Text(staff.role, color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 1.dp))
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = c.muted)
                }
            }
        }
        if (club.access.isNotBlank() || club.typeNote.isNotBlank()) {
            ClubSectionTitle("Club type")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(kikoCorner(24.dp))).background(c.surfaceContainerHigh).padding(horizontal = 18.dp, vertical = 14.dp)) {
                if (club.access.isNotBlank()) Text("${club.access} club", color = c.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                if (club.typeNote.isNotBlank()) Text(club.typeNote, color = c.muted, fontSize = 13.sp, modifier = Modifier.padding(top = if (club.access.isNotBlank()) 4.dp else 0.dp))
            }
        }
        if (club.relations.anime.isNotEmpty()) {
            ClubSectionTitle("Related anime")
            club.relations.anime.forEachIndexed { index, rel -> ClubRelationRow(rel, index, club.relations.anime.size) { onOpenTitle(rel.id, MediaType.Anime) } }
        }
        if (club.relations.manga.isNotEmpty()) {
            ClubSectionTitle("Related manga")
            club.relations.manga.forEachIndexed { index, rel -> ClubRelationRow(rel, index, club.relations.manga.size) { onOpenTitle(rel.id, MediaType.Manga) } }
        }
        if (club.relations.characters.isNotEmpty()) {
            ClubSectionTitle("Related characters")
            club.relations.characters.forEachIndexed { index, rel -> ClubRelationRow(rel, index, club.relations.characters.size) { onOpenCharacter(rel.id) } }
        }
        TextButton(onClick = onReport, colors = ButtonDefaults.textButtonColors(contentColor = c.muted), modifier = Modifier.padding(top = 12.dp)) {
            Icon(Icons.Rounded.Flag, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(8.dp)); Text("Report club")
        }
    }
}

@Composable private fun ClubRelationRow(rel: ClubRelation, index: Int, count: Int, onClick: () -> Unit) {
    val c = LocalKikoColors.current
    ClubTonalRow(index, count, onClick = onClick) {
        Text(rel.name.ifBlank { "Untitled" }, color = c.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, null, tint = c.muted)
    }
}

// Paginated member list (36 a page, like the site). A tap opens the member's profile in the app.
@Composable private fun ClubMembersSection(clubId: Int, onOpenUser: (String, String?) -> Unit) {
    val c = LocalKikoColors.current
    val api = remember { ClubsApi() }
    var members by remember(clubId) { mutableStateOf<List<ClubMember>>(emptyList()) }
    var page by remember(clubId) { mutableStateOf(1) }
    var hasMore by remember(clubId) { mutableStateOf(false) }
    var loading by remember(clubId) { mutableStateOf(true) }
    var loadingMore by remember(clubId) { mutableStateOf(false) }
    var error by remember(clubId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(clubId) { mutableStateOf(0) }
    LaunchedEffect(clubId, reloadKey) {
        loading = true; error = null
        runCatching { api.fetchMembers(clubId, 1) }
            .onSuccess { members = it.items; hasMore = it.hasMore; page = 1 }
            .onFailure { error = it.message ?: "Could not load members" }
        loading = false
    }
    // Fetch the next page
    LaunchedEffect(loadingMore) {
        if (loadingMore) {
            val next = page + 1
            runCatching { api.fetchMembers(clubId, next) }
                .onSuccess { result ->
                    val seen = members.map { it.username }.toSet()
                    members = members + result.items.filter { it.username !in seen }; hasMore = result.hasMore; page = next
                }
                .onFailure { hasMore = false }
            loadingMore = false
        }
    }
    Column {
        when {
            loading -> KikoSectionLoading()
            error != null -> KikoErrorState(error!!, onRetry = { reloadKey++ })
            members.isEmpty() -> Text("No members listed for this club.", color = c.muted, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 30.dp), textAlign = TextAlign.Center)
            else -> {
                members.forEachIndexed { index, member ->
                    ClubTonalRow(index, members.size, onClick = { onOpenUser(member.username, member.image.ifBlank { null }) }) {
                        ClubAvatar(member.username, member.image, 38.dp)
                        Text(member.username.ifBlank { "Unknown" }, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = c.ink, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        Icon(Icons.Rounded.ChevronRight, null, tint = c.muted)
                    }
                }
                if (hasMore) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        if (loadingMore) KikoLoadingIndicator(color = c.primary, size = 28.dp)
                        else TextButton(onClick = { loadingMore = true }, colors = ButtonDefaults.textButtonColors(contentColor = c.primary)) { Text("Load more") }
                    }
                }
            }
        }
    }
}
// Comment box at the top of the Couch for club members. Posts to MAL, then the Couch reloads.
@Composable private fun ClubCommentBox(clubId: Int, onPosted: () -> Unit) {
    val c = LocalKikoColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by rememberSaveable(clubId) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp).clip(RoundedCornerShape(kikoCorner(20.dp))).background(c.surfaceContainerHigh).padding(12.dp)) {
        TextField(
            value = text, onValueChange = { text = it }, minLines = 2, maxLines = 6, placeholder = { Text("Say something to the club") },
            shape = RoundedCornerShape(kikoCorner(14.dp)), colors = settingsFieldColors(c), modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                busy = true
                scope.launch {
                    runCatching { MalSocialApi(context).postClubComment(clubId, text.trim()) }
                        .onSuccess { text = ""; Toast.makeText(context, "Comment posted", Toast.LENGTH_SHORT).show(); busy = false; onPosted() }
                        .onFailure {
                            if (it is kotlinx.coroutines.CancellationException) throw it
                            Toast.makeText(context, if (it is MalSessionExpired) "Your MAL login expired. Reconnect from Profile and try again." else it.message ?: "That didn't work", Toast.LENGTH_LONG).show()
                            busy = false
                        }
                }
            },
            enabled = !busy && text.isNotBlank(), shape = kikoPillShape(), modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary), contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
        ) { if (busy) KikoLoadingIndicator(color = c.onPrimary, size = 18.dp) else Text("Post", fontWeight = FontWeight.Medium) }
    }
}