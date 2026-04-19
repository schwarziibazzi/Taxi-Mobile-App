# DWU Taxi Service Android App

A comprehensive taxi service application with Firebase authentication supporting three user types: Passengers, Drivers, and Administrators.

## Features

### 🔐 Authentication System
- Firebase Authentication integration
- User type selection (Passenger/Driver/Admin)
- Secure login and registration
- User type verification

### 👥 User Types

#### Passenger Dashboard
- Book a ride
- View ride history
- Profile management
- Logout functionality

#### Driver Dashboard
- Toggle availability status
- View ride requests
- Monitor earnings
- Profile management
- Logout functionality

#### Admin Dashboard
- Manage drivers
- Monitor all rides
- View analytics and reports
- System settings
- Logout functionality

## Setup Instructions

### 1. Firebase Configuration

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Create a new project named "DWU Taxi Service"
3. Enable Authentication with Email/Password
4. Enable Firestore Database
5. Download the `google-services.json` file
6. Replace the template file `app/google-services.json.template` with your actual `google-services.json`

### 2. Firestore Database Structure

The app uses the following Firestore collection structure:

```
users/
  {userId}/
    userType: "user" | "driver" | "admin"
    email: "user@example.com"
    createdAt: timestamp
```

### 3. Build and Run

1. Open the project in Android Studio
2. Sync the project with Gradle files
3. Build and run the application

## Project Structure

```
app/
├── src/main/java/com/example/flyingfoxtaxirideapp/
│   ├── LoginActivity.kt              # Main login screen
│   ├── UserDashboardActivity.kt       # Passenger dashboard
│   ├── DriverDashboardActivity.kt      # Driver dashboard
│   ├── AdminDashboardActivity.kt      # Admin dashboard
│   └── MainActivity.kt                # Original main activity
├── src/main/res/
│   ├── layout/                        # UI layouts
│   ├── drawable/                      # Icons and graphics
│   └── values/                        # Colors, strings, themes
└── google-services.json              # Firebase configuration
```

## Dependencies

- Firebase Authentication
- Firebase Firestore
- Firebase Analytics
- Material Design Components
- AndroidX libraries

## User Flow

1. **Login Screen**: Users select their type (Passenger/Driver/Admin) and enter credentials
2. **Registration**: New users can register with email/password and user type
3. **Dashboard Navigation**: After successful authentication, users are directed to their respective dashboards
4. **Logout**: Users can logout and return to the login screen

## Security Features

- User type verification in Firestore
- Secure authentication with Firebase
- Input validation for all forms
- Proper session management

## Future Enhancements

- Real-time ride tracking
- Push notifications
- Payment integration
- Advanced analytics
- Driver location services
- Ride rating system

## Support

For technical support or questions, please contact the development team.

---

**Note**: This is a template application. Make sure to configure Firebase properly and test all authentication flows before deployment.
