@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kiko.tracker.viewmodel

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Deferred
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.Stable
import com.kiko.tracker.data.api.AiringInfo
import com.kiko.tracker.data.api.AniListApi
import com.kiko.tracker.data.api.AnimeForumFilter
import com.kiko.tracker.data.api.ClubCategory
import com.kiko.tracker.data.api.ClubSort
import com.kiko.tracker.data.api.ClubsPage
import com.kiko.tracker.data.api.ForumBoard
import com.kiko.tracker.data.api.ForumCategory
import com.kiko.tracker.data.api.ForumSubboard
import com.kiko.tracker.data.api.ForumTopic
import com.kiko.tracker.data.api.MalAboutMe
import com.kiko.tracker.data.api.MalApi
import com.kiko.tracker.data.api.MalCharacterApi
import com.kiko.tracker.data.api.MalClub
import com.kiko.tracker.data.api.MalCompanyApi
import com.kiko.tracker.data.api.MalDetailScrapeApi
import com.kiko.tracker.data.api.MalFavoriteEntry
import com.kiko.tracker.data.api.MalFavorites
import com.kiko.tracker.data.api.MalFriend
import com.kiko.tracker.data.api.MalFriendApi
import com.kiko.tracker.data.api.MalNotification
import com.kiko.tracker.data.api.NotificationCategory
import com.kiko.tracker.data.api.FriendRelation
import com.kiko.tracker.data.api.FriendRequestInfo
import com.kiko.tracker.data.api.MalFriendProfile
import com.kiko.tracker.data.api.MalGenreApi
import com.kiko.tracker.data.api.MalGenreLookup
import com.kiko.tracker.data.api.MalHistoryEntry
import com.kiko.tracker.data.api.MalHistoryScrapeApi
import com.kiko.tracker.data.api.MalPeopleApi
import com.kiko.tracker.data.api.MalProfile
import com.kiko.tracker.data.api.MalProfileScrapeApi
import com.kiko.tracker.data.api.MalSessionCookie
import com.kiko.tracker.data.api.MalSessionExpired
import com.kiko.tracker.data.api.MalUserApi
import com.kiko.tracker.data.api.FavoriteApi
import com.kiko.tracker.data.api.FavoriteKind
import com.kiko.tracker.data.api.GenreTrend
import com.kiko.tracker.data.api.GenreTrendSnapshot
import com.kiko.tracker.data.api.HomeGenreTrends
import com.kiko.tracker.data.api.FavoriteToggleFailed
import com.kiko.tracker.data.api.NewsSnapshot
import com.kiko.tracker.data.api.RecommendedEntry
import com.kiko.tracker.data.api.StackBrowseKind
import com.kiko.tracker.data.api.StackDetail
import com.kiko.tracker.data.api.StackSummary
import com.kiko.tracker.data.api.StackTitleEntry
import com.kiko.tracker.data.api.StacksApi
import com.kiko.tracker.data.model.TrailerEntry
import com.kiko.tracker.data.api.StacksRestackApi
import com.kiko.tracker.data.api.StacksSavedTab
import com.kiko.tracker.data.api.TenraiApi
import com.kiko.tracker.data.model.CharacterDetail
import com.kiko.tracker.data.model.CharacterEntry
import com.kiko.tracker.data.model.CharacterSummary
import com.kiko.tracker.data.model.ColorSource
import com.kiko.tracker.data.model.CommunityTab
import com.kiko.tracker.data.model.CompanyDetail
import com.kiko.tracker.data.model.CompanyNews
import com.kiko.tracker.data.model.CompanySummary
import com.kiko.tracker.data.model.Destination
import com.kiko.tracker.data.model.DiscoverFilters
import com.kiko.tracker.data.model.DiscoverMode
import com.kiko.tracker.data.model.DiscoverSort
import com.kiko.tracker.data.model.FeaturedArticleEntry
import com.kiko.tracker.data.model.FeaturedTag
import com.kiko.tracker.data.model.ForumMode
import com.kiko.tracker.data.model.ListSort
import com.kiko.tracker.data.model.GridColumns
import com.kiko.tracker.data.model.ListViewMode
import com.kiko.tracker.data.model.MediaItem
import com.kiko.tracker.data.model.MediaType
import com.kiko.tracker.data.model.PaletteStyle
import com.kiko.tracker.data.model.PersonDetail
import com.kiko.tracker.data.model.PersonSummary
import com.kiko.tracker.data.model.RankingSort
import com.kiko.tracker.data.model.RelatedEntry
import com.kiko.tracker.data.model.RelationEdge
import com.kiko.tracker.data.model.RelationGraphData
import com.kiko.tracker.data.model.graphKey
import com.kiko.tracker.data.model.ReviewEntry
import com.kiko.tracker.data.model.ReviewListState
import com.kiko.tracker.data.model.ReviewPage
import com.kiko.tracker.data.model.ReviewQuery
import com.kiko.tracker.data.model.ScoreStats
import com.kiko.tracker.data.model.SeasonName
import com.kiko.tracker.data.model.SeasonalSort
import com.kiko.tracker.data.model.StatusDistribution
import com.kiko.tracker.data.model.ThemeMode
import com.kiko.tracker.data.model.TitleLanguage
import com.kiko.tracker.data.model.UserSearchFilters
import com.kiko.tracker.data.model.UserSummary
import com.kiko.tracker.data.model.WatchStatus
import com.kiko.tracker.data.model.currentSeasonName
import com.kiko.tracker.data.model.malStatusCode
import com.kiko.tracker.data.model.malTypeCode
import com.kiko.tracker.data.model.matches
import com.kiko.tracker.data.model.nowIso
import com.kiko.tracker.data.model.nsfwFiltered
import com.kiko.tracker.data.model.sortedForDiscover
import com.kiko.tracker.ui.screens.malIdFromFavoriteUrl
import com.kiko.tracker.ui.screens.normalizeFilterForType
import com.kiko.tracker.ui.screens.sortedWithListSort
import com.kiko.tracker.ui.theme.parseHexColor
import com.kiko.tracker.util.AppUpdateChecker
import com.kiko.tracker.util.AppUpdateInfo
import com.kiko.tracker.util.MalNotificationTracker
import com.kiko.tracker.util.cancelMalNotification
import com.kiko.tracker.util.postMalNotifications
import com.kiko.tracker.util.settingsPrefs

// @Stable, not @Immutable: this
// mutableStateOf), but it's always
// out once by viewModel()
// snapshot system, so reads
// regardless. What @Stable buys
// composables several layers deep
// annotation the Compose compiler
// behaves this way —
// `vm: LibraryViewModel` as a
// parameter, even when nothing
// scrolling grid of cards
// change (e.g. a snackbar
// just the composables that
@Stable
class LibraryViewModel : ViewModel() {
    // No longer used by
    // (MalGenreApi) scrapes MAL's own
    // 50-row page size of
    // Kept only in case
    private val TENRAI_SEARCH_PAGE_LIMIT = 10
    // Start with empty list
    var items by mutableStateOf(emptyList<MediaItem>()); private set
    // O(1) library lookup by
    // results against the user's
    // a full linear scan
    // 20-50 item page against
    // derivedStateOf caches this and
    private val itemsByKey: Map<Pair<String, MediaType>, MediaItem> by derivedStateOf {
        items.associateBy { it.id to it.type }
    }
    // Live "is this tracked,
    // own list (search/discover/seasonal/ranking results)
    // on every call, so
    // of only after the
    fun trackedStatus(item: MediaItem): WatchStatus? = itemsByKey[item.id to item.type]?.status
    fun trackedStatus(id: String, type: MediaType): WatchStatus? = itemsByKey[id to type]?.status
    var destination by mutableStateOf(Destination.Home)
    // Applies Settings > Default tab once per ViewModel (rotation keeps the VM, so it won't yank the user back).
    private var startTabApplied = false
    fun applyStartTab(context: Context) {
        if (startTabApplied) return
        startTabApplied = true
        com.kiko.tracker.data.model.StartTabPrefs.ensureLoaded(context)
        destination = com.kiko.tracker.data.model.StartTabPrefs.tab
    }
    // Avatar popup menu (profile/settings),
    // that avatar's on-screen bounds
    // itself, so the popup
    // was opened from.
    var profileDrawerOpen by mutableStateOf(false)
    var profileMenuAnchor by mutableStateOf<Rect?>(null)
    var signedIn by mutableStateOf(false); var loading by mutableStateOf(false); var error by mutableStateOf<String?>(null)
    // Why the last MAL list load failed; My List shows it as a full-page error with Retry instead of a dialog.
    var libraryError by mutableStateOf<String?>(null)
    // Whether the initial signed-in
    // itself defaults to false
    // and genuinely signed out"
    // "Please sign in" prompt)
    // on every cold start,
    // LaunchedEffect that calls load()
    // authChecked too so nothing
    var authChecked by mutableStateOf(false); private set
    var themeMode by mutableStateOf(ThemeMode.System)
    var colorSource by mutableStateOf(ColorSource.AppDefault); private set
    var paletteStyle by mutableStateOf(PaletteStyle.TonalSpot); private set
    var customColorHex by mutableStateOf("2E51A2"); private set
    var titleLanguage by mutableStateOf(TitleLanguage.Romaji)
    var listFilter by mutableStateOf("All")
    // Hoisted scroll state
    var listTypeTab by mutableStateOf(MediaType.Anime); private set
    var listSort by mutableStateOf(ListSort.Title); private set
    var listSortReversed by mutableStateOf(false); private set
    var listViewMode by mutableStateOf(ListViewMode.List); private set
    var listScrollIndex by mutableStateOf(0); private set
    var listScrollOffset by mutableStateOf(0); private set
    fun saveListScroll(index: Int, offset: Int) { listScrollIndex = index; listScrollOffset = offset }
    // Discover results scroll
    var discoverScrollIndex by mutableStateOf(0); private set
    var discoverScrollOffset by mutableStateOf(0); private set
    fun saveDiscoverScroll(index: Int, offset: Int) { discoverScrollIndex = index; discoverScrollOffset = offset }
    // Home tab scroll —
    // all, so opening a
    // scratch at the top,
    // above was already added
    var homeScrollIndex by mutableStateOf(0); private set
    var homeScrollOffset by mutableStateOf(0); private set
    fun saveHomeScroll(index: Int, offset: Int) { homeScrollIndex = index; homeScrollOffset = offset }
    // Discover landing/browse tab scroll
    // which is the search-results
    var discoverBrowseScrollIndex by mutableStateOf(0); private set
    var discoverBrowseScrollOffset by mutableStateOf(0); private set
    fun saveDiscoverBrowseScroll(index: Int, offset: Int) { discoverBrowseScrollIndex = index; discoverBrowseScrollOffset = offset }
    // Dedicated search page (Play Store style). It is an overlay on top of whatever Discover is already
    // showing - the landing page (Browse) or a results page (Results) - rather than a mode of its own,
    // so closing it always lands you back exactly where you were: on the results if there were any,
    // otherwise on the landing page.
    var discoverSearchPageOpen by mutableStateOf(false); private set
    // Text the search page starts with: the current query when it's opened from a results page,
    // blank when it's opened from the landing page.
    var discoverSearchDraft by mutableStateOf(""); private set
    fun closeDiscoverSearchPage() { discoverSearchPageOpen = false }
    // Tick/consumed-tick pair for jumping straight into the Advanced filters sheet with its Genre
    // section pre-expanded — used by Home's "Top Genres" -> "Discover"
    // link, which wants Search & Discover open on the filter sheet rather
    // than a blank results list.
    var discoverFilterSheetTick by mutableStateOf(0); private set
    var discoverFilterSheetConsumedTick by mutableStateOf(0); private set
    fun requestDiscoverFilterSheet() { discoverFilterSheetTick++ }
    fun consumeDiscoverFilterSheet() { discoverFilterSheetConsumedTick = discoverFilterSheetTick }
    // Opens the search page (recent searches while the field is empty, title suggestions once you type).
    // [prefill] overrides the starting text; by default it's the query of the results currently shown.
    fun openDiscoverSearch(context: Context, prefill: String? = null) {
        discoverSearchDraft = prefill ?: if (discoverMode == DiscoverMode.Results) discoverQuery else ""
        discoverSearchPageOpen = true
    }
    // Clubs tab state —
    // Discover results above: query,
    // live here instead of
    // torn down when the
    var clubsQuery by mutableStateOf(""); private set
    // Sort + category of the club list (MAL's header sort links and category dropdown); kept here so they survive
    // switching Community tabs like the query does. The category only applies to searches.
    var clubsSort by mutableStateOf(ClubSort.LastComment); private set
    var clubsCategory by mutableStateOf(ClubCategory.All); private set
    fun setClubsFilter(sort: ClubSort, category: ClubCategory) { clubsSort = sort; clubsCategory = category }
    var clubsList by mutableStateOf<List<MalClub>>(emptyList()); private set
    var clubsPage by mutableStateOf(1); private set
    var clubsHasMore by mutableStateOf(false); private set
    var clubsVisibleCount by mutableStateOf(10); private set
    var clubsScrollIndex by mutableStateOf(0); private set
    var clubsScrollOffset by mutableStateOf(0); private set
    fun saveClubsScroll(index: Int, offset: Int) { clubsScrollIndex = index; clubsScrollOffset = offset }
    fun setClubsResults(query: String, page: ClubsPage) {
        clubsQuery = query; clubsList = page.items; clubsPage = 1; clubsHasMore = page.hasMore
        clubsVisibleCount = 10; clubsScrollIndex = 0; clubsScrollOffset = 0
    }
    fun appendClubsResults(page: ClubsPage, pageNumber: Int) { clubsList = clubsList + page.items; clubsHasMore = page.hasMore; clubsPage = pageNumber }
    fun revealMoreClubs(count: Int) { clubsVisibleCount = count }
    // Per-title detail scroll —
    // anime and manga ids
    private val detailScrollPositions = mutableMapOf<Pair<String, MediaType>, Pair<Int, Int>>()
    fun getDetailScroll(id: String, type: MediaType) = detailScrollPositions[id to type] ?: (0 to 0)
    fun saveDetailScroll(id: String, type: MediaType, index: Int, offset: Int) { detailScrollPositions[id to type] = index to offset }
    // Which detail tab (0=Info, 1=Casts, 2=Related, 3=Stats, 4=Forum) was open, so the saved scroll
    // offset above is restored against the same tab content.
    private val detailTabPositions = mutableMapOf<Pair<String, MediaType>, Int>()
    fun getDetailTab(id: String, type: MediaType) = detailTabPositions[id to type] ?: 0
    fun saveDetailTab(id: String, type: MediaType, tab: Int) { detailTabPositions[id to type] = tab }
    // Per-title cache for every
    // recommended, status distribution, characters/staff,
    // since anime and manga
    // means hopping from a
    // refire any network calls
    // recommended chain reads from
    // way out of the
    private data class DetailCache(
        var resolvedItem: MediaItem? = null,
        var related: List<RelatedEntry>? = null,
        var openingThemes: List<String>? = null,
        var endingThemes: List<String>? = null,
        var covers: List<String>? = null,
        var recommended: List<RecommendedEntry>? = null,
        var statusDistribution: StatusDistribution? = null,
        var characters: List<CharacterEntry>? = null,
        var reviews: List<ReviewEntry>? = null,
        // What the full Reviews page was last showing (query + every page loaded so far), so reopening it from a
        // single review lands back on it. Starts as the same first page the Detail row loads.
        var reviewListState: ReviewListState? = null,
        var scoreStats: ScoreStats? = null,
        var stacks: List<StackSummary>? = null,
        // Recent News / Recent
        // Interest Stacks preview —
        // ensureDetailFetched scrape as related/recommended
        // network round trip.
        var news: List<CompanyNews>? = null,
        var forumDiscussion: List<ForumTopic>? = null,
        // Full per-title /forum listing behind the "See more"
        // sheet, keyed by which of MAL's own All/Episodes/Other
        // tabs it was fetched for — separate from forumDiscussion
        // above (that's just this same page's 2-item preview).
        var forumDiscussionList: MutableMap<AnimeForumFilter, List<ForumTopic>> = mutableMapOf(),
        var featuredArticles: List<FeaturedArticleEntry>? = null,
        // "Available At" links —
        // forumDiscussion/featuredArticles above, just reading
        var links: List<Pair<String, String>>? = null,
        // Favorites count (Statistics sidebar) — nullable so "not yet
        // fetched" is distinguishable from a genuine 0, same reasoning
        // as the other scrape-only fields above.
        var favorites: Int? = null,
        // Trailers row — its own scrape of the /video subpage (see loadMediaTrailers), so it
        // isn't tied to ensureDetailFetched. Nullable so "not fetched yet" differs from "none".
        var trailers: List<TrailerEntry>? = null,
        var relatedScroll: Pair<Int, Int> = 0 to 0,
        var recommendedScroll: Pair<Int, Int> = 0 to 0,
        var charactersScroll: Pair<Int, Int> = 0 to 0,
        var reviewsRowScroll: Pair<Int, Int> = 0 to 0,
        // Separate from reviewsRowScroll above:
        // this is the vertical
        // list inside the "See
        // more" sheet, a different
        // scroll container entirely from
        // the horizontal row on
        // the page itself. Plain
        // pixel offset (not index/offset)
        // since that sheet scrolls
        // as one Column, not
        // a LazyColumn.
        var reviewListScroll: Int = 0,
    )
    private val detailCaches = mutableMapOf<Pair<String, MediaType>, DetailCache>()
    private fun detailCache(id: String, type: MediaType) = detailCaches.getOrPut(id to type) { DetailCache() }
    // Read-only look at whatever's
    // entry if there's nothing
    // uses this to seed
    // instead of always starting
    // LaunchedEffect to catch up
    // Reviews page (or any
    // flash the loading skeleton
    data class DetailCacheSnapshot(
        val related: List<RelatedEntry>?,
        val openingThemes: List<String>?,
        val endingThemes: List<String>?,
        val covers: List<String>?,
        val recommended: List<RecommendedEntry>?,
        val statusDistribution: StatusDistribution?,
        val characters: List<CharacterEntry>?,
        val reviews: List<ReviewEntry>?,
        val stacks: List<StackSummary>?,
        val news: List<CompanyNews>?,
        val forumDiscussion: List<ForumTopic>?,
        val featuredArticles: List<FeaturedArticleEntry>?,
        val links: List<Pair<String, String>>?,
        val favorites: Int?,
        val trailers: List<TrailerEntry>?,
    )
    fun peekDetailCache(id: String, type: MediaType): DetailCacheSnapshot? = detailCaches[id to type]?.let {
        DetailCacheSnapshot(it.related, it.openingThemes, it.endingThemes, it.covers, it.recommended, it.statusDistribution, it.characters, it.reviews, it.stacks, it.news, it.forumDiscussion, it.featuredArticles, it.links, it.favorites, it.trailers)
    }
    // Drops every cached detail
    // call this once the
    // every single step back
    // opened from outside any
    fun clearDetailCache() { detailCaches.clear(); detailScrollPositions.clear(); detailTabPositions.clear() }
    // Drops the cache +
    // stepping back past that
    // in Navigation.kt), so a
    // leave stale cached data/position
    // backed out of.
    fun forgetDetailPage(id: String, type: MediaType) { detailCaches.remove(id to type); detailScrollPositions.remove(id to type); detailTabPositions.remove(id to type) }
    // Scroll position for the
    // page — separate from
    // page's own vertical scroll.
    // either row and coming
    // default scroll state doesn't
    // rebuilt on every related/recommended
    fun getRelatedRowScroll(id: String, type: MediaType) = detailCache(id, type).relatedScroll
    fun saveRelatedRowScroll(id: String, type: MediaType, index: Int, offset: Int) { detailCache(id, type).relatedScroll = index to offset }
    fun getRecommendedRowScroll(id: String, type: MediaType) = detailCache(id, type).recommendedScroll
    fun saveRecommendedRowScroll(id: String, type: MediaType, index: Int, offset: Int) { detailCache(id, type).recommendedScroll = index to offset }
    // Same idea for the
    // row (see onOpenCharacter) and
    // that hop tears DetailScreen
    // recommended hops above.
    fun getCharactersRowScroll(id: String, type: MediaType) = detailCache(id, type).charactersScroll
    fun saveCharactersRowScroll(id: String, type: MediaType, index: Int, offset: Int) { detailCache(id, type).charactersScroll = index to offset }
    // Same idea for the
    // Reviews row on the
    // page itself.
    fun getReviewsRowScroll(id: String, type: MediaType) = detailCache(id, type).reviewsRowScroll
    fun saveReviewsRowScroll(id: String, type: MediaType, index: Int, offset: Int) { detailCache(id, type).reviewsRowScroll = index to offset }
    // The vertical list inside
    // the "See more" reviews
    // sheet — kept separate
    // from the row above
    // (different LazyList) and read
    // back even after the
    // sheet is torn down
    // by opening a single
    // review's full page on
    // top of it, so
    // backing out of that
    // restores the sheet exactly
    // where the user left it.
    fun getReviewListScroll(id: String, type: MediaType) = detailCache(id, type).reviewListScroll
    fun saveReviewListScroll(id: String, type: MediaType, offset: Int) { detailCache(id, type).reviewListScroll = offset }
    // Same idea for a
    // coming back from an
    private val stackDetailScrollPositions = mutableMapOf<Int, Pair<Int, Int>>()
    fun getStackDetailScroll(stackId: Int) = stackDetailScrollPositions[stackId] ?: (0 to 0)
    fun saveStackDetailScroll(stackId: Int, index: Int, offset: Int) { stackDetailScrollPositions[stackId] = index to offset }
    // Same idea for a friend's anime/manga list (FriendListScreen) — keyed
    // on username/type/status since each status tab is its own swipeable
    // page with its own scroll position. Needed for the same reason as
    // the other scroll caches above: FriendListScreen is torn down (not
    // just backgrounded) whenever the user opens a title from it, so a
    // plain rememberLazyListState/rememberLazyGridState resets to the top
    // instead of restoring where they left off.
    private val friendListScrollPositions = mutableMapOf<String, Pair<Int, Int>>()
    private fun friendListScrollKey(username: String, type: MediaType, status: WatchStatus?) = "$username|$type|$status"
    fun getFriendListScroll(username: String, type: MediaType, status: WatchStatus?) = friendListScrollPositions[friendListScrollKey(username, type, status)] ?: (0 to 0)
    fun saveFriendListScroll(username: String, type: MediaType, status: WatchStatus?, index: Int, offset: Int) { friendListScrollPositions[friendListScrollKey(username, type, status)] = index to offset }
    // A stack's fetched entries,
    // opening an entry from
    // re-show a spinner for)
    // Compose recomposes StackDetailScreen when
    // user leaves the Interest
    private val stackDetailCache = mutableStateMapOf<Int, StackDetail>()
    private val stackDetailFailedIds = mutableStateMapOf<Int, Boolean>()
    fun getCachedStackDetail(stackId: Int): StackDetail? = stackDetailCache[stackId]
    fun stackDetailLoadFailed(stackId: Int): Boolean = stackDetailFailedIds[stackId] == true
    fun loadStackDetail(stackId: Int) {
        if (stackDetailCache.containsKey(stackId) || stackDetailFailedIds[stackId] == true) return
        viewModelScope.launch {
            val fetched = runCatching { StacksApi().detail(stackId) }.getOrNull()
            if (fetched != null) stackDetailCache[stackId] = fetched else stackDetailFailedIds[stackId] = true
        }
    }
    // Drops every cached stack's
    // flow is left (not
    // doesn't grow unbounded and
    fun clearStackDetailCache() { stackDetailCache.clear(); stackDetailFailedIds.clear(); stackCoverCache.clear(); stackCoverInFlight.clear() }
    // Cover thumbnails for a
    // Those summaries almost never
    // which has to fetch
    // it) — every row
    // into view, so a
    // scrolling back to a
    // the result outside that
    // once per stack for
    // stackDetailCache above), reuses stackDetailCache
    // detail was already loaded
    // referencing the same stack
    // firing overlapping requests for
    private val stackCoverCache = mutableStateMapOf<Int, List<String>>()
    private val stackCoverInFlight = mutableSetOf<Int>()
    fun getCachedStackCovers(stackId: Int): List<String>? = stackCoverCache[stackId]
    // onLoaded is optional — StackListRow/SpotlightStackCard etc. just read
    // stackCoverCache back reactively via getCachedStackCovers instead. It's
    // for callback-based callers like DetailScreenActions.onLoadStackCovers,
    // which don't hold a `vm` reference to re-read the cache from.
    fun loadStackCovers(stackId: Int, onLoaded: (List<String>) -> Unit = {}) {
        stackCoverCache[stackId]?.let { onLoaded(it); return }
        if (stackId in stackCoverInFlight) return
        stackDetailCache[stackId]?.let { detail ->
            val covers = detail.entries.mapNotNull { it.cover.takeIf(String::isNotBlank) }.take(3)
            stackCoverCache[stackId] = covers
            onLoaded(covers)
            return
        }
        stackCoverInFlight += stackId
        viewModelScope.launch {
            val covers = runCatching { StacksApi().topCovers(stackId) }.getOrElse { emptyList() }
            stackCoverCache[stackId] = covers
            stackCoverInFlight -= stackId
            onLoaded(covers)
        }
    }
    // Home's "Trending Genres" row: the genres (and a few themes) with the most going on among the anime airing
    // right now, ranked by AniList's trending order (see HomeGenreTrends). Each card carries how many titles of
    // it are airing and a few cover candidates; the cover shown rotates once a day (homeGenreCovers). Refreshed
    // once per calendar week: the last snapshot is kept on disk and shown right away, even a stale one, while a
    // new week's is fetched in the background; a failed fetch just keeps what was there.
    var homeTopGenres by mutableStateOf<List<String>>(emptyList()); private set
    var homeTopThemes by mutableStateOf<Set<String>>(emptySet()); private set
    private var homeGenreTrends by mutableStateOf<List<GenreTrend>>(emptyList())
    private var homeGenreTrendsKey: String? = null
    private var homeTopGenresLoading = false
    fun homeGenreAiringCount(name: String): Int = homeGenreTrends.firstOrNull { it.name == name }?.airingCount ?: 0
    fun homeGenreCovers(epochDay: Long): Map<String, String> = HomeGenreTrends.pickCovers(homeGenreTrends, epochDay)
    private fun applyHomeGenreSnapshot(s: GenreTrendSnapshot) {
        homeGenreTrendsKey = s.weekKey
        homeGenreTrends = s.entries
        homeTopThemes = s.entries.filter { it.isTheme }.map { it.name }.toSet()
        homeTopGenres = s.entries.map { it.name }
    }
    fun loadHomeTopGenres(context: Context) {
        if (homeTopGenresLoading) return
        val prefs = settingsPrefs(context)
        if (homeTopGenres.isEmpty()) {
            prefs.getString("home_genre_trends", null)?.let { HomeGenreTrends.decode(it) }?.let { applyHomeGenreSnapshot(it) }
        }
        val wanted = HomeGenreTrends.weekKey(nsfwEnabled)
        if (homeGenreTrendsKey == wanted) return
        homeTopGenresLoading = true
        viewModelScope.launch {
            val fresh = runCatching { HomeGenreTrends.fetch(context, nsfwEnabled) }.getOrNull()
            homeTopGenresLoading = false
            if (fresh != null) {
                applyHomeGenreSnapshot(fresh)
                prefs.edit().putString("home_genre_trends", HomeGenreTrends.encode(fresh)).apply()
            }
        }
    }
    // AniList's confirmed nextAiringEpisode for
    // overrides MediaItem.nextEpisodeNumber()'s date-math guess
    // AniList has an answer,
    // skipped week still counts
    // is a resolved "AniList
    // the date-math label in
    // recomposition. Never persisted or
    // lookup, not something that
    private val airingCache = mutableStateMapOf<String, AiringInfo?>()
    private val airingInFlight = mutableSetOf<String>()
    fun getCachedAiring(malId: String): AiringInfo? = airingCache[malId]
    fun loadAiringEpisode(item: MediaItem) {
        val malId = item.id.toIntOrNull() ?: return
        if (item.id in airingCache || item.id in airingInFlight) return
        airingInFlight += item.id
        viewModelScope.launch {
            airingCache[item.id] = runCatching { AniListApi().nextAiringEpisode(malId) }.getOrNull()
            airingInFlight -= item.id
        }
    }

    // Batch version of loadAiringEpisode: ONE AniList request for every airing anime in `items`
    // instead of one per row as it scrolls into view. Results land in airingCache via a single
    // putAll, so visible rows recompose once instead of once per lookup. On failure nothing is
    // cached, so the per-row loadAiringEpisode still works as a fallback.
    fun prefetchAiring(items: List<MediaItem>) {
        val ids = items.asSequence()
            .filter { it.type == MediaType.Anime && it.airStatus.equals("Currently Airing", ignoreCase = true) }
            .map { it.id }
            .distinct()
            .filter { it !in airingCache && it !in airingInFlight }
            .toList()
        if (ids.isEmpty()) return
        airingInFlight.addAll(ids)
        viewModelScope.launch {
            try {
                val byMalId = AniListApi().nextAiringEpisodes(ids.mapNotNull { it.toIntOrNull() })
                airingCache.putAll(ids.associateWith { id -> id.toIntOrNull()?.let { byMalId[it] } })
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // leave uncached
            } finally {
                airingInFlight.removeAll(ids.toSet())
            }
        }
    }

    // Reset scroll on sort
    fun selectListTypeTab(context: Context, t: MediaType) { listTypeTab = t; listScrollIndex = 0; listScrollOffset = 0; settingsPrefs(context).edit().putString("list_type_tab", t.name).apply() }
    fun loadListTypeTab(context: Context) { listTypeTab = runCatching { MediaType.valueOf(settingsPrefs(context).getString("list_type_tab", MediaType.Anime.name)!!) }.getOrDefault(MediaType.Anime) }
    // Which sub-section (Forums/Clubs) the
    var communityTab by mutableStateOf(CommunityTab.Forums); private set
    fun selectCommunityTab(context: Context, t: CommunityTab) { communityTab = t; settingsPrefs(context).edit().putString("community_tab", t.name).apply() }
    fun loadCommunityTab(context: Context) { communityTab = runCatching { CommunityTab.valueOf(settingsPrefs(context).getString("community_tab", CommunityTab.Forums.name)!!) }.getOrDefault(CommunityTab.Forums) }
    fun setListSort(context: Context, sort: ListSort, reversed: Boolean = false) { listSort = sort; listSortReversed = reversed; listScrollIndex = 0; listScrollOffset = 0; settingsPrefs(context).edit().putString("list_sort", sort.name).putBoolean("list_sort_reversed", reversed).apply() }
    fun loadListSort(context: Context) { listSort = runCatching { ListSort.valueOf(settingsPrefs(context).getString("list_sort", ListSort.Title.name)!!) }.getOrDefault(ListSort.Title); listSortReversed = settingsPrefs(context).getBoolean("list_sort_reversed", false) }
    fun setListViewMode(context: Context, mode: ListViewMode) { listViewMode = mode; settingsPrefs(context).edit().putString("list_view_mode", mode.name).apply() }
    fun loadListViewMode(context: Context) { listViewMode = runCatching { ListViewMode.valueOf(settingsPrefs(context).getString("list_view_mode", ListViewMode.List.name)!!) }.getOrDefault(ListViewMode.List) }
    // Grid layout column count (Settings > Grid columns).
    var gridColumns by mutableStateOf(GridColumns.Dynamic); private set
    fun setGridColumns(context: Context, value: GridColumns) { gridColumns = value; settingsPrefs(context).edit().putString("grid_columns", value.name).apply() }
    fun loadGridColumns(context: Context) { gridColumns = runCatching { GridColumns.valueOf(settingsPrefs(context).getString("grid_columns", GridColumns.Dynamic.name)!!) }.getOrDefault(GridColumns.Dynamic) }
    // Score distribution drill-down view
    // switching one screen's list/grid
    var scoreFilterViewMode by mutableStateOf(ListViewMode.List); private set
    fun setScoreFilterViewMode(context: Context, mode: ListViewMode) { scoreFilterViewMode = mode; settingsPrefs(context).edit().putString("score_filter_view_mode", mode.name).apply() }
    fun loadScoreFilterViewMode(context: Context) { scoreFilterViewMode = runCatching { ListViewMode.valueOf(settingsPrefs(context).getString("score_filter_view_mode", ListViewMode.List.name)!!) }.getOrDefault(ListViewMode.List) }
    // Score distribution drill-down sort
    // changing one screen's sort
    var scoreFilterSort by mutableStateOf(ListSort.Score); private set
    var scoreFilterSortReversed by mutableStateOf(false); private set
    fun setScoreFilterSort(context: Context, sort: ListSort, reversed: Boolean = false) { scoreFilterSort = sort; scoreFilterSortReversed = reversed; settingsPrefs(context).edit().putString("score_filter_sort", sort.name).putBoolean("score_filter_sort_reversed", reversed).apply() }
    fun loadScoreFilterSort(context: Context) { scoreFilterSort = runCatching { ListSort.valueOf(settingsPrefs(context).getString("score_filter_sort", ListSort.Score.name)!!) }.getOrDefault(ListSort.Score); scoreFilterSortReversed = settingsPrefs(context).getBoolean("score_filter_sort_reversed", false) }
    // Year distribution drill-down view
    // screen's own prefs above,
    var yearFilterViewMode by mutableStateOf(ListViewMode.List); private set
    fun setYearFilterViewMode(context: Context, mode: ListViewMode) { yearFilterViewMode = mode; settingsPrefs(context).edit().putString("year_filter_view_mode", mode.name).apply() }
    fun loadYearFilterViewMode(context: Context) { yearFilterViewMode = runCatching { ListViewMode.valueOf(settingsPrefs(context).getString("year_filter_view_mode", ListViewMode.List.name)!!) }.getOrDefault(ListViewMode.List) }
    var yearFilterSort by mutableStateOf(ListSort.Title); private set
    var yearFilterSortReversed by mutableStateOf(false); private set
    fun setYearFilterSort(context: Context, sort: ListSort, reversed: Boolean = false) { yearFilterSort = sort; yearFilterSortReversed = reversed; settingsPrefs(context).edit().putString("year_filter_sort", sort.name).putBoolean("year_filter_sort_reversed", reversed).apply() }
    fun loadYearFilterSort(context: Context) { yearFilterSort = runCatching { ListSort.valueOf(settingsPrefs(context).getString("year_filter_sort", ListSort.Title.name)!!) }.getOrDefault(ListSort.Title); yearFilterSortReversed = settingsPrefs(context).getBoolean("year_filter_sort_reversed", false) }
    var formatFilterViewMode by mutableStateOf(ListViewMode.List); private set
    fun setFormatFilterViewMode(context: Context, mode: ListViewMode) { formatFilterViewMode = mode; settingsPrefs(context).edit().putString("format_filter_view_mode", mode.name).apply() }
    fun loadFormatFilterViewMode(context: Context) { formatFilterViewMode = runCatching { ListViewMode.valueOf(settingsPrefs(context).getString("format_filter_view_mode", ListViewMode.List.name)!!) }.getOrDefault(ListViewMode.List) }
    var formatFilterSort by mutableStateOf(ListSort.Title); private set
    var formatFilterSortReversed by mutableStateOf(false); private set
    fun setFormatFilterSort(context: Context, sort: ListSort, reversed: Boolean = false) { formatFilterSort = sort; formatFilterSortReversed = reversed; settingsPrefs(context).edit().putString("format_filter_sort", sort.name).putBoolean("format_filter_sort_reversed", reversed).apply() }
    fun loadFormatFilterSort(context: Context) { formatFilterSort = runCatching { ListSort.valueOf(settingsPrefs(context).getString("format_filter_sort", ListSort.Title.name)!!) }.getOrDefault(ListSort.Title); formatFilterSortReversed = settingsPrefs(context).getBoolean("format_filter_sort_reversed", false) }
    // Genre breakdown drill-down view
    // screen's own prefs above,
    var genreFilterViewMode by mutableStateOf(ListViewMode.List); private set
    fun setGenreFilterViewMode(context: Context, mode: ListViewMode) { genreFilterViewMode = mode; settingsPrefs(context).edit().putString("genre_filter_view_mode", mode.name).apply() }
    fun loadGenreFilterViewMode(context: Context) { genreFilterViewMode = runCatching { ListViewMode.valueOf(settingsPrefs(context).getString("genre_filter_view_mode", ListViewMode.List.name)!!) }.getOrDefault(ListViewMode.List) }
    // Search & Discover results — Anime/Manga only (Characters/People/Companies stay list-only)
    var discoverViewMode by mutableStateOf(ListViewMode.List); private set
    fun setDiscoverViewMode(context: Context, mode: ListViewMode) { discoverViewMode = mode; settingsPrefs(context).edit().putString("discover_view_mode", mode.name).apply() }
    fun loadDiscoverViewMode(context: Context) { discoverViewMode = runCatching { ListViewMode.valueOf(settingsPrefs(context).getString("discover_view_mode", ListViewMode.List.name)!!) }.getOrDefault(ListViewMode.List) }
    var genreFilterSort by mutableStateOf(ListSort.Title); private set
    var genreFilterSortReversed by mutableStateOf(false); private set
    fun setGenreFilterSort(context: Context, sort: ListSort, reversed: Boolean = false) { genreFilterSort = sort; genreFilterSortReversed = reversed; settingsPrefs(context).edit().putString("genre_filter_sort", sort.name).putBoolean("genre_filter_sort_reversed", reversed).apply() }
    fun loadGenreFilterSort(context: Context) { genreFilterSort = runCatching { ListSort.valueOf(settingsPrefs(context).getString("genre_filter_sort", ListSort.Title.name)!!) }.getOrDefault(ListSort.Title); genreFilterSortReversed = settingsPrefs(context).getBoolean("genre_filter_sort_reversed", false) }
    // Profile stats page scroll
    // verticalScroll Column, not a
    var profileScrollOffset by mutableStateOf(0); private set
    fun saveProfileScroll(offset: Int) { profileScrollOffset = offset }
    // Profile stats Anime/Manga switcher
    // survives drilling into the
    // Only resets to Anime
    var profileStatsTab by mutableStateOf(MediaType.Anime); private set
    fun selectProfileStatsTab(type: MediaType) { profileStatsTab = type }
    // Profile's Friends row and per-category Favorites rows are horizontal
    // LazyRows that get torn down (along with the rest of Profile) whenever
    // a favorite is opened in-app and rebuilt on the way back — persisted
    // here so each row lands back where the user left it, same idea as
    // profileScrollOffset above for the page's own vertical scroll.
    var profileFriendsRowScroll: Pair<Int, Int> = 0 to 0; private set
    fun saveProfileFriendsRowScroll(index: Int, offset: Int) { profileFriendsRowScroll = index to offset }
    private val profileFavoritesRowScroll = mutableMapOf<String, Pair<Int, Int>>()
    fun getProfileFavoritesRowScroll(category: String) = profileFavoritesRowScroll[category] ?: (0 to 0)
    fun saveProfileFavoritesRowScroll(category: String, index: Int, offset: Int) { profileFavoritesRowScroll[category] = index to offset }
    // Loading state for a favorite anime/manga tapped from Profile's
    // Favorites rows — fetched by id/type the same way any other title is.
    var profileFavoriteLoadingId by mutableStateOf<Int?>(null); private set
    fun openMalTitleDetail(context: Context, malId: Int, type: MediaType, onLoaded: (MediaItem) -> Unit) {
        profileFavoriteLoadingId = malId
        viewModelScope.launch {
            runCatching { MalApi(context).detail(malId, type) }
                .onSuccess { onLoaded(it) }
                .onFailure { error = it.message ?: "Could not load title" }
            profileFavoriteLoadingId = null
        }
    }
    // Friends/favorites aren't in MAL's official API — scraped off the
    // profile page, which needs its own logged-in cookie session (see
    // MalSessionCookie/MalLoginWebView). Cached here (not just remembered
    // inside the composable) so navigating to a favorite's detail page and
    // back doesn't re-scrape the profile page every time — this cache lives
    // for as long as the app process does. null means "not loaded yet";
    // an empty list/MalFavorites means "loaded, has none". Cleared and
    // re-fetched only on an explicit Profile pull-to-refresh (or sign-out).
    var profileFriends by mutableStateOf<List<MalFriend>?>(null); private set
    var profileFavorites by mutableStateOf<MalFavorites?>(null); private set
    // MAL's "About Me" widget — scraped in the same round-trip as
    // friends/favorites below (same cookie session, same profile-page
    // document), so it shares that pair's loading flag rather than having
    // its own. Null until that scrape has run once; MalAboutMe.isEmpty
    // once it has, if the signed-in user hasn't set one up on MAL at all.
    var profileAboutMe by mutableStateOf<MalAboutMe?>(null); private set
    var profileFriendsFavoritesLoading by mutableStateOf(false); private set
    private var profileFriendsFavoritesUsername: String? = null
    fun loadProfileFriendsFavorites(context: Context, username: String, force: Boolean = false) {
        if (username.isBlank() || profileFriendsFavoritesLoading) return
        if (!MalSessionCookie(context).has()) return
        if (!force && profileFriendsFavoritesUsername == username && profileFavorites != null) return
        profileFriendsFavoritesUsername = username
        profileFriendsFavoritesLoading = true
        viewModelScope.launch {
            val api = MalProfileScrapeApi(context)
            runCatching {
                val f = api.friends(username)
                val fav = resolveFavoritesEnglishTitles(context, api.favorites(username))
                val about = api.aboutMe(username)
                profileFriends = f
                profileFavorites = fav
                profileAboutMe = about
            }.onFailure { e -> if (e is MalSessionExpired) MalSessionCookie(context).clear() }
            profileFriendsFavoritesLoading = false
        }
    }
    // Favorites are scraped straight off MAL's profile page, which only
    // gives us whatever title MAL's own site renders there (usually
    // romaji) — unlike the official API, there's no separate English field
    // to fall back to. So when Kiko's Title Language is set to English,
    // look each anime/manga favorite's id up (parsed from its url, same as
    // the tap handler in FavoritesCategoryRow) through the same id-keyed,
    // cached englishTitles() lookup resolveEnglishTitles() above uses for
    // lists/rankings, and swap in the English title wherever MAL has one.
    // Characters/people/companies don't carry a title to translate, so
    // those sections are left as-is.
    private suspend fun resolveFavoritesEnglishTitles(context: Context, favorites: MalFavorites): MalFavorites {
        if (titleLanguage != TitleLanguage.English) return favorites
        suspend fun resolve(kind: String, entries: List<MalFavoriteEntry>): List<MalFavoriteEntry> {
            if (entries.isEmpty()) return entries
            val idByEntry = entries.associateWith { malIdFromFavoriteUrl(it.url) }
            val ids = idByEntry.values.filterNotNull()
            if (ids.isEmpty()) return entries
            val englishTitles = runCatching { MalApi(context).englishTitles(kind, ids) }.getOrDefault(emptyMap())
            return entries.map { entry ->
                val english = idByEntry[entry]?.let { englishTitles[it] }
                if (!english.isNullOrBlank()) entry.copy(title = english) else entry
            }
        }
        val (anime, manga) = coroutineScope {
            val animeDeferred = async { resolve("anime", favorites.anime) }
            val mangaDeferred = async { resolve("manga", favorites.manga) }
            animeDeferred.await() to mangaDeferred.await()
        }
        return favorites.copy(anime = anime, manga = manga)
    }
    fun refreshProfileFriendsFavorites(context: Context, username: String) {
        profileFriends = null
        profileFavorites = null
        profileAboutMe = null
        loadProfileFriendsFavorites(context, username, force = true)
    }
    fun clearProfileFriendsFavoritesCache() {
        profileFriends = null
        profileFavorites = null
        profileAboutMe = null
        profileFriendsFavoritesUsername = null
    }
    // Friend profile pages (FriendProfileScreen) — header+stats scrape,
    // friends, and favorites, one cache entry per username visited via
    // Navigation's friendProfileStack. Lets paging through a whole chain
    // in one excursion (own Profile -> friend -> friend-of-friend -> back
    // -> back) reuse each page it's already scraped instead of re-fetching
    // on every hop, while still starting fresh the next time that chain is
    // entered — see clearFriendProfileCache, called once friendProfileStack
    // empties back out to Profile. Same map-of-immutable-snapshots shape as
    // stackDetailCache elsewhere in this file, just multi-field per key so
    // FriendProfileScreen can observe profile/friends/favorites/loading
    // together as one state object instead of four separate lookups.
    data class FriendProfileState(
        val profile: MalFriendProfile? = null,
        val friends: List<MalFriend>? = null,
        val favorites: MalFavorites? = null,
        // Same "About Me" widget as profileAboutMe above, just scoped to
        // this friend's username instead of the signed-in user's — fetched
        // in the same round-trip as friends/favorites below.
        val aboutMe: MalAboutMe? = null,
        val loading: Boolean = false,
        val friendsFavoritesLoading: Boolean = false,
        val error: String? = null,
        // FriendProfileScreen's own vertical scroll position. Kept here
        // rather than a plain rememberScrollState(), since that screen is
        // torn down (not just backgrounded) whenever the user opens
        // something off it — a title, a character/person/company page, the
        // anime/manga list, Friends & Favorites — and rebuilt fresh on the
        // way back, which would otherwise always reset it to the top.
        val scrollOffset: Int = 0,
    )
    private val friendProfileStates = mutableStateMapOf<String, FriendProfileState>()
    fun getFriendProfileState(username: String): FriendProfileState = friendProfileStates[username] ?: FriendProfileState()
    fun saveFriendProfileScroll(username: String, offset: Int) { friendProfileStates[username] = (friendProfileStates[username] ?: FriendProfileState()).copy(scrollOffset = offset) }
    fun loadFriendProfile(context: Context, username: String, force: Boolean = false) {
        if (username.isBlank()) return
        val current = friendProfileStates[username]
        if (current?.loading == true) return
        if (!force && current?.profile != null) return
        friendProfileStates[username] = (current ?: FriendProfileState()).copy(loading = true, error = null)
        viewModelScope.launch {
            val api = MalProfileScrapeApi(context)
            runCatching { api.fullProfile(username) }
                .onSuccess { fp -> friendProfileStates[username] = (friendProfileStates[username] ?: FriendProfileState()).copy(profile = fp, loading = false, error = null) }
                .onFailure { e ->
                    if (e is MalSessionExpired) MalSessionCookie(context).clear()
                    friendProfileStates[username] = (friendProfileStates[username] ?: FriendProfileState()).copy(loading = false, error = "Couldn't load this profile — try again.")
                }
        }
    }
    fun loadFriendProfileFriendsFavorites(context: Context, username: String, force: Boolean = false) {
        if (username.isBlank()) return
        val current = friendProfileStates[username]
        if (current?.friendsFavoritesLoading == true) return
        if (!force && current?.favorites != null) return
        friendProfileStates[username] = (current ?: FriendProfileState()).copy(friendsFavoritesLoading = true)
        viewModelScope.launch {
            val api = MalProfileScrapeApi(context)
            runCatching {
                val f = api.friends(username)
                val fav = resolveFavoritesEnglishTitles(context, api.favorites(username))
                val about = api.aboutMe(username)
                friendProfileStates[username] = (friendProfileStates[username] ?: FriendProfileState()).copy(friends = f, favorites = fav, aboutMe = about, friendsFavoritesLoading = false)
            }.onFailure { e ->
                if (e is MalSessionExpired) MalSessionCookie(context).clear()
                friendProfileStates[username] = (friendProfileStates[username] ?: FriendProfileState()).copy(friendsFavoritesLoading = false)
            }
        }
    }
    // Pull-to-refresh on a friend's page — re-scrapes both the profile and
    // the friends/favorites for just that username, same force-refetch
    // shape as refreshProfileFriendsFavorites above.
    fun refreshFriendProfile(context: Context, username: String) {
        loadFriendProfile(context, username, force = true)
        loadFriendProfileFriendsFavorites(context, username, force = true)
    }
    // Drops every cached friend page — called once friendProfileStack
    // (Navigation.kt) empties back out to Profile, so the next excursion
    // into a friend's page starts from a clean scrape rather than showing
    // whatever was cached from a previous visit.
    fun clearFriendProfileCache() { friendProfileStates.clear() }

    // ---- Friend requests (Add Friend button beside the name on FriendProfileScreen) ----
    // Per-username so stepping through a chain of friend-of-a-friend pages keeps each page's own
    // state. [info] is null until the profile page's "Add friend" link has been checked.
    data class FriendRequestState(
        val info: FriendRequestInfo? = null,
        val checking: Boolean = false,
        val sending: Boolean = false,
        val sent: Boolean = false,
        val removing: Boolean = false,
        val removed: Boolean = false,
        val error: String? = null,
    )
    private val friendRequestStates = mutableStateMapOf<String, FriendRequestState>()
    fun getFriendRequestState(username: String): FriendRequestState = friendRequestStates[username] ?: FriendRequestState()
    fun loadFriendRequestInfo(context: Context, username: String, force: Boolean = false) {
        if (username.isBlank()) return
        val current = friendRequestStates[username] ?: FriendRequestState()
        if (current.checking || current.sent || (!force && current.info != null)) return
        friendRequestStates[username] = current.copy(checking = true, error = null)
        viewModelScope.launch {
            runCatching { MalFriendApi(context).requestInfo(username) }
                .onSuccess { info -> friendRequestStates[username] = (friendRequestStates[username] ?: FriendRequestState()).copy(info = info, checking = false) }
                .onFailure { e ->
                    if (e is MalSessionExpired) MalSessionCookie(context).clear()
                    friendRequestStates[username] = (friendRequestStates[username] ?: FriendRequestState()).copy(checking = false)
                }
        }
    }
    fun sendFriendRequest(context: Context, username: String, message: String) {
        val current = friendRequestStates[username] ?: FriendRequestState()
        val userId = current.info?.userId ?: return
        if (current.sending || current.sent) return
        friendRequestStates[username] = current.copy(sending = true, error = null)
        viewModelScope.launch {
            runCatching { MalFriendApi(context).sendRequest(userId, message) }
                .onSuccess { friendRequestStates[username] = (friendRequestStates[username] ?: FriendRequestState()).copy(sending = false, sent = true, error = null) }
                .onFailure { e ->
                    if (e is MalSessionExpired) MalSessionCookie(context).clear()
                    friendRequestStates[username] = (friendRequestStates[username] ?: FriendRequestState()).copy(
                        sending = false,
                        error = if (e is MalSessionExpired) "Your MAL login expired — reconnect and try again." else (e.message ?: "Couldn't send the friend request."),
                    )
                }
        }
    }
    fun removeFriend(context: Context, username: String) {
        val current = friendRequestStates[username] ?: FriendRequestState()
        val userId = current.info?.userId ?: return
        if (current.info?.relation != FriendRelation.CanRemove || current.removing) return
        friendRequestStates[username] = current.copy(removing = true, removed = false, error = null)
        viewModelScope.launch {
            runCatching { MalFriendApi(context).removeFriend(userId) }
                .onSuccess {
                    // They're no longer a friend, so flip straight to "add" with the id we already have
                    // (MAL's own page can lag or be cached right after the removal). The next time the
                    // profile opens it re-reads MAL and corrects this if MAL disagrees.
                    friendRequestStates[username] = (friendRequestStates[username] ?: FriendRequestState()).copy(
                        info = FriendRequestInfo(FriendRelation.CanRequest, userId),
                        removing = false, removed = true, sent = false, error = null,
                    )
                }
                .onFailure { e ->
                    if (e is MalSessionExpired) MalSessionCookie(context).clear()
                    friendRequestStates[username] = (friendRequestStates[username] ?: FriendRequestState()).copy(
                        removing = false,
                        error = if (e is MalSessionExpired) "Your MAL login expired — reconnect and try again." else (e.message ?: "Couldn't remove the friend."),
                    )
                }
        }
    }
    fun clearFriendRequestError(username: String) {
        friendRequestStates[username]?.let { friendRequestStates[username] = it.copy(error = null) }
    }

    // ---- MAL notifications (friend requests, accepted requests, comments, ...) ----
    var notifications by mutableStateOf<List<MalNotification>>(emptyList()); private set
    var notificationsLoading by mutableStateOf(false); private set
    var notificationsError by mutableStateOf<String?>(null); private set
    var notificationsUnread by mutableStateOf(0); private set
    // Ids of notifications that are read (local, per item). The inbox shows the rest under "New"
    // and these under "History"; an item only moves when it's tapped open or "mark all" is used.
    var notificationsRead by mutableStateOf<Set<String>>(emptySet()); private set
    // Read items ("history") only exist on MAL's per-category pages — the All page embeds none — so
    // they're collected here, one category at a time, and merged with [notifications] by the screen.
    var notificationHistory by mutableStateOf<List<MalNotification>>(emptyList()); private set
    // Slugs of the categories whose history page is being fetched right now, and the ones already
    // fetched this session (kept in memory until the app is closed, so reopening a tab is instant).
    var historyLoadingSlugs by mutableStateOf<Set<String>>(emptySet()); private set
    private val historyLoaded = mutableSetOf<String>()
    fun isHistoryLoading(category: NotificationCategory): Boolean = category.slug?.let { it in historyLoadingSlugs } == true

    /** Fetches /notification. With [push] (background checks) also posts a local notification for new unread items. */
    fun refreshNotifications(context: Context, push: Boolean = false) {
        if (notificationsLoading || !MalSessionCookie(context).has()) return
        notificationsLoading = true
        if (!push) notificationsError = null
        val appContext = context.applicationContext
        viewModelScope.launch {
            val tracker = MalNotificationTracker(appContext)
            runCatching { MalFriendApi(appContext).notifications() }
                .onSuccess { all ->
                    tracker.syncRead(all)
                    notificationsRead = tracker.readIds()
                    loadFriendResponses(appContext)
                    notifications = all
                    notificationsError = null
                    tracker.lastCheckedAt = System.currentTimeMillis()
                    if (tracker.isFirstRun()) {
                        // Baseline: don't announce years of old items, only what arrives from now on.
                        // Whatever is unread right now still shows on the badge.
                        val pushedBaseline = all
                        tracker.seedPushedOnly(pushedBaseline)
                    } else if (push) {
                        postMalNotifications(appContext, tracker.takeNewForPush(all))
                    } else {
                        tracker.takeNewForPush(all) // visiting the inbox counts as having been told
                    }
                    notificationsUnread = tracker.unreadCount(all)
                }
                .onFailure { e ->
                    if (e is MalSessionExpired) MalSessionCookie(appContext).clear()
                    if (!push) notificationsError = if (e is MalSessionExpired) "Your MAL login expired — reconnect from a profile page." else "Couldn't load notifications — pull to retry."
                }
            notificationsLoading = false
        }
    }
    // ---- Accept / deny incoming friend requests from the inbox ----
    /** Per notification id: busy while the call is running, the outcome once done, or an error to show. */
    data class FriendResponseState(val busy: Boolean = false, val accepted: Boolean? = null, val error: String? = null)
    private val friendResponses = mutableStateMapOf<String, FriendResponseState>()
    fun friendResponseState(notificationId: String): FriendResponseState = friendResponses[notificationId] ?: FriendResponseState()
    /** Brings in answers saved on disk (incl. ones given from the system notification's buttons). */
    fun loadFriendResponses(context: Context) {
        MalNotificationTracker(context).friendResponses().forEach { (id, accepted) ->
            if (friendResponses[id]?.accepted != accepted) friendResponses[id] = FriendResponseState(accepted = accepted)
        }
    }
    fun respondToFriendRequest(context: Context, notificationId: String, accept: Boolean) {
        val current = friendResponses[notificationId] ?: FriendResponseState()
        if (current.busy || current.accepted != null) return
        friendResponses[notificationId] = FriendResponseState(busy = true)
        val appContext = context.applicationContext
        viewModelScope.launch {
            runCatching { MalFriendApi(appContext).respondToRequest(notificationId, accept) }
                .onSuccess {
                    friendResponses[notificationId] = FriendResponseState(accepted = accept)
                    // Remember the answer (so Accept / Deny never come back), move the item out of
                    // "New" into History with its outcome, and drop its system notification.
                    val tracker = MalNotificationTracker(appContext)
                    tracker.saveFriendResponse(notificationId, accept)
                    tracker.markRead(listOf(notificationId))
                    notificationsRead = tracker.readIds()
                    notificationsUnread = tracker.unreadCount(notifications + notificationHistory)
                    cancelMalNotification(appContext, notificationId)
                    // Pull the fresh inbox so MAL's own state (and the friends list) catches up.
                    refreshNotifications(appContext)
                }
                .onFailure { e ->
                    if (e is MalSessionExpired) MalSessionCookie(appContext).clear()
                    friendResponses[notificationId] = FriendResponseState(
                        error = if (e is MalSessionExpired) "Your MAL login expired — reconnect and try again." else (e.message ?: "Couldn't update the friend request."),
                    )
                }
        }
    }

    /** Throttled check for app start / periodic polling while the app is open. */
    fun checkNotificationsInBackground(context: Context, minIntervalMs: Long = 5 * 60 * 1000L) {
        val tracker = MalNotificationTracker(context)
        if (System.currentTimeMillis() - tracker.lastCheckedAt < minIntervalMs) return
        refreshNotifications(context, push = true)
    }
    /**
     * Loads one category's history (its read items live only on MAL's per-category page), called when that
     * tab is opened — one small request instead of ten up front. Fetched once per app session and kept in
     * memory; [force] re-fetches (pull-to-refresh). A failure isn't remembered, so the next visit retries.
     */
    fun loadNotificationHistory(context: Context, category: NotificationCategory, force: Boolean = false) {
        val slug = category.slug ?: return // "All" has no history page
        if (slug in historyLoadingSlugs || (!force && slug in historyLoaded) || !MalSessionCookie(context).has()) return
        val appContext = context.applicationContext
        historyLoadingSlugs = historyLoadingSlugs + slug
        viewModelScope.launch {
            val result = runCatching { MalFriendApi(appContext).notifications(category) }
            result.onSuccess { list ->
                historyLoaded += slug
                val merged = (notificationHistory + list.filter { it.isHistory }).distinctBy { it.id }
                // Nothing new from this category -> skip the state write, prefs I/O and the inbox re-sort.
                if (merged.size != notificationHistory.size) {
                    val tracker = MalNotificationTracker(appContext)
                    notificationHistory = merged
                    tracker.syncRead(notifications + notificationHistory)
                    val read = tracker.readIds()
                    if (read != notificationsRead) notificationsRead = read
                }
            }
            if (result.exceptionOrNull() is MalSessionExpired) MalSessionCookie(appContext).clear()
            historyLoadingSlugs = historyLoadingSlugs - slug
        }
    }

    /** Marks one notification read (called after its page has been opened), locally and on MAL. */
    fun markNotificationRead(context: Context, id: String) {
        val wasUnread = id !in notificationsRead
        val tracker = MalNotificationTracker(context)
        tracker.markRead(listOf(id))
        notificationsRead = tracker.readIds()
        notificationsUnread = tracker.unreadCount(notifications + notificationHistory)
        // Keep the website in step — only for a first-time read that MAL still lists as unread.
        if (wasUnread && notifications.any { it.id == id && !it.isRead }) syncReadToMal(context, listOf(id))
    }
    /** Marks everything in [category] (default: the whole inbox) read, locally and on MAL. */
    fun markAllNotificationsRead(context: Context, category: NotificationCategory = NotificationCategory.All) {
        val targets = notifications.filter { category == NotificationCategory.All || it.kind == category }
        val unreadOnMal = targets.filter { it.id !in notificationsRead && !it.isRead }.map { it.id }
        val tracker = MalNotificationTracker(context)
        tracker.markRead(targets.map { it.id })
        notificationsRead = tracker.readIds()
        notificationsUnread = tracker.unreadCount(notifications + notificationHistory)
        syncReadToMal(context, unreadOnMal)
    }
    // Fire-and-forget: the local state above is what the UI shows, so a failed call (offline, expired
    // login) just leaves the website unread; it isn't surfaced as an error.
    private fun syncReadToMal(context: Context, ids: List<String>) {
        if (ids.isEmpty() || !MalSessionCookie(context).has()) return
        val appContext = context.applicationContext
        viewModelScope.launch { runCatching { MalFriendApi(appContext).markRead(ids) } }
    }
    // NSFW off by default
    var nsfwEnabled by mutableStateOf(false); private set
    var amoledDark by mutableStateOf(false); private set
    // User profile stats
    var malProfile by mutableStateOf<MalProfile?>(null); private set
    var profileLoading by mutableStateOf(false); private set

    // App update state
    var updateInfo by mutableStateOf<AppUpdateInfo?>(null); private set
    var updateChecking by mutableStateOf(false); private set
    // Up to date flag
    var updateUpToDateMessage by mutableStateOf(false)
    var updateDialogOpen by mutableStateOf(false)
    var updateDownloadProgress by mutableStateOf<Float?>(null); private set
    var updateNeedsInstallPermission by mutableStateOf(false)
    var updateError by mutableStateOf<String?>(null)

    // Instant cached check read
    fun loadCachedUpdate(context: Context) {
        val checker = AppUpdateChecker(context)
        // No download is running this early in the app's lifecycle
        // (updateDownloadProgress is only non-null while one is active),
        // so it's always safe to clear out a leftover APK here.
        if (updateDownloadProgress == null) checker.cleanupDownloadedApk()
        val cached = checker.cached() ?: return
        // Drop stale cached version
        if (!checker.isStillNewer(cached.version)) { checker.clearCache(); return }
        if (cached.version != checker.skippedVersion()) updateInfo = cached
    }
    // Manual vs auto check
    fun checkForUpdate(context: Context, manual: Boolean = false, onFound: (AppUpdateInfo) -> Unit = {}) {
        if (updateChecking) return
        updateChecking = true; updateUpToDateMessage = false; updateError = null
        viewModelScope.launch {
            val checker = AppUpdateChecker(context)
            checker.checkLatest()
                .onSuccess { found ->
                    val skipped = checker.skippedVersion()
                    val shown = found?.takeIf { it.version != skipped }
                    updateInfo = shown
                    if (shown != null) { onFound(shown); if (manual) updateDialogOpen = true } else if (manual) updateUpToDateMessage = true
                }
                .onFailure { if (manual) updateError = it.message ?: "Couldn't check for updates" }
            updateChecking = false
        }
    }
    fun skipUpdate(context: Context) {
        val version = updateInfo?.version ?: return
        AppUpdateChecker(context).skipVersion(version)
        updateInfo = null; updateDialogOpen = false
    }
    // Download then install APK
    fun downloadAndInstallUpdate(context: Context) {
        val info = updateInfo ?: return
        val checker = AppUpdateChecker(context)
        if (!checker.canRequestInstall()) { updateNeedsInstallPermission = true; return }
        updateDownloadProgress = 0f; updateError = null
        viewModelScope.launch {
            checker.downloadApk(info) { progress -> updateDownloadProgress = progress }
                // Clear badge on install
                .onSuccess { file -> updateDownloadProgress = null; updateDialogOpen = false; updateInfo = null; checker.clearCache(); checker.installApk(file) }
                .onFailure { updateDownloadProgress = null; updateError = it.message ?: "Download failed" }
        }
    }

    // NSFW-filtered list surfaces
    // All of these used
    // allocating filterNot pass) fresh
    // reads its `visible*` property
    // check plus the itemsIndexed/items
    // scans for nothing every
    // neither had actually changed
    // and only recomputes when
    // nsfwEnabled, etc.) actually changes
    // visibleDiscoverResultsState below, just extended
    private val visibleItemsState by derivedStateOf { items.nsfwFiltered(nsfwEnabled) }
    val visibleItems: List<MediaItem> get() = visibleItemsState
    // Cached via derivedStateOf: filtering
    // read multiple times per
    // avoids redoing that work
    // it's already in the
    // appended, see runDiscoverSearch/loadMoreTitleSearch/selectDiscoverSort). Re-sorting
    // whole accumulated list here
    // whenever a newly-loaded page's
    private val visibleDiscoverResultsState by derivedStateOf {
        discoverResults.nsfwFiltered(nsfwEnabled)
            .filter { it.matches(discoverFilters) }
    }
    val visibleDiscoverResults: List<MediaItem> get() = visibleDiscoverResultsState
    private val visibleDiscoverNewSeasonState by derivedStateOf { discoverNewSeason.nsfwFiltered(nsfwEnabled) }
    val visibleDiscoverNewSeason: List<MediaItem> get() = visibleDiscoverNewSeasonState
    private val visibleDiscoverUpcomingState by derivedStateOf { discoverUpcoming.nsfwFiltered(nsfwEnabled) }
    val visibleDiscoverUpcoming: List<MediaItem> get() = visibleDiscoverUpcomingState
    private val visibleRecommendationsState by derivedStateOf { recommendations.nsfwFiltered(nsfwEnabled) }
    val visibleRecommendations: List<MediaItem> get() = visibleRecommendationsState
    private val visibleTrendingMangaState by derivedStateOf { trendingManga.nsfwFiltered(nsfwEnabled) }
    val visibleTrendingManga: List<MediaItem> get() = visibleTrendingMangaState
    private val visibleRankingResultsState by derivedStateOf { rankingResults.nsfwFiltered(nsfwEnabled) }
    val visibleRankingResults: List<MediaItem> get() = visibleRankingResultsState
    // Filter to premieres only
    private val visibleSeasonalResultsState by derivedStateOf {
        val filtered = if (seasonalContinuingOnly) seasonalResults
        else seasonalResults.filter { it.startDate == seasonalYear.toString() && it.season.equals(seasonalSeason.label, ignoreCase = true) }
        filtered.nsfwFiltered(nsfwEnabled)
    }
    val visibleSeasonalResults: List<MediaItem> get() = visibleSeasonalResultsState

    // Discover state survives navigation
    var discoverMode by mutableStateOf(DiscoverMode.Browse); private set
    var discoverQuery by mutableStateOf(""); private set
    var discoverTypeFilter by mutableStateOf("Anime"); private set
    var discoverResults by mutableStateOf<List<MediaItem>>(emptyList()); private set
    var discoverFilters by mutableStateOf(DiscoverFilters()); private set
    var discoverSort by mutableStateOf(DiscoverSort.Relevance); private set
    // Sort lives in the Advanced filters sheet: the sheet sets it, then re-runs the search itself.
    fun updateDiscoverSort(sort: DiscoverSort) { discoverSort = sort }
    // MalGenreFiltered results are paginated
    // search — whatever's already
    // been scrolled to so
    // (the old behavior) can't
    // the highest-ranked items for
    // So for that source,
    // wired through to MalGenreApi
    // already-globally-sorted pages instead. Other
    // ranking-pool fallback) already have
    // client-side re-sort of what's
    fun selectDiscoverSort(context: Context, sort: DiscoverSort) {
        discoverSort = sort
        if (discoverPaginationSource == DiscoverPaginationSource.MalGenreFiltered) {
            runDiscoverSearch(context, discoverQuery, discoverTypeFilter)
        } else {
            discoverResults = discoverResults.sortedForDiscover(sort, titleLanguage, discoverQuery)
        }
    }
    var discoverSearching by mutableStateOf(false); private set
    var discoverError by mutableStateOf<String?>(null); private set
    var discoverHasMore by mutableStateOf(false); private set
    var discoverLoadingMore by mutableStateOf(false); private set
    // Which real, further-paginated endpoint
    // the studio/author, multi-tag, and
    // pool in one shot,
    private enum class DiscoverPaginationSource { None, TitleSearch, MalGenreFiltered }
    private var discoverPaginationSource = DiscoverPaginationSource.None
    // Stashed only for the
    // the same genre/theme/demographic ids
    private var discoverGenreKind: String? = null
    private var discoverGenreIds: List<Int> = emptyList()
    var discoverNewSeason by mutableStateOf<List<MediaItem>>(emptyList()); private set
    var discoverUpcoming by mutableStateOf<List<MediaItem>>(emptyList()); private set
    var discoverBrowseLoading by mutableStateOf(false); private set
    var discoverBrowseError by mutableStateOf<String?>(null); private set
    private var discoverBrowseLoaded = false
    // Guards backfillLibraryThemes below —
    // discoverBrowseLoaded above, so a
    // ran once (e.g. on
    private var libraryThemesBackfilled = false
    private var discoverSearchJob: kotlinx.coroutines.Job? = null
    // Tracks whichever loadMoreTitleSearch/loadMoreGenreFiltered coroutine
    // in flight, so a
    // can cancel it —
    // already been reset for
    // which is both wrong
    // key in DiscoverScreen).
    private var discoverLoadMoreJob: kotlinx.coroutines.Job? = null
    // Lightweight title suggestions shown
    // just plain title strings
    var discoverSuggestions by mutableStateOf<List<String>>(emptyList()); private set
    private var discoverSuggestJob: kotlinx.coroutines.Job? = null
    // Raw (pre-filter) results from
    // lowercased/trimmed creator name —
    // year, ...) while the
    // generic matches() filtering in
    // cached list instead. Cleared
    // process — it only
    // studio/author ever searched otherwise
    private val creatorSearchCache = mutableMapOf<Pair<MediaType, String>, List<MediaItem>>()

    // Discover's Characters tab —
    // characters aren't MediaItem at
    // discoverQuery, discoverMode, and discoverScroll*
    // path so switching the
    private val malCharacterApi by lazy { MalCharacterApi() }
    var characterResults by mutableStateOf<List<CharacterSummary>>(emptyList()); private set
    var characterSearching by mutableStateOf(false); private set
    var characterError by mutableStateOf<String?>(null); private set
    private var characterSearchJob: kotlinx.coroutines.Job? = null
    // Loading spinner target for
    // same shape as discoverDetailLoadingId
    var characterDetailLoadingId by mutableStateOf<Int?>(null); private set
    // Resolved character pages —
    // reasoning as detailCaches' resolvedItem
    // MAL id. Dropped on
    // forgetDetailPage for the anime/manga
    // fresh rather than caching
    private val characterDetailCache = mutableMapOf<Int, CharacterDetail>()
    // Character detail page's own
    // getRelatedRowScroll/getRecommendedRowScroll above, but keyed
    // MAL id (a separate
    // tapping into an Animeography/Mangaography
    // page (and its two
    // tears CharacterDetailScreen down and
    // own related/recommended hops.
    private data class CharacterScrollCache(
        var main: Pair<Int, Int> = 0 to 0,
        var anime: Pair<Int, Int> = 0 to 0,
        var manga: Pair<Int, Int> = 0 to 0,
    )
    private val characterScrollCaches = mutableMapOf<Int, CharacterScrollCache>()
    private fun characterScrollCache(malId: Int) = characterScrollCaches.getOrPut(malId) { CharacterScrollCache() }
    fun getCharacterScroll(malId: Int) = characterScrollCache(malId).main
    fun saveCharacterScroll(malId: Int, index: Int, offset: Int) { characterScrollCache(malId).main = index to offset }
    fun getCharacterAnimeScroll(malId: Int) = characterScrollCache(malId).anime
    fun saveCharacterAnimeScroll(malId: Int, index: Int, offset: Int) { characterScrollCache(malId).anime = index to offset }
    fun getCharacterMangaScroll(malId: Int) = characterScrollCache(malId).manga
    fun saveCharacterMangaScroll(malId: Int, index: Int, offset: Int) { characterScrollCache(malId).manga = index to offset }
    // Drop a character's remembered
    // backed out of —
    // cache-plus-position shape) as forgetDetailPage
    // recommended chain, so a
    // session-long cache.
    fun forgetCharacterPage(malId: Int) { characterScrollCaches.remove(malId); characterDetailCache.remove(malId) }

    // Run a character search
    // discoverTypeFilter/discoverMode too) but talks
    // MediaItem search pipeline, since
    // and isn't further-paginated the
    fun runCharacterSearch(query: String) {
        discoverQuery = query; discoverTypeFilter = "Characters"; discoverMode = DiscoverMode.Results
        discoverScrollIndex = 0; discoverScrollOffset = 0
        characterSearchJob?.cancel()
        if (query.isBlank()) { characterResults = emptyList(); characterSearching = false; characterError = null; return }
        if (query.trim().length < 3) {
            characterResults = emptyList(); characterSearching = false
            characterError = "Type at least 3 characters to search"
            return
        }
        characterSearchJob = viewModelScope.launch {
            characterSearching = true
            runCatching { malCharacterApi.search(query) }
                .onSuccess { characterResults = it; characterError = null }
                .onFailure {
                    // Same cancellation-isn't-a-failure reasoning as
                    // switching the type dropdown
                    // characterSearchJob?.cancel() above.
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    characterError = it.message ?: "Search failed"
                }
            characterSearching = false
        }
    }

    // Discover's People tab —
    // (a person isn't a
    // own search()/detail() instead of
    private val malPeopleApi by lazy { MalPeopleApi() }
    var personResults by mutableStateOf<List<PersonSummary>>(emptyList()); private set
    var personSearching by mutableStateOf(false); private set
    var personError by mutableStateOf<String?>(null); private set
    private var personSearchJob: kotlinx.coroutines.Job? = null
    // Loading spinner target for
    // same shape as characterDetailLoadingId
    var personDetailLoadingId by mutableStateOf<Int?>(null); private set
    // Resolved person pages —
    // backing out via forgetPersonPage,
    private val personDetailCache = mutableMapOf<Int, PersonDetail>()
    // Person detail page's own
    // keyed by the person's
    // rather than id+type, for
    // reset this page to
    private data class PersonScrollCache(
        var main: Pair<Int, Int> = 0 to 0,
        var roles: Pair<Int, Int> = 0 to 0,
        var staff: Pair<Int, Int> = 0 to 0,
        var manga: Pair<Int, Int> = 0 to 0,
    )
    private val personScrollCaches = mutableMapOf<Int, PersonScrollCache>()
    private fun personScrollCache(malId: Int) = personScrollCaches.getOrPut(malId) { PersonScrollCache() }
    fun getPersonScroll(malId: Int) = personScrollCache(malId).main
    fun savePersonScroll(malId: Int, index: Int, offset: Int) { personScrollCache(malId).main = index to offset }
    fun getPersonRolesScroll(malId: Int) = personScrollCache(malId).roles
    fun savePersonRolesScroll(malId: Int, index: Int, offset: Int) { personScrollCache(malId).roles = index to offset }
    fun getPersonStaffScroll(malId: Int) = personScrollCache(malId).staff
    fun savePersonStaffScroll(malId: Int, index: Int, offset: Int) { personScrollCache(malId).staff = index to offset }
    fun getPersonMangaScroll(malId: Int) = personScrollCache(malId).manga
    fun savePersonMangaScroll(malId: Int, index: Int, offset: Int) { personScrollCache(malId).manga = index to offset }
    // Drop a person's remembered
    // backed out of —
    // forgetCharacterPage.
    fun forgetPersonPage(malId: Int) { personScrollCaches.remove(malId); personDetailCache.remove(malId) }

    // Discover's Companies tab —
    // above (a company isn't
    // MalCompanyApi's own search()/detail() (the
    // MalCompanyApi already did for
    // this just adds the
    private val malCompanyApi by lazy { MalCompanyApi() }
    var companyResults by mutableStateOf<List<CompanySummary>>(emptyList()); private set
    var companySearching by mutableStateOf(false); private set
    var companyError by mutableStateOf<String?>(null); private set
    private var companySearchJob: kotlinx.coroutines.Job? = null
    // Loading spinner target for
    // same shape as characterDetailLoadingId/personDetailLoadingId
    // MAL company id.
    var companyDetailLoadingId by mutableStateOf<Int?>(null); private set
    // Resolved company pages —
    // above (dropped on backing
    // process).
    private val companyDetailCache = mutableMapOf<Int, CompanyDetail>()
    // Company detail page's own
    // characterScrollCaches/personScrollCaches above) since the
    // card, and the anime
    // several independent LazyRows; same
    private val companyScrollPositions = mutableMapOf<Int, Pair<Int, Int>>()
    fun getCompanyScroll(malId: Int) = companyScrollPositions[malId] ?: (0 to 0)
    fun saveCompanyScroll(malId: Int, index: Int, offset: Int) { companyScrollPositions[malId] = index to offset }
    // Drop a company's remembered
    // backed out of —
    // forgetCharacterPage/forgetPersonPage.
    fun forgetCompanyPage(malId: Int) { companyScrollPositions.remove(malId); companyDetailCache.remove(malId) }

    // Run a company search
    // MAL-side minimum-length rule.
    fun runCompanySearch(query: String) {
        discoverQuery = query; discoverTypeFilter = "Companies"; discoverMode = DiscoverMode.Results
        discoverScrollIndex = 0; discoverScrollOffset = 0
        companySearchJob?.cancel()
        if (query.isBlank()) { companyResults = emptyList(); companySearching = false; companyError = null; return }
        if (query.trim().length < 3) {
            companyResults = emptyList(); companySearching = false
            companyError = "Type at least 3 characters to search"
            return
        }
        companySearchJob = viewModelScope.launch {
            companySearching = true
            runCatching { malCompanyApi.search(query) }
                .onSuccess { companyResults = it; companyError = null }
                .onFailure {
                    // Same cancellation-isn't-a-failure reasoning as
                    // runPersonSearch — switching the
                    // job via companySearchJob?.cancel() above.
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    companyError = it.message ?: "Search failed"
                }
            companySearching = false
        }
    }

    // Discover's Users tab — a MAL user isn't a MediaItem either, same
    // reasoning as Character/People/Companies above. Unlike those three
    // this one both paginates (MAL's own show=N offset) and carries its
    // own advanced filters (location/age range/gender), so it needs a
    // little more state than a plain results list.
    private val malUserApi by lazy { MalUserApi() }
    var userResults by mutableStateOf<List<UserSummary>>(emptyList()); private set
    var userSearching by mutableStateOf(false); private set
    var userError by mutableStateOf<String?>(null); private set
    var userHasMore by mutableStateOf(false); private set
    var userLoadingMore by mutableStateOf(false); private set
    var userFilters by mutableStateOf(UserSearchFilters()); private set
    private var userSearchJob: kotlinx.coroutines.Job? = null
    private var userLoadMoreJob: kotlinx.coroutines.Job? = null
    // 0-indexed page, mirrors MalUserApi.Page's own paging — bumped by
    // loadMoreUserSearch and reset whenever a fresh search runs.
    private var userSearchPage = 0

    // Run a user search — query and/or advanced filters, either is
    // enough on its own (MAL's users.php accepts a bare filter search
    // with no q). No MAL-side minimum query length here, unlike
    // Character/People/Company search, since users.php doesn't enforce
    // one on its own advanced-search form.
    fun runUserSearch(query: String, filters: UserSearchFilters = userFilters) {
        discoverQuery = query; discoverTypeFilter = "Users"; userFilters = filters; discoverMode = DiscoverMode.Results
        discoverScrollIndex = 0; discoverScrollOffset = 0
        userSearchJob?.cancel(); userLoadMoreJob?.cancel()
        userSearchPage = 0
        if (query.isBlank() && !filters.isActive()) {
            userResults = emptyList(); userSearching = false; userError = null; userHasMore = false; return
        }
        userSearchJob = viewModelScope.launch {
            userSearching = true
            runCatching { malUserApi.search(query, filters, page = 0) }
                .onSuccess { userResults = it.users; userError = null; userHasMore = it.hasMore }
                .onFailure {
                    // Same cancellation-isn't-a-failure reasoning as
                    // runCompanySearch/runPersonSearch — switching the
                    // type dropdown or re-filtering cancels the
                    // in-flight job via userSearchJob?.cancel() above.
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    userError = it.message ?: "Search failed"; userHasMore = false
                }
            userSearching = false
        }
    }

    // Next show=N page for the current query+filters — mirrors
    // loadMoreDiscoverSearch's shape but against MalUserApi directly
    // since Users has just the one real paginated source, not
    // DiscoverPaginationSource's title-search/genre-filtered split.
    fun loadMoreUserSearch() {
        if (userSearching || userLoadingMore || !userHasMore) return
        userLoadMoreJob?.cancel()
        val nextPage = userSearchPage + 1
        userLoadMoreJob = viewModelScope.launch {
            userLoadingMore = true
            runCatching { malUserApi.search(discoverQuery, userFilters, page = nextPage) }
                .onSuccess { userResults = userResults + it.users; userHasMore = it.hasMore; userSearchPage = nextPage }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; userHasMore = false }
            userLoadingMore = false
        }
    }

    // Fetch a tapped row's
    // shape openCharacterDetail/openPersonDetail document above
    // CompanyDetailScreenSkeleton right away, this
    // can). The anime grid
    // no English-title backfill here,
    // anime/manga DetailScreen never got
    // in one title per
    // would make Company inconsistent
    // for a title-language mismatch
    fun openCompanyDetail(context: Context, malId: Int, onLoaded: (CompanyDetail) -> Unit, onError: () -> Unit = {}) {
        companyDetailCache[malId]?.let { onLoaded(it); return }
        companyDetailLoadingId = malId
        viewModelScope.launch {
            runCatching { malCompanyApi.detail(malId) }
                .onSuccess { companyDetailCache[malId] = it; onLoaded(it) }
                .onFailure { error = it.message ?: "Could not load company"; onError() }
            companyDetailLoadingId = null
        }
    }

    // Resolve a studio (anime) / author (manga) name from a detail page to its MAL company/person id.
    // Null when MAL has no confident match.
    fun resolveCreatorId(type: MediaType, name: String, onResult: (Int?) -> Unit) {
        viewModelScope.launch {
            val id = if (type == MediaType.Manga) malPeopleApi.searchPerson(name) else malCompanyApi.searchCompany(name)
            onResult(id)
        }
    }

    // Run a people search
    // rule.
    fun runPersonSearch(query: String) {
        discoverQuery = query; discoverTypeFilter = "People"; discoverMode = DiscoverMode.Results
        discoverScrollIndex = 0; discoverScrollOffset = 0
        personSearchJob?.cancel()
        if (query.isBlank()) { personResults = emptyList(); personSearching = false; personError = null; return }
        if (query.trim().length < 3) {
            personResults = emptyList(); personSearching = false
            personError = "Type at least 3 characters to search"
            return
        }
        personSearchJob = viewModelScope.launch {
            personSearching = true
            runCatching { malPeopleApi.search(query) }
                .onSuccess { personResults = it; personError = null }
                .onFailure {
                    // Same cancellation-isn't-a-failure reasoning as
                    // switching the type dropdown
                    // personSearchJob?.cancel() above.
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    personError = it.message ?: "Search failed"
                }
            personSearching = false
        }
    }

    // Fetch a tapped row's
    // page the instant it's
    // shows PersonDetailScreenSkeleton until onLoaded
    // gate anything before returning;
    //
    // Voice Acting Roles/Anime Staff
    // MAL's own person page
    // to run one via
    // DetailScreen never got that
    // ever bakes in one
    // inconsistent with the row
    fun openPersonDetail(context: Context, malId: Int, onLoaded: (PersonDetail) -> Unit, onError: () -> Unit = {}) {
        personDetailCache[malId]?.let { onLoaded(it); return }
        personDetailLoadingId = malId
        viewModelScope.launch {
            runCatching { malPeopleApi.detail(malId) }
                .onSuccess { personDetailCache[malId] = it; onLoaded(it) }
                .onFailure { error = it.message ?: "Could not load person"; onError() }
            personDetailLoadingId = null
        }
    }

    // Switches the Discover type
    // each have a real
    // runPersonSearch/runCompanySearch); any other value
    // True when the search currently shown for [type] ended in an error (so a re-submit should retry it).
    fun discoverFailed(type: String): Boolean = when (type) {
        "Characters" -> characterError
        "People" -> personError
        "Companies" -> companyError
        "Users" -> userError
        else -> discoverError
    } != null
    fun selectDiscoverType(context: Context, type: String, query: String) {
        when (type) {
            "Anime", "Manga" -> runDiscoverSearch(context, query, type)
            "Characters" -> runCharacterSearch(query)
            "People" -> runPersonSearch(query)
            "Companies" -> runCompanySearch(query)
            "Users" -> runUserSearch(query)
            else -> {
                discoverQuery = query; discoverTypeFilter = type; discoverMode = DiscoverMode.Results
                discoverSearchJob?.cancel(); discoverLoadMoreJob?.cancel(); characterSearchJob?.cancel(); personSearchJob?.cancel(); companySearchJob?.cancel(); userSearchJob?.cancel(); userLoadMoreJob?.cancel()
                discoverResults = emptyList(); characterResults = emptyList(); personResults = emptyList(); companyResults = emptyList(); userResults = emptyList()
                discoverSearching = false; characterSearching = false; personSearching = false; companySearching = false; userSearching = false; userLoadingMore = false
                discoverError = null; characterError = null; personError = null; companyError = null; userError = null; discoverHasMore = false; userHasMore = false
                discoverPaginationSource = DiscoverPaginationSource.None
            }
        }
    }

    // Fetch a tapped row's
    // shape openPersonDetail documents above
    // CharacterDetailScreenSkeleton right away, this
    // can). Animeography/Mangaography rows show
    // actually rendered — no
    // resolveCharacterWorkTitles). Related/Recommended on the
    // DetailScreen never got that
    // ever bakes in one
    // Character inconsistent with the
    fun openCharacterDetail(context: Context, malId: Int, onLoaded: (CharacterDetail) -> Unit, onError: () -> Unit = {}) {
        characterDetailCache[malId]?.let { onLoaded(it); return }
        characterDetailLoadingId = malId
        viewModelScope.launch {
            runCatching { malCharacterApi.detail(malId) }
                .onSuccess { characterDetailCache[malId] = it; onLoaded(it) }
                .onFailure { error = it.message ?: "Could not load character"; onError() }
            characterDetailLoadingId = null
        }
    }

    // Home recommendations row
    var recommendations by mutableStateOf<List<MediaItem>>(emptyList()); private set
    // Trending manga row (manga
    // uses the popularity ranking
    var trendingManga by mutableStateOf<List<MediaItem>>(emptyList()); private set
    private var homeExtrasLoaded = false

    // Ranking chart state
    var rankingType by mutableStateOf(MediaType.Anime); private set
    var rankingSort by mutableStateOf(RankingSort.Score); private set
    var rankingResults by mutableStateOf<List<MediaItem>>(emptyList()); private set
    var rankingLoading by mutableStateOf(false); private set
    var rankingError by mutableStateOf<String?>(null); private set

    // Seasonal chart state
    var seasonalYear by mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)); private set
    var seasonalSeason by mutableStateOf(currentSeasonName()); private set
    var seasonalSort by mutableStateOf(SeasonalSort.Members); private set
    // Continuing anime display filter
    var seasonalContinuingOnly by mutableStateOf(false); private set
    // Raw unfiltered season chart
    var seasonalResults by mutableStateOf<List<MediaItem>>(emptyList()); private set
    var seasonalHasMore by mutableStateOf(false); private set
    var seasonalLoading by mutableStateOf(false); private set
    var seasonalLoadingMore by mutableStateOf(false); private set
    var seasonalError by mutableStateOf<String?>(null); private set
    // Restore scroll on return
    var seasonalScrollIndex by mutableStateOf(0); private set
    var seasonalScrollOffset by mutableStateOf(0); private set
    fun saveSeasonalScroll(index: Int, offset: Int) { seasonalScrollIndex = index; seasonalScrollOffset = offset }

    // Reset chart when leaving
    fun resetSeasonal() {
        seasonalYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        seasonalSeason = currentSeasonName()
        seasonalSort = SeasonalSort.Members
        seasonalContinuingOnly = false
        seasonalResults = emptyList()
        seasonalHasMore = false
        seasonalScrollIndex = 0
        seasonalScrollOffset = 0
        seasonalError = null
    }

    // Match on id AND
    // and can collide (e.g.
    // a safe key here:
    // unrelated title of the
    fun save(item: MediaItem) { items = if (items.any { it.id == item.id && it.type == item.type }) items.map { if (it.id == item.id && it.type == item.type) item else it } else listOf(item) + items }
    fun delete(id: String, type: MediaType) { items = items.filterNot { it.id == id && it.type == type } }
    fun reset() { items = emptyList() }

    fun loadTheme(context: Context) { themeMode = runCatching { ThemeMode.valueOf(settingsPrefs(context).getString("theme_mode", ThemeMode.System.name)!!) }.getOrDefault(ThemeMode.System) }
    fun setTheme(context: Context, mode: ThemeMode) { themeMode = mode; settingsPrefs(context).edit().putString("theme_mode", mode.name).apply() }
    fun loadColorSource(context: Context) { colorSource = runCatching { ColorSource.valueOf(settingsPrefs(context).getString("color_source", ColorSource.AppDefault.name)!!) }.getOrDefault(ColorSource.AppDefault) }
    fun setColorSource(context: Context, source: ColorSource) { colorSource = source; settingsPrefs(context).edit().putString("color_source", source.name).apply() }
    fun loadPaletteStyle(context: Context) { paletteStyle = runCatching { PaletteStyle.valueOf(settingsPrefs(context).getString("palette_style", PaletteStyle.TonalSpot.name)!!) }.getOrDefault(PaletteStyle.TonalSpot) }
    fun setPaletteStyle(context: Context, style: PaletteStyle) { paletteStyle = style; settingsPrefs(context).edit().putString("palette_style", style.name).apply() }
    fun loadCustomColor(context: Context) { customColorHex = settingsPrefs(context).getString("custom_color_hex", "2E51A2") ?: "2E51A2" }
    // Persist only valid hex.
    // user is dragging the
    // pixel of pointer movement
    // call meant every drag
    // Editor/HashMap allocation each frame.
    // live preview swatch/theme) still
    // disk write is pushed
    // collapses a whole drag
    // lifts (or after a
    private var customColorPersistJob: kotlinx.coroutines.Job? = null
    fun setCustomColor(context: Context, hex: String) {
        customColorHex = hex
        if (parseHexColor(hex) == null) return
        customColorPersistJob?.cancel()
        customColorPersistJob = viewModelScope.launch {
            delay(250)
            settingsPrefs(context).edit().putString("custom_color_hex", hex).apply()
        }
    }
    fun loadTitleLanguage(context: Context) { titleLanguage = runCatching { TitleLanguage.valueOf(settingsPrefs(context).getString("title_language", TitleLanguage.Romaji.name)!!) }.getOrDefault(TitleLanguage.Romaji) }
    fun setTitleLanguage(context: Context, lang: TitleLanguage) { titleLanguage = lang; settingsPrefs(context).edit().putString("title_language", lang.name).apply() }
    fun loadListFilter(context: Context) { listFilter = settingsPrefs(context).getString("list_filter", "All") ?: "All" }
    fun setListFilter(context: Context, filter: String) { listFilter = filter; listScrollIndex = 0; listScrollOffset = 0; settingsPrefs(context).edit().putString("list_filter", filter).apply() }
    fun loadNsfwPref(context: Context) { nsfwEnabled = settingsPrefs(context).getBoolean("nsfw_enabled", false) }
    fun setNsfw(context: Context, enabled: Boolean) { nsfwEnabled = enabled; settingsPrefs(context).edit().putBoolean("nsfw_enabled", enabled).apply() }
    var compactList by mutableStateOf(false); private set
    fun loadCompactList(context: Context) { compactList = settingsPrefs(context).getBoolean("compact_list", false) }
    fun setCompactList(context: Context, enabled: Boolean) { compactList = enabled; settingsPrefs(context).edit().putBoolean("compact_list", enabled).apply() }
    fun loadAmoledDark(context: Context) { amoledDark = settingsPrefs(context).getBoolean("amoled_dark", false) }
    fun setAmoledDark(context: Context, enabled: Boolean) { amoledDark = enabled; settingsPrefs(context).edit().putBoolean("amoled_dark", enabled).apply() }

    // Load profile and stats
    fun loadProfile(context: Context) {
        val api = MalApi(context); if (!api.signedIn) { malProfile = null; return }
        profileLoading = true
        viewModelScope.launch { runCatching { api.profile() }.onSuccess { malProfile = it }; profileLoading = false }
    }

    fun load(context: Context) {
        val api = MalApi(context); signedIn = api.signedIn; authChecked = true; if (!signedIn) return
        loading = true
        libraryError = null
        viewModelScope.launch { runCatching { api.library() }.onSuccess { items = it; backfillLibraryThemes(); prefetchAiring(it) }.onFailure { if (items.isEmpty()) libraryError = it.message ?: "Could not load your MAL list" else error = it.message ?: "Could not load your MAL list" }; loading = false }
        loadProfile(context)
    }
    // MalApi.fetchList (the official MAL
    // per item, but those
    // ignores field names it
    // that comes back from
    // left theme/demographic filters unable
    // Tenrai (the Jikan-backed API
    // theme data per title,
    // this "we have the
    // enrich author/studio search rows)
    // library item once per
    // In-memory only, not persisted
    // launch re-runs it, which
    // TenraiApi.getRaw) already caps this
    // so fanning out one
    private fun backfillLibraryThemes() {
        if (libraryThemesBackfilled || items.isEmpty()) return
        libraryThemesBackfilled = true
        val targets = items.filter { it.contentThemes.isEmpty() && it.demographics.isEmpty() }
            .mapNotNull { item -> item.id.toIntOrNull()?.let { intId -> item to intId } }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            val tenrai = TenraiApi()
            val results = coroutineScope {
                targets.map { (item, intId) ->
                    async {
                        val kind = if (item.type == MediaType.Anime) "anime" else "manga"
                        Triple(item.id, item.type, runCatching { tenrai.fetchItemFacets(kind, intId) }.getOrNull())
                    }
                }.awaitAll()
            }
            val byKey = results.mapNotNull { (id, type, facets) -> facets?.let { (id to type) to it } }.toMap()
            if (byKey.isNotEmpty()) {
                items = items.map { item -> byKey[item.id to item.type]?.let { f -> item.copy(contentThemes = f.contentThemes, demographics = f.demographics) } ?: item }
            }
        }
    }
    fun saveLive(context: Context, item: MediaItem) {
        val stamped = item.copy(updatedAt = nowIso(), inUserList = true)
        save(stamped)
        if (signedIn) viewModelScope.launch { runCatching { MalApi(context).update(stamped) }.onFailure { error = "MAL sync failed: ${it.message ?: "unknown error"}" } }
    }
    // Delete mirrors local-first save
    fun deleteLive(context: Context, item: MediaItem) {
        delete(item.id, item.type)
        if (signedIn) viewModelScope.launch { runCatching { MalApi(context).deleteEntry(item) }.onFailure { error = "MAL sync failed: ${it.message ?: "unknown error"}" } }
    }
    fun signOut(context: Context) { MalApi(context).signOut(); signedIn = false; items = emptyList(); malProfile = null; libraryThemesBackfilled = false; clearProfileFriendsFavoritesCache(); clearFriendProfileCache() }

    // Load home browse rows
    // force = Home's pull-to-refresh: reload even when already loaded. A failed load (e.g. no network)
    // resets the loaded flag so the next attempt retries, and never wipes rows that already loaded.
    fun loadDiscoverBrowse(context: Context, force: Boolean = false) {
        // Reuse one MalApi instance
        // instead of constructing a
        // caches SharedPreferences instances by
        val api = MalApi(context)
        if ((discoverBrowseLoaded && !force) || discoverBrowseLoading || !api.signedIn) return
        discoverBrowseLoaded = true
        discoverBrowseLoading = true
        discoverBrowseError = null
        viewModelScope.launch {
            // These two endpoints don't
            // them one after another
            // fully returned. Home's "Airing
            // on discoverNewSeason, so that
            // Home had anything to
            // loadStacksHome() already does below
            runCatching {
                coroutineScope {
                    val season = async { api.seasonalAnime(100) }
                    val up = async { api.upcomingAnime(10) }
                    season.await() to up.await()
                }
            }
                .onSuccess { (season, up) -> discoverNewSeason = season; discoverUpcoming = up; discoverBrowseError = null }
                .onFailure { discoverBrowseError = it.message ?: "Could not load Discover"; discoverBrowseLoaded = false }
            discoverBrowseLoading = false
        }
    }
    // Load recommendations + trending
    fun loadHomeExtras(context: Context, force: Boolean = false) {
        val api = MalApi(context)
        if ((homeExtrasLoaded && !force) || !api.signedIn) return
        homeExtrasLoaded = true
        // A failed fetch (e.g. no network) resets the flag so the next attempt retries; rows that
        // already loaded are kept.
        viewModelScope.launch { runCatching { api.animeSuggestions(100) }.onSuccess { recommendations = it }.onFailure { homeExtrasLoaded = false } }
        viewModelScope.launch { runCatching { api.ranking(MediaType.Manga, "bypopularity", limit = 10) }.onSuccess { trendingManga = it }.onFailure { homeExtrasLoaded = false } }
    }
    // (Re)run ranking chart
    fun loadRanking(context: Context, type: MediaType, sort: RankingSort) {
        rankingType = type; rankingSort = if (type == MediaType.Manga && sort == RankingSort.Upcoming) RankingSort.Score else sort
        val api = MalApi(context)
        if (!api.signedIn) { rankingError = "Sign in from Profile to view rankings"; return }
        viewModelScope.launch {
            rankingLoading = true
            runCatching { api.ranking(rankingType, rankingSort.apiValue()) }
                .onSuccess { rankingResults = it; rankingError = null }
                .onFailure { rankingError = it.message ?: "Could not load ranking" }
            rankingLoading = false
        }
    }
    // (Re)run seasonal chart
    fun loadSeasonal(context: Context, year: Int = seasonalYear, season: SeasonName = seasonalSeason, sort: SeasonalSort = seasonalSort, continuingOnly: Boolean = seasonalContinuingOnly) {
        seasonalYear = year; seasonalSeason = season; seasonalSort = sort; seasonalContinuingOnly = continuingOnly
        val api = MalApi(context)
        if (!api.signedIn) { seasonalError = "Sign in from Profile to browse seasons"; return }
        viewModelScope.launch {
            seasonalLoading = true
            runCatching { api.seasonalAnime(year, season.api, sort = sort.api) }
                // Not reconciled against the
                // vm.trackedStatus() lookup at render
                // ScheduleRow), so it stays
                .onSuccess { seasonalResults = it.items; seasonalHasMore = it.hasMore; seasonalError = null }
                .onFailure { seasonalError = it.message ?: "Could not load season"; seasonalHasMore = false }
            seasonalLoading = false
        }
    }

    // Load more season page
    fun loadMoreSeasonal(context: Context) {
        if (seasonalLoading || seasonalLoadingMore || !seasonalHasMore) return
        val api = MalApi(context)
        if (!api.signedIn) return
        viewModelScope.launch {
            seasonalLoadingMore = true
            runCatching { api.seasonalAnime(seasonalYear, seasonalSeason.api, offset = seasonalResults.size, sort = seasonalSort.api) }
                // Not reconciled against the
                .onSuccess { seasonalResults = seasonalResults + it.items; seasonalHasMore = it.hasMore }
                .onFailure { seasonalHasMore = false }
            seasonalLoadingMore = false
        }
    }
    // Title suggestions for the
    // These are for autofilling
    // actual search via runDiscoverSearch,
    fun fetchDiscoverSuggestions(context: Context, query: String, type: String) {
        discoverSuggestJob?.cancel()
        if (query.isBlank()) { discoverSuggestions = emptyList(); return }
        // Characters / People / Companies / Users: suggest the names the real search would list first.
        // These are scraped (MAL needs 3+ characters), so they get a longer debounce than the title API.
        if (type != "Anime" && type != "Manga") {
            if (query.trim().length < 3) { discoverSuggestions = emptyList(); return }
            discoverSuggestJob = viewModelScope.launch {
                delay(350)
                runCatching {
                    val names = when (type) {
                        "Characters" -> malCharacterApi.search(query).map { it.name }
                        "People" -> malPeopleApi.search(query).map { it.name }
                        "Companies" -> malCompanyApi.search(query).map { it.name }
                        "Users" -> malUserApi.search(query).users.map { it.username }
                        else -> emptyList()
                    }
                    names.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.take(5)
                }.onSuccess { discoverSuggestions = it }.onFailure { discoverSuggestions = emptyList() }
            }
            return
        }
        val api = MalApi(context)
        if (!api.signedIn) { discoverSuggestions = emptyList(); return }
        discoverSuggestJob = viewModelScope.launch {
            delay(100) // debounce so we're not
            val t = when (type) { "Anime" -> MediaType.Anime; "Manga" -> MediaType.Manga; else -> null }
            runCatching { api.suggestTitles(query, t, preferEnglish = titleLanguage == TitleLanguage.English) }
                .onSuccess { discoverSuggestions = it }
                .onFailure { discoverSuggestions = emptyList() }
        }
    }
    fun clearDiscoverSuggestions() { discoverSuggestJob?.cancel(); discoverSuggestions = emptyList() }
    // Recent Discover searches per type (Anime, Manga, Characters...), newest first, max 15 each.
    // Stored in the settings prefs as one JSON array per type under "search_history_<type>".
    var searchHistoryByType by mutableStateOf<Map<String, List<String>>>(emptyMap()); private set
    fun searchHistoryFor(type: String): List<String> = searchHistoryByType[type] ?: emptyList()
    fun loadSearchHistory(context: Context) {
        val prefix = "search_history_"
        searchHistoryByType = settingsPrefs(context).all
            .filterKeys { it.startsWith(prefix) }
            .mapNotNull { (key, value) ->
                runCatching {
                    val arr = org.json.JSONArray(value as String)
                    key.removePrefix(prefix) to List(arr.length()) { arr.getString(it) }
                }.getOrNull()
            }.toMap()
    }
    private fun saveSearchHistory(context: Context, type: String, list: List<String>) {
        searchHistoryByType = searchHistoryByType + (type to list)
        settingsPrefs(context).edit().putString("search_history_$type", org.json.JSONArray(list).toString()).apply()
    }
    fun addSearchHistory(context: Context, type: String, query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        saveSearchHistory(context, type, (listOf(q) + searchHistoryFor(type).filterNot { it.equals(q, ignoreCase = true) }).take(15))
    }
    fun removeSearchHistory(context: Context, type: String, query: String) = saveSearchHistory(context, type, searchHistoryFor(type).filterNot { it == query })
    fun clearSearchHistory(context: Context, type: String) = saveSearchHistory(context, type, emptyList())

    // Switch to results page
    fun runDiscoverSearch(context: Context, query: String, type: String, filters: DiscoverFilters = discoverFilters) {
        discoverQuery = query; discoverTypeFilter = type; discoverFilters = filters; discoverMode = DiscoverMode.Results
        // Reset scroll for search
        discoverScrollIndex = 0; discoverScrollOffset = 0
        discoverSuggestJob?.cancel(); discoverSuggestions = emptyList()
        discoverSearchJob?.cancel()
        discoverLoadMoreJob?.cancel()
        discoverHasMore = false; discoverPaginationSource = DiscoverPaginationSource.None
        if (query.isBlank() && !filters.isActive()) { discoverResults = emptyList(); discoverSearching = false; discoverError = null; return }
        // MAL's own search endpoint
        // (see MalApi.searchKind), which otherwise
        // failed (400): ..." message.
        // endpoint — creator/genre-filter searches
        // only a problem when
        if (query.isNotBlank() && query.trim().length < 3 && !filters.isActive()) {
            discoverResults = emptyList(); discoverSearching = false
            discoverError = "Type at least 3 characters to search"
            return
        }
        val api = MalApi(context)
        if (!api.signedIn) { discoverError = "Sign in from Profile to search MyAnimeList"; return }
        discoverSearchJob = viewModelScope.launch {
            discoverSearching = true
            discoverHasMore = false; discoverPaginationSource = DiscoverPaginationSource.None
            val t = when (type) { "Anime" -> MediaType.Anime; "Manga" -> MediaType.Manga; else -> null }
            runCatching {
                val results =
                // Studio (anime) / author
                // company or person id
                // scrape that studio's/person's own
                // credited works — two
                // no Tenrai/third-party API involved
                // Raw (pre-filter) results are
                // so re-applying filters (Advanced
                // etc.) with the same
                // re-filters the cached list,
                //
                // This has to be
                // after: whenever someone types
                // search bar (the natural
                // original ordering that branch
                // actually resolves the creator
                // at all. The scrape
                    // choosing to call it
                    if (filters.creator.isNotBlank()) {
                        val creatorKey = filters.creator.trim().lowercase()
                        val animeResults = if (t == MediaType.Manga) emptyList() else creatorSearchCache.getOrPut(MediaType.Anime to creatorKey) {
                            val malCompany = MalCompanyApi()
                            val studioResults = runCatching {
                                val companyId = malCompany.searchCompany(filters.creator)
                                if (companyId == null) emptyList() else malCompany.fetchWorks(companyId, filters.creator)
                            }.getOrElse { emptyList() }
                            // Fall back to the
                            // by matches()) only if
                            // lookup failure still shows
                            studioResults.ifEmpty {
                                coroutineScope {
                                    listOf("all", "bypopularity", "favorite").map { rankType -> async { api.ranking(MediaType.Anime, rankType, limit = 500) } }
                                }.awaitAll().flatten()
                            }
                        }
                        val mangaResults = if (t == MediaType.Anime) emptyList() else creatorSearchCache.getOrPut(MediaType.Manga to creatorKey) {
                            val malPeople = MalPeopleApi()
                            val authorResults = runCatching {
                                val personId = malPeople.searchPerson(filters.creator)
                                if (personId == null) emptyList() else malPeople.fetchCreditedWorks("manga", personId, filters.creator)
                            }.getOrElse { emptyList() }
                            // Same reasoning: fall back
                            // only when the author
                            authorResults.ifEmpty {
                                coroutineScope {
                                    listOf("all", "bypopularity", "favorite", "manga", "novels", "oneshots", "doujin", "manhwa", "manhua").map { rankType ->
                                        async { api.ranking(MediaType.Manga, rankType, limit = 500) }
                                    }
                                }.awaitAll().flatten()
                            }
                        }
                        (animeResults + mangaResults).distinctBy { it.id to it.type }
                    }
                    else if (query.isNotBlank()) {
                        // The only branch backed
                        // record that so loadMoreDiscoverSearch()
                        val page = api.search(query, t)
                        discoverPaginationSource = DiscoverPaginationSource.TitleSearch; discoverHasMore = page.hasMore
                        page.items
                    }
                    // Search via genre/theme/demographic filters,
                    // anime.php/manga.php advanced search (MalGenreApi)
                    // gets ANDed together and
                    // format/status, rather than the
                    // only handled a single
                    // pool (capped at each
                    // -> id lookup itself
                    // rather than Tenrai —
                    // slow part of this
                    else if (filters.genres.isNotEmpty() || filters.themes.isNotEmpty() || filters.demographics.isNotEmpty()) {
                        val malGenre = MalGenreApi()
                        val genreLookup = MalGenreLookup() // static name->id lookup table,
                        val kinds = t?.let { listOf(if (it == MediaType.Anime) "anime" else "manga") } ?: listOf("anime", "manga")
                        // "All" media type can't
                        // don't share a genre
                        // paginated searches — this
                        // Each kind's ids are
                        // resolved a second time
                        // resolveGenreIds already ran once
                        val perKind = coroutineScope {
                            kinds.map { kind ->
                                async {
                                    val ids = runCatching { genreLookup.resolveGenreIds(kind, filters.genres, filters.themes, filters.demographics) }.getOrElse { emptyList() }
                                    if (ids.isEmpty()) null else runCatching {
                                        malGenre.search(kind, ids, malTypeCode(kind, filters.format), malStatusCode(filters.airingStatus, kind), page = 1, includeAdult = nsfwEnabled, sort = discoverSort)
                                    }.getOrNull()?.let { Triple(kind, ids, it) }
                                }
                            }.awaitAll().filterNotNull()
                        }
                        val singleKind = kinds.singleOrNull()
                        if (singleKind != null && perKind.isNotEmpty()) {
                            val (_, ids, page) = perKind.first()
                            discoverPaginationSource = DiscoverPaginationSource.MalGenreFiltered
                            discoverHasMore = page.hasMore
                            discoverGenreKind = singleKind
                            discoverGenreIds = ids
                            page.items
                        } else if (perKind.isNotEmpty()) {
                            // "All" media type: no
                            // shape doesn't support loadMoreDiscoverSearch
                            // the old multi-kind fallback
                            perKind.flatMap { (_, _, page) -> page.items }.distinctBy { it.id }
                        } else {
                            // Genre/theme/demographic name didn't resolve
                            // request failed outright —
                            // (filtered client-side by matches())
                            // something instead of a
                            coroutineScope {
                                (t?.let { listOf(it) } ?: MediaType.entries.toList()).flatMap { mt ->
                                    listOf("all", "bypopularity", "favorite").map { rankType -> async { api.ranking(mt, rankType, limit = 500) } }
                                }.awaitAll().flatten()
                            }.distinctBy { it.id }
                        }
                    }
                    // Merge multiple ranking charts
                    else coroutineScope {
                        (t?.let { listOf(it) } ?: MediaType.entries.toList()).flatMap { mt ->
                            val rankTypes = if (mt == MediaType.Anime)
                                listOf("all", "bypopularity", "favorite", "airing", "upcoming", "tv", "ova", "movie", "special")
                            else
                                listOf("all", "bypopularity", "favorite", "manga", "novels", "oneshots", "doujin", "manhwa", "manhua")
                            rankTypes.map { rankType -> async { api.ranking(mt, rankType, limit = 500) } }
                        }.awaitAll().flatten()
                    }.distinctBy { it.id }
                // Resolve MalGenreApi's blank English
                // the results are ever
                // already comes back with
                val enriched = resolveEnglishTitles(context, results)
                // Sort once, here, at
                // visibleDiscoverResults). Deliberately NOT reconciled
                // anymore: that used to
                // discoverResults, which then stayed
                // title elsewhere (or, worse,
                // baked copy still had
                // from a live vm.trackedStatus()
                enriched.sortedForDiscover(discoverSort, titleLanguage, query)
            }
                .onSuccess { discoverResults = it; discoverError = null }
                .onFailure {
                    // Cancellation isn't a real
                    // supersedes this one (e.g.
                    // loading cancels this job
                    // runCatching catches CancellationException like
                    // without this check the
                    // "StandaloneCoroutine was cancelled" right
                    // results had already rendered.
                    // silently instead, the way
                    if (it is kotlinx.coroutines.CancellationException) throw it
                    discoverError = it.message ?: "Search failed"; discoverHasMore = false; discoverPaginationSource = DiscoverPaginationSource.None
                }
            discoverSearching = false
        }
    }
    // Load next page of
    // real, further-paginated search (see
    fun loadMoreDiscoverSearch(context: Context) {
        if (discoverSearching || discoverLoadingMore || !discoverHasMore) return
        when (discoverPaginationSource) {
            DiscoverPaginationSource.TitleSearch -> loadMoreTitleSearch(context)
            DiscoverPaginationSource.MalGenreFiltered -> loadMoreGenreFiltered(context)
            DiscoverPaginationSource.None -> {}
        }
    }
    // Resolves English titles for
    // leaves titleEnglish blank —
    // patched list. Callers now
    // person with Title Language
    // then flip to English
    // behind it) was the
    // search, but it always
    // itself does cost real
    // trip — see MalApi.englishTitles),
    // raised: this path is
    // No-ops entirely when Title
    // titleEnglish otherwise, so there's
    // for the already-common case
    // ranking / creator search
    private suspend fun resolveEnglishTitles(context: Context, items: List<MediaItem>): List<MediaItem> {
        if (titleLanguage != TitleLanguage.English) return items
        val targets = items.filter { it.titleEnglish.isBlank() }
        if (targets.isEmpty()) return items
        val byKind = targets.groupBy { if (it.type == MediaType.Anime) "anime" else "manga" }
        val resolvedByKind = coroutineScope {
            byKind.map { (kind, list) ->
                async { kind to runCatching { MalApi(context).englishTitles(kind, list.mapNotNull { it.id.toIntOrNull() }) }.getOrElse { emptyMap() } }
            }.awaitAll()
        }.toMap()
        if (resolvedByKind.values.all { it.isEmpty() }) return items
        return items.map { item ->
            val intId = item.id.toIntOrNull()
            if (item.titleEnglish.isBlank() && intId != null) {
                val kind = if (item.type == MediaType.Anime) "anime" else "manga"
                resolvedByKind[kind]?.get(intId)?.takeIf { it.isNotBlank() }?.let { item.copy(titleEnglish = it) } ?: item
            } else item
        }
    }
    // English titles for a set of anime ids, for screens that only have MAL-scraped (romaji) titles
    // and resolve them lazily for whatever is on screen (Company page's grid). Empty unless Title
    // Language is English; backed by the same id-keyed cache resolveEnglishTitles uses, so ids
    // already looked up elsewhere cost no request.
    suspend fun englishTitlesFor(context: Context, ids: List<Int>, kind: String = "anime"): Map<Int, String> {
        if (titleLanguage != TitleLanguage.English || ids.isEmpty()) return emptyMap()
        return runCatching { MalApi(context).englishTitles(kind, ids) }.getOrDefault(emptyMap())
    }
    // Kicks off (and caches)
    // soon as the filter
    // MalGenreLookup.GenreFacetCache. Scraped straight off
    // filter panel (one request
    // comment), so prewarming here
    // it right when Apply
    fun prewarmGenreLookup() {
        val genreLookup = MalGenreLookup()
        viewModelScope.launch { genreLookup.prewarmGenreNames("anime") }
        viewModelScope.launch { genreLookup.prewarmGenreNames("manga") }
    }
    private fun loadMoreTitleSearch(context: Context) {
        val api = MalApi(context)
        if (!api.signedIn) return
        val t = when (discoverTypeFilter) { "Anime" -> MediaType.Anime; "Manga" -> MediaType.Manga; else -> null }
        discoverLoadMoreJob = viewModelScope.launch {
            discoverLoadingMore = true
            runCatching { api.search(discoverQuery, t, offset = discoverResults.size) }
                // Reconcile against user's library,
                // and sort only the
                // Never re-sorts the already-displayed
                // already on screen jump
                .onSuccess { page ->
                    val existingKeys = discoverResults.mapTo(HashSet()) { it.id to it.type }
                    // Not reconciled against the
                    val newItems = page.items
                        .filter { (it.id to it.type) !in existingKeys }
                        .distinctBy { it.id to it.type }
                        .sortedForDiscover(discoverSort, titleLanguage, discoverQuery)
                    discoverResults = discoverResults + newItems
                    discoverHasMore = page.hasMore
                }
                .onFailure { discoverHasMore = false }
            discoverLoadingMore = false
        }
    }
    private fun loadMoreGenreFiltered(context: Context) {
        val kind = discoverGenreKind ?: return
        val ids = discoverGenreIds.ifEmpty { return }
        // MAL's own advanced-search pager
        // MalGenreApi.pageSize) — there's no
        // the next page number
        val nextPage = (discoverResults.size / MalGenreApi().pageSize) + 1
        discoverLoadMoreJob = viewModelScope.launch {
            discoverLoadingMore = true
            runCatching {
                MalGenreApi().search(kind, ids, malTypeCode(kind, discoverFilters.format), malStatusCode(discoverFilters.airingStatus, kind), page = nextPage, includeAdult = nsfwEnabled, sort = discoverSort)
            }
                // Same reasoning as loadMoreTitleSearch:
                // the already-displayed items instead
                .onSuccess { page ->
                    val existingKeys = discoverResults.mapTo(HashSet()) { it.id to it.type }
                    // Not reconciled against the
                    val newItemsRaw = page.items
                        .filter { (it.id to it.type) !in existingKeys }
                        .distinctBy { it.id to it.type }
                    // Resolved before appending —
                    // by scrolling doesn't flash
                    val newItems = resolveEnglishTitles(context, newItemsRaw).sortedForDiscover(discoverSort, titleLanguage, discoverQuery)
                    discoverResults = discoverResults + newItems
                    discoverHasMore = page.hasMore
                }
                .onFailure { discoverHasMore = false }
            discoverLoadingMore = false
        }
    }
    // Return to browse view
    fun exitDiscoverSearch() {
        discoverSearchPageOpen = false
        discoverSort = DiscoverSort.Relevance
        discoverSearchJob?.cancel()
        discoverLoadMoreJob?.cancel()
        discoverSuggestJob?.cancel(); discoverSuggestions = emptyList()
        // A fresh search always starts on Anime again, instead of remembering the last type used.
        discoverTypeFilter = "Anime"
        discoverMode = DiscoverMode.Browse; discoverQuery = ""; discoverResults = emptyList(); discoverFilters = DiscoverFilters(); discoverError = null
        discoverHasMore = false; discoverLoadingMore = false; discoverPaginationSource = DiscoverPaginationSource.None
        discoverGenreKind = null; discoverGenreIds = emptyList()
        characterSearchJob?.cancel(); characterResults = emptyList(); characterError = null; characterSearching = false
        personSearchJob?.cancel(); personResults = emptyList(); personError = null; personSearching = false
        companySearchJob?.cancel(); companyResults = emptyList(); companyError = null; companySearching = false
        userSearchJob?.cancel(); userLoadMoreJob?.cancel(); userResults = emptyList(); userError = null; userSearching = false; userLoadingMore = false; userHasMore = false; userFilters = UserSearchFilters(); userSearchPage = 0
        // Drop the raw studio/author
        // whole process — it
        // page didn't re-scrape MAL.
        // gone, and holding onto
        // the session just grows
        creatorSearchCache.clear()
    }

    // Forum browsing state hoisted
    var forumMode by mutableStateOf(ForumMode.Boards); private set
    var forumCategories by mutableStateOf<List<ForumCategory>>(emptyList()); private set
    var forumBoardsLoading by mutableStateOf(false); private set
    var forumBoardsError by mutableStateOf<String?>(null); private set
    private var forumBoardsLoaded = false
    // Blank title means search
    var forumBoardTitle by mutableStateOf(""); private set
    var forumBoardId by mutableStateOf<Int?>(null); private set
    var forumSubboards by mutableStateOf<List<ForumSubboard>>(emptyList()); private set
    var forumSubboardId by mutableStateOf<Int?>(null); private set
    var forumQuery by mutableStateOf(""); private set
    var forumTopics by mutableStateOf<List<ForumTopic>>(emptyList()); private set
    var forumTopicsLoading by mutableStateOf(false); private set
    var forumTopicsError by mutableStateOf<String?>(null); private set
    var forumHasMore by mutableStateOf(false); private set
    var forumLoadingMore by mutableStateOf(false); private set
    private var forumTopicsJob: kotlinx.coroutines.Job? = null
    private var forumLoadMoreJob: kotlinx.coroutines.Job? = null
    // Forum scroll position slots
    var forumBoardsScrollIndex by mutableStateOf(0); private set
    var forumBoardsScrollOffset by mutableStateOf(0); private set
    fun saveForumBoardsScroll(index: Int, offset: Int) { forumBoardsScrollIndex = index; forumBoardsScrollOffset = offset }
    var forumTopicsScrollIndex by mutableStateOf(0); private set
    var forumTopicsScrollOffset by mutableStateOf(0); private set
    fun saveForumTopicsScroll(index: Int, offset: Int) { forumTopicsScrollIndex = index; forumTopicsScrollOffset = offset }
    private val forumTopicScrollPositions = mutableMapOf<Int, Pair<Int, Int>>()
    fun forumTopicScrollFor(topicId: Int): Pair<Int, Int> = forumTopicScrollPositions[topicId] ?: (0 to 0)
    fun saveForumTopicScroll(topicId: Int, index: Int, offset: Int) { forumTopicScrollPositions[topicId] = index to offset }

    // Load forum board hierarchy
    fun loadForumBoards(context: Context, force: Boolean = false) {
        val api = MalApi(context)
        if ((forumBoardsLoaded && !force) || !api.signedIn) return
        forumBoardsLoaded = true
        forumBoardsLoading = true
        viewModelScope.launch {
            try {
                runCatching { api.forumBoards() }
                    .onSuccess { forumCategories = it; forumBoardsError = null }
                    .onFailure {
                        // runCatching also catches CancellationException; a cancelled load is not an
                        // error ("StandaloneCoroutine was cancelled"), so let it propagate.
                        if (it is kotlinx.coroutines.CancellationException) throw it
                        forumBoardsLoaded = false // allow another try instead of staying empty forever
                        forumBoardsError = it.message ?: "Could not load forums"
                    }
            } finally {
                forumBoardsLoading = false
            }
        }
    }
    // Open board's topic list
    fun openForumBoard(context: Context, board: ForumBoard) {
        forumMode = ForumMode.Topics
        forumBoardTitle = board.title; forumBoardId = board.id; forumSubboards = board.subboards; forumSubboardId = null; forumQuery = ""
        forumTopicsScrollIndex = 0; forumTopicsScrollOffset = 0
        runForumTopics(context)
    }
    // Narrow to one subboard
    fun openForumSubboard(context: Context, subboardId: Int?) {
        forumSubboardId = subboardId
        forumTopicsScrollIndex = 0; forumTopicsScrollOffset = 0
        runForumTopics(context)
    }
    // Cross-board keyword search
    fun runForumSearch(context: Context, query: String) {
        forumMode = ForumMode.Topics
        forumBoardTitle = ""; forumBoardId = null; forumSubboards = emptyList(); forumSubboardId = null; forumQuery = query
        forumTopicsScrollIndex = 0; forumTopicsScrollOffset = 0
        runForumTopics(context)
    }
    // Is News Discussion board?
    val forumIsNewsBoard: Boolean get() = forumBoardTitle.equals("News Discussion", ignoreCase = true)
    private fun runForumTopics(context: Context) {
        forumTopicsJob?.cancel(); forumLoadMoreJob?.cancel()
        forumLoadingMore = false
        val api = MalApi(context)
        if (!api.signedIn) { forumTopicsError = "Sign in from Profile to browse the forums"; return }
        val newsBoard = forumIsNewsBoard
        forumTopicsError = null
        forumTopicsJob = viewModelScope.launch {
            forumTopicsLoading = true
            try {
                runCatching { api.forumTopics(boardId = forumBoardId, subboardId = forumSubboardId, query = forumQuery, withThumbnails = newsBoard) }
                    .onSuccess { forumTopics = it.items; forumHasMore = it.hasMore; forumTopicsError = null }
                    .onFailure {
                        // A newer load (or leaving the board) cancels this one. That must not surface as an
                        // error, and it must not switch the spinner off while the newer load is running.
                        if (it is kotlinx.coroutines.CancellationException) throw it
                        forumTopicsError = it.message ?: "Could not load topics"
                    }
            } finally {
                // Only the newest job owns the loading flag (a cancelled older one lands here too).
                if (forumTopicsJob === coroutineContext[kotlinx.coroutines.Job]) forumTopicsLoading = false
            }
        }
    }
    // Load more forum topics
    fun loadMoreForumTopics(context: Context) {
        if (forumTopicsLoading || forumLoadingMore || !forumHasMore) return
        val api = MalApi(context); if (!api.signedIn) return
        val newsBoard = forumIsNewsBoard
        forumLoadMoreJob = viewModelScope.launch {
            forumLoadingMore = true
            try {
                runCatching { api.forumTopics(boardId = forumBoardId, subboardId = forumSubboardId, query = forumQuery, offset = forumTopics.size, withThumbnails = newsBoard) }
                    .onSuccess { forumTopics = forumTopics + it.items; forumHasMore = it.hasMore }
                    .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; forumHasMore = false }
            } finally {
                forumLoadingMore = false
            }
        }
    }
    // Return to board list
    fun exitForumTopics() {
        forumTopicsJob?.cancel(); forumLoadMoreJob?.cancel()
        forumTopicsLoading = false; forumLoadingMore = false
        forumMode = ForumMode.Boards; forumBoardTitle = ""; forumBoardId = null; forumSubboards = emptyList(); forumSubboardId = null; forumQuery = ""
        forumTopics = emptyList(); forumTopicsError = null; forumHasMore = false
    }
    // Jump to News board
    fun openNewsBoard(context: Context) {
        viewModelScope.launch {
            val cached = forumCategories.flatMap { it.boards }.firstOrNull { it.title.equals("News Discussion", ignoreCase = true) }
            val board = cached ?: run {
                val fetched = runCatching { MalApi(context).forumBoards() }.getOrNull() ?: return@run null
                forumCategories = fetched; forumBoardsLoaded = true
                fetched.flatMap { it.boards }.firstOrNull { it.title.equals("News Discussion", ignoreCase = true) }
            }
            board?.let { openForumBoard(context, it) }
        }
    }
    // Home snapshots row state
    var newsSnapshots by mutableStateOf<List<NewsSnapshot>>(emptyList()); private set
    var newsSnapshotsLoading by mutableStateOf(false); private set
    private var newsSnapshotsLoaded = false
    fun loadNewsSnapshots(context: Context, force: Boolean = false) {
        val api = MalApi(context)
        if ((newsSnapshotsLoaded && !force) || !api.signedIn) return
        // Last launch's row straight away, so Home isn't empty while the fresh one loads (its images are in the
        // image cache already); the fresh row replaces it as soon as it arrives.
        if (newsSnapshots.isEmpty()) newsSnapshots = readCachedNewsSnapshots(context)
        newsSnapshotsLoaded = true
        newsSnapshotsLoading = true
        viewModelScope.launch {
            runCatching { api.newsSnapshots() }
                .onSuccess { fresh -> if (fresh.isNotEmpty()) { newsSnapshots = fresh; saveNewsSnapshots(context, fresh) } }
                // Fail silently, no banner
                .onFailure { newsSnapshotsLoaded = false }
            newsSnapshotsLoading = false
        }
    }

    private fun readCachedNewsSnapshots(context: Context): List<NewsSnapshot> = runCatching {
        val arr = org.json.JSONArray(settingsPrefs(context).getString("home_news_snapshots", null) ?: return emptyList())
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val image = o.optString("img")
            if (image.isBlank()) null else NewsSnapshot(topicId = o.optInt("id"), title = o.optString("title"), imageUrl = image)
        }
    }.getOrDefault(emptyList())
    private fun saveNewsSnapshots(context: Context, snapshots: List<NewsSnapshot>) {
        val arr = org.json.JSONArray()
        snapshots.forEach { arr.put(org.json.JSONObject().put("id", it.topicId).put("title", it.title).put("img", it.imageUrl)) }
        settingsPrefs(context).edit().putString("home_news_snapshots", arr.toString()).apply()
    }

    // Home's compact "Last Updated List" + the full History screen reached
    // via "See more" — scraped from myanimelist.net/history/{username},
    // episode/chapter-level activity not exposed by the official API or
    // Jikan at all. Needs the logged-in session cookie (same as
    // loadProfileFriendsFavorites), not just the signed-in check
    // newsSnapshots/homeAnnouncement use above.
    var history by mutableStateOf<List<MalHistoryEntry>>(emptyList()); private set
    var historyLoading by mutableStateOf(false); private set
    private var historyLoadedUsername: String? = null
    fun loadHistory(context: Context, username: String, force: Boolean = false) {
        if (username.isBlank() || historyLoading) return
        if (!MalSessionCookie(context).has()) return
        if (!force && historyLoadedUsername == username && history.isNotEmpty()) return
        historyLoadedUsername = username
        historyLoading = true
        viewModelScope.launch {
            runCatching { MalHistoryScrapeApi(context).history(username) }
                .onSuccess { history = it }
                // Fail silently, no banner — same as newsSnapshots below
                .onFailure { e -> if (e is MalSessionExpired) MalSessionCookie(context).clear(); historyLoadedUsername = null }
            historyLoading = false
        }
    }

    // Home's "MAL Announcement" card. Same signed-in gate as newsSnapshots
    // since it goes through the same official forum API.
    var homeAnnouncement by mutableStateOf<ForumTopic?>(null); private set
    var homeAnnouncementLoading by mutableStateOf(false); private set
    private var homeAnnouncementLoaded = false
    fun loadHomeAnnouncement(context: Context, force: Boolean = false) {
        val api = MalApi(context)
        if ((homeAnnouncementLoaded && !force) || !api.signedIn) return
        homeAnnouncementLoaded = true
        homeAnnouncementLoading = true
        viewModelScope.launch {
            runCatching { api.homeAnnouncement() }
                .onSuccess { homeAnnouncement = it }
                // Fail silently, no banner
                .onFailure { homeAnnouncementLoaded = false }
            homeAnnouncementLoading = false
        }
    }

    // Home "Featured Articles" row,
    // homepage widget (see MalDetailScrapeApi.fetchHomeFeaturedArticles),
    // same DetailFeaturedArticleCard DetailScreen's "Recent
    // already uses. A plain
    // the official (OAuth) API,
    // this isn't gated behind
    var homeFeaturedArticles by mutableStateOf<List<FeaturedArticleEntry>>(emptyList()); private set
    var homeFeaturedArticlesLoading by mutableStateOf(false); private set
    private var homeFeaturedArticlesLoaded = false
    fun loadHomeFeaturedArticles(force: Boolean = false) {
        if (homeFeaturedArticlesLoaded && !force) return
        homeFeaturedArticlesLoaded = true
        homeFeaturedArticlesLoading = true
        viewModelScope.launch {
            runCatching { MalDetailScrapeApi().fetchHomeFeaturedArticles(limit = 3) }
                .onSuccess { homeFeaturedArticles = it }
                // Fail silently, no banner
                .onFailure { homeFeaturedArticlesLoaded = false }
            homeFeaturedArticlesLoading = false
        }
    }

    // Full "Featured Articles" browse grid — opened from Home's "View
    // more". Same page/hasMore/loadingMore/scroll-restore shape as the
    // forum topics list above, just backed by MalDetailScrapeApi's
    // scraped pagination instead of a signed-in JSON API, so it works
    // whether or not the person is signed in.
    var featuredArticles by mutableStateOf<List<FeaturedArticleEntry>>(emptyList()); private set
    var featuredArticlesLoading by mutableStateOf(false); private set
    var featuredArticlesLoadingMore by mutableStateOf(false); private set
    var featuredArticlesHasMore by mutableStateOf(false); private set
    var featuredArticlesError by mutableStateOf<String?>(null); private set
    private var featuredArticlesPage = 1
    private var featuredArticlesLoaded = false
    var featuredArticlesScrollIndex by mutableStateOf(0); private set
    var featuredArticlesScrollOffset by mutableStateOf(0); private set
    fun saveFeaturedArticlesScroll(index: Int, offset: Int) { featuredArticlesScrollIndex = index; featuredArticlesScrollOffset = offset }

    // Per-article reading position (article url -> vertical scroll px) for
    // the single-article reader (FeaturedArticleScreen). Unlike the grid's
    // scroll above, this needs to be keyed per-url rather than a single
    // index/offset pair, since any number of articles can be opened and
    // left mid-read across a session (tap a link that opens the browser or
    // an anime/manga Detail page on top, then come back — same idea as the
    // grid's scroll-restore, just per-article instead of one global slot).
    private val featuredArticleScrollPositions = mutableStateMapOf<String, Int>()
    fun featuredArticleScrollFor(url: String): Int = featuredArticleScrollPositions[url] ?: 0
    fun saveFeaturedArticleScroll(url: String, value: Int) { featuredArticleScrollPositions[url] = value }

    // Submitted text query — set by the search icon's expandable field.
    // Mutually exclusive with the tag filter below (submitting a search
    // clears any selected tag, and vice versa).
    var featuredArticlesQuery by mutableStateOf(""); private set

    // Tag-filter chip row — fed by fetchFeaturedTags() below, cached once
    // like ForumsScreen's subboards. null slug means "All" (no tag filter).
    var featuredTags by mutableStateOf<List<FeaturedTag>>(emptyList()); private set
    private var featuredTagsLoaded = false
    var featuredArticlesTagSlug by mutableStateOf<String?>(null); private set
    fun loadFeaturedTags() {
        if (featuredTagsLoaded) return
        featuredTagsLoaded = true
        viewModelScope.launch {
            runCatching { MalDetailScrapeApi().fetchFeaturedTags() }
                .onSuccess { featuredTags = it }
                // Fail silently — chip row just stays empty, browse still works
                .onFailure { featuredTagsLoaded = false }
        }
    }

    // Picks which of the three "page of Featured Article news-units"
    // endpoints (plain browse / tag filter / search) the grid is currently
    // reading from, based on featuredArticlesQuery/featuredArticlesTagSlug.
    private suspend fun fetchFeaturedArticlesPageForCurrentMode(page: Int) = when {
        featuredArticlesQuery.isNotBlank() -> MalDetailScrapeApi().fetchFeaturedArticlesSearch(featuredArticlesQuery, page)
        featuredArticlesTagSlug != null -> MalDetailScrapeApi().fetchFeaturedArticlesByTag(featuredArticlesTagSlug!!, page)
        else -> MalDetailScrapeApi().fetchFeaturedArticlesPage(page)
    }
    fun loadFeaturedArticlesGrid(force: Boolean = false) {
        if (featuredArticlesLoaded && !force) return
        featuredArticlesLoaded = true
        featuredArticlesPage = 1
        featuredArticlesLoading = true
        viewModelScope.launch {
            runCatching { fetchFeaturedArticlesPageForCurrentMode(1) }
                .onSuccess { featuredArticles = it.articles; featuredArticlesHasMore = it.hasMore; featuredArticlesError = null }
                .onFailure { featuredArticlesLoaded = false; featuredArticlesError = it.message ?: "Could not load articles" }
            featuredArticlesLoading = false
        }
    }
    fun loadMoreFeaturedArticlesGrid() {
        if (featuredArticlesLoading || featuredArticlesLoadingMore || !featuredArticlesHasMore) return
        val nextPage = featuredArticlesPage + 1
        featuredArticlesLoadingMore = true
        viewModelScope.launch {
            runCatching { fetchFeaturedArticlesPageForCurrentMode(nextPage) }
                .onSuccess { featuredArticlesPage = nextPage; featuredArticles = featuredArticles + it.articles; featuredArticlesHasMore = it.hasMore }
                .onFailure { featuredArticlesHasMore = false }
            featuredArticlesLoadingMore = false
        }
    }

    // Submits a text search — clears any active tag filter and reloads
    // page 1 from myanimelist.net/featured/search.
    fun searchFeaturedArticles(query: String) {
        val trimmed = query.trim()
        if (trimmed == featuredArticlesQuery) return
        featuredArticlesQuery = trimmed
        featuredArticlesTagSlug = null
        loadFeaturedArticlesGrid(force = true)
    }

    // Selects a tag chip (or null for "All") — clears any active search
    // and reloads page 1 from myanimelist.net/featured/tag/{slug}.
    fun selectFeaturedArticlesTag(slug: String?) {
        if (slug == featuredArticlesTagSlug) return
        featuredArticlesTagSlug = slug
        featuredArticlesQuery = ""
        loadFeaturedArticlesGrid(force = true)
    }

    // ForumTopic.createdAt format ("yyyy-MM-dd'T'HH:mm:ssXXX") —
    // (ForumsScreen.kt) already parses —
    var relatedLoadingId by mutableStateOf<Int?>(null); private set

    // Recommended row loading id
    var recommendedLoadingId by mutableStateOf<Int?>(null); private set

    // Discover row loading id
    var discoverDetailLoadingId by mutableStateOf<String?>(null); private set

    // Fetch full record first
    fun openDiscoverDetail(context: Context, item: MediaItem, onLoaded: (MediaItem) -> Unit) {
        val intId = item.id.toIntOrNull()
        if (intId == null) { onLoaded(item); return }
        discoverDetailLoadingId = item.id
        viewModelScope.launch {
            runCatching { MalApi(context).detail(intId, item.type) }
                .onSuccess { onLoaded(it) }
                .onFailure { error = it.message ?: "Could not load title" }
            discoverDetailLoadingId = null
        }
    }

    // Open related-row title
    fun openRelated(context: Context, entry: RelatedEntry, onLoaded: (MediaItem) -> Unit) {
        val type = if (entry.malType == "anime") MediaType.Anime else MediaType.Manga
        val cache = detailCache(entry.malId.toString(), type)
        cache.resolvedItem?.let { onLoaded(it); return }
        relatedLoadingId = entry.malId
        viewModelScope.launch {
            runCatching { MalApi(context).detail(entry.malId, type) }
                .onSuccess { cache.resolvedItem = it; onLoaded(it) }
                .onFailure { error = it.message ?: "Could not load title" }
            relatedLoadingId = null
        }
    }

    // Animeography/Mangaography row loading id
    // openRelated above, since a
    // anime/manga ids and deserve
    var characterWorkLoadingId by mutableStateOf<Int?>(null); private set
    fun openCharacterWork(context: Context, malId: Int, type: MediaType, onLoaded: (MediaItem) -> Unit) {
        val cache = detailCache(malId.toString(), type)
        cache.resolvedItem?.let { onLoaded(it); return }
        characterWorkLoadingId = malId
        viewModelScope.launch {
            runCatching { MalApi(context).detail(malId, type) }
                .onSuccess { cache.resolvedItem = it; onLoaded(it) }
                .onFailure { error = it.message ?: "Could not load title" }
            characterWorkLoadingId = null
        }
    }

    // Stack entry row loading
    var stackEntryLoadingId by mutableStateOf<Int?>(null); private set

    // Open a title tapped
    fun openStackEntry(context: Context, entry: StackTitleEntry, onLoaded: (MediaItem) -> Unit) {
        stackEntryLoadingId = entry.malId
        viewModelScope.launch {
            runCatching { MalApi(context).detail(entry.malId, entry.type) }
                .onSuccess { onLoaded(it) }
                .onFailure { error = it.message ?: "Could not load title" }
            stackEntryLoadingId = null
        }
    }

    // Interest Stacks browsing state
    // fetched lists AND scroll
    // entries and back out
    // and drops the user
    // The 4 big banner picks
    // (see StacksApi.spotlight())
    var stacksHomeSpotlight by mutableStateOf<List<StackSummary>>(emptyList()); private set
    // Only ever page 1
    // results are reached via
    // browse screen (that screen
    var stacksHomeRecent by mutableStateOf<List<StackSummary>>(emptyList()); private set
    var stacksHomeLoading by mutableStateOf(false); private set
    private var stacksHomeLoaded = false
    var stacksHomeScrollIndex by mutableStateOf(0); private set
    var stacksHomeScrollOffset by mutableStateOf(0); private set
    fun saveStacksHomeScroll(index: Int, offset: Int) { stacksHomeScrollIndex = index; stacksHomeScrollOffset = offset }
    // Loads once — cached
    // a stack's detail page
    fun loadStacksHome() {
        if (stacksHomeLoaded) return
        stacksHomeLoaded = true
        stacksHomeLoading = true
        viewModelScope.launch {
            val api = StacksApi()
            coroutineScope {
                val sp = async { runCatching { api.spotlight() }.getOrElse { emptyList() } }
                // Home's "Recent" row only
                // away via "See all"
                // screen), so there's no
                val rc = async { runCatching { api.search(StackBrowseKind.All, limit = 5) }.getOrElse { emptyList() } }
                stacksHomeSpotlight = sp.await(); stacksHomeRecent = rc.await()
            }
            stacksHomeLoading = false
        }
    }

    // "Saved Stacks" — the signed-in user's own "My Interest Stacks" (see
    // StacksRestackApi.myStacks()), shown as its own section on the
    // Interest Stacks home screen, right after "Recent Interest Stacks".
    // Needs the logged-in session cookie, so it's loaded separately from
    // loadStacksHome() above rather than folded into that same coroutineScope
    // (which has no Context to build a StacksRestackApi with). Silently
    // empty (rather than an error state) when there's no session yet or the
    // scrape fails — same "best effort" treatment as spotlight/recent above.
    // This is always the "All" tab's data specifically (created + restacked
    // mixed, same as MAL's own page) — isStackRestacked()/restackStack() below
    // need one single source of truth for "is this stack in my My Interest
    // Stacks at all", independent of whichever tab StacksSavedScreen shows.
    var stacksSaved by mutableStateOf<List<StackSummary>>(emptyList()); private set
    var stacksSavedLoading by mutableStateOf(false); private set
    private var stacksSavedLoaded = false
    // Scroll position for the dedicated StacksSavedScreen (opened from
    // Interest Stacks home's 3-dot menu) — same restore-on-return shape as
    // stacksHomeScrollIndex/mediaStacksScrollIndex above.
    var stacksSavedScrollIndex by mutableStateOf(0); private set
    var stacksSavedScrollOffset by mutableStateOf(0); private set
    fun saveStacksSavedScroll(index: Int, offset: Int) { stacksSavedScrollIndex = index; stacksSavedScrollOffset = offset }
    // Per-stack optimistic restack state: set the instant the user taps the
    // button (before the network call resolves) so the icon flips
    // immediately, then reconciled against the real "My Interest Stacks"
    // list once loadStacksSaved() refetches after a successful call. Reverted
    // on failure.
    private val stacksRestackedOverride = mutableStateMapOf<Int, Boolean>()
    private val stacksRestackInFlight = mutableSetOf<Int>()
    var stackRestackError by mutableStateOf<String?>(null); private set
    fun clearStackRestackError() { stackRestackError = null }

    fun loadStacksSaved(context: Context, force: Boolean = false) {
        if (stacksSavedLoading) return
        if (!force && stacksSavedLoaded) return
        // myStacks() needs the signed-in username to hit /profile/{username}/stacks — if
        // malProfile hasn't loaded yet, don't mark this "loaded" so a later call (once the
        // name is known) actually retries instead of being skipped for the rest of the session.
        val myName = malProfile?.name?.takeIf { it.isNotBlank() } ?: return
        stacksSavedLoaded = true
        stacksSavedLoading = true
        viewModelScope.launch {
            stacksSaved = runCatching { StacksRestackApi(context).myStacks(myName) }.getOrElse { emptyList() }
            stacksSavedLoading = false
        }
    }

    // The Challenges/Created FilterChip tabs on the dedicated StacksSavedScreen — mirrors
    // MAL's own /profile/{username}/stacks tabs (see StacksSavedTab). "All" is handled by
    // reusing stacksSaved/loadStacksSaved above rather than a second identical fetch; only
    // Challenges/Created get their own cache here.
    var stacksSavedActiveTab by mutableStateOf(StacksSavedTab.All); private set
    var stacksSavedTabResults by mutableStateOf<List<StackSummary>>(emptyList()); private set
    var stacksSavedTabLoading by mutableStateOf(false); private set
    // What StacksSavedScreen should actually render for the active tab —
    // callers don't need to know "All" is sourced differently under the hood.
    val stacksSavedDisplayed: List<StackSummary> get() = if (stacksSavedActiveTab == StacksSavedTab.All) stacksSaved else stacksSavedTabResults
    val stacksSavedDisplayedLoading: Boolean get() = if (stacksSavedActiveTab == StacksSavedTab.All) stacksSavedLoading else stacksSavedTabLoading

    private fun loadStacksSavedTab(context: Context, tab: StacksSavedTab, force: Boolean = false) {
        if (tab == StacksSavedTab.All) { loadStacksSaved(context, force); return }
        val myName = malProfile?.name?.takeIf { it.isNotBlank() } ?: return
        stacksSavedTabLoading = true
        viewModelScope.launch {
            val result = runCatching { StacksRestackApi(context).myStacks(myName, tab) }.getOrElse { emptyList() }
            // Guards against a quick double-tap across tabs landing out of order —
            // only apply this response if its tab is still the one showing.
            if (stacksSavedActiveTab == tab) {
                stacksSavedTabResults = result
                stacksSavedTabLoading = false
            }
        }
    }

    // Switches tab and always refetches it fresh — unlike the browse screen's
    // setStacksBrowseKind, this deliberately doesn't treat an already-cached (or
    // already-active) tab as a no-op: restacking happens from other screens too
    // (StackDetailScreen), so the cache here can go stale behind the person's
    // back, and a tap on a chip is exactly when they'd expect it caught up.
    fun setStacksSavedTab(context: Context, tab: StacksSavedTab) {
        val switchingTab = stacksSavedActiveTab != tab
        stacksSavedActiveTab = tab
        if (switchingTab) { stacksSavedScrollIndex = 0; stacksSavedScrollOffset = 0 }
        loadStacksSavedTab(context, tab, force = true)
    }

    fun isStackRestacked(stackId: Int): Boolean = stacksRestackedOverride[stackId] ?: stacksSaved.any { it.id == stackId }

    fun restackStack(context: Context, stackId: Int, restacked: Boolean) {
        if (stackId in stacksRestackInFlight) return
        stacksRestackInFlight += stackId
        val previous = isStackRestacked(stackId)
        stacksRestackedOverride[stackId] = restacked
        viewModelScope.launch {
            val ok = runCatching { StacksRestackApi(context).setRestacked(stackId, restacked) }.isSuccess
            if (ok) {
                loadStacksSaved(context, force = true)
                // A restack can only ever add/remove a Challenges/Created row too — refresh
                // whichever of those tabs is currently showing so it picks up the change.
                if (stacksSavedActiveTab != StacksSavedTab.All) loadStacksSavedTab(context, stacksSavedActiveTab, force = true)
            } else {
                stacksRestackedOverride[stackId] = previous
                stackRestackError = if (restacked) "Couldn't restack — try again." else "Couldn't remove restack — try again."
            }
            stacksRestackInFlight -= stackId
        }
    }
    // Add-to-Favorites (anime/manga/character/person/company detail pages' heart button — see
    // FavoriteApi). Optimistic per-entity override, same "flip the icon immediately, reconcile
    // once the real list reloads, revert on failure" shape as stacksRestackedOverride above.
    // Keyed by (kind, malId) since ids aren't unique across kinds (anime #1 and character #1
    // both exist). "The real list" here is profileFavorites — the signed-in user's own MAL
    // Favorites, the same scrape ProfileScreen's Favorites rows already use — so no separate
    // fetch is needed, just a reload of that existing cache.
    private val favoritesOverride = mutableStateMapOf<Pair<FavoriteKind, Int>, Boolean>()
    private val favoritesInFlight = mutableSetOf<Pair<FavoriteKind, Int>>()
    var favoriteError by mutableStateOf<String?>(null); private set
    fun clearFavoriteError() { favoriteError = null }

    // profileFavorites/profileFriendsFavoritesUsername are shared with ProfileScreen's own
    // Favorites rows — friend profiles keep an entirely separate per-username cache
    // (friendProfileStates), so this only ever reflects the signed-in user's own list, never a
    // friend's. Returns false (rather than "unknown") until that scrape has actually completed
    // for the signed-in user — see ensureMyFavoritesLoaded below.
    fun isFavorited(kind: FavoriteKind, malId: Int): Boolean {
        favoritesOverride[kind to malId]?.let { return it }
        if (profileFriendsFavoritesUsername == null || profileFriendsFavoritesUsername != malProfile?.name) return false
        val entries = when (kind) {
            FavoriteKind.Anime -> profileFavorites?.anime
            FavoriteKind.Manga -> profileFavorites?.manga
            FavoriteKind.Character -> profileFavorites?.characters
            FavoriteKind.Person -> profileFavorites?.people
            FavoriteKind.Company -> profileFavorites?.companies
        }
        return entries.orEmpty().any { malIdFromFavoriteUrl(it.url) == malId }
    }

    // Kicks off the same profile scrape isFavorited() reads from, the first time a detail page
    // with a heart button is opened — a no-op once it's already loaded/loading for the
    // signed-in user. Best-effort like loadStacksSaved: silently does nothing when signed out.
    fun ensureMyFavoritesLoaded(context: Context) {
        val username = malProfile?.name?.takeIf { it.isNotBlank() } ?: return
        loadProfileFriendsFavorites(context, username)
    }

    fun toggleFavorite(context: Context, kind: FavoriteKind, malId: Int, favorited: Boolean) {
        val key = kind to malId
        if (key in favoritesInFlight) return
        favoritesInFlight += key
        val previous = isFavorited(kind, malId)
        favoritesOverride[key] = favorited
        viewModelScope.launch {
            runCatching { FavoriteApi(context).setFavorited(kind, malId, favorited) }
                .onSuccess {
                    malProfile?.name?.takeIf { it.isNotBlank() }?.let { loadProfileFriendsFavorites(context, it, force = true) }
                }
                .onFailure { e ->
                    favoritesOverride[key] = previous
                    favoriteError = when {
                        e is MalSessionExpired -> {
                            MalSessionCookie(context).clear()
                            "Your MAL session expired — sign in again to use favorites."
                        }
                        // MAL gave a specific reason (e.g. why this entry can't be favorited) —
                        // show that verbatim instead of a generic message.
                        e is FavoriteToggleFailed && !e.reason.isNullOrBlank() -> e.reason
                        favorited -> "Couldn't add to favorites — try again."
                        else -> "Couldn't remove from favorites — try again."
                    }
                    // Surfaces via the app-wide ErrorDialog in Navigation.kt (same mechanism as
                    // MAL sync failures above) — favoriteError itself isn't read by any screen.
                    error = favoriteError
                }
            favoritesInFlight -= key
        }
    }

    // Single freshest stack for
    // lighter-weight cousin of loadStacksHome()
    // needs the one most-recent
    var homeLatestStack by mutableStateOf<StackSummary?>(null); private set
    private var homeLatestStackLoaded = false
    fun loadHomeLatestStack(context: Context, force: Boolean = false) {
        if ((homeLatestStackLoaded && !force) || !MalApi(context).signedIn) return
        homeLatestStackLoaded = true
        viewModelScope.launch {
            homeLatestStack = runCatching { StacksApi().search(StackBrowseKind.All, limit = 1).firstOrNull() }.getOrNull()
        }
    }

    // Interest Stacks browse/search screen
    var stacksBrowseResults by mutableStateOf<List<StackSummary>>(emptyList()); private set
    var stacksBrowseLoading by mutableStateOf(false); private set
    var stacksBrowseQuery by mutableStateOf(""); private set
    var stacksBrowseActiveKind by mutableStateOf<StackBrowseKind?>(null); private set
    private var stacksBrowsePage = 1
    var stacksBrowseScrollIndex by mutableStateOf(0); private set
    var stacksBrowseScrollOffset by mutableStateOf(0); private set
    fun saveStacksBrowseScroll(index: Int, offset: Int) { stacksBrowseScrollIndex = index; stacksBrowseScrollOffset = offset }
    fun updateStacksBrowseQuery(q: String) { stacksBrowseQuery = q }
    private fun loadStacksBrowse(reset: Boolean) {
        val kind = stacksBrowseActiveKind ?: return
        if (!reset && stacksBrowseLoading) return
        val targetPage = if (reset) 1 else stacksBrowsePage + 1
        stacksBrowseLoading = true
        viewModelScope.launch {
            val result = runCatching { StacksApi().search(kind, stacksBrowseQuery.trim(), targetPage) }.getOrElse { emptyList() }
            // Guards against a quick double-tap across chips landing out of order —
            // only apply this response if its kind is still the one showing.
            if (stacksBrowseActiveKind == kind) {
                stacksBrowseResults = if (reset) result else stacksBrowseResults + result
                stacksBrowsePage = targetPage
                stacksBrowseLoading = false
            }
        }
    }
    // Switches kind and always refetches it fresh — a tap on a chip re-runs the
    // scrape even if that kind's already showing, same reasoning as
    // setStacksSavedTab: search results/counts can change between visits, so a
    // tap should always confirm what's shown is current rather than trusting a
    // (possibly stale) cache.
    fun setStacksBrowseKind(kind: StackBrowseKind) {
        val switchingKind = stacksBrowseActiveKind != kind
        stacksBrowseActiveKind = kind
        if (switchingKind) { stacksBrowseScrollIndex = 0; stacksBrowseScrollOffset = 0 }
        loadStacksBrowse(reset = true)
    }
    fun searchStacksBrowse() { stacksBrowseScrollIndex = 0; stacksBrowseScrollOffset = 0; loadStacksBrowse(reset = true) }
    fun loadMoreStacksBrowse() = loadStacksBrowse(reset = false)

    // Coalesces the detail-page backfills
    // distribution, recommended) into a
    // independently call MalApi.detail() and/or
    // DetailScreen mounted — up
    // plus 2 identical scrapes
    // only read the one
    // one MalApi.detail() call and
    // keyed by (id, type)
    // LaunchedEffects in the same
    // triggering their own, then
    private val detailFetchInFlight = mutableMapOf<Pair<String, MediaType>, Deferred<Unit>>()
    private fun ensureDetailFetched(context: Context, id: String, type: MediaType): Deferred<Unit> {
        val key = id to type
        detailFetchInFlight[key]?.let { return it }
        val cache = detailCache(id, type)
        val intId = id.toIntOrNull()
        val deferred = viewModelScope.async {
            if (intId == null) return@async
            coroutineScope {
                val apiDeferred = async { runCatching { MalApi(context).detail(intId, type) }.getOrNull() }
                val scrapeDeferred = async { runCatching { MalDetailScrapeApi().fetch(intId, type) }.getOrNull() }
                val fresh = apiDeferred.await()
                // Genuine user-submitted recs, from
                // needs fresh.title for MAL's
                // this starts once apiDeferred
                // concurrently with scrapeDeferred below
                val userRecsDeferred = async {
                    runCatching { MalDetailScrapeApi().fetchUserRecommendations(intId, type, fresh?.title.orEmpty()) }.getOrNull()
                }
                val scraped = scrapeDeferred.await()
                val userRecs = userRecsDeferred.await()
                // Only cached on a
                // backfills, so a failed
                // a permanent blank.
                if (fresh != null) {
                    cache.openingThemes = fresh.openingThemes
                    cache.endingThemes = fresh.endingThemes
                    cache.covers = fresh.covers
                    cache.statusDistribution = fresh.statusDistribution
                }
                // Related: the official API's
                // same-type only in practice
                // related_anime but usually comes
                // novel adaptations), and vice
                // Related Entries box on
                // box is scraped directly
                // API result stays as
                // Entries with a resolved
                // old/obscure related titles have
                // page), so those are
                // collapse onto the same
                // genuinely no related entries
                // otherwise never satisfy isNotEmpty(),
                // forcing a fresh network
                val apiRelated = fresh?.related ?: emptyList()
                val scrapedRelated = scraped?.related ?: emptyList()
                // The scraped list usually wins the dedup below (it has
                // better malId coverage), but it has no titleEnglish of its
                // own. fresh?.related came from the very same detail() call
                // and already carries alternative_titles{en} on each node
                // (see MalApi.fields), so patch it in here for free instead
                // of ever needing a per-id englishTitles() lookup for these.
                val apiTitleEnglishByRelatedId = apiRelated.filter { it.malId > 0 && it.titleEnglish.isNotBlank() }
                    .associate { it.malId to it.titleEnglish }
                val patchedScrapedRelated = scrapedRelated.map { r ->
                    if (r.titleEnglish.isBlank() && r.malId > 0) {
                        apiTitleEnglishByRelatedId[r.malId]?.let { r.copy(titleEnglish = it) } ?: r
                    } else r
                }
                cache.related = (patchedScrapedRelated + apiRelated).distinctBy { if (it.malId > 0) "id:${it.malType}:${it.malId}" else "title:${it.malType}:${it.title}" }
                // Recommended: real user recs
                // votes, never AutoRec —
                // detail page's Recommendations slider
                // picks in the row
                // that shows up in
                // rather than getting relabeled
                // when the slider also
                // per entry, while the
                // table alongside every write-up
                // pairing's cover has been
                // own poster instead of
                // source wins whenever both
                // own recommendations field only
                // when empty, same reasoning
                // Same free-lunch patch as related above: fresh?.recommended
                // is from the same detail() call and already carries
                // alternative_titles{en} per node, so lend it to the
                // scrape-sourced rows (which have the real vote counts but
                // no English title of their own) instead of ever hitting
                // MalApi.englishTitles() for these.
                val apiRecs = fresh?.recommended ?: emptyList()
                val apiTitleEnglishByRecId = apiRecs.filter { it.malId > 0 && it.titleEnglish.isNotBlank() }
                    .associate { it.malId to it.titleEnglish }
                fun RecommendedEntry.withApiEnglishTitle() =
                    if (titleEnglish.isBlank() && malId > 0) apiTitleEnglishByRecId[malId]?.let { copy(titleEnglish = it) } ?: this
                    else this
                val realRecs = (userRecs ?: emptyList()).map { it.withApiEnglishTitle() }
                val sliderRecs = (scraped?.recommended ?: emptyList()).map { it.withApiEnglishTitle() }
                val sliderByKey = sliderRecs.associateBy { it.malId to it.malType }
                val merged = realRecs.map { real ->
                    val sliderCover = sliderByKey[real.malId to real.malType]?.cover
                    if (!sliderCover.isNullOrBlank()) real.copy(cover = sliderCover) else real
                }
                val mergedKeys = merged.map { it.malId to it.malType }.toSet()
                cache.recommended = (merged + sliderRecs.filterNot { (it.malId to it.malType) in mergedKeys })
                    .ifEmpty { apiRecs }
                // Recent News / Recent
                // cached when the scrape
                // there's no separate API
                // failure still retries next
                if (scraped != null) {
                    cache.news = scraped.news
                    cache.forumDiscussion = scraped.forumDiscussion
                    cache.featuredArticles = scraped.featuredArticles
                    cache.links = scraped.links
                    cache.favorites = scraped.favorites
                }
            }
        }
        detailFetchInFlight[key] = deferred
        deferred.invokeOnCompletion { detailFetchInFlight.remove(key) }
        return deferred
    }

    // Backfill empty related row
    fun backfillRelated(context: Context, id: String, type: MediaType, onFound: (List<RelatedEntry>) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(id, type)
        cache.related?.let { onFound(it); onDone(); return }
        val intId = id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, id, type).await()
            val merged = cache.related ?: emptyList()
            if (merged.isNotEmpty()) onFound(merged)
            onDone()
        }
    }

    // Related graph (Detail's Related "See more"): walks the franchise breadth-first from [root] with one light
    // MalApi.relationNode call per title, a few at a time, and stops expanding after relationGraphMaxExpanded
    // titles so a huge franchise can't turn into hundreds of requests (titles past that still show up as leaves,
    // just without their own relations). Finished graphs are cached per title; [onProgress] gets the number of
    // titles found so far.
    private val relationGraphMaxExpanded = 40
    private val relationGraphCache = mutableMapOf<Pair<String, MediaType>, RelationGraphData>()
    fun cachedRelationGraph(item: MediaItem): RelationGraphData? = relationGraphCache[item.id to item.type]
    fun clearRelationGraph(item: MediaItem) { relationGraphCache.remove(item.id to item.type) }
    suspend fun buildRelationGraph(context: Context, root: MediaItem, onProgress: (Int) -> Unit): RelationGraphData {
        relationGraphCache[root.id to root.type]?.let { return it }
        val rootId = root.id.toIntOrNull() ?: return RelationGraphData(emptyList(), emptyList())
        val api = MalApi(context)
        val rootKind = if (root.type == MediaType.Anime) "anime" else "manga"
        val nodes = LinkedHashMap<String, RelatedEntry>()
        val edges = LinkedHashMap<String, RelationEdge>()
        val rootEntry = RelatedEntry(relation = "", title = root.title, malId = rootId, malType = rootKind, cover = root.cover, titleEnglish = root.titleEnglish)
        nodes[rootEntry.graphKey()] = rootEntry
        val queue = mutableListOf(rootEntry.graphKey())
        var expanded = 0
        while (queue.isNotEmpty() && expanded < relationGraphMaxExpanded) {
            val batch = ArrayList<String>()
            while (batch.size < 4 && queue.isNotEmpty() && expanded + batch.size < relationGraphMaxExpanded) batch.add(queue.removeAt(0))
            expanded += batch.size
            val results = coroutineScope {
                batch.map { k ->
                    async {
                        val e = nodes.getValue(k)
                        k to runCatching { api.relationNode(e.malId, if (e.malType == "manga") MediaType.Manga else MediaType.Anime) }.getOrNull()
                    }
                }.map { it.await() }
            }
            for ((k, node) in results) {
                if (node == null) continue
                // Refresh the node's own cover/title from its own response, keeping how it was first reached.
                nodes[k] = node.self.copy(relation = nodes.getValue(k).relation)
                for (r in node.related) {
                    if (r.malId <= 0) continue
                    val rk = r.graphKey()
                    if (rk == k) continue
                    if (rk !in nodes) { nodes[rk] = r; queue.add(rk) }
                    // MAL's relation_type describes the related title as seen from this one, so a Prequel /
                    // Parent story / Full story points INTO this title; everything else points out of it.
                    val rel = r.relation.lowercase()
                    val reversed = rel == "prequel" || rel == "parent story" || rel == "full story"
                    val from = if (reversed) rk else k
                    val to = if (reversed) k else rk
                    val edgeKey = if (from < to) "$from|$to" else "$to|$from"
                    if (edgeKey !in edges) edges[edgeKey] = RelationEdge(from, to, r.relation, sequel = rel == "sequel" || rel == "prequel")
                }
            }
            onProgress(nodes.size)
        }
        val graph = RelationGraphData(nodes.values.toList(), edges.values.toList())
        if (graph.nodes.size > 1) relationGraphCache[root.id to root.type] = graph
        return graph
    }

    // Backfill empty theme fields
    // all, so a fetch
    // old code kept the
    // meaning it silently refired
    // returned to, instead of
    // for anime titles that
    fun backfillThemes(context: Context, id: String, type: MediaType, onFound: (List<String>, List<String>) -> Unit, onDone: () -> Unit = {}) {
        if (type != MediaType.Anime) { onDone(); return }
        val cache = detailCache(id, type)
        val cachedOp = cache.openingThemes; val cachedEd = cache.endingThemes
        if (cachedOp != null || cachedEd != null) { onFound(cachedOp ?: emptyList(), cachedEd ?: emptyList()); onDone(); return }
        val intId = id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, id, type).await()
            val op = cache.openingThemes ?: emptyList(); val ed = cache.endingThemes ?: emptyList()
            if (op.isNotEmpty() || ed.isNotEmpty()) onFound(op, ed)
            onDone()
        }
    }

    // Backfill missing cover gallery
    fun backfillCovers(context: Context, id: String, type: MediaType, onFound: (List<String>) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(id, type)
        cache.covers?.let { onFound(it); onDone(); return }
        val intId = id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, id, type).await()
            val covers = cache.covers ?: emptyList()
            if (covers.size > 1) onFound(covers)
            onDone()
        }
    }

    // Load characters row (feeds
    // Actors row on the
    // longer fans out a
    // onError fires when the
    // MalDetailScrapeApi.fetchCharacters, which scrapes MAL's
    // subpage directly rather than
    // that just has no
    // failure state instead of
    // cast data".
    fun loadCharacters(item: MediaItem, onFound: (List<CharacterEntry>) -> Unit, onDone: () -> Unit = {}, onError: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.characters?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            runCatching { MalDetailScrapeApi().fetchCharacters(intId, item.type, item.title) }
                .onSuccess { chars ->
                    cache.characters = chars
                    if (chars.isNotEmpty()) onFound(chars)
                }
                .onFailure { onError() }
            onDone()
        }
    }

    // Load reviews (row shows
    // the first 3, the
    // "See more" sheet shows
    // the rest of this
    // same cached list) —
    // scraped straight from MAL
    // (see MalDetailScrapeApi.fetchReviews) since Tenrai/Jikan's
    // reviews endpoint had started
    // coming back empty.
    fun loadReviews(item: MediaItem, onFound: (List<ReviewEntry>) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.reviews?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            runCatching { MalDetailScrapeApi().fetchReviewPage(intId, item.type, item.title) }
                .onSuccess { page ->
                    cache.reviews = page.reviews
                    // The same page doubles as the Reviews page's starting state, so opening it doesn't refetch.
                    if (cache.reviewListState == null) cache.reviewListState = ReviewListState(ReviewQuery(), page.reviews, 2, page.hasMore, page.matched, page.total)
                    if (page.reviews.isNotEmpty()) onFound(page.reviews)
                }
            onDone()
        }
    }

    // Drops this title's cached reviews after the user publishes one, so the Reviews list
    // refetches from MAL instead of replaying the pre-publish list.
    fun invalidateReviews(item: MediaItem) { detailCache(item.id, item.type).let { it.reviews = null; it.reviewListState = null } }

    fun getReviewListState(item: MediaItem): ReviewListState? = detailCache(item.id, item.type).reviewListState
    fun saveReviewListState(item: MediaItem, state: ReviewListState) { detailCache(item.id, item.type).reviewListState = state }

    // True when there's a saved MAL website session — what the Reviews page's "My Friends only" filter needs.
    fun hasMalWebSession(context: Context): Boolean = MalSessionCookie(context).has()

    // One page of the full Reviews page for a sort / filter query (page 1-based, 20 reviews each).
    // [onError] gets a message fit to show as-is.
    fun loadReviewPage(context: Context, item: MediaItem, query: ReviewQuery, page: Int, onResult: (ReviewPage) -> Unit, onError: (String) -> Unit) {
        val intId = item.id.toIntOrNull()
        if (intId == null) { onError("Couldn't load reviews for this title"); return }
        val cookie = if (query.friendsOnly) MalSessionCookie(context).get() else null
        if (query.friendsOnly && cookie.isNullOrBlank()) { onError("Sign in to MyAnimeList's website from Profile to filter by friends"); return }
        viewModelScope.launch {
            runCatching { MalDetailScrapeApi().fetchReviewPage(intId, item.type, item.title, query, page, cookie) }
                .onSuccess(onResult)
                .onFailure { onError(it.message?.takeIf { m -> m.isNotBlank() } ?: "Couldn't load reviews") }
        }
    }

    // Community score breakdown for
    // Status distribution. Its own
    // above) since it's a
    // will never actually tap
    fun loadScoreStats(item: MediaItem, onFound: (ScoreStats) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.scoreStats?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            runCatching { MalDetailScrapeApi().fetchScoreStats(intId, item.type, item.title) }
                .onSuccess { cache.scoreStats = it; if (it.total > 0) onFound(it) }
            onDone()
        }
    }

    // Backfill recommended row
    fun loadUserRecommendations(context: Context, item: MediaItem, onFound: (List<RecommendedEntry>) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.recommended?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, item.id, item.type).await()
            val result = cache.recommended ?: emptyList()
            if (result.isNotEmpty()) onFound(result)
            onDone()
        }
    }

    // Recent News row on
    // related/recommended above (see ensureDetailFetched),
    // off the already-cached result
    // opens the same forum
    // Recent News card already
    fun loadDetailNews(context: Context, item: MediaItem, onFound: (List<CompanyNews>) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.news?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, item.id, item.type).await()
            val result = cache.news ?: emptyList()
            if (result.isNotEmpty()) onFound(result)
            onDone()
        }
    }

    // Recent Forum Discussion row
    fun loadDetailForumDiscussion(context: Context, item: MediaItem, onFound: (List<ForumTopic>) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.forumDiscussion?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, item.id, item.type).await()
            val result = cache.forumDiscussion ?: emptyList()
            if (result.isNotEmpty()) onFound(result)
            onDone()
        }
    }

    // "See more" forum-discussion sheet — full per-title /forum
    // listing, filterable the same three ways MAL's own tab
    // strip offers (see AnimeForumFilter). Deliberately its own scrape
    // call rather than routing through ensureDetailFetched/loadDetailForumDiscussion above:
    // that call only ever fills the 2-item preview and has no
    // notion of a filter. Cached per-filter so flipping between
    // tabs already viewed this sheet-visit doesn't re-hit the network
    // — unlike loadDetailNews/loadDetailForumDiscussion's onFound-only-if-nonempty
    // pattern, onFound fires even for a genuinely empty result here,
    // since the sheet needs to actually clear a stale list when
    // switching to a tab that comes back with nothing.
    fun loadForumDiscussionList(item: MediaItem, filter: AnimeForumFilter, onFound: (List<ForumTopic>) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.forumDiscussionList[filter]?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            runCatching { MalDetailScrapeApi().fetchForumDiscussionList(intId, item.type, item.title, filter) }
                .onSuccess { cache.forumDiscussionList[filter] = it; onFound(it) }
            onDone()
        }
    }

    // Recent Featured Articles row
    fun loadDetailFeaturedArticles(context: Context, item: MediaItem, onFound: (List<FeaturedArticleEntry>) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.featuredArticles?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, item.id, item.type).await()
            val result = cache.featuredArticles ?: emptyList()
            if (result.isNotEmpty()) onFound(result)
            onDone()
        }
    }

    // "Available At" Links section,
    // MalDetailScrapeApi.fetch() scrape as news/forumDiscussion/featuredArticles
    // just reading its links
    fun loadDetailLinks(context: Context, item: MediaItem, onFound: (List<Pair<String, String>>) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.links?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, item.id, item.type).await()
            val result = cache.links ?: emptyList()
            if (result.isNotEmpty()) onFound(result)
            onDone()
        }
    }

    // Trailers row (Info tab, right after Links). Own scrape of /anime/{id}/{slug}/video rather than
    // part of ensureDetailFetched, since it's a different page and a slow/failed fetch here
    // shouldn't hold up related/recommended/links. Failures aren't cached so the next visit retries.
    fun loadMediaTrailers(item: MediaItem, onFound: (List<TrailerEntry>) -> Unit) {
        if (item.type != MediaType.Anime) return
        val cache = detailCache(item.id, item.type)
        cache.trailers?.let { if (it.isNotEmpty()) onFound(it); return }
        val intId = item.id.toIntOrNull() ?: return
        viewModelScope.launch {
            runCatching { MalDetailScrapeApi().fetchTrailers(intId, item.type, item.title) }
                .onSuccess { result ->
                    cache.trailers = result
                    if (result.isNotEmpty()) onFound(result)
                }
        }
    }

    // Favorites count (Statistics sidebar) — same on-demand backfill shape
    // as loadDetailLinks above, just an Int instead of a list so a genuine
    // 0 is still handed back (the UI decides whether to hide it).
    fun loadDetailFavorites(context: Context, item: MediaItem, onFound: (Int) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.favorites?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, item.id, item.type).await()
            onFound(cache.favorites ?: 0)
            onDone()
        }
    }

    // Open recommended-row title
    fun openRecommended(context: Context, entry: RecommendedEntry, onLoaded: (MediaItem) -> Unit) {
        val type = if (entry.malType == "anime") MediaType.Anime else MediaType.Manga
        val cache = detailCache(entry.malId.toString(), type)
        cache.resolvedItem?.let { onLoaded(it); return }
        recommendedLoadingId = entry.malId
        viewModelScope.launch {
            runCatching { MalApi(context).detail(entry.malId, type) }
                .onSuccess { cache.resolvedItem = it; onLoaded(it) }
                .onFailure { error = it.message ?: "Could not load title" }
            recommendedLoadingId = null
        }
    }

    // Load status distribution data
    fun loadStatusDistribution(context: Context, item: MediaItem, onFound: (StatusDistribution) -> Unit, onDone: () -> Unit = {}) {
        val cache = detailCache(item.id, item.type)
        cache.statusDistribution?.let { onFound(it); onDone(); return }
        val intId = item.id.toIntOrNull()
        if (intId == null || item.type != MediaType.Anime) { onDone(); return }
        viewModelScope.launch {
            ensureDetailFetched(context, item.id, item.type).await()
            cache.statusDistribution?.let { if (it.total > 0) onFound(it) }
            onDone()
        }
    }

    // Interest Stacks preview row
    // DetailScreenActions.onLoadStacks. Its own scrape
    // separate from ensureDetailFetched's related/recommended/etc
    // slow or failed fetch
    // own gating condition deliberately
    fun loadMediaStacks(item: MediaItem, onFound: (List<StackSummary>) -> Unit) {
        val cache = detailCache(item.id, item.type)
        cache.stacks?.let { onFound(it); return }
        val intId = item.id.toIntOrNull() ?: return
        viewModelScope.launch {
            // Fetch the whole first page once: the preview shows the first 3 and the See more screen
            // starts from the same page instead of downloading it a second time.
            val page = runCatching { StacksApi().forMedia(intId, item.type) }.getOrNull()
            if (page != null) mediaStacksPrefetch[intId to item.type] = page
            val result = page?.items?.take(3).orEmpty()
            cache.stacks = result
            if (result.isNotEmpty()) onFound(result)
        }
    }

    // Full "Interest Stacks" page
    // the preview row) —
    // above, just scoped to
    // search. reset with the
    // no-op if results are
    // setStacksBrowseKind — so leaving
    var mediaStacksResults by mutableStateOf<List<StackSummary>>(emptyList()); private set
    var mediaStacksLoading by mutableStateOf(false); private set
    // Whether another page might
    // title (see StacksApi.MediaStacksPage.total) rather
    // page's own scrape happened
    // meant pagination stopped one
    // ever undercounted a genuinely
    // "fewer than 20 rows
    // counter itself doesn't parse.
    var mediaStacksHasMore by mutableStateOf(true); private set
    // First page already fetched for the detail page's preview row (see loadMediaStacks).
    private val mediaStacksPrefetch = mutableMapOf<Pair<Int, MediaType>, StacksApi.MediaStacksPage>()
    private var mediaStacksOffset = 0
    private var mediaStacksTarget: Pair<Int, MediaType>? = null
    var mediaStacksScrollIndex by mutableStateOf(0); private set
    var mediaStacksScrollOffset by mutableStateOf(0); private set
    fun saveMediaStacksScroll(index: Int, offset: Int) { mediaStacksScrollIndex = index; mediaStacksScrollOffset = offset }

    fun loadMediaStacksPage(mediaId: Int, type: MediaType, reset: Boolean = false) {
        val target = mediaId to type
        if (reset) {
            if (mediaStacksTarget == target && mediaStacksResults.isNotEmpty()) return
            mediaStacksTarget = target
            mediaStacksResults = emptyList()
            mediaStacksOffset = 0
            mediaStacksHasMore = true
            mediaStacksScrollIndex = 0; mediaStacksScrollOffset = 0
            mediaStacksPrefetch[target]?.let { pre ->
                val first = pre.items.distinctBy { it.id }
                mediaStacksResults = first
                mediaStacksHasMore = if (pre.total != null) first.size < pre.total else pre.items.size >= 20
                return
            }
        } else if (mediaStacksLoading || mediaStacksTarget != target || !mediaStacksHasMore) return
        val targetOffset = if (reset) 0 else mediaStacksOffset + 20
        mediaStacksLoading = true
        viewModelScope.launch {
            val page = runCatching { StacksApi().forMedia(mediaId, type, offset = targetOffset) }
                .getOrElse { StacksApi.MediaStacksPage(emptyList(), null) }
            if (mediaStacksTarget == target) {
                // MAL's own pagination here
                // not a stable cursor
                // after it, which can
                // first one. distinctBy guards
                // (StackListRow, key = it.id
                // otherwise crashes with "Key
                val merged = (if (reset) page.items else mediaStacksResults + page.items).distinctBy { it.id }
                mediaStacksResults = merged
                mediaStacksOffset = targetOffset
                mediaStacksHasMore = if (page.total != null) merged.size < page.total else page.items.size >= 20
            }
            mediaStacksLoading = false
        }
    }
    fun loadMoreMediaStacks(mediaId: Int, type: MediaType) = loadMediaStacksPage(mediaId, type, reset = false)
}