# Google Play Console Copy-Paste Checklist (`me.bitsby.sidewall`)

## Fast Track: Test on Your Own Phone Right Now (Internal Testing)

You do **not** need Closed Testing, 12 testers, or a Store Listing review just to install Sidewall on your own phone.

1. Go to **Testing → Internal testing → Releases**.
2. Upload `sidewall-v0.4.5-release.aab` (from [GitHub Releases](https://github.com/dvhthomas/sidewall/releases)) → click **Next** → **Save** → **Publish / Start rollout to Internal testing**.
   - Ignore yellow recommendations (like native debug symbols) — they do not block Internal Testing.
3. Go to **Testing → Internal testing → Testers**:
   - Create an email list with your own Gmail address, check the box next to it, and click **Save**.
   - Scroll down to **How testers join your test** and click **Copy link**.
4. Open that link on your Android phone → tap **Accept invite** → tap **Download it on Google Play**.

*(Note: If you haven't finished the **App content** forms below, Play Console may show warnings on the Dashboard, which only block **Closed testing** and **Production**, not Internal Testing.)*

---

## Copy-Paste Answers for Play Console "App content" Forms

| Form | What to pick / paste |
|---|---|
| **Privacy policy** | `https://dvhthomas.github.io/sidewall/privacy.html` |
| **App access** | **All functionality in my app is available without any access restrictions** (no login) |
| **Ads** | **No, my app does not contain ads** |
| **Content rating (IARC)** | Category: **Utility, Productivity, Communication, or Other** → answer **No** to every question → **Everyone (E)** |
| **Target audience** | **18 and over** (simplest — avoids Families Policy review) |
| **News apps** | **No** |
| **COVID-19 contact tracing / status** | **No** |
| **Data safety** | *"Does your app collect or share any of the required user data types?"* → **No** (Sidewall has zero `INTERNET` permission and stores all data locally) |
| **Government apps** | **No** |
| **Financial features** | **My app doesn't provide any financial features** |
| **Health** | **My app does not have any health features** |
| **Advertising ID** | **No** |

---

## Copy-Paste Answers for "Main store listing" (Optional for Internal Testing)

- **App name**: `Sidewall`
- **Short description** *(77 / 80 chars)*:
  `Scan bicycle tire sidewalls & rims offline to find the exact inner tube size.`
- **Full description**:
  ```
  Sidewall helps you figure out the exact bicycle inner tube and replacement tire size—100% offline, with no account and no internet connection required.

  • Point your camera at raised black-on-black tire sidewall text (ISO/ETRTO, French 700c/650b, or inch markings) or a metal wheel rim.
  • Instantly see your tire size, compatible inner tube box label, and Presta vs. Schrader valve guide.
  • Save multiple bikes and multiple wheelsets or tire sets per bike in My Bikes, complete with original full-resolution photos for your bike shop mechanic.
  • Show Mechanic card puts the confirmed tire size, tube size, valve type, and photos on one clean, easy-to-read screen.
  • Built-in Sizing Basics guide explains tire width, wheel rim inner width, and fork clearance in plain English.

  Privacy-first: Sidewall requests no internet permission, shows no ads, and keeps all saved bikes and photos locally on your phone.
  ```
- **App icon** (512 × 512 PNG): `docs/play-store/icon-512.png`
- **Feature graphic** (1024 × 500 PNG): `docs/play-store/feature-graphic-1024x500.png`
- **Phone screenshots**: `docs/play-store/screenshots/*.png` (5 ready-to-upload PNGs)
- **Website / Support URL**: `https://dvhthomas.github.io/sidewall/`
- **App category**: **Tools**
