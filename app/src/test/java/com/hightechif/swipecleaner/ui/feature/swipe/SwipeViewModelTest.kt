package com.hightechif.swipecleaner.ui.feature.swipe

import com.google.common.truth.Truth.assertThat
import com.hightechif.swipecleaner.domain.model.Album
import com.hightechif.swipecleaner.domain.model.MediaImage
import com.hightechif.swipecleaner.domain.use_case.AddToTrashUseCase
import com.hightechif.swipecleaner.domain.use_case.GetAllMediaImagesUseCase
import com.hightechif.swipecleaner.domain.use_case.GetFilteredAlbumsUseCase
import com.hightechif.swipecleaner.domain.use_case.GetShuffledPhotoPoolUseCase
import com.hightechif.swipecleaner.domain.use_case.MarkImageKeptUseCase
import com.hightechif.swipecleaner.util.MainDispatcherRule
import io.mockk.MockKAnnotations
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
@OptIn(ExperimentalCoroutinesApi::class)
class SwipeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @MockK lateinit var getShuffledPhotoPoolUseCase: GetShuffledPhotoPoolUseCase
    @MockK lateinit var markImageKeptUseCase: MarkImageKeptUseCase
    @MockK lateinit var addToTrashUseCase: AddToTrashUseCase
    @MockK lateinit var getMediaImagesUseCase: GetAllMediaImagesUseCase
    @MockK lateinit var getFilteredAlbumsUseCase: GetFilteredAlbumsUseCase

    private lateinit var sut: SwipeViewModel

    @Before
    fun setUp() {
        MockKAnnotations.init(this)
        clearAllMocks()
        stubDefaults()
        sut = buildSut()
    }

    private fun stubDefaults() {
        every { getFilteredAlbumsUseCase(any()) } returns flowOf(emptyList())
        coEvery { getMediaImagesUseCase() } returns emptyList()
        coEvery { getShuffledPhotoPoolUseCase(any()) } returns listOf(
            "content://media/1",
            "content://media/2",
            "content://media/3"
        )
    }

    private fun buildSut() = SwipeViewModel(
        getShuffledPhotoPoolUseCase = getShuffledPhotoPoolUseCase,
        markImageKeptUseCase = markImageKeptUseCase,
        addToTrashUseCase = addToTrashUseCase,
        getMediaImagesUseCase = getMediaImagesUseCase,
        getFilteredAlbumsUseCase = getFilteredAlbumsUseCase
    )

    @Test
    fun `swipeRight increments keptCount when photo is kept`() = runTest {
        // Arrange
        coJustRun { markImageKeptUseCase(any()) }
        advanceUntilIdle()

        // Act
        sut.swipeRight()
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.keptCount).isEqualTo(1)
    }

    @Test
    fun `swipeRight advances currentIndex after keeping photo`() = runTest {
        // Arrange
        coJustRun { markImageKeptUseCase(any()) }
        advanceUntilIdle()

        // Act
        sut.swipeRight()
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.currentIndex).isEqualTo(1)
    }

    @Test
    fun `swipeLeft advances currentIndex after trashing photo`() = runTest {
        // Arrange
        coJustRun { addToTrashUseCase(any()) }
        advanceUntilIdle()

        // Act
        sut.swipeLeft()
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.currentIndex).isEqualTo(1)
    }

    @Test
    fun `swipeLeft calls addToTrashUseCase with correct uri`() = runTest {
        // Arrange
        coJustRun { addToTrashUseCase(any()) }
        advanceUntilIdle()

        // Act
        sut.swipeLeft()
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { addToTrashUseCase("content://media/1") }
    }

    @Test
    fun `onPhotoRestored re-inserts uri at the current position`() = runTest {
        // Arrange
        coJustRun { addToTrashUseCase(any()) }
        advanceUntilIdle()
        sut.swipeLeft()
        advanceUntilIdle()

        // Act
        sut.onPhotoRestored("content://media/1", wasKept = false)

        // Assert
        assertThat(sut.state.value.photoPool[sut.state.value.currentIndex]).isEqualTo("content://media/1")
        assertThat(sut.state.value.sessionSwipeCount).isEqualTo(0)
    }

    @Test
    fun `onPhotoRestored decrements keptCount only when photo was kept`() = runTest {
        // Arrange
        coJustRun { markImageKeptUseCase(any()) }
        advanceUntilIdle()
        sut.swipeRight()
        advanceUntilIdle()

        // Act
        sut.onPhotoRestored("content://media/1", wasKept = true)

        // Assert
        assertThat(sut.state.value.keptCount).isEqualTo(0)
    }

    @Test
    fun `onPhotoRestored keeps keptCount when photo came from trash`() = runTest {
        // Arrange
        coJustRun { markImageKeptUseCase(any()) }
        advanceUntilIdle()
        sut.swipeRight()
        advanceUntilIdle()

        // Act
        sut.onPhotoRestored("content://media/9", wasKept = false)

        // Assert
        assertThat(sut.state.value.keptCount).isEqualTo(1)
    }

    @Test
    fun `onPhotoRestored sets isSessionFinished to false after restoring last photo`() = runTest {
        // Arrange
        coEvery { getShuffledPhotoPoolUseCase(any()) } returns listOf("content://media/solo")
        coJustRun { addToTrashUseCase(any()) }
        sut = buildSut()
        advanceUntilIdle()
        sut.swipeLeft()
        advanceUntilIdle()
        assertThat(sut.state.value.isSessionFinished).isTrue()

        // Act
        sut.onPhotoRestored("content://media/solo", wasKept = false)

        // Assert
        assertThat(sut.state.value.isSessionFinished).isFalse()
    }

    @Test
    fun `onAllKeptPhotosReset reloads pool and returns to swipe tab`() = runTest {
        // Arrange
        advanceUntilIdle()
        sut.setActiveTab(SwipeTab.KEPT)

        // Act
        sut.onAllKeptPhotosReset()
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.activeTab).isEqualTo(SwipeTab.SWIPE)
        coVerify(atLeast = 2) { getShuffledPhotoPoolUseCase(any()) }
    }

    @Test
    fun `milestone dialog shows on the 50th swipe and can be dismissed`() = runTest {
        // Arrange
        coEvery { getShuffledPhotoPoolUseCase(any()) } returns List(60) { "content://media/$it" }
        coJustRun { addToTrashUseCase(any()) }
        sut = buildSut()
        advanceUntilIdle()

        // Act
        repeat(50) {
            sut.swipeLeft()
            advanceUntilIdle()
        }

        // Assert
        assertThat(sut.state.value.showMilestoneDialog).isTrue()
        sut.dismissMilestoneDialog()
        assertThat(sut.state.value.showMilestoneDialog).isFalse()
    }

    @Test
    fun `isSessionFinished is true when all photos have been swiped`() = runTest {
        // Arrange
        coEvery { getShuffledPhotoPoolUseCase(any()) } returns listOf("content://media/only")
        coJustRun { addToTrashUseCase(any()) }
        sut = buildSut()
        advanceUntilIdle()

        // Act
        sut.swipeLeft()
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.isSessionFinished).isTrue()
    }

    @Test
    fun `isLoading is false after photo pool loads`() = runTest {
        // Arrange — stubDefaults already stubs getShuffledPhotoPoolUseCase
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.isLoading).isFalse()
    }

    @Test
    fun `loadPhotoPool marks session finished when pool is empty`() = runTest {
        // Arrange
        coEvery { getShuffledPhotoPoolUseCase(any()) } returns emptyList()

        // Act
        sut = buildSut()
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.isSessionFinished).isTrue()
        assertThat(sut.state.value.isLoading).isFalse()
    }

    @Test
    fun `loadPhotoPool exposes gallery images when every photo is already reviewed`() = runTest {
        // Arrange
        val image = MediaImage(uri = "content://media/1", bucketId = "b1", bucketName = "Camera")
        coEvery { getMediaImagesUseCase() } returns listOf(image)
        coEvery { getShuffledPhotoPoolUseCase(any()) } returns emptyList()

        // Act
        sut = buildSut()
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.photoPool).isEmpty()
        assertThat(sut.state.value.mediaImages).containsExactly(image)
    }

    @Test
    fun `loadPhotoPool stops loading when use case throws`() = runTest {
        // Arrange
        coEvery { getShuffledPhotoPoolUseCase(any()) } throws IllegalStateException("boom")

        // Act
        sut = buildSut()
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.isLoading).isFalse()
        assertThat(sut.state.value.photoPool).isEmpty()
    }

    @Test
    fun `selectAlbum reloads pool for the chosen album id`() = runTest {
        // Arrange
        advanceUntilIdle()
        val album = Album(id = "b1", name = "Camera", coverPhotoUri = "c", photoCount = 3)

        // Act
        sut.selectAlbum(album)
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.selectedAlbum).isEqualTo(album)
        coVerify { getShuffledPhotoPoolUseCase("b1") }
    }

    @Test
    fun `swipeLeft does not advance when use case throws`() = runTest {
        // Arrange
        coEvery { addToTrashUseCase(any()) } throws IllegalStateException("boom")
        advanceUntilIdle()

        // Act
        sut.swipeLeft()
        advanceUntilIdle()

        // Assert
        assertThat(sut.state.value.currentIndex).isEqualTo(0)
    }

    @Test
    fun `swipeRight does nothing when pool is exhausted`() = runTest {
        // Arrange
        coEvery { getShuffledPhotoPoolUseCase(any()) } returns emptyList()
        sut = buildSut()
        advanceUntilIdle()

        // Act
        sut.swipeRight()
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { markImageKeptUseCase(any()) }
        assertThat(sut.state.value.keptCount).isEqualTo(0)
    }

    @Test
    fun `swipeRight returns photo to deck when use case throws`() = runTest {
        // Arrange
        coEvery { markImageKeptUseCase(any()) } throws IllegalStateException("boom")
        advanceUntilIdle()

        // Act
        sut.swipeRight()
        advanceUntilIdle()

        // Assert
        val state = sut.state.value
        assertThat(state.photoPool[state.currentIndex]).isEqualTo("content://media/1")
        assertThat(state.keptCount).isEqualTo(0)
    }

    @Test
    fun `swipeLeft reviews the next photo when previous swipe is still saving`() = runTest {
        // Arrange
        coEvery { markImageKeptUseCase(any()) } coAnswers { delay(SAVE_DELAY_MILLIS) }
        coEvery { addToTrashUseCase(any()) } coAnswers { delay(SAVE_DELAY_MILLIS) }
        advanceUntilIdle()

        // Act
        sut.swipeRight()
        sut.swipeLeft()
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 1) { markImageKeptUseCase("content://media/1") }
        coVerify(exactly = 1) { addToTrashUseCase("content://media/2") }
        assertThat(sut.state.value.currentIndex).isEqualTo(2)
    }

    @Test
    fun `onPhotoRestored moves photo instead of duplicating it when it was reviewed this session`() = runTest {
        // Arrange
        coJustRun { markImageKeptUseCase(any()) }
        advanceUntilIdle()
        sut.swipeRight()
        sut.swipeRight()
        advanceUntilIdle()

        // Act
        sut.onPhotoRestored("content://media/1", wasKept = true)

        // Assert
        val state = sut.state.value
        assertThat(state.photoPool)
            .containsExactly("content://media/2", "content://media/1", "content://media/3").inOrder()
        assertThat(state.currentIndex).isEqualTo(1)
        assertThat(state.keptCount).isEqualTo(1)
        assertThat(state.sessionSwipeCount).isEqualTo(1)
    }

    @Test
    fun `onPhotoRestored keeps session counts when photo was reviewed in an earlier session`() = runTest {
        // Arrange
        coJustRun { markImageKeptUseCase(any()) }
        advanceUntilIdle()
        sut.swipeRight()
        advanceUntilIdle()

        // Act
        sut.onPhotoRestored("content://media/9", wasKept = true)

        // Assert
        val state = sut.state.value
        assertThat(state.photoPool[state.currentIndex]).isEqualTo("content://media/9")
        assertThat(state.keptCount).isEqualTo(1)
        assertThat(state.sessionSwipeCount).isEqualTo(1)
    }

    private companion object {
        const val SAVE_DELAY_MILLIS = 5L
    }
}
