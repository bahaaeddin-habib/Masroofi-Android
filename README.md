# Masroofy - Personal Finance Manager Application
## Download / تحميل التطبيق

[⬇️ Download Masroofi APK (Android)](https://github.com/bahaaeddin-habib/Masroofi-Android/releases/latest/download/Masroofi.apk)

## Overview

Masroofy (مصروفي) is a premium personal finance management Android application designed for Palestinian users. It provides a comprehensive solution for tracking expenses, income, budgets, and savings with a focus on user experience and local financial needs.

## Project Structure

```
Masroofy/
├── android/
│   ├── app/
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   ├── java/com/masroofy/
│   │   │   │   ├── kotlin/com/masroofy/
│   │   │   │   ├── res/
│   │   │   │   ├── androidManifest.xml
│   │   │   │   └── flavors/
│   │   │   └── debug/
│   │   │       └── src/
│   │   └── buildTypes/
│   ├── build.gradle
│   └── gradle.properties
├── data/
│   └── schema.sql
├── docs/
├── screenshots/
└── app-debug.apk
└── app-release.apk
```

## Technology Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose
- **Architecture**: MVVM with Hilt DI
- **Database**: Room Persistence Library
- **Charts**: MPAndroidChart
- **Security**: Android Keystore, Biometric Authentication
- **Material Design**: Material Design 3

## Core Features

### 1. Dashboard & Analytics
- Real-time financial overview
- Expense vs Income charts
- Budget tracking and alerts
- Custom date range filtering

### 2. Transaction Management
- Expense tracking with categorization
- Income management
- Account transfers
- Receipt attachment

### 3. Financial Accounts
- Multiple payment methods (Jawwal, Bank Cards, etc.)
- Multi-currency support (ILS, USD, JOD)
- Balance tracking and updates

### 4. Categories & Budgets
- Predefined expense categories
- Custom categories
- Monthly and category-based budgets
- Budget alerts and notifications

### 5. Savings Goals
- Goal setting and tracking
- Progress visualization
- Contribution management

### 6. Recurring Payments
- Bill and subscription tracking
- Payment reminders
- Scheduled payment management

### 7. Reports & Insights
- Expense analytics
- Spending patterns
- Monthly comparisons
- Smart financial insights

### 8. Security & Privacy
- Local data storage
- Biometric authentication
- Privacy modes
- Secure backups

## Key Tables Schema

### UserProfile
```sql
CREATE TABLE user_profile (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL,
    currency_preference TEXT NOT NULL DEFAULT 'ILS',
    theme TEXT NOT NULL DEFAULT 'light',
    biometric_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

### Accounts
```sql
CREATE TABLE accounts (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    type TEXT NOT NULL,
    balance REAL NOT NULL DEFAULT 0,
    initial_balance REAL NOT NULL DEFAULT 0,
    currency TEXT NOT NULL DEFAULT 'ILS',
    color TEXT NOT NULL,
    icon TEXT NOT NULL,
    is_hidden BOOLEAN NOT NULL DEFAULT FALSE,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user_profile(id)
);
```

### Transactions
```sql
CREATE TABLE transactions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    account_id INTEGER NOT NULL,
    category_id INTEGER NOT NULL,
    type TEXT NOT NULL,
    amount REAL NOT NULL,
    description TEXT,
    notes TEXT,
    date TIMESTAMP NOT NULL,
    receipt_path TEXT,
    is_recurring BOOLEAN NOT NULL DEFAULT FALSE,
    recurring_id INTEGER,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user_profile(id),
    FOREIGN KEY (account_id) REFERENCES accounts(id),
    FOREIGN KEY (category_id) REFERENCES categories(id),
    FOREIGN KEY (recurring_id) REFERENCES recurring_payments(id)
);
```

### Categories
```sql
CREATE TABLE categories (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    type TEXT NOT NULL,
    color TEXT NOT NULL,
    icon TEXT NOT NULL,
    is_custom BOOLEAN NOT NULL DEFAULT FALSE,
    parent_id INTEGER,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user_profile(id),
    FOREIGN KEY (parent_id) REFERENCES categories(id)
);
```

## Project Phases

### Phase 1: Project Setup & Architecture
- Create Android project structure
- Set up Gradle dependencies
- Configure Material Design 3
- Implement MVVM architecture
- Set up Hilt dependency injection

### Phase 2: Database & Data Layer
- Implement Room database
- Create data access objects (DAOs)
- Implement repositories
- Add database migration support

### Phase 3: Core Features Implementation
- Dashboard and analytics
- Transaction management
- Account management
- Category management

### Phase 4: Advanced Features
- Budget management
- Savings goals
- Recurring payments
- Multi-currency support

### Phase 5: UI/UX & Design
- Implement Jetpack Compose UI
- Add animations and transitions
- Support RTL for Arabic
- Implement dark/light themes

### Phase 6: Security & Privacy
- Implement biometric authentication
- Add privacy modes
- Secure backup functionality

### Phase 7: Testing & Optimization
- Unit tests for business logic
- UI tests for key flows
- Performance optimization
- Battery and memory optimization

### Phase 8: Release & Distribution
- Create debug and release APKs
- Add application signing
- Create app store listing materials

## Building Instructions

### Prerequisites
- Android Studio Chipmunk or later
- JDK 11 or higher
- Android SDK

### Build APK
```bash
cd android/app
./gradlew assembleDebug
./gradlew assembleRelease
```

### Testing
```bash
./gradlew test
./gradlew connectedCheck
```

## Configuration

### Local Database
All data is stored locally on the device. No internet connection required for core functionality.

### Security
- Uses Android Keystore for credential storage
- Biometric authentication for app access
- Data encryption for sensitive information

### Localization
- Arabic (RTL) support
- English (LTR) support
- Automatic theme switching

## Future Enhancements

- Cloud sync capabilities
- Advanced AI-powered insights
- Integration with Palestinian banking APIs
- Multi-device synchronization
- Financial goal automation

## Screenshots

See the `screenshots/` directory for application UI designs and mockups.

## Credits

Special thanks to the Palestinian developer community for their contributions and feedback.
