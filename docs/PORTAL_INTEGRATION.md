# Official Portal Integration Documentation

## Official Destinations
- **SBPDCL Portal**: `https://www.sbpdcl.co.in/`
- **Bihar Bijli Smart Meter Portal (EESL/SEW)**: `https://biharbijlismartmeter.edfeesl.com/portal/`

## Live Portal Verification Summary (December 2026)
- `sbpdcl.co.in` officially directs Smart Meter consumers to `https://biharbijlismartmeter.edfeesl.com/portal/`.
- The Bihar Smart Meter Portal is an ASP.NET WebForms portal (`One-TimePayment.aspx`, `CustomerRegistrations.aspx`, `LoginSupport.aspx`) requiring **Username (Registered Mobile Number) + Password**, and using **OTP** and **reCAPTCHA** for verification/registration.
- **Important**: A Consumer Number alone is **not** sufficient to access the authenticated balance dashboard.

## Architectural Isolation (`portal/` package)
All portal logic is isolated in four classes under `com.bijlialert.bihar.portal`:
1. `PortalConfig.kt`: Strict HTTPS host allowlist (`biharbijlismartmeter.edfeesl.com`, `www.sbpdcl.co.in`, `sbpdcl.co.in`).
2. `OfficialPortalWebViewClient.kt`: Blocks untrusted domains, refuses invalid SSL certificates (`handler?.cancel()`), and restricts read-only JavaScript evaluation exclusively to `https://biharbijlismartmeter.edfeesl.com`.
3. `PortalSessionManager.kt`: Tracks session state (`UNVERIFIED`, `AUTHENTICATED`, `EXPIRED`, `CAPTCHA_REQUIRED`, `OTP_REQUIRED`) without ever storing or logging passwords, OTPs, or raw session tokens.
4. `PortalDomExtractor.kt`: Versioned (`2026.12.v1`) read-only DOM text & table parser. Detects login screens, OTP prompts, CAPTCHA frames, maintenance banners, and layout changes (`ExtractionResult.LayoutChanged`).

## Compliance & Honest Live-Testing Status
- **Live Authenticated Verification Pending**: Automatic DOM extraction has **not** been tested against a live authenticated consumer session because an authorized SBPDCL consumer account (registered mobile + password/OTP) is required.
- **Working Manual Portal Fallback**: If the portal changes its DOM structure, enforces stricter bot/WebView protections, or does not expose balance text automatically, the app clearly displays a Hindi explanation, offers an **Open Official Website** button, and provides an explicit **Record Verified Portal Balance (Fallback)** dialog (tagged `SyncSource.USER_CONFIRMED_FROM_PORTAL`) so voice alerts, history, and reports still function reliably without ever fabricating data.
