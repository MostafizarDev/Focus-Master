# Focus Master — Official Landing Page (`focusmaster-app.vercel.app`)

Standalone, zero-dependency 1-page website synced with the **Focus Master** Android app (`v2.3.0`).

## Features
- **Exact app color palette** with live preview of all 7 themes (`Midnight Commander`, `Ocean Slate`, `Forest Night`, `AMOLED Noir`, `Natural Daylight`, `Warm Sunrise`, `Lavender Bloom`)
- **Bilingual Bangla & English toggle** (`বাংলা` / `EN`)
- **Interactive Discipline Mode preview** (`Normal`, `Strict`, `Deep Focus`, `Ironclad`)
- **All 9 app screen slots** with zoomable lightbox (drop PNGs into `screenshots/` to auto-display)
- **Step-by-step install & usage guide** + AI Coach vs AI Assistant breakdown
- **Developer card** for Mostafizar Rahman (Telegram, WhatsApp, Linktree) + Privacy & Terms modals

## 1. Add Your Screenshots
Put your real phone screenshots inside `website/screenshots/` named:
`home.png`, `timer.png`, `tasks.png`, `routine.png`, `coach.png`, `assistant.png`, `blocker.png`, `reports.png`, `settings.png`.

## 2. Set Your APK Download Link
Open `website/script.js` and paste your direct APK download URL (recommended: GitHub Releases) into:
```js
apkDownloadUrl: "https://github.com/YOUR_USER/YOUR_REPO/releases/latest/download/FocusMaster-v2.3.0.apk",
```

## 3. Deploy Free on Vercel (`focusmaster-app.vercel.app`)
1. Push your repo to **GitHub**.
2. Go to [vercel.com](https://vercel.com) → **Add New → Project** → select your GitHub repo.
3. Set **Root Directory** to `website`.
4. Leave **Framework Preset** as `Other` (no build command needed).
5. Click **Deploy**, and set project name / domain to **`focusmaster`** → live at **`https://focusmaster-app.vercel.app`**!
