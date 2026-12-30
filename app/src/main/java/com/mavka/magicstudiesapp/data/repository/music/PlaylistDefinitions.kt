package com.mavka.magicstudiesapp.data.repository.music

import com.mavka.magicstudiesapp.data.remote.music.PlaylistQuery
import com.mavka.magicstudiesapp.data.storage.music.PlaylistEntity

data class PlaylistDefinition(
    val id: String,
    val name: String,
    val iconKey: String,
    val sortOrder: Int,
    val query: PlaylistQuery
) {
    fun toEntity(): PlaylistEntity {
        return PlaylistEntity(
            id = id,
            name = name,
            iconKey = iconKey,
            sortOrder = sortOrder
        )
    }
}

val PlaylistDefinitions = listOf(
    PlaylistDefinition(
        id = "playlist_1",
        name = "Tavern Ambiance",
        iconKey = "tavern",
        sortOrder = 1,
        query = PlaylistQuery(tags = listOf("lofi"), limit = 30)
    ),
    PlaylistDefinition(
        id = "playlist_2",
        name = "Deep Focus Monastery",
        iconKey = "monastery",
        sortOrder = 2,
        query = PlaylistQuery(tags = listOf("ambient"), limit = 30)
    ),
    PlaylistDefinition(
        id = "playlist_3",
        name = "Forest Study",
        iconKey = "forest",
        sortOrder = 3,
        query = PlaylistQuery(tags = listOf("chillout"), limit = 30)
    ),
    PlaylistDefinition(
        id = "playlist_4",
        name = "Castle Night",
        iconKey = "castle",
        sortOrder = 4,
        query = PlaylistQuery(tags = listOf("piano"), limit = 30)
    )
)
