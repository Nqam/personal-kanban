package com.personalkanban.app.ui.detail

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalkanban.app.data.repository.TaskRepository
import com.personalkanban.app.domain.model.Customer
import com.personalkanban.app.domain.model.Epic
import com.personalkanban.app.domain.model.TaskComment
import com.personalkanban.app.domain.model.TaskItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class TaskDetailUiState(
    val task: TaskItem? = null,
    val comments: List<TaskComment> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val epics: List<Epic> = emptyList()
)

@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val taskId: String = checkNotNull(savedStateHandle["taskId"])

    val uiState: StateFlow<TaskDetailUiState> = combine(
        taskRepository.observeTaskById(taskId),
        taskRepository.observeCommentsForTask(taskId),
        taskRepository.observeCustomers(),
        taskRepository.observeEpics()
    ) { task, comments, customers, epics ->
        TaskDetailUiState(task = task, comments = comments, customers = customers, epics = epics)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskDetailUiState()
    )

    fun saveTask(
        updated: TaskItem,
        pendingComment: String? = null,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                taskRepository.updateTask(updated)
                if (!pendingComment.isNullOrBlank()) {
                    taskRepository.addComment(taskId, pendingComment)
                }
            }
            onDone?.invoke()
        }
    }

    fun addComment(text: String) {
        viewModelScope.launch {
            taskRepository.addComment(taskId, text)
        }
    }

    fun editComment(commentId: String, newText: String) {
        viewModelScope.launch {
            taskRepository.editComment(commentId, newText)
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            taskRepository.deleteComment(commentId)
        }
    }

    fun addAttachment(uri: Uri) {
        viewModelScope.launch {
            taskRepository.addAttachment(taskId, uri)
        }
    }

    fun removeAttachment(attachmentId: String) {
        viewModelScope.launch {
            taskRepository.removeAttachment(taskId, attachmentId)
        }
    }

    fun duplicateTask(onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val copy = taskRepository.duplicateTask(taskId)
            if (copy != null) onCreated(copy.id)
        }
    }

    fun archiveTask(onDone: () -> Unit) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                taskRepository.archiveTask(taskId, true)
            }
            onDone()
        }
    }

    fun deleteTask(onDone: () -> Unit) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                taskRepository.softDeleteTask(taskId)
            }
            onDone()
        }
    }
}
