package com.furkancemalcaliskan.alkitab.viewModels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.furkancemalcaliskan.alkitab.db.DatabaseProvider
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class ChapterNavigatorViewModel(private val application: Application) :
    AndroidViewModel(application) {
    val repository get() = DatabaseProvider.getQuranRepository(application)

    val surahs = repository.getAllSurahs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
}
