# Language - First Launch and Settings

16 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-000 — Ads only appear and request on first-launch language screen

**Priority:** P0 | **Type:** Runtime

**Requirement:** Ads must appear and request on the first-launch language screen but not on the language screen opened from Settings.

**Preconditions:** App is freshly installed, the device is online, and the language-screen ad is enabled in the configuration.

**Steps:**

1. Fresh-install and open the language screen.
2. Complete onboarding.
3. Open Settings > Language.

**Expected:**

- The first screen has the configured ad.
- The Settings version has no ad container, placeholder, or leftover spacing.

**Evidence:** Screenshots of both entry paths.

### TC-001 — Back icon depends on entry path

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** The first-launch language screen must not show a Back icon; the Settings language screen must show one.

**Preconditions:** One fresh installation and one installation with completed onboarding are available.

**Steps:**

1. Compare a fresh-install language screen with Settings > Language.

**Expected:**

- Back is absent during onboarding and present, correctly aligned, and functional from Settings.

**Evidence:** Source condition for the Back icon and one screenshot of each entry path.

### TC-002 — Language onboarding persists until completed

**Priority:** P0 | **Type:** Runtime

**Requirement:** Until the user taps Done/Continue after choosing a language, every new app launch must return to the language screen.

**Preconditions:** App is freshly installed or its data is cleared.

**Steps:**

1. Fresh-install.
2. Open language screen.
3. Close without completing.
4. Relaunch twice.
5. Then complete it and relaunch.

**Expected:**

- Incomplete onboarding always returns to Language.
- After completion, subsequent launches follow the normal app flow.

**Evidence:** Saved onboarding state and activity logs for each launch.

### TC-003 — Reserved spacing between final language and ad

**Priority:** P2 | **Type:** Visual

**Requirement:** The list must leave approximately one language-row of clear space between the final language item and the ad.

**Preconditions:** App is freshly installed, the device is online, and the language-screen ad is loaded.

**Steps:**

1. Scroll to the last language on small and standard screens.

**Expected:**

- The last item is fully readable/clickable and separated from the ad by the designed spacing.
- It is not covered.

**Evidence:** Screenshots with bounds visible if possible.

### TC-004 — Done popup clears after language selection

**Priority:** P1 | **Type:** Runtime

**Requirement:** If returning from an ad causes a Done-button popup, selecting any language must dismiss that popup.

**Preconditions:** First-launch language screen with a clickable ad that opens an external destination.

**Steps:**

1. Tap the ad.
2. Return to the app.
3. Verify popup appears.
4. Tap a language.

**Expected:**

- The popup is dismissed immediately and only the correct language-selection UI remains.

**Evidence:** Popup dismiss code reference and UI hierarchy before and after selecting a language.

### TC-005 — Ad-return Done popup never appears in Settings language

**Priority:** P1 | **Type:** Runtime

**Requirement:** The onboarding Done popup associated with ad return must not appear on the Settings language screen.

**Preconditions:** Onboarding is complete and the device is online.

**Steps:**

1. Complete onboarding.
2. Open Settings > Language.
3. Pause/resume the app and, if any ad link is available, return from it.

**Expected:**

- No onboarding popup is shown in the Settings flow.

**Evidence:** Popup condition in source code and activity/UI hierarchy after resume.

### TC-006 — All visible text localizes app-wide

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** Changing the app language must update all user-facing app text.

**Preconditions:** App supports multiple languages, and a list of all screens, dialogs, menus, and notifications is available.

**Steps:**

1. Change to each supported language.
2. Navigate through every reachable screen, dialog, menu, notification, toast, empty state, and error state.

**Expected:**

- All user-facing strings use the selected language except approved proper nouns or third-party content.
- No hard-coded source-language text remains.

**Evidence:** Screen inventory with screenshots and a list of inspected routes.

### TC-007 — Localized text is not clipped or misaligned

**Priority:** P1 | **Type:** Visual

**Requirement:** In every supported language, text must remain visible and correctly aligned, especially on small screens.

**Preconditions:** App supports multiple languages, and a small-screen device or emulator is available.

**Steps:**

1. On a small-screen device, inspect every screen at default and largest supported font/display sizes in each language.

**Expected:**

- No button, label, field, or other text is clipped, overlapped, truncated unintentionally, or pushed outside its container.
- Scrolling is available where needed.

**Evidence:** Screenshots for boundary cases and any longest translations.

### TC-008 — Back from onboarding language follows permission flow

**Priority:** P1 | **Type:** Runtime

**Requirement:** Back from the onboarding language screen must follow the defined permission/onboarding flow rather than closing the app.

**Preconditions:** App is freshly installed, and the expected permission/onboarding flow is documented.

**Steps:**

1. Fresh-install.
2. Reach Language.
3. Press system Back.
4. Repeat with permissions already granted and denied where the flow allows.

**Expected:**

- The correct next activity for the current permission state opens.
- The app does not exit unexpectedly.

**Evidence:** Activity logs showing the destination for each permission state.

### TC-009 — No unintended drop shadow

**Priority:** P2 | **Type:** Visual

**Requirement:** The language screen must not display an unapproved drop shadow.

**Preconditions:** The approved language-screen design is available for comparison.

**Steps:**

1. Inspect the toolbar, list, cards, buttons, and ad boundary in light/dark modes.

**Expected:**

- No elevation shadow appears where the approved design specifies a flat surface.

**Evidence:** Screenshots compared with approved design/reference.

### TC-010 — Language thumbnail click animation

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Tapping a language thumbnail must show the intended smooth click animation.

**Preconditions:** Language screen is open and shows language thumbnails.

**Steps:**

1. Tap thumbnails rapidly and normally on multiple rows.

**Expected:**

- Animation starts promptly, stays within the item/rounded boundary, does not flicker, and leaves the correct selected state.

**Evidence:** Click-animation code reference; one screenshot of the pressed state if a visual check is needed.

### TC-011 — Revealing navigation controls does not click ad

**Priority:** P1 | **Type:** Runtime

**Requirement:** A swipe used to reveal system navigation controls must not trigger the language-screen ad.

**Preconditions:** Language screen is open with a loaded test ad, and system navigation controls are hidden or gesture navigation is enabled.

**Steps:**

1. In gesture/immersive mode, swipe from the navigation edge over/near the ad several times.

**Expected:**

- System controls appear, but the ad does not open and no click is registered.

**Evidence:** Ad-click logs showing no click during the swipes.

### TC-012 — Default language selection follows system locale

**Priority:** P1 | **Type:** Runtime

**Requirement:** On first launch, the supported system language must be preselected; otherwise the documented fallback language must be selected.

**Preconditions:** The list of supported languages and the default fallback language are known, and app data can be cleared.

**Steps:**

1. Before fresh install, set device to each supported locale and one unsupported locale.
2. Launch each time after clearing app data.

**Expected:**

- Matching supported locale is selected.
- Unsupported locale selects the documented default.
- Exactly one selection is visible.

**Evidence:** Locale setting plus language-screen screenshots.

### TC-013 — Settings language navigation is correct

**Priority:** P1 | **Type:** Runtime

**Requirement:** Completing a language change from Settings must open Home; pressing Back without completing must return to Settings.

**Preconditions:** Onboarding is complete and at least two languages are available.

**Steps:**

1. Open Settings > Language.
2. Change and confirm language.
3. Repeat and press Back without confirmation.

**Expected:**

- Confirm navigates to Home with the new language.
- Back returns to Settings without an incorrect duplicate screen or lost state.

**Evidence:** Activity back-stack logs for both paths.

### TC-014 — Theme change preserves language

**Priority:** P1 | **Type:** Runtime

**Requirement:** Changing theme anywhere in the app must not change the selected language.

**Preconditions:** App supports multiple languages and light/dark themes, and onboarding is complete.

**Steps:**

1. Select a non-default language.
2. Change app theme and device theme.
3. Relaunch and visit multiple screens.

**Expected:**

- Language preference and displayed translations remain unchanged after every theme change/recreation.

**Evidence:** Before/after settings and screenshots.

### TC-015 — Arabic and Urdu RTL layout

**Priority:** P1 | **Type:** Visual/runtime

**Requirement:** Arabic and Urdu must use correct RTL layout while preserving the intended design; directional icons must mirror appropriately.

**Preconditions:** Arabic and Urdu are supported by the app.

**Steps:**

1. Select Arabic, then Urdu.
2. Inspect all screens, Back arrows, chevrons, list rows, dialogs, and mixed numeric/text content.

**Expected:**

- Layout direction, alignment, reading order, and eligible directional icons are correctly mirrored.
- Non-directional icons are unchanged.
- Nothing overlaps.

**Evidence:** Screen inventory with Arabic and Urdu screenshots.
