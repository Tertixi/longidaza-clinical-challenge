package com.example.longidazaquiz.game

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class WorldGameViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = application.getSharedPreferences("longidaza_world_v1", Context.MODE_PRIVATE)
    private val world = IsoGameWorld(
        startingShards = preferences.getInt("shards", 0),
        startingExperience = preferences.getInt("experience", 0),
        startingLevel = preferences.getInt("level", 1),
        startingDefeated = preferences.getInt("defeated", 0)
    )

    private val _snapshot = MutableStateFlow(world.snapshot())
    val snapshot = _snapshot.asStateFlow()
    private var lastPersistedShards = _snapshot.value.knowledgeShards
    private var lastPersistedExperience = _snapshot.value.experience
    private var lastPersistedLevel = _snapshot.value.level
    private var lastPersistedDefeated = _snapshot.value.mobsDefeated

    fun frame(deltaSeconds: Float) {
        val next = world.update(deltaSeconds)
        _snapshot.value = next
        if (
            next.knowledgeShards != lastPersistedShards ||
            next.experience != lastPersistedExperience ||
            next.level != lastPersistedLevel ||
            next.mobsDefeated != lastPersistedDefeated
        ) {
            preferences.edit()
                .putInt("shards", next.knowledgeShards)
                .putInt("experience", next.experience)
                .putInt("level", next.level)
                .putInt("defeated", next.mobsDefeated)
                .apply()
            lastPersistedShards = next.knowledgeShards
            lastPersistedExperience = next.experience
            lastPersistedLevel = next.level
            lastPersistedDefeated = next.mobsDefeated
        }
    }

    fun moveTo(x: Float, y: Float) {
        world.moveTo(x, y)
        _snapshot.value = world.snapshot()
    }

    fun resetWorld() {
        world.reset()
        _snapshot.value = world.snapshot()
        preferences.edit().clear().apply()
    }
}
