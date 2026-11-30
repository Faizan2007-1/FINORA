# FINORA – Smart Monthly Income & Expense Management System

<p align="center">
  <strong>A Smart Personal Finance Management Android Application</strong>
</p>

<p align="center">
  Track income, manage expenses, monitor budgets, plan savings, and understand your financial habits.
</p>

---

## About the Project

FINORA is an Android-based personal finance management application developed to help students and individuals organize and monitor their monthly finances.

The application provides a centralized platform for recording income and expenses, managing budgets, tracking savings goals, viewing financial reports, and exploring intelligent financial insights.

FINORA focuses on making everyday financial tracking simple, accessible, and efficient, particularly for users managing their finances in Pakistani Rupees (PKR).

## Problem Statement

Many students and individuals find it difficult to maintain organized records of their income and expenses. Manual tracking can make it challenging to understand spending patterns, manage monthly budgets, and plan savings.

FINORA addresses this problem by providing a digital platform for financial record management, analysis, and improved financial awareness.

## Key Features

The application includes the following features, subject to the implemented functionality:

- **User Authentication:** Account registration and login.
- **Dashboard:** Overview of important monthly financial information.
- **Income Management:** Record and monitor income.
- **Expense Management:** Record and organize daily expenses.
- **Transaction History:** View and manage financial transactions.
- **Budget Management:** Create and monitor monthly budgets.
- **Savings Goals:** Set and track savings targets.
- **Financial Analytics:** Understand income and expense patterns.
- **Reports:** View summarized financial information.
- **Smart Insights:** Explore insights based on financial activity.
- **Expense Prediction and Budget Recommendations:** Intelligent financial assistance based on the application's implemented logic.
- **Unusual Spending Insights:** Identify potentially unusual spending patterns where supported by the implementation.
- **Financial Assistant and What-If Simulation:** Additional financial guidance and scenario exploration where implemented.
- **Profile and Security Center:** Manage account-related information and view security-related information.

## Technology Stack

| Technology | Purpose |
|---|---|
| Android Studio | Development environment |
| Kotlin | Application programming language |
| XML | User interface layouts |
| Firebase Authentication | User authentication |
| Cloud Firestore | Cloud database |
| MVVM | Application architecture |
| Repository Pattern | Data access organization |
| ViewBinding | Accessing XML views |
| Coroutines and Flow/LiveData | Asynchronous and observable data handling |
| Navigation Component | Screen navigation |
| Material Components | User interface components |
| Git and GitHub | Version control and source code hosting |

## Application Architecture

FINORA follows an MVVM-based application structure with a Repository layer.

```text
User Interface
     |
     v
ViewModel
     |
     v
Repository
     |
     v
Firebase Authentication / Cloud Firestore
     |
     v
Application Data
```

This separation helps organize the application into presentation, business logic, and data access responsibilities.

## Database and Security

FINORA uses Cloud Firestore to store application data.

User-specific information is organized under individual user document paths.

The Firestore Security Rules restrict access to authenticated users and check whether the authenticated user's UID matches the relevant user ID.

This helps prevent one user from accessing another user's protected data through the configured Firestore rules.

## Currency

The application is designed for financial tracking in Pakistani Rupees (PKR).

Example: `Rs. 48,500`

## Project Structure

The Android project is organized into application source code, resources, and configuration files.

- `app/src/main/java/` – Kotlin application source code.
- `app/src/main/res/` – XML layouts, drawables, colors, and other resources.
- `app/src/main/AndroidManifest.xml` – Android application configuration.
- `gradle/` – Gradle wrapper files.
- `build.gradle.kts` – Gradle build configuration.

## Getting Started

### Prerequisites

- Android Studio
- Android SDK
- JDK compatible with the project's Gradle configuration
- A Firebase project configured for the Android application

### Setup Instructions

1. Clone this repository:

   ```bash
   git clone https://github.com/Faizan2007-1/FINORA.git
   ```

2. Open the project in Android Studio.

3. Configure your own Firebase Android application using the project's application ID.

4. Add your Firebase configuration file:

   ```text
   app/google-services.json
   ```

5. Sync the Gradle project.

6. Build and run the application on an Android device or emulator.

**Note:** Do not upload private credentials, service-account keys, signing keystores, or other secrets to a public repository. Use your own Firebase configuration when setting up the project.

## Project Objectives

- Simplify personal income and expense recording.
- Improve awareness of monthly spending habits.
- Help users organize financial transactions.
- Support monthly budget management.
- Encourage savings planning.
- Present financial information through reports and analytics.
- Provide useful financial insights based on available transaction data.

## Future Enhancements

Potential future improvements include:

- More advanced machine-learning-based financial forecasting.
- Enhanced spending anomaly detection.
- Exportable financial reports.
- More advanced personalized financial recommendations.
- Additional financial security monitoring.
- Expanded financial analytics.



## Repository

[FINORA – GitHub Repository](https://github.com/Faizan2007-1/FINORA)

---

<p align="center">
  <strong>FINORA – Make Every Rupee Count.</strong>
</p>