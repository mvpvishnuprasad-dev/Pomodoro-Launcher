# Pomodoro Launcher

A productivity-focused Android launcher that uses the Pomodoro Technique to help users build better time management habits. It features a "Time Vault" system that rewards focus with "Banked Time" which can be used to unlock apps during sleep hours.

## Features

- **Pomodoro Timer**: Customizable focus and break intervals.
- **Time Vault**: Earn "Banked Time" by completing focus sessions.
- **App Access Control**: Lock apps during focus hours and unlock them using banked time during break hours.
- **Smart Scheduling**: Automatically enters "Sleep Mode" at the user's bedtime.
- **Onboarding**: Guided setup for new users.

## Getting Started

### Prerequisites

- Android Studio
- Android SDK 24+

### Installation

1. Clone the repository:
   ```bash
   git clone <repository-url>
   ```
2. Open the project in Android Studio.
3. Build and run the application on an emulator or physical device.

## Usage

### Onboarding

Upon first launch, the app will guide you through the setup process:

1. **Set Wake & Sleep Times**: Define your daily schedule.
2. **Grant Permissions**: Allow Notification Policy Access and Usage Access for Do Not Disturb controls.
3. **Configure Apps**: Select which apps to lock during focus sessions. (Coming soon)

### Daily Workflow

1. **Focus Mode**: Start a focus session. The launcher will show only essential apps.
2. **Break Mode**: Take a short break when the timer ends. You can use your "Banked Time" to use apps for extended period.
3. **Sleep Mode**: When it's your bedtime, the launcher enters Sleep Mode.

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
