# Pastille polish: design spec

> Working design document from development. Sections describe intent at the time of writing; not everything here has shipped. See [architecture.md](architecture.md) for storage and mechanics.

Source: the owner's two test-build screenshots, their reference app's list screen (layout only), `KeyboardPanel.kt`, `Theme.kt`, `PastilleImeService.kt`, `SnippetListScreen.kt`.

## Shipping split

- **Build A, quick polish (no schema change):** sections 1–5, plus section 6.1 (list row restyle). Ship first.
- **Build B, categories (Room migration):** sections 6.2–6.4. In build B, the keyboard's All/Pinned chips (section 3) are replaced by the category chip row (6.4).

## Root causes

- **Near-black icons:** the panel root is a `Column` with `.background(...)`, not a `Surface`, so `LocalContentColor` is never set and every untinted `Icon` falls back to `Color.Black`. This covers the clipboard, settings and back icons, and the placeholder icon on the blank screenshot tile.
- **"All" looks disabled:** it is. `enabled = showPinnedOnly` disables the chip exactly when it is the active filter. In the screenshots "All" is active (the visible snippets have no pin icon), so the selected chip gets the disabled style and the unselected "Pinned" chip looks lit.
- **The + is missing:** the FAB exists (`SnippetListScreen.kt:133`), but at `targetSdk 35` the keyboard covers it. The search field opens the keyboard, and the Scaffold doesn't pad for the IME.
- **Panel under the gesture bar:** the IME content ignores navigation-bar insets.
- **Dynamic colour** is already on in `Theme.kt` (Android 12+). Keep it; baseline M3 schemes below 12. Once content colour flows, the panel follows Material You in light and dark.

## 1. Insets and padding (`KeyboardPanel`)

- [ ] Root: `Surface(color = colorScheme.surfaceContainer, contentColor = colorScheme.onSurface)`, filling to the screen edge so the background runs under the gesture bar.
- [ ] Inner `Column` gets `Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))`.
- [ ] Inner padding, on top of the insets: 12dp horizontal, 8dp top, 8dp bottom.
- [ ] Toolbar row height: 48dp.
- [ ] Vertical gaps: 8dp toolbar → screenshots, 8dp screenshots → snippets.
- [ ] Grid and `LazyRow`: 8dp spacing.
- [ ] Screenshot `LazyRow`: `contentPadding = PaddingValues(horizontal = 12.dp)`. Remove the panel's horizontal padding from that row only, so thumbnails scroll to the edge instead of clipping at the padding.
- [ ] Snippet cards: 12dp inner padding (was 10dp), `heightIn(min = 56.dp)`.

## 2. Colour roles (the same roles in light and dark)

| Element               | Role                                                                                                            |
| --------------------- | --------------------------------------------------------------------------------------------------------------- |
| Panel background      | `surfaceContainer`                                                                                              |
| Toolbar icons         | `onSurfaceVariant` (inherited through the `Surface`; no hardcoded tint)                                         |
| Filter chips          | see section 3                                                                                                   |
| Snippet card          | `CardDefaults.cardColors(containerColor = surfaceContainerHighest)`; title `onSurface`, body `onSurfaceVariant` |
| Pin icon on card      | `primary` (unchanged)                                                                                           |
| Thumbnail placeholder | `surfaceContainerHigh`                                                                                          |
| Empty-state text      | `onSurfaceVariant`                                                                                              |
| "New" chip in toolbar | container `primary`, label and icon `onPrimary` (the one filled element on the panel, deliberately)             |

## 3. Toolbar

### All / Pinned filter chips

- [ ] Replace both `AssistChip`s with `FilterChip`s. Drop `enabled` entirely; both chips are always tappable.
- [ ] Never use the disabled state for selection. Disabled means "you can't tap this".

```kotlin
FilterChip(
    selected = !showPinnedOnly,          // "Pinned": selected = showPinnedOnly
    onClick = { showPinnedOnly = false },
    label = { Text("All") },
    leadingIcon = if (!showPinnedOnly) {
        { Icon(Icons.Filled.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
    } else null,
    colors = FilterChipDefaults.filterChipColors(
        containerColor = Color.Transparent,
        labelColor = colorScheme.onSurfaceVariant,
        selectedContainerColor = colorScheme.secondaryContainer,
        selectedLabelColor = colorScheme.onSecondaryContainer,
        selectedLeadingIconColor = colorScheme.onSecondaryContainer,
    ),
    border = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = !showPinnedOnly,
        borderColor = colorScheme.outlineVariant,
        selectedBorderColor = Color.Transparent,
    ),
)
```

| State      | Container                     | Label and icon         | Border               | Extra                    |
| ---------- | ----------------------------- | ---------------------- | -------------------- | ------------------------ |
| Selected   | `secondaryContainer` (filled) | `onSecondaryContainer` | none                 | leading check icon, 18dp |
| Unselected | transparent                   | `onSurfaceVariant`     | 1dp `outlineVariant` | no icon                  |

- [ ] 8dp between chips; default 32dp chip height.
- [ ] The check icon means selection doesn't rely on colour alone, so it survives a low-contrast dynamic `secondaryContainer`.
- [ ] `FilterChip` provides `selected` semantics, so TalkBack announces it. No extra work.

### Actions (right side, left to right)

- [ ] **New:** `AssistChip` with leading `Icons.Filled.Add`, label "New", colours `primary` / `onPrimary`. It opens the app straight into the editor (see section 4, deep link).
- [ ] **Save clipboard:** `IconButton` with `Icons.Outlined.ContentPasteGo` (fall back to `Icons.Outlined.AddCircleOutline` if it's missing from the icon set), wrapped in `TooltipBox` with `PlainTooltip { Text("Save clipboard as snippet") }`.
  - Feedback after saving: the new card appears first in the grid, and a `labelMedium` line in `onSurfaceVariant` reading "Saved from clipboard" shows under the toolbar for 1.5s. An IME can't use a Toast, so the feedback stays in the panel.
  - When the clipboard is empty, show "Clipboard is empty" in the same slot for 1.5s.
- [ ] **Open Pastille:** `Icons.Outlined.OpenInNew` with the tooltip "Open Pastille". Replaces `Settings`, which is wrong because the button opens the app, not settings.
- [ ] **Switch keyboard:** `Icons.Outlined.Keyboard` with the tooltip "Switch keyboard". Replaces `KeyboardBackspace`, which reads as "go back a screen" or "delete".
- [ ] Every action icon is `Outlined` so the set is consistent, and every icon button has a tooltip. The toolbar has no room for text labels except "New".

## 4. Adding snippets

### Deep link to the editor

- [ ] "New" (keyboard toolbar) and "New snippet" (keyboard empty state) launch `MainActivity` with an extra such as `EXTRA_OPEN_EDITOR = true` and `FLAG_ACTIVITY_NEW_TASK`. `MainActivity` routes straight to `SnippetEditorScreen` for a new snippet. Back from the editor returns to the list. Engineering to confirm whether `onOpenApp` already carries an extra or needs a new route.

### Keyboard empty state (replaces "Add your first snippet in the Pastille app")

- [ ] Centred `Column`, 24dp vertical padding:
  - `bodyMedium` "No snippets yet", `onSurfaceVariant`
  - 12dp spacer
  - `Row` with 8dp spacing: `FilledTonalButton("Save clipboard")` (disabled when the clipboard is empty) and `OutlinedButton("New snippet")` (deep link above).
- [ ] With the Pinned filter on and nothing pinned, show "No pinned snippets. Long-press a snippet to pin it." in `bodyMedium` / `onSurfaceVariant` instead, with no buttons.

### App (`SnippetListScreen`)

- [ ] FAB: `ExtendedFloatingActionButton(text = { Text("New snippet") }, icon = { Icon(Icons.Filled.Add, null) })`.
- [ ] Scaffold: `contentWindowInsets = WindowInsets.safeDrawing`; FAB gets `Modifier.imePadding()` so it sits above the keyboard.
- [ ] The search field doesn't autofocus on launch. An empty list doesn't need a keyboard.
- [ ] App empty state (replaces "No snippets yet. Tap + to add your first one."): centred `Column`, `bodyLarge` "No snippets yet" in `onSurfaceVariant`, 16dp spacer, `FilledTonalButton("New snippet")` that opens the editor (§23). Don't point at a control that isn't guaranteed to be on screen.
- [ ] With search active and no results: "No snippets match "<query>"" in `bodyMedium`, no button.

## 5. Screenshot thumbnails and the blank-tile placeholder

- [ ] Size 72dp square (screenshots show around 72dp; code says 64dp), `RoundedCornerShape(8.dp)`.
- [ ] Loading: a `surfaceContainerHigh` box with **no icon** and a subtle shimmer, alpha animating 0.6 → 1.0 over 900ms, `infiniteRepeatable`, `RepeatMode.Reverse`.
- [ ] Loaded: `Crossfade` (150ms) from the placeholder to the bitmap, `ContentScale.Crop`.
- [ ] Failed (bitmap still null after load completes): `Icons.Outlined.BrokenImage` at 20dp, tint `onSurfaceVariant`, centred on the `surfaceContainerHigh` box. Track loading and failed as separate states so a failure never shimmers forever.
- [ ] `contentDescription` stays `item.displayName` on the image; the placeholder has `contentDescription = null` with the tile's click label "Insert screenshot".

## 6. App list and categories (from the owner's reference app)

Take the structure, not the look: native Material 3, dynamic colour, Pastille's own type. Never copy content from the reference screenshot; it holds personal data.

What we deliberately **don't** take: the bottom nav. Pastille has one primary screen, so a three-item bar is chrome without destinations. Search stays in the top area. The pencil FAB becomes our extended FAB, since a label beats an icon for discoverability, which is the complaint we're fixing.

### 6.1 List rows — **Build A (quick polish)**

- [ ] Replace cards with flat rows in a `LazyColumn`, separated by `HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)`. No divider after the last row.
- [ ] Row: `Modifier.fillMaxWidth().clickable { openEditor(id) }.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)`, `heightIn(min = 72.dp)`. `Row` with content column `weight(1f)` and a trailing copy button.
- [ ] Content column, top to bottom:
  - Title: `titleMedium`, `onSurface`, `maxLines = 1`, ellipsis. If the title is blank, the body is the first line and gets no separate title.
  - 2dp spacer, then the body: `bodyMedium`, `onSurfaceVariant`, `maxLines = 3` collapsed.
  - **Show more:** only when the text actually overflows (detect via `onTextLayout { hasVisualOverflow }`). Render as a `TextButton`-styled `labelLarge` "Show more" in `primary`, on its own line under the body, 0dp start padding, `heightIn(min = 32.dp)`. Tapping it expands the row in place (`animateContentSize()`), and the label becomes "Show less". Don't append it inline at the end of the truncated text; inline links on truncated text are fiddly to hit and fight `Ellipsis`.
  - 6dp spacer, then a meta row: timestamp in `labelSmall`, `onSurfaceVariant` at 0.8 alpha; if pinned, an 8dp gap then `Icons.Filled.PushPin` at 14dp in `primary` with `contentDescription = "Pinned"`. In build B, the category name is also shown here (`labelSmall`) but only under the "All" tab.
- [ ] Timestamp format: relative for recent ("Just now", "5 min ago", "Yesterday"), then a locale short date (`DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)`). No seconds and no raw ISO. Use the updated time, falling back to created.
- [ ] Trailing copy: `IconButton` (48dp target) with `Icons.Outlined.ContentCopy` in `onSurfaceVariant`, `contentDescription = "Copy <title>"`, aligned to the row's vertical centre. On tap: copy to the clipboard and show a `Snackbar` "Copied". On Android 13+ the system shows its own clipboard confirmation, so skip the snackbar there.
- [ ] Long-press row: the existing pin/delete actions in a `DropdownMenu` (Pin / Unpin, Delete). Delete keeps its confirmation or undo snackbar, whichever exists today.
- [ ] Ordering stays as `sortSnippets` does it today: pinned first, then by recency.
- [ ] FAB: `ExtendedFloatingActionButton` "New snippet" with `Icons.Filled.Add` (section 4), always visible, with `imePadding()`. Give the list `contentPadding = PaddingValues(bottom = 88.dp)` so the last row's copy button is never under the FAB. The FAB collapses to icon-only while scrolling down and expands when scrolling up or at the top: `expanded` derived from `listState` (first visible index and offset compared with the previous frame). Never hide it outright.

### 6.2 Data — **Build B (categories)**

- [ ] Snippet gets an optional `categoryId: Long?` (null = uncategorised). New `Category` table: `id`, `name` (unique, case-insensitive), `position` (for tab order). Room migration that adds the column and table; existing snippets stay null. Engineering owns the schema shape and migration.
- [ ] Backup export/import carries categories and the snippet's category name. Import of an older backup must still work (no categories, everything uncategorised).

### 6.3 Categories in the app — **Build B**

- [ ] Under the top app bar: `PrimaryScrollableTabRow` (M3), `edgePadding = 16.dp`, `containerColor = colorScheme.surface`, indicator `primary`, selected label `primary`, unselected `onSurfaceVariant`, `titleSmall`. This is the native M3 equivalent of the reference's tab strip; don't build a custom pill.
- [ ] Tabs, in order: **All**, then each category by `position`. No "Uncategorised" tab; those snippets live under All. No "Pinned" tab (see the pinned decision below).
- [ ] Last item in the row: a trailing `IconButton` with `Icons.Outlined.Add`, `contentDescription = "New category"`, opening an `AlertDialog` with one `OutlinedTextField` ("Category name") and Create / Cancel.
- [ ] Manage categories (rename, delete, reorder): long-press a tab → `DropdownMenu` with Rename, Move left, Move right, Delete. Delete confirms with "Snippets in <name> move to All." Snippets are never deleted with their category.
- [ ] Hide the tab row entirely while no categories exist. Nobody should meet an empty "All" tab alone on day one; the "New category" entry then lives in the top app bar overflow menu.
- [ ] Selected tab persists across launches (`DataStore`), and resets to All if that category is deleted.
- [ ] The FAB's "New snippet" pre-fills the category of the current tab.
- [ ] Editor: a category field under the body as an `ExposedDropdownMenuBox` (label "Category", options "None" + categories + "New category…").
- [ ] Search runs across all categories regardless of the selected tab, and results show their category name in the meta row.

### Pinned: the decision

**Pinned becomes a sort, not a tab or filter.** Pinned snippets float to the top of whichever category you're in (this is already how `sortSnippets` orders them), with the pin glyph in the meta row and on keyboard cards. Reasoning: a Pinned tab duplicates items across tabs and makes "where does this live?" ambiguous; a filter plus categories is two filtering axes on a keyboard that has room for one. Pinning answers "what do I reach for most", and the top of the list already answers that.

- Build A keeps the All/Pinned `FilterChip`s from section 3, because there are no categories yet and pinning needs some visible payoff.
- Build B removes them.

### 6.4 Categories in the keyboard — **Build B**

- [ ] Replace the All/Pinned chips with a horizontally scrolling chip row: `LazyRow`, `horizontalArrangement = spacedBy(8.dp)`, `contentPadding = PaddingValues(horizontal = 12.dp)`, `weight(1f)` so it shares the 48dp toolbar row with the action icons on the right. Fade the row's trailing edge (16dp gradient from transparent to `surfaceContainer`) so it reads as scrollable.
- [ ] Chips: `FilterChip`s with exactly the selected/unselected styling in section 3 (`secondaryContainer` / `onSecondaryContainer` + check when selected; transparent, `outlineVariant` border, `onSurfaceVariant` when not). First chip "All", then categories by `position`. Single-select.
- [ ] When no categories exist, the row shows nothing and the action icons keep their place. No lone "All" chip.
- [ ] The keyboard remembers its own last category (separate from the app's) and scrolls the selected chip into view when it opens.
- [ ] "New" in the keyboard toolbar opens the editor with the current keyboard category pre-filled.
- [ ] Empty category in the keyboard: "Nothing in <name> yet" (`bodyMedium`, `onSurfaceVariant`) and `OutlinedButton("New snippet")` deep-linking to the editor with that category.
- [ ] Keyboard snippet cards stay cards (two-column grid, section 1). The flat-row style is for the app, where there is room to read; the keyboard is for tapping fast.

## 7. Manage in the keyboard — **Build C (keyboard-first management)**

The owner's steer: everything happens in the keyboard; the app is the secondary place. The constraint: Pastille has no typing keys, so **no text field ever appears in the panel**. All text comes from the host field, the clipboard, or the app.

Category chips in this section depend on Build B. Without B, the same flows ship with the category rows omitted. Whether C rides with A, B or alone is a product call; it is the largest of the three.

### 7.0 Panel rules for every state

- [ ] **One panel, swapping states, never dialogs or `ModalBottomSheet`.** An IME window can't host them cleanly. Below the toolbar the panel shows exactly one of: **Browse** (default), **Add**, **Snippet actions**, **Editing banner** (7.4). `AnimatedContent` with a 150ms fade + 8dp vertical slide.
- [ ] **Constant panel height** across states (the Browse height). Changing height makes the host app's layout jump on every tap.
- [ ] Every non-Browse state has a leading `IconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back")` in the toolbar in place of the chip row, and the state's title in `titleSmall`, `onSurface`. System back also returns to Browse.
- [ ] Transient feedback lives in a **status strip**: a 40dp row directly above the content, `surfaceContainerHighest`, `bodyMedium` `onSurface`, optional trailing `TextButton` in `primary` ("Undo", "Open"). It auto-dismisses after 4s (6s when it carries Undo). This replaces the 1.5s text line in section 3.
- [ ] **Secure and sensitive fields:** when the host field's `inputType` is a password variation (`TYPE_TEXT_VARIATION_PASSWORD`, `VISIBLE_PASSWORD`, `WEB_PASSWORD`, `NUMBER_VARIATION_PASSWORD`) or `IME_FLAG_NO_PERSONALIZED_LEARNING` is set, Pastille never reads the field. "From text field" is disabled with the supporting line "Not available in this field".

### 7.1 Add (replaces the toolbar's separate clipboard icon)

The toolbar collapses to one entry point. "New" (the `primary` `AssistChip`) opens **Add**. The standalone save-clipboard `IconButton` from section 3 is removed in this build, so there's one way in, not two that half-overlap.

Panel layout, **Add** state:

```
[←] New snippet
────────────────────────────────────────
 [icon] From text field                    ›
        "first two lines of host text…"
 [icon] From clipboard                     ›
        "first two lines of clipboard…"
 [icon] Write in Pastille app              ↗
────────────────────────────────────────
 Category   (None) (Games) (Work) …        ← Build B only
```

- [ ] Three `ListItem`s (M3), `containerColor = Color.Transparent`, each `heightIn(min = 64.dp)`, 16dp horizontal padding, full-row `clickable`:
  - **From text field:** leading `Icons.Outlined.TextFields`; headline "From text field" (or "From selection" when the host has a selection); supporting text is a 2-line preview in `bodySmall` `onSurfaceVariant`, ellipsised. One tap saves.
  - **From clipboard:** leading `Icons.Outlined.ContentPaste`; same preview pattern.
  - **Write in Pastille app:** leading `Icons.Outlined.EditNote`, trailing `Icons.AutoMirrored.Outlined.OpenInNew` at 18dp; deep-links to the editor (section 4).
- [ ] Empty source: row disabled (`ListItemDefaults.colors` disabled roles = `onSurface` at 0.38 alpha) with supporting text "Text field is empty" / "Clipboard is empty" / "Not available in this field" / "This app doesn't share its text". Never hide the row; a disabled row with a reason teaches how it works.
- [ ] Source reading order (implementation detail for Engineering to confirm): `getSelectedText(0)` if a selection exists, else `getExtractedText(ExtractedTextRequest(), 0)?.text`, else `getTextBeforeCursor(N) + getTextAfterCursor(N)`. Read when Add opens and again on `onUpdateSelection`, so the preview is live.
- [ ] **Category row (Build B):** under a `HorizontalDivider`, a `labelMedium` "Category" then a single-select `FilterChip` `LazyRow` (styling from section 3), first chip "None", preselected to the Browse tab's current category. The chosen category applies to whichever source is tapped next. Categories can't be _created_ here (no typing); the last chip is an `AssistChip` "New in app" with an `OpenInNew` icon.
- [ ] **On save:** return to Browse, scroll to the new card, give it a 600ms `secondaryContainer` highlight that fades out, and show the status strip "Saved "<title>"" + "Undo".
- [ ] **Duplicate:** if identical text already exists, don't create a second one. Status strip: "Already saved as "<title>"" + "Show", which scrolls to and highlights it.
- [ ] **Host field untouched:** saving never clears or edits the host field.

**Auto title**

- [ ] Title = first non-blank line, trimmed, cut at 40 characters on a word boundary with "…". If the text is a single line of 40 characters or fewer, the title stays blank and the card shows the body alone (same rule as the list rows in 6.1), to avoid a title that repeats the body.
- [ ] Titles are edited in the app only.

### 7.2 Snippet actions (long-press a card)

Long-press opens **Snippet actions** for that snippet. Tap still inserts, unchanged. Give long-press haptic feedback (`HapticFeedbackType.LongPress`).

Panel layout, **Snippet actions** state:

```
[←] <title or first line>
────────────────────────────────────────
 "preview of the text, up to 3 lines…"
────────────────────────────────────────
 (📌 Pin)   (✎ Edit)   (🗑 Delete)
────────────────────────────────────────
 Category   (None) (Games) (Work) …        ← Build B only
```

(The emoji in the diagram stand for the Material icons named below.)

- [ ] Preview: `bodyMedium`, `onSurfaceVariant`, `maxLines = 3`, 16dp horizontal padding, 8dp vertical, inside a `surfaceContainerHigh` rounded box (12dp corners).
- [ ] Action row: three equal-width `FilledTonalButton`-style vertical buttons (icon 24dp over a `labelMedium` label, `heightIn(min = 64.dp)`, 8dp gaps):
  - **Pin / Unpin:** `Icons.Outlined.PushPin` / `Icons.Filled.PushPin`. Toggles immediately, stays in this state, label flips. Status strip "Pinned" / "Unpinned".
  - **Edit:** `Icons.Outlined.Edit`. Opens the edit chooser (7.3).
  - **Delete:** `Icons.Outlined.Delete`, colours `errorContainer` / `onErrorContainer`. No confirmation step: delete immediately, return to Browse, status strip "Deleted "<title>"" + "Undo" (6s). Undo restores the same id, pin and category.
- [ ] **Move to category (Build B):** the same category chip row as Add, with the snippet's current category selected. Tapping a chip moves it at once, and the status strip says "Moved to <name>". There's no Save button; every action here is immediate and reversible.
- [ ] TalkBack: these actions are also exposed as `customActions` on each card (`semantics { customActions = listOf(Pin, Edit, Delete) }`), so a screen-reader user doesn't depend on the long-press.

### 7.3 Edit

The text itself can't be edited in the panel. The **Edit** button opens a two-row chooser in the same panel state:

- [ ] **"Edit in Pastille app"** (`ListItem`, `OpenInNew`): deep-links to `SnippetEditorScreen` for that id. Reliable; the default; listed first.
- [ ] **"Edit in this text field"** (`ListItem`, `Icons.Outlined.Keyboard`, supporting text "Uses your other keyboard", marked **experimental**, shown only when the host field is not secure; see 7.4).

### 7.4 Experimental: edit through the host field and the previous keyboard ⚠ feasibility unconfirmed

There's no clean way to type _inside_ the panel. Android runs one IME at a time, and `switchToPreviousInputMethod()` hides Pastille entirely. The workable version uses the host field as the editor:

1. "Edit in this text field" inserts the snippet text at the cursor (`commitText`), stores a **pending edit** (snippet id + inserted range) in DataStore, and calls `switchToPreviousInputMethod()`.
2. The user edits the text with their normal keyboard and switches back to Pastille (globe key or IME switcher).
3. Pastille opens in the **Editing banner** state: a `secondaryContainer` banner, 56dp, with "Editing "<title>"", a `FilledTonalButton("Save from field")` and a `TextButton("Discard")`. "Save from field" replaces the snippet's text with the current field text (same read order as 7.1) and auto-retitles only if the title was auto-generated. It does **not** delete the text from the host field; the owner removes it themselves.
4. The pending edit expires after 10 minutes or when the host app or field changes (`EditorInfo.packageName` / `fieldId`), after which the banner doesn't appear.

Risks for engineering:

- Whether the IME service is destroyed on switch, so the state must live in DataStore, not memory.
- Whether `fieldId` is stable enough to match.
- Leaving text in the user's message field is a real footgun, for example hitting send by accident.

Recommendation: ship 7.1–7.3 without this. Build 7.4 only if the owner finds the app hop annoying in practice.

### 7.5 What stays app-only

- [ ] Creating, renaming, reordering and deleting **categories** (needs typing).
- [ ] Editing a snippet's **title or text** (except via the 7.4 experiment).
- [ ] Import / export and permissions.

The toolbar's "Open Pastille" icon stays for these. Every app-only action in the panel carries the `OpenInNew` glyph, so it's predictable when the keyboard is about to hand off.

## 8. App header — **Build A (quick polish)**

(Numbered §8 because §7 is already the keyboard-management section.)

The current `TopAppBar` has "Pastille" at default title weight and two bare arrows, which nobody can decode. Replace it with a wordmark header that collapses.

### 8.1 Component and behaviour

- [ ] `LargeTopAppBar` with `TopAppBarDefaults.exitUntilCollapsedScrollBehavior(snapAnimationSpec = null)`, wired via `Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)` on the `Scaffold`. **The header moves only when the list scrolls** (issue #8): the bar gets the behaviour through a wrapper that reports `isPinned = true`, which in M3 1.3 only switches off the bar's own `draggable`, so a drag or a wobbly tap on the header does nothing. No snap: a gesture that stops half-way leaves the header half-way, and the wordmark never resizes on its own.
- [ ] Expanded state (at rest, top of list): the wordmark sits bottom-left, 16dp start. Collapsed (scrolled): it settles into the 64dp bar beside the actions. The large title also collapses on short lists: dragging a list too short to scroll still feeds the header through nested scroll.
- [ ] Build B: the category `PrimaryScrollableTabRow` sits **below** the app bar in the `topBar` slot (`Column { LargeTopAppBar; TabRow }`) and stays pinned; only the large title collapses.
- [ ] `windowInsets = TopAppBarDefaults.windowInsets` (status bar), which is the default. The app is edge-to-edge at targetSdk 35, so don't add manual status-bar padding.

### 8.2 Wordmark typography

- [ ] Expanded: `MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)`, which is 32sp bold with slightly tightened tracking. Bold is what gives it presence; size alone just reads loud.
- [ ] Collapsed: `titleLarge.copy(fontWeight = FontWeight.Bold)` (22sp). `LargeTopAppBar` takes a single `title` slot, so drive the style from `scrollBehavior.state.collapsedFraction`: lerp the font size from 32 to 22sp and keep the weight bold throughout.
- [ ] **The pastille mark:** a 10dp filled circle in `colorScheme.primary` before the word, 8dp gap, vertically centred on the cap height (`Modifier.offset(y = 1.dp)` if it sits low). It's the brand's one ornament, it echoes the name, and it carries Material You colour into the header. Keep it at 10dp in both states. `contentDescription = null`; it is decoration.
- [ ] Text "Pastille", system font (Roboto / Google Sans per device). No custom font in Build A.

### 8.3 Actions (right side)

Replace the two arrows with:

- [ ] **Search:** `IconButton(Icons.Outlined.Search, "Search snippets")`. It opens an M3 `SearchBar` in expanded mode (full-screen, `inputField` focused, IME open by intent). Results show the 6.1 row style across all categories. The in-content `OutlinedTextField` search is **removed**, which also fixes the IME covering the FAB on launch (section 4): nothing focuses a text field until the user asks.
- [x] **Overflow:** `IconButton(Icons.Filled.MoreVert, "More options")`, opening a `DropdownMenu` with leading icons in `onSurfaceVariant`. **It follows the mode on screen** (Iris, 2026-10-28; Erwann: « Un nouveau folder ça dépend de sticker ou prompt, pas des settings global »): what acts on one kind shows only in that mode, then a divider, then what belongs to the whole app.
  - Three doors (Iris, 2026-10-28, after Erwann: « Y'a un truc que j'aime pas dans ce menu »): "Reorder" (`SwapVert`, the mode on screen; Stickers have no folders), "Bin" (always shown, "Bin (N)" once it holds something, Erwann, 2026-10-28), "Settings". "Keyboard setup" (`Keyboard`, `ACTION_INPUT_METHOD_SETTINGS`) shows last only while Pastille isn't an enabled keyboard. No divider: three items need no grouping. One family (Rounded), one tint (`onSurfaceVariant`, disabled at 38%), a 12dp card offset 8dp from the edge.
  - Import, Export and Share a backup live in Settings › Backup, below the sync rows: the menu repeated Settings, and one-off copies sit beside syncing.
  - **Not in the menu:** "New folder" lives only at the end of the folder row ("+ Add", §14.5), beside the folders it makes; a second door in the overflow showed it on Stickers too. "Try the keyboard" is gone from the app (Erwann, 2026-10-28: « On s'en fout de tester le clavier dans les settings »); any text field tests it. "Last crash report" lives in Settings › About (§12), beside the version a bug report needs.

### 8.4 Colour roles

| Element                           | Role                                                                   |
| --------------------------------- | ---------------------------------------------------------------------- |
| Bar container, expanded           | `surface`                                                              |
| Bar container, collapsed/scrolled | `surfaceContainer` (`LargeTopAppBar` colours `scrolledContainerColor`) |
| Wordmark                          | `onSurface`                                                            |
| Pastille mark                     | `primary`                                                              |
| Action icons                      | `onSurfaceVariant`                                                     |
| Menu container / items            | defaults (`surfaceContainer` / `onSurface`)                            |

The colour change on scroll is the elevation cue, so no shadow is needed. These are the same roles in light and dark, with dynamic colour on Android 12+.

### 8.5 Keyboard panel header

**No separate header row.** The 48dp toolbar already is the panel's header, and every extra dp there is taken from the host app's screen. One touch only: when the toolbar has no chips to show (no categories in Build B, or the Build A state before pinning matters), the leading slot shows the 8dp pastille mark plus "Pastille" in `titleSmall`, bold, `onSurface`, so the panel identifies itself instead of starting with a gap. Whenever chips exist, the chips take the slot.

## 9. Share → Pastille — **Build C (dev.3)**

Pastille becomes a share target: text, links and images shared from any app are saved as snippets. Tap-only, no typing.

### 9.0 The call: save first, adjust after

Sharing **saves immediately**, then shows a small bottom sheet that confirms the save and offers adjustments (Pin, category, Undo).

- A straight save with a Toast is fast but strands Pin and category.
- A sheet that waits for a Save button adds a tap to every share.

Save-first costs zero taps for the common case, and one tap per adjustment otherwise.

- [ ] Implementation shape (Engineering to confirm): a dedicated `ShareActivity` with a translucent theme (`Theme.Material3.DayNight.NoActionBar` + `windowIsTranslucent`, `windowBackground` transparent), hosting a Compose `ModalBottomSheet`. The source app stays visible behind the scrim. `excludeFromRecents="true"`, `taskAffinity=""`, finishes when the sheet is dismissed.
- [ ] No auto-dismiss timer. The user leaves by tapping outside, swiping down, pressing back, or tapping "Done", which is one tap whatever happens. A sheet that vanishes while you're reading it is worse than one that waits.

### 9.1 Sheet layout (all types)

```
            ───                              ← drag handle
 ● Saved to Pastille                 Undo
┌──────────────────────────────────────┐
│ <auto title>                          │   ← preview (varies by type, 9.2–9.4)
│ <body preview / thumbnail>            │
└──────────────────────────────────────┘
 (📌 Pin)  (None) (Games) (Work) …           ← Pin + category chips (Build B)
 Edit in Pastille ↗                   [Done]
```

(The 📌 in the diagram stands for the `Icons.Outlined.PushPin` chip below.)

- [ ] `ModalBottomSheet(containerColor = surfaceContainerLow, dragHandle = { BottomSheetDefaults.DragHandle() })`. Content padding: 24dp horizontal, 8dp top, 16dp bottom, plus `WindowInsets.navigationBars`.
- [ ] **Header row (56dp):** the 8dp `primary` pastille dot, 8dp gap, `titleMedium` "Saved to Pastille" in `onSurface`. Trailing `TextButton("Undo")` in `primary`.
- [ ] **Preview:** a `surfaceContainerHigh` box, 12dp corners, 12dp inner padding. Contents per type below.
- [ ] **Chip row (16dp above, `LazyRow`, 8dp spacing):**
  - First chip: a Pin `FilterChip` with leading `Icons.Outlined.PushPin` (filled when selected), label "Pin". Styling as §3.
  - Build B: a 1dp × 24dp `outlineVariant` vertical divider, then single-select category chips ("None" + categories). "None" is preselected unless the keyboard's last category is set.
  - Every tap applies instantly. There is no save step.
- [ ] **Bottom row (16dp above):**
  - Leading `TextButton("Edit in Pastille")` with trailing `Icons.AutoMirrored.Outlined.OpenInNew` at 18dp. Opens the editor for this snippet (the §4 deep link) and finishes the share activity.
  - Trailing `FilledTonalButton("Done")`.
- [ ] TalkBack: announce "Saved to Pastille" on open (`liveRegion = Polite` on the header).

### 9.2 Text

- [ ] Source: `ACTION_SEND`, `text/plain`, with `EXTRA_TEXT`. Use `EXTRA_SUBJECT` when present.
- [ ] Title: `EXTRA_SUBJECT` if non-blank, otherwise the §7.1 auto-title rule (first line, 40 characters, blank when the text is a short single line).
- [ ] Preview: title in `titleSmall` `onSurface` (if any), then the text in `bodyMedium` `onSurfaceVariant`, `maxLines = 4`, ellipsis.
- [ ] Very long text: save up to 50,000 characters. Above that, save the first 50,000 and add a `labelSmall` line under the preview: "Long text — saved the first 50,000 characters".

### 9.3 Links

A link is detected when the shared text contains exactly one URL (`Patterns.WEB_URL`). Many apps send "Page title\nhttps://…" or "Some text https://…".

- [ ] Snippet text = the whole shared text, unchanged, so insertion reproduces exactly what was shared.
- [ ] Title, in priority order:
  1. `EXTRA_SUBJECT`
  2. the non-URL text, if any (auto-title rule)
  3. the host without `www.` plus the first path segment, e.g. `example.com/recipes`
- [ ] **No network fetch for page titles.** It would be slow, it would need the `INTERNET` permission Pastille shouldn't have, and it would leak what you share.
- [ ] Preview:
  - title in `titleSmall`
  - a row with `Icons.Outlined.Link` at 16dp and the host in `labelMedium`, both `primary`
  - the full URL in `bodySmall` `onSurfaceVariant`, `maxLines = 1`, middle ellipsis (`TextOverflow.MiddleEllipsis` if available, else end)
- [ ] Shared text holding several URLs: treat it as plain text (9.2).

### 9.4 Images ⚠ needs image snippets (model change)

Snippets are text-only today (`SnippetEntity`: title, text, pinned, timestamps). Saving an image needs an image snippet type: a nullable `imagePath` pointing at a **copy in app-private storage**. A shared `content://` URI is a temporary grant and goes dead after the share. Do this in the same Room migration as Build B categories, not as a second migration. Engineering owns the schema. If images can't make dev.3, ship 9.2–9.3 and leave the image intent filters out, rather than accepting a share that then fails.

**One image** (`ACTION_SEND`, `image/*`, `EXTRA_STREAM`)

- [ ] Copy the image on a background dispatcher. Downscale to a 2048px long edge and keep the original format (PNG stays PNG, which matters for screenshots).
- [ ] Title: `EXTRA_TEXT` first line if present (some apps send a caption), otherwise the display name if it's meaningful, otherwise "Image · <date>" using the §6.1 date format. A name counts as not meaningful when it matches `IMG_\d+`, `Screenshot_\d+`, `PXL_\d+` or a UUID.
- [ ] Preview: thumbnail 96dp tall, width by aspect ratio up to the full width, 8dp corners, `ContentScale.Fit` on `surfaceContainerHighest`, with the title beside it in `titleSmall`. While copying, use the shimmer placeholder from §5, and the header reads "Saving…" with Undo disabled.

**Several images** (`ACTION_SEND_MULTIPLE`, `image/*`)

- [ ] Each image becomes its own snippet. Grouping them would invent a concept the keyboard doesn't have.
- [ ] Header: "Saved 4 images".
- [ ] Preview: a row of up to four 64dp square thumbnails, 8dp spacing and 8dp corners. If there are more, the fourth tile is a `surfaceContainerHighest` tile reading "+N" in `titleMedium`.
- [ ] Pin and category apply to the whole batch. Undo removes the whole batch.
- [ ] Cap at 20 per share. Over that, save the first 20 and the header reads "Saved 20 of 34 images".

**Mixed** (`EXTRA_STREAM` + `EXTRA_TEXT`)

- [ ] Save as an image snippet with the text as its caption/title, not as two snippets.

**In the keyboard**

- [ ] Image snippets appear in the snippet grid as cards with a 56dp-tall thumbnail and the title under it. Tapping inserts the image the same way screenshots are inserted today.

### 9.5 Confirmation, duplicates, undo, failure

- [ ] **Undo:** deletes what was just saved, including its stored image copies. The header changes to "Removed" in `onSurfaceVariant`, the chips and preview fade to 0.38 alpha, and the sheet closes after 800ms. Undo is available until the sheet closes; after that, deleting happens in the keyboard (§7.2) or the app.
- [ ] **Duplicate text:** if identical text already exists, don't save again. The header becomes "Already in Pastille". Pin and category act on the existing snippet, and Undo is hidden because nothing was created.
- [ ] **Failure** (unreadable stream, unsupported type): the header becomes "Couldn't save this" in `error`, with a one-line reason in `bodySmall` underneath. Only "Done" is shown.
- [ ] **Empty share** (no text, no stream): same failure sheet, reason "Nothing to save".

### 9.6 Share-sheet label and icon

- [ ] `ShareActivity` `android:label="Save to Pastille"`. The system share sheet shows that under the app icon, which says what will happen. The app name alone wouldn't.
- [ ] Icon: the launcher icon (default). No separate share icon; the stacked pastilles are the recognisable part.
- [ ] Intent filters:
  - `SEND` with `text/plain`
  - `SEND` with `image/*` (only if 9.4 ships)
  - `SEND_MULTIPLE` with `image/*` (only if 9.4 ships)
  - Not `*/*`. Accepting files we can't save is how a share target loses trust.
- [ ] Optional later (Build B+): sharing shortcuts per category ("Pastille · Work") via `ShortcutManagerCompat` + `shortcuts.xml` `share-target`, so a category can be picked from the share sheet's direct-share row. Only the three most recently used categories. Not for dev.3.

## 10. dev.3 feedback: modes, Gboard look, folders, titles — **dev.3, overrides earlier sections**

Source: the owner on the dev.3 preview. Where this conflicts with §1–§9, **§10 wins**. Overridden:

- §2: the "New" chip colour
- §3: the toolbar
- §1: screenshots and cards sharing one panel
- §6.3 and §6.4: category tabs and chips become folders
- §7.1: the blank-title rule, and the standalone clipboard icon
- §7.0: state-change motion (now §10.6)

UI copy says **"folder"** everywhere. Code can keep `category`.

### 10.1 Keyboard layout: one mode at a time

```
[ Snippets | Images ]              (+)  ⚙  ⌨     ← 48dp toolbar
[← Work · 6]                                     ← 40dp folder bar, only inside a folder (Snippets)
[Screenshots] [Camera] [Downloads] …             ← 40dp source chips, only in Images
┌────────────────────────────────────────────┐
│ content area, fixed 224dp, scrolls inside   │
└────────────────────────────────────────────┘
```

- [ ] **Mode switch:** `SingleChoiceSegmentedButtonRow` with two `SegmentedButton`s, labels "Snippets" and "Images" (`labelLarge`), no icons. The default selected check is fine. 40dp tall, leading slot of the toolbar.
- [ ] Colours: `SegmentedButtonDefaults.colors(activeContainerColor = secondaryContainer, activeContentColor = onSecondaryContainer, inactiveContainerColor = Color.Transparent, inactiveContentColor = onSurfaceVariant, activeBorderColor = outlineVariant, inactiveBorderColor = outlineVariant)`.
- [ ] The mode persists in DataStore and defaults to Snippets.
- [ ] **Snippets mode:** the folder bar (only inside a folder) plus the title-button grid (10.5). No screenshots anywhere.
- [ ] **Images mode:** the image-source chips row, as built (single-select `FilterChip`s, §3 styling), plus a 3-column `LazyVerticalGrid` of thumbnails, 8dp spacing, 6dp corners. Thumbnails are square, `aspectRatio(1f)`, with the §5 shimmer and broken states. No folders here. The + button is hidden; images arrive by share (§9) or screenshot.
- [ ] **Constant height:** the toolbar plus a fixed **224dp content area** in both modes, so switching never makes the host app jump. The 40dp folder or source row is inside those 224dp, not added on top. Empty states centre in the same area.
- [ ] Switching modes: see the motion spec in §10.6.

### 10.2 Toolbar (replaces §3 actions)

- [ ] Right side, left to right:
  - **Add:** `FilledTonalIconButton` (40dp) with `Icons.Filled.Add`, colours `secondaryContainer` / `onSecondaryContainer`, tooltip "New snippet". Opens the §7.1 Add state, pre-filled with the current folder. Snippets mode only.
  - **Open Pastille:** `IconButton` with `Icons.Outlined.Settings`, tooltip "Open Pastille". Opens the app's main screen.
  - **Switch keyboard:** `Icons.Outlined.Keyboard`, tooltip "Switch keyboard". A tap returns to the usual keyboard; a long press opens Android's keyboard picker (TalkBack: "Choose a keyboard"), on a 48 dp round target since `IconButton` has no long press.
- [ ] **Remove** the standalone save-clipboard icon (`ContentPasteGo`). Clipboard saving lives in the Add state's "From clipboard" row (§7.1). Two adjacent icons for adding was the confusion.
- [ ] I'm reversing my §3 call on the gear: on a keyboard the gear is _the_ convention for "go to this keyboard's app" (Gboard does exactly this), and the convention beats literal semantics. `OpenInNew` stays only on text links that say where they go ("Edit in Pastille ↗").
- [ ] Width check at 360dp: segmented about 176dp, Add 40dp, two icons 96dp, padding 24dp, about 336dp in total. If the label scale pushes past that (large font settings), the segments drop to icons only (`Icons.Outlined.ShortText` and `Icons.Outlined.Image`, with the same content descriptions). Decide with `BoxWithConstraints` at < 360dp available.

### 10.3 Looking at home next to Gboard

**Not achievable:** reading Gboard's actual theme. It's private to Gboard; there's no API or shared setting. Custom Gboard themes (photo backgrounds, solid colour themes, the "key borders" toggle) can't be followed.

**Achievable:** Gboard's default theme _is_ Material You from the wallpaper. With dynamic colour on (it already is), using the same tonal roles as Gboard makes Pastille sit beside it as a sibling. Roles:

| Gboard element                | Pastille element                                 | Role, light              | Role, dark           |
| ----------------------------- | ------------------------------------------------ | ------------------------ | -------------------- |
| Keyboard background           | Panel background                                 | `surfaceContainer`       | `surfaceContainer`   |
| Letter keys                   | Title buttons, folder buttons                    | `surfaceContainerLowest` | `surfaceBright`      |
| Function keys (shift, delete) | Add button, active segment                       | `secondaryContainer`     | `secondaryContainer` |
| Enter key                     | (nothing; only one accent, and we don't need it) | —                        | —                    |
| Key labels                    | Button text                                      | `onSurface`              | `onSurface`          |
| Toolbar icons                 | Toolbar icons                                    | `onSurfaceVariant`       | `onSurfaceVariant`   |

- [ ] Add a `keySurface` helper: `if (isDark) surfaceBright else surfaceContainerLowest`. That's the "raised key on a tinted tray" look; cards on `surfaceContainerHighest` read as cards, not keys.
- [ ] **Shapes:** keys are rounded rectangles, `RoundedCornerShape(8.dp)`, not pills. Chips stay M3 default (8dp). Tune against their phone; Gboard versions vary between about 6 and 10dp.
- [ ] **Icons:** `Icons.Outlined` throughout, 24dp. Gboard uses outlined Material Symbols at regular weight. No filled icons in the toolbar.
- [ ] **No elevation or shadows** on buttons, matching Gboard's flat keys.
- [ ] **Dark/light** follows the system (`isSystemInDarkTheme()`), as Gboard's default does.
- [ ] **Nav-bar strip:** in the screenshot the strip under the panel (⌄ and keyboard switcher) is black while the panel is grey. The panel background must extend under the navigation bar (§1). Set the IME window's navigation bar colour to transparent (`window.window?.let { WindowCompat.setDecorFitsSystemWindows(it, false); it.navigationBarColor = Color.TRANSPARENT }`), so the strip shows `surfaceContainer` like Gboard's does. Engineering to confirm on API 35 behaviour.
- [ ] **Optional, not dev.3:** a Settings toggle "Match keyboard with key borders" for people who use Gboard's key borders, adding a 1dp `outlineVariant` border to keys. Only if the owner asks.

### 10.4 Folders (replaces §6.3 tabs and §6.4 chip row)

One level only, no nesting. A snippet is either at the top level (no folder) or in exactly one folder.

**Keyboard (Snippets mode)**

- [ ] **Top level:** folder buttons first (alphabetical, case-insensitive), then top-level snippets (pinned first, then recent; §6.1 ordering). Same grid, same button size (10.5).
- [ ] **Folder button:** `keySurface`, leading `Icons.Outlined.Folder` at 18dp in `onSurfaceVariant`, 8dp gap, name in `titleSmall` `onSurface` with ellipsis, trailing count in `labelSmall` `onSurfaceVariant`. Tap opens the folder.
- [ ] **Inside a folder:** the 40dp folder bar appears at the top of the content area: `IconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back to all snippets")`, then folder name in `titleSmall`, then " · 6" count in `labelMedium` `onSurfaceVariant`. Below it, that folder's snippets.
- [ ] **Back:** the arrow, or the system back gesture while inside a folder. Intercept `KEYCODE_BACK` in `PastilleImeService.onKeyDown` only while not at top level; otherwise let back hide the keyboard as usual.
- [ ] The keyboard reopens in the folder you were last in. Folder state persists in DataStore; it resets to top level if that folder is deleted.
- [ ] Moving a snippet: the §7.2 long-press actions keep the single-select chip row, labelled "Folder", first chip "None (top level)".
- [ ] Creating, renaming and deleting folders stays in the app (needs typing).

**App**

- [ ] **List screen top level:** folder rows first, then top-level snippet rows (§6.1 style).
  - Folder row: `ListItem` with leading `Icons.Outlined.Folder` in `onSurfaceVariant`, headline = name (`titleMedium`), supporting text "6 snippets", trailing `Icons.AutoMirrored.Outlined.KeyboardArrowRight`. Same hairline dividers.
- [ ] **Folder screen:** a new destination.
  - Top bar: a `TopAppBar` (not large) with a back arrow and the folder name in `titleLarge`, plus an overflow with "Rename folder" and "Delete folder". Delete confirms: "Snippets in Work move to the top level." Snippets are never deleted with a folder.
  - FAB "New snippet" pre-fills this folder.
- [x] **New folder:** the folder row's "+ Add" chip (§14.5), with an `AlertDialog` containing one text field. Not in the overflow (§8.3).
- [ ] **Search** (§8.3) searches everything, with the folder name in each result's meta row.

### 10.5 Titles, and title-only buttons in the keyboard

**Every snippet has a title** (replaces the §7.1 "blank when short" rule)

- [ ] Wherever a snippet is created without a typed title (clipboard, Add from field, share, the editor left blank), store an auto title: first non-blank line, trimmed, cut at 40 characters on a word boundary with "…". A short single line becomes its own title.
- [ ] **Backfill:** existing snippets with a blank title get the auto title once, at app start after upgrade (one-off, idempotent). Engineering to place it: migration or startup task.
- [ ] **Identical titles in the same folder:** append " 2", " 3"… Three buttons with the same title are indistinguishable. Also keep the §7.1 duplicate-text check; the screenshot's three cards look like the same clipboard saved three times.

**Editor (`SnippetEditorScreen`)**

- [ ] Fields, in order:
  - `OutlinedTextField` label "Title", `singleLine`, supporting text "Shown on the keyboard button". When empty, the placeholder shows the live auto title in `onSurfaceVariant`.
  - 16dp gap.
  - `OutlinedTextField` label "Content", `minLines = 6`, fills the remaining height.
  - 16dp gap.
  - The "Folder" dropdown (§6.3 `ExposedDropdownMenuBox`, options "None (top level)" + folders).
- [ ] New snippet: focus goes to **Content** (you paste or type the content first; the title follows). Editing an existing snippet: no autofocus.
- [ ] Saving with an empty title stores the auto title.

**Keyboard buttons** (replace `SnippetCard` content cards in the keyboard)

- [ ] 2-column `LazyVerticalGrid`, 8dp spacing.
- [ ] Each snippet is a `Surface(onClick = insert, shape = RoundedCornerShape(8.dp), color = keySurface)`, `height(48.dp)`, 12dp horizontal padding. Row:
  - optional `Icons.Filled.PushPin` at 14dp in `primary` + 6dp gap
  - optional `Icons.Outlined.Image` at 18dp in `onSurfaceVariant` for image snippets
  - **title only**: `titleSmall`, `onSurface`, `maxLines = 1`, ellipsis
- [ ] **Tap** inserts the content (text, or image via the existing commit path). **Long-press** opens §7.2 actions, whose preview is where the content shows.
- [ ] `semantics`: `contentDescription = "Insert <title>"`, plus the §7.2 custom actions.
- [ ] The 224dp area fits 4 rows (4 × 48 + 3 × 8) at the top level, 3 rows inside a folder (below the folder bar), and scrolls beyond that.
- [ ] Empty states (§4, §6.4) keep their wording, centred in the 224dp area, with "folder" instead of "category": "Nothing in Work yet".

### 10.6 Motion (replaces the §7.0 transition)

There are three motions, and each has a different meaning, so they never blur together:

- **Modes slide sideways**, because they sit side by side in the switch.
- **Folders zoom**, because you go _into_ them.
- **Add and actions rise**, because they come up over the browse view.

Everything is about 220ms and stays inside the fixed 224dp content area.

**Shared tokens** (one `PastilleMotion` object, `ime/` package)

```kotlin
val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)  // entering
val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)  // leaving
const val ENTER_MS = 220
const val EXIT_MS = 120
const val FADE_IN_DELAY_MS = 60   // outgoing fades first, so the two never overlap muddily
```

- [ ] Wrap every `AnimatedContent` below in `Box(Modifier.height(224.dp).clipToBounds())`, so slides never draw over the toolbar and the panel height never changes. Pass `contentAlignment = Alignment.TopStart` and `transitionSpec = { … using SizeTransform(clip = false) { _, _ -> snap() } }`, which means no size animation.
- [ ] Interruptions: rapid taps (mode toggled twice, folder opened then backed out) are handled by `AnimatedContent` retargeting. Don't queue or debounce.

**1. Snippets ↔ Images (shared axis X, small offset)**

- [ ] Key the `AnimatedContent` on `mode`. Direction follows the switch: going to Images (right segment), content moves left; going back, it moves right.

```kotlin
val toImages = targetState == Mode.Images
val dir = if (toImages) 1 else -1
val offset = with(density) { 32.dp.roundToPx() }
(slideInHorizontally(tween(ENTER_MS, easing = EmphasizedDecelerate)) { dir * offset } +
    fadeIn(tween(ENTER_MS - FADE_IN_DELAY_MS, delayMillis = FADE_IN_DELAY_MS))) togetherWith
(slideOutHorizontally(tween(EXIT_MS, easing = EmphasizedAccelerate)) { -dir * offset } +
    fadeOut(tween(EXIT_MS)))
```

- [ ] 32dp offset, not full width. A full-width slide at keyboard scale feels like a page change and costs reading time.
- [ ] The source-chip row in Images mode belongs inside the animated content, so it travels with the grid.
- [ ] The segmented button's own selection animation is left as Material ships it.

**2. Opening and closing a folder (shared axis Z: scale + fade)**

- [ ] Key on `currentFolderId`. Opening means `target != null && initial == null`.

```kotlin
if (opening) {
    (scaleIn(tween(ENTER_MS, easing = EmphasizedDecelerate), initialScale = 0.92f) +
        fadeIn(tween(ENTER_MS - FADE_IN_DELAY_MS, delayMillis = FADE_IN_DELAY_MS))) togetherWith
    (scaleOut(tween(EXIT_MS, easing = EmphasizedAccelerate), targetScale = 1.04f) + fadeOut(tween(EXIT_MS)))
} else {
    (scaleIn(tween(ENTER_MS, easing = EmphasizedDecelerate), initialScale = 1.04f) +
        fadeIn(tween(ENTER_MS - FADE_IN_DELAY_MS, delayMillis = FADE_IN_DELAY_MS))) togetherWith
    (scaleOut(tween(EXIT_MS, easing = EmphasizedAccelerate), targetScale = 0.92f) + fadeOut(tween(EXIT_MS)))
}
```

- [ ] `transformOrigin`: opening scales from the tapped folder button's centre. Pass it as `TransformOrigin(x / width, y / height)` captured from the button's `onGloballyPositioned`. Closing scales back towards the centre (`TransformOrigin.Center`). If capturing the origin is fiddly, use `Center` for both. The zoom alone carries the meaning.
- [ ] The 40dp folder bar is part of the folder's content and zooms in with it. Don't animate it separately.
- [ ] The system back gesture inside a folder runs the same closing transition. Predictive back (`PredictiveBackHandler`) isn't needed for dev.3.

**3. Add state and long-press actions (shared axis Y: rise + fade)**

- [ ] Key the panel-state `AnimatedContent` on `PanelState` (`Browse`, `Add`, `Actions(snippetId)`, `EditingBanner`).

```kotlin
val rise = with(density) { 24.dp.roundToPx() }
if (targetState != PanelState.Browse) {          // entering Add / Actions
    (slideInVertically(tween(ENTER_MS, easing = EmphasizedDecelerate)) { rise } +
        fadeIn(tween(ENTER_MS - FADE_IN_DELAY_MS, delayMillis = FADE_IN_DELAY_MS))) togetherWith
    fadeOut(tween(90))
} else {                                          // back to Browse
    fadeIn(tween(ENTER_MS - FADE_IN_DELAY_MS, delayMillis = FADE_IN_DELAY_MS)) togetherWith
    (slideOutVertically(tween(EXIT_MS + 30, easing = EmphasizedAccelerate)) { rise } +
        fadeOut(tween(EXIT_MS + 30)))
}
```

- [ ] Browse doesn't move; it only fades, so the eye stays on what's arriving.
- [ ] The **toolbar's leading slot** (segmented switch ↔ back arrow + state title) crossfades on the same key: `AnimatedContent` with `fadeIn(tween(150, delayMillis = 60)) togetherWith fadeOut(tween(90))`, no slide. The right-hand icons don't move.
- [ ] Long-press: the haptic fires at press time, then the Actions state rises. Keep the button's own ripple; no extra press scale.
- [ ] After saving from Add: the return to Browse uses the "back to Browse" transition, then the §7.1 highlight on the new button (600ms `animateColorAsState` from `secondaryContainer` to `keySurface`) starts once the transition has settled. Gate it on `transition.isRunning == false`.
- [ ] Status strip (§7.0): `AnimatedVisibility` with `expandVertically(tween(180, easing = EmphasizedDecelerate)) + fadeIn(tween(180))` / `shrinkVertically(tween(120)) + fadeOut(tween(120))`. It lives inside the 224dp area and pushes content down within it, never growing the panel.

**Reduced motion**

- [ ] Compose's built-in animations follow the system's **animator duration scale** through the frame clock. Verify on device: Developer options → Animator duration scale 5x should visibly slow these transitions. Don't multiply durations by hand on top, or the scale gets applied twice.
- [ ] **Animations off** (scale 0, which is what Accessibility → "Remove animations" sets): check `ValueAnimator.areAnimatorsEnabled()` once when the panel opens and expose it as `LocalReduceMotion`. When true, every `transitionSpec` above returns `EnterTransition.None togetherWith ExitTransition.None`, `AnimatedVisibility` uses `EnterTransition.None` / `ExitTransition.None`, and the post-save highlight shows as a static `secondaryContainer` for 600ms then snaps back. Content swaps instantly; nothing is lost.
- [ ] Shimmer placeholders (§5) also stop when animations are off: a flat `surfaceContainerHigh` box.

## 11. Gboard-faithful styling + keyboard style setting — **dev.3, overrides §2 and §10.2–§10.3**

The owner's Gboard uses its plain **Dark** theme, not Material You, so dynamic colour can't match it. The keyboard gets its own palettes, sampled from their phone, and a setting to pick one. The **app** stays on Material You (§2); this section only changes the keyboard panel and its share/IME surfaces.

### 11.1 Gboard Dark, sampled from their screenshot (1080×2340, about 2.625 px/dp)

| Token            | Hex       | Where it was sampled                                                                   |
| ---------------- | --------- | -------------------------------------------------------------------------------------- |
| `strip`          | `#292E32` | Gboard's top icon strip                                                                |
| `tray`           | `#363B3F` | key area, and the nav-bar area below it (Gboard's tray runs under the gesture bar)     |
| `key`            | `#565B5F` | the visible key fills: `?123` and the space bar                                        |
| `keyPressed`     | `#646A6E` | **derived**, not visible in the screenshot: `key` lightened about 6% L. Tune on device |
| `stripButton`    | `#45494C` | the circle behind Gboard's mic in the strip                                            |
| `label`          | `#FFFFFF` | key and space-bar text                                                                 |
| `labelSecondary` | `#B1B2B5` | the small hint digits on keys                                                          |
| `icon`           | `#ACADB1` | strip icons (clipboard, GIF, emoji, translate), consistent across all five             |
| `accent`         | `#5F97F6` | the Enter key, Gboard's only colour                                                    |
| `onAccent`       | `#FFFFFF` | the Enter glyph                                                                        |

Geometry measured from the same screenshot:

- The strip is about 44dp tall.
- Function keys (space, `?123`) are **full pills**, about 36dp tall.
- Space-bar text is about 14sp.
- Strip icons are about 20dp glyphs in a 24dp box, evenly spaced across the width.
- No shadows, and no borders (their key-borders setting is off).

### 11.2 Gboard Light ⚠ provisional, not sampled

I don't have a screenshot of Gboard Light, so these are my best recollection of its default light theme and **must be re-sampled** before release. The owner: one screenshot from the other phone with Gboard open, and I'll replace them. Sampling is the same `magick -crop … -resize 1x1` average used for 11.1.

| Token            | Provisional hex |
| ---------------- | --------------- |
| `strip`          | `#E8EAED`       |
| `tray`           | `#F1F3F4`       |
| `key`            | `#FFFFFF`       |
| `keyPressed`     | `#E3E5E8`       |
| `stripButton`    | `#DADCE0`       |
| `label`          | `#202124`       |
| `labelSecondary` | `#5F6368`       |
| `icon`           | `#5F6368`       |
| `accent`         | `#1A73E8`       |
| `onAccent`       | `#FFFFFF`       |

### 11.3 How the palette reaches the UI

- [ ] `data class KeyboardPalette(strip, tray, key, keyPressed, stripButton, label, labelSecondary, icon, accent, onAccent)`, with `GboardDark`, `GboardLight` and `fromMaterialYou(colorScheme)` constructors.
- [ ] The panel root wraps its content in `MaterialTheme(colorScheme = palette.toColorScheme(base))`, so every M3 component from §7–§10 (chips, `ListItem`s, buttons, segmented control) picks up the palette with no per-component work:

| M3 role                                                                                      | ← palette                             |
| -------------------------------------------------------------------------------------------- | ------------------------------------- |
| `surface`, `surfaceContainer`, `surfaceContainerLow`                                         | `tray`                                |
| `surfaceContainerHigh`, `surfaceContainerHighest`, `surfaceBright`, `surfaceContainerLowest` | `key`                                 |
| `onSurface`                                                                                  | `label`                               |
| `onSurfaceVariant`                                                                           | `icon`                                |
| `outline`, `outlineVariant`                                                                  | `key`                                 |
| `secondaryContainer`                                                                         | `stripButton`                         |
| `onSecondaryContainer`                                                                       | `label`                               |
| `primary`                                                                                    | `accent`                              |
| `onPrimary`                                                                                  | `onAccent`                            |
| `error`                                                                                      | the base scheme's `error` (unchanged) |

- [ ] Also provide `LocalKeyboardPalette` for the three things M3 roles don't cover: `strip` (toolbar background), `keyPressed`, and `labelSecondary`.
- [ ] `fromMaterialYou`: superseded by the Gboard-dynamic mapping in §11.9.

### 11.4 Toolbar strip (overrides §10.2)

- [ ] Background `strip`, height 48dp (Gboard's 44dp plus the minimum touch target). The content area and nav-bar area below it are `tray`. This two-tone split is Gboard's.
- [ ] **No filled pills.** "+ New" becomes a plain `IconButton(Icons.Outlined.Add)` tinted `icon`, tooltip "New snippet", exactly like the other strip icons.
- [ ] **Mode switch:** the M3 `SegmentedButton` goes; Gboard has nothing like it. Use two text buttons, "Snippets" and "Images", in `labelLarge`. The selected one sits in a `stripButton` pill (`RoundedCornerShape(50)`, 32dp tall, 12dp horizontal padding) with text in `label`. The unselected one has no fill and text in `icon`. This echoes Gboard's mic circle, the only filled thing in its strip. The 120ms crossfade between pill positions is a `Modifier.background(animateColorAsState(...))`, with no sliding indicator. Same accessibility as before: `Role.Tab`, `selected` semantics.
- [ ] Layout: `Row { ModeSwitch(); Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) { Add; Settings; Keyboard } }`. The icons spread evenly like Gboard's strip, rather than bunching to the right. In Images mode, Add is hidden and the remaining two respace; that's acceptable.
- [ ] Icons: `Icons.Outlined.*`, 24dp, tint `icon`. Nothing filled, and no accent.

### 11.5 Keys: title, folder and action buttons (overrides §10.5's button styling)

- [ ] Title buttons and folder buttons are styled like Gboard's function keys: `Surface(color = key, shape = RoundedCornerShape(50))`, i.e. **full pills**, as measured, not the 8dp I guessed in §10.3.
  - Height 44dp, inside a 48dp touch row (`Modifier.minimumInteractiveComponentSize()`).
  - 16dp horizontal padding, 8dp grid gaps.
- [ ] Text: 14sp, `FontWeight.Medium`, colour `label`, `maxLines = 1`, ellipsis, **centred**, as Gboard centres its key labels. The pin glyph (14dp, `accent`) and folder/image glyphs (18dp, `icon`) sit before the text within the centred group.
- [ ] Pressed state: background animates to `keyPressed` (`animateColorAsState`, 60ms). Use `indication = null` instead of the M3 ripple; Gboard keys don't ripple.
- [ ] Folder buttons: the count in `labelSecondary`, 12sp, after the name. No trailing alignment; the content stays a centred group.
- [ ] §7 Add and Actions states: `ListItem`s on `tray`, action buttons as `key` pills, Delete stays `errorContainer`.
- [ ] **Accent** is used in exactly two places, like Gboard's Enter: the pin glyph and the post-save highlight (§7.1, now an `accent` at 25% alpha flash on the new button). Nowhere else.
- [ ] Image thumbnails (Images mode): 8dp corners on `key` placeholders. Unchanged otherwise.

### 11.6 No black strip under the panel

- [ ] **Android 12–14** (their phone is 12, API 31/32): in `onCreateInputView` / `onWindowShown`, set `window.window?.navigationBarColor = palette.tray.toArgb()` and `WindowInsetsControllerCompat(window, decorView).isAppearanceLightNavigationBars = palette.isLight`. Gboard does this; the gesture-bar area becomes `tray`, and the ⌄ and keyboard-switch glyphs flip to dark on Gboard Light.
- [ ] **Android 15+** (edge-to-edge enforced, `navigationBarColor` ignored): `WindowCompat.setDecorFitsSystemWindows(window, false)`. The panel's `tray` background draws under the nav bar, and content is padded by `WindowInsets.navigationBars` (§1).
- [ ] Re-apply both whenever the style setting changes while the keyboard is open.
- [ ] Verify on the Android 12 phone: no black band in either palette, gesture pill visible on both.

### 11.7 Keyboard style setting (in the app's Settings screen)

> The layout of this section is superseded by §12 (grouped cards). The options, preview and persistence below still hold.

- [ ] New section **"Keyboard style"** at the top of Settings, a single-choice list of `ListItem` + `RadioButton` rows (whole row clickable, `Modifier.selectable(role = Role.RadioButton)`):
  1. **Auto** (default): redefined in §11.9 as "Gboard's default for this Android version".
  2. **Match Gboard: Dark**: always `GboardDark`.
  3. **Match Gboard: Light**: always `GboardLight`.
  4. **Match Gboard: Material You**. Supporting text "Your wallpaper's colours". Uses the §11.9 mapping and follows system dark mode. Disabled below Android 12, with supporting text "Needs Android 12 or later".
- [ ] **Preview** above the list: a non-interactive render of the real keyboard panel at 0.8 scale inside a `Box` with 12dp corners and a 1dp `outlineVariant` border.
  - It shows the strip and four sample keys: folder "Work", "Home address", "Wi-Fi password" (pinned) and "Thanks!". Use fixed sample data, never the user's snippets, so the setting is never an accidental display of private text.
  - It updates instantly as a row is selected (`Crossfade`, 150ms).
  - It reuses the `KeyboardPanel` composable with a `previewMode` flag. Don't build a second drawing of the keyboard; it will drift.
- [ ] Persist in DataStore (`keyboard_style`: `auto | gboard_dark | gboard_light | material_you`). The IME collects it as a `Flow`, so a change applies the next time the panel draws, without reopening the keyboard.
- [ ] The setting affects the keyboard panel only. The app's own UI stays Material You (§2) whatever is picked.

### 11.8 What isn't possible

- **Reading Gboard's theme.** Gboard's choice (Dark, Light, Material You, colour or photo themes) is private to Gboard. There's no API or shared setting, which is why 11.7 is a manual setting.
- **Following custom Gboard themes:** photo backgrounds, colour themes, gradients.
- **Following the key-borders toggle.** Both of their phones would need it set the same; it could become a "Key borders" switch under 11.7 later if they ask.
- **Pixel-exact identity.** Gboard's font, key heights and spacing differ by version and device. The palettes are sampled from their phone (Dark) and recollection (Light), so they're close, not guaranteed identical.

### 11.9 Addendum: Gboard's Material You look, and asking on first run

The owner's Android 16 phone runs Gboard in its Material You (dynamic) theme; their Android 12 phone runs Gboard Dark. "Material You" therefore has to look like **Gboard's** dynamic theme, not generic M3, and the keyboard asks which style to use the first time it opens.

⚠ **Not sampled.** I have no screenshot of their Android 16 Gboard, so the mapping and Expressive shapes below are from my knowledge of Gboard's dynamic theme and M3 Expressive, and need checking against a screenshot. Same sampling method as 11.1. Ask the owner for one, with the keyboard open, in light and in dark if they can.

**Gboard-dynamic palette (`fromMaterialYou`, replaces the 11.3 bullet)**

Gboard's dynamic theme is a tinted neutral tray with lighter (or darker) neutral letter keys, secondary-tinted function keys, and a primary Enter key. Mapped from `dynamicLight/DarkColorScheme`:

| Token                                                  | Light                                                            | Dark                      |
| ------------------------------------------------------ | ---------------------------------------------------------------- | ------------------------- |
| `tray`                                                 | `surfaceContainer`                                               | `surfaceContainerLow`     |
| `strip`                                                | same as `tray` (Gboard's dynamic strip doesn't two-tone; verify) | same as `tray`            |
| `key` (title and folder buttons, like letter keys)     | `surfaceContainerLowest`                                         | `surfaceContainerHighest` |
| `keyPressed`                                           | `surfaceContainerHigh`                                           | `surfaceBright`           |
| `stripButton` (selected mode pill, like function keys) | `secondaryContainer`                                             | `secondaryContainer`      |
| `label`                                                | `onSurface`                                                      | `onSurface`               |
| `labelSecondary`, `icon`                               | `onSurfaceVariant`                                               | `onSurfaceVariant`        |
| `accent` / `onAccent` (like Enter)                     | `primary` / `onPrimary`                                          | `primary` / `onPrimary`   |

- [ ] The nav-bar area takes `tray` (11.6 applies unchanged).

**Expressive shapes (Android 16 only, Material You style only)**

The Gboard-flat styles (11.1/11.2) keep their pills on every Android version, because that's what Gboard Dark and Light look like. With Material You on API 36+, keys follow M3 Expressive:

- [ ] Rest shape `RoundedCornerShape(16.dp)` on the 44dp key. Rounder than a rectangle, squarer than a pill.
- [ ] **Press morph:** corners animate 16dp → 8dp while pressed and spring back on release. Use `animateDpAsState(if (pressed) 8.dp else 16.dp, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow))`, combined with the `keyPressed` colour. This shape change is the signature Expressive touch; keep it subtle.
- [ ] Strip icon buttons: with the Expressive style, the selected-mode pill uses the same spring when it moves between "Snippets" and "Images".
- [ ] Below API 36, Material You uses the 11.5 pill shapes. If the screenshot shows otherwise, follow the screenshot.
- [ ] With animations off (§10.6), the morph is skipped and only the colour changes.

**Auto, redefined: "Gboard's default for this Android version"**

We can't know what Gboard is set to, but we know what it ships with:

- Android 12+: Gboard defaults to its dynamic theme, so **Auto = Match Gboard: Material You**.
- Android 11 and below: **Auto = Gboard Dark / Light**, following system dark mode.

On their phones, Auto is right on the Android 16 one and wrong on the Android 12 one (where they chose Dark). That's what the first-run picker is for.

**First-run style picker (in the keyboard)**

- [ ] On the first panel opening (DataStore `keyboard_style_chosen == false`), the panel opens in a new **Style** state (a §7.0 panel state) instead of Browse, inside the same constant height. Motion: the §10.6 "rise".
- [ ] Layout, inside the 224dp content area:
  - `titleSmall` "Match your keyboard" plus `bodySmall` "Pick the look closest to your usual keyboard. You can change it later in Pastille settings.", both in `label`/`labelSecondary`, 16dp horizontal padding.
  - 12dp gap.
  - A `Row` of **three tiles** with 8dp gaps: "Material You", "Dark", "Light". "Material You" is omitted below Android 12, leaving two tiles.
    - Each tile is about 104 × 112dp, with 12dp corners.
    - A tile is a miniature drawn **with that palette**: its `strip` band (16dp) with three tiny icon dots, then two `key` pills on its `tray`, with the label under it in `labelMedium`.
    - Selected tile: 2dp `accent` border (the current palette's accent) plus a check badge.
  - 12dp gap.
  - A bottom row: `TextButton("Not now")` on the left, `FilledTonalButton("Done")` on the right.
- [ ] **Live preview:** tapping a tile applies that style to the **whole panel immediately** (strip, tray, nav-bar area, buttons; 150ms colour crossfade). The keyboard itself is the preview, sitting right next to the host app, which is the only comparison that matters. Tiles are only the choices.
- [ ] "Auto" is preselected when the picker opens, so the panel already shows Auto's guess.
- [ ] "Done" saves the chosen style, sets `keyboard_style_chosen = true`, and goes to Browse (the §10.6 "back to Browse" transition).
- [ ] "Not now" keeps **Auto** and sets the flag, so the picker doesn't nag. Back does the same.
- [ ] The app's setup card (the existing "Enable Pastille" steps) gets a step 3: "Pick a keyboard style", deep-linking to the 11.7 setting. The setting's preview shows the same three palettes plus Auto.
- [ ] TalkBack: the tiles are `Role.RadioButton` in a `selectableGroup()`, labelled "Material You style", "Dark style", "Light style".

### 11.10 Addendum: panel height (overrides the fixed 224dp in §10.1)

The owner's intent: "let the user have a clear vision of photos and snippets." The height is sized for that first and for Gboard second.

**Measured on their Android 12 phone** (screenshots at 1080×2340; from the panel's top edge to the nav-bar line at y = 2214 px):

- Gboard: 837 px = **319dp**.
- Pastille dev.3: 714 px = **272dp** (48dp toolbar + 224dp content).

That confirms 2.625 px/dp and a 411dp-wide screen.

**Arithmetic used below** (411dp width, 12dp side padding, 8dp top padding):

- Snippet rows: n rows = n × 48 + (n − 1) × 8 + 8.
- Image tiles: 3 columns, 6dp gaps, so each tile is 125dp. Source-chip row 48dp.

**Presets (portrait; total panel height, nav bar excluded)**

| Preset                    | Total     | Content   | Snippets visible, top level / in a folder | Photos visible (chips showing) |
| ------------------------- | --------- | --------- | ----------------------------------------- | ------------------------------ |
| Compact                   | 272dp     | 224dp     | 8 / 6                                     | 1 row + a third                |
| Gboard                    | 320dp     | 272dp     | 8 + peek / 8                              | 1 row + three-quarters         |
| **Comfortable (default)** | **368dp** | **320dp** | **10 + peek / 10**                        | **2 rows + a peek**            |
| Tall                      | 432dp     | 384dp     | 12 + peek / 12                            | 2½ rows                        |

- [ ] **Default: Comfortable, 368dp total**, 49dp taller than Gboard on purpose. It's the smallest height that meets the owner's goals on their phone:
  - 10 title buttons visible even inside a folder
  - two full rows of photos with a peek of the third, which tells you it scrolls

  On their 891dp-tall screen that's 41% of the height.

- [ ] **Portrait cap:** `min(preset, 0.5 × window height)`, so a small or split-screen window keeps at least half for the host app.
- [ ] **Landscape** is stored separately (`panel_height_landscape`), with the same four names as fractions of window height: Compact 38%, Gboard 44%, Comfortable 50% (default), Tall 55%. 55% is the hard cap, so the host's text field and its last messages stay usable. Wider grids (below) compensate for the lower height.
- [ ] Content area = total − 48dp toolbar. Every "224dp" in §7–§10 now means `contentHeight`. **Constant height still holds:** Browse, Add, Actions, Style, Preview and both modes all use the same `contentHeight` for the chosen preset. Only the setting changes it.

**Grids that use the height**

- [ ] **Snippets:** columns = `(width / 168dp).coerceIn(2, 4)`, which gives 2 in portrait and 3–4 in landscape. Rows as §11.5, 8dp bottom padding.
- [ ] **Images:** a scrolling `LazyVerticalGrid`, columns = `(width / 112dp).coerceIn(2, 6)`, which gives 3 on 336–447dp phones, 2 on narrower ones, and 5–6 in landscape.
  - **Square tiles** (`aspectRatio(1f)`), `ContentScale.Crop` with **`Alignment.TopCenter`**. Screenshots carry their meaning at the top (app bar, headline), so the crop keeps the top rather than the middle. Taller 3:4 tiles would cost a whole row: about 167dp each, only 1.6 rows at the default.
  - 6dp gaps, 8dp corners.
  - The source-chip row is the grid's first full-span item (`item(span = { GridItemSpan(maxLineSpan) })`), so it scrolls away and the photos get the whole height once you scroll.
- [ ] **Image preview (new):** long-press a thumbnail to open a **Preview** panel state (§10.6 "rise").
  - The image is fitted (`ContentScale.Fit`) in the content area on `tray`.
  - The §7.0 back arrow and title ("Screenshot · 14:32", or the file name if it's meaningful) appear in the toolbar.
  - A bottom `FilledTonalButton("Insert")`.
  - Tap still inserts straight away. This is the "clear vision" for one photo without leaving the keyboard.

**Setting (app → Settings, under "Keyboard style")**

- [ ] **"Keyboard height":** a `SingleChoiceSegmentedButtonRow` (this is the app, so M3 is right here) labelled "Portrait", with Compact / Standard / Roomy / Tall (one line each, no check icon; "Gboard" read as a brand rather than a height, and "Comfortable" wrapped). Under it, a second row labelled "Landscape" with the same four options. The stored keys stay `gboard` and `comfortable`.
- [ ] **Preview:** the 11.7 preview gains a phone silhouette.
  - A rounded outline at the device's real aspect ratio, about 200dp tall.
  - The panel drawn at its true share of the screen, with the host area above it in `surfaceContainerHighest` and three placeholder text lines.
  - Changing preset animates the panel height (`animateDpAsState`, 220ms, `EmphasizedDecelerate`), so the trade-off ("how much of my app do I give up") is visible at a glance.
  - While the landscape row is being changed, it shows a landscape silhouette.
- [ ] Persist in DataStore. The IME collects it as a `Flow` and resizes the next time the panel draws (11.7 rule).

**Drag handle: no, not in dev.3**

A drag strip in an IME fights grid scrolling and the system's swipe-down-to-dismiss, and dragging lands on arbitrary heights the grids weren't designed for. Gboard resizes from a menu, not a drag. The four presets cover the range. If the owner later wants fine control, it becomes a long-press on the toolbar that enters a resize state snapping between presets, never a free drag.

**First run:** the §11.9 Style picker doesn't ask about height. Comfortable is the default, and two questions on first open is one too many. Setup step 3 links to both settings.

### 11.11 Clipboard-model tiles (overrides §10.5 buttons, §11.5 layout, §11.10 grids)

The owner's model is now Gboard's clipboard panel: a fixed height, and a 2-column grid of **equal-size rounded tiles** for text and images alike. One tile geometry is used in every style (Gboard Dark, Gboard Light, Material You); only the colours change.

**Tile geometry**

- [ ] 2 columns in portrait (landscape per §11.10), `LazyVerticalGrid`, `contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)`, 8dp gaps both ways.
- [ ] Every tile is **88dp tall** and full column width (about 195dp on their 411dp phone): Gboard's text tile measured 86dp. Never content-sized. Equal tiles are the point.
- [ ] `Surface(color = key, shape = RoundedCornerShape(10.dp))` (measured), no border, no elevation. Pressed state: `keyPressed`, 60ms, `indication = null` (§11.5 rule).

**Text snippet tile**

- [ ] 12dp padding, top-aligned `Column`:
  - Title: 16sp `FontWeight.Medium`, `label`, `maxLines = 1`, ellipsis.
  - 2dp gap.
  - Content preview: 14sp, `label` at 72% alpha, `maxLines = 2`, ellipsis.
- [ ] When the content equals the title (a short one-liner), hide the preview line and let the title take `maxLines = 3`.
- [ ] Pinned: `Icons.Filled.PushPin` at 14dp in `accent`, top-end at an 8dp inset (`Box` + `Alignment.TopEnd`). Pad the title end by 18dp when pinned.
- [ ] This keeps "the title is what you read" (§10.5) and adds Gboard's clipboard-style glimpse of the content. Tap inserts the content; long-press opens Actions (§7.2).

**Folder tile** (Snippets mode, top level, folders first)

- [ ] Same 88dp tile. A `Row`, vertically centred, 12dp padding:
  - leading `Icons.Outlined.Folder` at 24dp in `label`
  - 12dp gap
  - a `Column(weight 1f)` with the name (16sp Medium, `maxLines = 2`) and the count ("6 snippets", 14sp at 72% alpha)
  - trailing `Icons.AutoMirrored.Outlined.KeyboardArrowRight` at 24dp
- [ ] This is Gboard's tools-menu tile layout at clipboard-tile size.

**Image tile** (Images mode, and image snippets in Snippets mode)

- [x] **Images mode tiles are 4:3, not 88dp** (owner, 2026-10-22: "centrer les images dans la box et aussi faire la case plus grande"). Height = column width × 3/4 (about 147dp on a 412dp phone), a photo's own shape, so a landscape photo shows whole and a portrait one loses only its edges. Capped so one full row plus a 24dp peek of the next always fits under the source chips (about 136dp at Compact), never below 88dp. `imageTileHeightDp` in `KeyboardPrefs.kt`, unit-tested. Image snippets in Snippets mode keep the equal 88dp tile.
- [x] The image fills the tile: `ContentScale.Crop`, clipped to the same 10dp shape, **centred**, except a screen-shaped image (19:10 or taller, `cropKeepsTop`), which keeps `Alignment.TopCenter` because a screenshot's app bar is its legible part. Top-aligning everything cut photos to the top of a head.
- [ ] Placeholder and broken states as §5, on `key`.
- [ ] **Images mode:** no label, like Gboard's clipboard images. `contentDescription` = file name or "Screenshot, 14:32".
- [ ] **Image snippets in Snippets mode:** a bottom scrim (`Brush.verticalGradient(Transparent → Black 45%)`, 32dp tall) carrying the title at 14sp Medium, white, one line, 12dp start padding. This tells a saved image apart from the photos in Images mode.
- [ ] Tiles still crop: long-press opens the §11.10 **Preview** for the full image.

**Fixed height**

- [ ] The grid always fills `contentHeight` (§11.10). With only two snippets the panel is still full height, with empty `tray` below the tiles. It never shrinks to its content. That's the owner's "always the same, like the max size".
- [ ] Empty states centre in that same fixed area.

**Visible counts at the default (Comfortable, 328dp content):** 6 tiles plus a peek at the top level, 6 inside a folder, and about 2¾ rows of images with the source chips showing (table in §11.10).

### 11.12 Addendum: calm, neutral-first accents in the app, every API level (overrides §2 and §8.4 accent roles) — **Build B**

The owner, twice: "a bit too neon" (Android 16, cyan FAB `#00C4FF` and links) and "really cool but too neon vibe" (Android 12, lilac focus outline `#D0BCFF`, purple FAB `#4F378B`, lilac links, Settings headers and switch). Two causes. On API 34+, `dynamic*ColorScheme` reads Android 16's vibrant role resources. On every level, M3's `primary` is drawn from the **accent1** palette, the most chromatic one. They don't want it in either case. _(History: the first draft of this section moved `primary` to `system_accent1_*`; Android 12 showed that wasn't calm enough.)_

**The rule: neutral first, accent in small doses, and the accent comes from the low-chroma `accent2` palette.** It still follows the wallpaper, since accent2 is the wallpaper's own secondary palette, just quieter.

**The fix lives in one place, `Theme.kt`.** Keep `dynamic*ColorScheme(context)` for surfaces, neutrals, secondary, tertiary and error. Then `.copy(...)` the primary family from `system_accent2_*`, on **every** API 31+ level, not only 34+. No per-component colour overrides. FAB, `TextButton`, focused `OutlinedTextField` outline and label, tab indicator, `Switch`, Settings section headers (`colorScheme.primary`), pin glyph and links all inherit the change.

| Role                                                                                  | Dark                       | Light                      |
| ------------------------------------------------------------------------------------- | -------------------------- | -------------------------- |
| `primary` (links, focus outline and label, headers, tab indicator, pin, switch track) | `system_accent2_200` (T80) | `system_accent2_600` (T40) |
| `onPrimary` (switch thumb, filled-button text)                                        | `system_accent2_800` (T20) | `system_accent2_0` (T100)  |
| `primaryContainer` (the "New snippet" FAB)                                            | `system_accent2_700` (T30) | `system_accent2_100` (T90) |
| `onPrimaryContainer` (FAB icon and label)                                             | `system_accent2_100` (T90) | `system_accent2_900` (T10) |
| `inversePrimary`                                                                      | `system_accent2_600`       | `system_accent2_200`       |
| `surfaceTint`                                                                         | = `primary` above          | = `primary` above          |

- [ ] Read them with `colorResource(android.R.color.system_accent2_*)` inside the `SDK_INT >= S` branch.
- [ ] **Below Android 12** (static fallback), use the same idea with M3 baseline _secondary_ values in place of the purple primaries:
  - Dark: `primary #CCC2DC`, `onPrimary #332D41`, `primaryContainer #4A4458`, `onPrimaryContainer #E8DEF8`.
  - Light: `primary #625B71`, `onPrimary #FFFFFF`, `primaryContainer #E8DEF8`, `onPrimaryContainer #1D192B`.
- [ ] ⚠ **Check first:** `#D0BCFF` and `#4F378B` are _exactly_ M3's static baseline dark `primary` and `primaryContainer`. A real purple wallpaper rarely lands on those values, so on their Android 12 phone the editor or the whole app is probably not getting dynamic colour (a screen outside `PastilleTheme`, or `dynamicColor = false` somewhere). Confirm that every activity, the editor and the share sheet are wrapped in `PastilleTheme`, or the fix won't reach them.
- [ ] The FAB keeps its default colours (`primaryContainer`); don't set `containerColor`. In dark it becomes a muted slate tint of the wallpaper with pale text, a step above the surface.
- [ ] The focused text field keeps the M3 2dp outline. The change from a 1dp `outline` to a 2dp pale `primary` (T80, low chroma) is still clearly visible, so focus stays obvious without the glow.
- [ ] The empty state's "New snippet" (`FilledTonalButton`, `secondaryContainer`) is unchanged; it was already accent2.
- [ ] Contrast: T90 on T30, T20 on T80 and T10 on T90 all clear 4.5:1 for labels; check once on device in both themes.

**Keyboard consistency.** The keyboard doesn't change. In its Material You style (§11.9) it's built from accent1 at T10 and T20, which are near-neutral at those tones. Its only accent is the small T40 "active" circle, the same "accent in small doses" rule. The app and panel share the wallpaper's hue family and the same restraint; the app's accents are simply a shade quieter. The Gboard Dark and Light styles (§11.1–§11.2) are fixed palettes and are unaffected.

### 11.13 Motion pass: one vocabulary for the app and the keyboard (extends §10.6) — **Build B, last in the queue**

The owner: "We need effect between main root and opening a folder", then "nice and neat and subtle animations everywhere". As of `main` (c4d2715), the keyboard already zooms into folders (§10.6.2, `FolderContent`). The **app** cuts: `MainActivity` swaps screens with a bare `if / else` chain. This pass gives both surfaces one small vocabulary.

**Principles**

- **Every motion means something**, and the meaning is the same in the app and the keyboard:
  - _sideways (X)_: a sibling or the next screen;
  - _zoom (Z)_: into a folder;
  - _rise (Y)_: something coming up over the view;
  - _fade_: things appearing or leaving in place.
- **Quick:** nothing runs longer than 220ms, and nothing bounces (no springs with `dampingRatio < 1`).
- **Never in the way of pasting:** a tile's `onClick` commits the text at once, and no animation delays it, gates it or waits for one to finish. Taps during a transition are honoured, never queued or debounced (`AnimatedContent` retargets).

**Tokens.** Move `PastilleMotion` from `ime/` to a shared `ui/motion/` package so the app uses the same object. Add the `Standard` easing and two durations; keep the rest as they are.

```kotlin
val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)  // entering
val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)  // leaving
val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)                   // in-place changes (new)
const val PRESS_MS = 60     // press colour
const val QUICK_MS = 90     // fade-outs (new name for the existing 90s)
const val SHORT_MS = 150    // in-place state: colour, selection, item fade-in (new)
const val EXIT_MS = 120
const val ENTER_MS = 220
const val FADE_IN_DELAY_MS = 60
val AxisOffset = 32.dp      // X slides
val Rise = 24.dp            // Y rises
const val ZOOM_IN = 0.92f; const val ZOOM_OUT = 1.04f
```

Every spec below is made from these values; no literals elsewhere.

**Where each one goes**

| Place                                                                        | Motion           | Spec                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| ---------------------------------------------------------------------------- | ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **App screens**: list ↔ editor, list ↔ settings, folder ↔ editor             | X                | `AnimatedContent` keyed on a `Screen` sealed type (`List`, `Folder(id)`, `Settings`, `Editor(id?, categoryId?)`), each with a depth (List 0, Folder/Settings 1, Editor 2). Deeper = forward: incoming `slideIn(+AxisOffset)` `ENTER_MS` `EmphasizedDecelerate`, plus `fadeIn(ENTER_MS − 60, delay 60)`; outgoing `slideOut(−AxisOffset)` `EXIT_MS` `EmphasizedAccelerate`, plus `fadeOut(EXIT_MS)`. Shallower = mirrored. The same shape as §10.6.1. `SizeTransform(clip = false)`, no size animation.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  |
| **App folder** open / close                                                  | Z                | List ↔ `Folder(id)` overrides the X rule with the §10.6.2 zoom: open `scaleIn(ZOOM_IN)` + fade, and the list `scaleOut(ZOOM_OUT)` + fade; close mirrored. `transformOrigin` = the tapped `FolderRow`'s centre, from `onGloballyPositioned`, on open; `Center` on close.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| **Keyboard folder** open / close                                             | Z                | Already built (§10.6.2). Verify it still plays with the §11.11 tiles. If it cuts, the tile grid is being rendered outside `FolderContent`'s `AnimatedContent`. Add the same tapped-tile `transformOrigin`. **No container transform** (the tile literally growing into the view): at keyboard scale it's heavy and fussy, and zooming from the tile gives the same "I went into that" for free.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| **Back gesture** (app and keyboard)                                          | —                | Plays the backward version of whichever transition brought you there. Predictive back is out of scope.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                  |
| **Snippets ↔ Images** (keyboard)                                             | X                | §10.6.1, unchanged. The selected-pill background crossfade (§11.4) moves from 120ms to `SHORT_MS` with `Standard`.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| **Keyboard Add / Actions states**, status strip                              | Y                | §10.6.3, unchanged.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| **List items**: add, delete, undo, reorder (app `LazyColumn`, keyboard grid) | fade + placement | `Modifier.animateItem(fadeInSpec = tween(SHORT_MS, easing = Standard), placementSpec = tween(ENTER_MS, easing = Standard), fadeOutSpec = tween(QUICK_MS))` on every item with a stable key. Undo brings the item back with the same fade-in while its neighbours part. No slide-in from an edge.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| **Swipe actions** (where `SwipeToDismissBox` exists)                         | colour           | **Thresholds:** delete (end to start) commits only once the row has travelled **40%** of its width; the secondary action (start to end: **Organise**, §14.2) at **25%**. A fast flick doesn't count on its own: M3's fling threshold isn't configurable, so `confirmValueChange` refuses any action whose real offset (`requireOffset()`, against the width from `onSizeChanged`) is short of its threshold, and the row snaps back. The rule lives in `SwipeRules.kt`. **Feedback switches exactly at the threshold:** the background goes from `surfaceContainerHigh` to the action colour (`animateColorAsState`, `SHORT_MS`, `Standard`), the icon scales 0.85 → 1, and `HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE` plays (API 34+, else `CONTEXT_CLICK`). Dragging back below the threshold reverts the colour and scale, with `GESTURE_THRESHOLD_DEACTIVATE` on API 34+ (nothing below). The snap-back after an action has fired plays no haptic. On commit, the row leaves through `animateItem`'s fade-out, and the Undo snackbar is unchanged. |
| **Press feedback**, keyboard tiles                                           | colour only      | `key` → `keyPressed`, `tween(PRESS_MS)`, no ripple (§11.5). **Remove the `keyCorner` spring** in `KeyboardPanel`'s key composable (`animateDpAsState`, `dampingRatio = 0.6f`). That's the Expressive corner morph §11.9 dropped, and it bounces. The shape is fixed.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| **Press feedback**, app rows and buttons                                     | ripple           | Material's default ripple. Nothing added.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| **Long-press menu** (app)                                                    | —                | `DropdownMenu`'s own scale-and-fade from its anchor, as shipped. A `LONG_PRESS` haptic at press time.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| **Long-press** (keyboard)                                                    | Y                | A `LONG_PRESS` haptic at press time, then the Actions state rises (§10.6.3).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| **FAB**                                                                      | —                | `ExtendedFloatingActionButton`'s built-in expand/collapse on scroll. It travels with its screen in screen transitions and never animates on its own.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| **Settings switches, segmented buttons, radio rows**                         | —                | Material defaults, untouched; they're already quiet.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| **Style picker tiles** (keyboard §11.9, app §11.7)                           | colour + check   | Border `animateColorAsState(SHORT_MS, Standard)`. The check badge uses `scaleIn(0.6f) + fadeIn`, `SHORT_MS`, `Standard`, and fades out over `QUICK_MS`. Palette crossfade 150ms, as specced.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| **Empty states** (app list, folder, keyboard)                                | fade             | The empty-state block uses `fadeIn(ENTER_MS − 60, delay 60)` when it appears and `fadeOut(QUICK_MS)` when the first item arrives. No illustration motion.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| **Post-save highlight**                                                      | colour           | §7.1 / §11.5, unchanged (600ms flash once the transition settles). It's the one deliberately longer motion, because it's a "here it is" cue rather than a transition.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |

**Reduced motion: fades only.** This amends §10.6, where reduced motion meant no transitions at all.

- [ ] Provide `LocalReduceMotion` in `MainActivity` as well as the IME, from the same `PastilleMotion.reduceMotion()`.
- [ ] When it's true, every X, Z and Y transition above becomes `fadeIn(tween(SHORT_MS)) togetherWith fadeOut(tween(QUICK_MS))`, with no offset and no scale. `animateItem` keeps its fades and passes `placementSpec = null`. Swipe, press and selection colour changes stay: they're feedback, not movement. The check badge only fades.
- [ ] With "Remove animations" on (animator scale 0), Compose's clock makes those fades instant anyway. That's correct; nothing extra to do, and no hand-multiplying of durations.

## 12. Settings: grouped cards (overrides the layout of §11.7 and the §11.10 setting) — **v0.3**, restyled by §20

The Settings screen was one long column of `ListItem`s under `primary` section headers. It becomes a few grouped cards, each row on an icon tile, so the screen can be scanned by shape before it's read. The reference app's grouped settings are borrowed for their organisation only: Pastille's palette and tokens, one accent for every tile, never a colour per row.

**Top bar**

- [x] `LargeTopAppBar` that collapses on scroll (`exitUntilCollapsedScrollBehavior`, wired with `nestedScroll` on the `Scaffold`).
- [x] The back arrow sits in a `FilledTonalIconButton`.

**Groups**, in this order: **Keyboard**, **Clipboard**, **Photos**, **Backup**, **About**, then a destructive card when there is one.

- [x] Each group is a `surfaceContainer` card: 20dp corners, 16dp side margins, 12dp between groups.
- [x] The group header sits above its card in `titleSmall` `onSurfaceVariant`, inset 16dp so it lines up with the card's content.
- [x] Rows inside a card are separated by a 1dp `outlineVariant` hairline that starts at the text, 72dp in (16dp padding + 36dp tile + 20dp gap).
- [ ] A group with no rows isn't drawn, header included.

| Group | Rows |
|---|---|
| Keyboard | Style (preview + the inline radio list), Height (preview, Portrait and Landscape segmented rows), Show in the keyboard (Snippets / Stickers / Images), Return after a snippet, Switch back to (an inline radio list) |
| Clipboard | Clear clipboard after copying (a dialog of radio rows: Off, 5 s, 10 s, 30 s, 1 min) |
| Photos | Photo access, Return after an image |
| About | Pastille (version), Made by, Source code, Licence, Third-party notices, Last crash report (only when one exists) |

**Row anatomy** (shared composables in `ui/SettingsGroup.kt`: `SettingsGroup`, `SettingsRow`, `SettingsRowDetail`, `SettingsHairline`, `SettingsChevron`)

- [x] **Icon tile:** 36dp, 10dp corners, `secondaryContainer`, with a 20dp `onSecondaryContainer` icon. The same accent on every row.
- [x] **Text:** title `bodyLarge` at medium weight in `onSurface`; subtitle `bodyMedium` `onSurfaceVariant`. Disabled rows draw both at 38%.
- [x] **Chevron** (`KeyboardArrowRight`, `onSurfaceVariant`) only on rows that open something: Photo access (the system prompt, or the app's system settings page). Switch rows keep their trailing `Switch`.
- [x] **Switch back to** (Iris, 2026-10-28; Erwann: « On peut pas avoir la liste entière réellement ici ? Installés ? Et en plus "previous keyboard" »): the header row ("After a snippet or image goes in"), then every typing keyboard as an inline radio list like Style's, so the choice is visible without opening anything and the selection is the radio's dot, not a colour:
  - the same set and grouping as Android's keyboard picker (Maya, 2026-10-28; Erwann: « Je veux les mêmes claviers »): every enabled input method but Pastille, voice input included, in the system's order. A keyboard with two or more languages gets its own row ("Whichever language it had last": Iris, 2026-10-28, since "you used" read as the user's choice in Pastille rather than the keyboard's own state) and then one row per language, nested under it: indented one radio step inside the text column, so each language's radio sits under its keyboard's name, and showing the language name alone (TalkBack still hears "FR · Gboard"); with one language, that language is the keyboard row's subtitle. Picking a language switches with `switchInputMethod(id, subtype)`; a language since removed falls back to the keyboard's own last one;
  - no row is called "Main keyboard" any more: while Pastille is up, Android reports Pastille as the default input method, and recording the one before it would only be "Previous keyboard" again. Nothing stored (null) still lands where it always did, the first typing keyboard in the system's order, and the list shows that keyboard's row selected;
  - "Previous keyboard", "Whichever you used before Pastille";
  - installed keyboards that aren't enabled, disabled at 38% with "Not enabled" (Android only switches to enabled ones), and under them one "Enable keyboards" `TextButton` to `ACTION_INPUT_METHOD_SETTINGS`. The list is read again on resume.
  - The selection shows what will happen (`returnKeyboardChoices`, after `returnKeyboardTarget`): a chosen keyboard since disabled shows the main one selected; with no other keyboard, Previous. Stored values are unchanged: null, `previous`, or an IME id, plus an optional language (`return_keyboard_subtype`, the subtype's hash code), written together so it never outlives its keyboard (`ReturnKeyboardUpgradeTest`). Voice input can be chosen but is never the fallback (`isTypingKeyboard`).
  - The keyboard's long press opens Android's own picker (`showInputMethodPicker`), so both lists come from the system.
- [x] **Photo access is not a switch** (Iris, 2026-10-28, on Erwann's question): an app can only ask for a permission, never grant itself one, and turning images off already exists as Show in the keyboard › Images. The row states where access stands and opens the one place that changes it: the system prompt while it has never been answered, or on "Selected photos only" (Android 14 offers "Allow all"); otherwise the app's page in system settings (`ACTION_APPLICATION_DETAILS_SETTINGS`), since the system stops asking after two refusals. With Images hidden in the keyboard it reads "Only used by the Images tab, which is hidden."
- [x] **The setup card asks for photos once.** Declining or choosing "Select photos" is an answer (`photoPromptAnswered`), and the card drops the step; Settings › Photo access is where it changes later. It used to ask forever, with a button the system no longer answered.
- [x] **The style radio list stays inline:** each option is a row whose 36dp leading slot holds the `RadioButton`, so its text lines up with the tiles above. No hairlines between the options; they're one choice.
- [x] **Detail content** that belongs to a row (previews, segmented buttons) sits under it at the card's full inner width (16dp each side), so the four height options never squeeze.
- [x] The whole row is the touch target (`selectable`, `toggleable` or `clickable` on the row), with Material's ripple.

**About** (Iris, 2026-10-28; Erwann: « Dans les settings on veut le about et la version »)

- [x] **Pastille:** subtitle "Version 0.1.5 (16)", from `BuildConfig` (`versionName (versionCode)`, "· debug" on the debug build, which installs beside the release one). Tapping copies "Pastille 0.1.5 (16)" (TalkBack: "Copy version"); a toast confirms below Android 13, where the system doesn't.
- [x] **Made by:** "Beans on Toast", the studio. Not tappable.
- [x] **Source code:** "github.com/kud/pastille", an `ACTION_VIEW` intent to the browser (TalkBack: "Open in browser"), with a trailing `OpenInNew` rather than the chevron, since it leaves the app. It needs no `INTERNET` permission (the fdroid build has none).
- [x] **Licence:** "GPL-3.0-or-later", the SPDX id as the subtitle. Not tappable.
- [x] **Third-party notices (2026-10-28):** "Code from others that Pastille includes", with a chevron; opens a plain `AlertDialog` listing each notice (name in `titleSmall`, what it is for in `bodyMedium` `onSurfaceVariant`, the licence text selectable in monospace `bodySmall`), from `THIRD_PARTY_NOTICES` in `ui/ThirdPartyNoticesDialog.kt`, which mirrors `docs/third-party-notices.md`. Offline: the MIT notice must ship in the APK, not only on GitHub.
- [x] **Last crash report:** moved from the list's overflow (§8.3), where a diagnostic sat among everyday actions. Shown only when one exists, read again on resume; opens the same copyable dialog (`CrashReportDialog`).

**Updates** (github build only; Iris, 2026-10-30; [ADR 0001](adr/0001-in-app-updates.md))

- [x] **About › Updates**, under the Pastille row: the subtitle says where the updater stands in words ("Up to date · checked 5 min ago", "Asking GitHub…", "Version 0.1.6-dev.3 is ready", "Downloading 0.1.6-dev.3 · 42%", "Installing…"), and the next step is a `TextButton` named as a word: Check, Allow installs, Try again. Never a coloured status alone. Failures read "what: try again", matching the button, no full stop ("Couldn't reach GitHub: try again", "Checksum didn't match: try again").
- [x] **One height across states** (Erwann, 2026-10-30: the row jumped while checking; Iris): the subtitle keeps two lines (`minLines = 2`) and every text fits two lines at 360dp; the trailing slot keeps one width (112dp, the widest single action, "Allow installs") and holds the state's button or a centred 20dp spinner (indeterminate while asking GitHub or waiting for Android, determinate while downloading), never a greyed button. The one exception is an available build: Later and Download sit in a row under the subtitle, end-aligned, with the slot kept empty, so the row grows once, when there is something to install. The subtitle is a polite live region, so TalkBack says Checking, Up to date and failures as they come. `UpdateRowRenders` draws every state.
- [x] **Test builds:** a switch row under it, "Also offer the pre-release built from every change"; on by default when a test build is installed.
- [x] **The ⋮ item:** "Update to X" with the `SystemUpdate` glyph, last, under a divider, so Reorder, Bin and Settings never move; only while a newer build is known and not set aside with Later. It opens the update sheet (below). **No dot** on ⋮.
- [x] **The first-found message** (Erwann, 2026-10-30, after tutti; copy Iris): one message per build, the first time the automatic check finds it, never repeated; the ⋮ row is the quiet way back after that. 3 s after the list starts, the check (at most every 15 minutes on a test build, daily otherwise) may say "Version 0.1.6-dev.10 is out" in the list's snackbar, long duration, with **Install**, which opens the update sheet (below); Android still asks to confirm. Only on the plain list: never while searching, reordering, with a sheet or the ⋮ menu open, or behind another snackbar. If it can't show then, it is skipped, not queued.
- [x] **The update sheet** (Erwann, 2026-10-30: "fais la bottom sheet comme tutti"): the ⋮ item and the message's Install open a `ModalBottomSheet` over the list instead of Settings, laid out as §9.1 (`surfaceContainerLow`, drag handle, 24dp sides, 8dp top, 16dp bottom plus the navigation bar). One tap means install: the sheet asks GitHub if this run doesn't hold the build yet and starts the download at once. Inside: "Update Pastille" (`titleMedium`, a heading), "Installed: X" (`bodySmall`, `onSurfaceVariant`), the state as a sentence in About's words (two lines kept), a 4dp `LinearProgressIndicator` line (determinate while downloading, indeterminate while asking GitHub or installing, empty otherwise), a one-line note ("Android asks you to confirm before it installs"; on the permission step, "On Android's page, turn on Allow from this source, then come back"), and one button row: a quiet `TextButton` leading, a `FilledTonalButton` trailing (Later / Download, Not now / Allow installs, Close / Try again, Done; Close alone while work runs). The sheet keeps one height across states, like the About row. Try again resumes at the step that failed. The download belongs to the updater, not the sheet: closing it never stops one, and About shows where it is. The sentence is a polite live region whose spoken text gives the download in tens ("Downloading 0.1.6-dev.10, 40 percent") so TalkBack isn't a stream of numbers. `UpdateSheetRenders` draws every state (the inside, on the sheet's surface: Robolectric doesn't draw the popup).
- [x] The debug build's row reads "The debug build doesn't update itself". The fdroid build has no row and no item.

**Destructive** (none today)

- [ ] When a destructive setting arrives, it gets a card of its own, last, with no header: an `errorContainer` tile with an `onErrorContainer` icon, and the title in `error`. `SettingsRow(destructive = true)` draws it. "Empty bin" stays in the Bin screen, not here.

**Motion**

- [x] §11.13 applies unchanged: ripple on press, Material defaults for switches, radios and segmented buttons, the style preview's 150ms crossfade and the height preview's `ENTER_MS` resize. The cards and tiles themselves never animate.

## 13. Quick Settings tile: the snippet picker sheet

The tile opens a sheet of snippets and images to copy, over whatever app is open. It no longer switches keyboards.

**Tile**

- [ ] Label "Pastille", subtitle "Snippets", the Pastille mark as the icon.
- [ ] A stateless button, always `STATE_INACTIVE`, like Android's screen recorder and QR scanner tiles. It is no longer an on/off toggle.
- [ ] Locked → unlock first (`unlockAndRun`). Snippets never show over the keyguard.

**Sheet**

```
  ─────                       [⌨]
 [🔍 Search snippets          ]
 (Snippets | Images)
 (All) (▭ Personal) (▭ Prompts)
 ┌────┐ ┌────┐ ┌────┐
 │ …  │ │ …  │ │ …  │
```

- [ ] A `ModalBottomSheet` in a translucent `PickerActivity`. It opens at half height and drags to full. It wears the keyboard palette, so it reads as the panel.
- [ ] The content is the keyboard panel's own layout (shared composables, not a copy): the Snippets/Images switch, the folder chips, the 88dp tile grid, and recent images under Images. `ShareSheet` is not reused: that is a save flow, this is a pick flow.
- [ ] **Search** sits at the top and is not focused on open, so the keyboard doesn't jump up. Under Snippets it matches title or text across every folder, and the folder chips hide while it has a query. Under Images it matches the file name.
- [ ] **Tap** copies, records the use, then closes the sheet. Text is a plain clip; an image is a `FileProvider` URI clip. Android 13+ shows its own clipboard confirmation; below 13, a "Copied" toast.
- [ ] **Long-press** opens the actions in the sheet: Edit in app, Delete (with Undo in a strip at the bottom), Share for image snippets, and the Folder chips to move it. On a recent image: Copy and Share.
- [ ] **[⌨]** in the header opens the system keyboard picker. The keyboard switch lives here now.

## 14. Snippet list round: header, Organise, bin, tags — **list-v02, overrides §6.1 rows and §8.1 where they differ**

### 14.1 Header (issue #8)

- [ ] The large header moves only when the list scrolls (§8.1). Dragging the empty header does nothing; a tap on the mark or the wordmark does nothing visible.
- [ ] The list can't show empty space where its rows should be; scrolling still collapses and expands the header.

### 14.2 Organise sheet (issue #10)

- [ ] **Row actions:** tap edits; swipe left deletes (§11.13, 40%); swipe right opens **Organise** (25%); long-press keeps the menu (Move to folder, Delete).
- [ ] **Swipe right:** background `secondaryContainer`, `onSecondaryContainer` `Icons.AutoMirrored.Rounded.DriveFileMove`. The same feedback as delete: colour, icon scale and haptic switch at the threshold and revert below it. The swipe commits and snaps back (`confirmValueChange` returns false) while the sheet rises.
- [ ] **Sheet:** `ModalBottomSheet` at wrap-content height. Title: the snippet's name in `titleSmall`. Under it, a "Folder" label and a single-select `FilterChip` row: "None (top level)" first, then the folders, the current one selected.
- [ ] Tapping a folder moves the snippet at once. Snackbar: "Moved to Personal" with "Undo", which puts it back. No Save button.

### 14.3 Bin (issue #5)

- [ ] Deleting a snippet moves it to the bin for 30 days. The snackbar everywhere in the app reads "Moved to bin" with "Undo".
- [ ] **Entry point:** "Bin" in the list's overflow menu, always shown so the bin can be found before it is needed; "Bin (N)" once it holds something (Erwann, 2026-10-28).
- [ ] **Bin screen:** a `TopAppBar` titled "Bin" with a back arrow and "Empty bin" in its overflow; under it, "Snippets are deleted forever after 30 days." in `bodyMedium`, `onSurfaceVariant`.
- [ ] **Row:** title (`titleMedium`), one line of preview, then `⧗ 27 days left · from ▭ Personal` in `labelSmall` (`Icons.Rounded.HourglassEmpty`, 14dp; folder icon 12dp), and a trailing Restore `IconButton` (`Icons.Rounded.Restore`). "Days left" rounds up and turns `error` at 3 days or fewer; the hourglass stays, so colour is never the only signal. "from ▭ Personal" is dropped when the folder no longer exists.
- [ ] Tapping a row opens a read-only preview with Restore and Close.
- [ ] **Restore** (↺ or swipe right, 25%): no confirmation; snackbar "Restored" with "Undo", which puts it back in the bin with its original countdown. It returns to its folder, or the top level if that folder is gone.
- [ ] **Delete forever** (long-press or swipe left, 40%): dialog "Delete forever?" / "This can't be undone.", confirm in `error`.
- [ ] **Empty bin:** dialog "Delete N snippets forever?", confirm in `error`.
- [ ] Deleting a folder is unchanged (§10.4): its snippets move to the top level, and the folder isn't binned.

### 14.4 Tags and the folder pill (issue #6)

A snippet lives in one folder and can carry any number of tags.

- [ ] **Row meta line:** `≡ 1 h ago  (▭ Personal)  #Email  #Work  +2`.
  - **Folder pill** (filled): `secondaryContainer` / `onSecondaryContainer`, 18dp tall, 6dp corners, 6dp horizontal padding, a 12dp folder icon, `labelSmall`. A static `Surface`, not a chip. Shown in "All", hidden inside that folder, absent without a folder. No per-folder colours.
  - **Tags** (outlined): `outlineVariant` border, `onSurfaceVariant` text, `#` prefix, no icon, 18dp. At most two, then `+N`; when space runs out, tags fold into `+N` first, and the time and the folder pill always stay whole (`MetaLine`).
  - **Sentence case** everywhere a tag is shown (`#Email`), never all caps (Jotter review). Stored lowercase.
- [ ] **Editor:** a Tags field under the folder picker: one `InputChip` with ✕ per tag, a text field that suggests existing tags as you type (`SuggestionChip`s). Enter, a comma or a space adds a tag.
- [ ] **Organise sheet (§14.2):** a "Tags" section under the folders, the same field. From now on the sheet stays open on a tap and closes on a swipe down or a tap outside; the "Moved to … · Undo" snackbar shows when it closes, if the folder changed.
- [ ] **Filtering:** a second row under the folder chips, shown once any tag is in use: outlined, multi-select `FilterChip`s. Several narrow to snippets with all of them. It works inside a folder too.
- [ ] **Search** also matches tag names, with or without `#`.
- [ ] Keyboard: no tags in v1.

### 14.5 Jotter review

- [ ] The selected folder chip trades its folder icon for `Icons.Rounded.Check`, so selection never rests on its fill alone (Erwann is colourblind).
- [ ] The folder chip row ends with an outlined **"+ Add"** chip (`outlineVariant` border, `Icons.Rounded.Add`), which opens the New folder dialog.
- [ ] **Search** is a full-width pill (`surfaceContainerHigh`, `CircleShape`, 56dp, 16dp side margins) with a leading search icon and a trailing ✕ that closes it, in place of the old bar with a back arrow.

## 15. Stickers: **a third keyboard tab, overrides §10.1's two modes**

A sticker is a saved image marked as a sticker. There are no packs, no downloads and nothing from the network: Pastille pastes your own things.

### 15.1 Keyboard

- [ ] Tabs, in order: **Snippets · Stickers · Images**. Pills show icons (`ShortText`, `EmojiEmotions`, `Image`, 20dp), and only the selected one also shows its label. Under 400dp all three are icons only. Each keeps `Role.Tab` and its label as `contentDescription`.
- [ ] Right-hand actions: Snippets has Add and Reorder, Stickers has Add ("Add stickers", which opens the app's picker), Images has none. Switch keyboard and Settings are always shown.
- [ ] The last tab reopens. Switching slides on X, with direction by index. Settings › "Show in the keyboard" includes Stickers (on by default).
- [ ] `StickerGrid`: columns = `((width − 12) / 72dp)` clamped to 4–10, square cells, 4dp gaps, padding 6/4/6/20dp. That is 5 columns and just under 4 rows at 411dp with the default height. One flat grid in manual order, with no folders and no pin.
- [ ] Cells have no chrome. The sticker is `Fit`, centred, at a 6dp inset on `tray`, never cropped. Opaque images are clipped to 8dp corners. Press: a `keyPressed` 10dp square over 60ms, with no ripple, scale or spring.
- [ ] Tap inserts with the real MIME type, then "Return after an image" applies. Fallback: the real type, then a PNG copy (static stickers only), then the clipboard. Animated stickers are never transcoded.
- [ ] Long-press: the Actions state rises. Its preview is 120dp, `Fit` on `tray`, and plays if animated; tapping it inserts. Buttons: Edit in app, Move to snippets, Delete. Image snippets' Actions gain "Make sticker".
- [ ] Animation: the first frame in the grid, playing only in the Actions preview. With reduced motion it doesn't play.
- [ ] Empty: "No stickers yet", with "Add stickers" and "Or share images to Pastille and choose Sticker."
- [ ] Stickers never appear under Snippets, `All` included.

### 15.2 App

- [ ] **Snippets | Stickers switch** (Iris, 2026-10-22; Erwann: "bizarre de mélanger les folders de snippets avec les stickers"): a `SingleChoiceSegmentedButtonRow` between the wordmark and the folder row, full width less 16dp each side, always shown. Material's check mark stays on the selected side, so the state never rests on colour. Stickers are a kind of thing, not a folder: there is no Stickers chip in the folder row.
  - Snippets: the folder row (`All` = every snippet, then folders, then "+ Add") and the tag row, as before; FAB "New snippet".
  - Stickers: no folder or tag row; the grid below; FAB "Add stickers".
  - The last mode reopens (`appStickersMode`). Back steps out one level: Reorder, then Stickers to Snippets, then a folder to All, then the app closes. Search stays global and finds both kinds, stickers with their pill. Overflow › Reorder applies to the mode on screen; the switch is disabled while reordering.
- [ ] Stickers mode shows a grid: `(width − 32) / 88dp` clamped to 3–6 columns, `surfaceContainerLow` 12dp cells, the sticker `Fit` at a 10dp inset. No swipes. Reorder through the overflow Reorder mode.
- [ ] Tap: the Organise sheet with a 160dp preview, a Description field, a Sticker switch and Delete. Long-press: Move to snippets, Delete.
- [ ] FAB "Add stickers" (`AddPhotoAlternate`): the photo picker, up to 20 images. Snackbars: "Added 6 stickers · Undo", "Added 4 stickers · 2 moved from snippets", "Added 20 of 34 stickers".
- [ ] Share sheet, for images: a "Save as: Image / Sticker" row that remembers the last choice. Sticker hides the folder and pin rows.
- [ ] Any image snippet's Organise sheet has the Sticker switch. Importing into Stickers flips an existing image snippet to a sticker rather than duplicating it, and says so.

### 15.3 Not doing

GIF search, network sticker search, packs, stores, Emoji Kitchen, AI stickers or suggestions, avatar stickers, cropping, background removal, a recents strip, autoplaying grids, and sticker folders in v1.

### 15.4 Motion

Only the selected pill's width change is new: `SHORT_MS` with `Standard`, snapping under reduced motion. Everything else uses existing tokens: the X slide between tabs, `animateItem` on cells, and the Actions state rising (§10.6.3).


## 15. Share and backup (2026-10-28)

- **Share:** a snippet row's long-press menu and the sticker grid's long-press menu gain "Share" (`Icons.Rounded.Share`), above Delete. It opens the system share sheet, where Quick Share appears by itself.
- **Settings › Backup**, the last group, in the existing `SettingsGroup` / `SettingsRow` style:
  - Off: one row, "Back up automatically", subtitle "Keep a copy in a file you choose, in Google Drive or on this phone. Pastille updates it after every change.", chevron; opens the system "create file" picker.
  - On: "Back up automatically" with "pastille-backup.zip · Last backed up 5 min ago" (tap: choose another file), then "Back up now", "Restore from this file" ("Adds what isn't already in Pastille", one confirmation), "Stop backing up" ("The file stays where it is").
  - Problem: the first row turns destructive (error tile, error title) and reads "Can't reach pastille-backup.zip. Tap to choose a file again." or "The last backup to pastille-backup.zip failed. Tap to choose a file again."
  - Under the group, `bodySmall` in `onSurfaceVariant`: "Your snippets, stickers and images stay on your phone unless you export, share or back them up yourself."
- **Receiving a backup:** a plain `AlertDialog` over a translucent activity: "Import this backup?", "This backup holds 12 snippets and 3 stickers. Anything already in Pastille is skipped.", Import / Cancel; the result is a toast.
- **QR code (2026-10-28):** a text snippet's long-press menu gains "Show QR code" (`Icons.Rounded.QrCode2`), after Share and before "Send to another phone". It opens a full-screen dialog on plain white whatever the theme: the title (`titleLarge`, black, two lines at most) with a Close button on its right, the code centred and as wide as the screen allows (at most 480dp) with its four-module white quiet zone, and under it, in `bodyMedium` grey: "Scan it with the other phone's camera, then share the text to Pastille." While it shows, the screen stays on at full brightness. TalkBack reads the code as "QR code for <title>". Too long for the biggest code, the item stays in the menu, disabled, with a second line in `bodySmall`: "Too long for a QR code: send it to another phone instead". Images and stickers have no QR item.

## 20. Redesign after Sacha's mock-up (Iris, 2026-10-28) — overrides §8, §12 and the list rows of §6.1

Sacha's mock-up (`docs/design/pastille-sacha-ui-2026-10-28.png`: list, editor, settings, the peeling-sticker mark) is a strong reference, not a pixel spec. Where Android, Material 3, accessibility or Pastille's flows need it, we deviate and say why below. Renders on invented data (list, editor, settings, stickers, the keyboard with its Recent row at 360dp and 411dp, the share sheet, the QR sheet and both import dialogs; dialogs and sheets are composited from their own windows) come from `app/src/test/java/app/beansontoast/pastille/redesign/RedesignRenders.kt`, run with `PASTILLE_RENDERS=<dir> ./gradlew :app:testDebugUnitTest --tests 'app.beansontoast.pastille.redesign.*'` (one JVM per render, since Robolectric's native canvas aborts when several share one).

**Brand**

- [x] **The original mark stays** (Erwann, 2026-10-28: « Pas convaincu de l'icône pour le moment. Je préfère l'ancien. »). Sacha's peeling sticker was traced into the launcher, monochrome, tile and in-app marks in `10b10c8` and reverted: the launcher foreground and background, the monochrome layer, the Quick Settings tile (back on `ic_pastille_mark`), the list header, share sheet and import dialogs all use the pre-redesign mark and its colours (`ic_launcher_*` in `colors.xml`). `assets/icon.png`, `assets/icon-monochrome.png` and fastlane's `icon.png` are rendered from the launcher layers by `scripts/store-images.sh` (below). The app palette in `Theme.kt` stays: it never depended on the mark. Sacha's direction is kept for a later look in `docs/design/pastille-sacha-mark-v1.png`. Sacha redrew the F-Droid feature graphic with this mark (PR #23).

**List**

- [x] Compact header: mark + wordmark, search and overflow; no large collapsing bar.
- [x] Snippets | Stickers stays Sacha's two-half control (a two-segment `SingleChoiceSegmentedButtonRow`, the selected half carrying a check, so the state is a shape too).
- [x] Folders are chips (All with a grid glyph, the selected one with a folder glyph and the filled container), with a trailing + chip.
- [x] Rows are `surfaceContainer` cards, 16dp corners, 8dp apart: title, time top-right, the preview under it, the copy button vertically centred against the card.
- [x] Tabular figures on the time (`fontFeatureSettings = "tnum"` on `labelMedium`) and a fixed two-line preview (`minLines = 2` while collapsed), so every card with a preview is the same height and the copy buttons line up. A snippet whose text is its title keeps its one-line card.
- [x] Extended "+ New snippet" FAB ("Add stickers" on Stickers).

**Editor**

- [x] A page, not a dialog: back, delete, overflow; the title as a headline; a folder chip with a drop-down and the tag chips under it; the body on its own surface; "Saved · 52 characters" as the footer.

**Settings** (overrides §12's top bar, tiles, hairlines and Keyboard group)

- [x] Plain `TopAppBar` with an `IconButton` back arrow; the large collapsing bar and the tonal back button go.
- [x] Group headers in `titleSmall` `onSurface`, marked as headings for TalkBack.
- [x] Connected cards: rows separated by a 2dp gap of the ground, not a hairline; outer corners 20dp only.
- [x] Plain monochrome glyphs (24dp, `onSurfaceVariant`, `error` when destructive), no tiles. Titles at regular weight.
- [x] Value subtitles: Style shows its value, Height its value (or "x upright · y sideways"), Clear after copying its delay. The clipboard caveat moved into the delay dialog.
- [x] Style and Height are sub-pages (`SettingsPage`, a 200ms crossfade, system back returns to Settings), each with its live preview on top.
- [x] Switches carry a check on the thumb when on (`PastilleSwitch`), so on/off is a shape as well as a colour.
- [x] **Backup (folders, 2026-10-29, Iris):** on opens the folder picker and the switch shows on only once a folder is chosen. Subtitle "<folder> · <status>", or "<file> · single file · <status>" for a single-file sync. Turning it on asks "Where should Pastille sync?": "Choose a folder" (first: it finds or creates the file; Google Drive offers folders), "I already have a pastille file", "Start a new sync file" (first phone only), one picker after. "Change where it syncs" opens the same choice. On: Sync now, "Restore from the synced file", then "Choose another folder" (or "Use a folder instead" for a single file), whose subtitle names duplicates: "2 sync files here · using the newest, 12 Oct 14:02". The rest of this entry predates folders.
- [x] **Backup:** "Sync automatically" is a switch row. On opens the file chooser (nothing syncs until a file exists); off forgets the file and leaves it where it is (was "Stop syncing"). With sync off, "Use an existing file" follows; with it on, Sync now, Restore from this file, and "Choose another file". A problem whose message says "Tap to choose…" (Access, Write, NotKept, ReadOnly, CantOverwrite) shows on "Choose another file", in `error`, because a tap on the switch row would turn syncing off; the switch row then reads "name · Not syncing". Read and Mismatch stay on the switch row. pCloud diagnostics (`SyncDiagnosis.providerLabel`) are unchanged.
- [x] **About** keeps main's rows and behaviour (version copy, source, licence, third-party notices, crash report) and inherits the new row style.

**Bin and stickers**

- [x] Bin rows are the list's cards (16dp corners, `surfaceContainer`, 8dp apart) instead of full-width rows under hairlines; swipe to restore or delete is unchanged.
- [x] One empty-state template everywhere (`ui/EmptyState.kt`: a glyph in a disc, one line, an optional reason, at most one action): list, folder, search, bin, stickers. The stickers one has no button, since "Add stickers" is already the FAB.

**Deviations from Sacha, and why**

- **Switch back to stays an inline radio list**, not a row with a value and a chevron as in the mock-up: Erwann asked to see the whole list here (« On peut pas avoir la liste entière réellement ici ? »), and reversing that is his call.
- **Show in the keyboard stays a segmented row** in the Keyboard card: it is a multi-choice the mock-up doesn't show, and a sub-page would hide which tabs are on.
- **The Backup card has more than Sacha's one Sync row**: two phones need "Use an existing file", restore and a way to fix access, and the privacy and two-phone notes stay under the card.
- **Group titles and row titles at regular weight**, Sacha's look, but headers in `onSurface` rather than his dim grey, for contrast in light theme.
- **48dp targets** on every row and chip even where the mock-up draws them tighter.

**Not done yet** (open for the next pass)

- [x] The same language on the share sheet, the import dialogs, the setup card and the QR sheet (Iris, 2026-10-28):
  - **Share sheet:** the colour mark (24dp, drawn, not tinted) heads the status line in place of the dot; the preview sits on the list's card (`surfaceContainer`, 16dp corners, 16dp padding); folders are the list's own chips (`ui/FolderChip.kt`, shared, with `Role.RadioButton` here), "No folder" first with a folder-off glyph, no divider; "Save as" is a `titleSmall` heading over the two-half Image | Sticker control with a check on the selected half.
  - **Import dialogs:** both open with the mark as the dialog icon and a centred title. The backup one reads "Import to Pastille?" (was "Import this backup?"); the single-item one keeps "Add “…” to Pastille?" and shows the text on a `surfaceContainerHighest` card, 16dp corners, six lines at most.
  - **Setup card:** a heading for TalkBack, and each step is a Settings row: a 24dp `onSurfaceVariant` glyph (Keyboard, Photo library), the sentence in `onSurface`, the action as a `FilledTonalButton`, 56dp tall. "Turn on Pastille in your keyboards", "Allow photos, so your images show in the keyboard".
  - **QR sheet:** the editor's page header, close first then the title as `headlineSmall` (a heading). Paper and ink stay whatever the theme, since a scanner reads dark on light best; the hint loses its full stop like every other one-line hint.
- [x] The keyboard's three modest wins, its look otherwise unchanged (Iris, 2026-10-28):
  - **Tabs are glyphs only, at every width** (Iris, 2026-10-29; was: the selected tab's label at ≥400dp). Every tab is a fixed 48dp by 32dp, so a selection never reflows the bar; one `stripButton` pill slides between tabs on `screenSpring` (fades in place with reduced motion), the glyph's tint following it; press is the plain ripple inside the pill. TalkBack reads each tab's name. Why: the label that grew in on the selected tab, and never on the clipboard, was both the switch's jank and an inconsistency (Erwann, 2026-10-29: « on dirait que ça a un impact surtout sur le texte », « pourquoi ils ont un texte quand ils sont choisis, sauf Clipboard ? »). `TabSwitchFrames` renders the switch frame by frame.
  - **Two preview lines when the height allows:** the tile's title and preview now have fixed line heights (22sp, 20sp) and `previewLinesThatFit()` works out how many whole preview lines fit in the 88dp tile at the current font scale: two at 100%, one around 130%, none when the title needs the room. Lines are whole, never clipped mid-glyph.
  - **48dp targets:** toolbar actions, tabs, folder chips and the Recent row's pills already had them (32dp visuals in 48dp targets); the status strip was 44dp tall and is now 48dp, so its action button isn't clipped.
  - **The clipboard** (§21) is its own view behind a toolbar tab, no longer a row above the folder chips.
- [x] Springs ≤250ms with reduced-motion fades across the app's own transitions (Iris, 2026-10-28). The building blocks are in `ime/PastilleMotion.kt` (`screenSpring`, `screenTransition`, `peerTransition`, `rowEnter`/`rowExit`, `glyphEnter`/`glyphExit`); the keyboard panel keeps its own tweens.
  - **One spring:** critically damped (no overshoot), stiffness 800, so it settles to 1% of its travel in about 235ms whatever the distance.
  - **Screens** (list ↔ editor, settings, bin in `MainActivity`; Settings ↔ Style and Height): a shared-axis slide of a tenth of the width in the direction of travel (deeper goes forward, back comes back), the incoming screen fading in on the spring, the outgoing one fading out in 120ms so the two never overlap muddily.
  - **Snippets | Stickers:** a fade-through, the incoming view settling from 96% scale, no travel, since they are peers; the folder-chip row expands or collapses with it.
  - **Folder chips:** the selection's folder glyph grows in beside the label on the spring, and the fill follows the same spring.
  - **Reduced motion** ("Remove animations", read once per activity in `PastilleTheme` into `LocalReduceMotion`): opacity only, outgoing first, done in 210ms; rows and glyphs fade and their size snaps.
  - **Not ours to tune:** `ModalBottomSheet` (Organise, share, picker) keeps Material 3's own sheet motion, which this version doesn't expose; the segmented control's check is Material's too. Both already respect the system scale.
- [x] Contrast measured on every colour role the app and the keyboard use, against WCAG AA (4.5:1 text, 3:1 for a component's state or boundary), light and dark (Iris, 2026-10-28):
  - **App, light:** `onSurface` 13.3–17.3:1 on every surface and container; `onSurfaceVariant` 6.0–7.8; `primary` 4.5–5.9 (lowest on `surfaceContainerHighest`, where no primary text sits); `error` 5.0–6.5; `onSecondaryContainer` on `secondaryContainer` 10.2; `onPrimary` on `primary` 5.9. Switch track and segmented borders (`outline`) 3.9–4.2 against their ground, the checked track (`primary`) 5.9. **Dark:** every pair 6.1:1 or more for text, `outline` 3.6–4.0. All pass; nothing changed.
  - **Where the fill alone would fail, it is never alone:** a selected chip's `secondaryContainer` is only 1.3–1.4:1 against the ground in light, so selection also carries the glyph and the heavier label (chips) or the check (switches, two-half controls). Cards (`surfaceContainer` on `surface`, 1.1:1) are grouping, not controls, and need no boundary.
  - **Keyboard:** labels on keys 6.9–16:1, icons on the strip and tray 5.0–6.1, `labelSecondary` on the tray 5.3–5.4, the selected tab 9.1–11.7. Two failures, fixed: the status strip's action in `accent` on `keyPressed` (3.5:1 light, about 2:1 dark) now uses `label` at semi-bold; the tile preview at 72% of `label` measured 4.49:1 on the dark key and is now 76%. The Material You palette's tones come from the wallpaper and can't be measured ahead.

- [x] **Icon contrast, app-wide (Erwann, 2026-10-28: the editor's back, delete and ⋮ near-black on dark).** Cause: `MaterialTheme` never sets `LocalContentColor`, whose default is black; only a `Surface` or `Scaffold` does, and the editor's header sits on a plain `background(surface)` column, so every untinted `Icon` there drew black. `PastilleTheme` now provides `onSurface` as the content colour at its root, so an untinted icon is `onSurface` on the ground in both themes (13–17:1), and inside any `Surface` Material's own pairing still wins. Every explicit tint was audited: `onSurfaceVariant` (6.0:1 or more), `onSecondaryContainer` on chips, `error`, `primary`; the QR sheet keeps its fixed black on white; the keyboard sets its own content colour in `KeyboardTheme`. The app has no Material You: the Auto style only colours the keyboard, whose palette was measured in the contrast pass above.
- [x] **"Add tags" is a field, not a line of grey text:** the tag input wears a 1dp `outline` pill the shape of the tag chips it makes, with a tag glyph (`Sell`, `onSurfaceVariant`) before "Add tags", 48dp target.
- [x] **No layout jumps (Erwann, 2026-10-28: « ça jump quand on arrive sur la page ou clic sur les folders »):**
  - **Folder chips never change width on selection.** Both faces (plain label; glyph and semi-bold label) are laid out on top of each other, the chip takes the wider, and only their opacity moves on the spring (150ms fade with reduced motion). The glyph no longer grows in, so the row never reflows; the hidden face is out of the semantics tree.
  - **Nothing below the folder row draws before the first read.** Snippets, stickers and folders start as "not loaded" rather than empty, so the list no longer flashes "No snippets yet" and then jumps, and the tag row arrives with the list rather than pushing it down. Same in the Bin ("Bin is empty" no longer flashes).
  - Kept: the folder row still expands and collapses with Snippets | Stickers, since that is a change of view, not a jump inside one.

## 21. Clipboard (2026-10-28; its own view since Erwann's « ça fout quoi dans snippets »)

- **Where:** its own view, Gboard's pattern, not a row inside Snippets (the first version's "Recent" row read as snippets). A clipboard tab (`ContentPaste`, TalkBack "Clipboard") ends the toolbar's tab group, shown whenever Settings › Keyboard › Clipboard is on, even with Snippets off in "Show in the keyboard". It is not a `KeyboardMode`: it isn't one of the "Show in the keyboard" choices, and it isn't remembered across openings.
- **Tab:** always icon-only, the tabs' own 48dp target; selected, it wears the tab pill and the mode tabs go plain, so the selection is a shape as well as a colour. Four tabs and four actions don't fit at 360dp (Maya measured: 396dp), so **Reorder left the toolbar** and is the trailing "Reorder" chip of the Snippets folder row (shown with folders or two snippets or more), like the app list's trailing + chip. In the Clipboard view the toolbar's first action slot holds Clear (`DeleteSweep`, "Clear clipboard"; `ClearAll` read as the Snippets glyph beside it) while there are clips.
- **View:** newest first, one `key` card per clip (12dp corners, 16dp by 12dp padding, 8dp apart, at least 48dp tall), the text on two lines in `bodyMedium` `label`. Press: `keyPressed` over 60ms, no ripple (§11.5). Empty: one line, "Things you copy appear here for an hour", in `labelSecondary`.
- **Tap** pastes (TalkBack action "Paste") and the view stays, as in Gboard; then "Return after a snippet" applies. **Long-press** ("More actions") raises the Clip state, titled "Clipboard": the text (four lines, tap pastes) on `key`, then Paste, Save as snippet, Remove as the snippet Actions' buttons, and under them in `bodySmall` `labelSecondary`: "Clipboard items stay on this phone for an hour, never in a backup." Back closes the Clip state, then the view.
- **Settings › Keyboard › Clipboard:** a switch row in §20's style (`ContentPaste` glyph, `PastilleSwitch`), on by default, after "Show in the keyboard": "Your last 10 copies, for an hour, behind the keyboard's clipboard button. Memory only, never backed up; passwords are skipped". Off clears what is kept at once and hides the tab.
- Nothing rests on colour: the tab by its glyph and pill, every card by its text.
- **Pastille's own copies stay out**, all of them under a `pastille:` label (`CLIP_LABEL_PREFIX`): snippets, and since 2026-10-28 the About version and the crash report too (`copyOwnText` in `clipboard/OwnClip.kt`; Compose's clipboard gave them no label, so they showed up in the row).

## 22. Keyboard follow-ups (Iris, 2026-10-28) — overrides §11.4's layout and §21 where they differ

- **Toolbar sides.** Browsing, the tools sit at the start and the content tabs at the end, where a right thumb lands: Settings (`Settings`), Switch keyboard (`Keyboard`, long press opens Android's picker), then the shown tab's own action in a fixed 48dp slot (New snippet, Add stickers, Clear clipboard; empty for Images, so nothing beside it moves). A titled view (Keyboard settings, Add, Actions…) keeps back and title at the start and its tools at the end (the action slot, Switch keyboard, Settings). The whole row crossfades between the two on the same key as before (`fadeIn(150, delay 60)` / `fadeOut(90)`; none with reduced motion). Three tools and four glyph tabs take 336dp at any width; no tab shows a label (§20).
- **Tab order and reopening.** The tabs run Clipboard, Snippets, Stickers, Images. The clipboard is now a `KeyboardMode` (`isContent = false`), so it is remembered like the others: the keyboard reopens on the tab last used, the clipboard included, and nothing ever jumps to it on its own. A tab switched off gives way to the first content tab still on, never the clipboard (`effectiveMode`). Back on the Clipboard tab acts like back on any tab. The Quick Settings picker shows only the content tabs.
- **Reorder stays the trailing chip of the Snippets folder row.** The reshuffle frees no room: three tools and four tabs still fill 336 of 360dp, and a fourth tool would not fit.
- **Clipboard is a "Show in the keyboard" choice, and the only switch for it** (overrides §21's separate Settings › Keyboard › Clipboard row, which is gone). Off hides the tab, records nothing and clears what is kept at once (clips are memory only). Stored as `clipboard_enabled`, which starts from the old `recent_clipboard` value, so an upgrade changes nobody's keyboard (`ClipboardTabUpgradeTest`); fresh installs have it on. "At least one stays on" covers Snippets, Stickers and Images only (`canSwitchOff`): the clipboard can always go and can't be the last one left. In the app the four choices are chips that wrap (a four-way segmented row truncated at 360dp), under the subtitle "One of Snippets, Stickers and Images stays on. Clipboard keeps 10 copies for an hour, in memory, never passwords".
- **Glyphs on the choices.** "Show in the keyboard" chips carry their tab's glyph (`modeIcon`: `ContentPaste`, `ShortText`, `EmojiEmotions`, `Image`); on, the glyph gives way to a check, with the fill and a semi-bold label (`FilterToggleChip(checks = true)` in the keyboard, the same in the app's chips), the share sheet's pattern. Height choices carry a height glyph (`heightGlyph`, `ime/HeightGlyph.kt`): a phone outline with the keyboard as a bar rising from its foot, one step per preset; in the keyboard it stays on every chip, the selection being the fill, in the app's segmented Height row the selected half shows the check. The keyboard panel's switch rows get the app Settings' plain 24dp monochrome glyphs in `icon` (Return after a snippet `KeyboardReturn`, after an image `Image`), like Image folders and All settings below them.
- **The same glyphs wherever Snippets and Stickers are choices.** The list header's Snippets | Stickers halves carry the tab glyphs (`ShortText`, `EmojiEmotions`); the selected half swaps its glyph for the check, as the share sheet's Image | Sticker already did (Erwann: « Snippets et stickers n'ont pas d'icône »).
- **List card, one right-hand axis** (Erwann, 2026-10-28, 411dp dark: « Bizarre l'alignement »). The time no longer sits on the title's line with copy floating lower at the card's centre: the right column is one unit, the time then the copy button, pulled up so both share the title's centre (`TimeAndCopy`), and rows align to the top, image rows too. The copy glyph sits 16dp from the card's edge, matching the title's start. The folder row's "+" is now one of the row's chips (36dp stadium in a 48dp target, the chips' unselected fill, no outline) rather than an outlined circle, so it shares their height, centre and edges. The header's mark, title and actions were checked on one centre in the 411dp render; nothing to change there.

### Store images (0.1.6)

One command regenerates the six F-Droid screenshots, the README's images, fastlane's `icon.png` (512) and `assets/icon.png` / `icon-monochrome.png` (1024): `./scripts/store-images.sh` (extra arguments go to Gradle, e.g. `--offline`). It renders the real composables on invented data, dark theme (Erwann, 2027-01-02), 1080×2340, through `RedesignRenders.kt` (`ListDark`, `StoreKeyboard`, `StoreClipboard`, `StickersDark`, `EditorDark`, `SettingsDark`, `StoreIcon`), and copies only once every render exists. The keyboard shots sit under an invented chat with Sam, not any real app's chrome. The feature graphic is Sacha's and never touched by the script. The sticker render decodes its stickers once on the test thread before the cards do on `Dispatchers.IO`: the first native decode on a worker aborted the JVM (exit 134, JniConstants "Class not found: java/nio/FloatBuffer").

## 23. Wording: New and Add (Iris, 2026-10-29)

Erwann asked why it was "New snippet" but "Add stickers" (« Ça se tient »). The two verbs are deliberate. **New** makes something from scratch: an editor opens, empty. **Add** brings in what already exists: a picker opens, several at once. Each action keeps one label wherever it appears. A snippet is always "New snippet" (keyboard toolbar tooltip, the Add view's title, both keyboard empty states, the app FAB, both app empty states). Stickers are always "Add stickers" (toolbar, keyboard empty state, FAB). No "Add a snippet", "Add your first snippet" or "Add a snippet here". A new action follows the same test: does it open a blank editor or a picker?

## 24. Splash wordmark (Iris, 2026-10-29)

Erwann: « Pastille n'a toujours pas le texte en splashscreen », then « the text … should be closer to the logo ». Android 12+ pins a branding image to the bottom of the screen, so the word lives in the splash icon itself, a lockup: the launcher mark on its navy disc (112dp) with "Pastille" 28dp under it (16dp read as too close: Erwann, 2026-10-29, « too close ») (Inter Bold 26dp, outlined because a drawable can't use the system font, in the list header's ink: `@color/splash_wordmark`, onSurface per theme). `splash_icon` is 288dp with no system icon background (`Theme.SplashScreen`), everything inside the 192dp circle Android 12+ keeps; the disc is drawn by us and the mark clipped to the launcher's own circle. Android 12+ still assembles the mark (drawable-v31); before 12 the same lockup stands still, and the exit view carries it, word included. No branding image, no custom window background. Render (drawables, not a device): `PASTILLE_RENDERS=<dir> ./gradlew :app:testDebugUnitTest --tests 'app.beansontoast.pastille.redesign.Splash*'`.

## 25. A quieter accent (Iris, 2026-10-30) — overrides the accent roles in `Theme.kt` and §20's FAB

Erwann, on the dark Stickers tab: « Je suis pas un fan de l'accent sur pastille », and asked whether he meant no accent, the wallpaper's colour, another hue or less of it: « Possible je trouve qu'on peut faire juste plus élégant ». Earlier: « Pourquoi tout est bleu ? »

**What was wrong.** Two saturated blues did the accent's work at once: the selected half of Snippets | Stickers in `primaryContainer` `#1C4C82` (a heavy navy slab), and the FAB and selected folder chip in `secondaryContainer` `#9CCBFF` (a bright sky pill). Neither carried meaning the check, the glyph or the value step didn't already carry; the hue was decoration.

**The rule: structure in ink, a whisper of blue.** Neutrals carry the hierarchy; the brand's blue survives only as a muted steel in `primary` (switch track, links, cursor, the share sheet's link host). Selection is a value step plus a shape (the ✓ on the selected half, the glyph and heavier label on the chip), never a hue. The one strong thing per screen is the action, and it is ink: the extended FAB takes `inverseSurface` / `inverseOnSurface` (a pale ink pill in dark, a dark ink pill in light), so it stays obviously the button without colour.

| Role | Dark before → after | Light before → after |
| --- | --- | --- |
| `primary` | `#8EC1FF` → `#A9BFD9` | `#1662C4` → `#3D5A7C` |
| `onPrimary` | `#00315F` → `#1A2A3D` | `#FFFFFF` (same) |
| `primaryContainer` (selected half) | `#1C4C82` → `#434E5D` | `#D3E3FB` → `#D3DAE4` |
| `onPrimaryContainer` | `#D5E5FF` → `#EEF1F5` | `#062A4F` → `#161B22` |
| `secondaryContainer` (selected chip, Settings' "Show in the keyboard" squares, tonal buttons, swipe, sticker pill) | `#9CCBFF` → `#D3D9E1` | `#C4DBFA` → `#C3CBD6` |
| `onSecondaryContainer` | `#062A4F` → `#161B22` | `#062A4F` → `#161B22` |
| `surfaceTint` | = `primary` | = `primary` |
| `inversePrimary` | `#1662C4` → `#3D5A7C` | `#8EC1FF` → `#A9BFD9` |
| Extended FAB | `secondaryContainer` → `inverseSurface` `#E4E7EC` on `inverseOnSurface` `#1C2128` | `secondaryContainer` → `inverseSurface` `#2A3038` on `inverseOnSurface` `#EEF1F5` |

Saturation (HSL) of the accent fills drops from 0.65–1.0 to 0.15–0.24; `primary` from 0.8–1.0 to 0.34–0.39. Surfaces, outlines, `secondary`, `tertiary` and `error` are unchanged.

- [x] **Contrast (WCAG AA), measured:** `primary` as text 7.0–9.9:1 dark, 5.5–7.1:1 light on every surface it sits on; `onPrimary` on `primary` 7.7 / 7.1. Selected half: label 7.5 / 12.3; its fill against the ground 2.21:1 dark (was 2.14, so the value step is kept, not lost), 1.29:1 light (was 1.19). Selected chip: label 12.2 / 10.6; against the unselected chip 10.7:1 dark (was 9.0), 1.37:1 light (was 1.18). FAB: label 13.1 / 11.7; the pill against the ground 15.0:1 dark, 12.2:1 light, where it was 1.29:1 in light. In light, selection still leans on the ✓, glyph and weight first, as before; it never rests on colour.
- [x] **Colourblind check:** every selected state differs from its unselected one in lightness and in shape; no pair relies on a hue difference.
- [x] **Brand untouched.** The launcher mark, its navy disc and the splash lockup (`ic_launcher_*`, `splash_*` in `colors.xml`) keep their colours: a saturated mark on a calm, near-neutral app is the usual relationship and nothing clashes. The keyboard (`KeyboardPalette`) has its own palettes and is unchanged.
- Renders: `PASTILLE_RENDERS=<dir> ./gradlew :app:testGithubDebugUnitTest --tests 'app.beansontoast.pastille.redesign.List*' --tests 'app.beansontoast.pastille.redesign.Stickers*' --tests 'app.beansontoast.pastille.redesign.Settings*'`.

## 26. tutti's settings controls (2027-01-02) — overrides the rows, switches and choices of §12 and §20, the segment square, and the two-half controls

Erwann asked for tutti's settings components in Pastille: the cards, the switches and above all the segmented control. They live in a module of their own, `:design` (package `app.beansontoast.design`, Gamme's packaging), with no user-facing string and nothing of Pastille's, so the files can move to the shared kit unchanged. Pastille's palette and wording stay.

- **Cards and rows** (`SettingsGroup`, `SettingsRow`): a 20 dp card with a hairline edge and 1 dp seams, a 20 dp glyph in a 24 dp slot, words at 56 dp, rows at least 60 dp tall. `ui/SettingsGroup.kt` is gone.
- **Switches** (`SwitchRow`): the whole row is the one target, for a finger and for TalkBack; the switch only draws the state. A click haptic on every change.
- **Short choices** (`OptionsRow`, `SegmentedControl`): a recessed track with a tinted pill on the chosen option, which also takes an edge, a check and a heavier label. Two to four options whose every label fits, measured in the language, width and font size on screen (`SegmentFit`); anything else opens `ChoiceSheet`. No label is ever cut (`LabelsTest`, English and French, 360 dp, fonts 0.85 to 2).
- **Where each is used:** Height is two segmented rows, each option a phone with the panel's share filled, upright for Portrait and on its side for Landscape, always shown in full ink with its label under it and the check in the chosen one's corner (Erwann, 2027-01-02: without the pictures the page was « moins clair »), two by two when a row of four doesn't fit; Clear after copying has five options, so a sheet instead of the dialog; Style stays an open list (`ChoiceOption`); Snippets | Stickers and the share sheet's Save as are `SegmentedControl`s that keep their glyphs, the check taking the chosen one's place.
- **Switch back to is one row** (Erwann, 2027-01-02: « J'aime pas le Switch back en présentation »; overrides the open list of §12): the chosen keyboard's own icon leads it and its name is the line under the title ("Gboard · French" for a language). A tap opens the sheet with every keyboard, and Enable keyboards under them when one isn't. A chosen keyboard since uninstalled or disabled shows the one that takes its place, the first typing keyboard, or Previous keyboard with no other; the stored value is left alone. The row is never disabled, even with both Return switches off: the keyboard button goes there too.
- **Glyphs that mean something** (Erwann, 2027-01-02: « Utilise de plus en plus les icônes s'ils ont du sens »): in that sheet, each keyboard wears the icon Android shows for it (`KeyboardIcon`; a microphone for voice input with none, a keyboard for the rest, the undo arrow for Previous keyboard), after the check, and a language lines up with its keyboard's name. No glyph stands for two things: Clear after copying is a bin with a clock, and both Return rows share the return arrow because they mean the same. Style has none: its four names and the live preview already show the difference.
- **Show in the keyboard** is its own group of four switch rows instead of the 2×2 square (`ui/SegmentSquare.kt` is gone). The last content tab used to refuse with a bump; its row is now disabled and says "One of Snippets, Stickers and Images always stays on".
- **Disabled always says why.** A row or option can only be disabled by passing its `reason`. Title and glyph fade to 0.6; the reason never does, and a switch wears Material's disabled colours once, not twice.
- **Trouble is a mark and words, not red:** a failing sync leads its line with the warning glyph. Photo access leads its line with a check circle or an empty ring, or the warning glyph when only some photos are allowed.
- **Contrast** (`ControlContrastTest`, both palettes): words at least 4.5:1 on every surface they sit on, marks at least 3:1.
- Stored keys and values are unchanged (`SettingsValuesTest` presses every control on the real screen).
- Renders: `PASTILLE_RENDERS=<dir> ./gradlew :app:testFdroidDebugUnitTest --tests 'app.beansontoast.pastille.redesign.Settings*' --tests 'app.beansontoast.pastille.redesign.ShareImage*' --tests 'app.beansontoast.pastille.redesign.List*'`.

## 27. Messages (2027-01-02) — overrides the snackbar and toast lines of §6, §12, §14 and §15

Erwann: « lance la suite, les messages, menus et panneaux ». One message look, after tutti: a tonal card in Pastille's own colours instead of Material's inverse bar, which flashed light over a dark screen (`MessageHost` and `showMessage` in `:design`).

- **The kind is a glyph and words, never colour alone:** a check circle for done, an i for news, the warning triangle for a problem (TalkBack hears "Problem" before the sentence), a spinner for work under way, an hourglass when Android's animations are off.
- **The action** (Undo, Clear now, Install) stays at the end of the words while they keep to two lines there, else it goes under them, so a large font never squeezes the sentence.
- **Behaviour is unchanged:** messages queue, last as long as before (longer with TalkBack), and every Undo does what it did. They sit in the Scaffold's slot, above the floating button, the keyboard and the navigation bar.
- **Settings and the editor** now say theirs on the screen instead of in a system toast.
- **Still a toast, on purpose:** the tile's picker ("Copied") and the import dialog close as they speak, so no Pastille screen is left; the update sheet would cover the screen's own host.
- **Android 13 and later** confirm a copy themselves, so "Copied" and "Version copied" are said only below 13. "Copied · clears in 30s" always shows: Android's notice has neither the time nor Clear now.
- Renders: `PASTILLE_RENDERS=<dir> ./gradlew :app:testFdroidDebugUnitTest --tests 'app.beansontoast.pastille.redesign.Message*'`.

## 28. Menus (2027-01-02) — overrides the menu lines of §6, §14 and §20

One menu look, `ActionMenu` in `:design`, after tutti's: 12 dp corners on `surfaceContainerHigh` with a hairline edge.

- **A glyph on every item that says what it does** (Erwann: « Utilise de plus en plus les icônes s'ils ont du sens »), decorative to TalkBack, which reads the words.
- **The destructive item is last, under a divider,** with the bin glyph and the error colour: place and glyph tell it without the colour. What it does is unchanged, Undo and confirmations included.
- **A disabled item says why** in words at full contrast: "Needs two snippets", "Too long for a QR code…", and now "The bin is empty".
- **A menu is for actions, never for a value.** Move to folder and the editor's folder chip open a `ChoiceSheet` with the current folder checked (`FolderSheet`), as Switch back to does; New folder… sits under the list in the editor. Choosing the folder it is already in just closes the sheet.
- The items and their order are as before, apart from the divider; the keyboard's own menus are untouched.
- Renders: `PASTILLE_RENDERS=<dir> ./gradlew :app:testFdroidDebugUnitTest --tests 'app.beansontoast.pastille.redesign.RowMenu*' --tests 'app.beansontoast.pastille.redesign.Folders*' --tests 'app.beansontoast.pastille.redesign.ListMenu*'`.

## 29. Sheets and dialogs (2027-01-02) — overrides the surfaces and titles of §9.1, §12, §14.2 and §15

Every sheet is the choice sheet's: `PanelSheet` and `SheetTitle` in `:design`, `surfaceContainerLow` with Material's handle, a `headlineSmall` title 20 dp in, and the page clearly behind it (60 % scrim). Every dialog is `MessageDialog`, on the same surface with a hairline edge.

- **Share, Organise and Update** take the surface, the title and the 20 dp sides. Organise's folders are the app's own folder chips, so the chosen one has its glyph and a heavier label and not only a fill. They scroll when a large font makes them taller than the screen.
- **"Where should Pastille sync?" is a sheet** of three rows, each with a glyph, instead of a dialog of bare text; a swipe, Back or a tap outside leaves it, as Cancel did.
- **A dialog's main button is filled and names what it does** (Delete forever, Empty bin, Add, Import, Restore, Copy); the way out is a quiet text button. A destructive question is headed by a bin, so it is a shape and words before it is a colour. Every question still asks, and none was added.
- **The delete-folder question names its folder again:** it had lost it ("Delete ?").
- **Haptics go through one helper** (`Haptics`, now in `:design`, the same calls for the keyboard): select for a choice, confirm for a dialog's button, bump for one that destroys or a name that is refused. All through the View, so Android's touch-vibration switch decides.
- **The picker keeps the keyboard's palette and header,** since it is the keyboard in a sheet; only its scrim follows. The QR page stays ink on paper for scanners.
- Renders: `PASTILLE_RENDERS=<dir> ./gradlew :app:testFdroidDebugUnitTest` with `--tests` on `Organise*`, `SyncPlace*`, `DeleteFolder*`, `EmptyBin*`, `Share*` and `Import*` in `app.beansontoast.pastille.redesign`.
