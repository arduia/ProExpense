# Service icons (two shades)

One icon per service, drawn in two shades of one colour, the same in every place (REQ-UI-7). Built as
`ProDuoIcon`. Icons that carry another meaning (buttons, headers, expense categories, loan entries)
stay one colour, see [icons.md](icons.md).

## Colours

| Tone | Light main | Light second | Dark main | Dark second |
|---|---|---|---|---|
| Reports | `#01579B` | `#0288D1` | `#7FD0F5` | `#2B9FDB` |
| Split | `#00695C` | `#1C9C88` | `#6FD6C4` | `#2FA08F` |
| Loans, Record a loan | `#303F9F` | `#7584D6` | `#AEB9F5` | `#7C8AE0` |
| Friends | `#6A3A8C` | `#AE72C9` | `#D9A9EC` | `#AD74C8` |
| Categories | `#6D4C41` | `#A1857A` | `#D9B8A8` | `#A98A7C` |
| Settings, Search Journal | `#455A64` | `#71878F` | `#B4C3CE` | `#7F93A1` |

- Contrast on the surface or badge: main at least 4.5:1, second at least 3:1.
- Lines 2 on a 24 grid, round caps and joins.

## Size and background

| Place | Icon | Background |
|---|---|---|
| Home shortcut tile | 28dp | none, straight on the tile |
| Settings row of More | 24dp in a 36dp space | none, straight on the row |
| Tool tile of More, Shared costs row | 24dp | 36dp rounded, `primaryTint` |
| Quick access row | 24dp | 38dp round, `primaryTint` |
| Split entry in a list | 22dp | 38dp round, `splitTint` (`#E6F5F3`; dark: 16% `#4DB6A5`) |
| Friends, empty states | 32dp | 72dp round, `primaryTint` |

## Shortcut tile

- `surface`, 1dp `line`, `card` corners, icon above the name, gap 6dp; every tile of a row has one height.
- Four in one row. When any name does not fit a quarter of the width, all go two per row; names are never cut.
- The amber dot stands in the tile's top corner; holding a tile opens Customize Home.
