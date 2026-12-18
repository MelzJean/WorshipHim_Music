package com.casipong.worshiphim.music.feature.player

import com.casipong.worshiphim.music.core.domain.model.HomeGenre
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack
import java.time.LocalDate
import kotlin.math.abs

internal data class TrackScriptureStory(
    val theme: String,
    val reflection: String,
    val verse: String,
    val reference: String
)

private data class WorshipStoryTheme(
    val keywords: List<String>,
    val stories: List<TrackScriptureStory>
)

internal object WorshipStoryCatalog {

    fun storiesFor(track: WorshipTrack, lyricsText: String? = null): List<TrackScriptureStory> {
        val meta = "${track.title} ${track.artist}".lowercase()
        val lyrics = lyricsText.orEmpty().lowercase()

        var bestTheme: WorshipStoryTheme? = null
        var bestScore = 0
        for (theme in themes) {
            var score = 0
            for (kw in theme.keywords) {
                if (meta.contains(kw)) score += 3
                if (lyrics.isNotBlank() && lyrics.contains(kw)) score += 1
            }
            if (score > bestScore) {
                bestScore = score
                bestTheme = theme
            }
        }

        val pool = bestTheme?.stories ?: genrePool(track.genre)
        if (pool.size <= 1) return pool

        val daySeed = LocalDate.now().dayOfYear
        val start = abs(track.id.hashCode() + daySeed) % pool.size
        return List(pool.size) { i -> pool[(start + i) % pool.size] }
    }

    fun storyFor(track: WorshipTrack, lyricsText: String? = null, offset: Int = 0): TrackScriptureStory {
        val pool = storiesFor(track, lyricsText)
        val idx = ((offset % pool.size) + pool.size) % pool.size
        return pool[idx]
    }

    private fun genrePool(genre: HomeGenre): List<TrackScriptureStory> = when (genre) {
        HomeGenre.SOAKING -> listOf(
            TrackScriptureStory("Stillness", "Designed for unhurried prayer and quiet reflection in God's presence.", "“Be still, and know that I am God.”", "Psalm 46:10"),
            TrackScriptureStory("Rest", "A gentle space to lay down burdens and rest in Christ's nearness.", "“Come to me, all who labor and are heavy laden, and I will give you rest.”", "Matthew 11:28")
        )
        HomeGenre.HYMNS -> listOf(
            TrackScriptureStory("Timeless Faith", "Rooted in enduring hymns that have anchored believers across generations.", "“Speak to one another with psalms, hymns, and spiritual songs.”", "Ephesians 5:19"),
            TrackScriptureStory("Faithfulness", "A classic confession of God's unchanging mercy from morning to morning.", "“Great is thy faithfulness; thy mercies are new every morning.”", "Lamentations 3:22-23")
        )
        HomeGenre.ACOUSTIC -> listOf(
            TrackScriptureStory("Heartfelt Devotion", "Stripped-back acoustic worship that keeps focus on sincere praise.", "“I will sing unto the Lord as long as I live.”", "Psalm 104:33"),
            TrackScriptureStory("Sincere Praise", "Simple melodies offered in spirit and truth before the Father.", "“True worshipers will worship the Father in spirit and in truth.”", "John 4:23")
        )
        HomeGenre.ANTHEMS -> listOf(
            TrackScriptureStory("Congregational Praise", "Lifting faith together as one church declaring God's greatness.", "“O sing unto the Lord a new song: sing unto the Lord, all the earth.”", "Psalm 96:1"),
            TrackScriptureStory("Victory", "A joyful anthem celebrating the triumph and goodness of God.", "“The Lord is my strength and my song, and has become my salvation.”", "Psalm 118:14")
        )
        else -> listOf(
            TrackScriptureStory("Daily Faithfulness", "A worship offering reminding us of God's steady compassion every day.", "“His compassions fail not. They are new every morning.”", "Lamentations 3:22-23"),
            TrackScriptureStory("Living Hope", "Anchoring the heart in God's promises through every season.", "“The Lord is my shepherd; I shall not want.”", "Psalm 23:1"),
            TrackScriptureStory("Rejoice", "Turning our attention toward the goodness and light of Christ.", "“Rejoice in the Lord always: and again I say, Rejoice.”", "Philippians 4:4")
        )
    }

    private val themes = listOf(
        WorshipStoryTheme(
            keywords = listOf("grace", "biyaya", "mercy", "awa", "sukdulang", "forgive", "patawad"),
            stories = listOf(
                TrackScriptureStory("Grace & Mercy", "Meditation on God's unearned grace that carries us through weakness.", "“My grace is sufficient for you, for my strength is made perfect in weakness.”", "2 Corinthians 12:9"),
                TrackScriptureStory("Grace & Mercy", "Remembering the abundance of God's mercy poured out in Christ.", "“By grace you have been saved through faith, and that not of yourselves.”", "Ephesians 2:8")
            )
        ),
        WorshipStoryTheme(
            keywords = listOf("thank", "salamat", "grateful", "pasasalamat", "bless", "pagpapala"),
            stories = listOf(
                TrackScriptureStory("Thanksgiving", "Lifting gratitude for God's daily provision and goodness.", "“O give thanks unto the Lord, for he is good: for his mercy endures forever.”", "Psalm 107:1"),
                TrackScriptureStory("Thanksgiving", "Cultivating a thankful heart in every circumstance of life.", "“In everything give thanks: for this is the will of God in Christ Jesus.”", "1 Thessalonians 5:18")
            )
        ),
        WorshipStoryTheme(
            keywords = listOf("praise", "papuri", "galak", "joy", "pupurihin", "tribes", "hallelujah", "alleluia"),
            stories = listOf(
                TrackScriptureStory("Praise & Joy", "An anthem of joyful praise uniting voices in celebration.", "“Enter into his gates with thanksgiving, and into his courts with praise.”", "Psalm 100:4"),
                TrackScriptureStory("Praise & Joy", "Letting every breath resound with worship to the Creator.", "“Let everything that has breath praise the Lord.”", "Psalm 150:6")
            )
        ),
        WorshipStoryTheme(
            keywords = listOf("holy", "banal", "worthy", "karapat", "tahanan", "glory", "luwalhati"),
            stories = listOf(
                TrackScriptureStory("Holiness & Awe", "A reverent moment of awe honoring God's majesty and holiness.", "“Holy, holy, holy, is the Lord of hosts: the whole earth is full of his glory.”", "Isaiah 6:3"),
                TrackScriptureStory("Holiness & Awe", "Bowing in wonder before the Lamb who is worthy of all honor.", "“Worthy is the Lamb who was slain to receive power and glory and blessing.”", "Revelation 5:12")
            )
        ),
        WorshipStoryTheme(
            keywords = listOf("reign", "hari", "king", "maghari", "throne", "trono", "lord", "panginoon"),
            stories = listOf(
                TrackScriptureStory("Christ the King", "Declaring Christ's sovereign reign over every heart and nation.", "“The Lord reigns, he is clothed with majesty.”", "Psalm 93:1"),
                TrackScriptureStory("Christ the King", "Honoring Jesus, the King whose kingdom has no end.", "“His dominion is an everlasting dominion, which shall not pass away.”", "Daniel 7:14")
            )
        ),
        WorshipStoryTheme(
            keywords = listOf("peace", "kapayapaan", "lilim", "safe", "still", "soak", "pray", "panalangin"),
            stories = listOf(
                TrackScriptureStory("Peace & Shelter", "Resting under the shadow of God's unshakeable presence.", "“He who dwells in the secret place of the Most High shall abide under his shadow.”", "Psalm 91:1"),
                TrackScriptureStory("Peace & Shelter", "Receiving the peace of Christ that guards heart and mind.", "“Peace I leave with you, my peace I give unto you.”", "John 14:27")
            )
        ),
        WorshipStoryTheme(
            keywords = listOf("love", "pag-ibig", "heart", "puso", "kalakip", "forever", "magpakailanman"),
            stories = listOf(
                TrackScriptureStory("Steadfast Love", "Responding with our hearts to the God who loved us first.", "“We love him, because he first loved us.”", "1 John 4:19"),
                TrackScriptureStory("Steadfast Love", "Anchored in a love from which nothing in creation can separate us.", "“Nothing shall be able to separate us from the love of God in Christ Jesus.”", "Romans 8:39")
            )
        ),
        WorshipStoryTheme(
            keywords = listOf("cross", "krus", "blood", "dugo", "savior", "tagapagligtas", "calvary", "risen", "lamb"),
            stories = listOf(
                TrackScriptureStory("Cross & Salvation", "Remembering the sacrifice of Jesus that brings life and freedom.", "“God demonstrates his own love toward us, in that while we were yet sinners, Christ died for us.”", "Romans 5:8"),
                TrackScriptureStory("Cross & Salvation", "Rejoicing in the finished work of redemption at the cross.", "“By his stripes we are healed.”", "Isaiah 53:5")
            )
        ),
        WorshipStoryTheme(
            keywords = listOf("trust", "tiwala", "faith", "pananampalataya", "hope", "pag-asa", "surrender", "suko"),
            stories = listOf(
                TrackScriptureStory("Trust & Surrender", "Leaning on God's wisdom when the path ahead is unseen.", "“Trust in the Lord with all your heart, and lean not on your own understanding.”", "Proverbs 3:5"),
                TrackScriptureStory("Trust & Surrender", "Waiting on the Lord with renewed strength and steady hope.", "“Those who wait upon the Lord shall renew their strength.”", "Isaiah 40:31")
            )
        ),
        WorshipStoryTheme(
            keywords = listOf("heal", "galing", "comfort", "aliw", "strength", "lakas", "refuge", "kanlungan"),
            stories = listOf(
                TrackScriptureStory("Refuge & Healing", "Finding strength and shelter in God during weary seasons.", "“God is our refuge and strength, a very present help in trouble.”", "Psalm 46:1"),
                TrackScriptureStory("Refuge & Healing", "Trusting the Lord who binds up the brokenhearted.", "“He heals the broken in heart, and binds up their wounds.”", "Psalm 147:3")
            )
        )
    )
}
