@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kiko.tracker.data.model

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import java.util.UUID
import com.kiko.tracker.data.api.AiringInfo
import com.kiko.tracker.data.api.RecommendedEntry
import com.kiko.tracker.ui.screens.resolvedTitle
import com.kiko.tracker.ui.theme.KikoColors

enum class TitleLanguage(val label: String) { Romaji("Romaji"), English("English") }

val LocalTitleLanguage = staticCompositionLocalOf { TitleLanguage.Romaji }
// Settings -> Library -> "Compact list": smaller cover (and shorter row) in the list-mode rows
// (My List, Profile filter pages, Discover results, friend lists).
val LocalCompactList = staticCompositionLocalOf { false }
// The Grid columns setting, for grid tiles that get roomier text when there are only 2 columns.
val LocalGridColumns = staticCompositionLocalOf { GridColumns.Dynamic }
// Preferred title to show

@Composable

fun MediaItem.displayTitle(): String {
    val pref = LocalTitleLanguage.current
    return if (pref == TitleLanguage.English && titleEnglish.isNotBlank()) titleEnglish else title
}
// Alternate title subtitle

@Composable

fun MediaItem.secondaryTitle(): String {
    val pref = LocalTitleLanguage.current
    val other = if (pref == TitleLanguage.English && titleEnglish.isNotBlank()) title else titleEnglish
    return other.takeIf { it.isNotBlank() && it != displayTitle() } ?: ""
}

// Immutable MediaItem annotation
@Immutable

data class MediaItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String, val type: MediaType, val status: WatchStatus,
    val progress: Int = 0, val total: Int = 0,
    // Manga only: volumes read (MAL num_volumes_read)
    val volumesRead: Int = 0,
    // User's own tracking info
    val myRating: Int = 0, val watchStartDate: String = "", val watchEndDate: String = "",
    // Comma-separated tags, synced to
    val notes: String = "",
    // Free-text personal note, synced
    val comments: String = "",
    // Rewatch tracking fields
    val isRewatching: Boolean = false, val timesRewatched: Int = 0,
    // Rewatch value (0=None..5=Very High) and list priority (0=Low..2=High)
    val rewatchValue: Int = 0, val priority: Int = 0,
    val genre: String = "", val genres: List<String> = emptyList(),
    // Theme and demographic tags
    val contentThemes: List<String> = emptyList(), val demographics: List<String> = emptyList(),
    val cover: String = "", val color: Long = 0xFFB7C3F5,
    // All cover images
    val covers: List<String> = emptyList(),
    val synopsis: String = "", val background: String = "",
    val score: Double = 0.0, val rank: Int = 0, val popularity: Int = 0, val listUsers: Int = 0,
    val creator: String = "",
    // All studios (anime) or
    // so a work still
    val allCreators: String = "",
    val startDate: String = "", val season: String = "",
    val format: String = "", val airStatus: String = "", val source: String = "", val rating: String = "",
    val volumes: Int = 0, val titleEnglish: String = "",
    // Anime only: average minutes per episode (0 = unknown)
    val durationMin: Int = 0,
    // Extra detail metadata
    val startDateFull: String = "", val endDateFull: String = "",
    val synonyms: List<String> = emptyList(),
    val openingThemes: List<String> = emptyList(), val endingThemes: List<String> = emptyList(),
    val related: List<RelatedEntry> = emptyList(),
    // Recommendations from MAL
    val recommended: List<RecommendedEntry> = emptyList(),
    // Status distribution stats
    val statusDistribution: StatusDistribution = StatusDistribution(),
    // Last touched timestamp
    val updatedAt: String = "",
    // Broadcast day of week
    val broadcastDay: String = "",
    // Broadcast time JST
    val broadcastTime: String = "",
    // MAL content rating
    val nsfw: String = "white",
    // Is title tracked?
    val inUserList: Boolean = true,
    // Facet names (matching DiscoverFilters
    // this item simply has
    // that facet (e.g. MalPeopleApi's
    // page has no source/rating/airing
    // matches() skips those specific
    // which previously made an
    // result outright even when
    val unknownFacets: Set<String> = emptySet(),
)
// Is title NSFW?

fun MediaItem.isAdultContent() = genres.any { it.equals("Hentai", ignoreCase = true) }

// "%.1f"/"%.2f".format(score) was called directly
// cards, ranking rows, search
// java.util.Formatter and resolves the
// these run once per
// hundreds (Ranking, Seasonal), so
// for a value that's
// plain round-and-divide + manual
private fun Double.decimalString(places: Int): String {
    val factor = if (places == 1) 10.0 else 100.0
    val rounded = Math.round(this * factor)
    val whole = rounded / factor.toLong()
    val frac = rounded % factor.toLong()
    return if (places == 1) "$whole.$frac" else "$whole.${frac.toString().padStart(2, '0')}"
}
fun Double.oneDecimal(): String = decimalString(1)
fun Double.twoDecimals(): String = decimalString(2)

fun List<MediaItem>.nsfwFiltered(allowAdult: Boolean) = if (allowAdult) this else filterNot { it.isAdultContent() }

// titleEnglish comes along for free whenever this entry was resolved via
// the official API's related_anime/related_manga/recommendations fields
// (see MalApi.fields), since alternative_titles{en} is requested on the
// same node — no extra per-id network round trip needed. Entries sourced
// purely from MAL's scraped detail page (MalDetailScrapeApi) leave it
// blank and just fall back to the romaji title in displayTitle() below.
data class RelatedEntry(val relation: String, val title: String, val malId: Int = 0, val malType: String = "anime", val cover: String = "", val titleEnglish: String = "")

// Related graph ("See more" on Detail's Related): one title's own entry plus its relation edges, the franchise
// walked into nodes + edges, and a stable key per title (anime and manga ids overlap, so the type is part of it).
data class RelationNode(val self: RelatedEntry, val related: List<RelatedEntry>)
// from -> to is the in-story direction (a sequel's arrow points at the sequel); [sequel] marks the main
// Sequel/Prequel line (green) as opposed to side stories, spin-offs, adaptations and the rest (blue).
data class RelationEdge(val from: String, val to: String, val relation: String, val sequel: Boolean)
data class RelationGraphData(val nodes: List<RelatedEntry>, val edges: List<RelationEdge>)
fun RelatedEntry.graphKey(): String = "$malType:$malId"

@Composable
fun RelatedEntry.displayTitle(): String {
    val pref = LocalTitleLanguage.current
    return if (pref == TitleLanguage.English && titleEnglish.isNotBlank()) titleEnglish else title
}

@Composable
fun RecommendedEntry.displayTitle(): String {
    val pref = LocalTitleLanguage.current
    return if (pref == TitleLanguage.English && titleEnglish.isNotBlank()) titleEnglish else title
}

// One entry off a
// MAL's own article page
data class FeaturedArticleEntry(val url: String, val title: String, val image: String = "", val snippet: String = "", val author: String = "", val views: String = "", val tag: String = "")

// One chip off myanimelist.net/featured/tag's category table (Interview,
// Analysis, Cosplay, ...) — `slug` is the URL segment used to browse
// /featured/tag/{slug}, `name` is the display label shown on the chip.
data class FeaturedTag(val name: String, val slug: String)

// Rendered piece of a Featured Article body (see MalDetailScrapeApi.parseFeaturedArticleBody) — plain-text
// blocks only, same "scrape into a serializable shape" approach as ForumTopic/ForumPost, so the ui.screens
// renderer (FeaturedArticleScreen) never needs Jsoup.
sealed class ArticleBlock {
    data class Heading(val text: String) : ArticleBlock()
    data class Paragraph(val text: String) : ArticleBlock()
    data class Image(val url: String) : ArticleBlock()
    data class ListBlock(val items: List<String>, val ordered: Boolean = false) : ArticleBlock()
    object Divider : ArticleBlock()
}

// `links` holds the article's own official/social links (Facebook, X,
// Discord, Steam, official site, etc.) scraped out of its info list — same
// (label, url) shape as CompanyDetail.links, so the reader can render them
// with the exact same CompanyLinkChip row instead of a bespoke look.
data class FeaturedArticleContent(
    val title: String,
    val author: String = "",
    val date: String = "",
    val views: String = "",
    val tags: List<String> = emptyList(),
    val blocks: List<ArticleBlock> = emptyList(),
    // The article body as BBCode (same pipeline as forum posts, so bold/italic/links/quotes/embeds survive).
    // `blocks` stays as the plain-text fallback for when this comes back empty.
    val body: String = "",
    val links: List<Pair<String, String>> = emptyList(),
)
// Characters/staff row entries

// Japanese VA only —
// need to carry every
data class VoiceActorEntry(val malId: Int, val name: String, val image: String, val url: String = "")

data class CharacterEntry(val malId: Int, val name: String, val image: String, val role: String, val url: String = "", val japaneseVoiceActor: VoiceActorEntry? = null)

// Reviews row entry

data class ReviewEntry(val malId: Int, val username: String, val userImage: String, val review: String, val score: Int, val tags: List<String> = emptyList(), val reactionScore: Int = 0, val isSpoiler: Boolean = false, val url: String = "",
    // Per-reaction counts in MAL's fixed order (see ReviewReactionEmojis); empty when unknown. [date] is MAL's "Jun 19, 2026".
                       val reactionCounts: List<Int> = emptyList(), val date: String = "",
    // The review text as BBCode, with MAL's formatting kept (bold / italic / underline / strike, colour, links, images,
    // lists, quotes and [spoiler] blocks) so the full review page can render it with ForumBody. [review] above is the
    // plain-text version of the same thing (spoilers blanked out) for the card and list previews. Empty when the review
    // came from a source that only has plain text, in which case the page falls back to [review].
                       val body: String = "")

// MAL's review sort menu. [param] is the value of the `sort=` query parameter.
enum class ReviewSort(val param: String, val label: String) {
    Suggested("suggested", "Suggested"),
    MostVoted("mostvoted", "Most voted"),
    Newest("newest", "Newest"),
    Oldest("oldest", "Oldest"),
}

// MAL's review filter chips. [id] is what goes into `filter_check` (include) / `filter_hide` (exclude). The first
// three are the reviewer's verdict ("Your Feelings"); the other four are the categories reactions tag a review with.
// Checked against the live site: picks inside "Your Feelings" widen the result (any of them), while a verdict plus a
// category must both match.
enum class ReviewFilter(val id: Int, val label: String, val isVerdict: Boolean) {
    Recommended(1, "Recommended", true),
    MixedFeelings(2, "Mixed Feelings", true),
    NotRecommended(3, "Not Recommended", true),
    Funny(4, "Funny", false),
    Informative(5, "Informative", false),
    WellWritten(6, "Well-written", false),
    Creative(7, "Creative", false),
}

// Everything on MAL's Reviews page that changes which reviews come back, in one value: sort, the include / exclude
// filter chips, and the three toggles. The defaults are what the app always showed before (suggested order, all
// reviews, spoiler reviews included and labelled), so ReviewQuery() is "no filtering".
data class ReviewQuery(
    val sort: ReviewSort = ReviewSort.Suggested,
    val include: Set<ReviewFilter> = emptySet(),
    val exclude: Set<ReviewFilter> = emptySet(),
    val preliminary: Boolean = true,
    val spoilers: Boolean = true,
    val friendsOnly: Boolean = false,
) {
    /** How many filters are active, i.e. the number on the Filter button. The sort order doesn't count. */
    val filterCount: Int get() = include.size + exclude.size + (if (preliminary) 0 else 1) + (if (spoilers) 0 else 1) + (if (friendsOnly) 1 else 0)
    fun stateOf(f: ReviewFilter): ReviewFilterState = when (f) { in include -> ReviewFilterState.Include; in exclude -> ReviewFilterState.Exclude; else -> ReviewFilterState.Off }
    fun withFilter(f: ReviewFilter, state: ReviewFilterState): ReviewQuery = copy(
        include = if (state == ReviewFilterState.Include) include + f else include - f,
        exclude = if (state == ReviewFilterState.Exclude) exclude + f else exclude - f,
    )
}

// MAL's chips cycle include -> exclude -> off on repeated taps.
enum class ReviewFilterState { Off, Include, Exclude;
    fun next(): ReviewFilterState = when (this) { Off -> Include; Include -> Exclude; Exclude -> Off }
}

// One page (MAL serves 20) of a Reviews query. [matched] / [total] are the "Filtered Results: matched / total" line
// on the page (-1 when the page didn't show it).
data class ReviewPage(val reviews: List<ReviewEntry>, val page: Int, val hasMore: Boolean, val matched: Int, val total: Int)

// What the full Reviews page is showing, kept per title so coming back from a single review (which rebuilds the page)
// lands on the same query, the same loaded pages and the same position.
data class ReviewListState(val query: ReviewQuery, val reviews: List<ReviewEntry>, val nextPage: Int, val hasMore: Boolean, val matched: Int, val total: Int)
// MAL's seven review reactions, in the order of data-reactions' "count" array:
// Nice, Love it, Funny, Confusing, Informative, Well-written, Creative.
val ReviewReactionEmojis = listOf("\uD83D\uDC4D", "\u2764\uFE0F", "\uD83D\uDE02", "\uD83E\uDD28", "\uD83D\uDCA1", "\uD83D\uDCDD", "\uD83C\uDFA8")

// MAL's three recommendation verdicts
val ReviewVerdictTags = setOf("Recommended", "Mixed Feelings", "Not Recommended")

fun ReviewEntry.verdict(): String? = tags.firstOrNull { it in ReviewVerdictTags }

// Review sentiment colors. Fixed green/amber/red rather than theme accents: a recommendation
// should read as "good" whatever accent the user picked. Light/dark variants keep chip text readable
// on both backgrounds; "bad" reuses the theme's own danger color.
private fun KikoColors.isDarkTheme() = background.luminance() < 0.5f
fun sentimentGood(c: KikoColors): Color = if (c.isDarkTheme()) Color(0xFF5ED38D) else Color(0xFF1B8A4C)
fun sentimentMixed(c: KikoColors): Color = if (c.isDarkTheme()) Color(0xFFFFC857) else Color(0xFFB26A00)
fun sentimentBad(c: KikoColors): Color = c.danger

fun verdictColor(verdict: String, c: KikoColors): Color = when (verdict) {
    "Recommended" -> sentimentGood(c)
    "Not Recommended" -> sentimentBad(c)
    else -> sentimentMixed(c)
}

fun verdictIcon(verdict: String): ImageVector = when (verdict) {
    "Recommended" -> Icons.Rounded.ThumbUp
    "Not Recommended" -> Icons.Rounded.ThumbDown
    else -> Icons.Rounded.ThumbsUpDown
}

// Content color for text/icons sitting on a flat, solid sentiment fill: dark on the light dark-theme
// tints, white on the deeper light-theme ones.
fun onSentiment(fill: Color): Color = if (fill.luminance() > 0.5f) Color(0xFF1A1A1A) else Color.White

// 8-10 reads green, 5-7 amber, 1-4 red.
fun reviewScoreColor(score: Int, c: KikoColors): Color = when {
    score >= 8 -> sentimentGood(c)
    score >= 5 -> sentimentMixed(c)
    else -> sentimentBad(c)
}
// Status breakdown counts

data class StatusDistribution(
    val watching: Int = 0, val completed: Int = 0, val onHold: Int = 0, val dropped: Int = 0, val planToWatch: Int = 0,
) {
    val total: Int get() = watching + completed + onHold + dropped + planToWatch
}
// Community score breakdown (how
// scraped from MAL's own
// only the aggregate mean.
// section ("See more"), not

data class ScoreStats(val counts: Map<Int, Int> = emptyMap()) {
    val total: Int get() = counts.values.sum()
}

enum class MediaType { Anime, Manga }

enum class WatchStatus(val label: String) { Watching("Watching"), Reading("Reading"), Plan("Plan to Watch"), Completed("Completed"), OnHold("On Hold"), Dropped("Dropped") }

// WatchStatus.label is fixed per
// own API has two
// separate enum values already.
// a single "plan_to_watch" status
// stays one enum value/API
// display time.
fun WatchStatus.displayLabel(type: MediaType): String =
    if (this == WatchStatus.Plan && type == MediaType.Manga) "Plan to Read" else label

// The status tab a title sits under in My List. A title that is currently being rewatched / reread shows up under
// Watching / Reading, while its stored status (e.g. Completed) stays exactly as it is.
fun MediaItem.listTabStatus(): WatchStatus =
    if (isRewatching) (if (type == MediaType.Anime) WatchStatus.Watching else WatchStatus.Reading) else status

enum class Destination(val label: String, val icon: ImageVector) { Home("Home", Icons.Rounded.Home), List("My list", Icons.Rounded.List), Discover("Discover", Icons.Rounded.Search), Seasonal("Seasonal", Icons.Rounded.DateRange), Community("Hub", Icons.Rounded.Groups) }

// Sub-tab within the combined
enum class CommunityTab(val label: String) { Forums("Forums"), Clubs("Clubs"), Reviews("Reviews"), Blogs("Blogs") }

enum class ThemeMode(val label: String) { System("System"), Light("Light"), Dark("Dark") }

enum class ColorSource(val label: String) { AppDefault("App default"), Dynamic("Dynamic"), Custom("Custom") }

enum class PaletteStyle(val label: String) { TonalSpot("Tonal Spot"), Neutral("Neutral"), Monochrome("Monochrome") }

// ViewModel section

// Browse = Discover landing page, Search = the search page (recent searches / live
// suggestions, nothing is searched yet), Results = the result list for a submitted search.
enum class DiscoverMode { Browse, Search, Results }
// Discover advanced filters

data class DiscoverFilters(
    val genres: Set<String> = emptySet(),
    val themes: Set<String> = emptySet(),
    val demographics: Set<String> = emptySet(),
    // Matches MediaItem.creator — studio
    val creator: String = "",
    val source: String = "",
    val year: String = "",
    val season: SeasonName? = null,
    val rating: String = "",
    // Sub-type format field
    val format: String = "",
    // Finished, Ongoing, Upcoming
    val airingStatus: String = "",
) {
    fun isActive() = genres.isNotEmpty() || themes.isNotEmpty() || demographics.isNotEmpty() || creator.isNotBlank() || source.isNotBlank() || year.isNotBlank() || season != null || rating.isNotBlank() || format.isNotBlank() || airingStatus.isNotBlank()
}
// Groups raw airing/publishing text

fun airingBucket(raw: String): String = when {
    raw.contains("Finished", ignoreCase = true) -> "Finished"
    raw.contains("Not yet", ignoreCase = true) -> "Upcoming"
    raw.isNotBlank() -> "Ongoing"
    else -> ""
}

fun MediaItem.matches(f: DiscoverFilters): Boolean {
    if (f.genres.isNotEmpty() && "genres" !in unknownFacets && genres.none { g -> f.genres.any { it.equals(g, ignoreCase = true) } }) return false
    if (f.themes.isNotEmpty() && "themes" !in unknownFacets && contentThemes.none { t -> f.themes.any { it.equals(t, ignoreCase = true) } }) return false
    if (f.demographics.isNotEmpty() && "demographics" !in unknownFacets && demographics.none { d -> f.demographics.any { it.equals(d, ignoreCase = true) } }) return false
    // Studio for anime, author
    // first-listed one (e.g. an
    // Always available for studio/author
    if (f.creator.isNotBlank() && allCreators.split(",").map { it.trim() }.none { it.contains(f.creator, ignoreCase = true) }) return false
    if (f.source.isNotBlank() && "source" !in unknownFacets && !source.equals(f.source, ignoreCase = true)) return false
    if (f.year.isNotBlank() && startDate != f.year) return false
    if (f.season != null && !season.equals(f.season.label, ignoreCase = true)) return false
    if (f.rating.isNotBlank() && "rating" !in unknownFacets && !rating.equals(f.rating, ignoreCase = true)) return false
    if (f.format.isNotBlank() && !format.equals(f.format, ignoreCase = true)) return false
    if (f.airingStatus.isNotBlank() && "airingStatus" !in unknownFacets && airingBucket(airStatus) != f.airingStatus) return false
    return true
}
// Full genre taxonomy
val CommonGenres = listOf("Action", "Adventure", "Avant Garde", "Award Winning", "Boys Love", "Comedy", "Drama", "Fantasy", "Girls Love", "Gourmet", "Horror", "Mystery", "Romance", "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Suspense")
val CommonExplicitGenres = listOf("Ecchi", "Erotica", "Hentai")
// Themes filter facet
val CommonThemes = listOf("Adult Cast", "Anthropomorphic", "CGDCT", "Childcare", "Combat Sports", "Crossdressing", "Delinquents", "Detective", "Educational", "Gag Humor", "Gore", "Harem", "High Stakes Game", "Historical", "Idols (Female)", "Idols (Male)", "Isekai", "Iyashikei", "Love Polygon", "Magical Sex Shift", "Mahou Shoujo", "Martial Arts", "Mecha", "Medical", "Military", "Music", "Mythology", "Organized Crime", "Otaku Culture", "Parody", "Performing Arts", "Pets", "Psychological", "Racing", "Reincarnation", "Reverse Harem", "Romantic Subtext", "Samurai", "School", "Showbiz", "Space", "Strategy Game", "Super Power", "Survival", "Team Sports", "Time Travel", "Vampire", "Video Game", "Villainess", "Visual Arts", "Workplace")
// Demographics filter facet
val CommonDemographics = listOf("Josei", "Kids", "Seinen", "Shoujo", "Shounen")
val CommonSources = listOf("Original", "Manga", "Light Novel", "Novel", "Visual Novel", "Game", "Web Manga", "Web Novel", "4-Koma Manga", "Other")
val CommonRatings = listOf("G - All Ages", "PG - Children", "PG-13", "R - 17+ (violence & profanity)", "R+ - Mild Nudity", "Rx - Hentai")
// Format filter options
val CommonAnimeFormats = listOf("TV", "OVA", "Movie", "Special", "ONA", "Music")
val CommonMangaFormats = listOf("Manga", "Novel", "Light Novel", "One Shot", "Doujinshi", "Manhwa", "Manhua", "OEL")
// App format label ->
// have MAL filter by
// Returns null for a
// client-side matches() filtering only).
fun jikanTypeParam(format: String): String? = when (format) {
    "TV" -> "tv"; "OVA" -> "ova"; "Movie" -> "movie"; "Special" -> "special"; "ONA" -> "ona"; "Music" -> "music"
    "Manga" -> "manga"; "Novel" -> "novel"; "Light Novel" -> "lightnovel"; "One Shot" -> "oneshot"
    "Doujinshi" -> "doujinshi"; "Manhwa" -> "manhwa"; "Manhua" -> "manhua"; "OEL" -> "oel"
    else -> null
}
// App airing-status bucket ->
// vocab for the "ongoing"
fun jikanStatusParam(bucket: String, kind: String): String? = when (bucket) {
    "Ongoing" -> if (kind == "anime") "airing" else "publishing"
    "Finished" -> "complete"
    "Upcoming" -> "upcoming"
    else -> null
}
// App format label ->
// search filter (read straight
// string codes, which don't
// manga each have their
// matches() filtering only, same
fun malAnimeTypeCode(format: String): String? = when (format) {
    "TV" -> "1"; "OVA" -> "2"; "Movie" -> "3"; "Special" -> "4"; "ONA" -> "5"; "Music" -> "6"
    else -> null
}
fun malMangaTypeCode(format: String): String? = when (format) {
    "Manga" -> "1"; "Light Novel" -> "2"; "One Shot" -> "3"; "Doujinshi" -> "4"
    "Manhwa" -> "5"; "Manhua" -> "6"; "Novel" -> "8"
    else -> null
}
// Dispatches to whichever of
// filter sheet) is deliberately
// kind (e.g. "TV" while
// second case since DiscoverFilters.format
// CommonMangaFormats to begin with.
fun malTypeCode(kind: String, format: String): String? = if (kind == "anime") malAnimeTypeCode(format) else malMangaTypeCode(format)
// App airing-status bucket ->
// own <select name="status">, separate
fun malStatusCode(bucket: String, kind: String): String? = when (bucket) {
    "Finished" -> "2"
    "Ongoing" -> "1"
    "Upcoming" -> "3"
    else -> null
}
// Format switches media type

fun resolvedDiscoverType(format: String, fallback: String): String = when {
    format in CommonAnimeFormats -> "Anime"
    format in CommonMangaFormats -> "Manga"
    else -> fallback
}
// Sort order options

enum class DiscoverSort(val label: String) { Relevance("Relevance"), Members("Members"), Score("Score"), Newest("Newest"), Title("Title") }
// Collapse punctuation/symbols (e.g. the
// isn't defeated by stylized

// Compiled once at class-load
// per synonym, per item,
// compilation work as the
private val nonAlnumRegex = Regex("[^a-z0-9]+")
fun normalizeForTitleMatch(s: String) = s.lowercase().replace(nonAlnumRegex, " ").trim()
// Match quality against a
// wordBoundaryRegex is query-specific but
// sort, so callers build

fun matchTier(candidate: String, q: String, wordBoundaryRegex: Regex): Int? {
    val c = normalizeForTitleMatch(candidate)
    if (c.isBlank()) return null
    return when {
        c == q -> 0
        c.startsWith(q) -> 1
        wordBoundaryRegex.containsMatchIn(c) -> 2
        c.contains(q) -> 3
        else -> null
    }
}
// Title match ranking score.
// matches (e.g. MAL lists
// that shouldn't out-rank the

fun MediaItem.titleMatchRank(q: String, wordBoundaryRegex: Regex): Int {
    if (q.isBlank()) return Int.MAX_VALUE
    val primaryRank = listOf(title, titleEnglish).mapNotNull { matchTier(it, q, wordBoundaryRegex) }.minOrNull()
    if (primaryRank != null) return primaryRank
    val synonymRank = synonyms.mapNotNull { matchTier(it, q, wordBoundaryRegex) }.minOrNull()
    return synonymRank?.plus(4) ?: 8
}
// Default blank query

fun List<MediaItem>.sortedForDiscover(sort: DiscoverSort, titleLanguage: TitleLanguage, query: String = ""): List<MediaItem> {
    // Relevance leaves items in
    // MAL's own result order
    // browsing, or its search
    // app recomputes. sortedBy is
    // original relative order instead
    if (sort == DiscoverSort.Relevance) {
        if (query.isBlank()) return this
        val q = normalizeForTitleMatch(query)
        val wordBoundaryRegex = Regex("\\b" + Regex.escape(q) + "\\b")
        return map { it to it.titleMatchRank(q, wordBoundaryRegex) }
            .sortedBy { it.second }
            .map { it.first }
    }
    val bySort: Comparator<MediaItem> = when (sort) {
        DiscoverSort.Relevance -> error("handled above")
        DiscoverSort.Members -> compareByDescending { it.listUsers }
        DiscoverSort.Score -> compareByDescending { it.score }
        DiscoverSort.Newest -> compareByDescending { it.startDateFull.ifBlank { it.startDate } }
        DiscoverSort.Title -> compareBy { it.resolvedTitle(titleLanguage).lowercase() }
    }
    if (query.isBlank()) return sortedWith(bySort)
    // Precompute each item's match
    // a comparison sort invokes
    // string-normalizing/regex work on every
    val q = normalizeForTitleMatch(query)
    val wordBoundaryRegex = Regex("\\b" + Regex.escape(q) + "\\b")
    return map { it to it.titleMatchRank(q, wordBoundaryRegex) }
        .sortedWith(compareBy<Pair<MediaItem, Int>> { it.second }.thenComparator { a, b -> bySort.compare(a.first, b.first) })
        .map { it.first }
}

enum class ForumMode { Boards, Topics }
// Ranking chart filters

enum class RankingSort(val label: String) {
    Score("Score"), Popularity("Popularity"), Favorite("Favorites"), Upcoming("Upcoming");
    fun apiValue(): String = when (this) { Score -> "all"; Popularity -> "bypopularity"; Favorite -> "favorite"; Upcoming -> "upcoming" }
}
// Four broadcast seasons

enum class SeasonName(val api: String, val label: String, val icon: ImageVector) {
    Winter("winter", "Winter", Icons.Rounded.AcUnit),
    Spring("spring", "Spring", Icons.Rounded.LocalFlorist),
    Summer("summer", "Summer", Icons.Rounded.BeachAccess),
    Fall("fall", "Fall", Icons.Rounded.Park),
}

fun SeasonName.prev() = SeasonName.entries[(ordinal + 3) % 4]

fun SeasonName.next() = SeasonName.entries[(ordinal + 1) % 4]
// Step season forward/back

fun stepSeason(year: Int, season: SeasonName, forward: Boolean): Pair<Int, SeasonName> = when {
    forward && season == SeasonName.Fall -> year + 1 to SeasonName.Winter
    forward -> year to season.next()
    !forward && season == SeasonName.Winter -> year - 1 to SeasonName.Fall
    else -> year to season.prev()
}

fun currentSeasonName(): SeasonName = when ((java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1)) {
    in 1..3 -> SeasonName.Winter; in 4..6 -> SeasonName.Spring; in 7..9 -> SeasonName.Summer; else -> SeasonName.Fall
}
// Seasonal chart sort

enum class SeasonalSort(val api: String, val label: String) {
    Members("anime_num_list_users", "Members"),
    Score("anime_score", "Score"),
}
// My list sort order

// NextAirSoonest / NextAirLatest order currently airing anime by when their next episode airs; titles with no next air time
// (finished, not airing, manga) always go last in both directions.
enum class ListSort(val label: String) {
    Title("Title"), Score("Score"), LastUpdated("Last Updated"), StartDate("Start Date"),
    NextAirSoonest("Next Air · Soonest"), NextAirLatest("Next Air · Latest"),
}
// My list display mode

enum class ListViewMode { List, Grid }

// Column count for the grid layout (Settings > Grid columns). Dynamic fits as many columns as the
// screen allows (3 on most phones); Two / Three are fixed.
enum class GridColumns(val label: String) { Dynamic("Dynamic"), Two("2"), Three("3") }

fun nowIso(): String = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'+00:00'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date())
// Convert broadcast to local

fun MediaItem.localBroadcast(): Pair<java.time.DayOfWeek, java.time.LocalTime>? {
    val dow = runCatching { java.time.DayOfWeek.valueOf(broadcastDay.uppercase(java.util.Locale.US)) }.getOrNull() ?: return null
    val time = runCatching { java.time.LocalTime.parse(broadcastTime) }.getOrDefault(java.time.LocalTime.MIDNIGHT)
    val jst = java.time.ZoneId.of("Asia/Tokyo")
    val anchor = java.time.LocalDate.now(jst).with(java.time.temporal.TemporalAdjusters.nextOrSame(dow)).atTime(time).atZone(jst)
    val local = anchor.withZoneSameInstant(java.time.ZoneId.systemDefault())
    return local.dayOfWeek to local.toLocalTime()
}
// Which episode number the
// computed from the series'
// JST since that's the
// regardless of the viewer's
// localBroadcast()'s local-time conversion (that's
// aren't guaranteed to release
// week around a skipped
private fun MediaItem.nextEpisodeNumber(): Int? {
    val dow = runCatching { java.time.DayOfWeek.valueOf(broadcastDay.uppercase(java.util.Locale.US)) }.getOrNull() ?: return null
    val time = runCatching { java.time.LocalTime.parse(broadcastTime) }.getOrDefault(java.time.LocalTime.MIDNIGHT)
    val startDate = runCatching { java.time.LocalDate.parse(startDateFull) }.getOrNull() ?: return null
    val jst = java.time.ZoneId.of("Asia/Tokyo")
    val firstAir = startDate.with(java.time.temporal.TemporalAdjusters.nextOrSame(dow)).atTime(time).atZone(jst)
    val nowJst = java.time.ZonedDateTime.now(jst)
    var nextAir = nowJst.toLocalDate().with(java.time.temporal.TemporalAdjusters.nextOrSame(dow)).atTime(time).atZone(jst)
    if (nextAir.isBefore(nowJst)) nextAir = nextAir.plusWeeks(1)
    if (nextAir.isBefore(firstAir)) return 1
    val weeksBetween = java.time.Duration.between(firstAir, nextAir).toDays() / 7
    val epNum = weeksBetween.toInt() + 1
    return if (total > 0) minOf(epNum, total) else epNum
}
// Next episode air label

// confirmed, when supplied, is
// correct across delays/hiatuses, unlike
// Callers pass it in
// AniList has nothing for
// AND the air time.
// tomorrow/in Xd" wording still
// show could show AniList's
// matched it (e.g. "Ep.
// confirmed.airingAt for the timing
// consistent with each other.
fun MediaItem.nextEpisodeLabel(confirmed: AiringInfo? = null): String? {
    if (!airStatus.equals("Currently Airing", ignoreCase = true)) return null
    val next = confirmedAirDateTime(confirmed) ?: guessedAirDateTime() ?: return null
    val now = java.time.LocalDateTime.now()
    val hoursAway = java.time.Duration.between(now, next).toHours().coerceAtLeast(0)
    val epNum = confirmed?.episode ?: nextEpisodeNumber()
    return when {
        hoursAway < 24 -> if (epNum != null) "Ep. $epNum airs today" else "Airs today"
        hoursAway < 48 -> if (epNum != null) "Ep. $epNum airs tomorrow" else "Airs tomorrow"
        else -> if (epNum != null) "Ep. $epNum in ${hoursAway / 24}d" else "Next ep in ${hoursAway / 24}d"
    }
}
// Locale time format

private val timeFmt24 by lazy { java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.getDefault()) }
private val timeFmt12 by lazy { java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.getDefault()) }
fun localizedTimeLabel(time: java.time.LocalTime, is24Hour: Boolean): String =
    time.format(if (is24Hour) timeFmt24 else timeFmt12)
// Read device time format

@Composable fun systemIs24Hour(): Boolean {
    val context = LocalContext.current
    // Every air-timer call site reads this first, so it doubles as the one place the countdown pref gets loaded.
    AirTimerPrefs.ensureLoaded(context)
    return android.text.format.DateFormat.is24HourFormat(context)
}

// Settings > "Air timer style". Compose state so every visible timer flips as soon as the switch does.
object AirTimerPrefs {
    private const val KEY = "air_timer_countdown"
    var countdown by mutableStateOf(false); private set
    private var loaded = false
    fun ensureLoaded(context: android.content.Context) {
        if (loaded) return
        loaded = true
        countdown = com.kiko.tracker.util.settingsPrefs(context).getBoolean(KEY, false)
    }
    fun set(context: android.content.Context, value: Boolean) {
        loaded = true
        countdown = value
        com.kiko.tracker.util.settingsPrefs(context).edit().putBoolean(KEY, value).apply()
    }
}

// Settings > "Progress bar color": true = each bar takes its status color (green Watching, blue Completed, ...),
// false = every bar uses the theme's accent color. Compose state so visible bars flip as soon as the switch does.
object ProgressBarPrefs {
    private const val KEY = "progress_bar_color_coded"
    var colorCoded by mutableStateOf(true); private set
    private var loaded = false
    fun ensureLoaded(context: android.content.Context) {
        if (loaded) return
        loaded = true
        colorCoded = com.kiko.tracker.util.settingsPrefs(context).getBoolean(KEY, true)
    }
    fun set(context: android.content.Context, value: Boolean) {
        loaded = true
        colorCoded = value
        com.kiko.tracker.util.settingsPrefs(context).edit().putBoolean(KEY, value).apply()
    }
}

// Settings > "Status filter": how My List switches between statuses — swipeable tabs, or an M3 FAB menu.
enum class ListStatusStyle { Tabs, Fab }

object ListStatusStylePrefs {
    private const val KEY = "list_status_style"
    var style by mutableStateOf(ListStatusStyle.Tabs); private set
    private var loaded = false
    fun ensureLoaded(context: android.content.Context) {
        if (loaded) return
        loaded = true
        style = runCatching { ListStatusStyle.valueOf(com.kiko.tracker.util.settingsPrefs(context).getString(KEY, ListStatusStyle.Tabs.name)!!) }.getOrDefault(ListStatusStyle.Tabs)
    }
    fun set(context: android.content.Context, value: ListStatusStyle) {
        loaded = true
        style = value
        com.kiko.tracker.util.settingsPrefs(context).edit().putString(KEY, value.name).apply()
    }
}

// Settings > "Default tab": which tab the app opens on. Read once at launch (see LibraryViewModel.applyStartTab).
object StartTabPrefs {
    private const val KEY = "start_tab"
    var tab by mutableStateOf(Destination.Home); private set
    private var loaded = false
    fun ensureLoaded(context: android.content.Context) {
        if (loaded) return
        loaded = true
        tab = runCatching { Destination.valueOf(com.kiko.tracker.util.settingsPrefs(context).getString(KEY, Destination.Home.name)!!) }.getOrDefault(Destination.Home)
    }
    fun set(context: android.content.Context, value: Destination) {
        loaded = true
        tab = value
        com.kiko.tracker.util.settingsPrefs(context).edit().putString(KEY, value.name).apply()
    }
}

// "in 2d 3h" / "in 2h 15m" / "in 45m" until [next].
private fun countdownText(next: java.time.LocalDateTime): String? {
    val mins = java.time.Duration.between(java.time.LocalDateTime.now(), next).toMinutes()
    if (mins < 0) return null
    val d = mins / (24 * 60); val h = (mins / 60) % 24; val m = mins % 60
    return when {
        d > 0 -> "in ${d}d" + if (h > 0) " ${h}h" else ""
        h > 0 -> "in ${h}h" + if (m > 0) " ${m}m" else ""
        mins > 0 -> "in ${m}m"
        else -> "in <1m"
    }
}
// AniList's confirmed airingAt (UTC
// the authoritative counterpart to
private fun MediaItem.confirmedAirDateTime(confirmed: AiringInfo?): java.time.LocalDateTime? {
    val airingAt = confirmed?.airingAt ?: return null
    return java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochSecond(airingAt), java.time.ZoneId.systemDefault())
}
// Date-math fallback used when
// (or the lookup hasn't
// a week around a
private fun MediaItem.guessedAirDateTime(): java.time.LocalDateTime? {
    val (day, time) = localBroadcast() ?: return null
    val now = java.time.LocalDateTime.now()
    var next = now.toLocalDate().with(java.time.temporal.TemporalAdjusters.nextOrSame(day)).atTime(time)
    if (next.isBefore(now)) next = next.plusDays(7)
    return next
}
// Next airing full timestamp
// reasoning as nextEpisodeLabel() above,
// displayed time-of-day both line
fun MediaItem.nextAirDateTime(confirmed: AiringInfo? = null): java.time.LocalDateTime? {
    if (!airStatus.equals("Currently Airing", ignoreCase = true)) return null
    return confirmedAirDateTime(confirmed) ?: guessedAirDateTime()
}

// "Ep. 14 airs on Sat, 9:30 PM" (or "Ep. 14 airs at 9:30 PM" when it's today) for the My List row. Null unless the title is
// currently airing and still has an episode to come. Lives here (not in the UI
// layer) because it needs the private nextEpisodeNumber() fallback.
fun MediaItem.airTimerLabel(confirmed: AiringInfo? = null, is24Hour: Boolean = false): String? {
    val next = nextAirDateTime(confirmed) ?: return null
    val epNum = confirmed?.episode ?: nextEpisodeNumber()
    if (epNum != null && total > 0 && epNum > total) return null
    if (AirTimerPrefs.countdown) {
        countdownText(next)?.let { return if (epNum != null) "Ep. $epNum airs $it" else "Airs $it" }
    }
    val time = localizedTimeLabel(next.toLocalTime(), is24Hour)
    // Airing today -> just the time ("Ep. 14 airs at 9:30 PM"); the weekday only appears for another day.
    if (next.toLocalDate() == java.time.LocalDate.now()) return if (epNum != null) "Ep. $epNum airs at $time" else "Airs at $time"
    val day = next.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
    return if (epNum != null) "Ep. $epNum airs on $day, $time" else "Airs on $day, $time"
}

// How many aired episodes the user hasn't watched yet, for a title they're currently watching. Null when they're
// caught up, not watching it, or it isn't airing. The latest aired episode is the one before the next-to-air one.
fun MediaItem.episodesBehind(confirmed: AiringInfo? = null): Int? {
    if (status != WatchStatus.Watching) return null
    if (!airStatus.equals("Currently Airing", ignoreCase = true)) return null
    // Only while the airing timer row would exist (same conditions as airTimerLabel): a next air time and an episode still to come.
    if (nextAirDateTime(confirmed) == null) return null
    val nextEp = confirmed?.episode ?: nextEpisodeNumber() ?: return null
    if (total > 0 && nextEp > total) return null
    val latestAired = if (total > 0) minOf(nextEp - 1, total) else nextEp - 1
    val behind = latestAired - progress
    return if (behind > 0) behind else null
}

// "3 episodes behind" — replaces the air timer on the My List row while the user is behind.
fun MediaItem.behindLabel(confirmed: AiringInfo? = null): String? =
    episodesBehind(confirmed)?.let { if (it == 1) "1 episode behind" else "$it episodes behind" }

// Compact twin for grid tiles: "3 behind".
fun MediaItem.behindCompactLabel(confirmed: AiringInfo? = null): String? =
    episodesBehind(confirmed)?.let { "$it behind" }

// Short countdown for tight spots (grid tiles): "2d 3h" / "2h 15m" / "45m" / "<1m". Null once [next] has passed.
private fun countdownCompactText(next: java.time.LocalDateTime): String? {
    val mins = java.time.Duration.between(java.time.LocalDateTime.now(), next).toMinutes()
    if (mins < 0) return null
    val d = mins / (24 * 60); val h = (mins / 60) % 24; val m = mins % 60
    return when {
        d > 0 -> "${d}d" + if (h > 0) " ${h}h" else ""
        h > 0 -> "${h}h" + if (m > 0) " ${m}m" else ""
        mins > 0 -> "${m}m"
        else -> "<1m"
    }
}

// Compact twin of airTimerLabel() for the My List grid tile, which only has ~100dp of width: no "airs"
// wording, "E14" instead of "Ep. 14". Countdown style: "E14 · 2d 3h". Air-time style: "E14 · Sat 9:30 PM",
// or "E14 · 9:30 PM" when it airs today. [showEpisode] = false drops the "E14 · " prefix when the line also
// has to fit the user's score. Null unless the title is currently airing with an episode still to come.
fun MediaItem.airTimerCompactLabel(confirmed: AiringInfo? = null, is24Hour: Boolean = false, showEpisode: Boolean = true): String? {
    val next = nextAirDateTime(confirmed) ?: return null
    val epNum = confirmed?.episode ?: nextEpisodeNumber()
    if (epNum != null && total > 0 && epNum > total) return null
    val prefix = if (showEpisode && epNum != null) "E$epNum · " else ""
    if (AirTimerPrefs.countdown) {
        countdownCompactText(next)?.let { return prefix + it }
    }
    val time = localizedTimeLabel(next.toLocalTime(), is24Hour)
    if (next.toLocalDate() == java.time.LocalDate.now()) return prefix + time
    val day = next.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())
    return "$prefix$day $time"
}

// "Not Yet Aired" / "Not Yet Published" for titles that haven't started yet, else null.
// Uses airingBucket() so it matches however the source spells the status
// ("Not yet aired", "Not Yet Aired", "not_yet_published" after prettify...).
fun MediaItem.upcomingLabel(): String? =
    if (airingBucket(airStatus) == "Upcoming") (if (type == MediaType.Anime) "Not Yet Aired" else "Not Yet Published") else null

// One entry in a title's "Trailers" row on the detail page — a YouTube video id plus MAL's own
// label for it ("PV March 2011 version", "Main Trailer", ...). Scraped from the title's /video
// subpage (div.video-block.promotional-video); the thumbnail URL is derived from the id.
data class TrailerEntry(val videoId: String, val title: String)