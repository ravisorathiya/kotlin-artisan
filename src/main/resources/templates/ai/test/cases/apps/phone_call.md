# Phone call apps

31 test cases. For an app that makes, receives, names, blocks or records phone calls, or shows a screen after one. How to run them:
[test_cases.md](../../test_cases.md). They come on top of the common cases, not instead of them.

`For` says which part they are about: dialer (the default phone app), caller ID, blocker, recorder, after-call screen. Not yours? `NOT_APPLICABLE`.

**Without a second phone**, an emulator can call itself: `adb emu gsm call 5551234`, `adb emu gsm accept 5551234`, `adb emu gsm cancel 5551234`.

## Common cases that change here

| Common case | In a phone call app |
|---|---|
| TC-059 to TC-064 App-open ads | Also none while a call rings or is active: CALL-022 |
| TC-075 Notification goes away by swipe | Not the one of an active call: it stays until the call ends |
| TC-082 and TC-139 Exit dialog on Back | Never from the call screen: Back leaves the screen and keeps the call, CALL-019 |
| TC-159 Works offline | A phone call needs no internet. Only a name or spam lookup does: CALL-026 |

## Cases

### CALL-001 — An incoming call is seen on a locked phone

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** A ringing call must be on the screen, with the phone locked or in use.

**Preconditions:** The app is the default dialer.

**Steps:**

1. Lock the phone and call it.
2. Unlock it, open another app and call again.
3. Turn off the full-screen notification access of the app (Android 14 or higher) and call with the phone locked.

**Expected:**

- Locked: the full call screen shows, with Answer and Decline.
- In use: a heads-up notification shows, and the other app keeps running.
- Without the access: the notification still rings and has both actions.

**Evidence:** Notification dump, activity state, and the check of `canUseFullScreenIntent()` in the code.

### CALL-002 — The default phone app role is asked for, refused and lost

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Dialer, caller ID, blocker

**Requirement:** The app must work out its role each time it opens, never from a saved flag.

**Preconditions:** The app doesn't have the role.

**Steps:**

1. Refuse the role.
2. Ask again and accept.
3. Make another app the default in the system settings, then come back.

**Expected:**

- Refused: the app says what doesn't work without it, and doesn't ask in a loop.
- Lost: the app notices when it opens again and stops showing features that need the role.

**Evidence:** Role state from the system next to what the screen shows.

### CALL-003 — An emergency number is never blocked or changed

**Priority:** P0 | **Type:** Static | **Session:** 0 | **For:** Dialer, caller ID, blocker

**Requirement:** Blocking, prefixes, SIM rules and number formatting must not touch an emergency number.

**Preconditions:** None specified.

**Steps:**

1. Read each place that blocks, rewrites or delays an outgoing or incoming number.
2. Look for the emergency number check in each one. Never place a real emergency call to test.

**Expected:**

- Each path checks for an emergency number first and leaves it to the system.
- No ad, dialog or wait comes before the call.

**Evidence:** Source reference of each check, and a unit test with a fake emergency check.

### CALL-004 — Calling works when the call permission is refused

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Any app with a call button

**Requirement:** Without the permission a call button must open the phone's dial pad with the number in it.

**Preconditions:** The call permission is refused for good.

**Steps:**

1. Tap a call button.

**Expected:**

- The dial pad opens with the right number.
- No crash, and no button that does nothing.

**Evidence:** Logs of the intent that opens.

### CALL-005 — Answer and Decline act once

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** Fast or double taps on Answer, Decline or End must act once.

**Preconditions:** A call is ringing.

**Steps:**

1. Double tap Answer.
2. On the next call tap Answer and Decline at almost the same time.
3. Answer from the notification while the call screen is open.

**Expected:**

- The first action wins.
- The screen and the notification show the same state.

**Evidence:** Call state logs. A unit test sends the action twice.

### CALL-006 — The caller hangs up while it rings

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** The ringing screen must go away as soon as the call ends.

**Preconditions:** A call is ringing.

**Steps:**

1. End the call from the other phone.
2. Tap Answer at the same moment on a second try.

**Expected:**

- The screen, the sound, the vibration and the notification stop together.
- Answering a call that is gone does nothing and doesn't crash.

**Evidence:** Call state logs and the notification dump.

### CALL-007 — A second call comes during a call

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** A waiting call must not end or hide the first one.

**Preconditions:** A call is active, and a third phone is available.

**Steps:**

1. Call from the third phone.
2. Hold and answer.
3. Swap the calls.
4. End one of them.

**Expected:**

- Both callers are named, with which one is on hold.
- Ending one leaves the other, and it can be taken off hold.
- Declining the second keeps the first going.

**Evidence:** State of both calls in the logs.

### CALL-008 — Calls can be merged and split

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** Merge must show only when the network allows it.

**Preconditions:** Two calls are active.

**Steps:**

1. Merge them.
2. End one person's line.
3. Repeat with a SIM that has no conference calls.

**Expected:**

- The conference shows everyone in it.
- Without support there is no Merge button, or it says why.

**Evidence:** What the call says it can do, next to the buttons on the screen.

### CALL-009 — A private or unknown number doesn't break anything

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** All

**Requirement:** A call without a number must be handled everywhere a number is used.

**Preconditions:** The caller hides their number.

**Steps:**

1. Receive a call with no number.
2. Open the history, the after-call screen and the block action for it.

**Expected:**

- It shows Private or Unknown in the app's language, never null or an empty line.
- Actions that need a number are not offered.

**Evidence:** No crash in the logs. A unit test with a missing and an empty number.

### CALL-010 — The call state arrives twice, or without a number

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Caller ID, recorder, after-call

**Requirement:** One call must be handled once, whatever the system sends.

**Preconditions:** Phone state is allowed. Test with and without the call log permission.

**Steps:**

1. Receive a call and log each phone state broadcast.
2. Refuse the call log permission and repeat.

**Expected:**

- Two broadcasts for one state give one screen, one event and one record.
- Without the permission the number is missing: the app says so and doesn't crash.

**Evidence:** Broadcast logs next to the app's own events. A unit test sends the state twice.

### CALL-011 — One number in many formats is one person

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** All

**Requirement:** Matching must ignore the country code, a leading zero, spaces and dashes.

**Preconditions:** A contact is saved as a local number.

**Steps:**

1. Receive a call from it with the country code.
2. Block it in one format and call in the other.

**Expected:**

- The contact's name shows.
- The block works in both formats.
- Two different numbers with the same last digits are not mixed up.

**Evidence:** A unit test with each format, and two numbers that must not match.

### CALL-012 — Two SIMs

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Dialer, after-call

**Requirement:** The user must know and choose which SIM a call uses.

**Preconditions:** A phone with two SIMs.

**Steps:**

1. Call with no default SIM set.
2. Save a SIM for a contact, then take that SIM out and call them again.
3. Receive a call on each SIM.

**Expected:**

- The app asks which SIM, and once only when the user says remember.
- A SIM that is gone is not used: it asks again.
- The incoming screen and the history say which SIM.

**Evidence:** The phone account of each call in the logs.

### CALL-013 — A call with no SIM, no signal or airplane mode

**Priority:** P1 | **Type:** Runtime | **Session:** 3 | **For:** Any app with a call button

**Requirement:** A call that can't be placed must say why.

**Preconditions:** Airplane mode is on, or there is no SIM.

**Steps:**

1. Place a call.

**Expected:**

- A clear message says what to do.
- No call screen stays open for a call that never started.

**Evidence:** Disconnect reason in the logs.

### CALL-014 — The sound goes where the user chose

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** Earpiece, speaker, wired and Bluetooth must match the button that is lit.

**Preconditions:** A Bluetooth headset is paired.

**Steps:**

1. Switch between each output during a call.
2. Turn the headset off during the call.
3. Refuse the nearby devices permission and open the output list.

**Expected:**

- The lit button is always the real output.
- When the headset goes, the call goes on in the earpiece and not on the speaker.
- No crash without the permission.

**Evidence:** The system's audio route next to the lit button.

### CALL-015 — The screen turns off at the ear

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** The screen must turn off at the ear, and only then.

**Preconditions:** A call is active on the earpiece.

**Steps:**

1. Cover the sensor.
2. Turn the speaker on and cover it again.
3. End the call while it is covered.

**Expected:**

- Earpiece: the screen goes off, and no button is pressed by the cheek.
- Speaker: it stays on.
- After the call the screen works as usual.

**Evidence:** Wake lock state in the power dump.

### CALL-016 — Mute and Hold show what is true

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** The buttons must follow the system's state, not the last tap.

**Preconditions:** A call is active.

**Steps:**

1. Mute from a headset or the notification.
2. Turn the phone and come back to the call screen.

**Expected:**

- The button changes with the real state.
- Mute is off again for the next call.

**Evidence:** Audio state in the logs next to the button.

### CALL-017 — The call timer is right

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** The time must count from when the call was answered.

**Preconditions:** None specified.

**Steps:**

1. Let it ring for ten seconds, then answer.
2. Turn the phone, leave the screen for a minute and come back.

**Expected:**

- It starts at 00:00 when answered.
- It never starts again or jumps, and it goes past one hour.

**Evidence:** The connect time of the call next to the screen. A unit test for the hour.

### CALL-018 — The keypad sends tones during a call

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** Digits typed in a call must reach the other side.

**Preconditions:** A call to a menu that asks for digits.

**Steps:**

1. Open the keypad and type digits, * and #.
2. Hold one key, then close the keypad while it is held.

**Expected:**

- The menu reacts to each digit.
- No tone goes on after the key or the keypad is let go.

**Evidence:** Tone start and stop pairs in the logs.

### CALL-019 — Leaving the call screen doesn't lose the call

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** An active call must always be one tap away.

**Preconditions:** A call is active.

**Steps:**

1. Press Back, then Home.
2. Open the app from its icon.
3. End the call from the notification.

**Expected:**

- Back and Home never end the call.
- The notification stays, with the time and End.
- The icon goes to the call or shows a bar to return to it.
- End from the notification closes the call screen too.

**Evidence:** Task and notification dumps.

### CALL-020 — The app is killed during a call

**Priority:** P0 | **Type:** Runtime | **Session:** 2 | **For:** Dialer

**Requirement:** After a restart the app must show the calls that exist.

**Preconditions:** A call is active, on a debug build.

**Steps:**

1. End the app's process from the computer.
2. Open the app.

**Expected:**

- The call screen comes back with the right person and time.
- No ringing or call screen stays for a call that ended meanwhile.

**Evidence:** Process id before and after, and the call list.

### CALL-021 — The after-call screen opens once, for the right call

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** After-call, caller ID

**Requirement:** It must show once per call, and never in the way of the next one.

**Preconditions:** The after-call screen is on.

**Steps:**

1. End a call, a missed call and a declined call.
2. Receive a second call right after the first ends.
3. Turn the screen off in the settings, and repeat without the overlay permission.

**Expected:**

- One screen per call, with its number, time and length.
- A new call closes it.
- Off means off. Without the permission it is a notification or nothing, never a crash.

**Evidence:** Activity starts in the logs, one for each call.

### CALL-022 — No ad during a call

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** All

**Requirement:** No full-screen or app-open ad may show while a call rings or is active.

**Preconditions:** Ads are on and loaded.

**Steps:**

1. Receive a call while an ad is about to show.
2. Return to the app during a call.
3. Receive a call while an interstitial is open.

**Expected:**

- No ad covers Answer, Decline or End.
- No ad sound during a call.
- Ads start again only after the call ends.

**Evidence:** Ad events next to the call state in the logs.

### CALL-023 — The call history is current

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** Dialer, caller ID

**Requirement:** The list must change after each call and when the history changes elsewhere.

**Preconditions:** The call log is allowed, with a history of 5,000 calls or more.

**Steps:**

1. Make, miss and decline a call.
2. Delete an entry in another app.
3. Take the permission away in the settings and come back.

**Expected:**

- New calls show by themselves, and the place in the list is kept.
- The list scrolls without stops and loads off the main thread.
- Without the permission it says why it is empty.

**Evidence:** Query thread and count in the logs.

### CALL-024 — A missed call is told once

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** Dialer

**Requirement:** Missed calls must be counted, and cleared when seen.

**Preconditions:** The app is the default dialer.

**Steps:**

1. Miss two calls from one person and one from another.
2. Open the history.

**Expected:**

- The notification has the right count and names, and calls back the right person.
- Opening the history clears it, also after a restart.

**Evidence:** Notification dump before and after.

### CALL-025 — A blocked number never rings

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Blocker, dialer

**Requirement:** A blocked call must be stopped before the phone rings, and only that call.

**Preconditions:** One number is blocked.

**Steps:**

1. Call from it with the app closed.
2. Restart the phone and call again.
3. Unblock it and call.
4. Call from a saved contact.

**Expected:**

- No sound, and the blocked call is in the app's list.
- It still works after a restart.
- A contact or an unknown number is not blocked unless the user asked for that.

**Evidence:** Screening response in the logs.

### CALL-026 — A slow lookup never delays the call

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Caller ID, blocker

**Requirement:** The call must ring in time when the name or spam lookup is slow or fails.

**Preconditions:** The lookup server is slow, or there is no internet.

**Steps:**

1. Receive a call with a lookup that takes ten seconds.
2. Receive one with no internet.

**Expected:**

- The answer to the system comes well inside its five seconds: allow the call when the lookup isn't back.
- A late name fills in if it is still the same call, never on the next one.

**Evidence:** Time from the screening request to the response. A unit test with a slow fake.

### CALL-027 — A call from another app comes in

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** Dialer, recorder

**Requirement:** An internet call from another app must not confuse this one.

**Preconditions:** An app with internet calls is installed.

**Steps:**

1. Receive an internet call during a phone call, then the other way round.

**Expected:**

- The active call is held or goes on, and is never dropped without a tap.
- Sound comes back when the other call ends.

**Evidence:** Audio focus and call states in the logs.

### CALL-028 — Contacts refused, edited or deleted

**Priority:** P1 | **Type:** Runtime | **Session:** 1 | **For:** All

**Requirement:** A missing contact must fall back to the number.

**Preconditions:** None specified.

**Steps:**

1. Refuse contacts and receive a call.
2. Rename and delete a contact while the history is open.

**Expected:**

- The number shows in place of the name.
- The new name shows without a restart, and a deleted contact doesn't crash an open screen.

**Evidence:** No crash in the logs, and the text on the screen.

### CALL-029 — Only the call permissions the store allows

**Priority:** P0 | **Type:** Static | **Session:** 0 | **For:** All

**Requirement:** Call log and SMS permissions must match what the app is on Google Play.

**Preconditions:** None specified.

**Steps:**

1. Read the merged manifest for call log, SMS, overlay and accessibility use.
2. Compare each one with a feature the user can see.

**Expected:**

- Call log is there only for a default phone app or a use Google Play has approved.
- A permission nothing uses is taken out, also one a library brought.

**Evidence:** Merged manifest lines.

### CALL-030 — Recording is honest

**Priority:** P0 | **Type:** Runtime | **Session:** 1 | **For:** Recorder

**Requirement:** The app must not promise what Android doesn't give a normal app.

**Preconditions:** The recorder is on, Android 10 or higher.

**Steps:**

1. Record a call and play it.
2. Record with Bluetooth, and end the call while it saves.

**Expected:**

- The app says when only the user's own side can be heard.
- No accessibility trick to get the other side: Google Play doesn't allow it.
- The user is told that both sides may have to agree, and starts the recording.
- A stopped recording is a file that plays, never a broken one.

**Evidence:** The audio file, and the source of the recording.

### CALL-031 — It still works after a restart and a day unused

**Priority:** P1 | **Type:** Runtime | **Session:** 2 | **For:** Caller ID, blocker, after-call

**Requirement:** Features that wait for a call must survive a restart and battery saving.

**Preconditions:** The feature is on.

**Steps:**

1. Restart the phone and receive a call without opening the app.
2. Put the app in the restricted battery mode and receive a call.

**Expected:**

- The first call after the restart is handled.
- Restricted: it works, or the app says what to change.

**Evidence:** Logs of the first call after the restart.
