# Pomodoro Launcher - Requirements Document

## 1. Core Concept
An Android Launcher application designed to improve productivity by enforcing a strict Pomodoro timer logic (25 minutes focus, 5 minutes break). It restricts access to the phone during focus periods and allows banking unused break time.

## 2. Permissions and System Integration
- **Default Launcher**: The app will act as the default Android home screen to control access to other apps.
- **Notification Policy Access (Do Not Disturb)**: Instead of a custom lock screen (which is restricted on newer Android versions), the app will use "Do Not Disturb" (DND) to aggressively suppress notifications during focus periods, ensuring uninterrupted work.
- **Display Over Other Apps**: Used to show custom warning dialogs/overlays during transitions (e.g., the 30-second warning before a break).

## 3. Initial Setup
- Start-up screen requesting **Wake Time** and **Sleep Time** (mandatory inputs, default 6 AM and 10 PM).
- Optional alarm setting for the wake time.

## 4. Operational Modes
There are two primary modes managed automatically by the launcher between Wake Time and Sleep Time:

### Focus Mode (25 Minutes)
- **Active Triggers**: Immediately after app setup, after wake-up time, and by default from sleep time to wake time.
- **Appearance**: Minimalist design with a centrally placed clock (digital or analog) against a matte black background.
- **App Access**: The homescreen will be plain black displaying only a digital or analog clock in the center, a pomodoro counter in the top-left, a panel of essential apps like Phone, Messaging/Messenger, Browser, and UPI at the bottom, and a settings button at the top-right.
- **Settings Access**: A settings button (top-right) allows editing wake/sleep times, clock type, and background color. This button is only visible *after 24 hours of installation*.

### Break Mode (5 Minutes)
- **Appearance**: Normal launcher appearance with an app drawer.
- **App Access**: Full, unrestricted access to all installed applications.

## 5. Transitions
### Focus to Break
- **30 Seconds Remaining**: A prompt appears asking if the user wants to use the phone or take a complete (offline) break.
- **User Actions**:
  1. *Choose not to use the phone/Close prompt*: Response is noted and the immediate Break time is "banked" into the case, and the next 25-minute focus session starts after the end of the current focus session.
  2. *Ignore prompt*: The prompt fades away after 20 seconds. Break time is "banked", and the next focus session starts.
  3. *Choose to use phone*: The app switches to Break Mode (normal launcher view) after the current focus session.

### Break to Focus
- **30 Seconds Remaining**: The screen edges glow **Yellow** to indicate time is almost up.
- **20 to 10 Seconds Remaining**: The glow transitions smoothly to **Orange**.
- **10 Seconds Remaining**: The glow turns **Red**, accompanied by a subtle "heartbeat" beep for each remaining second.

## 6. Time Banking System ("Case" and "Vault")
Time unused during breaks can be banked for later.

### The Case (Short-Term Storage)
- **Capacity**: Maximum of 25 minutes (equivalent to 5 skipped breaks).
- **Banking**: Time is added in chunks of 5 minutes when a break is not used.
- **Retrieval**:
  - Time can only be retrieved at the end of a Focus session (when prompted).
  - When the user chooses to use break mode and if there is stored time in the case, a second prompt appears asking if the user would like to use any number of chunks from the case starting from 0 to all 5 chunks (each chunk of 5 minutes). User selects a number and presses use, extending break time up to maximum allowed limit of screen time.
  - Maximum allowable consecutive screen time is **20 minutes**.
  - *Example*: If the Case has 10 minutes, the user gets 15 total (10 from Case + 5 current break).
  - If the case has full 25 minutes, consuming all 5 chunks would push the next break time to 30 minutes, which is above the allowed limit of consecutive screen time.
  - If excess time would push consecutive usage past 20 minutes, the remaining time (e.g., the last 5/10 minutes) is reserved for an "offline break" (e.g., walking) or must be reclaimed by watching an ad.

### The Vault (Long-Term Storage)
- **Capacity**: Unlimited, but managed in 25-minute chunks.
- **Banking**: Whenever the "Case" is full (25 minutes) and the user skips another break, the entire 25-minute chunk from the Case is deposited into the Vault.
- **Rewards**: Depositing to the Vault earns the user a "Resilience Star" and Experience Points (XP).
- **Retrieval**: Time from the Vault can be retrieved (in 25-minute chunks) during break time by watching an ad. The 20-minute maximum consecutive screen time rule still applies.

## 7. 100-Minute Cycle Check
- Serving four consecutive Focus sessions (100 minutes total) without using the phone triggers a special prompt. 
- The user is encouraged to either use time stored in the Case (up to 20 mins screen time + 5 mins offline break) or take a longer physical walk before the next session begins.

## 8. Sleep Time Behavior
- From sleep time until wake time, the app enters a permanent Focus Mode, restricting all access except the dialer, to promote healthy sleep habits.
