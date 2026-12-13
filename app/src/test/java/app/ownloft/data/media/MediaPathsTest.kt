package app.ownloft.data.media

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaPathsTest {

    @Test
    fun relativePathIsNormalised() {
        assertEquals("Music/Rock/", MediaPaths.folderPath("Music/Rock/", null))
        assertEquals("Music/Rock/", MediaPaths.folderPath("/Music/Rock", null))
    }

    @Test
    fun absoluteDataPathDropsVolumeAndFileName() {
        assertEquals(
            "Music/Rock/",
            MediaPaths.folderPath(null, "/storage/emulated/0/Music/Rock/faixa.mp3"),
        )
        assertEquals(
            "Download/",
            MediaPaths.folderPath(null, "/storage/1A2B-3C4D/Download/faixa.flac"),
        )
    }

    @Test
    fun relativePathWinsOverData() {
        assertEquals("Podcasts/", MediaPaths.folderPath("Podcasts/", "/storage/emulated/0/Music/a.mp3"))
    }

    @Test
    fun missingPathsGiveEmptyString() {
        assertEquals("", MediaPaths.folderPath(null, null))
        assertEquals("", MediaPaths.folderPath("  ", ""))
    }

    @Test
    fun folderNameIsLastSegment() {
        assertEquals("Rock", MediaPaths.folderName("Music/Rock/"))
        assertEquals("Music", MediaPaths.folderName("Music/"))
        assertEquals("/", MediaPaths.folderName(""))
    }
}
