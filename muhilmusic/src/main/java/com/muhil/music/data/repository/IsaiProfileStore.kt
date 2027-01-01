package com.muhil.music.data.repository

import android.content.Context
import com.muhil.music.domain.model.IsaiProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IsaiProfileStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("isai_user_profiles", Context.MODE_PRIVATE)
    private val states = mutableMapOf<String, MutableStateFlow<IsaiProfile?>>()

    private fun read(uid: String): IsaiProfile? = runCatching {
        val raw = prefs.getString(uid, null) ?: return@runCatching null
        val json = JSONObject(raw)
        fun list(key: String): List<String> {
            val values = json.optJSONArray(key) ?: return emptyList()
            return (0 until values.length()).map { values.getString(it) }
        }
        IsaiProfile(json.optString("firstName"), json.optString("lastName"),
            list("languages").toSet(), list("artists"), list("actors"), json.optBoolean("dataSaver", true))
    }.getOrNull()

    @Synchronized fun observe(uid: String): StateFlow<IsaiProfile?> =
        states.getOrPut(uid) { MutableStateFlow(read(uid)) }

    fun current(uid: String): IsaiProfile? = observe(uid).value

    @Synchronized fun save(uid: String, profile: IsaiProfile) {
        require(uid.isNotBlank() && profile.completed)
        val json = JSONObject().put("firstName", profile.firstName).put("lastName", profile.lastName)
            .put("languages", JSONArray(profile.languages.toList())).put("artists", JSONArray(profile.favoriteArtists))
            .put("actors", JSONArray(profile.favoriteActors)).put("dataSaver", profile.dataSaver)
        prefs.edit().putString(uid, json.toString()).apply()
        states.getOrPut(uid) { MutableStateFlow<IsaiProfile?>(null) }.value = profile
    }
}
