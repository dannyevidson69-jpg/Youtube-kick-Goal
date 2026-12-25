package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GoalDatabase
import com.example.data.local.populateInitialData
import com.example.data.model.VideoType
import com.example.data.repository.GoalRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("GOAL", appName)
  }

  @Test
  fun `seeded videos and live streams have playable urls`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, GoalDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      populateInitialData(db)
      val videos = db.videoDao().getAllVideosFlow().first()
      assertTrue(videos.isNotEmpty())
      assertTrue(videos.all { it.videoUrl.startsWith("https://") && it.thumbnailUrl.startsWith("https://") })

      val streams = db.liveDao().getLiveStreamsFlow().first()
      assertTrue(streams.isNotEmpty())
      assertTrue(streams.all { it.streamUrl.startsWith("https://") && it.thumbnailUrl.startsWith("https://") })

      val repo = GoalRepository(db)
      val uploadedSample = repo.uploadVideo(
        title = "Sample Upload",
        description = "Desc",
        type = VideoType.SHORT,
        category = "Highlights",
        tags = "#goal",
        resolution = "1080p",
        creatorName = "Alex",
        creatorAvatar = ""
      )
      assertTrue(uploadedSample.videoUrl.startsWith("https://"))

      val localUri = "file:///data/user/0/com.aistudio.goalsocial.kzmp/files/goal_videos/clip_1234.mp4"
      val uploadedLocal = repo.uploadVideo(
        title = "Local Clip",
        description = "Desc",
        type = VideoType.VIDEO,
        category = "Soccer",
        tags = "#local",
        resolution = "1080p",
        creatorName = "Alex",
        creatorAvatar = "",
        videoUrl = localUri,
        durationText = "0:42"
      )
      assertEquals(localUri, uploadedLocal.videoUrl)
      assertEquals(localUri, uploadedLocal.thumbnailUrl)
      assertEquals("0:42", uploadedLocal.durationText)
    } finally {
      db.close()
    }
  }
}
