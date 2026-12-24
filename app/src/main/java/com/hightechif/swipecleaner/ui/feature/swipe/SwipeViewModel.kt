package com.hightechif.swipecleaner.ui.feature.swipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hightechif.swipecleaner.domain.model.Album
import com.hightechif.swipecleaner.domain.use_case.AddToTrashUseCase
import com.hightechif.swipecleaner.domain.use_case.GetAllMediaImagesUseCase
import com.hightechif.swipecleaner.domain.use_case.GetFilteredAlbumsUseCase
import com.hightechif.swipecleaner.domain.use_case.GetShuffledPhotoPoolUseCase
import com.hightechif.swipecleaner.domain.use_case.MarkImageKeptUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

class SwipeViewModel(
    private val getShuffledPhotoPoolUseCase: GetShuffledPhotoPoolUseCase,
    private val markImageKeptUseCase: MarkImageKeptUseCase,
    private val addToTrashUseCase: AddToTrashUseCase,
    private val getMediaImagesUseCase: GetAllMediaImagesUseCase,
    private val getFilteredAlbumsUseCase: GetFilteredAlbumsUseCase
) : ViewModel() {

    companion object {
        private const val MILESTONE_CHECKPOINT_NUMBER = 50
    }

    private val _state = MutableStateFlow(SwipeScreenState())
    val state: StateFlow<SwipeScreenState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            getFilteredAlbumsUseCase(_state.map { it.mediaImages }).collect { albums ->
                _state.update { it.copy(albums = albums) }
            }
        }
        loadPhotoPool()
    }

    fun loadPhotoPool() {
        _state.update { it.copy(isLoading = true, isSessionFinished = false) }
        viewModelScope.launch {
            try {
                val images = getMediaImagesUseCase()
                val pool = getShuffledPhotoPoolUseCase(_state.value.selectedAlbum?.id)
                _state.update { state ->
                    state.copy(
                        mediaImages = images,
                        photoPool = pool,
                        currentIndex = 0,
                        keptCount = 0,
                        sessionSwipeCount = 0,
                        showMilestoneDialog = false,
                        isLoading = false,
                        isSessionFinished = pool.isEmpty()
                    )
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to load photo pool")
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun selectAlbum(album: Album?) {
        _state.update { it.copy(selectedAlbum = album) }
        loadPhotoPool()
    }

    fun loadMediaImages() {
        viewModelScope.launch {
            try {
                val images = getMediaImagesUseCase()
                _state.update { it.copy(mediaImages = images) }
            } catch (e: Exception) {
                Timber.e(e, "Failed to load media images")
            }
        }
    }

    fun swipeRight() = reviewCurrentPhoto(isKept = true) { markImageKeptUseCase(it) }

    fun swipeLeft() = reviewCurrentPhoto(isKept = false) { addToTrashUseCase(it) }

    /**
     * Puts a photo that was restored from the trash or kept list back into the deck,
     * at the current position, so it is reviewed again.
     */
    fun onPhotoRestored(uri: String, wasKept: Boolean) {
        _state.update { state ->
            val wasReviewedThisSession = state.photoPool.indexOf(uri) in 0 until state.currentIndex
            val reviewedCount = if (wasReviewedThisSession) 1 else 0
            val index = state.currentIndex - reviewedCount
            val otherPhotos = state.photoPool - uri
            state.copy(
                photoPool = otherPhotos.take(index) + uri + otherPhotos.drop(index),
                currentIndex = index,
                keptCount = if (wasKept) state.keptCount - reviewedCount else state.keptCount,
                sessionSwipeCount = state.sessionSwipeCount - reviewedCount,
                isSessionFinished = false
            )
        }
    }

    fun onAllKeptPhotosReset() {
        loadPhotoPool()
        _state.update { it.copy(activeTab = SwipeTab.SWIPE) }
    }

    fun setActiveTab(tab: SwipeTab) {
        _state.update { it.copy(activeTab = tab) }
    }

    fun dismissMilestoneDialog() {
        _state.update { it.copy(showMilestoneDialog = false) }
    }

    // Advances before saving, so a swipe made during the save reviews the next photo.
    private fun reviewCurrentPhoto(isKept: Boolean, save: suspend (String) -> Unit) {
        val state = _state.value
        val uri = state.photoPool.getOrNull(state.currentIndex) ?: return
        _state.update { it.advanced(isKept) }
        viewModelScope.launch {
            try {
                save(uri)
            } catch (e: Exception) {
                Timber.e(e, "Failed to save swipe")
                onPhotoRestored(uri, wasKept = isKept)
            }
        }
    }

    private fun SwipeScreenState.advanced(isKept: Boolean): SwipeScreenState {
        val nextIndex = currentIndex + 1
        val newSwipeCount = sessionSwipeCount + 1
        return copy(
            currentIndex = nextIndex,
            keptCount = if (isKept) keptCount + 1 else keptCount,
            sessionSwipeCount = newSwipeCount,
            showMilestoneDialog = newSwipeCount % MILESTONE_CHECKPOINT_NUMBER == 0,
            isSessionFinished = nextIndex >= photoPool.size
        )
    }
}
