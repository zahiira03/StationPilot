# Security, notifications and administrative audit

## Sessions and account protection

The existing RSA access-token format is preserved. Login sets `sp_refresh`, an HttpOnly, SameSite=Strict cookie scoped to `/api/auth`. Refresh credentials are 32 random bytes and only their SHA-256 digest is stored. Rotation is serialized per account. Reusing a consumed credential revokes account sessions and increments `tokenVersion`; rejection occurs after that transaction commits. Logout also invalidates the current account credentials. Expired refresh records are removed periodically; consumed records are retained until expiry for replay detection.

Endpoints: `POST /api/auth/login`, `POST /api/auth/refresh`, `POST /api/auth/logout`. Cookie-authenticated commands check the Origin header when supplied. The Angular client shares one refresh request among simultaneous API requests. Credentials are not exposed in logs or audit entries.

New or changed passwords require 8 characters, upper/lowercase, a digit, a special character, no whitespace, and at most 72 UTF-8 bytes for BCrypt. Existing passwords remain usable until changed. Five failed logins suspend an active account by default. An authorized administrator may reactivate it, resetting its failure counter.

Configuration (environment variables or external properties):

| Property | Default | Purpose |
|---|---|---|
| `app.security.refresh-days` | `7` | Refresh credential lifetime |
| `app.security.max-failed-login-attempts` | `5` | Account suspension threshold |
| `app.security.cookie-secure` | `false` | Set `true` when deployed over HTTPS |
| `app.security.browser-origins` | localhost/127.0.0.1 port 4200 | Allowed browser origins; configure the exact deployed frontend origin |
| `app.bootstrap.admin-key` | empty | Bootstrap disabled until explicitly configured |

## Bootstrap

`POST /api/bootstrap/station`, protected by `X-Bootstrap-Key`, creates a station and its first administrator atomically. The administrator owns that station according to the existing authorization model and must change the initial password. The body contains `stationCode`, `stationName`, `username`, `email`, `firstName`, `lastName`, `password`, and optional `address`. Never commit the key or put it into frontend code. Clear the external key when provisioning is finished.

## Tank anomalies and notifications

Measures detect temperature anomalies and water contamination in addition to existing stock discrepancies. Defaults: -5 to 40 degrees Celsius and at most 1 percent water volume relative to measured stock. Configure `app.tank.min-temperature-celsius`, `app.tank.max-temperature-celsius`, and `app.tank.water-contamination-threshold-percent`. Missing optional environmental values do not create alerts. Invalidating a source measure resolves its active anomalies. High-severity anomaly resolution remains administrative.

Authenticated administrators/operators can subscribe to `GET /api/alerts/stations/{stationId}/stream`. Station authorization is checked at each connection; connections last at most 55 seconds, with heartbeats. Events are published after commit, and the browser reconnects. The stream is transient; persisted alert history is the source of truth. The current frontend subscribes to its account station, rather than every station an administrator owns.

Mail and SMS are disabled by default. Enable only after configuring recipients and a transport:

- `app.notifications.email-enabled=true`, `app.notifications.from`, and Spring Mail settings (`spring.mail.host`, `port`, credentials and TLS properties appropriate to the provider).
- `app.notifications.sms-enabled=true`, `app.notifications.textbelt-key` for Textbelt.

Gmail is one possible SMTP provider, not a built-in dependency. Secrets belong in environment variables/external configuration. No real external messages were sent during verification.

For enabled channels, notification tasks are inserted within the alert transaction. Delivery is separate, with finite transport timeouts and at most five attempts with backoff. Duplicate unchanged alerts do not create new notifications; severity changes may notify again. A crash after provider acceptance and before recording success may cause a duplicate delivery (at-least-once behavior). Rows with five unsuccessful attempts remain stored for operational investigation. The current implementation does not provide an administrative retry button.

## Audit

Account mutations, supplier mutations, reception commands and bootstrap write metadata to `administrative_audits`, without request bodies or secrets. Existing user-audit entries remain intact. Administrators consult `GET /api/admin/stations/{stationId}/audit` or the `/audit` screen; station ownership is enforced. Historical actions are not backfilled.

## Validation

Tests cover rotation/replay persistence, version revocation, logout, failure counters, bootstrap ownership, password policy, anomaly units, duplicate notification suppression, disabled transports, mocked delivery successes/failures, and frontend concurrent refresh. PostgreSQL smoke checks also exercise migrations, cookie flags, Origin rejection, station isolation and authenticated SSE delivery. External email/SMS delivery requires a separately configured environment.

## User interfaces

`/initialisation` is linked from the login page. It creates a station and its first administrator through the existing protected bootstrap API. The authorization key is entered manually, sent only in `X-Bootstrap-Key`, never saved in browser storage, and cleared after each attempt. Password confirmation and the same strength policy as the backend are required. The backend must have `app.bootstrap.admin-key` configured externally; the form does not enable bootstrap by itself.

Administrators and operators use `/approvisionnement/releves` and `/approvisionnement/alertes`. Measurements display optional temperature (degrees Celsius) and water volume (litres). The form rejects water volume exceeding measured stock. Alerts display their type, observed/reference values, unit, source reading, severity and status. Manual resolution is available for stock discrepancies, temperature and water anomalies; high severity remains restricted to administrators. Stock-level alerts retain automatic resolution behavior.

## Configuring delivery transports

The `notifications` profile supplies an environment-based SMTP/Textbelt configuration. Add it to the existing application profile (for example `SPRING_PROFILES_ACTIVE=rapport,notifications`). It does not enable outgoing messages automatically.

| Environment variable | Purpose |
|---|---|
| `NOTIFICATIONS_EMAIL_ENABLED` | Set `true` only when SMTP and actual recipients have been configured |
| `SMTP_HOST`, `SMTP_PORT` | SMTP host and port |
| `SMTP_USERNAME`, `SMTP_PASSWORD` | SMTP credentials, supplied externally |
| `MAIL_FROM` | Sender address; defaults to the SMTP username |
| `SMTP_AUTH`, `SMTP_STARTTLS` | Authentication/TLS settings; both default to `true` in this profile |
| `NOTIFICATIONS_SMS_ENABLED` | Set `true` only with a configured SMS account and recipients |
| `TEXTBELT_API_KEY` | Textbelt key, supplied externally |

Without this profile, the existing `spring.mail.*` properties remain supported. The sender falls back to `spring.mail.username`. The legacy SMS property `app.sms.textbelt-key` is also accepted when `app.notifications.textbelt-key` is absent. For a local SMTP test sink, disable SMTP authentication and STARTTLS explicitly; do not use that setup for an external production server.

Delivery is implemented by separate `EmailService` and `SmsService` transports, invoked by the persisted outbox worker. SMTP exceptions and rejected/malformed Textbelt responses do not mark a delivery successful. Textbelt's `success` field must be an actual JSON boolean, not a matching string or a nested field.

`NotificationTransportIntegrationTest` runs actual SMTP and HTTP exchanges against loopback servers on ephemeral ports. It checks UTF-8 mail content, form encoding, provider rejection, malformed JSON and missing credentials. These tests do not contact any external messaging service and do not prove inbox delivery or mobile reception for a real account.
