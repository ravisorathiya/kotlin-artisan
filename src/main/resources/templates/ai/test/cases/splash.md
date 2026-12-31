# Splash Screen

6 test cases. How to run them: [test_cases.md](../test_cases.md).

### TC-076 — Splash screen launches without crash

**Priority:** P0 | **Type:** Runtime

**Requirement:** Splash screen launches without crash.

**Preconditions:** App is installed and not currently running.

**Steps:**

1. Launch the application from the launcher.
2. Observe the first rendered screen.
3. Repeat after force-stopping the application.

**Expected:**

- Application launches without a crash or ANR.
- The intended splash screen or approved launch experience appears.
- No blank, black, white, or incorrectly themed frame is shown beyond the approved launch behavior.

**Evidence:** Logcat, crash/ANR output, and one screenshot of the first screen if a visual check is needed.

### TC-077 — Splash screen navigates to the correct destination

**Priority:** P0 | **Type:** Runtime

**Requirement:** Splash screen navigates to the correct destination.

**Preconditions:** Complete onboarding state and required local data are known.

**Steps:**

1. Launch the app after a fresh installation.
2. Complete or skip onboarding as designed.
3. Relaunch the app.

**Expected:**

- First launch follows the configured onboarding route.
- Subsequent launches follow the returning-user route.
- Navigation occurs once, without duplicate destination screens or a back-stack loop.

**Evidence:** Activity/task logs for the first and returning launches.

### TC-078 — Splash initialization handles slow or unavailable network

**Priority:** P1 | **Type:** Runtime

**Requirement:** Splash initialization handles slow or unavailable network.

**Preconditions:** Network can be disabled or throttled.

**Steps:**

1. Launch with a stable connection.
2. Repeat with slow connectivity.
3. Repeat with Wi-Fi and mobile data disabled.

**Expected:**

- App does not wait indefinitely for a network response that is not required for local startup.
- Offline startup follows the app's documented behavior.
- Loading feedback, if required, remains responsive.
- No crash or ANR occurs.

**Evidence:** Startup timing, network state, Logcat.

### TC-079 — Splash does not repeat after returning from an external activity

**Priority:** P1 | **Type:** Runtime

**Requirement:** Splash does not repeat after returning from an external activity.

**Preconditions:** App has completed its initial launch flow.

**Steps:**

1. Open an external activity using an app action, such as Privacy Policy or system Settings.
2. Return using Back or Recents.
3. Repeat with a temporary system permission dialog.

**Expected:**

- App returns to the appropriate previous screen.
- Splash/onboarding is not unnecessarily replayed.
- Existing screen state is retained according to the product behavior.

**Evidence:** Lifecycle/navigation logs.

### TC-080 — Splash handles process recreation safely

**Priority:** P1 | **Type:** Runtime

**Requirement:** Splash handles process recreation safely.

**Preconditions:** App is in a launch or initialization state.

**Steps:**

1. Start the app.
2. Background it during initialization.
3. Allow the process to be recreated, or use a controlled process-death test.
4. Return to the app.

**Expected:**

- Initialization resumes or restarts safely.
- No duplicate navigation, duplicate initialization side effects, or invalid state occurs.
- The app reaches the correct destination.

**Evidence:** Lifecycle logs and final activity.

### TC-081 — Splash layout is correct on supported screen sizes

**Priority:** P2 | **Type:** Visual/runtime

**Requirement:** Splash layout is correct on supported screen sizes.

**Preconditions:** At least one small and one standard/large supported device or emulator.

**Steps:**

1. Launch on each available screen size and density.
2. Inspect logo, title, background, and system-bar insets.
3. Repeat in light and dark themes if the splash supports both.

**Expected:**

- Branding is correctly positioned and scaled.
- No clipping, stretching, overlap, or unintended system-bar gap occurs.
- The splash follows the approved design.

**Evidence:** Screenshots from each tested configuration.
