# Champaca Payment Observer (APK)

Small Android app that watches **FamPay / bank SMS** on the phone, parses the
amount and UTR from payment-credit messages, and POSTs an HMAC-signed alert to
the Champaca backend:

```
POST /api/orders/observe-payment
Header: X-Observer-Signature: sha256=<hmac_sha256(OBSERVER_SECRET, rawBody)>
Body:   { "text": "<sms body>", "sender": "<sender id>", "amount": 500.0, "utr": "..." }
```

The backend then matches the payment to a pending `youpi` order (by amount, or
by `order_number`/`order_id` if present) and marks it paid.

---

## 1. Backend requirements

The phone can **not** reach `http://localhost:3001`. Expose the backend with a
public HTTPS URL, e.g.:

```bash
# Cloudflare Tunnel (recommended, free)
cloudflared tunnel --url http://localhost:3001
```

Copy the resulting `https://xxxx.trycloudflare.com` URL. The endpoint to enter in
the app is:

```
https://xxxx.trycloudflare.com/api/orders/observe-payment
```

Set the same secret in `backend/.env` and in the app:

```
OBSERVER_SECRET=<long-random-hex>
```

A secret was generated for you in `backend/.env`. Keep it private.

## 2. Build the APK (no local Android SDK needed)

The workflow `.github/workflows/build-payment-observer.yml` builds the debug APK
on GitHub Actions.

1. Commit and push `tools/payment-observer/` (and the workflow).
2. Open the repo on GitHub → **Actions** → **Build Payment Observer APK** → **Run workflow**.
3. Download the `champaca-payment-observer-debug` artifact → `app-debug.apk`.

Alternatively, open `tools/payment-observer/` in Android Studio and use
**Build → Build Bundle(s)/APK(s) → Build APK(s)**.

## 3. Install and configure on the phone

1. Install `app-debug.apk` (allow "install from unknown sources").
2. Open **Champaca Observer**:
   - Endpoint URL: the `/api/orders/observe-payment` URL from step 1.
   - Observer secret: the `OBSERVER_SECRET` value from `backend/.env`.
   - Toggle **Observe incoming SMS** on.
   - Tap **Save settings**.
3. Tap **Grant SMS permission** and allow it.
4. (Recommended) Disable battery optimization for the app so the SMS receiver
   always fires: Settings → Apps → Champaca Observer → Battery → Unrestricted.

The **Recent activity** box shows the result of each attempted POST
(`OK 200`, `FAIL 401`, etc.).

## 4. How matching works

- SMS must contain a credit amount (`Rs`/`INR`/`₹` + number) and a credit word
  (credited / received / deposit / successful / …).
- Debit messages (debited / spent / paid to / sent to) are ignored.
- If exactly one pending `youpi` order matches the amount (±₹1), it is marked
  paid. If several match, the backend replies `409` and the order stays pending —
  this is why amounts should be unique or the SMS should include the order note.

## Known limitations

- Only SMS is observed (no UPI-app notification listener).
- Endpoint uses cleartext-HTTP support only for LAN/tunnel testing; prefer the
  HTTPS tunnel URL.
- Debug builds are unsigned-for-release; for Play Store distribution add a
  signing config.
