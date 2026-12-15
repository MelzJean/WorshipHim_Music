package com.casipong.worshiphim.music.feature.explore

import com.casipong.worshiphim.music.core.domain.model.ExploreCategory
import com.casipong.worshiphim.music.core.domain.model.ExploreCategoryIcon
import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipMinistry

object ExploreCatalogData {
    val categories: List<ExploreCategory> = listOf(
        ExploreCategory(
            id = "cat-contemporary",
            title = "Contemporary Praise",
            icon = ExploreCategoryIcon.CELEBRATION,
            useSecondaryAccent = false,
            targetGenre = HomeGenre.CONTEMPORARY
        ),
        ExploreCategory(
            id = "cat-gospel-choir",
            title = "Modern Gospel & Choir",
            icon = ExploreCategoryIcon.GROUPS,
            useSecondaryAccent = true,
            targetGenre = HomeGenre.GOSPEL_CHOIR
        ),
        ExploreCategory(
            id = "cat-anthems",
            title = "Sunday Morning Anthems",
            icon = ExploreCategoryIcon.SUNNY,
            useSecondaryAccent = false,
            targetGenre = HomeGenre.ANTHEMS
        ),
        ExploreCategory(
            id = "cat-hymns",
            title = "Timeless Hymns",
            icon = ExploreCategoryIcon.BOOK,
            useSecondaryAccent = true,
            targetGenre = HomeGenre.HYMNS
        ),
        ExploreCategory(
            id = "cat-acoustic",
            title = "Acoustic Devotion",
            icon = ExploreCategoryIcon.MUSIC_NOTE,
            useSecondaryAccent = false,
            targetGenre = HomeGenre.ACOUSTIC
        ),
        ExploreCategory(
            id = "cat-soaking",
            title = "Instrumental Prayer",
            icon = ExploreCategoryIcon.PIANO,
            useSecondaryAccent = true,
            targetGenre = HomeGenre.SOAKING
        )
    )

    val ministries: List<WorshipMinistry> = listOf(
        WorshipMinistry(
            id = "min-victory",
            name = "Victory Worship",
            avatarUrl = "https://lh3.googleusercontent.com/aida/ALJJyrBctd2UX0tqInHPmcWBv_AiVo2AK4oJB8ZRRnZQgMPbyx-h9bD_QGKRFlt_54aDfAUQ_UOXgIGUoRCFZ1h3cWWpBcvRPpKjCag_iJeIEgChfHBfPk2mtjznl-UiY2wQNAxlvtDvSqCOdqPzsHiWGalELowpnUiLk5cxnpHNie_XM80eoHqfCgd9xE6G1Z1o2cuVTzvRqocsOZDV5nE6sBpIJWH4BMOQJaza8ixRzOJ1xgfw_eu2jlY44A",
            useSecondaryRing = false,
            accentHue = 0xFF7C5CFF
        ),
        WorshipMinistry(
            id = "min-musikatha",
            name = "Musikatha",
            avatarUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDpgsnkftUP96OXF9fosOmTLdZL1eX_xUZqOgFTGhbX9cxStl0Pjve7fecL1SA_IF94GOBdzm4y7N5RSzPl7tuFI9jRf5Jgz7Etkq6Hq1ZJ4q0zOKHckPBqaFKOlrVhGOKATZZ_Gw6qDp3kpRLvoUwcVumkEiZF2sDDAP9m22cNkN6sf-z6hhJUGDuAwK0beRgRL95YdxTqacbX98akVaf6f0gxIWw6gPTaeZJICOhYvq0QX_lWnxii1EvX",
            useSecondaryRing = true,
            accentHue = 0xFFFABC45
        ),
        WorshipMinistry(
            id = "min-faithmusic",
            name = "Faithmusic Manila",
            avatarUrl = "https://lh3.googleusercontent.com/aida/ALJJyrDHl55XsiqSwbGgqFFCeUcrYJ7C7C5cMt3vETFFbevBEPxdclulIkCH-irTXntoCtitnoehvoC5GNnbs6LaSDnY_E7YFyn3wZYOT2irTJqm-i9oO6LHOhygO6pQo8-CeVkhIMj33pXAkdhdjHWwH7ARVEKywRmr24dxRBIXIFDprtaC19hbSRYmRkA7cFsanMcxXuM_6nxFpzgRH6hCNPTqYMgNYoXSUykiDkz3n24GMqVCboh1eXhphjWLMQ",
            useSecondaryRing = false,
            accentHue = 0xFF4F46E5
        )
    )
}
