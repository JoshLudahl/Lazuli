package com.softklass.lazuli.ui.detail

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.softklass.lazuli.data.device.ReminderScheduler
import com.softklass.lazuli.data.models.Item
import com.softklass.lazuli.data.models.SortOption
import com.softklass.lazuli.data.repository.ItemRepository
import com.softklass.lazuli.data.repository.ParentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@HiltViewModel
class ListDetailViewModel
    @Inject
    constructor(
        private val itemRepository: ItemRepository,
        parentRepository: ParentRepository,
        savedStateHandle: SavedStateHandle,
        @ApplicationContext private val appContext: Context,
        private val sortPreferences: com.softklass.lazuli.data.preferences.SortPreferences,
    ) : ViewModel() {
        private val listId: Int = checkNotNull(savedStateHandle["id"])

        private val _sorted =
            sortPreferences.sortOptionPreference.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = SortOption.CREATED,
            )
        val sorted: StateFlow<SortOption>
            get() = _sorted

        private val _listItems = itemRepository.getAllItems(listId)
        val listItems: StateFlow<List<Item?>> =
            _listItems.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

        // Loading indicator flips to false after first DB emission
        private val _isLoading = MutableStateFlow(true)
        val isLoading: StateFlow<Boolean> = _isLoading

        init {
            viewModelScope.launch {
                // Initialize loading state once first DB emission arrives
                _listItems.first()
                _isLoading.value = false
            }
            // Load persisted sort option: set initial value eagerly, then collect updates
        }

        private val _parent = parentRepository.getParentItem(listId)
        val parent =
            _parent.shareIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                replay = 1,
            )

        fun addListItem(
            item: String,
            parentId: Int,
        ) {
            viewModelScope.launch {
                itemRepository.addItem(Item(content = item, parent = parentId))
            }
        }

        fun removeItem(item: Item) {
            viewModelScope.launch {
                // Cancel any scheduled reminder for this item before deleting
                ReminderScheduler.cancelReminder(appContext, item.id)
                itemRepository.removeItem(item)
            }
        }

        fun restoreItem(item: Item) {
            viewModelScope.launch {
                itemRepository.addItem(item)
                val reminderAt = item.reminderAt
                if (reminderAt != null && reminderAt > System.currentTimeMillis()) {
                    ReminderScheduler.scheduleReminder(
                        appContext,
                        item.id,
                        item.content,
                        reminderAt,
                    )
                }
            }
        }

        fun clearList(parentId: Int) {
            viewModelScope.launch {
                // Cancel reminders for all items in this list before deleting them
                listItems.value.filterNotNull().forEach { item ->
                    ReminderScheduler.cancelReminder(appContext, item.id)
                }
                itemRepository.deleteByParent(parentId)
            }
        }

        fun sortByOption(sortOption: SortOption) {
            // _sorted.value = sortOption
            viewModelScope.launch {
                try {
                    sortPreferences.setSortOption(sortOption)
                } catch (_: Exception) {
                    // Ignore persistence errors; UI remains updated
                }
            }
        }

        // OCR processing
        private val textRecognizer: TextRecognizer by lazy {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        }

        private val _processingImage = MutableStateFlow(false)
        val processingImage: StateFlow<Boolean> = _processingImage

        /**
         * Process the captured image using ML Kit Text Recognition
         * and add each line as a separate item to the list
         */
        suspend fun processImageForOcr(bitmap: Bitmap) {
            _processingImage.value = true
            try {
                val image = InputImage.fromBitmap(bitmap, 0)
                val result = textRecognizer.process(image).await()

                val textLines = result.textBlocks.flatMap { it.lines }

                // Add each line as a separate item
                textLines.forEach { line ->
                    val text = line.text.trim()
                    if (text.isNotEmpty()) {
                        addListItem(text, listId)
                    }
                }
            } catch (e: Exception) {
                Log.e("ListDetailViewModel", "Error processing image: ${e.message}", e)
            } finally {
                _processingImage.value = false
            }
        }
    }
