# WorshipHim Music — Screen Wiring & Navigation Architecture

All **27 mobile screens** (24 distinct screens + 3 Light Mode mirrors for **Home**, **Explore**, and **Library**) and their exact incoming/outgoing navigation routes.

> **Persistent Chrome**: A floating **Mini-Player** is anchored across the Core Tabs (`Home`, `Explore`, `Library`) and opens **Now Playing** from anywhere in the tab shell.

## Interactive Flow Diagram

```mermaid
flowchart LR
    subgraph C1["01 · Entry"]
        splash["Splash Screen"]
        onboarding["Onboarding Welcome (Start)"]
        audio-setup["Permissions & Audio Setup"]
    end

    subgraph C2["02 · Core Tabs (Dark & Light Mirrors)"]
        home["Home Feed (Tab 1)"]
        explore["Explore Discovery (Tab 2)"]
        library["Library (Tab 3)"]
    end

    subgraph C3["03 · Discovery & Content"]
        search["Search Results"]
        artist["Artist Profile"]
        playlist["Playlist Detail"]
        create-playlist["Create Playlist"]
        local-files["Local Files"]
    end

    subgraph C4["04 · Central Player Hub"]
        now-playing["Now Playing — Spatial Audio (Hub)"]
        lyrics["Synced Lyrics"]
        eq["15-Band EQ"]
        up-next["Up Next Queue"]
        soaking["Soaking Timer"]
        credits["Song Credits"]
        devices["Device Connect"]
    end

    subgraph C5["05 · Settings & Team"]
        settings["Audio Settings"]
        whats-new["What's New & Update Release (v2.5.0)"]
        connection-status["Connection Status (Offline & Empty)"]
        notifications["Notifications Feed"]
        team["Team Lineup"]
        recap["Worship Recap"]
    end

    %% Entry
    splash --> onboarding
    splash --> home
    onboarding <--> audio-setup
    audio-setup --> home

    %% Core Tabs
    home <--> explore
    home <--> library
    home --> search
    home --> notifications
    home --> now-playing
    home --> lyrics
    home --> settings

    explore <--> library
    explore --> search
    explore --> artist
    explore --> now-playing

    library <--> create-playlist
    library --> local-files
    library --> playlist
    library --> team
    library --> recap
    library --> settings
    library --> now-playing

    %% Discovery & Content
    search --> artist
    search --> playlist
    search --> now-playing

    artist --> playlist
    artist <--> now-playing

    playlist --> now-playing
    playlist --> up-next

    create-playlist --> playlist
    local-files --> now-playing

    %% Central Player Hub
    now-playing <--> lyrics
    now-playing <--> eq
    now-playing <--> up-next
    now-playing <--> soaking
    now-playing <--> credits
    now-playing <--> devices

    soaking --> settings
    credits --> lyrics
    credits --> artist
    devices --> settings

    %% Settings & Team
    settings --> eq
    settings --> local-files
    settings --> now-playing
    settings <--> whats-new

    whats-new --> eq
    whats-new --> team
    whats-new --> recap

    connection-status --> home
    connection-status --> library
    connection-status --> explore
    connection-status --> create-playlist
    connection-status --> local-files

    notifications --> artist
    notifications --> playlist
    notifications --> team
    notifications --> settings

    team --> lyrics
    team --> now-playing

    recap --> artist
    recap --> now-playing
```

## Screen & Route Matrix

| Group | Screen | Role / Notes | Outgoing Routes | Incoming Routes |
| :--- | :--- | :--- | :--- | :--- |
| **01 · Entry** | Splash Screen | App launch & spatial emblem | Onboarding Welcome, Home Feed | App Launch |
| **01 · Entry** | Onboarding Welcome | First launch flow (`Start`) | Permissions & Audio Setup | Splash Screen, Permissions & Audio Setup |
| **01 · Entry** | Permissions & Audio Setup | Storage, Bluetooth & Notifications permissions | Onboarding Welcome, Home Feed | Onboarding Welcome |
| **02 · Core Tabs** | Home Feed | Dark + Light mirror (`Tab 1`) | Explore Discovery, Library, Search Results, Notifications Feed, Now Playing, Synced Lyrics, Audio Settings | Splash Screen, Onboarding Welcome, Explore Discovery, Library |
| **02 · Core Tabs** | Explore Discovery | Dark + Light mirror (`Tab 2`) | Home Feed, Library, Search Results, Artist Profile, Now Playing | Home Feed, Library |
| **02 · Core Tabs** | Library | Dark + Light mirror (`Tab 3`) | Home Feed, Explore Discovery, Create Playlist, Local Files, Playlist Detail, Team Lineup, Worship Recap, Audio Settings, Now Playing | Home Feed, Explore Discovery, Create Playlist |
| **03 · Discovery & Content** | Search Results | Songs & ministries | Artist Profile, Playlist Detail, Now Playing | Home Feed, Explore Discovery |
| **03 · Discovery & Content** | Artist Profile | Ministry discography | Playlist Detail, Now Playing | Explore Discovery, Search Results, Now Playing, Song Credits, Notifications Feed, Worship Recap |
| **03 · Discovery & Content** | Playlist Detail | Tracks & setlists | Now Playing, Up Next Queue | Library, Search Results, Artist Profile, Create Playlist, Notifications Feed |
| **03 · Discovery & Content** | Create Playlist | Build new setlist | Playlist Detail, Library | Library |
| **03 · Discovery & Content** | Local Files | Offline MP3 / FLAC | Now Playing | Library, Audio Settings |
| **04 · Central Player Hub** | Now Playing — Spatial Audio | Central playback hub (`Hub`) | Synced Lyrics, 15-Band EQ, Up Next Queue, Soaking Timer, Song Credits, Device Connect, Artist Profile | Home Feed, Explore Discovery, Library, Search Results, Artist Profile, Playlist Detail, Local Files, Synced Lyrics, 15-Band EQ, Up Next Queue, Soaking Timer, Song Credits, Device Connect, Audio Settings, Team Lineup, Worship Recap |
| **04 · Central Player Hub** | Synced Lyrics | Time-synced | Now Playing | Home Feed, Now Playing, Song Credits, Team Lineup |
| **04 · Central Player Hub** | 15-Band EQ | Spatial DSP | Now Playing | Now Playing, Audio Settings, What's New & Update Release |
| **04 · Central Player Hub** | Up Next Queue | Crossfade | Now Playing | Playlist Detail, Now Playing |
| **04 · Central Player Hub** | Soaking Timer | Sleep fade | Now Playing, Audio Settings | Now Playing |
| **04 · Central Player Hub** | Song Credits | Devotional | Now Playing, Synced Lyrics, Artist Profile | Now Playing |
| **04 · Central Player Hub** | Device Connect | Output cast | Now Playing, Audio Settings | Now Playing |
| **05 · Settings & Team** | Audio Settings | Glass & audio engine | 15-Band EQ, Local Files, Now Playing, What's New & Update Release | Home Feed, Library, Soaking Timer, Device Connect, Notifications Feed, What's New & Update Release |
| **05 · Settings & Team** | What's New & Update Release | `v2.5.0` release notes & in-app update | Audio Settings, 15-Band EQ, Team Lineup, Worship Recap | Audio Settings |
| **05 · Settings & Team** | Connection Status | Offline mode & empty search state | Home Feed, Library, Explore Discovery, Create Playlist, Local Files | Home / Search |
| **05 · Settings & Team** | Notifications Feed | New releases & sync | Artist Profile, Playlist Detail, Team Lineup, Audio Settings | Home Feed |
| **05 · Settings & Team** | Team Lineup | Sunday setlist sync | Synced Lyrics, Now Playing | Library, Notifications Feed, What's New & Update Release |
| **05 · Settings & Team** | Worship Recap | Listening insights | Artist Profile, Now Playing | Library, What's New & Update Release |
