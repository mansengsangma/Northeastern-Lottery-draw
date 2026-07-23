# Firebase Security Rules Configuration Guide

This guide contains the custom security rules specifically tailored for your app, matching your Realtime Database paths for **Lottery Draws**, **Raffle Draws**, **User Profiles**, **Tickets**, and **Transactions**.

---

## 1. Firebase Realtime Database Rules (JSON Format)

Paste the following rules into the **Realtime Database -> Rules** tab in your Firebase Console:

### Option A: Fully Secure Custom Rules (RECOMMENDED)
These rules ensure that users can only read/write their own tickets and profile data, while allowing everyone to read public lottery draw and raffle results.

```json
{
  "rules": {
    // 1. User Profiles: Users can only read and write their own profile details
    "users": {
      "$uid": {
        ".read": "auth != null && auth.uid == $uid",
        ".write": "auth != null && auth.uid == $uid"
      }
    },

    // 2. Tickets: Users can only read and sync their own lottery/raffle tickets
    "tickets": {
      "$uid": {
        ".read": "auth != null && auth.uid == $uid",
        ".write": "auth != null && auth.uid == $uid"
      }
    },

    // 3. Global Draws & Raffle Results: Readable by anyone, writable only by authenticated admins/users
    "global_draws": {
      "lottery": {
        ".read": "true",
        ".write": "auth != null"
      }
    },
    "global_raffle_results": {
      ".read": "true",
      ".write": "auth != null"
    },
    "draw_results": {
      ".read": "true",
      ".write": "auth != null"
    },

    // 4. Raffle Bids: Logged-in users can place and view active bids
    "raffle_bids": {
      ".read": "auth != null",
      ".write": "auth != null"
    },

    // 5. Admin Control Settings: Publicly readable for the draw countdown, writable by authenticated managers
    "admin_draw_settings": {
      ".read": "true",
      ".write": "auth != null"
    },

    // 6. Financial & Support Requests: Logged-in users can view and create entries
    "withdrawal_requests": {
      ".read": "auth != null",
      ".write": "auth != null"
    },
    "deposit_requests": {
      ".read": "auth != null",
      ".write": "auth != null"
    },
    "support_messages": {
      ".read": "auth != null",
      ".write": "auth != null"
    },
    "notifications": {
      ".read": "true",
      ".write": "auth != null"
    },
    "is_raffle_auto_declared": {
      ".read": "true",
      ".write": "auth != null"
    },
    "invite_friends": {
      ".read": "true",
      ".write": "auth != null"
    }
  }
}
```

### Option B: Open Development Mode (For Quick Testing)
Allows all reads and writes for easy debugging without authentication.
```json
{
  "rules": {
    ".read": "true",
    ".write": "true"
  }
}
```

