package com.medical.dosely.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.medical.dosely.data.repository.HomeRepository

class HomeViewModelFactory(
    private val repository: HomeRepository,
    private val profileId: String
): ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        HomeViewModel(repository, profileId) as T
}