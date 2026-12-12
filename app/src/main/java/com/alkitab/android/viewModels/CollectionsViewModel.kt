package com.alkitab.android.viewModels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.alkitab.android.db.DatabaseProvider
import com.alkitab.android.db.entities.user.CollectionEntity
import com.alkitab.android.db.entities.user.CollectionItemEntity
import com.alkitab.android.db.entities.user.CollectionWithCount
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CollectionsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = DatabaseProvider.getUserRepository(application)
    private val collectionItemFlows = mutableMapOf<Long, Flow<PagingData<CollectionItemEntity>>>()


    val allCollections = collections("")

    fun collections(query: String): Flow<PagingData<CollectionWithCount>> = repo.getCollectionsPaginated(query)

    fun observeCollection(id: Long) = repo.observeCollection(id)

    fun collectionItems(id: Long) = collectionItemFlows.getOrPut(id) {
        repo.getCollectionItems(id).cachedIn(viewModelScope)
    }

    fun addCollection(collection: CollectionEntity) {
        viewModelScope.launch { repo.addCollection(collection) }
    }

    fun updateCollection(collection: CollectionEntity) {
        viewModelScope.launch { repo.updateCollection(collection) }
    }

    suspend fun deleteCollection(id: Long) {
        withContext(NonCancellable) { repo.deleteCollection(id) }
    }

    fun updateItemNote(itemId: Long, note: String?) {
        viewModelScope.launch { repo.updateItemNote(itemId, note) }
    }

    fun removeItem(itemId: Long) {
        viewModelScope.launch { repo.removeItem(itemId) }
    }
}
