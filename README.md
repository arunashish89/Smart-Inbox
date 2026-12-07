# Smart Inbox

A clean, privacy-focused SMS organizer for Android — inspired by the need for better categorization of Indian bank, UPI and promotional messages.

## Features

- **Smart Categories**: Personal • Transactions • Promotions • OTP • Spam
- **Improved Indian classifier**: Expanded rules for major banks, UPI apps (PhonePe, GPay, Paytm…), wallets, OTPs and common spam patterns
- **Finance screen**: Summary of money in / money out + recent parsed transactions
- Fully on-device (no internet permission required for core features)
- Modern Material 3 UI with bottom navigation
- Support for becoming the default SMS app

## How to build (GitHub Actions – recommended for phone users)

1. Create a new repository on GitHub
2. Upload this project
3. The included workflow will automatically build a debug APK
4. Download the APK from the Actions tab

See detailed phone-friendly steps in the conversation.

## Project structure

```
app/src/main/java/com/smartinbox/app/
├── data/          # Room + models + repository
├── domain/        # MessageClassifier (the smart rules)
├── sms/           # Receivers for default SMS role
├── ui/
│   ├── screens/   # HomeScreen + FinanceScreen
│   ├── theme/
│   └── viewmodel/
└── MainActivity.kt
```

## License
Original educational project. Free to use and modify.
