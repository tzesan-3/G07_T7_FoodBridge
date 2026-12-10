# 🍞 G07_T7_FoodBridge — Food Donation & Redistribution System

**Fundamentals of Programming (FOP) Project — Group 07, Track 7: Community & Social Impact**
*Team "No Bugs Attached" — Universiti Malaya*

FoodBridge connects food donors (bakeries, restaurants, individuals) with recipients (charities, food banks, families) to reduce food waste. Donors post surplus food, recipients request and reserve it, schedule collections — and an admin oversees the whole platform with statistics and reports.

## ✨ Features

| Role | What they can do |
|---|---|
| **Donor** | Add food donations (with photos), manage listings, browse community requests and donate, view donation statistics |
| **Recipient** | Browse/search available food, request & reserve quantities, schedule collections, confirm receipt, post community food needs, leave feedback |
| **Admin** | Monitor donations & requests, manage users, view statistics dashboard, generate reports, review feedback, post announcements |

- 🤖 **AI Feature** — rule-based matcher that scores donations on a 100-point scale (category 30 + quantity 25 + location 20 + expiry urgency 25) with a human-readable explanation, plus an AI chatbot powered by the Google Gemini API (with offline fallback)
- ⏰ **Food safety** — expiry-date tracking, expired food can't be reserved, expiry reminders
- 🔔 **Notifications** — real-time alerts for requests, collections and cancellations
- 💾 **Persistence** — all data stored in plain text files (`data/*.txt`), reloaded automatically on restart
- 🌐 **Web GUI** — HTML/CSS/JavaScript frontend served by a **pure-Java** backend (plain arrays + counters, no Java Collections; inheritance & polymorphism; custom exceptions)

## 🚀 How to Run

### Requirements
- Java JDK 16 or newer (developed in NetBeans, but NetBeans is *not* required)

### Steps
1. **Clone or download** this repository.
2. **Run from the project root:**
   ```bash
   java -cp build/classes main.Main
   ```
   *(In NetBeans: open the project and press F6.)*
3. The server starts at **http://localhost:8080** and your browser should open automatically (otherwise open that URL manually).
4. Sample accounts (from `data/users.txt`):
   - Donor: `donor@foodbridge.test` / `demo123`
   - Recipient: `recipient@foodbridge.test` / `demo123` *(or register your own)*
   - Admin: `admin@foodbridge.com` / `admin123`

## 🤖 Enabling the AI Features (Optional — Your Own API Keys)

The **rule-based matcher and offline FAQ work with no setup at all** — every feature is usable without any API key. To also try the *generative AI* parts (AI chatbot, match explanations) and **automatic online food-image search**, add your own free keys:

### 1. Gemini key (AI chatbot & match explanations)
1. Get a free key at **https://aistudio.google.com/apikey** (Google account → *Get API key*).

### 2. SerpAPI key (online food-image search)
1. Get a free key at **https://serpapi.com/manage** (sign up → copy your API key; free plan includes 100 searches/month).

### 3. Put both keys in the config file
Copy `data/config-template.txt` and rename the copy to:
```
data/config.txt
```
Open it and replace the placeholders with your own keys:
```
GEMINI_API_KEY=AIza...your_key_here...
SERP_API_KEY=your_serpapi_key_here...
```

### 4. Restart the app
Done — the AI chatbot is now live, and donation photos are searched online automatically.

> 🔒 **Privacy note:** our own API keys are **not** included in this repository for security reasons — please use your own. Without keys, the system automatically falls back to the built-in rule-based matching, offline FAQ responses and bundled category images, so all features remain fully functional.

## 📂 Project Structure

```
├── src/
│   ├── main/        Main entry point
│   ├── model/       User (abstract) → Donor / Recipient / Admin, FoodDonation,
│   │                DonationRequest, CollectionBooking, Feedback, Notification, ...
│   ├── service/     Managers (plain arrays + counters), DonationMatcher (AI scoring),
│   │                GeminiService, stats managers, file I/O
│   ├── exception/   InvalidDonationException, InvalidRequestException (custom)
│   └── webserver/   Pure-Java HTTP server: WebServer, ApiHandler, StaticFiles, Json, Http
├── web/             Frontend — single-page GUI (HTML/CSS/JavaScript)
├── data/            Text-file storage: users.txt, donations.txt, requests.txt,
│                    bookings.txt, notifications.txt, feedback.txt, announcements.txt,
│                    admin_report.txt + config-template.txt
└── dist/            FoodBridge.jar (build output)
```

## 👥 Team — Group 07 "No Bugs Attached"

| Member | Module |
|---|---|
| Tze San (Leader) | Donation module & system integration |
| Angel | User module & data persistence |
| Xin Tong | Request module & frontend |
| Celeste | Admin module & AI features |

---

*Built for the Fundamentals of Programming (FOP) course, Faculty of Computer Science & Information Technology, Universiti Malaya.*
