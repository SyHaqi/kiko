package com.kiko.tracker.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode

private const val MAL = "https://myanimelist.net"

// One club in a
data class MalClub(
    val id: Int = 0,
    val name: String = "",
    val url: String = "",
    val image: String = "",
    val members: Int = 0,
    val category: String = "",
    val access: String = "",
    val created: String = "",
    val description: String = "",
    val staff: List<ClubStaff> = emptyList(),
    // Club list rows: "President: x" and the "Last Comment" column ("1 hour ago by x").
    val president: String = "",
    val lastComment: String = "",
    // Club page: the "Pictures: N" stat, the line under "Club Type", and the Anime / Manga / Character Relations.
    val pictureCount: Int = 0,
    val typeNote: String = "",
    val relations: ClubRelations = ClubRelations(),
)
data class ClubRelation(val id: Int, val name: String)
data class ClubRelations(
    val anime: List<ClubRelation> = emptyList(),
    val manga: List<ClubRelation> = emptyList(),
    val characters: List<ClubRelation> = emptyList(),
) { val isEmpty: Boolean get() = anime.isEmpty() && manga.isEmpty() && characters.isEmpty() }
data class ClubPicture(val id: Int, val thumb: String, val caption: String = "", val comments: Int = 0)
data class ClubPictureDetail(val image: String, val caption: String, val comments: List<ClubPost>)

// The sort links in the header of MAL's club list (clubs.php?sort=N). Last comment is the site's default, so it
// sends nothing.
enum class ClubSort(val param: Int?, val label: String) {
    LastComment(null, "Last comment"), LastPost(3, "Last post"), Members(5, "Most members"), Name(1, "Name"),
}
// MAL's category dropdown (catid). It only narrows a search: the plain club list ignores it.
enum class ClubCategory(val id: Int, val label: String) {
    All(0, "All"), ActorsArtists(3, "Actors & Artists"), Anime(1, "Anime"), Characters(4, "Characters"),
    Cities(8, "Cities & Neighborhoods"), Companies(5, "Companies"), Conventions(2, "Conventions"), Games(6, "Games"),
    Japan(7, "Japan"), Manga(10, "Manga"), Music(9, "Music"), Other(12, "Other"), Schools(11, "Schools"),
}
data class ClubStaff(val username: String, val url: String = "", val role: String = "")
data class ClubMember(val username: String, val url: String = "", val image: String = "")
// One post in a
data class ClubPost(val username: String, val avatar: String = "", val body: String = "", val postedLabel: String = "")
data class ClubsPage(val items: List<MalClub>, val hasMore: Boolean)
data class ClubMembersPage(val items: List<ClubMember>, val hasMore: Boolean)
data class ClubPostsPage(val items: List<ClubPost>, val hasMore: Boolean)

// Scrapes MAL's Clubs pages
// feed) and is being
// StacksApi: parse real MAL
// club home page, search
class ClubsApi {
    private val client = NetworkClient.shared

    private fun fetchDoc(url: String): Document = client.fetchMalDocument(url)

    // First usable image URL
    // MAL lazy-loads almost everything
    private fun imageUrl(el: Element): String {
        el.select("img").forEach { img ->
            for (attr in listOf("data-src", "src")) {
                val raw = img.attr(attr)
                if (raw.isBlank() || raw.startsWith("data:")) continue
                return fullResMalImage(img.absUrl(attr).ifBlank { raw })
            }
        }
        return ""
    }

    // Elements between a "normal_header"
    // MAL groups sidebar content
    private fun sectionAfterHeading(doc: Document, headingText: String): List<Element> {
        val heading = doc.select("div.normal_header").firstOrNull { it.text().trim() == headingText } ?: return emptyList()
        val out = mutableListOf<Element>()
        var el = heading.nextElementSibling()
        while (el != null && !(el.tagName() == "div" && el.hasClass("normal_header"))) {
            out.add(el)
            el = el.nextElementSibling()
        }
        return out
    }

    // One "<Kind> Relations" block of the club sidebar: a div.borderClass per title/character with a relative link
    // like "anime/1" or "character/19119".
    private fun relationsAfter(doc: Document, heading: String, kind: String): List<ClubRelation> =
        sectionAfterHeading(doc, heading).filter { it.hasClass("borderClass") }.mapNotNull { row ->
            val a = row.selectFirst("a[href]") ?: return@mapNotNull null
            val id = Regex("$kind/(\\d+)").find(a.attr("href"))?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
            ClubRelation(id, a.text().trim())
        }

    // Browse/search clubs — verified
    // results page. Pagination is
    // Browse (blank query) and
    // browse is the bare
    // listing), search adds cat/catid/action/q.
    // The plain list takes only sort + page; a query (MAL wants 3+ characters) goes through action=find, which
    // also takes the category. Both accept sort=.
    suspend fun search(query: String = "", page: Int = 1, sort: ClubSort = ClubSort.LastComment, category: ClubCategory = ClubCategory.All): ClubsPage = withContext(Dispatchers.IO) {
        val sortQuery = sort.param?.let { "&sort=$it" }.orEmpty()
        val url = if (query.isBlank()) {
            "$MAL/clubs.php?p=$page$sortQuery"
        } else {
            "$MAL/clubs.php?cat=club&catid=${category.id}&action=find&p=$page$sortQuery&q=" + java.net.URLEncoder.encode(query.trim(), "UTF-8")
        }
        val doc = fetchDoc(url)
        val items = parseClubList(doc)
        val hasMore = doc.select(".pagination a").any { it.text().contains("More", ignoreCase = true) }
        ClubsPage(items, hasMore)
    }

    // Each result is a
    // cell, then a name/description/president
    private fun parseClubList(doc: Document): List<MalClub> {
        return doc.select("table.club-list tr.table-data").mapNotNull { row ->
            val nameLink = row.selectFirst(".informantion a.fw-b") ?: return@mapNotNull null
            val id = Regex("cid=(\\d+)").find(nameLink.attr("href"))?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
            val name = nameLink.text().trim()
            val description = row.selectFirst(".informantion div.word-break")?.text()?.trim().orEmpty()
            val centered = row.select("td.ac")
            val members = centered.getOrNull(0)?.text()?.trim()?.replace(",", "")?.toIntOrNull() ?: 0
            val president = row.selectFirst(".informantion a[href*=/profile/]")?.text()?.trim().orEmpty()
            val lastComment = centered.getOrNull(1)?.text()?.trim().orEmpty()
            MalClub(id = id, name = name, url = nameLink.absUrl("href"), image = imageUrl(row), members = members, description = description, president = president, lastComment = lastComment)
        }
    }

    // Club home page —
    suspend fun fetchClub(id: Int): MalClub = withContext(Dispatchers.IO) {
        val url = "$MAL/clubs.php?cid=$id"
        val doc = fetchDoc(url)
        val name = doc.selectFirst("h1.h1")?.text()?.trim().orEmpty()
        // The club's own picture
        val image = doc.selectFirst("td[width=300] img")?.let { imageUrl(it.parent() ?: it) }.orEmpty()
        val statsText = normalizeWhitespace(doc)
        val members = Regex("Members:\\s*([\\d,]+)").find(statsText)?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull() ?: 0
        // Category used to be
        // page (statsText). Its stop
        // don't actually exist once
        // single spaces, so the
        // stop and ran to
        // up as the giant
        // (<div class="spaceit_pad"><span class="dark_text">Category:</span> …)
        // instead keeps this bounded
        val category = doc.select("div.spaceit_pad").firstOrNull { it.text().trim().startsWith("Category:") }
            ?.text()?.removePrefix("Category:")?.trim().orEmpty()
        val created = Regex("Created:\\s*([A-Za-z]+ \\d{1,2}, \\d{4})").find(statsText)?.groupValues?.get(1).orEmpty()
        val access = Regex("This is a (public|private|secret) club", RegexOption.IGNORE_CASE).find(statsText)?.groupValues?.get(1)?.replaceFirstChar(Char::uppercase).orEmpty()
        // The description lives in
        // to the "Information" header
        // <div class="normal_header club-information-header">Information</div>
        // <div class="clearfix" style="white-space: pre-wrap">…description…</div>
        // An adjacent-sibling CSS selector
        // so nothing past it
        // can ever get pulled
        // hand, which is only
        // next to it in
        val description = doc.selectFirst("div.club-information-header + div.clearfix")
            ?.let { normalizeWhitespace(it) }.orEmpty().trim()
        val staff = sectionAfterHeading(doc, "Club Staff").filter { it.hasClass("borderClass") }.mapNotNull { row ->
            val a = row.selectFirst("a[href^=/profile/]") ?: return@mapNotNull null
            val role = Regex("\\(([^)]+)\\)").find(row.text())?.groupValues?.get(1).orEmpty()
            ClubStaff(username = a.text().trim(), url = a.absUrl("href"), role = role)
        }
        val pictureCount = Regex("Pictures:\\s*([\\d,]+)").find(statsText)?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull() ?: 0
        // "This is a public club. Anyone can join and invite others to join. …" up to the secretary footnote.
        val typeNote = Regex("This is an? (?:public|private|secret) club\\.\\s*(.*?)\\s*(?:Club Secretary|Club President|\\z)", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(statsText)?.groupValues?.get(1)?.trim().orEmpty().take(400)
        val relations = ClubRelations(
            anime = relationsAfter(doc, "Anime Relations", "anime"),
            manga = relationsAfter(doc, "Manga Relations", "manga"),
            characters = relationsAfter(doc, "Character Relations", "character"),
        )
        MalClub(
            id = id, name = name, url = url, image = image, members = members, category = category, access = access, created = created,
            description = description, staff = staff, pictureCount = pictureCount, typeNote = typeNote, relations = relations,
        )
    }

    // Club Comments — what
    // comments already embedded on
    // hit the dedicated t=comments
    // The comments page (t=comments) lists 20 a page and pages by offset (show=0, 20, 40, …) with a "Pages (N)"
    // line on top. The club home page only embeds the latest handful, so every page — the first too — comes from
    // here and the "Load more" offsets line up.
    suspend fun fetchCouch(id: Int, page: Int = 1): ClubPostsPage = withContext(Dispatchers.IO) {
        val doc = fetchDoc("$MAL/clubs.php?id=$id&action=view&t=comments&show=${(page - 1).coerceAtLeast(0) * 20}")
        val items = parseCouch(doc)
        val pages = Regex("Pages \\((\\d+)\\)").find(doc.text())?.groupValues?.get(1)?.toIntOrNull()
        ClubPostsPage(items, if (pages != null) page < pages else items.size >= 20)
    }

    // Each comment lives in
    // bgColor1/bgNone — a very
    private fun parseCouch(doc: Document): List<ClubPost> {
        return doc.select("div[id~=(?i)^comment\\d+$]").mapNotNull { block ->
            val body = block.selectFirst("td.w-break") ?: return@mapNotNull null
            val header = body.selectFirst("div") // the name + timestamp
            val username = header?.selectFirst("a[href^=/profile/]")?.text()?.trim().orEmpty()
            if (username.isBlank()) return@mapNotNull null
            val postedLabel = header?.selectFirst("small")?.text()?.trim()?.removePrefix("|")?.trim().orEmpty()
            val avatar = imageUrl(block)
            // Body text is everything
            val bodyClone = body.clone()
            bodyClone.selectFirst("div")?.remove()
            // Same HTML -> BBCode step the forums use, so italics, links, images and spoilers survive.
            val text = MalForumScrapeApi().htmlToBb(bodyClone).trim()
            ClubPost(username = username, avatar = avatar, body = text, postedLabel = postedLabel)
        }
    }

    // Full club member list.
    // row markup as the
    suspend fun fetchMembers(id: Int, page: Int = 1): ClubMembersPage = withContext(Dispatchers.IO) {
        val show = (page - 1) * 36
        val doc = fetchDoc("$MAL/clubs.php?id=$id&action=view&t=members&show=$show")
        val items = parseMembers(doc)
        // "Total Members: N" on
        val total = Regex("Total Members:\\s*([\\d,]+)").find(normalizeWhitespace(doc))?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull()
        val hasMore = if (total != null) page * 36 < total else items.size >= 30
        ClubMembersPage(items, hasMore)
    }

    // Each member sits in
    // a picSurround with their
    // climbing only as far
    // own username.
    private fun parseMembers(doc: Element): List<ClubMember> {
        val seen = LinkedHashMap<String, ClubMember>()
        doc.select("a[href~=(?i)^/profile/[^/?]+$], a[href~=(?i)^https?://myanimelist\\.net/profile/[^/?]+$]").forEach { a ->
            val username = a.text().trim()
            if (username.isBlank() || seen.containsKey(username)) return@forEach
            var container: Element = a
            repeat(2) { container = container.parent() ?: container }
            seen[username] = ClubMember(username = username, url = a.absUrl("href"), image = imageUrl(container))
        }
        return seen.values.toList()
    }
    // Every picture of a club (clubs.php?action=view&t=pictures): one page, a td per thumbnail with the caption
    // and "N comments" under it.
    suspend fun fetchPictures(id: Int): List<ClubPicture> = withContext(Dispatchers.IO) {
        val doc = fetchDoc("$MAL/clubs.php?action=view&t=pictures&id=$id")
        doc.select("div.picSurround > a[href*=pid=]").mapNotNull { link ->
            val pid = Regex("pid=(\\d+)").find(link.attr("href"))?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
            val cell = link.parent()?.parent() ?: return@mapNotNull null
            val caption = cell.selectFirst("div.w-break")?.text()?.trim().orEmpty()
            val comments = Regex("(\\d+)").find(cell.selectFirst("div.spaceit")?.text().orEmpty())?.groupValues?.get(1)?.toIntOrNull() ?: 0
            ClubPicture(id = pid, thumb = imageUrl(cell), caption = caption, comments = comments)
        }.distinctBy { it.id }
    }

    // One picture (t=pic&pid=): the full image + caption in the first table#dialog, the "Picture Comments" below.
    suspend fun fetchPicture(clubId: Int, pid: Int): ClubPictureDetail = withContext(Dispatchers.IO) {
        val doc = fetchDoc("$MAL/clubs.php?action=view&t=pic&id=$clubId&pid=$pid")
        val dialog = doc.selectFirst("table#dialog")
        val image = dialog?.let { imageUrl(it) }.orEmpty()
        val caption = dialog?.selectFirst("div.w-break")?.text()?.trim().orEmpty()
        val comments = doc.select("td.w-break").mapNotNull { td ->
            val header = td.selectFirst("div.dark_text") ?: return@mapNotNull null
            val name = header.selectFirst("a[href*=/profile/]")?.text()?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val label = header.selectFirst("small")?.text()?.trim()?.removePrefix("|")?.trim().orEmpty()
            val copy = td.clone()
            copy.selectFirst("div.dark_text")?.remove()
            ClubPost(username = name, avatar = imageUrl(td.parent() ?: td), body = MalForumScrapeApi().htmlToBb(copy).trim(), postedLabel = label)
        }
        ClubPictureDetail(image, caption, comments)
    }

    // The club's own forum (forum/?clubid=N): the same table#forumTopics MAL's other topic lists use, 50 a page
    // with show=<offset> for the next.
    suspend fun fetchForum(id: Int, offset: Int = 0): ForumTopicsPage = withContext(Dispatchers.IO) {
        val doc = fetchDoc("$MAL/forum/?clubid=$id" + if (offset > 0) "&show=$offset" else "")
        val items = doc.select("table#forumTopics tr[data-topic-id]").mapNotNull { row ->
            val topicId = row.attr("data-topic-id").toIntOrNull() ?: return@mapNotNull null
            val titleCell = row.selectFirst("td.forum_boardrow1") ?: return@mapNotNull null
            val titleLink = titleCell.select("a[href*=topicid=]").firstOrNull { !it.attr("href").contains("show=") && !it.attr("href").contains("goto=") } ?: return@mapNotNull null
            val title = titleLink.text().trim()
            if (title.isBlank()) return@mapNotNull null
            val cells = row.select("td")
            val lastCell = cells.getOrNull(3)
            ForumTopic(
                id = topicId, title = title,
                createdAt = titleCell.selectFirst("span.lightLink")?.text()?.trim().orEmpty(),
                author = ForumUser(name = titleCell.selectFirst("span.forum_postusername a")?.text()?.trim().orEmpty()),
                postCount = cells.getOrNull(2)?.text()?.let { Regex("\\d+").find(it.replace(",", ""))?.value?.toIntOrNull() } ?: 0,
                lastPostAt = (lastCell?.childNodes()?.lastOrNull() as? TextNode)?.text()?.trim().orEmpty(),
                lastPostAuthor = ForumUser(name = lastCell?.selectFirst("a[href*=/profile/]")?.text()?.trim().orEmpty()),
            )
        }
        ForumTopicsPage(items, items.size >= 50)
    }
}