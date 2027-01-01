# Plan: two notification apps

Update: for the POC, spend is stored in a local table on the phone. The API is deferred.

## Shape

One Gradle project in Kotlin with Jetpack Compose, minSdk 26 (needed for snooze):

- `spend-forwarder/`: reads notifications and sends spend to an API
- `snoozer/`: snoozes notifications with Gmail-style time choices
- `core/`: shared notification access setup and listener code

Both use `NotificationListenerService`. The user grants "Notification access" in Settings.
For sideloaded apps on Android 13+, "Allow restricted settings" must be enabled first.

## App 1: spend forwarder

Flow: notification -> app allowlist -> parser -> local queue (Room) -> upload (WorkManager) -> API

- Only read apps the user ticks (banks, Wallet). Everything else is ignored and never stored.
- Parse amount, currency, merchant and time with one rule per source app.
- Skip refunds, declines, OTPs and balance alerts.
- De-duplicate: notifications get re-posted, and Wallet and the bank can both report one purchase.
- Queue offline, retry with backoff, send an idempotency key.
- HTTPS only; API token encrypted with an Android Keystore key.
- Screen: app picker, API URL and token, recent events with send status.

Proposed request (to be matched to the real API):

```
POST /spend
Authorization: Bearer <token>
Idempotency-Key: <hash>

{"amount":"12.50","currency":"AUD","merchant":"Example Cafe",
 "occurredAt":"2027-01-01T09:30:00+10:00","source":"com.example.bank","rawText":"..."}
```

## App 2: snoozer

- Screen lists active notifications; tap or swipe one to snooze.
- Choices: 1 hour, this evening, tomorrow morning, next week, pick date and time.
- Calls `snoozeNotification(key, durationMs)`; a date and time becomes `target - now`.
- A "Snoozed" tab shows what is snoozed and when it returns.
- Quick Settings tile to open the list quickly.

Limits:

- An app cannot add a snooze button or swipe action to other apps' notifications in the system shade.
- Some ongoing notifications cannot be snoozed.
- There is no documented call to unsnooze early.

## Milestones

1. Project skeleton, notification access flow, live list of notifications.
2. Snoozer: presets, date and time picker, snoozed tab.
3. Forwarder: allowlist, parsers with unit tests on sample texts.
4. Forwarder: queue, upload, status screen.
5. Reliability: reboot, battery optimisation, permission revoked.

## To verify on a real phone

- Snoozes survive a reboot.
- A multi-day snooze comes back on time.
- The listener stays alive on your phone brand.

## Needed from you

- Banks or payment apps, with a few sample notification texts (card numbers removed).
- API details: URL, auth, fields. Or should a small API be built too?
- Phone model and Android version.
- Personal sideload or Play Store? This plan assumes sideload.
