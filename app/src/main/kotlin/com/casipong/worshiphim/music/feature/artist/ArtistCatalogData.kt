package com.casipong.worshiphim.music.feature.artist

import com.casipong.worshiphim.music.core.domain.model.ArtistAlbumItem
import com.casipong.worshiphim.music.core.domain.model.ArtistProfileData
import com.casipong.worshiphim.music.core.domain.model.ArtistSongItem
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

object ArtistCatalogData {
    private const val HERO_VICTORY =
        "https://lh3.googleusercontent.com/aida/ALJJyrDdCa_Mh-8l-3x8B8GFw1TlI_2atu9zZfD40_PWaAHyUP8VLNTuwujSIdeBLI-BhNUFjutil4dFnJV44yyOf9gCNn0fi0S0IhAK6veHrNXVVwNPjdwpAHbyiGgR3A3A1_i0P2JP-8QeB5A2zFvwyjvdCi1EAK8diBndQKPx2QqvyV4Txu2wHlSTZfEKvEtRuEvFRkjrwV4rv1u1WhBZLjGSzaZ8Y9Wa01sg3LDDmjITZTzzR_Cqz-JXxw"
    private const val ART_SPOTLIGHT =
        "https://lh3.googleusercontent.com/aida/ALJJyrDyD2JZZVgZP2WrARTEOwCypre9akFYRQ44W4NXWqnioYivkoBBdHQmC9JrBtUJOOwGO8lHw5epLn41kTly99YZLKBtEO2bMD5XrgZa0NyXKxFgXJ4SQ4-35knDaPAZ9NyGGDP-7ub_k9GDLbfoo7XDwSTlgmGy7cEvw_A6sOFU1eMf0YJ3tphA5p8POFu1hhYvG3KsYQzOlPfa2r6XI8M31XZT1jc59WqaZJuqxIIeLvQ0f_zYOXIV5guPFS1SeA-Y"
    private const val ART_HYMN =
        "https://lh3.googleusercontent.com/aida/ALJJyrDW3xiLYC6E4JrxpIQWyWJBvCcyZZUbWQVj5PTNHeLLbyOSVs3VsCyZ0QUXeIo17ltAXXqLIpRJvTdjZSJMDZFrqCG1TIOQqATTqR3jT1uk99zmVDd2jxYxSW-Vl8mtPdNm6COwuLN4lKxIKu_WsPqP5tthR9NkLz9PLqsQ5nXmUX6ETyP2CWhbHJGOCgJGOWMuFZD-l9dBYm3s82b_K6OfmvqOPOAhU7V62rMEgqzLGu6ybkZDAOqWDrFXvsE"

    fun profileForMinistry(ministry: WorshipMinistry): ArtistProfileData = ArtistProfileData(
        name = ministry.name,
        monthlyListeners = ministry.name,
        heroImageUrl = if (ministry.id == "min-victory") HERO_VICTORY else ministry.avatarUrl,
        popularSongs = emptyList(),
        albums = emptyList()
    )
}
