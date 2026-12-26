package com.gumlaybeg.op.innertube.pages

import com.gumlaybeg.op.innertube.models.Album
import com.gumlaybeg.op.innertube.models.AlbumItem
import com.gumlaybeg.op.innertube.models.Artist
import com.gumlaybeg.op.innertube.models.ArtistItem
import com.gumlaybeg.op.innertube.models.MusicResponsiveListItemRenderer
import com.gumlaybeg.op.innertube.models.MusicTwoRowItemRenderer
import com.gumlaybeg.op.innertube.models.PlaylistItem
import com.gumlaybeg.op.innertube.models.SongItem
import com.gumlaybeg.op.innertube.models.YTItem
import com.gumlaybeg.op.innertube.models.oddElements
import com.gumlaybeg.op.innertube.utils.parseTime

data class LibraryAlbumsPage(
    val albums: List<AlbumItem>,
    val continuation: String?,
) {
    companion object {
        fun fromMusicTwoRowItemRenderer(renderer: MusicTwoRowItemRenderer): AlbumItem? {
            return AlbumItem(
                        browseId = renderer.navigationEndpoint.browseEndpoint?.browseId ?: return null,
                        playlistId = renderer.thumbnailOverlay?.musicItemThumbnailOverlayRenderer?.content
                            ?.musicPlayButtonRenderer?.playNavigationEndpoint
                            ?.watchPlaylistEndpoint?.playlistId ?: return null,
                        title = renderer.title.runs?.firstOrNull()?.text ?: return null,
                        artists = null,
                        year = renderer.subtitle?.runs?.lastOrNull()?.text?.toIntOrNull(),
                        thumbnail = renderer.thumbnailRenderer.musicThumbnailRenderer?.getThumbnailUrl() ?: return null,
                        explicit = renderer.subtitleBadges?.find {
                            it.musicInlineBadgeRenderer?.icon?.iconType == "MUSIC_EXPLICIT_BADGE"
                        } != null
                    )
        }
    }
}
