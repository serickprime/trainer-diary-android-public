package com.serick.trainerdiary.ui.clients

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientPhotoOperationResult
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.domain.model.Client
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClientEditUiState(
    val firstName: String = "",
    val lastName: String = "",
    val birthDateEpochDay: Long? = null,
    val sex: String = "",
    val heightCm: String = "",
    val phone: String = "",
    val messenger: String = "",
    val goal: String = "",
    val photoPath: String? = null,
    val pendingPhotoUri: Uri? = null,
    val removePhotoRequested: Boolean = false,
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val validationMessage: String? = null,
    val photoOperationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val hasUserEdits: Boolean = false,
)

class ClientEditViewModel(
    private val repository: ClientRepository,
    private val clientId: Long,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ClientEditUiState())
    val uiState: StateFlow<ClientEditUiState> = _uiState.asStateFlow()

    private var loadedClient: Client? = null

    init {
        viewModelScope.launch {
            repository.observeClientById(clientId).collect { client ->
                if (client == null) {
                    loadedClient = null
                    _uiState.update { it.copy(isLoading = false, isMissing = true) }
                } else {
                    loadedClient = client
                    _uiState.update { state ->
                        if (state.hasUserEdits) {
                            state.copy(isLoading = false, isMissing = false)
                        } else {
                            state.copy(
                                firstName = client.firstName,
                                lastName = client.lastName,
                                birthDateEpochDay = client.birthDateEpochDay,
                                sex = canonicalClientSex(client.sex.orEmpty()) ?: client.sex.orEmpty(),
                                heightCm = client.heightCm?.toInputText().orEmpty(),
                                phone = client.phone.orEmpty(),
                                messenger = client.messenger.orEmpty(),
                                goal = client.goal.orEmpty(),
                                photoPath = client.photoPath,
                                isLoading = false,
                                isMissing = false,
                            )
                        }
                    }
                }
            }
        }
    }

    fun onFirstNameChanged(value: String) = _uiState.update {
        it.copy(firstName = value, validationMessage = null, hasUserEdits = true)
    }

    fun onLastNameChanged(value: String) = _uiState.update {
        it.copy(lastName = value, validationMessage = null, hasUserEdits = true)
    }

    fun onBirthDateChanged(value: Long?) = _uiState.update { it.copy(birthDateEpochDay = value, hasUserEdits = true) }

    fun onSexChanged(value: String) = _uiState.update { it.copy(sex = value, validationMessage = null, hasUserEdits = true) }

    fun onHeightChanged(value: String) = _uiState.update { it.copy(heightCm = value, validationMessage = null, hasUserEdits = true) }

    fun onPhoneChanged(value: String) = _uiState.update { it.copy(phone = value, hasUserEdits = true) }

    fun onMessengerChanged(value: String) = _uiState.update { it.copy(messenger = value, hasUserEdits = true) }

    fun onGoalChanged(value: String) = _uiState.update { it.copy(goal = value, hasUserEdits = true) }

    fun onPhotoSelected(value: Uri) = _uiState.update {
        it.copy(
            pendingPhotoUri = value,
            removePhotoRequested = false,
            photoOperationMessage = null,
            hasUserEdits = true,
        )
    }

    fun removePhoto() = _uiState.update {
        it.copy(
            pendingPhotoUri = null,
            removePhotoRequested = true,
            photoOperationMessage = null,
            hasUserEdits = true,
        )
    }

    fun save() {
        val current = _uiState.value
        if (current.isSaving || current.isSaved || current.isLoading || current.isMissing) return

        val firstName = current.firstName.trim()
        val lastName = current.lastName.trim()
        if (firstName.isBlank() || lastName.isBlank()) {
            _uiState.update { it.copy(validationMessage = "Заполните имя и фамилию") }
            return
        }
        val sex = canonicalClientSex(current.sex)
        if (sex == null) {
            _uiState.update { it.copy(validationMessage = "\u0412\u044b\u0431\u0435\u0440\u0438\u0442\u0435 \u043f\u043e\u043b") }
            return
        }
        val heightCm = parseOptionalHeightCm(current.heightCm)
        if (!isValidOptionalHeightCm(current.heightCm)) {
            _uiState.update { it.copy(validationMessage = "Введите корректный рост") }
            return
        }

        val existing = loadedClient ?: run {
            _uiState.update { it.copy(isLoading = false, isMissing = true) }
            return
        }
        val updatedClient = existing.copy(
            firstName = firstName,
            lastName = lastName,
            birthDateEpochDay = current.birthDateEpochDay,
            sex = sex,
            heightCm = heightCm,
            phone = current.phone.trim().ifEmpty { null },
            messenger = current.messenger.trim().ifEmpty { null },
            goal = current.goal.trim().ifEmpty { null },
        )
        _uiState.update { it.copy(validationMessage = null, photoOperationMessage = null, isSaving = true) }
        viewModelScope.launch {
            val rowsUpdated = repository.updateClient(updatedClient)
            if (rowsUpdated == 0) {
                _uiState.update { it.copy(isSaving = false, isSaved = false, isMissing = true) }
                return@launch
            }
            val photoResult = when {
                current.pendingPhotoUri != null -> repository.replaceClientPhoto(clientId, current.pendingPhotoUri)
                current.removePhotoRequested -> repository.removeClientPhoto(clientId)
                else -> ClientPhotoOperationResult.SUCCESS
            }
            if (photoResult != ClientPhotoOperationResult.SUCCESS) {
                _uiState.update { it.copy(isSaving = false, isSaved = false, photoOperationMessage = PHOTO_SAVE_FAILED) }
            } else {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isSaved = true,
                        pendingPhotoUri = null,
                        removePhotoRequested = false,
                        photoPath = if (current.removePhotoRequested) null else it.photoPath,
                    )
                }
            }
        }
    }

    private companion object {
        const val PHOTO_SAVE_FAILED = "Не удалось сохранить фотографию"
    }
}

private fun Double.toInputText(): String = toString()
