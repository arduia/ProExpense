# Annotations template — paste into the screen spec under `## Annotations`

One block per UI component in the design, in reading order (top to bottom, start to end). Use
tokens by name (`ProExpenseTheme.dimensions.space14`, `typography.sectionHead`, `colors.primary`),
not raw values; give a raw value only where no token exists, and list it as a token proposal in the
design report.

### <n>. <Component name> — `<ui/design component or "new">`

| Aspect | Rule |
|--------|------|
| **Purpose** | What it is for, which requirement/case it serves (`R…`, `C…`). |
| **Tokens** | Colours, type style, shape, spacing, elevation — by token name. |
| **Size** | Width: fill / wrap / fixed (value) · Height: wrap / fixed / min–max · Min touch target 48dp for interactive parts. |
| **Content** | Max lines, truncation (ellipsis where), wrapping, number/date/currency format, placeholder; behaviour with empty, very short and longest realistic content. |
| **Font scale** | What happens at 130% and 200%: text wraps / container grows / scrolls; what must never clip. |
| **Width & orientation** | Compact (≤ 360dp), regular (361–599dp), expanded (≥ 600dp) and landscape: stretch, cap width (value), reflow, or move (e.g. side by side). |
| **States** | Default, pressed, disabled, focused, selected, loading, error — only those that exist; how each looks. |
| **Interaction** | Tap/long-press/swipe targets and results, keyboard/IME, navigation, motion (token), reduced motion. |
| **Accessibility** | Label / content description, role, merge or traversal order, announcements. |
| **RTL** | Mirrored or not (icons that indicate direction mirror; numbers and brand marks don't). |
| **Notes** | Anything an implementer would otherwise have to guess. |

Leave out a row only when it truly does not apply (e.g. no RTL concern for a centred icon); never
write "TBD" — unresolved points go to the design report's open questions with a proposed default.
