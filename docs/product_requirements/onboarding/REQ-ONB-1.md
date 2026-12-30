# REQ-ONB-1 — Splash, intro and one-step profile setup

> **Service:** `app` (first launch) · **Screens:** 01 Splash · 02 Onboarding (Welcome, Quick Log) · 02P Profile Setup · **Priority:** 🔴 Must
> **Status:** 📝 Draft — derived from the stable canvas design (2026-12-05); awaiting review · **Amendment A1 (2026-12-13, ✅ Implemented — requester: "Approved", stage 1):** intro slides show the features added since the first intro (R10–R12)
> **Amendment A2 (2026-12-13, ✅ Implemented — requester: "approved", stages 1 and 3):** language and theme can be chosen from the intro (R16–R22)
> **Amendment A3 (✅ Implemented):** the profile step gets a picture and an optional Google sign-in, both owned by [REQ-ONB-2](REQ-ONB-2.md); R5 and R9 are now met as written (a name was still required before)
> **Amendment A4 (✅ Implemented — option A, stage 1):** a small theme switch on the slide itself, language in its own popup, no Skip, the lifetime-free line, a calendar on the Reports slide (R25–R31); it replaces the parts of R4, R12, R14, R16, R17, R21, R22 and R24 named there
> **Amendment A5 (✅ Implemented — splash S1, stage 1):** the splash, the other slides and the profile step join the same look (R32–R37); it replaces the accent line and navy ground of the splash (R1, R3) and the illustration content of R14 named there
> **Amendment A6 (✅ Implemented — asked for with the stage 1 approval):** Android's own splash draws the brand mark and hands over to the splash of A5 (R38–R41)
> **Amendment A8 (✅ Implemented — requester: "let's use connect the dots"):** the system splash draws the mark by connecting its dots, at the same size as the app's own splash (R46, R47); it replaces the drawing of R38
> **Amendment A7 (✅ Implemented — option A):** the intro lists the core features that are lifetime free (R42–R45); it extends R28
> **Amendment A11 (✅ Implemented, 2026-12-30):** a flat blue splash with a large white logo over the name (R56–R60); it replaces the look of R48 and R49, the background of R33 and R50 on the splash, and the fade of R53–R55
> **Amendment A10 (✅ Implemented — requester: "we will remove animation and will keep first splash screen. new design.", 2026-12-30):** the splash of A9 is a still picture (R55); it replaces the movement of R51 and the first half of R53.
>
> **Amendment A9 (✅ Implemented — requester: "approved", 2026-12-30):** one calm splash with an orbit ring (R48–R54); it replaces the tagline and the two plain dots of R32, the "stay in place" of R33, the drawing and hand-over of R38, R39, R46 and R47, and the warm start of R40
> **Builds on:** US-ONB-1…5, REQ-MORE-1 (R9 Language, R10 Theme)

## Summary

First launch shows a calm brand splash, a short skippable intro (two slides) and a single profile step
that sets the name and home currency together. The splash shows the
brand mark in a circle with an orbit ring and the name (A9), and is non-interactive.

## Scope

**In scope**
- Splash: icon mark, "Pro Expense", the tagline directly under it, a short accent line at the bottom; light and dark variants.
- Intro slides: Welcome, Quick Log, Money with friends, Event Budget, Reports, Journal (A1; today Shared Costs replaced and one slide added); Skip, Back/Next, Get started.
- Profile Setup: profile name + home currency on one screen with a live identity preview, a quick currency grid, "More currencies" search, **Start tracking**.
- Routing after splash (US-ONB-5).
- **(A2)** A language and theme choice reachable from the intro before the profile step; it reuses the Language and Theme preferences of More (REQ-MORE-1 R9, R10) — same options, same storage.

**Out of scope**
- A Pro Expense account (none exists; optional Google sign-in: REQ-ONB-2); permission prompts; PIN setup (REQ-AUTH-1).
- **(A2)** New languages or themes beyond those More offers; following the phone's language automatically (the requester chose English as the language default; only the theme follows the phone); the choice on Profile Setup (open question A2-Q2).

## Current behaviour

US-ONB-1…5 describe the carousel, skip, profile and currency steps and routing; the visual treatment and the
"one step" framing are new.

## Requirements

| ID | Requirement |
|----|-------------|
| R1 | The splash shall show the icon mark, "Pro Expense" and the tagline "Your private money notebook"; it has no buttons, no loading text and no progress that implies waiting for a network. |
| R2 | The splash shall last no longer than needed to route (target ≤ 1 s on a warm start; never blocked on I/O beyond reading local state) and then route per US-ONB-5. |
| R3 | The splash shall follow the system theme (navy in light, deeper navy in dark) and respect reduce-motion (no animation when reduce-motion is on). |
| R4 | The intro shall have a Skip action on every slide but the last (slide count: R10); Get started is shown on every slide; Skip and Get started both lead to Profile Setup (US-ONB-2). |
| R5 | Profile Setup shall hold one name field (optional) and the home currency (default from device locale, else USD) on one screen; **Start tracking** is always enabled once a currency is selected. |
| R6 | The identity card shall update live: "Hi, {name}" (or "Hi there" when blank) and "Tracking in {currency name}" with the code. |
| R7 | The quick grid shall show four common currencies; "More currencies" opens the searchable list (US-CUR-3); the chosen currency persists across relaunch (US-ONB-4 S5). |
| R8 | A name longer than 30 characters shall be rejected by the input (counter shown near the limit), never truncated silently. |
| R9 | Finishing setup routes to Home empty state (US-HOME-3) and is never shown again. |
| R10 | **(A1)** The intro shall have six slides in this order: Welcome, Quick Log, Money with friends, Event Budget, Reports, Journal. Each newer feature has its own slide; Journal is unchanged. |
| R11 | **(A1)** The Money with friends slide shall say that one balance is kept per person across splits and loans and that it can be settled: title "Money with friends", body "One balance per person across splits and loans — then settle up." It replaces the Shared Costs slide; splitting a bill stays discoverable from the People empty state (REQ-PRD-1 R14). |
| R12 | **(A1)** The Reports slide shall say that the month's spending is shown in a report: title "Reports", body "See where the month went." |
| R13 | **(A1)** All six slide illustrations shall be redrawn in one consistent style: white cards with a soft shadow on the tint circle, brand-blue accents and one gold accent, no heavy outlines; same size and position on every slide. They reuse the shared page indicator, nav row and buttons; no new component or token. Slides carry sample figures only, never the user's balances or amounts. |
| R14 | **(A1)** The illustrations shall show the current product: Welcome (notebook and coin), Quick Log (add button with a sample amount), Money with friends (two balances and Settle up), Event Budget (tagged event with amount left and progress), Reports (month-total donut), Journal (day cards). |
| R15 | **(A1)** System back on slides 2–6 shall move to the previous slide, the same target as the on-screen Back; on slide 1 it leaves the app as before. The page indicator shall announce "Page n of 6". |
| R16 | **(A2)** The intro shall let the user change the app language and the theme at any time before Get started. It is optional: Skip, Next, Back and Get started behave exactly as before whether or not the user opens it. |
| R17 | **(A2)** The card shows **Theme first, then Language**. Themes: Light, Dark and System, the same as More; the default is **System**, which follows the phone's light/dark mode, and is marked until the user picks another. Languages: exactly those of More (English, မြန်မာ, ไทย), each written in its own language, the current one marked; the language default stays English as today (it does not follow the phone's language). |
| R18 | **(A2)** Choosing a theme shall apply at once, without leaving or restarting the intro. |
| R19 | **(A2)** Choosing a language shall apply at once: the intro redraws in that language and stays on the same slide; nothing typed or chosen so far (slide position, profile name, currency) is lost. |
| R20 | **(A2)** Both choices are saved when made, in the same place as the More preferences (REQ-MORE-1 R9, R10): they survive Skip, a relaunch and the profile step, and More shows them afterwards. Nothing else is written. |
| R21 | **(A2)** The control that opens the choice shall be reachable on every intro slide, have a touch target of at least 48 dp, announce itself as "Language and appearance" with the current language, and stay fully usable at 200 % font scale (the choice scrolls instead of cutting off). The selected language and theme are announced as selected. |
| R22 | **(A2)** System back closes the choice first (when it is open); the on-screen close and system back reach the same target. The choice never draws above or around the PIN lock (no PIN exists before setup). The choice makes no network call and stores no personal data. |
| R24 | **(A2)** The control on the slides shall show both current choices as symbols: a globe with the language (its name, or its short code where the name does not fit) and the theme symbol — sun for Light, moon for Dark, half-filled circle for System — followed by a dropdown arrow. It updates the moment either choice changes, and its spoken label gives both ("Language English, theme System"). |
| R23 | **(A2)** The language list may grow: when it is taller than the card it scrolls inside the card, with a fade or a half-visible row at the clipped edge, and the Theme section stays visible above it; the card never grows past the screen. |

### Amendment A4 — theme on the slide, no Skip, lifetime free, calendar report

| ID | Requirement |
|----|-------------|
| R25 | **(A4)** Every intro slide shall show a small theme switch at the top right: one flat, rounded, sunken track with three symbols in this order: System (computer screen), Light (sun), Dark (moon). The selected one sits on a lighter block that fills the full height of the track; all symbols keep one neutral colour. One tap applies and saves the theme (R18, R20); nothing opens. The default stays System. It replaces the Theme section of the card (R16, R17, R24). |
| R26 | **(A4)** A separate language button at the top left of every slide shows a globe and the full name of the current language in its own script ("English", "မြန်မာ", "ไทย"), in the same sunken style as the theme switch. It opens a small popup directly below the button, lined up with its left edge and without dimming the slide, that holds the languages only (R17 list, R19 and R23 behaviour) with the current one marked. Choosing one, tapping outside or system back closes it (R22). Its spoken label is "Language English". |
| R27 | **(A4)** The intro shall have no Skip action. Get started stays on every slide and leads to Profile Setup, so the intro can still be left at any point. Replaces the Skip part of R4. |
| R28 | **(A4)** The Welcome slide shall say "Core features are lifetime free. No ads." below its body text. Core features are those the app offers without payment today; the line promises nothing about later extras (REQ-PRD-1, product core 1). |
| R29 | **(A4)** The Reports slide shall show a sample month as the calendar of the Reports screen: seven columns, day numbers, and the same four colour levels (none, low, middle, high), with the month's total above it. It replaces the donut (R14). Sample figures only (R13). |
| R30 | **(A4)** The Reports slide body shall read "See where the month went, day by day." (R12). |
| R31 | **(A4)** The switch and the language button are drawn 36 dp high. Each theme symbol reacts over its whole 36 dp by 36 dp block, above the 31 dp minimum for chips and tabs, and is announced by name with its selected state ("Dark theme, selected"). At 200 % font scale and on a 320 dp wide phone both controls stay on one line, uncut. |

### Amendment A5 — one look from splash to profile

| ID | Requirement |
|----|-------------|
| R32 | **(A5)** The splash shall use the app's own background (light or dark, following the saved theme where the platform allows it) with the brand mark alone, without a tile behind it (white in dark; in light the brand blue, because white cannot be seen there), in the same circle and position as the Welcome illustration, the name in the title style and the tagline below. The accent line is removed. No buttons, loading text or progress (R1). |
| R33 | **(A5)** From the app icon to the first screen there shall be one background colour: the system launch window uses the same colour as the splash. Moving to Welcome, the circle, title and tagline stay in place and only their content changes; with reduce-motion on it changes without movement (R3). |
| R34 | **(A5)** On every slide the illustration and the title shall sit at the same height, whatever the length of the body text. "Money with friends" fits one line in English at normal font size. |
| R35 | **(A5)** The slides shall show real-looking samples instead of grey bars: Quick Log an amount, three categories and Save; Money with friends as today; Event Budget the amount left, the progress and two spendings that add up; Journal one day with three entries that add up to its total. Sample figures only (R13). |
| R36 | **(A5)** Profile Setup shall have a Back button beside the title. It and system back return to the slide the user came from, and nothing typed is lost; an open sheet closes first (REQ-ONB-2 R22). The step line and the "All set in one step" label are removed. |
| R37 | **(A5)** Profile Setup shall say "You can change all of this later in More." above Start tracking. Fields, the Google row and their behaviour are unchanged. |

### Amendment A6 — Android's own splash animation

| ID | Requirement |
|----|-------------|
| R38 | **(A6)** Opening the app shall use Android's own splash screen: the brand mark alone in the centre on the splash background, drawn once in 0.6 s (how: R46) (Android recommends at most 1 s). Before Android 12, where the system cannot animate the icon, the finished mark is shown still. |
| R39 | **(A6)** The system splash shall hand over to the splash of R32 as one movement: the mark moves into the circle, then the name and tagline appear. The user never sees two splashes, two marks or a blank frame. When Android opens the app without showing the mark (for example from a notification), the splash of R32 is shown directly. |
| R40 | **(A6)** With the data ready, the first screen shall appear at most 1.5 s after the system splash starts on a cold start (1.8 s plus the launch window before). When the app is still in memory, the name and tagline are left out and the first screen follows the mark. The mark is never cut off half drawn, and a slow start keeps the splash until the data is ready. |
| R41 | **(A6)** The launch shall follow the theme saved in the app, also when the phone uses the other one. Where the system draws before the app can say so (before Android 12, and the first start after this update), its first moment follows the phone. With reduce-motion on, the finished mark is shown and nothing moves. |

### Amendment A7 — the list of lifetime-free core features

| ID | Requirement |
|----|-------------|
| R42 | **(A7)** The intro shall list the lifetime-free core features by name, each with a tick, in this order: Quick Log, Journal, Budgets and events, Splits and loans, Reports, PIN and backup. The statement of R28 stays with the list. |
| R43 | **(A7)** The list shall name only what the app offers without payment today, and nothing that is still an extra or planned (REQ-PRD-1, product core 1 and 2). It is a public promise: a name may be added later, not taken away. |
| R44 | **(A7)** The list is information only: tapping it does nothing and it does not look like buttons. A screen reader reads the statement, then each name once. |
| R45 | **(A7)** No name is cut off at 200 % font scale, on a 320 dp wide phone, or in Thai and Burmese; the list may be scrolled to, with a fade at the edge. |

The list is a card on the Welcome slide, in place of the one-line statement (A7-Q1, option A).

### Amendment A8 — connect the dots, at one size

| ID | Requirement |
|---|---|
| R46 | **(A8)** Android's splash shall draw the brand mark by its corners: four dots appear one after another, clockwise from the top left, then lines join them, 0.6 s in all. The last picture is the still mark, same size and place. |
| R47 | **(A8)** The mark on the app's splash shall be as big as the one Android draws (96 dp), so it moves without resizing. Only where the circle has no room for it (short windows, large text) may it be smaller, and then it shrinks during the move. |

### Amendment A9 — one calm splash with an orbit ring

| ID | Requirement |
|---|---|
| R48 | **(A9)** The splash shall show the plain circle of R32 with the brand mark in it (96 dp, as in R47), a thin ring around the circle with one bright dot at its top right, and "Pro Expense" below. No tagline and no other text; the two plain dots are gone. Ring and dot are decoration. |
| R49 | **(A9)** Circle, ring and name shall be centred on the screen as one group, moved up a little (28 dp, where the approved picture has it). On a short window the shift gets smaller before anything is cut off or shrinks. |
| R50 | **(A9)** Android's own splash shall show only the background colour of R33, without a mark. The user never sees a still logo first, nor the mark drawn dot by dot. |
| R51 | **(A9, movement replaced by R55)** On a cold start the mark fades in while it moves up from the centre of the screen into its place, and circle and name fade in with it; the ring then draws itself once, clockwise from the top right, led by the dot. After that the first screen fades in. With the data ready this ends within the 1.5 s of R40; a slow start keeps the finished splash. |
| R52 | **(A9)** When the app is still in memory, its screen shall appear directly, without the splash animation. |
| R53 | **(A9)** With reduce-motion on, the finished splash is shown at once and the first screen follows without a fade. |
| R54 | **(A9)** The intro slides and Profile Setup stay as they are, with their circle and two plain dots; the ring is on the splash only. While the first screen fades in, the splash takes no taps, and nothing but the lock screen is drawn when a PIN is set. |
| R55 | **(A10)** After the plain background of R50 the app shall show the finished splash of R48 at once, as a still picture: no part of it moves, grows or draws itself. With the data ready it stays 0.6 s, so that it is not a flash, and then the first screen fades in within the 1.5 s of R40; a slow start keeps the same picture. |

### Amendment A11 — one blue, one logo, the name

| ID | Requirement |
|----|-------------|
| R56 | **(A11)** The splash shall show the brand mark (92 dp, white) and under it "Pro Expense" (white), both on one flat colour: `#0277BD` in the light theme, `#0D4368` in the dark theme. No circle, ring, dot, tagline or gradient. Nothing is animated: when the splash ends, the first screen is there at once, without a fade. |
| R57 | **(A11)** Mark and name shall stand as one group in the exact middle of the screen. In a short window or with large text the mark gets smaller (never under 48 dp); the name is never cut. |
| R58 | **(A11)** Android's own first window shall have the same colour as the splash and no mark, so the colour does not change between the two. |
| R59 | **(A11)** When the app is still in memory, the logo is not shown again; if Android shows its coloured window, the screen follows it directly. A screen that is only built anew (rotation, language) shows none of the splash colour. |
| R60 | **(A11)** While the splash covers the screen, the icons of the status and navigation bars shall be white; afterwards they are as they were before. |

## Cases

| ID | Condition | Expected outcome | Checks |
|----|-----------|------------------|--------|
| C1 | Cold start, first launch | Splash → intro | R1, R2 |
| C2 | Cold start after setup | Splash → Home (or lock screen if PIN on) | R2 |
| C3 | Tap Skip on slide 1 | Profile Setup | R4 |
| C4 | Blank name, pick EUR, Start tracking | Greeting without a name; EUR persisted | R5, R6, R7 |
| C5 | Type "Maya" | Card reads "Hi, Maya" live | R6 |
| C6 | Draft expense exists on launch | Draft restore takes priority (US-ONB-5 S3) | R2 |
| C7 | Reduce-motion on | Splash static | R3 |
| C8 | **(A1)** Swipe through the intro | Six slides in the R10 order; the page indicator shows six dots; Skip is hidden only on the last | R4, R10 |
| C9 | **(A1)** Open slide 3 | "Money with friends" with its body copy and an illustration of two balances and Settle up | R11, R13 |
| C10 | **(A1)** Open slide 5 | "Reports" with its body copy and a month-total donut illustration with no category names; Journal follows as slide 6 and Get started leads to Profile Setup | R12, R4 |
| C11 | **(A1)** Font scale 200 % on slides 3 and 5 | Title and body wrap and stay fully visible; nothing is cut off | R11, R12 |
| C12 | **(A2)** Open the intro on a phone whose app language is English | Language control is visible on slide 1 and on every later slide; Skip and Next unchanged | R16, R21 |
| C13 | **(A2)** Open the choice, pick ไทย | The intro redraws in Thai on the same slide; ไทย is marked; More › Language later shows ไทย | R17, R19, R20 |
| C14 | **(A2)** Open the choice, pick Dark | The intro turns dark at once; the choice stays open; Skip/Get started still lead to Profile Setup in dark | R16, R18 |
| C15 | **(A2)** On slide 4 pick ไทย, then Get started and type a name | The intro stays on slide 4 after the language change; Profile Setup opens in Thai; a name typed before a second language change is still there; the language stays after relaunch | R19, R20 |
| C16 | **(A2)** Choice open, system back | The choice closes; the slide is unchanged; a second back moves to the previous slide (R15) | R22, R15 |
| C17 | **(A2)** Font scale 200 % with the choice open | All three languages and three themes remain reachable by scrolling; nothing cut off | R21 |
| C19 | **(A2)** Open the card on a phone set to Thai, nothing saved | Theme is listed first with System marked; the language is English (marked); the intro is still English | R17 |
| C20 | **(A2)** Open the card with more languages than fit | The language list scrolls inside the card with an edge fade; Theme stays visible at the top; the card fits the screen | R23 |
| C18 | **(A2)** Never touch the control | First launch behaves exactly as before: English, System theme, same routing, Skip and Get started | R16 |
| C21 | **(A4)** Tap the moon on any slide | The intro turns dark at once on the same slide, the moon is marked, nothing opens; More › Theme later shows Dark | R25 |
| C22 | **(A4)** Tap the language button | A popup with English, မြန်မာ, ไทย and no theme choice; English marked | R26 |
| C23 | **(A4)** Pick ไทย in the popup on slide 5 | The popup closes; slide 5 is shown in Thai with the theme unchanged | R26, R19 |
| C24 | **(A4)** Popup open, system back | The popup closes, the slide stays | R26, R22 |
| C25 | **(A4)** Look for Skip on all six slides | None; Get started on each leads to Profile Setup | R27 |
| C26 | **(A4)** Open slide 1 | "Core features are lifetime free. No ads." is visible, also at 200 % font scale by scrolling | R28 |
| C27 | **(A4)** Open slide 5, light and dark | The month calendar with the colours of the Reports screen; no donut | R29, R30 |
| C28 | **(A5)** Cold start in light and in dark | One background colour from the icon to the first screen; no flash of another colour | R32, R33 |
| C29 | **(A5)** First launch with reduce-motion on | Splash and Welcome change without movement | R33 |
| C30 | **(A5)** Go through all six slides | Illustration and title do not move up or down between slides | R34 |
| C31 | **(A5)** Add up the samples on Event Budget and Journal | They match the totals shown | R35 |
| C32 | **(A5)** Type a name and pick EUR, go back, then Get started again | The slide the user came from is shown; name and EUR are still there | R36 |
| C33 | **(A5)** Open a sheet on Profile Setup, press back twice | The sheet closes, then the intro is shown | R36 |
| C34 | **(A6)** Cold start on Android 12 or later | The mark is drawn once and moves into the circle, name and tagline appear, then the first screen | R38, R39 |
| C35 | **(A6)** Cold start before Android 12 | The finished mark, still, then the same hand-over | R38 |
| C36 | **(A6)** Theme Dark in the app, phone in light, open the app again | Dark from the first frame on Android 12 or later; no light frame once the app draws on older versions | R41 |
| C37 | **(A6)** Leave with back, open the app again at once | The mark, then the first screen, without the name | R40 |
| C38 | **(A6)** Open the app from a reminder | One splash, then the PIN lock or the screen the reminder points to | R39 |
| C39 | **(A6)** Change the language in the intro | The same slide returns; no splash is shown again | R39, R19 |
| C40 | **(A7)** Open the intro and go to the list | Six names in the R42 order, each ticked, with "Core features are lifetime free. No ads." or its equal | R42 |
| C41 | **(A7)** Tap a name in the list | Nothing happens | R44 |
| C42 | **(A7)** 200 % font scale, 320 dp width, Thai, Burmese | All six names can be read in full | R45 |
| C43 | **(A7)** Change theme or language while the list is shown | The same slide with the list in the new theme or language | R42, R19 |
| C44 | **(A8)** Open the app on Android 12 or later | Dots, then lines, then the finished mark, without a jump at the end | R46 |
| C45 | **(A8)** Compare both splashes on a usual phone, a 360×640 one and in landscape | Same size on the usual phone; on the others the mark stays inside the circle | R47 |
| C46 | **(A9)** Cold start, light and dark | Plain background, the mark moves up into the circle, the ring draws itself once and stops at the top right, then the first screen fades in | R48, R50, R51 |
| C47 | **(A9)** Leave the app and open it again at once | The screen directly, no splash animation | R52 |
| C48 | **(A9)** 360×640 phone, landscape, 200 % font | Circle, ring, dot and name whole and inside the screen | R48, R49 |
| C49 | **(A9)** Reduce-motion on | The finished splash at once, then the first screen | R53 |
| C50 | **(A9)** Cold start with a PIN | The lock screen fades in; Home is never seen, and a tap during the fade changes nothing behind it | R54 |
| C51 | **(A9)** Data takes longer than the animation | The finished splash stays, without a loading sign, then the first screen | R51 |
| C52 | **(A9)** First launch, go through the intro | Every slide looks exactly as before; no ring | R54 |
| C53 | **(A10)** Cold start, light and dark | Plain background, the finished splash at once, about 0.6 s later the first screen fades in; nothing on the splash moves | R48, R50, R55 |
| C54 | **(A10)** Data takes longer than 0.6 s | The same picture stays, without a loading sign, then the first screen | R55 |
| C55 | **(A11)** Cold start, light and dark | One blue from the first moment, then logo and name at once, about 0.6 s later the first screen at once; nothing moves or fades | R56, R58 |
| C56 | **(A11)** 360×640 phone, landscape, 200 % font | Logo and name whole, in the middle | R57 |
| C57 | **(A11)** Leave the app and open it again at once | No logo; at most the blue, then the screen directly | R59 |
| C58 | **(A11)** Rotate the phone or change the language | The same screen, no blue in between | R59 |
| C59 | **(A11)** Look at the status bar during and after the splash | White icons on the blue, then the usual ones | R60 |

C34, C35, C37, C44 and C45 are replaced by C46–C49; C46 and C51 by C53 and C54.

C3, C8, C9–C12, C14, C16–C18 and C20 are read with A4: no Skip, and the theme is not in the popup.

## Required verification

- Unit/Compose: slide order and count (C8); Skip routing unchanged (`OnboardingSkipRoutingTest`).
- Roborazzi baselines for all six slides, light and dark, plus 200 % font scale (C9–C11).
- `compose-product-auditor` pass; shared-component check (page indicator, nav row unchanged).
- Story update: US-ONB-1 carousel order (Step 4.5).
- **(A2)** Unit/Compose: the choice shows the More options, marks the current one, calls back with the selection (C12–C14, C18); system back order (C16). A fake language/theme repository proves persistence is the More store (C13, C15). Roborazzi baselines: intro with the control, the choice open, light and dark, 200 % font (C12, C14, C17). Language recreation keeps the slide and typed profile data (C15; instrumented or Robolectric recreate test). `compose-product-auditor` pass, navigation/back-stack proof (C16), shared-component check (reuse the More option rows), iOS compile (`verifyIosCompat`) if a `commonMain` contract changes. Story update: US-ONB-1 (new scenarios).
- **(A4)** Compose tests for C21–C26 and the state matrix (theme change and language change keep the slide; the popup never reopens after a language change). Roborazzi baselines for all changed slides, the popup, light and dark, 200 % font, 320 dp width and landscape. Wording guard for R28 in English, Thai and Burmese. Touch-target check with no new exception. `verifyIosCompat` through `verifyAll`. Story update: US-ONB-1.

- **(A5)** Compose tests for C30, C32 and C33, a check of the sample sums (C31), baselines for the splash, all slides and Profile Setup in light and dark, 200 % font, 320 dp and landscape. C28 needs a device or emulator, because the launch window is drawn by the system.
- **(A6)** Unit tests for the splash steps (order, warm start, slow data, no mark, reduce-motion) and for the saved launch theme; baselines for the splash of R32. The system's own drawing (C34–C38) needs a device or emulator.

- **(A7)** Compose tests for C40, C41 and C43; baselines of the slide with the list in light and dark, 200 % font, 320 dp, landscape, Thai and Burmese; a wording test that the six names match R42 in each language.
- **(A8)** The drawable played frame by frame and its last frame compared with the still mark (C44); the size rule per window (C45). The launch itself needs a phone.
- **(A9)** Unit tests for the launch steps (cold, warm, slow data, reduce-motion) and the ring position over time (C46, C47, C49, C51); a test that the splash takes no taps while it fades and that Home is not composed before unlock (C50); baselines of the splash half drawn and finished, light and dark, compact, landscape and 200 % font; the baselines of the intro slides do not change (C52). Android's own first moment needs a phone.
- **(A10)** A test that compares the splash frame by frame and finds no change until the first screen comes (C53, C54); the baselines of the finished splash do not change.
- **(A11)** Unit tests for the size rule (C56) and the launch kinds (C57, C58); a test that the launch window has the colour of the splash (C55); Compose tests that no frame is half splash and half screen, and for the bar icons (C55, C57, C59); baselines in light, dark, compact, landscape and 200 % font. Android's first moment and the bar icons are checked on a phone.

## Open questions

- **A9-Q1 Splash look.** Decided: plain circle with the orbit ring, no tagline; since A10 without movement.

- **A7-Q1 Where the list stands.** Decided: A, a card on Welcome.
- **A7-Q2 Which features are listed.** Decided: the six names of R42.
- **A5-Q1 Splash look.** Settled by the requester: S1, the app's own background.
- **A4-Q1 What "core features" covers.** Proposed: every feature in the app today.
- **A4-Q3 Language component.** Settled by the requester: full name on the button, popup directly below it.
- **A4-Q2 Symbol for System.** Settled by the requester: the computer screen of the reference picture.

- **A1-Q1 Slide set.** Settled and approved by the requester (2026-12-13): six slides, each feature separate.
- **A1-Q2 Shared Costs.** Proposed: the People slide replaces it; the split flow stays reachable from People and Add expense.

- **A2-Q1 How the choice opens.** Settled by the requester: a pill on every slide opening a floating card (variant A3), Theme on top and Language below it because the language list can grow.
- **A2-Q2 Profile Setup.** Should the control also appear on Profile Setup? Proposed: no — the intro is where the app is read; Profile Setup is one screen and More holds the rest.
- **A2-Q3 Phone language.** Settled by the requester: only the theme follows the phone (System default); the language stays English until the user picks one.
- **A2-Q4 Translations.** Thai and Burmese intro copy is still machine-drafted (A1). Proposed: unchanged; flagged for native review.

- **Q1 Splash progress.** The canvas has a short static accent line at the bottom, not a progress bar. Proposed: it is decoration; animate only when reduce-motion is off.
- **Q2 Locale default currency.** Proposed: map device region to currency, falling back to USD.
