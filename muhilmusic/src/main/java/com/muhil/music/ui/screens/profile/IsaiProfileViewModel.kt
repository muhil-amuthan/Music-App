package com.muhil.music.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.muhil.music.data.repository.AuthRepository
import com.muhil.music.data.repository.IsaiProfileStore
import com.muhil.music.domain.model.IsaiProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import javax.inject.Inject

data class AccountProfile(val uid: String?, val profile: IsaiProfile?)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class IsaiProfileViewModel @Inject constructor(
    private val auth: AuthRepository, private val store: IsaiProfileStore
) : ViewModel() {
    val state: StateFlow<AccountProfile> = auth.authState.flatMapLatest { user ->
        if (user == null) flowOf(AccountProfile(null, null))
        else store.observe(user.uid).map { AccountProfile(user.uid, it) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly,
        AccountProfile(auth.currentUser?.uid, auth.currentUser?.uid?.let(store::current)))

    fun save(profile: IsaiProfile) {
        auth.currentUser?.uid?.let { uid -> if (profile.completed) store.save(uid, profile) }
    }
}
