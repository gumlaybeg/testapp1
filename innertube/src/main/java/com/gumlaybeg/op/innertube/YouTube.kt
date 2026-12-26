package com.gumlaybeg.op.innertube

import com.gumlaybeg.op.innertube.models.AccountInfo
import com.gumlaybeg.op.innertube.models.AlbumItem
import com.gumlaybeg.op.innertube.models.Artist
import com.gumlaybeg.op.innertube.models.ArtistItem
import com.gumlaybeg.op.innertube.models.BrowseEndpoint
import com.gumlaybeg.op.innertube.models.GridRenderer
import com.gumlaybeg.op.innertube.models.MusicCarouselShelfRenderer
import com.gumlaybeg.op.innertube.models.PlaylistItem
import com.gumlaybeg.op.innertube.models.SearchSuggestions
import com.gumlaybeg.op.innertube.models.SongItem
import com.gumlaybeg.op.innertube.models.WatchEndpoint
import com.gumlaybeg.op.innertube.models.YouTubeClient
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.WEB
import com.gumlaybeg.op.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.gumlaybeg.op.innertube.models.YouTubeLocale
import com.gumlaybeg.op.innertube.models.getContinuation
import com.gumlaybeg.op.innertube.models.getItems
import com.gumlaybeg.op.innertube.models.oddElements
import com.gumlaybeg.op.innertube.models.response.AccountMenuResponse
import com.gumlaybeg.op.innertube.models.response.AddItemYouTubePlaylistResponse
import com.gumlaybeg.op.innertube.models.response.BrowseResponse
import com.gumlaybeg.op.innertube.models.response.ContinuationResponse
import com.gumlaybeg.op.innertube.models.response.CreatePlaylistResponse
import com.gumlaybeg.op.innertube.models.response.GetQueueResponse
import com.gumlaybeg.op.innertube.models.response.GetSearchSuggestionsResponse
import com.gumlaybeg.op.innertube.models.response.GetTranscriptResponse
import com.gumlaybeg.op.innertube.models.response.NextResponse
import com.gumlaybeg.op.innertube.models.response.PlayerResponse
import com.gumlaybeg.op.innertube.models.response.SearchResponse
import com.gumlaybeg.op.innertube.pages.AlbumPage
import com.gumlaybeg.op.innertube.pages.ArtistItemsContinuationPage
import com.gumlaybeg.op.innertube.pages.ArtistItemsPage
import com.gumlaybeg.op.innertube.pages.ArtistPage
import com.gumlaybeg.op.innertube.pages.BrowseResult
import com.gumlaybeg.op.innertube.pages.ExplorePage
import com.gumlaybeg.op.innertube.pages.HistoryPage
import com.gumlaybeg.op.innertube.pages.HomePage
import com.gumlaybeg.op.innertube.pages.LibraryContinuationPage
import com.gumlaybeg.op.innertube.pages.LibraryPage
import com.gumlaybeg.op.innertube.pages.MoodAndGenres
import com.gumlaybeg.op.innertube.pages.NewReleaseAlbumPage
import com.gumlaybeg.op.innertube.pages.NextPage
import com.gumlaybeg.op.innertube.pages.NextResult
import com.gumlaybeg.op.innertube.pages.PlaylistContinuationPage
import com.gumlaybeg.op.innertube.pages.PlaylistPage
import com.gumlaybeg.op.innertube.pages.RelatedPage
import com.gumlaybeg.op.innertube.pages.SearchPage
import com.gumlaybeg.op.innertube.pages.SearchResult
import com.gumlaybeg.op.innertube.pages.SearchSuggestionPage
import com.gumlaybeg.op.innertube.pages.SearchSummary
import com.gumlaybeg.op.innertube.pages.SearchSummaryPage
import io.ktor.client.call.body
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.net.Proxy

object YouTube {
    private val innerTube = InnerTube()

    var locale: YouTubeLocale
        get() = innerTube.locale
        set(value) {
            innerTube.locale = value
        }

    var visitorData: String?
        get() = innerTube.visitorData
        set(value) {
            innerTube.visitorData = value
        }

    var dataSyncId: String?
        get() = innerTube.dataSyncId
        set(value) {
            innerTube.dataSyncId = value
        }

    var cookie: String?
        get() = innerTube.cookie
        set(value) {
            innerTube.cookie = value
        }

    var proxy: Proxy?
        get() = innerTube.proxy
        set(value) {
            innerTube.proxy = value
        }

    var useLoginForBrowse: Boolean
        get() = innerTube.useLoginForBrowse
        set(value) {
            innerTube.useLoginForBrowse = value
        }

    suspend fun searchSuggestions(query: String): Result<SearchSuggestions> = runCatching {
        val response = innerTube.getSearchSuggestions(WEB_REMIX, query).body<GetSearchSuggestionsResponse>()
        SearchSuggestions(
            queries = response.contents?.getOrNull(0)?.searchSuggestionsSectionRenderer?.contents
                ?.mapNotNull { content ->
                    content.searchSuggestionRenderer?.suggestion?.runs?.joinToString(separator = "") { it.text }
                }.orEmpty(),
            recommendedItems = response.contents?.getOrNull(1)?.searchSuggestionsSectionRenderer?.contents
                ?.mapNotNull {
                    it.musicResponsiveListItemRenderer?.let { renderer ->
                        SearchSuggestionPage.fromMusicResponsiveListItemRenderer(renderer)
                    }
                }.orEmpty()
        )
    }

    suspend fun searchSummary(query: String): Result<SearchSummaryPage> = runCatching {
        val response = innerTube.search(WEB_REMIX, query).body<SearchResponse>()
        SearchSummaryPage(
            summaries = response.contents?.tabbedSearchResultsRenderer?.tabs?.firstOrNull()
                ?.tabRenderer?.content?.sectionListRenderer?.contents?.mapNotNull { it ->
                    if (it.musicCardShelfRenderer != null) {
                        SearchSummary(
                            title = it.musicCardShelfRenderer.header?.musicCardShelfHeaderBasicRenderer?.title?.runs?.firstOrNull()?.text
                                ?: "Top result",
                            items = listOfNotNull(
                                SearchSummaryPage.fromMusicCardShelfRenderer(it.musicCardShelfRenderer)
                            ) + it.musicCardShelfRenderer.contents?.mapNotNull { content ->
                                content.musicResponsiveListItemRenderer?.let(
                                    SearchSummaryPage::fromMusicResponsiveListItemRenderer
                                )
                            }.orEmpty()
                        ).takeIf { summary -> summary.items.isNotEmpty() }
                    } else {
                        SearchSummary(
                            title = it.musicShelfRenderer?.title?.runs?.firstOrNull()?.text ?: return@mapNotNull null,
                            items = it.musicShelfRenderer.contents?.getItems()
                                ?.mapNotNull(SearchSummaryPage::fromMusicResponsiveListItemRenderer)
                                ?.distinctBy { item -> item.id }
                                ?.ifEmpty { null } ?: return@mapNotNull null
                        )
                    }
                }.orEmpty()
        )
    }

    suspend fun search(query: String, filter: SearchFilter): Result<SearchResult> = runCatching {
        val response = innerTube.search(WEB_REMIX, query, filter.value).body<SearchResponse>()
        val shelf = response.contents?.tabbedSearchResultsRenderer?.tabs?.firstOrNull()
            ?.tabRenderer?.content?.sectionListRenderer?.contents?.lastOrNull()?.musicShelfRenderer
        SearchResult(
            items = shelf?.contents?.getItems()
                ?.mapNotNull(SearchPage::toYTItem)
                .orEmpty(),
            continuation = shelf?.continuations?.getContinuation()
        )
    }

    suspend fun searchContinuation(continuation: String): Result<SearchResult> = runCatching {
        val response = innerTube.search(WEB_REMIX, continuation = continuation).body<SearchResponse>()
        SearchResult(
            items = response.continuationContents?.musicShelfContinuation?.contents
                ?.mapNotNull { SearchPage.toYTItem(it.musicResponsiveListItemRenderer) }
                .orEmpty(),
            continuation = response.continuationContents?.musicShelfContinuation?.continuations?.getContinuation()
        )
    }

    suspend fun album(browseId: String, withSongs: Boolean = true): Result<AlbumPage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, browseId).body<BrowseResponse>()
        val tabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs
            ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs
        val firstSection = tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
        val header = response.header?.musicDetailHeaderRenderer
        val responsiveHeader = firstSection?.musicResponsiveHeaderRenderer

        val playlistId = header?.menu?.menuRenderer?.topLevelButtons?.firstOrNull()
            ?.buttonRenderer?.navigationEndpoint?.watchPlaylistEndpoint?.playlistId
            ?: responsiveHeader?.buttons?.firstOrNull()?.menuRenderer?.items?.firstOrNull()
                ?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint?.playlistId
            ?: response.microformat?.microformatDataRenderer?.urlCanonical?.substringAfterLast('=')
            ?: browseId.removePrefix("MPREb_")

        val title = header?.title?.runs?.firstOrNull()?.text
            ?: responsiveHeader?.title?.runs?.firstOrNull()?.text
            ?: ""

        val artists = AlbumPage.getArtists(response)

        val year = header?.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull()
            ?: responsiveHeader?.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull()

        val thumbnail = header?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
            ?: responsiveHeader?.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.lastOrNull()?.url
            ?: responsiveHeader?.thumbnail?.thumbnails?.lastOrNull()?.url
            ?: ""

        val explicit = false

        val albumItem = AlbumItem(
            browseId = browseId,
            playlistId = playlistId,
            title = title,
            artists = artists,
            year = year,
            thumbnail = thumbnail,
            explicit = explicit,
        )

        val songs = if (withSongs) {
            AlbumPage.getSongs(response, albumItem).ifEmpty {
                albumSongs(playlistId).getOrDefault(emptyList())
            }
        } else {
            emptyList()
        }

        val secondarySections = response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents?.sectionListRenderer?.contents
            ?: tabs?.firstOrNull()?.tabRenderer?.content?.sectionListRenderer?.contents

        val otherVersions = secondarySections?.mapNotNull { it.musicCarouselShelfRenderer }
            ?.flatMap { it.contents }
            ?.mapNotNull { it.musicTwoRowItemRenderer }
            ?.mapNotNull { renderer ->
                if (!renderer.isAlbum) return@mapNotNull null
                AlbumItem(
                    browseId = renderer.navigationEndpoint.browseEndpoint?.browseId ?: return@mapNotNull null,
                    playlistId = renderer.thumbnailOverlay?.musicItemThumbnailOverlayRenderer?.content
                        ?.musicPlayButtonRenderer?.playNavigationEndpoint
                        ?.anyWatchEndpoint?.playlistId ?: return@mapNotNull null,
                    title = renderer.title.runs?.firstOrNull()?.text ?: return@mapNotNull null,
                    artists = artists,
                    year = renderer.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull(),
                    thumbnail = renderer.thumbnailRenderer.musicThumbnailRenderer?.getThumbnailUrl()
                        ?: return@mapNotNull null,
                    explicit = renderer.subtitleBadges?.any {
                        it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                    } == true
                )
            }.orEmpty()

        AlbumPage(
            album = albumItem,
            songs = songs,
            otherVersions = otherVersions,
        )
    }

    suspend fun albumSongs(playlistId: String): Result<List<SongItem>> = runCatching {
        var response = innerTube.browse(WEB_REMIX, "VL$playlistId").body<BrowseResponse>()
        val shelfContents = response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents
            ?.sectionListRenderer?.contents?.firstOrNull()?.musicPlaylistShelfRenderer?.contents
            ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
                ?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
                ?.musicPlaylistShelfRenderer?.contents
            ?: emptyList()
        val songs = shelfContents.getItems()
            .mapNotNull { AlbumPage.fromMusicResponsiveListItemRenderer(it) }
            .toMutableList()
        var continuation = shelfContents.getContinuation()
        while (continuation != null) {
            response = innerTube.browse(WEB_REMIX, continuation = continuation).body<BrowseResponse>()
            val items = response.continuationContents?.musicPlaylistShelfContinuation?.contents
                ?: response.onResponseReceivedActions?.firstOrNull()?.appendContinuationItemsAction?.continuationItems
                ?: break
            songs += items.getItems().mapNotNull { AlbumPage.fromMusicResponsiveListItemRenderer(it) }
            continuation = response.continuationContents?.musicPlaylistShelfContinuation?.continuations?.getContinuation()
                ?: items.getContinuation()
        }
        songs
    }

    suspend fun artist(browseId: String): Result<ArtistPage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, browseId).body<BrowseResponse>()
        val header = response.header?.musicImmersiveHeaderRenderer
        val visualHeader = response.header?.musicVisualHeaderRenderer
        val title = header?.title?.runs?.firstOrNull()?.text
            ?: visualHeader?.title?.runs?.firstOrNull()?.text
            ?: ""
        val thumbnail = header?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
            ?: visualHeader?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
            ?: visualHeader?.foregroundThumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
            ?: ""
        val sections = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
            ?.tabRenderer?.content?.sectionListRenderer?.contents
            ?.mapNotNull(ArtistPage::fromSectionListRendererContent)
            .orEmpty()
        ArtistPage(
            artist = ArtistItem(
                id = browseId,
                title = title,
                thumbnail = thumbnail,
                channelId = header?.subscriptionButton?.subscribeButtonRenderer?.channelId,
                shuffleEndpoint = header?.playButton?.buttonRenderer?.navigationEndpoint?.watchEndpoint,
                radioEndpoint = header?.startRadioButton?.buttonRenderer?.navigationEndpoint?.watchEndpoint,
            ),
            sections = sections,
            description = header?.description?.runs?.joinToString(separator = "") { it.text },
        )
    }

    suspend fun artistItems(endpoint: BrowseEndpoint): Result<ArtistItemsPage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, endpoint.browseId, endpoint.params).body<BrowseResponse>()
        val sectionContents = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
            ?.tabRenderer?.content?.sectionListRenderer?.contents
        val gridRenderer = sectionContents?.firstOrNull { it.gridRenderer != null }?.gridRenderer
        val musicShelfRenderer = sectionContents?.firstOrNull { it.musicShelfRenderer != null }?.musicShelfRenderer
        val musicPlaylistShelfRenderer = sectionContents?.firstOrNull { it.musicPlaylistShelfRenderer != null }?.musicPlaylistShelfRenderer
        when {
            gridRenderer != null -> ArtistItemsPage(
                title = gridRenderer.header?.gridHeaderRenderer?.title?.runs?.firstOrNull()?.text.orEmpty(),
                items = gridRenderer.items.mapNotNull {
                    it.musicTwoRowItemRenderer?.let(ArtistItemsPage::fromMusicTwoRowItemRenderer)
                },
                continuation = gridRenderer.continuations?.getContinuation(),
            )
            musicShelfRenderer != null -> ArtistItemsPage(
                title = musicShelfRenderer.title?.runs?.firstOrNull()?.text.orEmpty(),
                items = musicShelfRenderer.contents?.getItems()
                    ?.mapNotNull(ArtistItemsPage::fromMusicResponsiveListItemRenderer)
                    .orEmpty(),
                continuation = musicShelfRenderer.continuations?.getContinuation()
                    ?: musicShelfRenderer.contents?.getContinuation(),
            )
            musicPlaylistShelfRenderer != null -> ArtistItemsPage(
                title = response.header?.musicDetailHeaderRenderer?.title?.runs?.firstOrNull()?.text.orEmpty(),
                items = musicPlaylistShelfRenderer.contents.getItems()
                    .mapNotNull(ArtistItemsPage::fromMusicResponsiveListItemRenderer),
                continuation = musicPlaylistShelfRenderer.contents.getContinuation(),
            )
            else -> ArtistItemsPage(
                title = "",
                items = emptyList(),
                continuation = null,
            )
        }
    }

    suspend fun artistItemsContinuation(continuation: String): Result<ArtistItemsContinuationPage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, continuation = continuation).body<BrowseResponse>()
        val gridContinuation = response.continuationContents?.gridContinuation
        val shelfContinuation = response.continuationContents?.musicShelfContinuation
        val playlistContinuation = response.continuationContents?.musicPlaylistShelfContinuation
        when {
            gridContinuation != null -> ArtistItemsContinuationPage(
                items = gridContinuation.items.mapNotNull {
                    it.musicTwoRowItemRenderer?.let(ArtistItemsPage::fromMusicTwoRowItemRenderer)
                },
                continuation = gridContinuation.continuations?.getContinuation(),
            )
            shelfContinuation != null -> ArtistItemsContinuationPage(
                items = shelfContinuation.contents?.getItems()
                    ?.mapNotNull(ArtistItemsPage::fromMusicResponsiveListItemRenderer)
                    .orEmpty(),
                continuation = shelfContinuation.continuations?.getContinuation()
                    ?: shelfContinuation.contents?.getContinuation(),
            )
            playlistContinuation != null -> ArtistItemsContinuationPage(
                items = playlistContinuation.contents.getItems()
                    .mapNotNull(ArtistItemsPage::fromMusicResponsiveListItemRenderer),
                continuation = playlistContinuation.continuations?.getContinuation()
                    ?: playlistContinuation.contents.getContinuation(),
            )
            else -> ArtistItemsContinuationPage(
                items = response.onResponseReceivedActions?.firstOrNull()
                    ?.appendContinuationItemsAction?.continuationItems?.getItems()
                    ?.mapNotNull(ArtistItemsPage::fromMusicResponsiveListItemRenderer)
                    .orEmpty(),
                continuation = null,
            )
        }
    }

    suspend fun playlist(playlistId: String): Result<PlaylistPage> = runCatching {
        val browseId = if (playlistId.startsWith("VL")) playlistId else "VL$playlistId"
        val response = innerTube.browse(WEB_REMIX, browseId, setLogin = true).body<BrowseResponse>()
        val header = response.header?.musicDetailHeaderRenderer
            ?: response.header?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicDetailHeaderRenderer
        val responsiveHeader = response.header?.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer
            ?: response.contents?.twoColumnBrowseResultsRenderer?.tabs?.firstOrNull()
                ?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicResponsiveHeaderRenderer
            ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
                ?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicResponsiveHeaderRenderer

        val shelf = response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents
            ?.sectionListRenderer?.contents?.firstOrNull()?.musicPlaylistShelfRenderer
            ?: response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
                ?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()?.musicPlaylistShelfRenderer

        val menuItems = header?.menu?.menuRenderer?.items
            ?: responsiveHeader?.buttons?.firstOrNull()?.menuRenderer?.items

        val authorRun = header?.subtitle?.runs?.getOrNull(2)
            ?: responsiveHeader?.straplineTextOne?.runs?.firstOrNull()
            ?: responsiveHeader?.subtitle?.runs?.getOrNull(2)

        PlaylistPage(
            playlist = PlaylistItem(
                id = playlistId.removePrefix("VL"),
                title = header?.title?.runs?.firstOrNull()?.text
                    ?: responsiveHeader?.title?.runs?.firstOrNull()?.text
                    ?: "",
                author = authorRun?.let {
                    Artist(
                        name = it.text,
                        id = it.navigationEndpoint?.browseEndpoint?.browseId
                    )
                },
                songCountText = header?.secondSubtitle?.runs?.firstOrNull()?.text
                    ?: responsiveHeader?.secondSubtitle?.runs?.firstOrNull()?.text,
                thumbnail = header?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                    ?: responsiveHeader?.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails?.lastOrNull()?.url
                    ?: responsiveHeader?.thumbnail?.thumbnails?.lastOrNull()?.url
                    ?: "",
                playEndpoint = null,
                shuffleEndpoint = menuItems?.find {
                    it.menuNavigationItemRenderer?.icon?.iconType == "MUSIC_SHUFFLE"
                }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                radioEndpoint = menuItems?.find {
                    it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
                }?.menuNavigationItemRenderer?.navigationEndpoint?.watchPlaylistEndpoint,
                isEditable = response.header?.musicEditablePlaylistDetailHeaderRenderer != null,
            ),
            songs = shelf?.contents?.getItems()
                ?.mapNotNull(PlaylistPage::fromMusicResponsiveListItemRenderer)
                .orEmpty(),
            songsContinuation = shelf?.contents?.getContinuation(),
            continuation = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
                ?.tabRenderer?.content?.sectionListRenderer?.continuations?.getContinuation()
                ?: response.contents?.twoColumnBrowseResultsRenderer?.secondaryContents
                    ?.sectionListRenderer?.continuations?.getContinuation(),
        )
    }

    suspend fun playlistContinuation(continuation: String): Result<PlaylistContinuationPage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, continuation = continuation, setLogin = true).body<BrowseResponse>()
        val items = response.continuationContents?.musicPlaylistShelfContinuation?.contents
            ?: response.onResponseReceivedActions?.firstOrNull()?.appendContinuationItemsAction?.continuationItems
            ?: emptyList()
        PlaylistContinuationPage(
            songs = items.getItems().mapNotNull(PlaylistPage::fromMusicResponsiveListItemRenderer),
            continuation = response.continuationContents?.musicPlaylistShelfContinuation?.continuations?.getContinuation()
                ?: items.getContinuation(),
        )
    }

    suspend fun home(continuation: String? = null, params: String? = null): Result<HomePage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, "FEmusic_home", params = params, continuation = continuation).body<BrowseResponse>()
        val sectionContents = if (continuation != null) {
            response.continuationContents?.sectionListContinuation?.contents
        } else {
            response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
                ?.tabRenderer?.content?.sectionListRenderer?.contents
        }
        HomePage(
            sections = sectionContents?.mapNotNull { content ->
                content.musicCarouselShelfRenderer?.let(HomePage.Section::fromMusicCarouselShelfRenderer)
            }.orEmpty()
        )
    }

    suspend fun explore(): Result<ExplorePage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, "FEmusic_explore").body<BrowseResponse>()
        val contents = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
            ?.tabRenderer?.content?.sectionListRenderer?.contents.orEmpty()
        ExplorePage(
            newReleaseAlbums = contents.find {
                it.musicCarouselShelfRenderer?.header?.musicCarouselShelfBasicHeaderRenderer
                    ?.moreContentButton?.buttonRenderer?.navigationEndpoint?.browseEndpoint?.browseId == "FEmusic_new_releases_albums"
            }?.musicCarouselShelfRenderer?.contents
                ?.mapNotNull { it.musicTwoRowItemRenderer }
                ?.mapNotNull(NewReleaseAlbumPage::fromMusicTwoRowItemRenderer)
                .orEmpty(),
            moodAndGenres = contents.find {
                it.musicCarouselShelfRenderer?.header?.musicCarouselShelfBasicHeaderRenderer
                    ?.moreContentButton?.buttonRenderer?.navigationEndpoint?.browseEndpoint?.browseId == "FEmusic_moods_and_genres"
            }?.musicCarouselShelfRenderer?.contents
                ?.mapNotNull { it.musicNavigationButtonRenderer }
                ?.mapNotNull(MoodAndGenres::fromMusicNavigationButtonRenderer)
                .orEmpty(),
        )
    }

    suspend fun newReleaseAlbums(): Result<List<AlbumItem>> = runCatching {
        val response = innerTube.browse(WEB_REMIX, "FEmusic_new_releases_albums").body<BrowseResponse>()
        response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
            ?.tabRenderer?.content?.sectionListRenderer?.contents?.firstOrNull()
            ?.gridRenderer?.items
            ?.mapNotNull { it.musicTwoRowItemRenderer }
            ?.mapNotNull(NewReleaseAlbumPage::fromMusicTwoRowItemRenderer)
            .orEmpty()
    }

    suspend fun moodAndGenres(): Result<List<MoodAndGenres>> = runCatching {
        val response = innerTube.browse(WEB_REMIX, "FEmusic_moods_and_genres").body<BrowseResponse>()
        response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
            ?.tabRenderer?.content?.sectionListRenderer?.contents
            ?.mapNotNull(MoodAndGenres::fromSectionListRendererContent)
            .orEmpty()
    }

    suspend fun browse(browseId: String, params: String? = null): Result<BrowseResult> = runCatching {
        val response = innerTube.browse(WEB_REMIX, browseId, params).body<BrowseResponse>()
        BrowseResult(
            title = response.header?.musicImmersiveHeaderRenderer?.title?.runs?.firstOrNull()?.text
                ?: response.header?.musicDetailHeaderRenderer?.title?.runs?.firstOrNull()?.text
                ?: response.header?.musicVisualHeaderRenderer?.title?.runs?.firstOrNull()?.text
                ?: response.header?.musicHeaderRenderer?.title?.runs?.firstOrNull()?.text,
            items = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
                ?.tabRenderer?.content?.sectionListRenderer?.contents?.mapNotNull { content ->
                    when {
                        content.gridRenderer != null -> BrowseResult.Item(
                            title = content.gridRenderer.header?.gridHeaderRenderer?.title?.runs?.firstOrNull()?.text,
                            items = content.gridRenderer.items
                                .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                                .mapNotNull(RelatedPage::fromMusicTwoRowItemRenderer)
                        )
                        content.musicCarouselShelfRenderer != null -> BrowseResult.Item(
                            title = content.musicCarouselShelfRenderer.header?.musicCarouselShelfBasicHeaderRenderer?.title?.runs?.firstOrNull()?.text,
                            items = content.musicCarouselShelfRenderer.contents
                                .mapNotNull(MusicCarouselShelfRenderer.Content::musicTwoRowItemRenderer)
                                .mapNotNull(RelatedPage::fromMusicTwoRowItemRenderer)
                        )
                        content.musicShelfRenderer != null -> BrowseResult.Item(
                            title = content.musicShelfRenderer.title?.runs?.firstOrNull()?.text,
                            items = content.musicShelfRenderer.contents?.getItems()
                                ?.mapNotNull(RelatedPage::fromMusicResponsiveListItemRenderer)
                                .orEmpty()
                        )
                        else -> null
                    }
                }.orEmpty(),
        )
    }

    suspend fun library(browseId: String, tabIndex: Int = 0): Result<LibraryPage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, browseId, setLogin = true).body<BrowseResponse>()
        val contents = response.contents?.singleColumnBrowseResultsRenderer?.tabs
            ?.getOrNull(tabIndex)?.tabRenderer?.content?.sectionListRenderer?.contents
        val gridRenderer = contents?.firstOrNull { it.gridRenderer != null }?.gridRenderer
        val shelfRenderer = contents?.firstOrNull { it.musicShelfRenderer != null }?.musicShelfRenderer
        when {
            gridRenderer != null -> LibraryPage(
                items = gridRenderer.items
                    .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                    .mapNotNull(LibraryPage::fromMusicTwoRowItemRenderer),
                continuation = gridRenderer.continuations?.getContinuation(),
            )
            shelfRenderer != null -> LibraryPage(
                items = shelfRenderer.contents?.getItems()
                    ?.mapNotNull(LibraryPage::fromMusicResponsiveListItemRenderer)
                    .orEmpty(),
                continuation = shelfRenderer.continuations?.getContinuation()
                    ?: shelfRenderer.contents?.getContinuation(),
            )
            else -> LibraryPage(
                items = emptyList(),
                continuation = null,
            )
        }
    }

    suspend fun libraryContinuation(continuation: String): Result<LibraryContinuationPage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, continuation = continuation, setLogin = true).body<BrowseResponse>()
        val gridContinuation = response.continuationContents?.gridContinuation
        val shelfContinuation = response.continuationContents?.musicShelfContinuation
        when {
            gridContinuation != null -> LibraryContinuationPage(
                items = gridContinuation.items
                    .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                    .mapNotNull(LibraryPage::fromMusicTwoRowItemRenderer),
                continuation = gridContinuation.continuations?.getContinuation(),
            )
            shelfContinuation != null -> LibraryContinuationPage(
                items = shelfContinuation.contents?.getItems()
                    ?.mapNotNull(LibraryPage::fromMusicResponsiveListItemRenderer)
                    .orEmpty(),
                continuation = shelfContinuation.continuations?.getContinuation()
                    ?: shelfContinuation.contents?.getContinuation(),
            )
            else -> LibraryContinuationPage(
                items = emptyList(),
                continuation = null,
            )
        }
    }

    suspend fun musicHistory(): Result<HistoryPage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, "FEmusic_history", setLogin = true).body<BrowseResponse>()
        HistoryPage(
            sections = response.contents?.singleColumnBrowseResultsRenderer?.tabs?.firstOrNull()
                ?.tabRenderer?.content?.sectionListRenderer?.contents
                ?.mapNotNull { it.musicShelfRenderer }
                ?.mapNotNull { renderer ->
                    runCatching { HistoryPage.fromMusicShelfRenderer(renderer) }.getOrNull()
                }
        )
    }

    suspend fun likeVideo(videoId: String, like: Boolean): Result<Unit> = runCatching {
        if (like) innerTube.likeVideo(WEB_REMIX, videoId)
        else innerTube.unlikeVideo(WEB_REMIX, videoId)
    }

    suspend fun likePlaylist(playlistId: String, like: Boolean): Result<Unit> = runCatching {
        if (like) innerTube.likePlaylist(WEB_REMIX, playlistId)
        else innerTube.unlikePlaylist(WEB_REMIX, playlistId)
    }

    suspend fun subscribeChannel(channelId: String, subscribe: Boolean): Result<Unit> = runCatching {
        if (subscribe) innerTube.subscribeChannel(WEB_REMIX, channelId)
        else innerTube.unsubscribeChannel(WEB_REMIX, channelId)
    }

    suspend fun getChannelId(browseId: String): String {
        artist(browseId).onSuccess {
            return it.artist.channelId ?: ""
        }
        return ""
    }

    suspend fun addToPlaylist(playlistId: String, videoId: String): Result<AddItemYouTubePlaylistResponse> = runCatching {
        innerTube.addToPlaylist(WEB_REMIX, playlistId, videoId).body<AddItemYouTubePlaylistResponse>()
    }

    suspend fun addPlaylistToPlaylist(playlistId: String, addPlaylistId: String): Result<Unit> = runCatching {
        innerTube.addPlaylistToPlaylist(WEB_REMIX, playlistId, addPlaylistId)
    }

    suspend fun removeFromPlaylist(playlistId: String, videoId: String, setVideoId: String): Result<Unit> = runCatching {
        innerTube.removeFromPlaylist(WEB_REMIX, playlistId, videoId, setVideoId)
    }

    suspend fun createPlaylist(title: String): String =
        innerTube.createPlaylist(WEB_REMIX, title).body<CreatePlaylistResponse>().playlistId

    suspend fun renamePlaylist(playlistId: String, name: String): Result<Unit> = runCatching {
        innerTube.renamePlaylist(WEB_REMIX, playlistId, name)
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> = runCatching {
        innerTube.deletePlaylist(WEB_REMIX, playlistId)
    }

    suspend fun player(
        videoId: String,
        playlistId: String? = null,
        client: YouTubeClient,
        signatureTimestamp: Int? = null,
    ): Result<PlayerResponse> = runCatching {
        innerTube.player(client, videoId, playlistId, signatureTimestamp).body<PlayerResponse>()
    }

    suspend fun next(
        endpoint: WatchEndpoint,
        continuation: String? = null,
    ): Result<NextResult> = runCatching {
        val response = innerTube.next(
            client = WEB_REMIX,
            videoId = endpoint.videoId,
            playlistId = endpoint.playlistId,
            playlistSetVideoId = endpoint.playlistSetVideoId,
            index = endpoint.index,
            params = endpoint.params,
            continuation = continuation,
        ).body<NextResponse>()
        val tabs = response.contents.singleColumnMusicWatchNextResultsRenderer.tabbedRenderer.watchNextTabbedResultsRenderer.tabs
        val playlistPanelRenderer = response.continuationContents?.playlistPanelContinuation
            ?: tabs.getOrNull(0)?.tabRenderer?.content?.musicQueueRenderer?.content?.playlistPanelRenderer
        val items = playlistPanelRenderer?.contents?.mapNotNull { content ->
            content.playlistPanelVideoRenderer?.let(NextPage::fromPlaylistPanelVideoRenderer)
        }.orEmpty()
        val currentIndex = playlistPanelRenderer?.contents?.indexOfFirst {
            it.playlistPanelVideoRenderer?.selected == true
        }?.takeIf { it >= 0 }
        val automixEndpoint = playlistPanelRenderer?.contents?.firstOrNull {
            it.automixPreviewVideoRenderer != null
        }?.automixPreviewVideoRenderer?.content?.automixPlaylistVideoRenderer?.navigationEndpoint?.watchPlaylistEndpoint
        val title = tabs.getOrNull(0)?.tabRenderer?.content?.musicQueueRenderer?.header
            ?.musicQueueHeaderRenderer?.subtitle?.runs?.firstOrNull()?.text

        NextResult(
            title = title,
            items = items,
            currentIndex = currentIndex,
            lyricsEndpoint = tabs.getOrNull(1)?.tabRenderer?.endpoint?.browseEndpoint,
            relatedEndpoint = tabs.getOrNull(2)?.tabRenderer?.endpoint?.browseEndpoint,
            continuation = playlistPanelRenderer?.continuations?.getContinuation(),
            endpoint = automixEndpoint ?: endpoint,
        )
    }

    suspend fun lyrics(endpoint: BrowseEndpoint): Result<String?> = runCatching {
        val response = innerTube.browse(WEB_REMIX, endpoint.browseId, endpoint.params).body<BrowseResponse>()
        response.contents?.sectionListRenderer?.contents?.firstOrNull()
            ?.musicDescriptionShelfRenderer?.description?.runs?.firstOrNull()?.text
    }

    suspend fun related(endpoint: BrowseEndpoint): Result<RelatedPage> = runCatching {
        val response = innerTube.browse(WEB_REMIX, endpoint.browseId).body<BrowseResponse>()
        val songs = mutableListOf<SongItem>()
        val albums = mutableListOf<AlbumItem>()
        val artists = mutableListOf<ArtistItem>()
        val playlists = mutableListOf<PlaylistItem>()
        response.contents?.sectionListRenderer?.contents?.forEach { sectionContent ->
            sectionContent.musicCarouselShelfRenderer?.contents?.forEach { content ->
                when (val item = content.musicResponsiveListItemRenderer?.let(RelatedPage::fromMusicResponsiveListItemRenderer)
                    ?: content.musicTwoRowItemRenderer?.let(RelatedPage::fromMusicTwoRowItemRenderer)) {
                    is SongItem -> songs.add(item)
                    is AlbumItem -> albums.add(item)
                    is ArtistItem -> artists.add(item)
                    is PlaylistItem -> playlists.add(item)
                    null -> Unit
                }
            }
        }
        RelatedPage(songs, albums, artists, playlists)
    }

    suspend fun queue(
        videoIds: List<String>? = null,
        playlistId: String? = null,
    ): Result<List<SongItem>> = runCatching {
        if (videoIds != null) {
            assert(videoIds.size <= MAX_GET_QUEUE_SIZE)
        }
        innerTube.getQueue(WEB_REMIX, videoIds, playlistId).body<GetQueueResponse>().queueDatas
            .mapNotNull {
                it.content.playlistPanelVideoRenderer?.let(NextPage::fromPlaylistPanelVideoRenderer)
            }
    }

    suspend fun transcript(videoId: String): Result<String> = runCatching {
        val response = innerTube.getTranscript(WEB, videoId).body<GetTranscriptResponse>()
        response.actions?.firstOrNull()?.updateEngagementPanelAction?.content?.transcriptRenderer?.body
            ?.transcriptBodyRenderer?.cueGroups?.joinToString(separator = "\n") { group ->
                val cue = group.transcriptCueGroupRenderer.cues.firstOrNull()?.transcriptCueRenderer
                val time = cue?.startOffsetMs ?: 0L
                val minutes = time / 60000
                val seconds = (time / 1000) % 60
                val millis = time % 1000
                val text = cue?.cue?.simpleText?.trim('♪').orEmpty()
                "[%02d:%02d.%03d]%s".format(minutes, seconds, millis, text)
            }.orEmpty()
    }

    suspend fun visitorData(): Result<String> = runCatching {
        Json.parseToJsonElement(innerTube.getSwJsData().bodyAsText().substring(5))
            .jsonArray[0]
            .jsonArray[2]
            .jsonArray.first {
                (it as? JsonPrimitive)?.contentOrNull?.let { str ->
                    Regex("^Cg[t|s]").containsMatchIn(str)
                } == true
            }
            .jsonPrimitive.content
    }

    suspend fun accountInfo(): Result<AccountInfo> = runCatching {
        innerTube.accountMenu(WEB_REMIX).body<AccountMenuResponse>()
            .actions.firstOrNull()?.openPopupAction?.popup?.multiPageMenuRenderer
            ?.header?.activeAccountHeaderRenderer?.toAccountInfo()
            ?: throw IllegalStateException("Account info not found")
    }

    @JvmInline
    value class SearchFilter(val value: String) {
        companion object {
            val FILTER_SONG = SearchFilter("EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")
            val FILTER_VIDEO = SearchFilter("EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_ALBUM = SearchFilter("EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_ARTIST = SearchFilter("EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_FEATURED_PLAYLIST = SearchFilter("EgeKAQQoADgBagwQDhAKEAMQBRAJEAQ%3D")
            val FILTER_COMMUNITY_PLAYLIST = SearchFilter("EgeKAQQoAEABagoQAxAEEAoQCRAF")
        }
    }

    const val MAX_GET_QUEUE_SIZE = 1000
}
