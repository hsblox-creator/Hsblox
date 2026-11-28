package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NoorRepository
import com.example.model.CircleTopic
import com.example.model.CommunityPost
import com.example.model.FaithCircle
import com.example.model.IslamicGuidanceCatalog
import com.example.model.PostCategory
import com.example.model.PostComment
import com.example.model.PublicProfile
import com.example.model.UiState
import com.example.model.UserBookmark
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NoorViewModel(
    private val repository: NoorRepository,
    val currentUserId: String
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<PostCategory?>(null)
    val selectedCategory: StateFlow<PostCategory?> = _selectedCategory.asStateFlow()

    private val _selectedCircleFilter = MutableStateFlow<String?>(null)
    val selectedCircleFilter: StateFlow<String?> = _selectedCircleFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedPostId = MutableStateFlow<String?>(null)
    val selectedPostId: StateFlow<String?> = _selectedPostId.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    // Local Tasbih session state (synced immediately to Firestore)
    private val _selectedDhikrIndex = MutableStateFlow(0)
    val selectedDhikrIndex: StateFlow<Int> = _selectedDhikrIndex.asStateFlow()

    private val _sessionBeadCount = MutableStateFlow(0)
    val sessionBeadCount: StateFlow<Int> = _sessionBeadCount.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfiles().onFailure { error ->
                Log.w(TAG, "Profile sync warning", error)
            }
        }
    }

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("Failed to load profile")

    val communityPostsState: StateFlow<UiState<List<CommunityPost>>> =
        repository.observeCommunityPosts()
            .toUiState("Failed to load community feed")

    val myPostsState: StateFlow<UiState<List<CommunityPost>>> =
        repository.observeMyPosts(currentUserId)
            .toUiState("Failed to load your reflections")

    val circlesState: StateFlow<UiState<List<FaithCircle>>> =
        repository.observeCircles()
            .toUiState("Failed to load circles")

    val publicProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observePublicProfiles()
            .toUiState("Failed to load members")

    val myAmeens: StateFlow<Set<String>> =
        repository.observeMyAmeens(currentUserId)
            .catch { error ->
                unwrapAndThrowIfPureCancellation(error)
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val myBookmarksState: StateFlow<UiState<List<UserBookmark>>> =
        repository.observeMyBookmarks(currentUserId)
            .toUiState("Failed to load saved reflections")

    val myCircleIds: StateFlow<Set<String>> =
        repository.observeMyMemberships(currentUserId)
            .catch { error ->
                unwrapAndThrowIfPureCancellation(error)
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val activePostCommentsState: StateFlow<UiState<List<PostComment>>> =
        _selectedPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observePostComments(postId)
                    .map<List<PostComment>, UiState<List<PostComment>>> { UiState.Success(it) }
                    .catch { error ->
                        val rootError = unwrapAndThrowIfPureCancellation(error)
                        Log.w(TAG, "Error observing comments", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load replies"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private fun <T> Flow<T>.toUiState(fallbackMessage: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val rootError = unwrapAndThrowIfPureCancellation(error)
                Log.w(TAG, fallbackMessage, rootError)
                emit(UiState.Error(rootError.message ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun unwrapAndThrowIfPureCancellation(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    fun selectCategory(category: PostCategory?) {
        _selectedCategory.value = category
    }

    fun selectCircleFilter(circleId: String?) {
        _selectedCircleFilter.value = circleId
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectPostForDetail(postId: String?) {
        _selectedPostId.value = postId
    }

    fun selectDhikrPhrase(index: Int) {
        if (index in IslamicGuidanceCatalog.dhikrPhrases.indices) {
            _selectedDhikrIndex.value = index
            _sessionBeadCount.value = 0
        }
    }

    fun resetSessionBeads() {
        _sessionBeadCount.value = 0
    }

    fun tapTasbihBead() {
        val phrase = IslamicGuidanceCatalog.dhikrPhrases[_selectedDhikrIndex.value]
        val next = _sessionBeadCount.value + 1
        _sessionBeadCount.value = if (next > phrase.targetRound) 1 else next

        viewModelScope.launch {
            repository.updateDhikrCount(currentUserId, 1L).onFailure { error ->
                _events.tryEmit(error.message ?: "Unable to sync dhikr count")
            }
        }
    }

    fun createPost(
        profile: UserProfile?,
        circle: FaithCircle?,
        category: PostCategory,
        body: String,
        arabicSnippet: String?,
        sourceRef: String?,
        visibility: String,
        onSuccess: () -> Unit
    ) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createPost(
                userId = currentUserId,
                authorName = profile?.displayName ?: "Community Member",
                authorHandle = profile?.handle ?: "member",
                authorAvatarKey = profile?.avatarKey ?: "crescent",
                circleId = circle?.id ?: "general",
                circleName = circle?.name ?: "Ummah Commons",
                category = category,
                body = body,
                arabicSnippet = arabicSnippet,
                sourceRef = sourceRef,
                visibility = visibility
            )
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("Reflection shared with barakah")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: "Could not publish reflection")
            }
        }
    }

    fun updatePost(
        postId: String,
        category: PostCategory,
        body: String,
        arabicSnippet: String?,
        sourceRef: String?,
        visibility: String,
        onSuccess: () -> Unit
    ) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updatePost(
                userId = currentUserId,
                postId = postId,
                category = category,
                body = body,
                arabicSnippet = arabicSnippet,
                sourceRef = sourceRef,
                visibility = visibility
            )
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("Reflection updated")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: "Could not update reflection")
            }
        }
    }

    fun deletePost(postId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deletePost(currentUserId, postId)
            result.onSuccess {
                _events.tryEmit("Reflection deleted")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: "Could not delete reflection")
            }
        }
    }

    fun toggleAmeen(post: CommunityPost) {
        val currentlyAmeened = post.id in myAmeens.value
        viewModelScope.launch {
            repository.toggleAmeen(currentUserId, post, currentlyAmeened).onFailure { error ->
                _events.tryEmit(error.message ?: "Could not update Ameen")
            }
        }
    }

    fun toggleBookmark(post: CommunityPost, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleBookmark(currentUserId, post, currentlyBookmarked)
                .onSuccess {
                    _events.tryEmit(if (currentlyBookmarked) "Removed from saved" else "Saved to your sanctuary")
                }
                .onFailure { error ->
                    _events.tryEmit(error.message ?: "Could not update bookmark")
                }
        }
    }

    fun removeBookmark(postId: String) {
        viewModelScope.launch {
            repository.removeBookmark(currentUserId, postId).onFailure { error ->
                _events.tryEmit(error.message ?: "Could not remove bookmark")
            }
        }
    }

    fun addComment(
        post: CommunityPost,
        profile: UserProfile?,
        body: String,
        onSuccess: () -> Unit
    ) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.addComment(
                userId = currentUserId,
                post = post,
                authorName = profile?.displayName ?: "Community Member",
                authorAvatarKey = profile?.avatarKey ?: "crescent",
                body = body
            )
            _isMutating.value = false
            result.onSuccess {
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: "Could not post reply")
            }
        }
    }

    fun deleteComment(post: CommunityPost, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(currentUserId, post, commentId).onFailure { error ->
                _events.tryEmit(error.message ?: "Could not delete reply")
            }
        }
    }

    fun createCircle(
        name: String,
        arabicSubtitle: String?,
        description: String,
        topic: CircleTopic,
        onSuccess: () -> Unit
    ) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createCircleAndJoin(
                userId = currentUserId,
                name = name,
                arabicSubtitle = arabicSubtitle,
                description = description,
                topic = topic
            )
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("Circle created")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: "Could not create circle")
            }
        }
    }

    fun toggleCircleMembership(circle: FaithCircle) {
        val isMember = circle.id in myCircleIds.value
        viewModelScope.launch {
            repository.toggleCircleMembership(currentUserId, circle, isMember)
                .onSuccess {
                    _events.tryEmit(if (isMember) "Left ${circle.name}" else "Joined ${circle.name}")
                }
                .onFailure { error ->
                    _events.tryEmit(error.message ?: "Could not update circle membership")
                }
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        city: String,
        avatarKey: String,
        dailyGoal: Long,
        onSuccess: () -> Unit
    ) {
        if (_isMutating.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                handle = handle,
                bio = bio,
                city = city,
                avatarKey = avatarKey,
                dailyGoal = dailyGoal
            )
            _isMutating.value = false
            result.onSuccess {
                _events.tryEmit("Profile updated")
                onSuccess()
            }.onFailure { error ->
                _events.tryEmit(error.message ?: "Could not update profile")
            }
        }
    }

    private companion object {
        const val TAG = "NoorViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
