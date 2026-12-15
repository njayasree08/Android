# Smart Expense Tracker

A simple, secure Android app for tracking income and expenses, setting monthly budgets, and understanding spending patterns. It replaces notebooks and spreadsheets with a reliable digital tracker.

## Problems it solves

1. Poor financial planning caused by manual tracking
2. Difficulty finding past transactions
3. No real-time budget monitoring or analysis

## Features

| Area | What you get |
|------|--------------|
| **Secure accounts** | Registration and login, email validation, strong password rules, salted PBKDF2-SHA256 password hashing, per-user data isolation |
| **Transaction recording** | Quick add of income or expense with amount, category, date picker and note; delete transactions |
| **Budgeting** | Monthly budget per category, progress bars (green, amber at 80%, red when exceeded), phone notifications at 80% and 100% |
| **Analysis and history** | Total balance, monthly income and spending, searchable history (note, category, date, amount) with All / Income / Expense filters, spending-by-category breakdown, 6-month income vs expense chart |

**Password rules:** at least 8 characters, with an uppercase letter, a lowercase letter, a digit and a special character.


## Project structure

```
SmartExpenseTracker/
├── build.gradle.kts            # root Gradle config
├── settings.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts        # dependencies
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/values/themes.xml
        └── java/com/smartexpense/tracker/
            ├── MainActivity.kt     # entry point
            ├── AuthScreen.kt       # login / register UI
            ├── HomeScreen.kt       # dashboard, history, budgets, analysis, dialogs
            ├── AppViewModel.kt     # app logic and state
            ├── Data.kt             # Room entities, DAOs, database
            └── Util.kt             # password security, date/money helpers, notifications
```

## Prerequisites

- **Android Studio** (Koala 2024.1 or newer): https://developer.android.com/studio
- **JDK 17** (bundled with Android Studio)
- An **Android phone** (Android 8.0 or higher) or an **emulator**
- Internet connection for the first build (downloads dependencies)

---

## Run in Android Studio (recommended)

### 1. Open the project
1. Launch Android Studio.
2. Click **Open** (or **File > Open**).
3. Select the `SmartExpenseTracker` folder (the one containing `settings.gradle.kts`) and click **OK**.
4. If asked, choose **Trust Project**.

### 2. Sync Gradle
- Wait for the **Gradle sync** to finish (progress bar at the bottom). The first sync takes a few minutes.
- If it asks to install a missing SDK platform or build tools, click **Install** or **Accept**.
- If sync fails, use **File > Sync Project with Gradle Files**.

### 3. Run on a real Android phone
1. On the phone, open **Settings > About phone** and tap **Build number** 7 times to enable Developer options.
2. Go to **Settings > Developer options** and turn on **USB debugging**.
3. Connect the phone to your PC with a USB cable.
4. On the phone, tap **Allow** on the "Allow USB debugging?" prompt.
5. In Android Studio, pick your phone in the device dropdown at the top toolbar.
6. Click the green **Run** button (or press `Shift + F10`).

The app installs and opens on your phone. Allow notifications when asked so budget alerts work.


---

## Run from the command line (Windows Command Prompt)

Open Command Prompt in the project folder and run these one at a time.

**1. Set up Java and adb for this window** (adjust paths if Android Studio is installed elsewhere):
```
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
set PATH=%JAVA_HOME%\bin;C:\Users\<your-user>\AppData\Local\Android\Sdk\platform-tools;%PATH%
```

**2. Check the phone is connected** (it must show `device`):
```
adb devices
```

**3. Point Gradle to the Android SDK:**
```
echo sdk.dir=C:\\Users\\<your-user>\\AppData\\Local\\Android\\Sdk> local.properties
```

**4. Create the Gradle wrapper (one time only):**
```
curl -L -o gradle.zip https://services.gradle.org/distributions/gradle-8.7-bin.zip
tar -xf gradle.zip
gradle-8.7\bin\gradle wrapper --gradle-version 8.7
```

**5. Build and install on the phone:**
```
gradlew installDebug
```

**6. Launch the app:**
```
adb shell am start -n com.smartexpense.tracker/.MainActivity
```

Next time you only need steps 1, 5 and 6.

## Run from the command line (macOS / Linux)

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"   # macOS
# export JAVA_HOME="$HOME/android-studio/jbr"                                      # Linux
export PATH="$JAVA_HOME/bin:$HOME/Library/Android/sdk/platform-tools:$PATH"        # macOS path; Linux: $HOME/Android/Sdk/platform-tools

echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties                        # Linux: $HOME/Android/Sdk

curl -L -o gradle.zip https://services.gradle.org/distributions/gradle-8.7-bin.zip
unzip gradle.zip
gradle-8.7/bin/gradle wrapper --gradle-version 8.7

adb devices
./gradlew installDebug
adb shell am start -n com.smartexpense.tracker/.MainActivity
```

