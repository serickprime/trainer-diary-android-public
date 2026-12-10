package com.serick.trainerdiary.ui.clients

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.serick.trainerdiary.data.repository.ClientPhotoOperationResult
import com.serick.trainerdiary.data.repository.ClientRepository
import com.serick.trainerdiary.domain.model.Client
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ClientCreateUiState(
    val firstName: String = "",
    val lastName: String = "",
    val birthDateEpochDay: Long? = null,
    val sex: String = "",
    val heightCm: String = "",
    val phone: String = "",
    val messenger: String = "",
    val goal: String = "",
    val pendingPhotoUri: Uri? = null,
    val validationMessage: String? = null,
    val photoOperationMessage: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ClientCreateUiState) return false
        return firstName == other.firstName &&
            lastName == other.lastName &&
            birthDateEpochDay == other.birthDateEpochDay &&
            sex == other.sex &&
            heightCm == other.heightCm &&
            phone == other.phone &&
            messenger == other.messenger &&
            goal == other.goal &&
            pendingPhotoUri?.toString() == other.pendingPhotoUri?.toString() &&
            validationMessage == other.validationMessage &&
            photoOperationMessage == other.photoOperationMessage &&
            isSaving == other.isSaving &&
            isSaved == other.isSaved
    }

    override fun hashCode(): Int {
        var result = firstName.hashCode()
        result = 31 * result + lastName.hashCode()
        result = 31 * result + (birthDateEpochDay?.hashCode() ?: 0)
        result = 31 * result + sex.hashCode()
        result = 31 * result + heightCm.hashCode()
        result = 31 * result + phone.hashCode()
        result = 31 * result + messenger.hashCode()
        result = 31 * result + goal.hashCode()
        result = 31 * result + (pendingPhotoUri?.toString()?.hashCode() ?: 0)
        result = 31 * result + (validationMessage?.hashCode() ?: 0)
        result = 31 * result + (photoOperationMessage?.hashCode() ?: 0)
        result = 31 * result + isSaving.hashCode()
        result = 31 * result + isSaved.hashCode()
        return result
    }
}

class ClientCreateViewModel(
    private val repository: ClientRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ClientCreateUiState())
    val uiState: StateFlow<ClientCreateUiState> = _uiState.asStateFlow()

    fun onFirstNameChanged(value: String) = _uiState.update {
        it.copy(firstName = value, validationMessage = null)
    }

    fun onLastNameChanged(value: String) = _uiState.update {
        it.copy(lastName = value, validationMessage = null)
    }

    fun onBirthDateChanged(value: Long?) = _uiState.update { it.copy(birthDateEpochDay = value) }

    fun onSexChanged(value: String) = _uiState.update { it.copy(sex = value, validationMessage = null) }

    fun onHeightChanged(value: String) = _uiState.update { it.copy(heightCm = value, validationMessage = null) }

    fun onPhoneChanged(value: String) = _uiState.update { it.copy(phone = value) }

    fun onMessengerChanged(value: String) = _uiState.update { it.copy(messenger = value) }

    fun onGoalChanged(value: String) = _uiState.update { it.copy(goal = value) }

    fun onPhotoSelected(value: Uri) = _uiState.update {
        it.copy(pendingPhotoUri = value, photoOperationMessage = null)
    }

    fun removePendingPhoto() = _uiState.update {
        it.copy(pendingPhotoUri = null, photoOperationMessage = null)
    }

    fun save() {
        val current = _uiState.value
        val firstName = current.firstName.trim()
        val lastName = current.lastName.trim()

        if (firstName.isBlank() || lastName.isBlank()) {
            _uiState.update { it.copy(validationMessage = "\u0417\u0430\u043f\u043e\u043b\u043d\u0438\u0442\u0435 \u0438\u043c\u044f \u0438 \u0444\u0430\u043c\u0438\u043b\u0438\u044e") }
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
        if (current.isSaving || current.isSaved) return

        val client = Client(
            firstName = firstName,
            lastName = lastName,
            birthDateEpochDay = current.birthDateEpochDay,
            sex = sex,
            heightCm = heightCm,
            phone = current.phone.trim().ifEmpty { null },
            messenger = current.messenger.trim().ifEmpty { null },
            goal = current.goal.trim().ifEmpty { null },
        )
        viewModelScope.launch {
            _uiState.update { it.copy(validationMessage = null, photoOperationMessage = null, isSaving = true) }
            var createdClient: Client? = null
            try {
                val createdId = repository.createClient(client)
                createdClient = client.copy(id = createdId)
                val photoUri = current.pendingPhotoUri
                if (photoUri != null && repository.replaceClientPhoto(createdId, photoUri) != ClientPhotoOperationResult.SUCCESS) {
                    rollbackCreatedClient(createdClient)
                    _uiState.update { it.copy(isSaving = false, photoOperationMessage = PHOTO_SAVE_FAILED) }
                } else {
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
            } catch (error: CancellationException) {
                createdClient?.let { created ->
                    withContext(NonCancellable) { rollbackCreatedClient(created) }
                }
                throw error
            } catch (_: Exception) {
                createdClient?.let { created -> rollbackCreatedClient(created) }
                _uiState.update { it.copy(isSaving = false, photoOperationMessage = PHOTO_SAVE_FAILED) }
            }
        }
    }

    private suspend fun rollbackCreatedClient(client: Client) {
        runCatching { repository.deleteClient(client) }
    }

    private companion object {
        const val PHOTO_SAVE_FAILED = "Не удалось сохранить клиента и фотографию"
    }
}
