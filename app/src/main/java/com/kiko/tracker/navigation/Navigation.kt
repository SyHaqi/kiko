@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kiko.tracker.navigation

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kiko.tracker.data.api.FavoriteKind
import com.kiko.tracker.data.api.MalApi
import com.kiko.tracker.data.api.MalClub
import com.kiko.tracker.data.api.MalFriend
import com.kiko.tracker.data.api.NotificationCategory
import androidx.compose.runtime.saveable.rememberSaveable
import com.kiko.tracker.data.api.StackBrowseKind
import com.kiko.tracker.data.api.StackDetail
import com.kiko.tracker.data.model.CharacterDetail
import com.kiko.tracker.data.model.ColorSource
import com.kiko.tracker.data.model.CommunityTab
import com.kiko.tracker.data.model.CompanyDetail
import com.kiko.tracker.data.model.Destination
import com.kiko.tracker.data.model.DiscoverFilters
import com.kiko.tracker.data.model.LocalCompactList
import com.kiko.tracker.data.model.LocalGridColumns
import com.kiko.tracker.data.model.LocalTitleLanguage
import com.kiko.tracker.data.model.MediaItem
import com.kiko.tracker.data.model.MediaType
import com.kiko.tracker.data.model.WatchStatus
import com.kiko.tracker.data.model.PaletteStyle
import com.kiko.tracker.data.model.PersonDetail
import com.kiko.tracker.data.model.ReviewEntry
import com.kiko.tracker.data.model.ThemeMode
import com.kiko.tracker.data.model.prev
import com.kiko.tracker.ui.components.AccountSheet
import com.kiko.tracker.ui.components.BottomBar
import com.kiko.tracker.ui.components.KikoNavigationRail
import com.kiko.tracker.ui.components.ColorSourceDialog
import com.kiko.tracker.ui.components.ErrorDialog
import com.kiko.tracker.ui.components.PaletteStyleDialog
import com.kiko.tracker.ui.components.ThemeDialog
import com.kiko.tracker.ui.components.TitleLanguageDialog
import com.kiko.tracker.ui.screens.AboutScreen
import com.kiko.tracker.ui.screens.ChangelogScreen
import com.kiko.tracker.ui.screens.BlogComposeScreen
import com.kiko.tracker.ui.screens.BlogReaderScreen
import com.kiko.tracker.ui.screens.BrowseCache
import com.kiko.tracker.ui.screens.LocalOpenMagazines
import com.kiko.tracker.ui.screens.MagazinesScreen
import com.kiko.tracker.ui.screens.MalEpisodesScreen
import com.kiko.tracker.ui.screens.CharacterDetailScreen
import com.kiko.tracker.ui.screens.ClubDetailScreen
import com.kiko.tracker.ui.screens.CommunityScreen
import com.kiko.tracker.ui.screens.CompanyDetailScreen
import com.kiko.tracker.ui.screens.DetailScreen
import com.kiko.tracker.ui.screens.DetailScreenActions
import com.kiko.tracker.ui.screens.DiscoverScreen
import com.kiko.tracker.ui.screens.EditSheet
import com.kiko.tracker.ui.screens.FeaturedArticleScreen
import com.kiko.tracker.ui.screens.FeaturedArticlesScreen
import com.kiko.tracker.ui.screens.FormatFilterScreen
import com.kiko.tracker.ui.screens.ForumDiscussionListSheet
import com.kiko.tracker.ui.screens.FriendListScreen
import com.kiko.tracker.ui.screens.ForumTopicScreen
import com.kiko.tracker.ui.screens.GenreFilterScreen
import com.kiko.tracker.ui.screens.HistoryScreen
import com.kiko.tracker.ui.screens.MalAccountScreen
import com.kiko.tracker.ui.screens.MalMessagesScreen
import com.kiko.tracker.data.api.MalSocialApi
import com.kiko.tracker.ui.screens.NotificationsScreen
import com.kiko.tracker.ui.screens.HomeScreen
import com.kiko.tracker.ui.screens.ListScreen
import com.kiko.tracker.ui.screens.MediaStacksScreen
import com.kiko.tracker.ui.screens.PersonDetailScreen
import com.kiko.tracker.ui.screens.FriendProfileScreen
import com.kiko.tracker.ui.screens.FriendsFavoritesScreen
import com.kiko.tracker.ui.screens.ProfileStatsScreen
import com.kiko.tracker.ui.screens.RankingScreen
import com.kiko.tracker.ui.screens.RecommendationsScreen
import com.kiko.tracker.ui.screens.ReviewListScreen
import com.kiko.tracker.ui.screens.ReviewScreen
import com.kiko.tracker.ui.screens.RelationPipelineScreen
import com.kiko.tracker.ui.screens.WriteReviewScreen
import com.kiko.tracker.ui.screens.RecommendSheet
import com.kiko.tracker.ui.screens.ScheduleScreen
import com.kiko.tracker.ui.screens.ScoreFilterScreen
import com.kiko.tracker.ui.screens.ScoreStatsSheet
import com.kiko.tracker.ui.screens.SeasonalScreen
import com.kiko.tracker.ui.screens.SettingsScreen
import com.kiko.tracker.ui.screens.StackDetailScreen
import com.kiko.tracker.ui.screens.StacksHomeScreen
import com.kiko.tracker.ui.screens.StacksSavedScreen
import com.kiko.tracker.ui.screens.StacksScreen
import com.kiko.tracker.ui.screens.YearFilterScreen
import com.kiko.tracker.ui.screens.parseMalDeepLink
import com.kiko.tracker.ui.theme.DarkKiko
import com.kiko.tracker.ui.theme.KikoShapes
import com.kiko.tracker.ui.theme.KikoTypography
import com.kiko.tracker.ui.theme.LightKiko
import com.kiko.tracker.ui.theme.LocalKikoColors
import com.kiko.tracker.ui.theme.amoledify
import com.kiko.tracker.ui.theme.resolveSeedColor
import com.kiko.tracker.ui.theme.systemDynamicPalette
import com.kiko.tracker.ui.theme.themedPalette
import com.kiko.tracker.ui.theme.toMaterialColorScheme
import com.kiko.tracker.util.AppUpdateChecker
import com.kiko.tracker.viewmodel.LibraryViewModel

@Composable

fun SyncSystemBars(darkTheme: Boolean, background: Color) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        val activity = view.context as? Activity
        SideEffect {
            val window = activity?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
            // Edge-to-edge (draw behind the status bar for the Detail banner) is enabled in
            // MainActivity.onCreate via enableEdgeToEdge(), before the first frame. Toggling it here
            // caused the header to flash under the status bar on launch.
            window.navigationBarColor = background.toArgb()
        }
    }
}

// Shared navigation transition motion

// Shared navigation transition motion
// fade+slide so the screen
// (matching the depth cue

val PushEnter = fadeIn(tween(260)) + slideInHorizontally(tween(260)) { it / 4 }

val PushExit = fadeOut(tween(150)) + scaleOut(tween(220), targetScale = .96f)

val PopEnter = fadeIn(tween(220)) + scaleIn(tween(220), initialScale = .96f)

val PopExit = fadeOut(tween(260)) + slideOutHorizontally(tween(260)) { it / 4 }

val FadeEnter = fadeIn(tween(220))

val FadeExit = fadeOut(tween(150))

// Top-level navigation state
sealed class TopScreen {
    data class Detail(val item: MediaItem) : TopScreen()
    object Ranking : TopScreen()
    // Full grid of "You
    object Recommendations : TopScreen()
    // Seed initial schedule day
    data class Schedule(val initialDay: java.time.DayOfWeek) : TopScreen()
    // Reading single forum topic
    data class Topic(val topicId: Int, val title: String) : TopScreen()
    // App info page
    object About : TopScreen()
    // What's new / update page
    object Changelog : TopScreen()
    // Full review readout
    data class Review(val review: ReviewEntry, val itemTitle: String) : TopScreen()
    // Reviews page in webview
    // Interest stacks homepage —
    object StacksHome : TopScreen()
    // Interest stacks full browse/search,
    data class StacksBrowse(val initialKind: StackBrowseKind) : TopScreen()
    // One stack's entries
    data class StackDetail(val stackId: Int, val title: String) : TopScreen()
    // Full "Interest Stacks" page
    // Detail — see DetailScreenActions.onOpenStacksList
    data class MediaStacks(val item: MediaItem) : TopScreen()
    // Full "Reviews" page opened from Detail's Reviews row "See more" — see DetailScreenActions.onOpenReviewList.
    data class ReviewList(val item: MediaItem) : TopScreen()
    // Write a Review editor, opened from Detail's Reviews section or the Reviews list header.
    data class WriteReview(val item: MediaItem) : TopScreen()
    // Related graph (network of sequels, side stories, spin-offs...) opened from Detail's Related "See more".
    data class RelationGraph(val item: MediaItem) : TopScreen()
    // Dedicated "Saved Stacks" list, opened from Interest Stacks home's
    // 3-dot menu — see StacksHomeScreen/StacksSavedScreen. Single per-user
    // page, no id to carry — same simple boolean-toggle shape as History.
    object StacksSaved : TopScreen()
    // Single club page
    data class ClubDetail(val club: MalClub) : TopScreen()
    // Full pages opened from
    object ProfileStats : TopScreen()
    object MalFriendsFavorites : TopScreen()
    // A friend/other MAL user's own profile — opened by tapping a friend
    // in FriendsRow (Profile) or FriendsList (Friends & Favorites). Mirrors
    // ProfileStats but scraped for someone else's username (see
    // FriendProfileScreen/MalProfileScrapeApi.fullProfile). avatarUrl is
    // just the thumbnail already on hand from the row that was tapped, so
    // FriendProfileScreen has something to show before its own scrape
    // finishes.
    data class FriendProfile(val username: String, val avatarUrl: String?) : TopScreen()
    // A friend's own Friends & Favorites tab — same screen as
    // MalFriendsFavorites, just for that friend's username instead of the
    // signed-in user's, opened from within FriendProfile.
    data class FriendFriendsFavorites(val username: String) : TopScreen()
    // A friend's anime/manga list, filtered to one status — opened by
    // tapping a status row on FriendProfile (replaces what used to be a
    // CustomTabsIntent out to myanimelist.net/animelist|mangalist/…).
    data class FriendListStatus(val username: String, val type: MediaType, val status: WatchStatus?) : TopScreen()
    object SettingsPage : TopScreen()
    // Avatar account sheet; pages it opens stack on top of it
    object AccountSheet : TopScreen()
    // "Manage your MAL account": MAL profile/notification/forum/list settings, opened from the avatar sheet
    object MalAccount : TopScreen()
    object Messages : TopScreen()
    data class Episodes(val malId: Int, val title: String) : TopScreen()
    data class BlogReader(val id: Int) : TopScreen()
    data class BlogCompose(val editId: Int) : TopScreen()
    object Magazines : TopScreen()
    // Titles at one score,
    data class ScoreFilter(val type: MediaType, val score: Int) : TopScreen()
    // Titles released in one
    data class YearFilter(val type: MediaType, val year: Int) : TopScreen()
    // Titles of one format
    // profile's format breakdown chart
    data class FormatFilter(val type: MediaType, val format: String) : TopScreen()
    // Titles with one genre,
    data class GenreFilter(val type: MediaType, val genre: String) : TopScreen()
    // Character detail page, opened
    // (not CharacterDetail) to avoid
    // (see CharacterModels.kt) that this
    // (nullable) so this route
    // resolves — CharacterDetailScreen renders
    // character is still null
    // characterDetailOpenId's doc comment below
    data class CharacterPage(val malId: Int, val character: CharacterDetail?) : TopScreen()
    // Person detail page, opened
    // Detail/CharacterPage). Named PersonPage for
    // avoids colliding with the
    // malId-carried-separately shape as CharacterPage
    data class PersonPage(val malId: Int, val person: PersonDetail?) : TopScreen()
    // Company (studio/producer/licensor) detail page,
    // tab. Unlike CharacterPage/PersonPage above,
    // another detail page (no
    // castCompanyOnTop equivalent to thread
    // this gets pushed from.
    // (CompanyDetailScreen shows CompanyDetailScreenSkeleton while
    data class CompanyPage(val malId: Int, val company: CompanyDetail?) : TopScreen()
    // Full "Featured Articles" browse grid, opened from Home's "View
    // more" (see HomeScreen's featuredArticles section)
    object FeaturedArticles : TopScreen()
    // Single article reader, opened from the grid above or from
    // Detail's own "Recent Featured Articles" row
    data class FeaturedArticle(val url: String, val title: String) : TopScreen()
    // Full history list, opened from Home's "Last Updated List" section
    // ("See more" — see HomeScreen's lastUpdated). Boolean toggle, same
    // shape as FeaturedArticles — a single per-user page, no id to carry.
    object History : TopScreen()
    // MAL notification inbox (friend requests accepted, comments, ...) — boolean toggle like History.
    object Notifications : TopScreen()
    data class Tab(val destination: Destination) : TopScreen()
}
// Same screen vs navigation

fun TopScreen.navKey(): Any = when (this) {
    is TopScreen.Detail -> "detail:${item.id}"
    TopScreen.Ranking -> "ranking"
    TopScreen.Recommendations -> "recommendations"
    is TopScreen.Schedule -> "schedule"
    is TopScreen.Topic -> "topic:$topicId"
    TopScreen.About -> "about"
    TopScreen.Changelog -> "changelog"
    is TopScreen.Review -> "review:${review.malId}"
    TopScreen.StacksHome -> "stacksHome"
    is TopScreen.StacksBrowse -> "stacksBrowse"
    is TopScreen.StackDetail -> "stackDetail:$stackId"
    is TopScreen.MediaStacks -> "mediaStacks:${item.id}:${item.type}"
    is TopScreen.ReviewList -> "reviewList:${item.id}:${item.type}"
    is TopScreen.WriteReview -> "writeReview:${item.id}:${item.type}"
    is TopScreen.RelationGraph -> "relationGraph:${item.id}:${item.type}"
    TopScreen.StacksSaved -> "stacksSaved"
    is TopScreen.ClubDetail -> "clubDetail:${club.id}"
    TopScreen.ProfileStats -> "profileStats"
    TopScreen.MalFriendsFavorites -> "malFriendsFavorites"
    is TopScreen.FriendProfile -> "friendProfile:$username"
    is TopScreen.FriendFriendsFavorites -> "friendFriendsFavorites:$username"
    is TopScreen.FriendListStatus -> "friendListStatus:$username:$type:$status"
    TopScreen.SettingsPage -> "settingsPage"
    TopScreen.AccountSheet -> "accountSheet"
    TopScreen.MalAccount -> "malAccount"
    TopScreen.Messages -> "messages"
    is TopScreen.Episodes -> "episodes:$malId"
    is TopScreen.BlogReader -> "blog:$id"
    is TopScreen.BlogCompose -> "blogCompose:$editId"
    TopScreen.Magazines -> "magazines"
    is TopScreen.ScoreFilter -> "scoreFilter:$type:$score"
    is TopScreen.YearFilter -> "yearFilter:$type:$year"
    is TopScreen.FormatFilter -> "formatFilter:$type:$format"
    is TopScreen.GenreFilter -> "genreFilter:$type:$genre"
    is TopScreen.CharacterPage -> "characterPage:$malId"
    is TopScreen.PersonPage -> "personPage:$malId"
    is TopScreen.CompanyPage -> "companyPage:$malId"
    TopScreen.FeaturedArticles -> "featuredArticles"
    is TopScreen.FeaturedArticle -> "featuredArticle:$url"
    TopScreen.History -> "history"
    TopScreen.Notifications -> "notifications"
    is TopScreen.Tab -> "tab:$destination"
}

fun TopScreen.isFullPage() = this is TopScreen.Detail || this is TopScreen.Ranking || this is TopScreen.Recommendations || this is TopScreen.Schedule || this is TopScreen.Topic || this is TopScreen.About || this is TopScreen.Changelog || this is TopScreen.Review || this is TopScreen.StacksHome || this is TopScreen.StacksBrowse || this is TopScreen.StackDetail || this is TopScreen.MediaStacks || this is TopScreen.ReviewList || this is TopScreen.WriteReview || this is TopScreen.RelationGraph || this is TopScreen.StacksSaved || this is TopScreen.ClubDetail || this is TopScreen.ProfileStats || this is TopScreen.MalFriendsFavorites || this is TopScreen.FriendProfile || this is TopScreen.FriendFriendsFavorites || this is TopScreen.FriendListStatus || this is TopScreen.SettingsPage || this is TopScreen.AccountSheet || this is TopScreen.ScoreFilter || this is TopScreen.YearFilter || this is TopScreen.FormatFilter || this is TopScreen.GenreFilter || this is TopScreen.CharacterPage || this is TopScreen.PersonPage || this is TopScreen.CompanyPage || this is TopScreen.FeaturedArticles || this is TopScreen.FeaturedArticle || this is TopScreen.History || this is TopScreen.Notifications || this is TopScreen.MalAccount || this is TopScreen.Messages || this is TopScreen.Episodes || this is TopScreen.BlogReader || this is TopScreen.BlogCompose || this is TopScreen.Magazines


@Composable fun KikoApp(vm: LibraryViewModel = viewModel(), onSignIn: () -> Unit = {}, onSignOut: () -> Unit = {}, malLink: Uri? = null, onMalLinkHandled: () -> Unit = {}, openNotifications: Boolean = false, onNotificationsHandled: () -> Unit = {}) {
    val context = LocalContext.current
    var editor by remember { mutableStateOf<MediaItem?>(null) }; var themeOpen by remember { mutableStateOf(false) }; var titleLangOpen by remember { mutableStateOf(false) }
    var colorSourceOpen by remember { mutableStateOf(false) }; var paletteStyleOpen by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<MediaItem?>(null) }
    // Related title navigation stack
    var detailStack by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    // Detail pages left underneath an open Interest Stack while one of its entries is shown on
    // top (see openDetailFromStack): each element is the page that was open when the stack entry
    // was tapped, plus that page's own related-title history. backDetail pops it once the entry
    // is backed out of, so the stack shows first and the original page is right behind it.
    var stackReturnStack by remember { mutableStateOf<List<Pair<MediaItem, List<MediaItem>>>>(emptyList()) }
    // Direction hint for the
    // hops (tapping a related/recommended
    // "isFullPage() on both sides"
    // cross-fade with no sense
    // it's already up to
    var detailGoingBack by remember { mutableStateOf(false) }
    // Interest stacks nav state:
    // (rather than alongside the
    // Discover-detour restoration needs to
    var stacksHomeOpen by remember { mutableStateOf(false) }
    var stacksBrowseKind by remember { mutableStateOf<StackBrowseKind?>(null) }
    var stackDetailOpen by remember { mutableStateOf<Pair<Int, String>?>(null) }
    // Dedicated "Saved Stacks" list, opened from Stacks home's 3-dot menu —
    // same relationship to stacksHomeOpen as stacksBrowseKind above (shows
    // on top while stacksHomeOpen stays true underneath).
    var stacksSavedOpen by remember { mutableStateOf(false) }
    // Character detail page, opened
    // cast row, or a
    //
    // characterDetailOpenId is set the
    // it has even started
    // skeleton, see CharacterDetailScreenSkeleton) shows
    // user parked on the
    // (the resolved data) fills
    // used to gate on
    // null" instead, since the
    // just what CharacterDetailScreen renders
    var characterDetailOpenId by remember { mutableStateOf<Int?>(null) }
    var characterDetailOpen by remember { mutableStateOf<CharacterDetail?>(null) }
    // True while the open
    // Characters row (see openCharacter
    // need opposite topScreen priority
    // non-null at once: a
    // Detail page that happens
    // *from* the very Detail
    // false by openDetail() (any
    // own Animeography/Mangaography row) and
    // never outlives the specific
    var castCharacterOnTop by remember { mutableStateOf(false) }
    // Person detail page, opened
    // a Detail page's or
    // reasoning as characterDetailOpenId/castCharacterOnTop just
    // since a person can
    // Same immediate-id-then-fill shape as
    var personDetailOpenId by remember { mutableStateOf<Int?>(null) }
    var personDetailOpen by remember { mutableStateOf<PersonDetail?>(null) }
    var castPersonOnTop by remember { mutableStateOf(false) }
    // Company detail page, opened
    // link tapped inside a
    // parseMalProfileLink) — castCompanyOnTop below
    // reasoning as castCharacterOnTop/castPersonOnTop above,
    // immediate-id-then-fill shape as characterDetailOpenId
    var companyDetailOpenId by remember { mutableStateOf<Int?>(null) }
    var companyDetailOpen by remember { mutableStateOf<CompanyDetail?>(null) }
    // True while the open
    // post/club post/stack description rather
    // castCharacterOnTop/castPersonOnTop, just there's no
    // for Company, only this
    // page's own onBack, same
    var castCompanyOnTop by remember { mutableStateOf(false) }
    // True while the currently-open
    // inside a still-open Topic
    // parseMalProfileLink (there's no in-app
    // — they fall through
    // registered to open myanimelist.net/anime
    // AndroidManifest.xml), the tap round-trips
    // out the malLink handler
    // detailItem instead of a
    // are otherwise checked ahead
    // topic/stack opened *from* a
    // otherwise hide the freshly
    // closed. Reset by openDetail()
    var detailOnTopOfTopicOrStack by remember { mutableStateOf(false) }
    // Item to return to
    var discoverReturnItem by remember { mutableStateOf<MediaItem?>(null) }
    // Where the detour started
    // specific stack detail screen
    // back where the user
    // Set once per detour
    // the whole detour is
    // bottom nav bar.
    var discoverReturnDestination by remember { mutableStateOf<Destination?>(null) }
    var discoverReturnStack by remember { mutableStateOf<Pair<Int, String>?>(null) }
    fun openDetail(item: MediaItem) {
        // Always the start of
        // stack entry, etc. —
        // chain, that's openRelatedDetail below).
        // unreachable, so drop it
        vm.clearDetailCache()
        detailGoingBack = false
        detailStack = emptyList()
        stackReturnStack = emptyList()
        // A fresh top-level open
        // including a work opened
        // row, which also goes
        castCharacterOnTop = false
        // Same reasoning, one level
        // opened from a person
        // overlay from wherever it
        castPersonOnTop = false
        // Same reasoning — a
        // overlay opened from a
        castCompanyOnTop = false
        // Same reasoning, for the
        // detailOnTopOfTopicOrStack's doc comment) —
        // this back at false;
        // after calling openDetail(), for
        detailOnTopOfTopicOrStack = false
        // A title opened while
        // another result on the
        // that same detour —
        // returns to the real
        // fresh open (no detour
        if (discoverReturnDestination == null) discoverReturnItem = null
        selectedItem = item
    }
    fun openRelatedDetail(from: MediaItem, to: MediaItem) { detailGoingBack = false; detailStack = detailStack + from; selectedItem = to }
    // Opens the Character page
    // above for why. Every
    // now goes through this
    // to be gotten right
    // site used to set
    // whatever was underneath (same
    // leaving the skeleton on
    // raises vm.error for the
    fun openCharacter(malId: Int, castOnTop: Boolean = false) {
        characterDetailOpenId = malId
        characterDetailOpen = null
        castCharacterOnTop = castOnTop
        vm.openCharacterDetail(
            context, malId,
            onLoaded = { character -> if (characterDetailOpenId == malId) characterDetailOpen = character },
            onError = { if (characterDetailOpenId == malId) { characterDetailOpenId = null; castCharacterOnTop = false } },
        )
    }
    // Same shape as openCharacter
    fun openPerson(malId: Int, castOnTop: Boolean = false) {
        personDetailOpenId = malId
        personDetailOpen = null
        castPersonOnTop = castOnTop
        vm.openPersonDetail(
            context, malId,
            onLoaded = { person -> if (personDetailOpenId == malId) personDetailOpen = person },
            onError = { if (personDetailOpenId == malId) { personDetailOpenId = null; castPersonOnTop = false } },
        )
    }
    // Same shape as openCharacter/openPerson
    // the one case a
    // link tapped inside a
    // parseMalProfileLink and castCompanyOnTop's doc
    fun openCompany(malId: Int, castOnTop: Boolean = false) {
        companyDetailOpenId = malId
        companyDetailOpen = null
        castCompanyOnTop = castOnTop
        vm.openCompanyDetail(
            context, malId,
            onLoaded = { company -> if (companyDetailOpenId == malId) companyDetailOpen = company },
            onError = { if (companyDetailOpenId == malId) { companyDetailOpenId = null; castCompanyOnTop = false } },
        )
    }
    // A favorite anime/manga tapped on Profile (or Friends & Favorites) —
    // same fetch-then-open shape as openStackEntry, just by id/type directly
    // since favorites aren't tied to a stack.
    fun openFavoriteTitle(malId: Int, type: MediaType) {
        vm.openMalTitleDetail(context, malId, type) { openDetail(it) }
    }
    fun backDetail() {
        val leaving = selectedItem
        val prev = detailStack.lastOrNull()
        if (prev != null) {
            detailGoingBack = true; selectedItem = prev; detailStack = detailStack.dropLast(1)
            // Stepped back one level
            // from here (tapping a
            // fresh title anyway), so
            // linger until the whole
            leaving?.let { vm.forgetDetailPage(it.id, it.type) }
            return
        }
        // The entry was opened from a stack that sits on top of an original Detail page: put that
        // page back as selectedItem (its cache was never cleared) and drop the "entry on top"
        // flag so the still-open stack shows first; backing out of the stack then reveals it.
        stackReturnStack.lastOrNull()?.let { (origin, originHistory) ->
            detailGoingBack = true
            selectedItem = origin; detailStack = originHistory
            stackReturnStack = stackReturnStack.dropLast(1)
            detailOnTopOfTopicOrStack = false
            leaving?.let { vm.forgetDetailPage(it.id, it.type) }
            return
        }
        // Backing out from the
        // is now unreachable, so
        vm.clearDetailCache()
        selectedItem = null
        // Detail page is gone
        // let it linger true
        // detailOnTopOfTopicOrStack's doc comment).
        detailOnTopOfTopicOrStack = false
        // Only restore once the
        // been consumed (discoverReturnItem null)
        // intermediate title opened mid-detour,
        // underneath, not jump straight
        val destination = discoverReturnDestination
        if (discoverReturnItem == null && destination != null) {
            vm.destination = destination
            stackDetailOpen = discoverReturnStack
            discoverReturnDestination = null; discoverReturnStack = null
        }
    }
    // Forum topic screen state
    var forumTopicOpen by remember { mutableStateOf<Pair<Int, String>?>(null) }
    // (topicId, postId): set when a notification opens a topic at one specific post; cleared when the topic closes.
    var forumTopicJump by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(forumTopicOpen) { if (forumTopicOpen == null) forumTopicJump = null }
    // Handle tapped MAL link
    LaunchedEffect(malLink) {
        val uri = malLink ?: return@LaunchedEffect
        parseMalDeepLink(uri)?.let { (id, type) ->
            // Captured before openDetail() resets
            // default for every other
            // link tapped from inside
            // right after.
            val openedFromTopicOrStack = forumTopicOpen != null || stackDetailOpen != null
            vm.loading = true
            runCatching { MalApi(context).detail(id, type) }
                .onSuccess { openDetail(it); detailOnTopOfTopicOrStack = openedFromTopicOrStack }
                .onFailure { vm.error = it.message ?: "Could not load that MAL link" }
            vm.loading = false
        }
        onMalLinkHandled()
    }
    // Home full-screen destinations
    var rankingOpen by remember { mutableStateOf(false) }
    var recommendationsOpen by remember { mutableStateOf(false) }
    // Featured Articles browse grid + single-article reader. The
    // reader is a separate nullable state (rather than nested inside
    // the grid's own screen) so it can be reached both from the grid
    // and from Detail's "Recent Featured Articles" row while the grid
    // itself stays closed — same relationship as stacksBrowseKind/stackDetailOpen.
    var featuredArticlesOpen by remember { mutableStateOf(false) }
    var featuredArticleOpen by remember { mutableStateOf<Pair<String, String>?>(null) }
    // Full history list, opened from Home's "Last Updated List" — same
    // simple boolean-toggle shape as featuredArticlesOpen above, since
    // it's a single per-user page with no id to carry.
    var historyOpen by remember { mutableStateOf(false) }
    var notificationsOpen by remember { mutableStateOf(false) }
    var malAccountOpen by remember { mutableStateOf(false) }
    var messagesOpen by remember { mutableStateOf(false) }
    // The cached Reviews / Blogs / Messages / Episodes / Magazines lists belong to one account.
    LaunchedEffect(vm.signedIn) { BrowseCache.clear() }
    // Anime episode list (MAL id to title), opened from the detail page.
    var episodesOpen by remember { mutableStateOf<Pair<Int, String>?>(null) }
    // Community > Blogs reader / composer (0 = new entry) and Discover > Magazines (with the magazine being browsed, kept here so it survives opening a title).
    var blogOpen by remember { mutableStateOf<Int?>(null) }
    var blogComposeOpen by remember { mutableStateOf<Int?>(null) }
    var blogReload by remember { mutableIntStateOf(0) }
    var magazinesOpen by remember { mutableStateOf(false) }
    var magazineSelected by remember { mutableStateOf<com.kiko.tracker.data.api.MagazineRef?>(null) }
    // New (unread) private messages, shown on the avatar menu's Messages row. Refreshed whenever the menu opens.
    var messagesUnread by remember { mutableIntStateOf(0) }
    LaunchedEffect(vm.signedIn, vm.profileDrawerOpen) {
        if (vm.signedIn && vm.profileDrawerOpen) runCatching { MalSocialApi(context).unreadMessages() }.onSuccess { messagesUnread = it }
    }
    // Kept here (not inside the screen) so the tab survives opening a notification's page; reset to All each time the inbox closes.
    var notificationsTab by rememberSaveable { mutableStateOf(NotificationCategory.All) }
    LaunchedEffect(notificationsOpen) { if (!notificationsOpen) notificationsTab = NotificationCategory.All }
    // Schedule day to open
    var scheduleOpen by remember { mutableStateOf(false) }
    var scheduleInitialDay by remember { mutableStateOf(java.time.LocalDate.now().dayOfWeek) }
    fun openSchedule(day: java.time.DayOfWeek) { scheduleInitialDay = day; scheduleOpen = true }
    // About page open state
    var aboutOpen by remember { mutableStateOf(false) }
    // Full review readout state
    var reviewOpen by remember { mutableStateOf<Pair<ReviewEntry, String>?>(null) }
    // Reviews webview state
    fun openStacks() { stackDetailOpen = null; stacksBrowseKind = null; stacksSavedOpen = false; stacksHomeOpen = true }
    fun openStacksBrowse(kind: StackBrowseKind) { stackDetailOpen = null; stacksBrowseKind = kind }
    // Club detail state
    var clubDetailOpen by remember { mutableStateOf<MalClub?>(null) }
    // Full pages opened from
    var profileStatsOpen by remember { mutableStateOf(false) }
    // Friends & Favorites full page, opened from Profile — same
    // shape as profileStatsOpen above
    var malFriendsFavoritesOpen by remember { mutableStateOf(false) }
    // A friend/other MAL user's own profile, opened by tapping them in
    // FriendsRow/FriendsList — see TopScreen.FriendProfile's doc comment.
    // A real stack (unlike most of the plain nullable vars elsewhere in
    // this file): tapping a friend-of-a-friend pushes a new level on top,
    // so back steps out one friend at a time — friend-of-friend, then
    // friend, then back to the profile that started the chain — instead
    // of jumping straight home from any depth. The scraped page data for
    // each username visited is cached in the ViewModel (see
    // LibraryViewModel.FriendProfileState) for the life of this stack,
    // and dropped once it empties back out to Profile (below).
    var friendProfileStack by remember { mutableStateOf<List<TopScreen.FriendProfile>>(emptyList()) }
    fun openFriendProfile(friend: MalFriend) { friendProfileStack = friendProfileStack + TopScreen.FriendProfile(friend.username, friend.avatarUrl) }
    // Same push as openFriendProfile above, just for a username/avatar
    // pair coming straight off a Discover Users search result instead
    // of a MalFriend (that search has no separate "friend" concept —
    // it's any MAL user, so this reuses the exact same profile stack
    // and screen rather than inventing a parallel one).
    fun openUserProfile(username: String, avatarUrl: String?) { friendProfileStack = friendProfileStack + TopScreen.FriendProfile(username, avatarUrl) }
    fun backFriendProfile() {
        friendProfileStack = friendProfileStack.dropLast(1)
        if (friendProfileStack.isEmpty()) vm.clearFriendProfileCache()
    }
    // That friend's own Friends & Favorites tab, opened from within
    // FriendProfile — same shape as malFriendsFavoritesOpen above.
    var friendFriendsFavoritesOpen by remember { mutableStateOf<String?>(null) }
    var friendListStatusOpen by remember { mutableStateOf<TopScreen.FriendListStatus?>(null) }
    var settingsPageOpen by remember { mutableStateOf(false) }
    // Score distribution drill-down, opened
    var scoreFilterOpen by remember { mutableStateOf<Pair<MediaType, Int>?>(null) }
    // Year distribution drill-down, opened
    var yearFilterOpen by remember { mutableStateOf<Pair<MediaType, Int>?>(null) }
    // Format breakdown drill-down, opened
    var formatFilterOpen by remember { mutableStateOf<Pair<MediaType, String>?>(null) }
    // Genre breakdown drill-down, opened
    var genreFilterOpen by remember { mutableStateOf<Pair<MediaType, String>?>(null) }
    // Full "Interest Stacks" page,
    // renders on top of
    // instant back is pressed,
    // need for a separate
    var mediaStacksOpen by remember { mutableStateOf<MediaItem?>(null) }
    // An entry tapped inside a stack. If that stack was opened from an anime/manga Detail page
    // (or its "Interest Stacks" list), that original page is still selectedItem underneath, so
    // stash it (and its related-title history) in stackReturnStack instead of going through
    // openDetail(), which would wipe the detail cache and history. The stack stays open under the
    // entry: back from the entry shows the stack, and back from the stack shows the original
    // page again (see backDetail). A stack opened from anywhere else (Home/Stacks home/Browse/
    // Topic) has no such page, so keep the plain overlay behavior.
    fun openDetailFromStack(item: MediaItem) {
        val origin = selectedItem
        if (origin == null) { openDetail(item); detailOnTopOfTopicOrStack = true; return }
        stackReturnStack = stackReturnStack + (origin to detailStack)
        detailGoingBack = false
        detailStack = emptyList()
        selectedItem = item
        detailOnTopOfTopicOrStack = true
    }
    // A title's community score
    // more" on Status distribution
    // somewhere you navigate/browse (same
    var scoreStatsOpen by remember { mutableStateOf<MediaItem?>(null) }
    // "See more" on Detail's Reviews row — opens the full-page Reviews list
    // (TopScreen.ReviewList), an overlay like mediaStacksOpen. Re-runs the same
    // cached onLoadReviews rather than fetching separately.
    var reviewListOpen by remember { mutableStateOf<MediaItem?>(null) }
    // Write a Review editor (TopScreen.WriteReview) — an overlay like reviewListOpen.
    var writeReviewOpen by remember { mutableStateOf<MediaItem?>(null) }
    // "Recommend a similar title" sheet, opened from a title page.
    var recommendFor by remember { mutableStateOf<MediaItem?>(null) }
    // Related graph page (TopScreen.RelationGraph) — an overlay like reviewListOpen.
    var relationGraphOpen by remember { mutableStateOf<MediaItem?>(null) }
    // "See more" on Detail's Recent Forum Discussion row — same
    // sheet-over-current-screen shape (still a tray). Rendered only
    // while forumTopicOpen == null: tapping a topic inside the sheet pushes
    // forumTopicOpen on top of it instead of dismissing it, so
    // the sheet reappears on its own once that topic's onBack fires.
    var forumDiscussionListOpen by remember { mutableStateOf<MediaItem?>(null) }
    // Jump from a detail
    // Clears every other overlay
    // page can be reached
    // of those leaves its
    // topScreen's priority chain checks
    // once selectedItem is cleared
    // instead of the Discover
    // of a stack would
    fun jumpToDiscover(from: MediaItem, type: String, filters: DiscoverFilters) {
        // Only remember the true
        // detour — a jump
        // another creator link while
        // overwrite it with the
        if (discoverReturnDestination == null) {
            discoverReturnDestination = vm.destination
            discoverReturnStack = stackDetailOpen
        }
        discoverReturnItem = from
        // Deliberately NOT calling vm.clearDetailCache()
        // this is just a
        // genre chip), and `from`
        // detour is backed out
        // re-fetch everything (related/recommended rows,
        // scratch instead of popping
        // for a page that's
        // dropped for real once
        // resets the search itself
        selectedItem = null; detailStack = emptyList(); stackReturnStack = emptyList()
        characterDetailOpenId = null; characterDetailOpen = null; castCharacterOnTop = false
        personDetailOpenId = null; personDetailOpen = null; castPersonOnTop = false
        companyDetailOpenId = null; companyDetailOpen = null
        stackDetailOpen = null; stacksBrowseKind = null; stacksSavedOpen = false; stacksHomeOpen = false
        clubDetailOpen = null
        mediaStacksOpen = null; reviewListOpen = null; writeReviewOpen = null; relationGraphOpen = null
        rankingOpen = false; recommendationsOpen = false; scheduleOpen = false
        featuredArticlesOpen = false; featuredArticleOpen = null; historyOpen = false; notificationsOpen = false; malAccountOpen = false; messagesOpen = false
        blogOpen = null; blogComposeOpen = null; magazinesOpen = false; magazineSelected = null; episodesOpen = null; vm.updateDialogOpen = false
        forumTopicOpen = null; aboutOpen = false; reviewOpen = null
        vm.profileDrawerOpen = false
        profileStatsOpen = false; malFriendsFavoritesOpen = false; friendProfileStack = emptyList(); vm.clearFriendProfileCache(); friendFriendsFavoritesOpen = null; friendListStatusOpen = null; settingsPageOpen = false; scoreFilterOpen = null; yearFilterOpen = null; formatFilterOpen = null
        genreFilterOpen = null
        vm.destination = Destination.Discover
        vm.runDiscoverSearch(context, "", type, filters)
    }
    // Tapping a MAL push notification: close whatever is on top and land on the notification inbox.
    LaunchedEffect(openNotifications) {
        if (!openNotifications) return@LaunchedEffect
        selectedItem = null; detailStack = emptyList(); stackReturnStack = emptyList()
        characterDetailOpenId = null; characterDetailOpen = null; castCharacterOnTop = false
        personDetailOpenId = null; personDetailOpen = null; castPersonOnTop = false
        companyDetailOpenId = null; companyDetailOpen = null
        stackDetailOpen = null; stacksBrowseKind = null; stacksSavedOpen = false; stacksHomeOpen = false
        clubDetailOpen = null
        mediaStacksOpen = null; reviewListOpen = null; writeReviewOpen = null; relationGraphOpen = null
        rankingOpen = false; recommendationsOpen = false; scheduleOpen = false
        featuredArticlesOpen = false; featuredArticleOpen = null; historyOpen = false; notificationsOpen = false; malAccountOpen = false; messagesOpen = false
        blogOpen = null; blogComposeOpen = null; magazinesOpen = false; magazineSelected = null; episodesOpen = null; vm.updateDialogOpen = false
        forumTopicOpen = null; aboutOpen = false; reviewOpen = null
        vm.profileDrawerOpen = false
        profileStatsOpen = false; malFriendsFavoritesOpen = false; friendProfileStack = emptyList(); vm.clearFriendProfileCache(); friendFriendsFavoritesOpen = null; friendListStatusOpen = null; settingsPageOpen = false; scoreFilterOpen = null; yearFilterOpen = null; formatFilterOpen = null
        genreFilterOpen = null
        notificationsOpen = true
        onNotificationsHandled()
    }
    // Live-merge search result —
    // manga ids are separate
    // Steins;Gate Movie: Fuka Ryouiki
    val editorItem = editor?.let { ed -> vm.visibleItems.find { it.id == ed.id && it.type == ed.type } ?: vm.items.find { it.id == ed.id && it.type == ed.type } ?: ed }
    // Prefer live item copy
    val detailItem = selectedItem?.let { sel -> vm.items.find { it.id == sel.id && it.type == sel.type } ?: sel }
    // Back press returns home
    BackHandler(enabled = detailItem == null && characterDetailOpenId == null && personDetailOpenId == null && companyDetailOpenId == null && !rankingOpen && !recommendationsOpen && !scheduleOpen && forumTopicOpen == null && !aboutOpen && reviewOpen == null && !stacksHomeOpen && stacksBrowseKind == null && stackDetailOpen == null && mediaStacksOpen == null && reviewListOpen == null && writeReviewOpen == null && relationGraphOpen == null && !stacksSavedOpen && clubDetailOpen == null && !profileStatsOpen && !malFriendsFavoritesOpen && friendProfileStack.isEmpty() && friendFriendsFavoritesOpen == null && friendListStatusOpen == null && !settingsPageOpen && scoreFilterOpen == null && yearFilterOpen == null && formatFilterOpen == null && genreFilterOpen == null && !featuredArticlesOpen && featuredArticleOpen == null && !historyOpen && !notificationsOpen && !malAccountOpen && !messagesOpen && blogOpen == null && blogComposeOpen == null && !magazinesOpen && episodesOpen == null && !vm.updateDialogOpen && !vm.profileDrawerOpen && (vm.destination != com.kiko.tracker.data.model.StartTabPrefs.tab || discoverReturnItem != null)) {
        val returnItem = discoverReturnItem
        if (returnItem != null && vm.destination == Destination.Discover) {
            discoverReturnItem = null
            selectedItem = returnItem
            // Same reset as onExitResults
            // normally beats this one
            // but keep this in
            // always drop the search
            vm.exitDiscoverSearch()
        } else {
            vm.destination = com.kiko.tracker.data.model.StartTabPrefs.tab
        }
    }
    val darkTheme = when (vm.themeMode) { ThemeMode.System -> isSystemInDarkTheme(); ThemeMode.Light -> false; ThemeMode.Dark -> true }
    // Default palette uses constants
    val c = remember(darkTheme, vm.colorSource, vm.paletteStyle, vm.customColorHex, vm.amoledDark) {
        val base = if (vm.colorSource == ColorSource.AppDefault && vm.paletteStyle == PaletteStyle.TonalSpot) {
            if (darkTheme) DarkKiko else LightKiko
        } else if (vm.colorSource == ColorSource.Dynamic && vm.paletteStyle == PaletteStyle.TonalSpot && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            systemDynamicPalette(context, darkTheme)
        } else {
            themedPalette(resolveSeedColor(context, vm.colorSource, vm.customColorHex, darkTheme), vm.paletteStyle, darkTheme)
        }
        if (darkTheme && vm.amoledDark) amoledify(base) else base
    }
    // Top-level destinations are only present at the root of the hierarchy.
    // Calculating this once also lets the app switch between a navigation bar
    // and rail without every detail route owning a slightly different shell.
    val showNavigation = detailItem == null && characterDetailOpenId == null && personDetailOpenId == null && companyDetailOpenId == null && !rankingOpen && !recommendationsOpen && !scheduleOpen && forumTopicOpen == null && !aboutOpen && reviewOpen == null && !stacksHomeOpen && stacksBrowseKind == null && stackDetailOpen == null && mediaStacksOpen == null && reviewListOpen == null && writeReviewOpen == null && relationGraphOpen == null && !stacksSavedOpen && clubDetailOpen == null && !profileStatsOpen && !malFriendsFavoritesOpen && friendProfileStack.isEmpty() && friendFriendsFavoritesOpen == null && friendListStatusOpen == null && !settingsPageOpen && scoreFilterOpen == null && yearFilterOpen == null && formatFilterOpen == null && genreFilterOpen == null && !featuredArticlesOpen && featuredArticleOpen == null && !historyOpen && !notificationsOpen && !malAccountOpen && !messagesOpen && blogOpen == null && blogComposeOpen == null && !magazinesOpen && episodesOpen == null && !vm.updateDialogOpen && !vm.profileDrawerOpen
    val selectDestination: (Destination) -> Unit = {
        discoverReturnItem = null
        discoverReturnDestination = null
        discoverReturnStack = null
        vm.destination = it
    }
    SyncSystemBars(darkTheme, c.background)
    CompositionLocalProvider(LocalKikoColors provides c, LocalTitleLanguage provides vm.titleLanguage, LocalCompactList provides vm.compactList, LocalGridColumns provides vm.gridColumns) {
        MaterialTheme(
            // Full Expressive ColorScheme generated
            // frame is already using
            // outline, inverse, error) comes
            // 7-role approximation, so MaterialTheme.colorScheme
            // LocalKikoColors.current always agree.
            colorScheme = c.toMaterialColorScheme(darkTheme),
            typography = KikoTypography,
            shapes = KikoShapes,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // 600dp is the canonical compact/medium breakpoint. A rail on
                // tablets and foldables leaves content with far more usable
                // vertical room, while phones retain the familiar bottom bar.
                val useNavigationRail = showNavigation && maxWidth >= 600.dp
                Row(Modifier.fillMaxSize()) {
                    if (useNavigationRail) {
                        KikoNavigationRail(
                            selected = vm.destination,
                            onDoubleTapDiscover = { vm.openDiscoverSearch(context) },
                            select = selectDestination,
                        )
                    }
                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = c.background,
                        bottomBar = {
                            if (showNavigation && !useNavigationRail) {
                                BottomBar(
                                    selected = vm.destination,
                                    onDoubleTapDiscover = { vm.openDiscoverSearch(context) },
                                    select = selectDestination,
                                )
                            }
                        },
                    ) { padding ->
                        // The top inset is applied per screen (inside the AnimatedContent below) instead of
                        // here, so the anime/manga Detail banner can run underneath the status bar while every
                        // other screen keeps its normal inset and slides in/out together with it.
                        // The live inset can read 0 for the first frame(s) of a cold start (the window's insets haven't
                        // been dispatched yet), which drew every page's header under the status bar until they arrived.
                        // Until a real value has been seen this run, fall back to the last one we measured.
                        val liveTopInset = padding.calculateTopPadding()
                        val insetPrefs = remember { context.getSharedPreferences("kiko_ui", android.content.Context.MODE_PRIVATE) }
                        val insetKey = if (androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) "status_top_dp_land" else "status_top_dp_port"
                        val cachedTopInset = remember(insetKey) { insetPrefs.getFloat(insetKey, 0f).dp }
                        // Plain holder, not State: it's only read here, and the padding changing already triggers the
                        // recomposition, so writing it must not schedule another one.
                        val seenLiveTopInset = remember(insetKey) { booleanArrayOf(false) }
                        val topInset = if (liveTopInset > 0.dp || seenLiveTopInset[0]) liveTopInset else cachedTopInset
                        SideEffect {
                            if (liveTopInset > 0.dp) {
                                seenLiveTopInset[0] = true
                                if (liveTopInset.value != cachedTopInset.value) insetPrefs.edit().putFloat(insetKey, liveTopInset.value).apply()
                            }
                        }
                        val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                        Box(Modifier.fillMaxSize().padding(start = padding.calculateStartPadding(layoutDirection), end = padding.calculateEndPadding(layoutDirection), bottom = padding.calculateBottomPadding()).consumeWindowInsets(PaddingValues(start = padding.calculateStartPadding(layoutDirection), end = padding.calculateEndPadding(layoutDirection), bottom = padding.calculateBottomPadding()))) {
                            // Open pages that can sit on top of each other, listed lowest default priority first (this is the
                            // order used when several appear in the same frame). overlayOrder remembers the order they were
                            // actually opened in; keys include the page's id so replacing one (a different topic, another
                            // company) counts as a fresh open and moves it to the top.
                            val overlayOrder = remember { mutableListOf<String>() }
                            val activeOverlays = buildList<Pair<String, TopScreen>> {
                                featuredArticleOpen?.let { add("article:${it.first}" to TopScreen.FeaturedArticle(it.first, it.second)) }
                                forumTopicOpen?.let { add("topic:${it.first}" to TopScreen.Topic(it.first, it.second)) }
                                episodesOpen?.let { add("episodes:${it.first}" to TopScreen.Episodes(it.first, it.second)) }
                                if (vm.updateDialogOpen) add("changelog" to TopScreen.Changelog)
                                mediaStacksOpen?.let { add("mediaStacks" to TopScreen.MediaStacks(it)) }
                                reviewListOpen?.let { add("reviewList" to TopScreen.ReviewList(it)) }
                                writeReviewOpen?.let { add("writeReview" to TopScreen.WriteReview(it)) }
                                relationGraphOpen?.let { add("relationGraph" to TopScreen.RelationGraph(it)) }
                                stackDetailOpen?.let { add("stack:${it.first}" to TopScreen.StackDetail(it.first, it.second)) }
                                if (detailOnTopOfTopicOrStack && detailItem != null) add("detail" to TopScreen.Detail(detailItem))
                                if (castCompanyOnTop) companyDetailOpenId?.let { add("company:$it" to TopScreen.CompanyPage(it, companyDetailOpen)) }
                                if (castCharacterOnTop) characterDetailOpenId?.let { add("character:$it" to TopScreen.CharacterPage(it, characterDetailOpen)) }
                                if (castPersonOnTop) personDetailOpenId?.let { add("person:$it" to TopScreen.PersonPage(it, personDetailOpen)) }
                            }
                            overlayOrder.retainAll(activeOverlays.map { it.first }.toSet())
                            activeOverlays.forEach { (key, _) -> if (key !in overlayOrder) overlayOrder.add(key) }
                            val topOverlay = overlayOrder.lastOrNull()?.let { key -> activeOverlays.first { it.first == key }.second }
                            val topScreen = when {
                                reviewOpen != null -> TopScreen.Review(reviewOpen!!.first, reviewOpen!!.second)
                                // A character opened from
                                // onOpenCharacter below) must show
                                // detailItem is still set
                                // explicit signal for that,
                                // Detail is opened from
                                // own Animeography/Mangaography row —
                                // never lingers past the
                                // A person opened from
                                // voice-actor row — same
                                // further out, so it
                                // Pages that can be stacked on one another (cast pages, a title opened from a topic/stack, stacks, topics,
                                // articles) rank by WHEN they were opened: the newest sits on top, whatever kind it is. A fixed ranking here
                                // used to hide anything opened from a higher-ranked page (e.g. a company page's Recent News stayed hidden
                                // until the company page was closed). See overlayOrder above.
                                topOverlay != null -> topOverlay
                                detailItem != null -> TopScreen.Detail(detailItem)
                                characterDetailOpenId != null -> TopScreen.CharacterPage(characterDetailOpenId!!, characterDetailOpen)
                                personDetailOpenId != null -> TopScreen.PersonPage(personDetailOpenId!!, personDetailOpen)
                                companyDetailOpenId != null -> TopScreen.CompanyPage(companyDetailOpenId!!, companyDetailOpen)
                                featuredArticlesOpen -> TopScreen.FeaturedArticles
                                clubDetailOpen != null -> TopScreen.ClubDetail(clubDetailOpen!!)
                                historyOpen -> TopScreen.History
                                notificationsOpen -> TopScreen.Notifications
                                malAccountOpen -> TopScreen.MalAccount
                                messagesOpen -> TopScreen.Messages
                                blogComposeOpen != null -> TopScreen.BlogCompose(blogComposeOpen!!)
                                blogOpen != null -> TopScreen.BlogReader(blogOpen!!)
                                magazinesOpen -> TopScreen.Magazines
                                rankingOpen -> TopScreen.Ranking
                                recommendationsOpen -> TopScreen.Recommendations
                                scheduleOpen -> TopScreen.Schedule(scheduleInitialDay)
                                stacksBrowseKind != null -> TopScreen.StacksBrowse(stacksBrowseKind!!)
                                stacksSavedOpen -> TopScreen.StacksSaved
                                stacksHomeOpen -> TopScreen.StacksHome
                                aboutOpen -> TopScreen.About
                                scoreFilterOpen != null -> TopScreen.ScoreFilter(scoreFilterOpen!!.first, scoreFilterOpen!!.second)
                                yearFilterOpen != null -> TopScreen.YearFilter(yearFilterOpen!!.first, yearFilterOpen!!.second)
                                formatFilterOpen != null -> TopScreen.FormatFilter(formatFilterOpen!!.first, formatFilterOpen!!.second)
                                genreFilterOpen != null -> TopScreen.GenreFilter(genreFilterOpen!!.first, genreFilterOpen!!.second)
                                friendFriendsFavoritesOpen != null -> TopScreen.FriendFriendsFavorites(friendFriendsFavoritesOpen!!)
                                friendListStatusOpen != null -> friendListStatusOpen!!
                                friendProfileStack.isNotEmpty() -> friendProfileStack.last()
                                malFriendsFavoritesOpen -> TopScreen.MalFriendsFavorites
                                profileStatsOpen -> TopScreen.ProfileStats
                                settingsPageOpen -> TopScreen.SettingsPage
                                vm.profileDrawerOpen -> TopScreen.AccountSheet
                                else -> TopScreen.Tab(vm.destination)
                            }
                            AnimatedContent(
                                targetState = topScreen,
                                contentKey = { it.navKey() },
                                transitionSpec = {
                                    when {
                                        targetState.isFullPage() && !initialState.isFullPage() -> PushEnter togetherWith PushExit
                                        !targetState.isFullPage() && initialState.isFullPage() -> PopEnter togetherWith PopExit
                                        // Related/recommended hops: both sides
                                        // the two branches above
                                        // to a flat cross-fade
                                        // related title and then
                                        // abrupt "pop". Give it
                                        // back) motion the rest
                                        targetState is TopScreen.Detail && initialState is TopScreen.Detail ->
                                            if (detailGoingBack) PopEnter togetherWith PopExit else PushEnter togetherWith PushExit
                                        // Pages opened from the avatar sheet slide over it;
                                        // backing out slides them away to reveal it again.
                                        initialState is TopScreen.AccountSheet && targetState.isFullPage() -> PushEnter togetherWith PushExit
                                        targetState is TopScreen.AccountSheet && initialState.isFullPage() -> PopEnter togetherWith PopExit
                                        else -> FadeEnter togetherWith FadeExit
                                    }
                                },
                                label = "topScreen",
                            ) { screen ->
                                Box(Modifier.fillMaxSize().padding(top = if (screen is TopScreen.Detail) 0.dp else topInset)) {
                                    when (screen) {
                                        is TopScreen.Detail -> DetailScreen(
                                            screen.item,
                                            actions = DetailScreenActions(
                                                onBack = ::backDetail,
                                                onEdit = { editor = it },
                                                onOpenRelated = { rel -> vm.openRelated(context, rel) { fetched -> openRelatedDetail(screen.item, fetched) } },
                                                onBackfillRelated = { id, type, onFound, onDone -> vm.backfillRelated(context, id, type, onFound, onDone) },
                                                onBackfillThemes = { id, type, onFound, onDone -> vm.backfillThemes(context, id, type, onFound, onDone) },
                                                onBackfillCovers = { id, type, onFound, onDone -> vm.backfillCovers(context, id, type, onFound, onDone) },
                                                onLoadRecommended = { forItem, onFound, onDone -> vm.loadUserRecommendations(context, forItem, onFound, onDone) },
                                                onResolveEnglishTitles = { kind, ids -> vm.englishTitlesFor(context, ids, kind) },
                                                onOpenRecommended = { rec -> vm.openRecommended(context, rec) { fetched -> openRelatedDetail(screen.item, fetched) } },
                                                onLoadStatusDistribution = { forItem, onFound, onDone -> vm.loadStatusDistribution(context, forItem, onFound, onDone) },
                                                onOpenScoreStats = { scoreStatsOpen = it },
                                                onLoadStacks = { forItem, onFound -> vm.loadMediaStacks(forItem, onFound) },
                                                onOpenStacksList = { mediaStacksOpen = it },
                                                onOpenStack = { id, title -> stackDetailOpen = id to title },
                                                onLoadStackCovers = { stackId, onFound -> vm.loadStackCovers(stackId, onFound) },
                                                onLoadNews = { forItem, onFound, onDone -> vm.loadDetailNews(context, forItem, onFound, onDone) },
                                                onLoadForumDiscussion = { forItem, onFound, onDone -> vm.loadDetailForumDiscussion(context, forItem, onFound, onDone) },
                                                onLoadFeaturedArticles = { forItem, onFound, onDone -> vm.loadDetailFeaturedArticles(context, forItem, onFound, onDone) },
                                                onLoadLinks = { forItem, onFound, onDone -> vm.loadDetailLinks(context, forItem, onFound, onDone) },
                                                onLoadFavorites = { forItem, onFound, onDone -> vm.loadDetailFavorites(context, forItem, onFound, onDone) },
                                                onLoadTrailers = { forItem, onFound -> vm.loadMediaTrailers(forItem, onFound) },
                                                onOpenTopic = { id, title -> forumTopicOpen = id to title },
                                                onOpenFeaturedArticle = { url, articleTitle -> featuredArticleOpen = url to articleTitle },
                                                onLoadCharacters = { forItem, onFound, onDone, onError -> vm.loadCharacters(forItem, onFound, onDone, onError) },
                                                onLoadReviews = { forItem, onFound, onDone -> vm.loadReviews(forItem, onFound, onDone) },
                                                onOpenReview = { rev -> reviewOpen = rev to screen.item.title },
                                                onOpenReviewList = { reviewListOpen = it },
                                                onWriteReview = { writeReviewOpen = it },
                                                onRecommend = if (vm.signedIn) { { recommendFor = it } } else null,
                                                onOpenEpisodes = { episodesOpen = (it.id.toIntOrNull() ?: 0) to it.title },
                                                onOpenRelationGraph = { relationGraphOpen = it },
                                                onOpenForumDiscussionList = { forumDiscussionListOpen = it },
                                                onLeaveScroll = { index, offset -> vm.saveDetailScroll(screen.item.id, screen.item.type, index, offset) },
                                                onSelectTab = { tab -> vm.saveDetailTab(screen.item.id, screen.item.type, tab) },
                                                onLeaveRelatedScroll = { index, offset -> vm.saveRelatedRowScroll(screen.item.id, screen.item.type, index, offset) },
                                                onLeaveRecommendedScroll = { index, offset -> vm.saveRecommendedRowScroll(screen.item.id, screen.item.type, index, offset) },
                                                onLeaveCharactersScroll = { index, offset -> vm.saveCharactersRowScroll(screen.item.id, screen.item.type, index, offset) },
                                                onLeaveReviewsScroll = { index, offset -> vm.saveReviewsRowScroll(screen.item.id, screen.item.type, index, offset) },
                                                onGenreClick = { genre ->
                                                    jumpToDiscover(screen.item, if (screen.item.type == MediaType.Manga) "Manga" else "Anime", DiscoverFilters(genres = setOf(genre)))
                                                },
                                                onCreatorClick = { creator ->
                                                    jumpToDiscover(screen.item, if (screen.item.type == MediaType.Manga) "Manga" else "Anime", DiscoverFilters(creator = creator))
                                                },
                                                onOpenCreator = { creator, onDone ->
                                                    val isManga = screen.item.type == MediaType.Manga
                                                    vm.resolveCreatorId(screen.item.type, creator) { id ->
                                                        onDone()
                                                        when {
                                                            id == null -> android.widget.Toast.makeText(context, "Couldn't find ${if (isManga) "author" else "company"} page", android.widget.Toast.LENGTH_SHORT).show()
                                                            isManga -> openPerson(id, castOnTop = true)
                                                            else -> openCompany(id, castOnTop = true)
                                                        }
                                                    }
                                                },
                                                onLoadAiringEpisode = { forItem -> vm.loadAiringEpisode(forItem) },
                                                onOpenCharacter = { malId -> openCharacter(malId, castOnTop = true) },
                                                onOpenPerson = { malId -> openPerson(malId, castOnTop = true) },
                                                onLoadFavoriteStatus = { vm.ensureMyFavoritesLoaded(context) },
                                                onToggleFavorite = {
                                                    val malId = screen.item.id.toIntOrNull()
                                                    if (malId != null) {
                                                        val kind = if (screen.item.type == MediaType.Manga) FavoriteKind.Manga else FavoriteKind.Anime
                                                        vm.toggleFavorite(context, kind, malId, !vm.isFavorited(kind, malId))
                                                    }
                                                },
                                            ),
                                            relatedLoadingId = vm.relatedLoadingId,
                                            recommendedLoadingId = vm.recommendedLoadingId,
                                            castLoadingId = vm.characterDetailLoadingId,
                                            initialScroll = vm.getDetailScroll(screen.item.id, screen.item.type),
                                            initialTab = vm.getDetailTab(screen.item.id, screen.item.type),
                                            initialRelatedScroll = vm.getRelatedRowScroll(screen.item.id, screen.item.type),
                                            initialRecommendedScroll = vm.getRecommendedRowScroll(screen.item.id, screen.item.type),
                                            initialCharactersScroll = vm.getCharactersRowScroll(screen.item.id, screen.item.type),
                                            initialReviewsScroll = vm.getReviewsRowScroll(screen.item.id, screen.item.type),
                                            cachedSnapshot = vm.peekDetailCache(screen.item.id, screen.item.type),
                                            myListStatus = vm.items.mapNotNull { li -> li.id.toIntOrNull()?.let { (it to li.type) to li.status } }.toMap(),
                                            airingInfo = vm.getCachedAiring(screen.item.id),
                                            favorited = screen.item.id.toIntOrNull()?.let { malId -> vm.isFavorited(if (screen.item.type == MediaType.Manga) FavoriteKind.Manga else FavoriteKind.Anime, malId) } ?: false,
                                        )
                                        is TopScreen.CharacterPage -> CharacterDetailScreen(
                                            screen.malId,
                                            screen.character,
                                            onBack = { characterDetailOpenId = null; characterDetailOpen = null; castCharacterOnTop = false; vm.forgetCharacterPage(screen.malId) },
                                            onOpenWork = { malId, type -> vm.openCharacterWork(context, malId, type, ::openDetail) },
                                            onOpenPerson = { malId -> openPerson(malId, castOnTop = true) },
                                            workLoadingId = vm.characterWorkLoadingId,
                                            myListStatus = vm.items.mapNotNull { li -> li.id.toIntOrNull()?.let { (it to li.type) to li.status } }.toMap(),
                                            initialScroll = vm.getCharacterScroll(screen.malId),
                                            initialAnimeScroll = vm.getCharacterAnimeScroll(screen.malId),
                                            initialMangaScroll = vm.getCharacterMangaScroll(screen.malId),
                                            onLeaveScroll = { index, offset -> vm.saveCharacterScroll(screen.malId, index, offset) },
                                            onLeaveAnimeScroll = { index, offset -> vm.saveCharacterAnimeScroll(screen.malId, index, offset) },
                                            onLeaveMangaScroll = { index, offset -> vm.saveCharacterMangaScroll(screen.malId, index, offset) },
                                            favorited = vm.isFavorited(FavoriteKind.Character, screen.malId),
                                            onLoadFavoriteStatus = { vm.ensureMyFavoritesLoaded(context) },
                                            onToggleFavorite = { vm.toggleFavorite(context, FavoriteKind.Character, screen.malId, !vm.isFavorited(FavoriteKind.Character, screen.malId)) },
                                        )
                                        is TopScreen.PersonPage -> PersonDetailScreen(
                                            screen.malId,
                                            screen.person,
                                            onBack = { personDetailOpenId = null; personDetailOpen = null; castPersonOnTop = false; vm.forgetPersonPage(screen.malId) },
                                            onOpenWork = { malId, type -> vm.openCharacterWork(context, malId, type, ::openDetail) },
                                            workLoadingId = vm.characterWorkLoadingId,
                                            onResolveEnglishTitles = { kind, ids -> vm.englishTitlesFor(context, ids, kind) },
                                            myListStatus = vm.items.mapNotNull { li -> li.id.toIntOrNull()?.let { (it to li.type) to li.status } }.toMap(),
                                            initialScroll = vm.getPersonScroll(screen.malId),
                                            initialRolesScroll = vm.getPersonRolesScroll(screen.malId),
                                            initialStaffScroll = vm.getPersonStaffScroll(screen.malId),
                                            initialMangaScroll = vm.getPersonMangaScroll(screen.malId),
                                            onLeaveScroll = { index, offset -> vm.savePersonScroll(screen.malId, index, offset) },
                                            onLeaveRolesScroll = { index, offset -> vm.savePersonRolesScroll(screen.malId, index, offset) },
                                            onLeaveStaffScroll = { index, offset -> vm.savePersonStaffScroll(screen.malId, index, offset) },
                                            onLeaveMangaScroll = { index, offset -> vm.savePersonMangaScroll(screen.malId, index, offset) },
                                            favorited = vm.isFavorited(FavoriteKind.Person, screen.malId),
                                            onLoadFavoriteStatus = { vm.ensureMyFavoritesLoaded(context) },
                                            onToggleFavorite = { vm.toggleFavorite(context, FavoriteKind.Person, screen.malId, !vm.isFavorited(FavoriteKind.Person, screen.malId)) },
                                        )
                                        is TopScreen.CompanyPage -> CompanyDetailScreen(
                                            screen.malId,
                                            screen.company,
                                            onBack = { companyDetailOpenId = null; companyDetailOpen = null; castCompanyOnTop = false; vm.forgetCompanyPage(screen.malId) },
                                            // A company's anime grid
                                            // fetch-then-openDetail helper Character/PersonPage's own
                                            // work rows already share
                                            onOpenWork = { malId -> vm.openCharacterWork(context, malId, MediaType.Anime, ::openDetail) },
                                            // The one Recent News
                                            // HomeScreen's own News snapshots
                                            // news link already do.
                                            onOpenNews = { id, title -> forumTopicOpen = id to title },
                                            workLoadingId = vm.characterWorkLoadingId,
                                            onResolveEnglishTitles = { ids -> vm.englishTitlesFor(context, ids) },
                                            myListStatus = vm.items.mapNotNull { li -> li.id.toIntOrNull()?.takeIf { li.type == MediaType.Anime }?.let { it to li.status } }.toMap(),
                                            initialScroll = vm.getCompanyScroll(screen.malId),
                                            onLeaveScroll = { index, offset -> vm.saveCompanyScroll(screen.malId, index, offset) },
                                            favorited = vm.isFavorited(FavoriteKind.Company, screen.malId),
                                            onLoadFavoriteStatus = { vm.ensureMyFavoritesLoaded(context) },
                                            onToggleFavorite = { vm.toggleFavorite(context, FavoriteKind.Company, screen.malId, !vm.isFavorited(FavoriteKind.Company, screen.malId)) },
                                        )
                                        TopScreen.FeaturedArticles -> FeaturedArticlesScreen(vm, onBack = { featuredArticlesOpen = false }, onOpenArticle = { url, articleTitle -> featuredArticleOpen = url to articleTitle })
                                        TopScreen.History -> HistoryScreen(vm, onBack = { historyOpen = false }, onOpenDetail = ::openDetail)
                                        TopScreen.Notifications -> NotificationsScreen(vm, selectedTab = notificationsTab, onSelectTab = { notificationsTab = it }, onBack = { notificationsOpen = false }, onOpenUser = ::openUserProfile, onOpenTitle = { malId, type -> openFavoriteTitle(malId, type) }, onOpenTopic = { id, title, postId -> forumTopicJump = postId?.let { id to it }; forumTopicOpen = id to title }, onOpenClub = { clubDetailOpen = it })
                                        is TopScreen.FeaturedArticle -> FeaturedArticleScreen(vm = vm, url = screen.url, title = screen.title, onBack = { featuredArticleOpen = null }, onOpenCharacter = { malId -> openCharacter(malId, castOnTop = true) }, onOpenPerson = { malId -> openPerson(malId, castOnTop = true) }, onOpenCompany = { malId -> openCompany(malId, castOnTop = true) })
                                        TopScreen.Ranking -> RankingScreen(vm, onBack = { rankingOpen = false }, onOpenDetail = ::openDetail)
                                        TopScreen.Recommendations -> RecommendationsScreen(vm, onBack = { recommendationsOpen = false }, onOpenDetail = ::openDetail, onEdit = { editor = it }, selectedItem = editor)
                                        is TopScreen.Schedule -> ScheduleScreen(vm, initialDay = screen.initialDay, onBack = { scheduleOpen = false }, onOpenDetail = ::openDetail)
                                        is TopScreen.Topic -> ForumTopicScreen(vm, topicId = screen.topicId, title = screen.title, jumpToPostId = forumTopicJump?.takeIf { it.first == screen.topicId }?.second, onBack = { forumTopicOpen = null }, onOpenCharacter = { malId -> openCharacter(malId, castOnTop = true) }, onOpenPerson = { malId -> openPerson(malId, castOnTop = true) }, onOpenCompany = { malId -> openCompany(malId, castOnTop = true) })
                                        TopScreen.Changelog -> ChangelogScreen(
                                            updateInfo = vm.updateInfo,
                                            downloadProgress = vm.updateDownloadProgress,
                                            needsInstallPermission = vm.updateNeedsInstallPermission,
                                            error = vm.updateError,
                                            onDownload = { vm.downloadAndInstallUpdate(context) },
                                            onOpenInstallSettings = { vm.updateNeedsInstallPermission = false; context.startActivity(AppUpdateChecker(context).installPermissionSettingsIntent()) },
                                            onSkip = { vm.skipUpdate(context) },
                                            onBack = { vm.updateDialogOpen = false; vm.updateNeedsInstallPermission = false; vm.updateError = null },
                                        )
                                        TopScreen.About -> AboutScreen(
                                            onBack = { aboutOpen = false },
                                            updateInfo = vm.updateInfo, updateChecking = vm.updateChecking, updateUpToDate = vm.updateUpToDateMessage,
                                            onCheckForUpdate = { if (vm.updateInfo != null) vm.updateDialogOpen = true else vm.checkForUpdate(context, manual = true) },
                                            onOpenChangelog = { vm.updateDialogOpen = true },
                                        )
                                        is TopScreen.Review -> ReviewScreen(screen.review, screen.itemTitle, onBack = { reviewOpen = null })
                                        // Leaving Stacks Home always
                                        // section (it's the root
                                        // detail entries here rather
                                        // the process.
                                        TopScreen.StacksHome -> StacksHomeScreen(vm, onBack = { stacksHomeOpen = false; vm.clearStackDetailCache() }, onOpenBrowse = { kind -> openStacksBrowse(kind) }, onOpenStack = { id, title -> stackDetailOpen = id to title }, onOpenSaved = { stacksSavedOpen = true })
                                        TopScreen.StacksSaved -> StacksSavedScreen(vm, onBack = { stacksSavedOpen = false }, onOpenStack = { id, title -> stackDetailOpen = id to title })
                                        is TopScreen.StacksBrowse -> StacksScreen(vm, initialKind = screen.initialKind, onBack = { stacksBrowseKind = null }, onOpenStack = { id, title -> stackDetailOpen = id to title })
                                        // Backing out of a
                                        // section when neither Stacks
                                        // (i.e. this stack was
                                        // otherwise the user is
                                        // the flow, and the
                                        is TopScreen.StackDetail -> StackDetailScreen(vm, screen.stackId, screen.title, loadingId = vm.stackEntryLoadingId, myListStatus = vm.items.mapNotNull { li -> li.id.toIntOrNull()?.let { (it to li.type) to li.status } }.toMap(), initialScroll = vm.getStackDetailScroll(screen.stackId), onLeaveScroll = { index, offset -> vm.saveStackDetailScroll(screen.stackId, index, offset) }, onBack = { stackDetailOpen = null; if (!stacksHomeOpen && stacksBrowseKind == null && mediaStacksOpen == null) vm.clearStackDetailCache() }, onOpenEntry = { entry -> vm.openStackEntry(context, entry) { fetched -> openDetailFromStack(fetched) } }, onEditEntry = { entry -> vm.openStackEntry(context, entry) { fetched -> editor = fetched } }, selectedItem = editor, onOpenCharacter = { malId -> openCharacter(malId, castOnTop = true) }, onOpenPerson = { malId -> openPerson(malId, castOnTop = true) }, onOpenCompany = { malId -> openCompany(malId, castOnTop = true) })
                                        is TopScreen.ReviewList -> ReviewListScreen(
                                            item = screen.item,
                                            onBack = { reviewListOpen = null },
                                            onLoadPage = { query, page, onResult, onError -> vm.loadReviewPage(context, screen.item, query, page, onResult, onError) },
                                            onOpenReview = { rev -> reviewOpen = rev to screen.item.title },
                                            onWriteReview = { writeReviewOpen = screen.item },
                                            canWriteReview = vm.trackedStatus(screen.item).let { it != null && it != WatchStatus.Plan },
                                            canFilterFriends = vm.hasMalWebSession(context),
                                            initialState = vm.getReviewListState(screen.item),
                                            onSaveState = { state -> vm.saveReviewListState(screen.item, state) },
                                            initialScroll = vm.getReviewListScroll(screen.item.id, screen.item.type),
                                            onLeaveScroll = { offset -> vm.saveReviewListScroll(screen.item.id, screen.item.type, offset) },
                                        )
                                        is TopScreen.RelationGraph -> RelationPipelineScreen(
                                            vm = vm,
                                            item = screen.item,
                                            onBack = { relationGraphOpen = null },
                                            // Open the tapped title on top of the pipeline: the pipeline stays open underneath, so back from the
                                            // title returns to the pipeline, and back from the pipeline returns to the page it was opened from
                                            // (same mechanism as a title opened from a stack, see openDetailFromStack / backDetail).
                                            onOpenNode = { entry -> vm.openRelated(context, entry) { fetched -> openDetailFromStack(fetched) } },
                                        )
                                        is TopScreen.WriteReview -> WriteReviewScreen(
                                            item = screen.item,
                                            onBack = { writeReviewOpen = null },
                                            // The cached list predates the new review; drop it so the list refetches.
                                            onPosted = { vm.invalidateReviews(screen.item); writeReviewOpen = null },
                                        )
                                        is TopScreen.MediaStacks -> MediaStacksScreen(vm = vm, item = screen.item, onBack = { mediaStacksOpen = null }, onOpenStack = { id, title -> stackDetailOpen = id to title })
                                        is TopScreen.ClubDetail -> ClubDetailScreen(screen.club, onBack = { clubDetailOpen = null }, onOpenCharacter = { malId -> openCharacter(malId) }, onOpenPerson = { malId -> openPerson(malId) }, onOpenCompany = { malId -> openCompany(malId) })
                                        TopScreen.ProfileStats -> ProfileStatsScreen(vm.signedIn, vm.malProfile, vm.items, onConnect = onSignIn, onBack = { profileStatsOpen = false }, scrollOffset = vm.profileScrollOffset, onSaveScroll = vm::saveProfileScroll, statsTab = vm.profileStatsTab, onStatsTabChange = vm::selectProfileStatsTab, onScoreClick = { type, score -> scoreFilterOpen = type to score }, onYearClick = { type, year -> yearFilterOpen = type to year }, onFormatClick = { type, format -> formatFilterOpen = type to format }, onGenreClick = { type, genre -> genreFilterOpen = type to genre }, onSignOut = { profileStatsOpen = false; onSignOut() }, refreshing = vm.loading || vm.profileLoading, onRefresh = { vm.load(context); vm.malProfile?.name?.takeIf { it.isNotBlank() }?.let { vm.refreshProfileFriendsFavorites(context, it) } }, onOpenFriendsFavorites = { malFriendsFavoritesOpen = true }, onOpenFriend = ::openFriendProfile, onOpenCharacter = { malId -> openCharacter(malId, castOnTop = true) }, onOpenPerson = { malId -> openPerson(malId, castOnTop = true) }, onOpenCompany = { malId -> openCompany(malId, castOnTop = true) }, onOpenFavoriteTitle = { malId, type -> openFavoriteTitle(malId, type) }, favoriteLoadingId = vm.profileFavoriteLoadingId, friendsRowScroll = vm.profileFriendsRowScroll, onSaveFriendsRowScroll = vm::saveProfileFriendsRowScroll, getFavoritesRowScroll = vm::getProfileFavoritesRowScroll, onSaveFavoritesRowScroll = vm::saveProfileFavoritesRowScroll, cachedFriends = vm.profileFriends, cachedFavorites = vm.profileFavorites, onLoadFriendsFavorites = { username -> vm.loadProfileFriendsFavorites(context, username) }, friendsFavoritesLoading = vm.profileFriendsFavoritesLoading, cachedAboutMe = vm.profileAboutMe, onOpenListStatus = { type, label -> vm.profileDrawerOpen = false; profileStatsOpen = false; vm.destination = Destination.List; vm.selectListTypeTab(context, type); vm.setListFilter(context, label) })
                                        TopScreen.MalFriendsFavorites -> FriendsFavoritesScreen(username = vm.malProfile?.name.orEmpty(), onBack = { malFriendsFavoritesOpen = false }, onOpenCharacter = { malId -> openCharacter(malId, castOnTop = true) }, onOpenPerson = { malId -> openPerson(malId, castOnTop = true) }, onOpenCompany = { malId -> openCompany(malId, castOnTop = true) }, onOpenFavoriteTitle = { malId, type -> openFavoriteTitle(malId, type) }, onOpenFriend = ::openFriendProfile)
                                        is TopScreen.FriendProfile -> FriendProfileScreen(
                                            vm = vm,
                                            username = screen.username, avatarHint = screen.avatarUrl,
                                            onBack = ::backFriendProfile,
                                            // Tapping a friend-of-a-friend pushes a new
                                            // level onto friendProfileStack (see its doc
                                            // comment above) — back from there pops back
                                            // to the friend in between, not straight to
                                            // Profile.
                                            onOpenFriend = ::openFriendProfile,
                                            onOpenFriendsFavorites = { username -> friendFriendsFavoritesOpen = username },
                                            onOpenCharacter = { malId -> openCharacter(malId, castOnTop = true) },
                                            onOpenPerson = { malId -> openPerson(malId, castOnTop = true) },
                                            onOpenCompany = { malId -> openCompany(malId, castOnTop = true) },
                                            onOpenFavoriteTitle = { malId, type -> openFavoriteTitle(malId, type) },
                                            onOpenList = { type -> friendListStatusOpen = TopScreen.FriendListStatus(screen.username, type, null) },
                                        )
                                        is TopScreen.FriendFriendsFavorites -> FriendsFavoritesScreen(
                                            username = screen.username, onBack = { friendFriendsFavoritesOpen = null },
                                            onOpenCharacter = { malId -> openCharacter(malId, castOnTop = true) },
                                            onOpenPerson = { malId -> openPerson(malId, castOnTop = true) },
                                            onOpenCompany = { malId -> openCompany(malId, castOnTop = true) },
                                            onOpenFavoriteTitle = { malId, type -> openFavoriteTitle(malId, type) },
                                            // Chains further: tapping a friend inside a
                                            // friend's own Friends & Favorites list
                                            // pushes onto friendProfileStack the same
                                            // way, and this list stays put underneath it.
                                            onOpenFriend = ::openFriendProfile,
                                        )
                                        is TopScreen.FriendListStatus -> FriendListScreen(
                                            vm = vm,
                                            username = screen.username, type = screen.type, initialStatus = screen.status,
                                            onBack = { friendListStatusOpen = null },
                                            onOpenTitle = { malId, type -> openFavoriteTitle(malId, type) },
                                        )
                                        is TopScreen.ScoreFilter -> ScoreFilterScreen(vm = vm, type = screen.type, initialScore = screen.score, onBack = { scoreFilterOpen = null }, onOpenDetail = ::openDetail)
                                        is TopScreen.YearFilter -> YearFilterScreen(vm = vm, type = screen.type, initialYear = screen.year, onBack = { yearFilterOpen = null }, onOpenDetail = ::openDetail)
                                        is TopScreen.FormatFilter -> FormatFilterScreen(vm = vm, type = screen.type, initialFormat = screen.format, onBack = { formatFilterOpen = null }, onOpenDetail = ::openDetail)
                                        is TopScreen.GenreFilter -> GenreFilterScreen(vm = vm, type = screen.type, initialGenre = screen.genre, onBack = { genreFilterOpen = null }, onOpenDetail = ::openDetail)
                                        TopScreen.SettingsPage -> SettingsScreen(
                                            connected = vm.signedIn, themeMode = vm.themeMode, colorSource = vm.colorSource, paletteStyle = vm.paletteStyle, titleLanguage = vm.titleLanguage,
                                            nsfwEnabled = vm.nsfwEnabled, onNsfwChange = { vm.setNsfw(context, it) },
                                            amoledDark = vm.amoledDark, onAmoledDarkChange = { vm.setAmoledDark(context, it) },
                                            compactList = vm.compactList, onCompactListChange = { vm.setCompactList(context, it) },
                                            onThemeClick = { themeOpen = true }, onColorClick = { colorSourceOpen = true }, onPaletteClick = { paletteStyleOpen = true }, onTitleLanguageClick = { titleLangOpen = true },
                                            updateInfo = vm.updateInfo, onAboutClick = { aboutOpen = true },
                                            listViewMode = vm.listViewMode, onListViewModeChange = { vm.setListViewMode(context, it) },
                                            gridColumns = vm.gridColumns, onGridColumnsChange = { vm.setGridColumns(context, it) },
                                            listSort = vm.listSort, onListSortChange = { vm.setListSort(context, it) },
                                            onSignOut = onSignOut,
                                            onBack = { settingsPageOpen = false },
                                        )
                                        TopScreen.Messages -> MalMessagesScreen(onBack = { messagesOpen = false })
                                        is TopScreen.BlogReader -> BlogReaderScreen(
                                            screen.id, myName = vm.malProfile?.name.orEmpty(), onBack = { blogOpen = null },
                                            onEdit = { blogComposeOpen = it }, onDeleted = { blogOpen = null; blogReload++ },
                                        )
                                        is TopScreen.BlogCompose -> BlogComposeScreen(
                                            screen.editId, onBack = { blogComposeOpen = null },
                                            onSaved = { blogComposeOpen = null; blogOpen = null; blogReload++ },
                                        )
                                        is TopScreen.Episodes -> MalEpisodesScreen(
                                            screen.malId, screen.title, onBack = { episodesOpen = null },
                                            onOpenTopic = { id, topicTitle -> forumTopicOpen = id to topicTitle },
                                        )
                                        TopScreen.Magazines -> MagazinesScreen(
                                            selected = magazineSelected, onSelect = { magazineSelected = it }, onBack = { magazinesOpen = false; magazineSelected = null },
                                            onOpenTitle = { t -> vm.openDiscoverDetail(context, MediaItem(id = t.id.toString(), title = t.title, type = MediaType.Manga, status = WatchStatus.Plan, cover = t.cover), ::openDetail) },
                                        )
                                        TopScreen.MalAccount -> MalAccountScreen(avatarUrl = vm.malProfile?.picture, onBack = { malAccountOpen = false }, onPictureChanged = { vm.loadProfile(context) }, onListChanged = { vm.load(context) })
                                        TopScreen.AccountSheet -> AccountSheet(
                                            connected = vm.signedIn, profile = vm.malProfile,
                                            onClose = { vm.profileDrawerOpen = false; vm.profileMenuAnchor = null },
                                            onOpenProfile = { profileStatsOpen = true },
                                            onOpenSettings = { settingsPageOpen = true },
                                            onOpenHistory = { historyOpen = true },
                                            onOpenFriends = { malFriendsFavoritesOpen = true },
                                            onOpenNotifications = { notificationsOpen = true },
                                            onOpenMalAccount = { malAccountOpen = true },
                                            onOpenMessages = { messagesOpen = true },
                                            messagesUnread = messagesUnread,
                                            notificationsUnread = vm.notificationsUnread,
                                            onOpenAbout = { aboutOpen = true },
                                            onSignIn = onSignIn,
                                            updateVersion = vm.updateInfo?.version,
                                            onOpenUpdate = { vm.updateDialogOpen = true },
                                        )
                                        is TopScreen.Tab -> when (screen.destination) {
                                            Destination.Home -> HomeScreen(vm, onOpenDetail = ::openDetail, onSeeHistory = { historyOpen = true }, onDiscover = { vm.destination = Destination.Discover; vm.runDiscoverSearch(context, "", vm.discoverTypeFilter); vm.requestDiscoverFilterSheet() }, onRanking = { rankingOpen = true }, onSeasonal = { vm.destination = Destination.Seasonal }, onSchedule = ::openSchedule, onOpenTopic = { id, title -> forumTopicOpen = id to title }, onSeeNews = { vm.destination = Destination.Community; vm.selectCommunityTab(context, CommunityTab.Forums); vm.openNewsBoard(context) }, onOpenStack = { id, title -> stackDetailOpen = id to title }, onOpenStacks = ::openStacks, onSignIn = onSignIn, onSeeFeaturedArticles = { featuredArticlesOpen = true }, onOpenFeaturedArticle = { url, title -> featuredArticleOpen = url to title }, onOpenNotifications = { notificationsOpen = true }, onOpenGenre = { genre, isTheme -> vm.destination = Destination.Discover; vm.runDiscoverSearch(context, "", "Anime", if (isTheme) DiscoverFilters(themes = setOf(genre)) else DiscoverFilters(genres = setOf(genre))) })
                                            Destination.List -> ListScreen(vm, onOpenDetail = ::openDetail, onIncrement = { vm.saveLive(context, it) }, onEdit = { editor = it }, selectedItem = editor)
                                            Destination.Discover -> androidx.compose.runtime.CompositionLocalProvider(LocalOpenMagazines provides { magazinesOpen = true }) { DiscoverScreen(
                                                vm,
                                                onOpenDetail = ::openDetail,
                                                onRanking = { rankingOpen = true },
                                                onSeeRanking = { type, sort -> vm.loadRanking(context, type, sort); rankingOpen = true },
                                                onSeasonal = { vm.destination = Destination.Seasonal },
                                                onStacks = ::openStacks,
                                                onRecommendations = { recommendationsOpen = true },
                                                onSchedule = ::openSchedule,
                                                onExitResults = {
                                                    val returnItem = discoverReturnItem
                                                    if (returnItem != null) { discoverReturnItem = null; selectedItem = returnItem }
                                                    // Always reset the search
                                                    // way out — previously
                                                    // path (returnItem == null),
                                                    // genre-chip detour left the
                                                    // ViewModel; navigating to the
                                                    // that stale search instead
                                                    vm.exitDiscoverSearch()
                                                },
                                                onEdit = { editor = it },
                                                selectedItem = editor,
                                                onOpenCharacter = { malId -> openCharacter(malId) },
                                                onOpenPerson = { malId -> openPerson(malId) },
                                                onOpenCompany = { malId -> openCompany(malId) },
                                                onOpenUser = { username, avatarUrl -> openUserProfile(username, avatarUrl) },
                                            ) }
                                            Destination.Seasonal -> SeasonalScreen(vm, onOpenDetail = ::openDetail, onEdit = { editor = it }, selectedItem = editor)
                                            Destination.Community -> CommunityScreen(vm, onOpenTopic = { id, title -> forumTopicOpen = id to title }, onOpenClub = { clubDetailOpen = it }, onOpenReview = { rev, title -> reviewOpen = rev to title }, onOpenBlog = { blogOpen = it }, onWriteBlog = { blogComposeOpen = 0 }, blogReloadKey = blogReload)
                                        }
                                    }
                                }
                            }
                            vm.error?.let { msg -> ErrorDialog(msg, onDismiss = { vm.error = null }) }
                        }
                    }
                }
            }
            // Keep sheets inside theme
            editorItem?.let { EditSheet(it, onDismiss = { editor = null }, onSave = { vm.saveLive(context, it); editor = null }, onDelete = { vm.deleteLive(context, it); editor = null; if (selectedItem?.id == it.id && selectedItem?.type == it.type) { vm.clearDetailCache(); selectedItem = null; detailStack = emptyList() } }) }
            recommendFor?.let { src -> RecommendSheet(source = src, library = vm.items, onDismiss = { recommendFor = null }) }
            scoreStatsOpen?.let { item -> ScoreStatsSheet(item = item, onDismiss = { scoreStatsOpen = null }, onLoad = { onFound, onDone -> vm.loadScoreStats(item, onFound, onDone) }) }
            // Only render while no forum topic is open on top of it (forumTopicOpen == null) — see
            // forumDiscussionListOpen's own declaration comment.
            if (forumDiscussionListOpen != null && forumTopicOpen == null) {
                val item = forumDiscussionListOpen!!
                ForumDiscussionListSheet(
                    item = item,
                    onDismiss = { forumDiscussionListOpen = null },
                    onLoad = { filter, onFound, onDone -> vm.loadForumDiscussionList(item, filter, onFound, onDone) },
                    onOpenTopic = { id, title -> forumTopicOpen = id to title },
                )
            }
            if (themeOpen) ThemeDialog(vm.themeMode, onDismiss = { themeOpen = false }, onSelect = { vm.setTheme(context, it); themeOpen = false })
            if (colorSourceOpen) ColorSourceDialog(vm.colorSource, vm.customColorHex, onDismiss = { colorSourceOpen = false }, onSelect = { vm.setColorSource(context, it) }, onCustomHexChange = { vm.setCustomColor(context, it) })
            if (paletteStyleOpen) PaletteStyleDialog(vm.paletteStyle, onDismiss = { paletteStyleOpen = false }, onSelect = { vm.setPaletteStyle(context, it); paletteStyleOpen = false })
            if (titleLangOpen) TitleLanguageDialog(vm.titleLanguage, onDismiss = { titleLangOpen = false }, onSelect = { vm.setTitleLanguage(context, it); titleLangOpen = false })
        }
    }
}

// Shared pieces section