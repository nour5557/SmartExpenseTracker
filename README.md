# Smart Expense Tracker

An Android app (Java) for managing personal finances: record incomes and expenses by category, set a monthly budget, get alerts when you get close to it, and see statistics. An administrator manages the user accounts and the categories.

## Features

**User**
- Register and log in (salted SHA-256 passwords)
- Add, edit and delete incomes and expenses
- History with live search and filters (type, category, date range)
- Monthly budget with a notification at 80% and at 100%
- Statistics: totals, spending by category, last 6 months, comparison with last month
- Profile: change name or password, call or text support, built-in PDF user guide

**Administrator**
- Global statistics and most used categories
- Manage users (add, edit, activate / deactivate)
- Manage categories (add, rename, delete when unused)
- Read-only view of all transactions

## Architecture

MVC + DAO, one package per layer:

| Package | Role |
|---|---|
| `model/` | Data classes: `User`, `Transaction`, `Category`, `Budget`, `CategoryTotal` |
| `res/layout/` | The screens (XML) |
| `controller/` | The Activities, one per screen, all extending `BaseActivity` |
| `adapter/` | List rows: `TransactionAdapter`, `UserAdapter` |
| `dao/` | `DatabaseHelper` (SQLite tables) and one DAO per table, with the access checks |
| `util/` | `SessionManager`, `PasswordUtils`, `NotificationHelper`, `ChartHelper`, ... |

Data is stored locally in SQLite. The session (user id, name, role) is kept in SharedPreferences.

## Run it

1. Open the project in Android Studio.
2. Let Gradle sync, then run the `app` configuration on an emulator or a phone (Android 7.0 / API 24 or newer).

A demo administrator account is created the first time the app starts:

- Email: `admin@tracker.com`
- Password: `Admin@123`
