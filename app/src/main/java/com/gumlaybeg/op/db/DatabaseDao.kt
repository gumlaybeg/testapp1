package com.gumlaybeg.op.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteQuery
import com.gumlaybeg.op.constants.AlbumSortType
import com.gumlaybeg.op.constants.ArtistSongSortType
import com.gumlaybeg.op.constants.ArtistSortType
import com.gumlaybeg.op.constants.PlaylistSortType
import com.gumlaybeg.op.constants.SongSortType
import com.gumlaybeg.op.db.entities.Album
import com.gumlaybeg.op.db.entities.AlbumArtistMap
import com.gumlaybeg.op.db.entities.AlbumEntity
import com.gumlaybeg.op.db.entities.AlbumWithSongs
import com.gumlaybeg.op.db.entities.Artist
import com.gumlaybeg.op.db.entities.ArtistEntity
import com.gumlaybeg.op.db.entities.Event
import com.gumlaybeg.op.db.entities.EventWithSong
import com.gumlaybeg.op.db.entities.FormatEntity
import com.gumlaybeg.op.db.entities.LyricsEntity
import com.gumlaybeg.op.db.entities.PlayCountEntity
import com.gumlaybeg.op.db.entities.Playlist
import com.gumlaybeg.op.db.entities.PlaylistEntity
import com.gumlaybeg.op.db.entities.PlaylistSong
import com.gumlaybeg.op.db.entities.PlaylistSongMap
import com.gumlaybeg.op.db.entities.RelatedSongMap
import com.gumlaybeg.op.db.entities.SearchHistory
import com.gumlaybeg.op.db.entities.SetVideoIdEntity
import com.gumlaybeg.op.db.entities.Song
import com.gumlaybeg.op.db.entities.SongAlbumMap
import com.gumlaybeg.op.db.entities.SongArtistMap
import com.gumlaybeg.op.db.entities.SongEntity
import com.gumlaybeg.op.db.entities.SongWithStats
import com.gumlaybeg.op.extensions.reversed
import com.gumlaybeg.op.extensions.toSQLiteQuery
import com.gumlaybeg.op.innertube.models.PlaylistItem
import com.gumlaybeg.op.innertube.pages.AlbumPage
import com.gumlaybeg.op.innertube.pages.ArtistPage
import com.gumlaybeg.op.models.MediaMetadata
import com.gumlaybeg.op.models.toMediaMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.Collator
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale

@Dao
interface DatabaseDao {

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY rowid")
    fun songsByRowIdAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY inLibrary ASC")
    fun songsByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY inLibrary DESC")
    fun songsByCreateDateDesc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY title ASC")
    fun songsByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY title DESC")
    fun songsByNameDesc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY totalPlayTime ASC")
    fun songsByPlayTimeAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY totalPlayTime DESC")
    fun songsByPlayTimeDesc(): Flow<List<Song>>

    fun songs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> songsByCreateDateAsc()
            SongSortType.NAME -> songsByNameAsc().map { songs ->
                val collator = Collator.getInstance(Locale.getDefault())
                collator.strength = Collator.PRIMARY
                songs.sortedWith(compareBy(collator) { it.song.title })
            }
            SongSortType.ARTIST -> songsByRowIdAsc().map { songs ->
                val collator = Collator.getInstance(Locale.getDefault())
                collator.strength = Collator.PRIMARY
                songs.sortedWith(compareBy(collator) { song ->
                    song.artists.joinToString("") { it.name }
                })
            }
            SongSortType.PLAY_TIME -> songsByPlayTimeAsc()
        }.map { it.reversed(descending) }

    @Transaction
    @Query("SELECT * FROM song WHERE liked = 1 ORDER BY likedDate ASC")
    fun likedSongsByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE liked = 1 ORDER BY title ASC")
    fun likedSongsByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE liked = 1 ORDER BY totalPlayTime ASC")
    fun likedSongsByPlayTimeAsc(): Flow<List<Song>>

    @Query("SELECT COUNT(*) FROM song WHERE liked = 1")
    fun likedSongsCount(): Flow<Int>

    fun likedSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> likedSongsByCreateDateAsc()
            SongSortType.NAME -> likedSongsByNameAsc().map { songs ->
                val collator = Collator.getInstance(Locale.getDefault())
                collator.strength = Collator.PRIMARY
                songs.sortedWith(compareBy(collator) { it.song.title })
            }
            SongSortType.ARTIST -> likedSongsByCreateDateAsc().map { songs ->
                val collator = Collator.getInstance(Locale.getDefault())
                collator.strength = Collator.PRIMARY
                songs.sortedWith(compareBy(collator) { song ->
                    song.artists.joinToString("") { it.name }
                })
            }
            SongSortType.PLAY_TIME -> likedSongsByPlayTimeAsc()
        }.map { it.reversed(descending) }

    @Transaction
    @Query("SELECT * FROM song")
    fun allSongs(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE id = :songId")
    fun song(songId: String?): Flow<Song?>

    @Transaction
    @Query("SELECT * FROM song WHERE id = :songId")
    fun getSongByIdBlocking(songId: String): Song?

    @Transaction
    @Query("SELECT * FROM song WHERE title LIKE '%' || :query || '%' AND inLibrary IS NOT NULL LIMIT :previewSize")
    fun searchSongs(query: String, previewSize: Int = Int.MAX_VALUE): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        JOIN related_song_map ON song.id = related_song_map.relatedSongId
        WHERE related_song_map.songId = :songId
        """
    )
    fun related(songId: String): Flow<List<Song>>

    @Transaction
    @Query(
        """
        UPDATE playlist_song_map SET position =
            CASE
                WHEN position < :fromIndex OR position > :toIndex THEN position
                WHEN position = :fromIndex THEN :toIndex
                ELSE position - 1
            END
        WHERE playlistId = :playlistId
        """
    )
    fun moveDown(playlistId: String, fromIndex: Int, toIndex: Int)

    @Transaction
    @Query(
        """
        UPDATE playlist_song_map SET position =
            CASE
                WHEN position < :toIndex OR position > :fromIndex THEN position
                WHEN position = :fromIndex THEN :toIndex
                ELSE position + 1
            END
        WHERE playlistId = :playlistId
        """
    )
    fun moveUp(playlistId: String, fromIndex: Int, toIndex: Int)

    fun move(playlistId: String, fromIndex: Int, toIndex: Int) {
        if (fromIndex < toIndex) {
            moveDown(playlistId, fromIndex, toIndex)
        } else if (fromIndex > toIndex) {
            moveUp(playlistId, fromIndex, toIndex)
        }
    }

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        LEFT JOIN event ON song.id = event.songId
        GROUP BY song.id
        ORDER BY COUNT(event.id) DESC, song.totalPlayTime DESC
        LIMIT :limit
        """
    )
    fun quickPicks(limit: Int = 20): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        WHERE inLibrary IS NOT NULL OR totalPlayTime > 0
        ORDER BY totalPlayTime DESC
        LIMIT :limit
        """
    )
    fun forgottenFavorites(limit: Int = 20): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.* FROM event
        JOIN song ON event.songId = song.id
        WHERE event.timestamp > :fromTimeStamp AND event.timestamp <= :toTimeStamp
        GROUP BY song.id
        ORDER BY SUM(event.playTime) DESC
        LIMIT :limit OFFSET :offset
        """
    )
    fun mostPlayedSongs(
        fromTimeStamp: Long,
        limit: Int = 6,
        offset: Int = 0,
        toTimeStamp: Long = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli(),
    ): Flow<List<Song>>

    @Query(
        """
        SELECT song.id, song.title, COALESCE(song.thumbnailUrl, '') AS thumbnailUrl,
               COUNT(event.id) AS songCountListened, SUM(event.playTime) AS timeListened
        FROM event
        JOIN song ON event.songId = song.id
        WHERE event.timestamp > :fromTimeStamp AND event.timestamp <= :toTimeStamp
        GROUP BY song.id
        ORDER BY SUM(event.playTime) DESC
        LIMIT :limit
        """
    )
    fun mostPlayedSongsStats(
        fromTimeStamp: Long,
        limit: Int = 6,
        toTimeStamp: Long = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli(),
    ): Flow<List<SongWithStats>>

    @Transaction
    @Query(
        """
        SELECT artist.*, SUM(event.playTime) AS timeListened FROM event
        JOIN song ON event.songId = song.id
        JOIN song_artist_map ON song.id = song_artist_map.songId
        JOIN artist ON song_artist_map.artistId = artist.id
        WHERE event.timestamp > :fromTimeStamp AND event.timestamp <= :toTimeStamp
        GROUP BY artist.id
        ORDER BY SUM(event.playTime) DESC
        LIMIT :limit
        """
    )
    fun mostPlayedArtists(
        fromTimeStamp: Long,
        limit: Int = 6,
        toTimeStamp: Long = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli(),
    ): Flow<List<Artist>>

    @Transaction
    @Query(
        """
        SELECT album.*, COUNT(event.id) AS songCountListened, SUM(event.playTime) AS timeListened FROM event
        JOIN song ON event.songId = song.id
        JOIN song_album_map ON song.id = song_album_map.songId
        JOIN album ON song_album_map.albumId = album.id
        WHERE event.timestamp > :fromTimeStamp AND event.timestamp <= :toTimeStamp
        GROUP BY album.id
        ORDER BY SUM(event.playTime) DESC
        LIMIT :limit OFFSET :offset
        """
    )
    fun mostPlayedAlbums(
        fromTimeStamp: Long,
        limit: Int = 6,
        offset: Int = 0,
        toTimeStamp: Long = LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli(),
    ): Flow<List<Album>>

    @Query("SELECT artist.*, 0 AS timeListened FROM artist WHERE id = :artistId")
    fun artist(artistId: String): Flow<Artist?>

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               0 AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id AND song.inLibrary IS NOT NULL
        GROUP BY artist.id
        HAVING songCount > 0
        ORDER BY artist.name ASC
        """
    )
    fun artistsInAA(): Flow<List<Artist>>

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               SUM(song.totalPlayTime) AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id AND song.inLibrary IS NOT NULL
        GROUP BY artist.id
        HAVING songCount > 0
        ORDER BY artist.lastUpdateTime ASC
        """
    )
    fun artistsByCreateDateAsc(): Flow<List<Artist>>

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               SUM(song.totalPlayTime) AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id AND song.inLibrary IS NOT NULL
        GROUP BY artist.id
        HAVING songCount > 0
        ORDER BY artist.name ASC
        """
    )
    fun artistsByNameAsc(): Flow<List<Artist>>

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               SUM(song.totalPlayTime) AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id AND song.inLibrary IS NOT NULL
        GROUP BY artist.id
        HAVING songCount > 0
        ORDER BY songCount ASC
        """
    )
    fun artistsBySongCountAsc(): Flow<List<Artist>>

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               SUM(song.totalPlayTime) AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id AND song.inLibrary IS NOT NULL
        GROUP BY artist.id
        HAVING songCount > 0
        ORDER BY timeListened ASC
        """
    )
    fun artistsByPlayTimeAsc(): Flow<List<Artist>>

    fun artists(sortType: ArtistSortType, descending: Boolean): Flow<List<Artist>> =
        when (sortType) {
            ArtistSortType.CREATE_DATE -> artistsByCreateDateAsc()
            ArtistSortType.NAME -> artistsByNameAsc()
            ArtistSortType.SONG_COUNT -> artistsBySongCountAsc()
            ArtistSortType.PLAY_TIME -> artistsByPlayTimeAsc()
        }.map { it.reversed(descending) }

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               SUM(song.totalPlayTime) AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id AND song.inLibrary IS NOT NULL
        WHERE artist.bookmarkedAt IS NOT NULL
        GROUP BY artist.id
        ORDER BY artist.bookmarkedAt ASC
        """
    )
    fun artistsBookmarkedByCreateDateAsc(): Flow<List<Artist>>

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               SUM(song.totalPlayTime) AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id AND song.inLibrary IS NOT NULL
        WHERE artist.bookmarkedAt IS NOT NULL
        GROUP BY artist.id
        ORDER BY artist.name ASC
        """
    )
    fun artistsBookmarkedByNameAsc(): Flow<List<Artist>>

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               SUM(song.totalPlayTime) AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id AND song.inLibrary IS NOT NULL
        WHERE artist.bookmarkedAt IS NOT NULL
        GROUP BY artist.id
        ORDER BY songCount ASC
        """
    )
    fun artistsBookmarkedBySongCountAsc(): Flow<List<Artist>>

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               SUM(song.totalPlayTime) AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id AND song.inLibrary IS NOT NULL
        WHERE artist.bookmarkedAt IS NOT NULL
        GROUP BY artist.id
        ORDER BY timeListened ASC
        """
    )
    fun artistsBookmarkedByPlayTimeAsc(): Flow<List<Artist>>

    fun artistsBookmarked(sortType: ArtistSortType, descending: Boolean): Flow<List<Artist>> =
        when (sortType) {
            ArtistSortType.CREATE_DATE -> artistsBookmarkedByCreateDateAsc()
            ArtistSortType.NAME -> artistsBookmarkedByNameAsc()
            ArtistSortType.SONG_COUNT -> artistsBookmarkedBySongCountAsc()
            ArtistSortType.PLAY_TIME -> artistsBookmarkedByPlayTimeAsc()
        }.map { it.reversed(descending) }

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               SUM(song.totalPlayTime) AS timeListened
        FROM artist
        JOIN song_artist_map ON artist.id = song_artist_map.artistId
        JOIN song ON song_artist_map.songId = song.id
        GROUP BY artist.id
        ORDER BY SUM(song.totalPlayTime) DESC
        """
    )
    fun allArtistsByPlayTime(): Flow<List<Artist>>

    @Query(
        """
        SELECT artist.id, artist.name, artist.thumbnailUrl, artist.channelId,
               COUNT(song.id) AS songCount, artist.lastUpdateTime, artist.bookmarkedAt,
               0 AS timeListened
        FROM artist
        LEFT JOIN song_artist_map ON artist.id = song_artist_map.artistId
        LEFT JOIN song ON song_artist_map.songId = song.id
        WHERE artist.name LIKE '%' || :query || '%'
        GROUP BY artist.id
        LIMIT :previewSize
        """
    )
    fun searchArtists(query: String, previewSize: Int = Int.MAX_VALUE): Flow<List<Artist>>

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        JOIN song_artist_map ON song.id = song_artist_map.songId
        WHERE song_artist_map.artistId = :artistId AND song.inLibrary IS NOT NULL
        ORDER BY song.inLibrary ASC
        """
    )
    fun artistSongsByCreateDateAsc(artistId: String): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        JOIN song_artist_map ON song.id = song_artist_map.songId
        WHERE song_artist_map.artistId = :artistId AND song.inLibrary IS NOT NULL
        ORDER BY song.title ASC
        """
    )
    fun artistSongsByNameAsc(artistId: String): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        JOIN song_artist_map ON song.id = song_artist_map.songId
        WHERE song_artist_map.artistId = :artistId AND song.inLibrary IS NOT NULL
        ORDER BY song.totalPlayTime ASC
        """
    )
    fun artistSongsByPlayTimeAsc(artistId: String): Flow<List<Song>>

    fun artistSongs(
        artistId: String,
        sortType: ArtistSongSortType,
        descending: Boolean,
    ): Flow<List<Song>> =
        when (sortType) {
            ArtistSongSortType.CREATE_DATE -> artistSongsByCreateDateAsc(artistId)
            ArtistSongSortType.NAME -> artistSongsByNameAsc(artistId)
            ArtistSongSortType.PLAY_TIME -> artistSongsByPlayTimeAsc(artistId)
        }.map { it.reversed(descending) }

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        JOIN song_artist_map ON song.id = song_artist_map.songId
        WHERE song_artist_map.artistId = :artistId AND song.inLibrary IS NOT NULL
        ORDER BY song.inLibrary DESC
        LIMIT 3
        """
    )
    fun artistSongsPreview(artistId: String): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        JOIN song_artist_map ON song.id = song_artist_map.songId
        WHERE song_artist_map.artistId = :artistId AND song.inLibrary IS NOT NULL
        ORDER BY song.title ASC
        """
    )
    fun artistSongsInAA(artistId: String): Flow<List<Song>>

    @Transaction
    @Query("SELECT *, 0 AS songCountListened, 0 AS timeListened FROM album WHERE id = :albumId")
    fun album(albumId: String): Flow<Album?>

    @Transaction
    @Query("SELECT * FROM album WHERE id = :albumId")
    fun albumWithSongs(albumId: String): Flow<AlbumWithSongs?>

    @Transaction
    @Query(
        """
        SELECT song.* FROM song
        JOIN song_album_map ON song.id = song_album_map.songId
        WHERE song_album_map.albumId = :albumId
        ORDER BY song_album_map.`index` ASC
        """
    )
    fun albumSongs(albumId: String): Flow<List<Song>>

    @Transaction
    @Query("SELECT *, 0 AS songCountListened, 0 AS timeListened FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY bookmarkedAt ASC")
    fun albumsLikedByCreateDateAsc(): Flow<List<Album>>

    @Transaction
    @Query("SELECT *, 0 AS songCountListened, 0 AS timeListened FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY title ASC")
    fun albumsLikedByNameAsc(): Flow<List<Album>>

    @Transaction
    @Query("SELECT *, 0 AS songCountListened, 0 AS timeListened FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY year ASC")
    fun albumsLikedByYearAsc(): Flow<List<Album>>

    @Transaction
    @Query("SELECT *, 0 AS songCountListened, 0 AS timeListened FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY songCount ASC")
    fun albumsLikedBySongCountAsc(): Flow<List<Album>>

    @Transaction
    @Query("SELECT *, 0 AS songCountListened, 0 AS timeListened FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY duration ASC")
    fun albumsLikedByDurationAsc(): Flow<List<Album>>

    @Transaction
    @Query(
        """
        SELECT album.*, 0 AS songCountListened, COALESCE(SUM(song.totalPlayTime), 0) AS timeListened
        FROM album
        LEFT JOIN song_album_map ON album.id = song_album_map.albumId
        LEFT JOIN song ON song_album_map.songId = song.id
        WHERE album.bookmarkedAt IS NOT NULL
        GROUP BY album.id
        ORDER BY timeListened ASC
        """
    )
    fun albumsLikedByPlayTimeAsc(): Flow<List<Album>>

    @Transaction
    @Query(
        """
        SELECT album.*, 0 AS songCountListened, 0 AS timeListened FROM album
        WHERE EXISTS(SELECT 1 FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL)
        ORDER BY album.lastUpdateTime ASC
        """
    )
    fun albumsByCreateDateAsc(): Flow<List<Album>>

    @Transaction
    @Query(
        """
        SELECT album.*, 0 AS songCountListened, 0 AS timeListened FROM album
        WHERE EXISTS(SELECT 1 FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL)
        ORDER BY album.title ASC
        """
    )
    fun albumsByNameAsc(): Flow<List<Album>>

    @Transaction
    @Query(
        """
        SELECT album.*, 0 AS songCountListened, 0 AS timeListened FROM album
        WHERE EXISTS(SELECT 1 FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL)
        ORDER BY album.year ASC
        """
    )
    fun albumsByYearAsc(): Flow<List<Album>>

    @Transaction
    @Query(
        """
        SELECT album.*, 0 AS songCountListened, 0 AS timeListened FROM album
        WHERE EXISTS(SELECT 1 FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL)
        ORDER BY album.songCount ASC
        """
    )
    fun albumsBySongCountAsc(): Flow<List<Album>>

    @Transaction
    @Query(
        """
        SELECT album.*, 0 AS songCountListened, 0 AS timeListened FROM album
        WHERE EXISTS(SELECT 1 FROM song WHERE song.albumId = album.id AND song.inLibrary IS NOT NULL)
        ORDER BY album.duration ASC
        """
    )
    fun albumsByDurationAsc(): Flow<List<Album>>

    @Transaction
    @Query(
        """
        SELECT album.*, 0 AS songCountListened, COALESCE(SUM(song.totalPlayTime), 0) AS timeListened
        FROM album
        LEFT JOIN song_album_map ON album.id = song_album_map.albumId
        LEFT JOIN song ON song_album_map.songId = song.id
        WHERE EXISTS(SELECT 1 FROM song s2 WHERE s2.albumId = album.id AND s2.inLibrary IS NOT NULL)
        GROUP BY album.id
        ORDER BY timeListened ASC
        """
    )
    fun albumsByPlayTimeAsc(): Flow<List<Album>>

    fun albums(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        when (sortType) {
            AlbumSortType.CREATE_DATE -> albumsByCreateDateAsc()
            AlbumSortType.NAME -> albumsByNameAsc()
            AlbumSortType.ARTIST -> albumsByNameAsc().map { albums ->
                val collator = Collator.getInstance(Locale.getDefault())
                collator.strength = Collator.PRIMARY
                albums.sortedWith(compareBy(collator) { album ->
                    album.artists.joinToString("") { it.name }
                })
            }
            AlbumSortType.YEAR -> albumsByYearAsc()
            AlbumSortType.SONG_COUNT -> albumsBySongCountAsc()
            AlbumSortType.LENGTH -> albumsByDurationAsc()
            AlbumSortType.PLAY_TIME -> albumsByPlayTimeAsc()
        }.map { it.reversed(descending) }

    fun albumsLiked(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        when (sortType) {
            AlbumSortType.CREATE_DATE -> albumsLikedByCreateDateAsc()
            AlbumSortType.NAME -> albumsLikedByNameAsc()
            AlbumSortType.ARTIST -> albumsLikedByNameAsc().map { albums ->
                val collator = Collator.getInstance(Locale.getDefault())
                collator.strength = Collator.PRIMARY
                albums.sortedWith(compareBy(collator) { album ->
                    album.artists.joinToString("") { it.name }
                })
            }
            AlbumSortType.YEAR -> albumsLikedByYearAsc()
            AlbumSortType.SONG_COUNT -> albumsLikedBySongCountAsc()
            AlbumSortType.LENGTH -> albumsLikedByDurationAsc()
            AlbumSortType.PLAY_TIME -> albumsLikedByPlayTimeAsc()
        }.map { it.reversed(descending) }

    @Transaction
    @Query("SELECT *, 0 AS songCountListened, 0 AS timeListened FROM album WHERE bookmarkedAt IS NOT NULL ORDER BY title ASC")
    fun albumsInAA(): Flow<List<Album>>

    @Transaction
    @Query("SELECT *, 0 AS songCountListened, 0 AS timeListened FROM album WHERE title LIKE '%' || :query || '%' LIMIT :previewSize")
    fun searchAlbums(query: String, previewSize: Int = Int.MAX_VALUE): Flow<List<Album>>

    @Transaction
    @Query(
        """
        SELECT *, (SELECT COUNT(*) FROM playlist_song_map WHERE playlistId = playlist.id) AS songCount
        FROM playlist
        WHERE id = :playlistId
        """
    )
    fun playlist(playlistId: String): Flow<Playlist?>

    @Transaction
    @Query(
        """
        SELECT *, (SELECT COUNT(*) FROM playlist_song_map WHERE playlistId = playlist.id) AS songCount
        FROM playlist
        WHERE browseId = :browseId
        """
    )
    fun playlistByBrowseId(browseId: String): Flow<Playlist?>

    @Transaction
    @Query(
        """
        SELECT *, (SELECT COUNT(*) FROM playlist_song_map WHERE playlistId = playlist.id) AS songCount
        FROM playlist
        WHERE bookmarkedAt IS NOT NULL OR isEditable = 1
        ORDER BY createdAt ASC
        """
    )
    fun playlistsByCreateDateAsc(): Flow<List<Playlist>>

    @Transaction
    @Query(
        """
        SELECT *, (SELECT COUNT(*) FROM playlist_song_map WHERE playlistId = playlist.id) AS songCount
        FROM playlist
        WHERE bookmarkedAt IS NOT NULL OR isEditable = 1
        ORDER BY name ASC
        """
    )
    fun playlistsByNameAsc(): Flow<List<Playlist>>

    @Transaction
    @Query(
        """
        SELECT *, (SELECT COUNT(*) FROM playlist_song_map WHERE playlistId = playlist.id) AS songCount
        FROM playlist
        WHERE bookmarkedAt IS NOT NULL OR isEditable = 1
        ORDER BY songCount ASC
        """
    )
    fun playlistsBySongCountAsc(): Flow<List<Playlist>>

    @Transaction
    @Query(
        """
        SELECT *, (SELECT COUNT(*) FROM playlist_song_map WHERE playlistId = playlist.id) AS songCount
        FROM playlist
        WHERE bookmarkedAt IS NOT NULL OR isEditable = 1
        ORDER BY lastUpdateTime ASC
        """
    )
    fun playlistsByLastUpdatedAsc(): Flow<List<Playlist>>

    @Transaction
    @Query(
        """
        SELECT *, (SELECT COUNT(*) FROM playlist_song_map WHERE playlistId = playlist.id) AS songCount
        FROM playlist
        WHERE isEditable = 1
        ORDER BY createdAt ASC
        """
    )
    fun editablePlaylistsByCreateDateAsc(): Flow<List<Playlist>>

    fun playlists(sortType: PlaylistSortType, descending: Boolean): Flow<List<Playlist>> =
        when (sortType) {
            PlaylistSortType.CREATE_DATE -> playlistsByCreateDateAsc()
            PlaylistSortType.NAME -> playlistsByNameAsc()
            PlaylistSortType.SONG_COUNT -> playlistsBySongCountAsc()
            PlaylistSortType.LAST_UPDATED -> playlistsByLastUpdatedAsc()
        }.map { it.reversed(descending) }

    @Transaction
    @Query(
        """
        SELECT *, (SELECT COUNT(*) FROM playlist_song_map WHERE playlistId = playlist.id) AS songCount
        FROM playlist
        WHERE name LIKE '%' || :query || '%'
        LIMIT :previewSize
        """
    )
    fun searchPlaylists(query: String, previewSize: Int = Int.MAX_VALUE): Flow<List<Playlist>>

    @Transaction
    @Query("SELECT * FROM playlist_song_map WHERE playlistId = :playlistId ORDER BY position ASC")
    fun playlistSongs(playlistId: String): Flow<List<PlaylistSong>>

    @Query("SELECT songId FROM playlist_song_map WHERE playlistId = :playlistId AND songId IN (:songs)")
    fun playlistDuplicates(playlistId: String, songs: List<String>): List<String>

    @Query("SELECT MAX(position) FROM playlist_song_map WHERE playlistId = :playlistId")
    fun maxPlaylistSongPosition(playlistId: String): Int?

    @Query("DELETE FROM playlist_song_map WHERE playlistId = :playlistId")
    fun clearPlaylist(playlistId: String)

    @Query("SELECT * FROM format WHERE id = :songId")
    fun format(songId: String?): Flow<FormatEntity?>

    @Query("SELECT * FROM lyrics WHERE id = :songId")
    fun lyrics(songId: String?): Flow<LyricsEntity?>

    @Query("SELECT * FROM search_history ORDER BY id DESC")
    fun searchHistory(): Flow<List<SearchHistory>>

    @Query("SELECT * FROM search_history WHERE query LIKE '%' || :query || '%' ORDER BY id DESC")
    fun searchHistory(query: String): Flow<List<SearchHistory>>

    @Query("DELETE FROM search_history")
    fun clearSearchHistory()

    @Transaction
    @Query("SELECT * FROM event ORDER BY timestamp DESC")
    fun events(): Flow<List<EventWithSong>>

    @Transaction
    @Query("SELECT * FROM event ORDER BY timestamp ASC LIMIT 1")
    fun firstEvent(): Flow<EventWithSong?>

    @Query("DELETE FROM event")
    fun clearListenHistory()

    @Query("UPDATE song SET inLibrary = :inLibrary WHERE id = :songId")
    fun inLibrary(songId: String, inLibrary: LocalDateTime?)

    @Query("UPDATE song SET totalPlayTime = totalPlayTime + :playTime WHERE id = :songId")
    fun incrementTotalPlayTime(songId: String, playTime: Long)

    @Query("SELECT * FROM playCount WHERE song = :songId AND year = :year AND month = :month")
    fun getPlayCount(songId: String, year: Int, month: Int): PlayCountEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(song: SongEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(artist: ArtistEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(album: AlbumEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(playlist: PlaylistEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(map: SongArtistMap): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(map: SongAlbumMap): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(map: AlbumArtistMap): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(map: PlaylistSongMap): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(history: SearchHistory)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(format: FormatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(lyrics: LyricsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(event: Event)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(map: RelatedSongMap)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(setVideoId: SetVideoIdEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(playCount: PlayCountEntity)

    @Upsert
    fun upsert(song: SongEntity)

    @Upsert
    fun upsert(format: FormatEntity)

    @Upsert
    fun upsert(lyrics: LyricsEntity)

    @Update
    fun update(song: SongEntity)

    @Update
    fun update(artist: ArtistEntity)

    @Update
    fun update(album: AlbumEntity)

    @Update
    fun update(playlist: PlaylistEntity)

    @Update
    fun update(map: PlaylistSongMap)

    @Delete
    fun delete(song: SongEntity)

    @Delete
    fun delete(artist: ArtistEntity)

    @Delete
    fun delete(album: AlbumEntity)

    @Delete
    fun delete(playlist: PlaylistEntity)

    @Delete
    fun delete(map: PlaylistSongMap)

    @Delete
    fun delete(history: SearchHistory)

    @Delete
    fun delete(lyrics: LyricsEntity)

    @Delete
    fun delete(event: Event)

    @Transaction
    fun insert(
        mediaMetadata: MediaMetadata,
        block: (SongEntity) -> SongEntity = { it },
    ) {
        val songEntity = block(mediaMetadata.toSongEntity())
        if (insert(songEntity) == -1L) return

        mediaMetadata.album?.let { album ->
            insert(
                AlbumEntity(
                    id = album.id,
                    title = album.title,
                    songCount = 0,
                    duration = 0,
                    thumbnailUrl = mediaMetadata.thumbnailUrl,
                ),
            )
            insert(
                SongAlbumMap(
                    songId = mediaMetadata.id,
                    albumId = album.id,
                    index = 0,
                ),
            )
        }

        mediaMetadata.artists.forEachIndexed { index, artist ->
            val artistId = artist.id ?: artist.name.let {
                ArtistEntity.generateArtistId()
            }
            insert(
                ArtistEntity(
                    id = artistId,
                    name = artist.name,
                ),
            )
            insert(
                SongArtistMap(
                    songId = mediaMetadata.id,
                    artistId = artistId,
                    position = index,
                ),
            )
        }
    }

    @Transaction
    fun insert(albumPage: AlbumPage) {
        insert(
            AlbumEntity(
                id = albumPage.album.browseId,
                playlistId = albumPage.album.playlistId,
                title = albumPage.album.title,
                year = albumPage.album.year,
                thumbnailUrl = albumPage.album.thumbnail,
                songCount = albumPage.songs.size,
                duration = albumPage.songs.sumOf { it.duration ?: 0 },
            ),
        )
        albumPage.album.artists?.forEachIndexed { index, artist ->
            val artistId = artist.id ?: ArtistEntity.generateArtistId()
            insert(
                ArtistEntity(
                    id = artistId,
                    name = artist.name,
                ),
            )
            insert(
                AlbumArtistMap(
                    albumId = albumPage.album.browseId,
                    artistId = artistId,
                    order = index,
                ),
            )
        }
        albumPage.songs.forEachIndexed { index, songItem ->
            insert(songItem.toMediaMetadata())
            insert(
                SongAlbumMap(
                    songId = songItem.id,
                    albumId = albumPage.album.browseId,
                    index = index,
                ),
            )
        }
    }

    @Transaction
    fun update(song: Song, mediaMetadata: MediaMetadata) {
        update(
            song.song.copy(
                title = mediaMetadata.title,
                duration = mediaMetadata.duration,
                thumbnailUrl = mediaMetadata.thumbnailUrl,
                albumId = mediaMetadata.album?.id ?: song.song.albumId,
                albumName = mediaMetadata.album?.title ?: song.song.albumName,
            ),
        )
    }

    @Transaction
    fun update(artist: ArtistEntity, artistPage: ArtistPage) {
        update(
            artist.copy(
                name = artistPage.artist.title,
                thumbnailUrl = artistPage.artist.thumbnail,
                channelId = artistPage.artist.channelId ?: artist.channelId,
                lastUpdateTime = LocalDateTime.now(),
            ),
        )
    }

    @Transaction
    fun update(
        album: AlbumEntity,
        albumPage: AlbumPage,
        artists: List<ArtistEntity>,
    ) {
        update(
            album.copy(
                playlistId = albumPage.album.playlistId,
                title = albumPage.album.title,
                year = albumPage.album.year ?: album.year,
                thumbnailUrl = albumPage.album.thumbnail,
                songCount = albumPage.songs.size,
                duration = albumPage.songs.sumOf { it.duration ?: 0 },
                lastUpdateTime = LocalDateTime.now(),
            ),
        )
        albumPage.songs.forEachIndexed { index, songItem ->
            insert(songItem.toMediaMetadata())
            insert(
                SongAlbumMap(
                    songId = songItem.id,
                    albumId = album.id,
                    index = index,
                ),
            )
        }
    }

    @Transaction
    fun update(playlist: PlaylistEntity, playlistItem: PlaylistItem) {
        update(
            playlist.copy(
                name = playlistItem.title,
                isEditable = playlistItem.isEditable,
                remoteSongCount = playlistItem.songCountText?.let {
                    Regex("""\d+""").find(it)?.value?.toIntOrNull()
                } ?: playlist.remoteSongCount,
                playEndpointParams = playlistItem.playEndpoint?.params ?: playlist.playEndpointParams,
                shuffleEndpointParams = playlistItem.shuffleEndpoint?.params ?: playlist.shuffleEndpointParams,
                radioEndpointParams = playlistItem.radioEndpoint?.params ?: playlist.radioEndpointParams,
                lastUpdateTime = LocalDateTime.now(),
            ),
        )
    }

    @Transaction
    fun addSongToPlaylist(playlist: Playlist, songIds: List<String>) {
        var maxPosition = maxPlaylistSongPosition(playlist.id) ?: -1
        songIds.forEach { songId ->
            insert(
                PlaylistSongMap(
                    playlistId = playlist.id,
                    songId = songId,
                    position = ++maxPosition,
                ),
            )
        }
    }

    fun incrementPlayCount(songId: String) {
        val now = LocalDateTime.now()
        val year = now.year
        val month = now.monthValue
        val existing = getPlayCount(songId, year, month)
        if (existing == null) {
            insert(PlayCountEntity(song = songId, year = year, month = month, count = 1))
        } else {
            insert(PlayCountEntity(song = songId, year = year, month = month, count = existing.count + 1))
        }
    }

    @RawQuery
    fun rawQuery(supportSQLiteQuery: SupportSQLiteQuery): Int

    fun checkpoint() {
        rawQuery("PRAGMA wal_checkpoint(FULL)".toSQLiteQuery())
    }
}
