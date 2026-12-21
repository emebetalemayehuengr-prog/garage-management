# GarageMS — Android Garage Management System

Native Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **OkHttp**, and **Room**, engineered to stay in real-time sync with your **GarageMS Webapp** Express + PostgreSQL database.

## Shared Database & Webapp Sync

Both the **GarageMS Webapp** and this **Android APK** share the exact same backend database via the Express REST API:

1. Open the Android app and tap **Connect Webapp DB** on the Sign-In screen (or tap the **Cloud Sync** icon in the top bar after signing in).
2. Enter your deployed GarageMS webapp server URL (for example, `https://your-garagems-app.onrender.com` for cloud deployments, or `http://10.0.2.2:5000` / `http://<your-lan-ip>:5000` for local servers).
3. Tap **Test & Connect** and sign in with your existing webapp account.
4. All reads and writes (Customers, Vehicles, Mechanics, Job Cards, Spare Parts, Invoices, Payments, Appointments, Users, and Company Profile) sync bidirectionally with the shared database, with automatic refresh every 20 seconds and an offline mutation queue if mobile signal drops.

## Features

- **Real-Time Webapp Sync**: JWT Bearer authentication against `/api/auth/login`, immediate write-through sync on every action, 20-second periodic background refresh, manual **Sync Now**, and offline queue replay.
- **Role-Based Access Control**: Scoped dashboards and navigation for `Owner`, `Admin`, `Mechanic`, `Finance`, and `Inventory Manager`.
- **Dashboard & KPIs**: Live counts for customers, vehicles, active job cards, low-stock alerts, collected revenue (`ETB`), and quick actions.
- **Customers, Vehicles & Appointments**: Full CRUD management with customer-vehicle linking and appointment booking.
- **Job Cards & Mechanics**: Complete repair workflow (`Created → Inspected → Assigned → Diagnosed → Repairing → Quality Check → Ready for Invoicing → Invoiced → Paid → Delivered`), mechanic availability tracking, and Android Photo Picker avatars.
- **Inventory & Billing**: Categorized spare parts with stock deduction on invoicing, itemized services/parts invoices with labor, discount, and VAT (15%), payment receipts (`RCP-...`), and native Android Print / PDF export.

## Local Demo Credentials (Offline Mode)

When no webapp URL is connected, the app runs in local offline mode with pre-seeded demo accounts:

| Role | Username | Password |
| :--- | :--- | :--- |
| Owner | `owner` | `owner123` |
| Admin | `admin` | `admin123` |
| Mechanic | `mechanic` | `mech123` |
| Finance | `finance` | `fin123` |
| Inventory Manager | `inventory` | `inv123` |

## Building the APK

```bash
gradle :app:assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`
