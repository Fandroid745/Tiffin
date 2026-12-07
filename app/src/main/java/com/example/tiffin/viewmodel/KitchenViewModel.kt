package com.example.tiffin.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tiffin.data.model.Kitchen
import com.example.tiffin.data.repository.KitchenRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface KitchenUiState {
    data object Loading : KitchenUiState
    data class Success(val kitchens: List<Kitchen>) : KitchenUiState
    data object Empty : KitchenUiState
    data object Error : KitchenUiState
}

class KitchenViewModel(
    private val repository: KitchenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<KitchenUiState>(KitchenUiState.Loading)
    val uiState: StateFlow<KitchenUiState> = _uiState.asStateFlow()

    init {
        loadKitchens()
    }

    fun loadKitchens() {
        viewModelScope.launch {
            _uiState.value = KitchenUiState.Loading
            val result = repository.getKitchens()
            result.fold(
                onSuccess = { kitchens ->
                    _uiState.value = if (kitchens.isEmpty()) {
                        KitchenUiState.Empty
                    } else {
                        KitchenUiState.Success(kitchens)
                    }
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to load kitchen catalog", error)
                    _uiState.value = KitchenUiState.Error
                }
            )
        }
    }

    companion object {
        private const val TAG = "KitchenViewModel"
    }

    class Factory(private val repository: KitchenRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KitchenViewModel(repository) as T
        }
    }
}
