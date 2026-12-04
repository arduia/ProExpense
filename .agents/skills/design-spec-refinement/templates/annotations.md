# Annotations template — product concerns the design can't show

Paste into the screen spec under `## Annotations`. Annotations are **not** a second design spec:
layout, tokens, sizes and styling already live in the spec's other sections and in the images.
An annotation covers what a mockup or UI spec **cannot express** — how the product behaves:

- **Behaviour:** what a tap, swipe or long-press actually does; where it navigates; what is saved,
  undone or confirmed; what happens on back.
- **Edge cases:** no data, first use, one item, very many items, the maximum value
  (`999,999,999.99`), zero/negative amounts, duplicate names, past or future dates, mixed
  currencies.
- **State changes:** what updates live, what resets, what survives leaving the screen, process
  death or app lock.
- **Failure:** storage error, invalid input, a conflict (e.g. a deleted record still open), sync
  off/failed — what the user sees and can do.
- **Rules:** limits, validation, defaults, ordering, rounding and currency handling the picture
  can't carry.
- **Privacy and trust:** what is shown before unlock, in the app switcher, in notifications or
  exports.

**Annotate only the components that have such a concern.** A component whose look already says
everything needs no annotation. If no component on a screen has a concern, write "No product
concerns beyond the design." and stop.

Each annotation has a **number** that appears as a marker on the refined state image
(`<screen>-<state>-annotated.png`) next to the component it concerns, so the design and its notes are
read together.

## Format

### ① <Component> — <the concern in a few words>

- **Concern:** behaviour · edge case · state · failure · rule · privacy (pick what applies)
- **Requirement:** `R…` / `C…` (or "new — see open question" when the requirement doesn't cover it)
- **What happens:** the exact behaviour, as one or more `When … → …` lines.
- **Not shown in the design because:** one line (e.g. "happens after the tap", "data-dependent").
- **Open question** *(only if undecided)*: the question and the proposed default.

## Example

### ① Bell icon — opening Notifications while locked

- **Concern:** state · privacy
- **Requirement:** R2, US-AUTH-4 S4
- **What happens:**
  - When the app relocks in the background with Notifications open → the lock screen shows; after
    unlock the user is back on Notifications.
  - When the bell is tapped twice quickly → one Notifications screen, one back press returns Home.
- **Not shown in the design because:** happens across app lifecycle and repeated input.
