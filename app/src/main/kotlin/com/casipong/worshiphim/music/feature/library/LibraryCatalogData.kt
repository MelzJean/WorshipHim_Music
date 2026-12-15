package com.casipong.worshiphim.music.feature.library

import com.casipong.worshiphim.music.core.domain.model.LibraryCollectionItem
import com.casipong.worshiphim.music.core.domain.model.LibraryFilter
import com.casipong.worshiphim.music.core.domain.model.QueueEntry
import com.casipong.worshiphim.music.feature.home.HomeCatalogData

object LibraryCatalogData {
    val savedPlaylists: List<LibraryCollectionItem> = listOf(
        LibraryCollectionItem(
            id = "pl-sunday-morning",
            title = "Sunday Morning Setlist",
            subtitle = "Playlist • 18 songs",
            artworkUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDyD2JZZVgZP2WrARTEOwCypre9akFYRQ44W4NXWqnioYivkoBBdHQmC9JrBtUJOOwGO8lHw5epLn41kTly99YZLKBtEO2bMD5XrgZa0NyXKxFgXJ4SQ4-35knDaPAZ9NyGGDP-7ub_k9GDLbfoo7XDwSTlgmGy7cEvw_A6sOFU1eMf0YJ3tphA5p8POFu1hhYvG3KsYQzOlPfa2r6XI8M31XZT1jc59WqaZJuqxIIeLvQ0f_zYOXIV5guPFS1SeA-Y",
            isDownloaded = true,
            filterCategory = LibraryFilter.PLAYLISTS,
            accentHue = 0xFF7C5CFF
        ),
        LibraryCollectionItem(
            id = "pl-quiet-time",
            title = "Quiet Time & Soaking",
            subtitle = "Playlist • 24 songs",
            artworkUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDW3xiLYC6E4JrxpIQWyWJBvCcyZZUbWQVj5PTNHeLLbyOSVs3VsCyZ0QUXeIo17ltAXXqLIpRJvTdjZSJMDZFrqCG1TIOQqATTqR3jT1uk99zmVDd2jxYxSW-Vl8mtPdNm6COwuLN4lKxIKu_WsPqP5tthR9NkLz9PLqsQ5nXmUX6ETyP2CWhbHJGOCgJGOWMuFZD-l9dBYm3s82b_K6OfmvqOPOAhU7V62rMEgqzLGu6ybkZDAOqWDrFXvsE",
            isDownloaded = false,
            filterCategory = LibraryFilter.PLAYLISTS,
            accentHue = 0xFF4F46E5
        ),
        LibraryCollectionItem(
            id = "pl-classic-hymns",
            title = "Classic Hymns Collection",
            subtitle = "Album • Maranatha! Singers",
            artworkUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDjF6fwkrdLBLLyhwTVwCPVwj8eqUhYiqILMoRkJn2QMmfSKqiJ_q8XQamnNxenTBOr5e4EyMbTQlBME_laa15F6pS0UOBysA-ESmTMzBcigMZXv9ZRrqCd-mDJlQ_Uv9LauKLlY3MRZNjUcHSx7NvNURhmSyoGm21aCW4FHj0fzurpLD97kA7qfNTkaTwMUKG15eq2SJcjdP6Tkim8etVt5fPwwiRA4p8CA2Q7ygcQFxJhVoQ2tEWsEPaT880G",
            isDownloaded = true,
            filterCategory = LibraryFilter.ARTISTS,
            accentHue = 0xFFFABC45
        ),
        LibraryCollectionItem(
            id = "pl-acoustic-devotion",
            title = "Acoustic Devotion",
            subtitle = "Playlist • 15 songs",
            artworkUrl = "https://lh3.googleusercontent.com/aida/ALJJyrAPLWTBAgdkRMJ_deEtJSIen68LSf-4S9XidyyANXP1MwWLXdR5vpxlJ5p8xZnFahyWB_fXHVzK6B6DiWO5o_1fzthVBTuOHGZ7Iv5TPrGxh0L7nU9xIOdg0RERBQ-LzYDaxriWKQlD4SVY-fdf81sFCbX3YBvH3syIxnXv0aF3Eoi7QE_aSKc7UH1OtELAan1LAeHBorhcYA0JNJrJDz_dpeTumuYEkAZAFPjtEp3ueZpDJEl3F3w7HtXrQw",
            isDownloaded = false,
            filterCategory = LibraryFilter.LIKED_SONGS,
            accentHue = 0xFF7C3AED
        )
    )

    val defaultQueue: List<QueueEntry> = listOf(
        QueueEntry(HomeCatalogData.trendingTracks[1], "05:18"),
        QueueEntry(HomeCatalogData.trendingTracks[2], "04:12"),
        QueueEntry(HomeCatalogData.devotionalHymns[0], "03:54"),
        QueueEntry(HomeCatalogData.devotionalHymns[1], "06:04"),
        QueueEntry(HomeCatalogData.devotionalHymns[2], "04:28")
    )
}
