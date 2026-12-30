# Shortcut tiles (Quick access)

Up to four shortcuts at the top of Home. Built as `ProShortcutTiles` (`ShortcutTile.kt`); the tiles replaced the
pills in REQ-UI-7.

![Shortcuts on Home](../screenshots/screens/service-icons-home-light.png)

- Standard four, in this order: Reports, Split, Loans, Friends.
- Tile: a 24dp two-shade service icon above the name, `surface`, 1dp `line`, card corners, gap 8dp. No colour behind the icon.
- Icons and colours: [service-icons.md](service-icons.md).
- Four in one row. When any name does not fit a quarter of the width, all go two per row; names are never cut.
- A 9dp amber dot (`tag`) marks one that needs attention and is read out by TalkBack.
- Holding a tile opens Customize Home; TalkBack offers it as an action.
