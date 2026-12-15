package com.casipong.worshiphim.music.feature.home

import com.casipong.worshiphim.music.core.domain.model.HomeFeedContent
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

object HomeCatalogData {
    private const val SPOTLIGHT_ART =
        "https://lh3.googleusercontent.com/aida/ALJJyrB21k9K68CpJoGdw3chkOn3dn1T8g8XFrGJckJbhNlxP04BGq8jkQH7mjoa0igc7O-dmYINo5YLUcNj5hKMm3I3wkPOYTugKCBvnTpkCQcqf3UQufuV69CML6JLbJD27GW3VioYGlG2MfzaT-Ke7ycQlnmUmqulxtB93ovdGHBOgLpodTYT9tPPt3EFKQxu_tB_6RrGZ03D3G50u5wj7HExvaqBbFywDWBDnLlAhUBlsXzwDP4dL44Q8BvViBJbN6Dc"
    private const val ART_TAPAT_KA =
        "https://lh3.googleusercontent.com/aida/ALJJyrAVeN4_10egYu3dV5I6dend3KJ-Nq7bNdXC9emAaqonUeXO1R3WmE6oDQHToIvs3JeP0lyiDwQ5z13GGwMxCZFTEH1Q4_DW90QNraFzX5NI5KB2OdKWvxDwTsHlREU6R3BfKMTofF1cuJXuKT87HF7fSXrhHWWnqIQpsxwccMrwEkpjibJK8jdyvdeZD9r_dju8tImHAYA5qnBBeILFDyASyJ8k-Xyg_44JhRAFZJPuLE5RtX81ZcXG"
    private const val ART_SEOUL_CCM =
        "https://lh3.googleusercontent.com/aida/ALJJyrBHlk0wjWpJ98oz2lqPyB78DdRrcn0Y-lpkItfVBj71_eX8YoKs0Xz-IGny1vUf2sQoQRCPAaQ9IqE2GpwW4CpuHPEnodjGOc84tGak6rKL0kqK9Okp1hZ6JthXPPDLIipXAIyeDCVJ_EXyfgRb73Eqhdm7Ax7Fbas5E9fdzfkKp0IXVLEEkwbxvxqADw0KoYm7Sp28K_IwEM2xhBR7Fxu-KClYbcdg-38V97ZUDl20e1kR3iZlavre"
    private const val ART_GRACIA =
        "https://lh3.googleusercontent.com/aida/ALJJyrAL20qwBDK4pe_mvuUi55O43QCVdomW2VRKVIi54DJtUkbuxhgy1Z26JqQYFGgCZwBfwGjywcxaC1v5yl98K0-Z-rWTUCUA6agNzFS4ingdT_z4ahJGhmj56yj5kAqv4fdYZhwr1IDxBDS9ZI9Zl98n0mveMTRa6BO6TB3ZMh40wFeNLFQwl9TR2ndKM1H83mj36whuH7tEx19qZuo9qo7qjeIfMPM8i2mN6Aj6kfl1S0zYJnh4RfaCOwTvK36l"
    private const val ART_HYMN_ACOUSTIC =
        "https://lh3.googleusercontent.com/aida/ALJJyrDaohCAi6S3Wd2Rs59OiLtRk-DWujWV23wInZreEvtgOKqtPcvKfkFSbjFuLKSuSDJRagnYU0DhGlRMlZL0ok5Sr4uplvNMY8O_rMHb0-0SaBR9SvgA6L3S-N7adFZ6LLXEFmYPp1Ig2NvuS9bhn2NDO5YpKITxJ4am9sHXZ9pByA6oXReATxGBSthf4W4mY-2OA2SoBH0RuAjHcUMdPVIuvI0N9OaNlQFUw0cJzQCrbZ94GpjCzE6VYVPm2FU"
    private const val ART_LOUVOR_BRASIL =
        "https://lh3.googleusercontent.com/aida/ALJJyrAPLWTBAgdkRMJ_deEtJSIen68LSf-4S9XidyyANXP1MwWLXdR5vpxlJ5p8xZnFahyWB_fXHVzK6B6DiWO5o_1fzthVBTuOHGZ7Iv5TPrGxh0L7nU9xIOdg0RERBQ-LzYDaxriWKQlD4SVY-fdf81sFCbX3YBvH3syIxnXv0aF3Eoi7QE_aSKc7UH1OtELAan1LAeHBorhcYA0JNJrJDz_dpeTumuYEkAZAFPjtEp3ueZpDJEl3F3w7HtXrQw"
    private const val ART_CATHEDRAL_CHOIR =
        "https://lh3.googleusercontent.com/aida/ALJJyrDjF6fwkrdLBLLyhwTVwCPVwj8eqUhYiqILMoRkJn2QMmfSKqiJ_q8XQamnNxenTBOr5e4EyMbTQlBME_laa15F6pS0UOBysA-ESmTMzBcigMZXv9ZRrqCd-mDJlQ_Uv9LauKLlY3MRZNjUcHSx7NvNURhmSyoGm21aCW4FHj0fzurpLD97kA7qfNTkaTwMUKG15eq2SJcjdP6Tkim8etVt5fPwwiRA4p8CA2Q7ygcQFxJhVoQ2tEWsEPaT880G"

    val spotlightTrack = WorshipTrack(
        id = "spotlight-tapat-ka",
        title = "Tapat Ka Kailanman",
        artist = "Victory Worship",
        subtitle = "Victory Worship • Contemporary Praise",
        artworkUrl = SPOTLIGHT_ART,
        genre = HomeGenre.CONTEMPORARY,
        accentHue = 0xFF7C5CFF
    )

    val quickPicks: List<WorshipTrack> = listOf(
        WorshipTrack(
            id = "qp-awit-pagsamba",
            title = "Awit Ng Pagsamba",
            artist = "Musikatha",
            subtitle = "Musikatha • Anthems",
            artworkUrl = ART_TAPAT_KA,
            genre = HomeGenre.ANTHEMS,
            accentHue = 0xFF7C5CFF
        ),
        WorshipTrack(
            id = "qp-walang-hanggang",
            title = "Walang Hanggang Sasambahin",
            artist = "Faithmusic Manila",
            subtitle = "Faithmusic Manila • Soaking",
            artworkUrl = ART_SEOUL_CCM,
            genre = HomeGenre.SOAKING,
            accentHue = 0xFF4F46E5
        ),
        WorshipTrack(
            id = "qp-salamat",
            title = "Salamat Salamat",
            artist = "Malayang Pilipino Music",
            subtitle = "Malayang Pilipino Music • Contemporary",
            artworkUrl = ART_GRACIA,
            genre = HomeGenre.CONTEMPORARY,
            accentHue = 0xFFFABC45
        ),
        WorshipTrack(
            id = "qp-dakilang",
            title = "Dakilang Katapatan",
            artist = "Papuri Singers",
            subtitle = "Papuri Singers • Hymns",
            artworkUrl = ART_HYMN_ACOUSTIC,
            genre = HomeGenre.HYMNS,
            accentHue = 0xFFB45309
        )
    )

    val trendingTracks: List<WorshipTrack> = listOf(
        WorshipTrack(
            id = "tr-ikaw-lamang",
            title = "Ikaw Lamang",
            artist = "Rommel Guevara",
            subtitle = "Rommel Guevara • Contemporary",
            artworkUrl = ART_TAPAT_KA,
            genre = HomeGenre.CONTEMPORARY,
            accentHue = 0xFF7C5CFF
        ),
        WorshipTrack(
            id = "tr-wala-kang",
            title = "Wala Kang Katulad",
            artist = "Musikatha",
            subtitle = "Musikatha • Gospel & Choir",
            artworkUrl = ART_GRACIA,
            genre = HomeGenre.GOSPEL_CHOIR,
            accentHue = 0xFFFABC45
        ),
        WorshipTrack(
            id = "tr-dakilang-gawa",
            title = "Dakilang Gawa",
            artist = "Faithmusic Manila",
            subtitle = "Faithmusic Manila • Anthems",
            artworkUrl = ART_SEOUL_CCM,
            genre = HomeGenre.ANTHEMS,
            accentHue = 0xFF4F46E5
        )
    )

    val devotionalHymns: List<WorshipTrack> = listOf(
        WorshipTrack(
            id = "hy-pusong-dalisay",
            title = "Pusong Dalisay",
            artist = "Malayang Pilipino",
            subtitle = "Malayang Pilipino • Hymns",
            artworkUrl = ART_HYMN_ACOUSTIC,
            genre = HomeGenre.HYMNS,
            accentHue = 0xFFB45309
        ),
        WorshipTrack(
            id = "hy-sambahin-ka",
            title = "Sambahin Ka O Yahweh",
            artist = "Musikatha",
            subtitle = "Musikatha • Acoustic",
            artworkUrl = ART_LOUVOR_BRASIL,
            genre = HomeGenre.ACOUSTIC,
            accentHue = 0xFF7C3AED
        ),
        WorshipTrack(
            id = "hy-banal",
            title = "Banal Mong Pangalan",
            artist = "Papuri Singers",
            subtitle = "Papuri Singers • Hymns",
            artworkUrl = ART_CATHEDRAL_CHOIR,
            genre = HomeGenre.HYMNS,
            accentHue = 0xFFFABC45
        )
    )

    fun feedForGenre(genre: HomeGenre): HomeFeedContent {
        if (genre == HomeGenre.FOR_YOU) {
            return HomeFeedContent(
                spotlight = spotlightTrack,
                quickPicks = quickPicks,
                trending = trendingTracks,
                devotionalHymns = devotionalHymns
            )
        }
        val matching = allTracks.filter { it.genre == genre }
        return HomeFeedContent(
            spotlight = matching.firstOrNull() ?: spotlightTrack,
            quickPicks = quickPicks,
            trending = if (matching.isNotEmpty()) matching else trendingTracks,
            devotionalHymns = devotionalHymns
        )
    }

    val allTracks: List<WorshipTrack> =
        listOf(spotlightTrack) + quickPicks + trendingTracks + devotionalHymns
}
