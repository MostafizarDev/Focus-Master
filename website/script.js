/* Focus Master Official Website Config
   Edit apkDownloadUrl once you upload your APK to GitHub Releases or Google Drive! */
const CONFIG = {
  version: "2.3.1",
  build: 6,
  apkFileName: "FocusMaster-v2.3.1.apk",
  apkSizeLabel: "31.0 MB",
  githubRepo: "MostafizarDev/Focus-Master",
  websiteUrl: "https://focusmaster-app.vercel.app",
  apkDownloadUrl: "https://github.com/MostafizarDev/Focus-Master/releases/download/V2.3.1/FocusMaster-v2.3.1.apk",
  developer: {
    name: "Mostafizar Rahman",
    telegram: "https://t.me/mostafizarfiz",
    whatsapp: "https://wa.me/mostafizar.fiz",
    linktree: "https://linktr.ee/mostafizarfiz"
  }
};

const APP_THEMES = [
  { id: "MIDNIGHT_COMMANDER", name: "Midnight", dot: "#14B8A6", bg: "#0D1B2A" },
  { id: "OCEAN_SLATE", name: "Ocean", dot: "#0EA5E9", bg: "#0F172A" },
  { id: "FOREST_NIGHT", name: "Forest", dot: "#10B981", bg: "#0B1F1A" },
  { id: "AMOLED_NOIR", name: "AMOLED", dot: "#5EEAD4", bg: "#06080D" },
  { id: "NATURAL_DAYLIGHT", name: "Daylight", dot: "#0D9488", bg: "#F2F7F6" },
  { id: "WARM_SUNRISE", name: "Sunrise", dot: "#D97706", bg: "#FBF8F3" },
  { id: "LAVENDER_BLOOM", name: "Lavender", dot: "#5F33E1", bg: "#FAF9FF" }
];

const DISCIPLINE_MODES = {
  NORMAL: { label: "NORMAL MODE", color: "#14B8A6" },
  STRICT: { label: "STRICT MODE", color: "#3B82F6" },
  DEEP_FOCUS: { label: "DEEP FOCUS", color: "#F59E0B" },
  IRONCLAD: { label: "IRONCLAD LOCK", color: "#EF4444" }
};

const I18N = {
  bn: {
    navDemo: "লাইভ ডেমো",
    navFeatures: "ফিচার",
    navScreens: "স্ক্রিনশট",
    navGuide: "ব্যবহারবিধি",
    navAi: "AI ও ভয়েস",
    navFaq: "FAQ",
    navDownload: "ডাউনলোড",
    navDev: "ডেভেলপার",
    navDashboard: "লাইভ ড্যাশবোর্ড",
    demoTag: "🎬 লাইভ অ্যানিমেটেড ডেমো",
    demoTitle: "অ্যাপটি কীভাবে কাজ করে — এক নজরে দেখুন",
    demoSub: "ভিডিওর মতোই স্বয়ংক্রিয়ভাবে চলবে। নিচের যে কোনো ফিচারে ক্লিক করে সরাসরি অ্যানিমেশন দেখতে পারবেন।",
    btnDownloadShort: "APK",
    heroBadge: "আগে দায়িত্ব, পরে বিনোদন • Android App",
    heroTitle: 'আপনার প্রতিদিনের কাজ, ফোকাস ও শৃঙ্খলার <span class="gradient-text">একমাত্র কমান্ড সেন্টার</span>',
    heroSubtitle: "Focus Master আপনাকে অপ্রয়োজনীয় অ্যাপ ও সোশ্যাল মিডিয়ার আসক্তি থেকে বাঁচিয়ে রাখে। এতে আছে Pomodoro ফোকাস টাইমার, ভয়েস অ্যালার্ম রুটিন, কড়া AI Coach, স্মার্ট AI Assistant, ডেইলি লিমিট ও Ironclad লক।",
    heroBtnDownload: `APK ডাউনলোড করুন (v${CONFIG.version})`,
    heroBtnExplore: "অ্যাপের সব পেজ দেখুন",
    statThemes: "কালার থিম",
    statModes: "ডিসিপ্লিন মোড",
    statAi: "AI মোড (Coach + Assistant)",
    statFree: "ফ্রি ও অ্যাড-ফ্রি",
    mockGreeting: "শুভ সন্ধ্যা, Mostafizar",
    mockFocusScore: "আজকের ফোকাস স্কোর",
    mockStreak: "দিন স্ট্রিক",
    mockFocusTime: "আজকের ফোকাস",
    mockBlocked: "ব্লক করা হয়েছে",
    mockSaved: "সময় বেঁচেছে",
    mockHint: "উপরের বাটনে ক্লিক করে আসল অ্যাপের পেজ পরিবর্তন করে দেখুন",
    themeBarTitle: "অ্যাপের ৭টি কালার থিম এই পেজেই টেস্ট করুন",
    themeBarDesc: "Focus Master অ্যাপের আসল কালার প্যালেট দিয়ে তৈরি — পছন্দমতো থিমে ক্লিক করুন।",
    modesTag: "ডিসিপ্লিন সিস্টেম",
    modesTitle: "৪টি শক্তিশালী ডিসিপ্লিন মোড",
    modesSub: "কাজের গুরুত্ব অনুযায়ী নরমাল থেকে শুরু করে কঠোরতম Ironclad লক বেছে নিন।",
    modeNormalDesc: "হালকা রিমাইন্ডার ও নমনীয় ফোকাস গাইড। নতুন শুরু করার জন্য সেরা।",
    modeStrictDesc: "বাধ্যতামূলক কাজ শেষ না হলে বিনোদন অ্যাপে তাৎক্ষণিক ব্লক ও কড়া সতর্কবার্তা।",
    modeDeepDesc: "গভীর মনোযোগে পড়াশোনা বা অফিসের কাজের জন্য সোশ্যাল মিডিয়া পুরোপুরি বন্ধ।",
    modeIroncladDesc: "নির্ধারিত সময় বা জরুরি কাজ শেষ না হওয়া পর্যন্ত হার্ড লক — কোনো অজুহাত নয়।",
    featTag: "মূল ফিচারসমূহ",
    featTitle: "একটি অ্যাপেই সব প্রোডাক্টিভিটি টুলস",
    featSub: "আপনার সময় বাঁচাতে ও অভ্যাস গড়তে Focus Master-এ যা যা থাকছে:",
    screenTag: "আসল অ্যাপ স্ক্রিনশট • ১৫টি পেজ",
    screenTitle: "Focus Master-এর প্রতিটি পেজ দেখে নিন",
    screenSub: "যে কোনো স্ক্রিনশটে ক্লিক করে বড় করে দেখুন এবং ◀ ▶ বাটন বা কীবোর্ড দিয়ে সব পেজ ঘুরে দেখুন।",
    filterAll: "সব পেজ (১৫)",
    filterCore: "হোম ও ফোকাস",
    filterPlan: "টাস্ক ও রুটিন",
    filterBlocker: "ব্লকার ও রিওয়ার্ড",
    filterAi: "AI Coach ও Assistant",
    filterMore: "রিপোর্ট ও সেটিংস",
    changelogTitle: `✨ v${CONFIG.version}-এ নতুন যা যুক্ত হয়েছে`,
    changelogItems: [
      "নাম ধরে শুভেচ্ছা ও ভয়েস অ্যালার্ম (Google নাম বা নিজের পছন্দমতো ডাকনাম)",
      "১৫টি রিয়েল স্ক্রিনশট ও নতুন Interactive Help / About ও ডেভেলপার সেকশন",
      "আরও স্মার্ট বাংলা/বাংলিশ AI Coach ও অ্যালার্ম/মেসেজ AI Assistant",
      "Ironclad Timed Lockout, Anti-Tamper ও Reward Screen Time সিস্টেম"
    ],
    faqTag: "সাধারণ প্রশ্নোত্তর",
    faqTitle: "ব্যবহারকারীদের সাধারণ প্রশ্ন (FAQ)",
    faqSub: "ইনস্টল, নিরাপত্তা, অফলাইন ব্যবহার ও AI নিয়ে গুরুত্বপূর্ণ উত্তরগুলো এক জায়গায়।",
    aiTag: "স্মার্ট AI ও পার্সোনালাইজড ভয়েস",
    aiTitle: "AI Coach বনাম AI Assistant কীভাবে কাজ করে",
    aiSub: "দুটি আলাদা AI মোড ও আপনার নাম ধরে কথা বলার সুবিধা (Google নাম অথবা নিজের ডাকনাম)।",
    coachCardTitle: "কড়া হেডমাস্টার ও অ্যাপ কন্ট্রোলার",
    assistantCardTitle: "অ্যাপের বাইরের কাজের পার্সোনাল সহকারী",
    coachBullets: [
      "বাংলা, ইংরেজি ও বাংলিশে কথা বলে টাস্ক, সাবটাস্ক ও রুটিন তৈরি করে",
      "এক কমান্ডেই ফোকাস টাইমার, Shield ও সব সোশ্যাল অ্যাপ ব্লক চালু করে",
      "ডেইলি সোশ্যাল লিমিট, প্রতি অ্যাপের লিমিট ও Ironclad লক সেট করে",
      "কড়া হেডমাস্টারের মতো অজুহাত থামিয়ে কাজে ফিরিয়ে আনে"
    ],
    assistantBullets: [
      "WhatsApp, SMS বা ইমেইল মেসেজ লিখে ও প্রি-ফিল করে খুলে দেয়",
      "YouTube-এ গান/ভিডিও সার্চ ও প্লে করে এবং ফোনের অন্য অ্যাপ খোলে",
      "ফোনের অ্যালার্ম, ক্যালেন্ডার ইভেন্ট, কল ডায়ালার ও Google Maps খোলে",
      "আপলোড করা ছবি বা স্ক্রিনশট পড়ে ব্যাখ্যা ও অনুবাদ করে দেয়"
    ],
    voiceBoxTitle: "🎙️ নাম ও ভয়েস কাস্টমাইজেশন",
    voiceBoxDesc: "<strong>Settings → AI Coach, Assistant & Voice</strong> থেকে আপনার ডাকনাম (যেমন: <em>Mostafizar</em> বা <em>Fizar</em>), ভাষা (বাংলা / English / বাংলিশ), <strong>AI Natural Voice</strong>, Voice Style, পুরুষ/মহিলা ভয়েস, স্পিড এবং ভলিউম সহজেই পরিবর্তন করতে পারবেন।",
    guideTag: "ধাপে ধাপে গাইড",
    guideTitle: "কীভাবে ইনস্টল ও ব্যবহার করবেন",
    guideSub: "মাত্র ৬টি সহজ ধাপে শুরু করুন আপনার ডিসিপ্লিনড জার্নি।",
    dlTag: "ফ্রি Android ডাউনলোড",
    dlTitle: `Focus Master v${CONFIG.version} ডাউনলোড করুন`,
    dlDesc: "হালকা, নিরাপদ, অ্যাড-ফ্রি এবং অফলাইন ও ক্লাউড ব্যাকআপ সুবিধাযুক্ত। যে কোনো Android 7.0+ ফোনে সহজেই চলবে।",
    dlBtnPrimary: "সরাসরি APK ডাউনলোড করুন",
    dlBtnCopy: "ওয়েবসাইট লিংক কপি করুন",
    dlHelpTitle: "APK ইনস্টল করতে সমস্যা হলে ক্লিক করুন",
    dlHelpBody: `১. ডাউনলোড করা <code>${CONFIG.apkFileName}</code> ফাইলে ট্যাপ করুন। ২. ব্রাউজার বা ফাইল ম্যানেজার অনুমতি চাইলে <strong>"Allow from this source"</strong> অন করুন। ৩. <strong>Install</strong> চাপুন। ৪. Play Protect সতর্কবার্তা দিলে <strong>"More details → Install anyway"</strong> দিন (এটি এখনো Play Store-এ পাবলিশ করা হয়নি বলেই এই বার্তা দেখায়)।`,
    devTag: "ডেভেলপার ও যোগাযোগ",
    devBio: "Focus Master-এর নির্মাতা ও ডিজাইনার। কোনো প্রশ্ন, মতামত বা নতুন ফিচার রিকোয়েস্ট থাকলে নিচের যে কোনো মাধ্যমে সরাসরি যোগাযোগ করুন।",
    footerPrivacy: "Privacy Policy",
    footerTerms: "Terms of Use",
    copiedToast: "ওয়েবসাইট লিংক কপি হয়েছে: focusmaster-app.vercel.app",
    apkNotReadyToast: "APK ডাউনলোড লিংক এখনো সেট করা হয়নি। script.js-এ apkDownloadUrl যোগ করুন অথবা Telegram/WhatsApp-এ যোগাযোগ করুন।",
    placeholderTag: "স্ক্রিনশট স্লট:",
    privacyTitle: "Privacy Policy (গোপনীয়তা নীতি)",
    privacyBody: [
      "১. Focus Master আপনার ডেটা ডিভাইসে লোকাল ডাটাবেসে (Room & DataStore) সংরক্ষণ করে।",
      "২. আপনি Google Sign-In চালু করলেই কেবল ক্লাউড ব্যাকআপ Firebase Firestore-এ আপনার নিজস্ব অ্যাকাউন্টের অধীনে সেভ হয়।",
      "৩. Usage Access ও Overlay অনুমতি শুধুমাত্র অ্যাপ ব্লকিং ও ডেইলি ইউজেজ হিসাব করার জন্য ব্যবহৃত হয় — কোনো ব্যক্তিগত তথ্য বিক্রি বা শেয়ার করা হয় না।",
      "৪. AI Coach / Assistant ফিচারে পাঠানো টেক্সট বা ছবি কেবল উত্তর তৈরির জন্যই ব্যবহৃত হয়।"
    ],
    termsTitle: "Terms of Use (ব্যবহারের শর্তাবলি)",
    termsBody: [
      "১. Focus Master একটি ব্যক্তিগত প্রোডাক্টিভিটি ও ডিসিপ্লিন সহায়ক অ্যাপ।",
      "২. অ্যাপ লকিং বা Ironclad মোড আপনার নিজস্ব সম্মতিতে চালু হয়; জরুরি কল বা সিস্টেম অ্যাপ সর্বদা নিরাপদ থাকে।",
      "৩. অফিসিয়াল আপডেট ও নিরাপদ APK পেতে কেবল focusmaster-app.vercel.app বা ডেভেলপারের অফিসিয়াল লিংক ব্যবহার করুন।",
      "৪. যোগাযোগ: Mostafizar Rahman (Telegram / WhatsApp / Linktree)।"
    ]
  },
  en: {
    navDemo: "Live Demo",
    navFeatures: "Features",
    navScreens: "Screenshots",
    navGuide: "How to Use",
    navAi: "AI & Voice",
    navFaq: "FAQ",
    navDownload: "Download",
    navDev: "Developer",
    navDashboard: "Dashboard",
    demoTag: "🎬 Interactive Animated Demo",
    demoTitle: "See How Focus Master Works — Live",
    demoSub: "Auto-plays like a short product video. Tap any feature on the right to jump right to its animation.",
    btnDownloadShort: "APK",
    heroBadge: "Responsibility First, Entertainment Later • Android App",
    heroTitle: 'Your All-in-One <span class="gradient-text">Discipline & Focus Command Center</span>',
    heroSubtitle: "Focus Master helps you beat distraction with a Pomodoro focus timer, voice-announced daily routines, a strict AI Coach, a smart outside-app AI Assistant, daily usage limits, and Ironclad lock.",
    heroBtnDownload: `Download APK (v${CONFIG.version})`,
    heroBtnExplore: "Explore All Screens",
    statThemes: "Color Themes",
    statModes: "Discipline Modes",
    statAi: "AI Modes (Coach + Assistant)",
    statFree: "Free & Ad-Free",
    mockGreeting: "Good Evening, Mostafizar",
    mockFocusScore: "Today's Focus Score",
    mockStreak: "day streak",
    mockFocusTime: "Focused Today",
    mockBlocked: "Blocked",
    mockSaved: "Time Saved",
    mockHint: "Tap a button above to switch between real app screens",
    themeBarTitle: "Try all 7 real app themes live",
    themeBarDesc: "Synced 1:1 with Focus Master's Android color palette — click any theme swatch.",
    modesTag: "Discipline System",
    modesTitle: "4 Powerful Discipline Modes",
    modesSub: "Choose the intensity you need — from flexible reminders to strict Ironclad lock.",
    modeNormalDesc: "Gentle reminders and flexible focus coaching for building momentum.",
    modeStrictDesc: "Locks entertainment apps until mandatory tasks are completed.",
    modeDeepDesc: "Blocks social distractions during intense study or office sessions.",
    modeIroncladDesc: "Hard timed lock until your deadline or core tasks are done — zero excuses.",
    featTag: "Core Features",
    featTitle: "Everything You Need in One App",
    featSub: "Crafted to protect your time and build lasting daily habits:",
    screenTag: "Real App Screenshots • 15 Screens",
    screenTitle: "Explore Every Screen of Focus Master",
    screenSub: "Click any screenshot to zoom in, then browse all pages using ◀ ▶ arrows or your keyboard.",
    filterAll: "All Pages (15)",
    filterCore: "Home & Focus",
    filterPlan: "Tasks & Routine",
    filterBlocker: "Blocker & Rewards",
    filterAi: "AI Coach & Assistant",
    filterMore: "Reports & Settings",
    changelogTitle: `✨ What's New in v${CONFIG.version}`,
    changelogItems: [
      "Personalized greeting & voice alarms (Google first name or custom nickname)",
      "Upgraded Help Guide, About & Developer contact hub",
      "Smarter Bangla/Banglish AI Coach and phone-action AI Assistant",
      "Ironclad Timed Lockout, Anti-Tamper & Reward Screen Time rules"
    ],
    faqTag: "Quick Answers",
    faqTitle: "Frequently Asked Questions",
    faqSub: "Clear answers about installation, privacy, offline use, and AI modes.",
    aiTag: "Smart AI & Personalized Voice",
    aiTitle: "How AI Coach vs AI Assistant Work",
    aiSub: "Two dedicated AI modes that call you by your Google first name or custom nickname.",
    coachCardTitle: "Strict Headmaster & App Controller",
    assistantCardTitle: "Polite Outside-App Personal Assistant",
    coachBullets: [
      "Creates tasks, subtasks & routines in Bangla, English, or Banglish",
      "Starts focus timer, Shield, and blocks all social apps with one command",
      "Sets global/per-app daily limits and Ironclad timed locks",
      "Keeps you accountable like a strict yet caring Bangladeshi Headmaster"
    ],
    assistantBullets: [
      "Drafts and opens pre-filled WhatsApp, SMS, or Email messages",
      "Plays/searches songs & videos on YouTube and opens installed phone apps",
      "Sets phone alarms, calendar events, dialer calls & Google Maps searches",
      "Reads, translates, and summarizes attached photos or screenshots"
    ],
    voiceBoxTitle: "🎙️ Name & Voice Customization",
    voiceBoxDesc: "Go to <strong>Settings → AI Coach, Assistant & Voice</strong> to set your nickname (e.g. <em>Mostafizar</em> or <em>Fizar</em>), language (Bangla / English / Banglish), <strong>AI Natural Voice</strong>, Voice Style, Male/Female preference, speed, and volume.",
    guideTag: "Step-by-Step Guide",
    guideTitle: "How to Install & Use",
    guideSub: "Get started in 6 quick steps.",
    dlTag: "Free Android Download",
    dlTitle: `Download Focus Master v${CONFIG.version}`,
    dlDesc: "Fast, private, ad-free, with offline support and optional Google cloud sync. Compatible with Android 7.0+.",
    dlBtnPrimary: "Download APK Directly",
    dlBtnCopy: "Copy Website Link",
    dlHelpTitle: "Need help installing the APK?",
    dlHelpBody: `1. Tap the downloaded <code>${CONFIG.apkFileName}</code> file. 2. Enable <strong>"Allow from this source"</strong> if prompted. 3. Tap <strong>Install</strong>. 4. If Play Protect warns, tap <strong>"More details → Install anyway"</strong> (shown only because this app is distributed outside Play Store).`,
    devTag: "Developer & Contact",
    devBio: "Creator and designer of Focus Master. Reach out directly on Telegram, WhatsApp, or Linktree for feedback, support, or feature ideas.",
    footerPrivacy: "Privacy Policy",
    footerTerms: "Terms of Use",
    copiedToast: "Website link copied: focusmaster-app.vercel.app",
    apkNotReadyToast: "APK download URL isn't set yet. Add apkDownloadUrl in script.js or contact Mostafizar via Telegram/WhatsApp.",
    placeholderTag: "Screenshot slot:",
    privacyTitle: "Privacy Policy",
    privacyBody: [
      "1. Focus Master stores your tasks, routines, and logs locally on your device (Room & DataStore).",
      "2. Cloud backup only runs if you sign in with Google, keeping data isolated to your own Firebase account.",
      "3. Usage Access and Overlay permissions are used exclusively for app blocking and daily usage tracking — never sold or shared.",
      "4. Text or images sent to AI Coach / Assistant are processed solely to generate your response."
    ],
    termsTitle: "Terms of Use",
    termsBody: [
      "1. Focus Master is a personal productivity and self-discipline utility.",
      "2. App blocking and Ironclad mode are enabled voluntarily by the user; emergency calls and core system apps remain safe.",
      "3. Download updates only from focusmaster-app.vercel.app or the developer's official channels.",
      "4. Contact: Mostafizar Rahman (Telegram / WhatsApp / Linktree)."
    ]
  }
};

const FEATURES = [
  { icon: "⏱️", bn: ["Pomodoro ফোকাস টাইমার", "কাস্টম ফোকাস ও ব্রেক সেশন, ব্যাকগ্রাউন্ড নোটিফিকেশন ও স্ক্রিন অন রাখার সুবিধা।"], en: ["Pomodoro Focus Timer", "Custom focus & break sessions with live notifications and keep-screen-on option."] },
  { icon: "🛡️", bn: ["স্মার্ট অ্যাপ ব্লকার ও লিমিট", "Facebook, YouTube, Instagram-এর মতো অ্যাপে সময়সীমা ও ফোকাস চলাকালীন ব্লক।"], en: ["App Blocker & Daily Limits", "Block distracting apps during focus hours or cap daily social media minutes."] },
  { icon: "✅", bn: ["টাস্ক, সাবটাস্ক ও প্রুফ", "জরুরি কাজ আলাদা করে চিহ্নিত করুন, প্রুফ (ছবি/নোট/সেশন) দিয়ে সম্পন্ন করুন।"], en: ["Tasks, Subtasks & Proof", "Organize mandatory tasks with subtasks and optional photo/note/session proof."] },
  { icon: "⏰", bn: ["রুটিন ও ভয়েস অ্যালার্ম", "প্রতিদিন বা নির্দিষ্ট বার সিলেক্ট করে রুটিন সেট করুন — সময় হলে নাম ধরে ডাকবে।"], en: ["Routine & Voice Alarms", "Schedule recurring weekday or one-day blocks with spoken voice callouts."] },
  { icon: "🤖", bn: ["AI Coach ও Assistant", "ফোকাসের জন্য কড়া হেডমাস্টার Coach আর বাইরের কাজের জন্য স্মার্ট Assistant।"], en: ["AI Coach & Assistant", "Strict Headmaster Coach inside the app; polite Assistant for outside-app tasks."] },
  { icon: "📊", bn: ["রিপোর্ট, স্ট্রিক ও ক্লাউড সিঙ্ক", "ফোকাস স্কোর, ডেইলি লগ, সাপ্তাহিক অগ্রগতি এবং Google ব্যাকআপ/রিস্টোর।"], en: ["Reports, Streaks & Sync", "Track Focus Score, daily logs, streaks, and optional Google cloud backup."] }
];

const SCREENS = [
  { id: "home", file: "screenshots/home.jpg", cat: "core", icon: "🏠", accent: "#14B8A6", bn: ["হোম ড্যাশবোর্ড", "প্রগ্রেস রিং, Quick Actions, স্ট্যাট কার্ড, সক্রিয় রুটিন ও Morning/Night ব্রিফিং কার্ড।"], en: ["Home Dashboard", "Progress ring, Quick Actions, stat cards, active routine & daily discipline briefing."] },
  { id: "home_active", file: "screenshots/home_active.jpg", cat: "core", icon: "🟢", accent: "#10B981", bn: ["হোম (সক্রিয় ফোকাস বার)", "টাইমার চলাকালীন হোম পেজের উপরেই লাইভ FOCUSING ব্যানার ও অবশিষ্ট সময়।"], en: ["Home (Active Focus Bar)", "Live FOCUSING banner pinned on Home with real-time countdown during work sessions."] },
  { id: "timer", file: "screenshots/timer.jpg", cat: "core", icon: "⏱️", accent: "#3B82F6", bn: ["ফোকাস টাইমার ও Rain Sound", "গভীর মনোযোগের জন্য বড় কাউন্টডাউন রিং, Rain Sound ও Pause/End কন্ট্রোল।"], en: ["Focus Timer & Rain Sound", "Clean circular countdown ring with ambient Rain Sound and instant Pause/End."] },
  { id: "tasks", file: "screenshots/tasks.jpg", cat: "plan", icon: "📋", accent: "#10B981", bn: ["My Tasks ও প্রুফ ভেরিফাই", "সার্চ, All/Left/Done ফিল্টার, REQUIRED ব্যাজ, সরাসরি Focus ও Verify বাটন।"], en: ["My Tasks & Proof Verify", "Search, All/Left/Done filters, REQUIRED tags, direct Focus launch & proof verification."] },
  { id: "routine", file: "screenshots/routine.jpg", cat: "plan", icon: "🗓️", accent: "#F59E0B", bn: ["ডেইলি রুটিন টাইমলাইন", "SUN–FRI ডেট স্ট্রিপ, অ্যালার্ম ও ভয়েস আইকনসহ সময়ভিত্তিক রুটিন ব্লক।"], en: ["Daily Routine Timeline", "Interactive date strip with time-blocked alarms and spoken voice reminders."] },
  { id: "blocker_apps", file: "screenshots/blocker_apps.jpg", cat: "blocker", icon: "🛡️", accent: "#EF4444", bn: ["অ্যাপ ব্লকার — Apps তালিকা", "Facebook, YouTube, Instagram, TikTok-এ আলাদা টগল ও ডেইলি লিমিট।"], en: ["App Blocker — Apps List", "Per-app toggles and daily minute limits for Chrome, Facebook, Instagram, TikTok & YouTube."] },
  { id: "blocker_rules", file: "screenshots/blocker_rules.jpg", cat: "blocker", icon: "🔒", accent: "#EF4444", bn: ["ব্লকার রুলস ও Ironclad লক", "Normal/Strict/Hard/Ironclad মোড, Timed Lockout (2h/4h/8h/Midnight) ও Anti-Tamper।"], en: ["Blocker Rules & Ironclad", "Mode switch, Global Daily Social Limit, Timed Lockout, Anti-Tamper & Partner PIN."] },
  { id: "blocker_rewards", file: "screenshots/blocker_rewards.jpg", cat: "blocker", icon: "🎁", accent: "#F59E0B", bn: ["রিওয়ার্ড স্ক্রিন টাইম", "ফোকাস মিনিট জমিয়ে বিনোদন অ্যাপ আনলক করুন — Proofs, Ledger ও Overrides লগ।"], en: ["Reward Screen Time", "Earn leisure minutes through real focus work with Proofs, Ledger & Override tracking."] },
  { id: "coach", file: "screenshots/coach.jpg", cat: "ai", icon: "🎯", accent: "#F59E0B", bn: ["AI Coach (শুরু পেজ)", "বাংলা হেডমাস্টার শুভেচ্ছা, ৪টি কুইক কার্ড ও এক-ক্লিক কমান্ড চিপস।"], en: ["AI Coach (Start Screen)", "Bengali Headmaster greeting with 4 one-tap task, limit, lock & review shortcuts."] },
  { id: "coach_chat", file: "screenshots/coach_chat.jpg", cat: "ai", icon: "⚡", accent: "#F59E0B", bn: ["AI Coach লাইভ চ্যাট", "বাংলায় কমান্ড দিলে কড়া গাইডেন্স ও Start Focus / View Tasks / Shield অ্যাকশন বাটন।"], en: ["AI Coach Live Chat", "Real Bengali coaching reply with instant Start Focus, View Tasks & Open Shield actions."] },
  { id: "assistant", file: "screenshots/assistant.jpg", cat: "ai", icon: "🤖", accent: "#14B8A6", bn: ["AI Assistant (শুরু পেজ)", "YouTube গান, অ্যালার্ম সেট, Maps ও কল এবং WhatsApp/SMS মেসেজ ড্রাফট কার্ড।"], en: ["AI Assistant (Start Screen)", "Quick cards for YouTube music, phone alarms, Maps/Calls, and drafted messages."] },
  { id: "assistant_chat", file: "screenshots/assistant_chat.jpg", cat: "ai", icon: "💬", accent: "#14B8A6", bn: ["AI Assistant লাইভ চ্যাট", "বাংলায় বললেই সরাসরি ৬:৩০ AM অ্যালার্ম সেট ও Copy/Share/WhatsApp বাটন।"], en: ["AI Assistant Live Chat", "Sets a real 6:30 AM study alarm from a Bangla prompt with one-tap Share/WhatsApp."] },
  { id: "reports", file: "screenshots/reports.jpg", cat: "more", icon: "📈", accent: "#3B82F6", bn: ["অ্যানালিটিক্স ও ফোকাস স্কোর", "Daily/Weekly/Monthly রিপোর্ট, Focus Score Breakdown, শেয়ার কার্ড ও চার্ট।"], en: ["Analytics & Focus Score", "Daily/Weekly/Monthly stats, score breakdown, shareable card & Focus vs Social chart."] },
  { id: "settings", file: "screenshots/settings.jpg", cat: "more", icon: "⚙️", accent: "#5EEAD4", bn: ["সেটিংস, থিম ও ভাষা", "Cloud Sync, English/বাংলা/Banglish, কালার থিম প্রিভিউ, ভয়েস, Help ও About।"], en: ["Settings, Themes & Language", "Cloud sync, language switch, visual theme cards, voice tuning, Help & About."] },
  { id: "profile", file: "screenshots/profile.jpg", cat: "more", icon: "👤", accent: "#3B82F6", bn: ["প্রোফাইল ও স্ট্রিক ডায়ালগ", "Google Sign-In, ডিসিপ্লিন স্কোর, স্ট্রিক, ফোকাস সময়, Share ও Settings শর্টকাট।"], en: ["Profile & Streak Dialog", "Google Sign-In sync, Discipline Score, streak, total focus, Share & Settings access."] }
];

const FAQS = [
  {
    bn: ["Focus Master কি সম্পূর্ণ ফ্রি?", "হ্যাঁ, অ্যাপটি ১০০% ফ্রি এবং সম্পূর্ণ অ্যাড-ফ্রি। কোনো সাবস্ক্রিপশন বা গোপন চার্জ নেই।"],
    en: ["Is Focus Master completely free?", "Yes — 100% free and ad-free with no hidden subscriptions or paywalls."]
  },
  {
    bn: ["ইন্টারনেট ছাড়া কি অ্যাপটি চলবে?", "হ্যাঁ। টাস্ক, ফোকাস টাইমার, ডেইলি রুটিন, ভয়েস অ্যালার্ম ও অ্যাপ ব্লকার সব অফলাইনেই চলে। কেবল Google Cloud সিঙ্ক ও অনলাইন AI উত্তরের জন্য ইন্টারনেট লাগে।"],
    en: ["Does it work offline?", "Yes. Tasks, Focus Timer, Routines, Voice Alarms, and App Blocking all work offline. Internet is only needed for Google Cloud sync and online AI responses."]
  },
  {
    bn: ["APK ইনস্টল করার সময় Play Protect সতর্কবার্তা দেয় কেন?", "অ্যাপটি এখনো Google Play Store-এ পাবলিশ করা হয়নি বলেই সাধারণ Android সিকিউরিটি বার্তা দেখায়। আপনি অফিসিয়াল focusmaster-app.vercel.app বা ডেভেলপারের লিংক থেকে নামালে নিরাপদে \"More details → Install anyway\" চাপতে পারেন।"],
    en: ["Why does Play Protect warn during APK install?", "That prompt appears for any Android app installed outside Google Play Store. When downloaded from focusmaster-app.vercel.app or Mostafizar's official links, tap \"More details → Install anyway\"."]
  },
  {
    bn: ["অ্যাপ ব্লকার কাজ করার জন্য কী কী অনুমতি দরকার?", "কোন অ্যাপ কখন চলছে তা বুঝতে Usage Access, ব্লক স্ক্রিন দেখাতে Display over other apps (Overlay) এবং অ্যালার্ম/টাইমারের জন্য Notifications চালু করতে হয়। কোনো ব্যক্তিগত ডেটা বিক্রি বা শেয়ার করা হয় না।"],
    en: ["Which permissions are needed for the App Blocker?", "Usage Access detects distracting apps, Overlay shows the lock screen, and Notifications keep timers and voice alarms reliable. No personal data is ever sold or shared."]
  },
  {
    bn: ["AI Coach আর AI Assistant-এর পার্থক্য কী?", "AI Coach অ্যাপের ভেতরের কড়া হেডমাস্টার (টাস্ক, টাইমার, Shield ও Ironclad লক কন্ট্রোল করে)। আর AI Assistant হলো বাইরের কাজের সহকারী (YouTube, Alarm, Maps, কল ও WhatsApp/SMS ড্রাফট)।"],
    en: ["What's the difference between AI Coach and AI Assistant?", "AI Coach acts as your strict in-app Headmaster controlling tasks, timers, Shield & Ironclad lock. AI Assistant handles outside-app tasks like YouTube, alarms, Maps, calls, and message drafts."]
  },
  {
    bn: ["নতুন আপডেট বা কোনো সমস্যা হলে কোথায় যোগাযোগ করবো?", "নিচের ডেভেলপার সেকশন থেকে সরাসরি Telegram, WhatsApp অথবা Linktree-তে Mostafizar Rahman-এর সাথে যোগাযোগ করতে পারবেন।"],
    en: ["Where can I get updates or report an issue?", "Reach out directly to Mostafizar Rahman using Telegram, WhatsApp, or Linktree in the Developer section below."]
  }
];

const STEPS = [
  { bn: ["APK ডাউনলোড ও ইনস্টল", "উপরের ডাউনলোড বাটন থেকে APK নামিয়ে Allow from this source অন করে ইনস্টল করুন।"], en: ["Download & Install APK", "Tap the download button above, allow unknown source, and install Focus Master."] },
  { bn: ["প্রয়োজনীয় অনুমতি দিন", "সঠিকভাবে অ্যাপ ব্লক ও অ্যালার্মের জন্য Usage Access, Overlay ও Notification চালু করুন।"], en: ["Grant Core Permissions", "Enable Usage Access, Overlay, and Notifications for accurate blocking & alarms."] },
  { bn: ["নিজের নাম ও ভাষা সেট করুন", "Settings → AI Coach, Assistant & Voice থেকে বাংলা/ইংরেজি এবং আপনার ডাকনাম (যেমন Fizar) সেভ করুন।"], en: ["Set Name & Language", "Choose Bangla/English and set your preferred nickname in AI & Voice settings."] },
  { bn: ["টাস্ক ও রুটিন যোগ করুন", "প্রতিদিনের জরুরি কাজ, সাবটাস্ক ও Sun–Sat রুটিন ভয়েস অ্যালার্ম সেট করুন।"], en: ["Add Tasks & Routines", "Create mandatory daily tasks, checklists, and recurring voice-announced blocks."] },
  { bn: ["ব্লকার ও লিমিট চালু করুন", "সোশ্যাল অ্যাপ সিলেক্ট করে ডেইলি লিমিট বা Strict / Ironclad মোড অন করুন।"], en: ["Activate Blocker & Limits", "Select distracting apps and set daily limits or Strict / Ironclad mode."] },
  { bn: ["AI Coach দিয়ে ফোকাস রাখুন", "এক কথায় 'office shuru' বা '25 min focus' বলে কাজ শুরু করুন ও স্ট্রিক ধরে রাখুন।"], en: ["Stay Sharp with AI Coach", "Say 'office shuru' or '25 min focus' to start fast and grow your streak."] }
];

let currentLang = localStorage.getItem("fm_lang") || "bn";
let currentFilter = "all";
let currentLightboxList = SCREENS;
let currentLightboxIdx = 0;
let toastTimer = null;

function showToast(msg) {
  const el = document.getElementById("toast");
  el.textContent = msg;
  el.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.hidden = true; }, 3200);
}

function applyTheme(themeId) {
  document.documentElement.setAttribute("data-theme", themeId);
  localStorage.setItem("fm_theme", themeId);
  document.querySelectorAll(".swatch-btn").forEach(btn => {
    btn.classList.toggle("active", btn.dataset.themeId === themeId);
  });
}

function renderThemeSwatches() {
  const container = document.getElementById("themeSwatches");
  const saved = localStorage.getItem("fm_theme") || "MIDNIGHT_COMMANDER";
  container.innerHTML = APP_THEMES.map(t => `
    <button type="button" class="swatch-btn ${t.id === saved ? "active" : ""}" data-theme-id="${t.id}">
      <span class="swatch-dot" style="background: linear-gradient(135deg, ${t.dot}, ${t.bg})"></span>
      <span>${t.name}</span>
    </button>
  `).join("");
  container.querySelectorAll(".swatch-btn").forEach(btn => {
    btn.addEventListener("click", () => applyTheme(btn.dataset.themeId));
  });
  applyTheme(saved);
}

function renderFeatures() {
  const grid = document.getElementById("featuresGrid");
  grid.innerHTML = FEATURES.map(f => {
    const [title, desc] = f[currentLang];
    return `
      <article class="feature-card">
        <div class="feature-icon">${f.icon}</div>
        <h3>${title}</h3>
        <p>${desc}</p>
      </article>
    `;
  }).join("");
}

function buildFallbackMarkup(screen) {
  const [title, desc] = screen[currentLang];
  const tagText = `${I18N[currentLang].placeholderTag} ${screen.id}.png`;
  return `
    <div class="screen-fallback" style="--screen-accent:${screen.accent}">
      <div class="sf-top">
        <span class="sf-badge">${screen.id.toUpperCase()}</span>
        <span style="font-size:0.7rem;color:var(--text-muted)">v${CONFIG.version}</span>
      </div>
      <div class="sf-center">
        <div class="sf-icon">${screen.icon}</div>
        <h4>${title}</h4>
        <p>${desc}</p>
      </div>
      <div class="sf-bars">
        <div class="sf-bar accent"></div>
        <div class="sf-bar"></div>
        <div class="sf-bar" style="width:55%"></div>
      </div>
      <div class="sf-footer">${tagText}</div>
    </div>
  `;
}

function renderScreenshots() {
  const grid = document.getElementById("screenshotsGrid");
  const filtered = currentFilter === "all" ? SCREENS : SCREENS.filter(s => s.cat === currentFilter);
  grid.innerHTML = filtered.map(s => {
    const [title, desc] = s[currentLang];
    return `
      <article class="screen-card" data-screen-id="${s.id}" tabindex="0" role="button" aria-label="${title}">
        <div class="screen-phone">
          <img src="${s.file}" alt="${title}" loading="lazy" data-fallback-id="${s.id}" />
        </div>
        <h3>${s.icon} ${title}</h3>
        <p>${desc}</p>
      </article>
    `;
  }).join("");

  grid.querySelectorAll("img[data-fallback-id]").forEach(img => {
    img.addEventListener("error", () => {
      const screen = SCREENS.find(x => x.id === img.dataset.fallbackId);
      if (screen && img.parentElement) {
        img.parentElement.innerHTML = buildFallbackMarkup(screen);
      }
    });
  });

  grid.querySelectorAll(".screen-card").forEach(card => {
    const open = () => openLightbox(card.dataset.screenId);
    card.addEventListener("click", open);
    card.addEventListener("keydown", e => {
      if (e.key === "Enter" || e.key === " ") { e.preventDefault(); open(); }
    });
  });
}

function renderSteps() {
  const grid = document.getElementById("stepsGrid");
  grid.innerHTML = STEPS.map((s, idx) => {
    const [title, desc] = s[currentLang];
    return `
      <article class="step-card">
        <div class="step-num">${idx + 1}</div>
        <h3>${title}</h3>
        <p>${desc}</p>
      </article>
    `;
  }).join("");
}

function renderFaqs() {
  const list = document.getElementById("faqList");
  if (!list) return;
  list.innerHTML = FAQS.map((item, idx) => {
    const [q, a] = item[currentLang];
    return `
      <details class="faq-item" ${idx === 0 ? "open" : ""}>
        <summary>${q}</summary>
        <p>${a}</p>
      </details>
    `;
  }).join("");
}

function applyLanguage(lang) {
  currentLang = lang;
  localStorage.setItem("fm_lang", lang);
  document.documentElement.lang = lang;

  const dict = I18N[lang];
  document.querySelectorAll("[data-i18n]").forEach(el => {
    const key = el.getAttribute("data-i18n");
    if (dict[key] !== undefined) el.innerHTML = dict[key];
  });
  document.querySelectorAll("[data-i18n-list]").forEach(el => {
    const key = el.getAttribute("data-i18n-list");
    if (Array.isArray(dict[key])) {
      el.innerHTML = dict[key].map(item => `<li>${item}</li>`).join("");
    }
  });
  document.querySelectorAll(".lang-pill").forEach(pill => {
    pill.classList.toggle("active", pill.dataset.lang === lang);
  });

  renderFeatures();
  renderScreenshots();
  renderSteps();
  renderFaqs();
  renderDemoPlaylist();
  renderDemoScene(demoIndex, true);
}

/* ==========================================
   8-Scene Interactive Code-Animated Demo
   ========================================== */
const DEMO_DURATION_MS = 5600;
let demoIndex = 0;
let demoPlaying = true;
let demoElapsed = 0;
let demoTickHandle = null;
let demoTimerHandle = null;

const DEMO_SCENES = [
  {
    icon: "🏠",
    badge: { bn: "দৃশ্য ১ • হোম", en: "Scene 1 • Home" },
    title: { bn: "হোম ড্যাশবোর্ড ও ফোকাস স্কোর", en: "Home Dashboard & Focus Score" },
    desc: {
      bn: "প্রতিদিন অ্যাপ খুললেই নাম ধরে শুভেচ্ছা, আজকের ফোকাস স্কোর, স্ট্রিক ও রুটিন প্রগ্রেস এক নজরে দেখতে পাবেন।",
      en: "Greeted by your name with today's live Focus Score, streak, and active routine progress."
    },
    render: (lang) => `
      <div class="anim-scene">
        <div class="as-header">
          <span>${lang === "bn" ? "শুভ সন্ধ্যা, Mostafizar" : "Good Evening, Mostafizar"}</span>
          <span class="as-pill">🔥 12d</span>
        </div>
        <div class="as-ring-wrap">
          <svg viewBox="0 0 160 160">
            <circle class="as-ring-bg" cx="80" cy="80" r="64"/>
            <circle class="as-ring-fg" cx="80" cy="80" r="64"/>
          </svg>
          <div class="as-ring-center">
            <strong>86</strong>
            <small>${lang === "bn" ? "ফোকাস স্কোর" : "Focus Score"}</small>
          </div>
        </div>
        <div class="as-grid-2">
          <div class="as-card"><small style="color:var(--text-sec)">${lang === "bn" ? "ফোকাস" : "Focused"}</small><br><strong>2h 40m</strong></div>
          <div class="as-card"><small style="color:var(--text-sec)">${lang === "bn" ? "ব্লকড" : "Blocked"}</small><br><strong style="color:var(--crimson)">14x</strong></div>
        </div>
        <div class="as-card" style="border-color:var(--teal);background:var(--teal-container)">
          ${lang === "bn" ? "✨ Morning Briefing আপনার নাম ধরে প্রতিদিন অনুপ্রেরণা দেবে।" : "✨ Daily Morning Briefing greets you by name."}
        </div>
      </div>`
  },
  {
    icon: "⏱️",
    badge: { bn: "দৃশ্য ২ • টাইমার", en: "Scene 2 • Focus Timer" },
    title: { bn: "Pomodoro ফোকাস টাইমার", en: "Pomodoro Focus Timer" },
    desc: {
      bn: "এক ক্লিকে ২৫ মিনিট বা নিজের মতো টাইমার চালু করুন — চলাকালীন Shield সব সোশ্যাল অ্যাপ বন্ধ রাখবে।",
      en: "Start a 25-min or custom focus sprint while Shield automatically silences distracting apps."
    },
    render: (lang) => `
      <div class="anim-scene">
        <div class="as-header">
          <span>${lang === "bn" ? "ডিপ ফোকাস সেশন" : "Deep Focus Session"}</span>
          <span class="as-pill blue">${lang === "bn" ? "SHIELD ON" : "SHIELD ON"}</span>
        </div>
        <div class="as-ring-wrap">
          <svg viewBox="0 0 160 160">
            <circle class="as-ring-bg" cx="80" cy="80" r="64"/>
            <circle class="as-ring-fg timer-ring" cx="80" cy="80" r="64"/>
          </svg>
          <div class="as-ring-center">
            <strong id="demoLiveClock">25:00</strong>
            <small>${lang === "bn" ? "চলছে..." : "Focusing..."}</small>
          </div>
        </div>
        <div class="as-wave"><span></span><span></span><span></span><span></span><span></span></div>
        <div class="as-card" style="text-align:center">
          ${lang === "bn" ? "🚫 Facebook, Instagram ও Reels টাইমার চলাকালীন লক" : "🚫 Social apps locked until timer ends"}
        </div>
      </div>`
  },
  {
    icon: "✅",
    badge: { bn: "দৃশ্য ৩ • টাস্ক", en: "Scene 3 • Tasks" },
    title: { bn: "টাস্ক, সাবটাস্ক ও প্রুফ সিস্টেম", en: "Tasks, Subtasks & Proof" },
    desc: {
      bn: "বাধ্যতামূলক কাজগুলো চেকলিস্ট আকারে সাজান এবং একের পর এক শেষ করে প্রগ্রেস পূরণ করুন।",
      en: "Check off mandatory tasks and subtasks with optional photo, note, or session proof."
    },
    render: (lang) => `
      <div class="anim-scene">
        <div class="as-header">
          <span>${lang === "bn" ? "আজকের কাজ" : "Today's Tasks"}</span>
          <span class="as-pill">${lang === "bn" ? "৩ / ৩" : "3 / 3"}</span>
        </div>
        <div class="as-task-row"><span class="as-check">✓</span><span>${lang === "bn" ? "অফিস ডিজাইন রিপোর্ট জমা" : "Finish office design report"}</span></div>
        <div class="as-task-row"><span class="as-check d2">✓</span><span>${lang === "bn" ? "৩০ মিনিট ইংরেজি প্র্যাকটিস" : "30 min English practice"}</span></div>
        <div class="as-task-row"><span class="as-check d3">✓</span><span>${lang === "bn" ? "বিকালে এক্সারসাইজ ও হাঁটা" : "Evening workout & walk"}</span></div>
        <div class="as-card" style="margin-top:auto;border-color:var(--emerald);background:rgba(16,185,129,0.14)">
          <strong style="color:#34D399">${lang === "bn" ? "🎉 দারুণ! সব বাধ্যতামূলক কাজ শেষ।" : "🎉 Awesome! All mandatory tasks done."}</strong>
        </div>
      </div>`
  },
  {
    icon: "⏰",
    badge: { bn: "দৃশ্য ৪ • রুটিন", en: "Scene 4 • Routine" },
    title: { bn: "ডেইলি রুটিন ও ভয়েস অ্যালার্ম", en: "Routine & Voice Alarms" },
    desc: {
      bn: "Sun–Sat বার বা নির্দিষ্ট তারিখ বেছে নিন — সময় হলে অ্যালার্ম বেজে আপনার নাম ধরে কথা বলে ডাকবে।",
      en: "Pick weekdays or a date — when it's time, your alarm chimes and speaks your name."
    },
    render: (lang) => `
      <div class="anim-scene">
        <div class="as-header">
          <span>${lang === "bn" ? "সকালের রুটিন" : "Morning Routine"}</span>
          <span class="as-pill amber">07:00 AM</span>
        </div>
        <div class="as-days-row">
          <span class="as-day-chip on">S</span><span class="as-day-chip on">M</span><span class="as-day-chip on">T</span><span class="as-day-chip on">W</span><span class="as-day-chip on">T</span><span class="as-day-chip">F</span><span class="as-day-chip on">S</span>
        </div>
        <div class="as-bell">🔔</div>
        <div class="as-wave"><span></span><span></span><span></span><span></span><span></span></div>
        <div class="as-card" style="border-color:var(--amber);text-align:center">
          ${lang === "bn" ? "“Mostafizar, এখন সকাল ৭টা — তোমার Study ব্লক শুরু করার সময়!”" : "“Mostafizar, it's 7:00 AM — time to start your Study block!”"}
        </div>
      </div>`
  },
  {
    icon: "🎯",
    badge: { bn: "দৃশ্য ৫ • AI Coach", en: "Scene 5 • AI Coach" },
    title: { bn: "কড়া হেডমাস্টার AI Coach", en: "Strict Headmaster AI Coach" },
    desc: {
      bn: "বাংলা, ইংরেজি বা বাংলিশে শুধু 'office shuru' লিখলেই একসাথে টাইমার, Shield ও ব্লকার চালু করে দেয়।",
      en: "Just type 'office shuru' in Banglish/English/Bangla to launch timer, Shield & app blocking together."
    },
    render: (lang) => `
      <div class="anim-scene">
        <div class="as-header">
          <span>🎯 AI Coach</span>
          <span class="as-pill amber">${lang === "bn" ? "কড়া মোড" : "STRICT"}</span>
        </div>
        <div class="as-bubble user">${lang === "bn" ? "office shuru — 25 min focus!" : "Start work — 25 min focus!"}</div>
        <div class="as-bubble ai">${lang === "bn" ? "শাবাশ Mostafizar! ফোন রাখো, এখনই সব ডিস্ট্র্যাকশন বন্ধ করে ২৫ মিনিটের ফোকাস শুরু করছি।" : "Great call, Mostafizar! Distractions are locked. Starting your 25-min focus sprint now."}</div>
        <div class="as-action-chip a1">✓ ${lang === "bn" ? "Focus Timer (25 min) চালু" : "Focus Timer (25 min) ON"}</div>
        <div class="as-action-chip a2">✓ ${lang === "bn" ? "App Shield চালু" : "App Shield ON"}</div>
        <div class="as-action-chip a3">✓ ${lang === "bn" ? "সব সোশ্যাল অ্যাপ ব্লক" : "All Social Apps Blocked"}</div>
      </div>`
  },
  {
    icon: "💬",
    badge: { bn: "দৃশ্য ৬ • AI Assistant", en: "Scene 6 • AI Assistant" },
    title: { bn: "স্মার্ট AI Assistant", en: "Outside-App AI Assistant" },
    desc: {
      bn: "WhatsApp/SMS ড্রাফট, YouTube-এ গান চালানো, অ্যালার্ম, ম্যাপস ও ছবি/স্ক্রিনশট পড়ার কাজ করে।",
      en: "Drafts messages, plays YouTube, sets alarms, searches Maps, and reads screenshots."
    },
    render: (lang) => `
      <div class="anim-scene">
        <div class="as-header">
          <span>🤖 AI Assistant</span>
          <span class="as-pill">${lang === "bn" ? "সহকারী" : "HELPER"}</span>
        </div>
        <div class="as-bubble user">${lang === "bn" ? "WhatsApp e boss ke likho ami 10 min late hobo" : "Draft a WhatsApp message saying I'll be 10 min late"}</div>
        <div class="as-bubble ai">${lang === "bn" ? "জি Mostafizar! মেসেজ তৈরি করেছি: “স্যার, রাস্তায় জ্যাম থাকার কারণে আমার পৌঁছাতে ১০ মিনিট দেরি হবে।”" : "Sure, Mostafizar! Draft ready: “Hi, I'm stuck in traffic and will be about 10 minutes late.”"}</div>
        <div class="as-action-chip a1">✓ ${lang === "bn" ? "WhatsApp প্রি-ফিল ওপেন" : "Open WhatsApp Pre-filled"}</div>
        <div class="as-action-chip a2">✓ ${lang === "bn" ? "YouTube, Maps ও Alarm সাপোর্ট" : "YouTube, Maps & Alarms Ready"}</div>
      </div>`
  },
  {
    icon: "🛡️",
    badge: { bn: "দৃশ্য ৭ • ব্লকার", en: "Scene 7 • App Blocker" },
    title: { bn: "অ্যাপ ব্লকার ও Ironclad লক", en: "App Blocker & Ironclad Lock" },
    desc: {
      bn: "সোশ্যাল মিডিয়ায় ঢুকতে গেলেই লাল Shield সতর্কবার্তা ও ভয়েস ওয়ার্নিং দিয়ে কাজে ফিরিয়ে আনে।",
      en: "Trying to open a blocked app triggers the Shield warning screen and voice reminder."
    },
    render: (lang) => `
      <div class="anim-scene">
        <div class="as-header">
          <span>🛡️ ${lang === "bn" ? "সতর্কবার্তা" : "BLOCKED"}</span>
          <span class="as-pill red">IRONCLAD</span>
        </div>
        <div class="as-shield-slam">
          <div class="as-shield-icon">🔒</div>
          <h4 style="margin:8px 0 4px;color:#FCA5A5">${lang === "bn" ? "Instagram এখন লক!" : "Instagram is Locked!"}</h4>
          <p style="margin:0;font-size:0.8rem;color:var(--text-sec)">${lang === "bn" ? "Mostafizar, আগে তোমার জরুরি কাজ শেষ করো।" : "Mostafizar, finish your priority task first."}</p>
        </div>
        <div class="as-card" style="margin-top:auto">
          <small style="color:var(--text-sec)">${lang === "bn" ? "আজকের সোশ্যাল লিমিট" : "Daily Social Limit"}</small>
          <div class="mini-bar"><span style="width:100%;background:var(--crimson)"></span></div>
          <small style="color:#F87171">30 / 30 min</small>
        </div>
      </div>`
  },
  {
    icon: "📈",
    badge: { bn: "দৃশ্য ৮ • রিপোর্ট", en: "Scene 8 • Reports" },
    title: { bn: "সাপ্তাহিক রিপোর্ট ও ৭টি থিম", en: "Reports & 7 Live Themes" },
    desc: {
      bn: "সপ্তাহের প্রতিদিনের ফোকাস সময়, ডেইলি লগ ও Google ব্যাকআপসহ ৭টি সুন্দর কালার থিম।",
      en: "Weekly focus analytics, daily reflection logs, Google cloud backup, and 7 app themes."
    },
    render: (lang) => `
      <div class="anim-scene">
        <div class="as-header">
          <span>${lang === "bn" ? "সাপ্তাহিক ফোকাস" : "Weekly Focus"}</span>
          <span class="as-pill">+28% ↑</span>
        </div>
        <div class="as-chart">
          <div class="as-bar-col"><div class="as-bar" style="height:42%;animation-delay:0.05s"></div><small>S</small></div>
          <div class="as-bar-col"><div class="as-bar" style="height:68%;animation-delay:0.12s"></div><small>M</small></div>
          <div class="as-bar-col"><div class="as-bar" style="height:55%;animation-delay:0.19s"></div><small>T</small></div>
          <div class="as-bar-col"><div class="as-bar" style="height:82%;animation-delay:0.26s"></div><small>W</small></div>
          <div class="as-bar-col"><div class="as-bar" style="height:74%;animation-delay:0.33s"></div><small>T</small></div>
          <div class="as-bar-col"><div class="as-bar" style="height:92%;animation-delay:0.4s"></div><small>F</small></div>
          <div class="as-bar-col"><div class="as-bar" style="height:86%;animation-delay:0.47s"></div><small>S</small></div>
        </div>
        <div class="as-card" style="text-align:center">
          ${lang === "bn" ? "☁️ Google Cloud Sync ও ৭টি কালার থিম সবসময় প্রস্তুত" : "☁️ Google Cloud Sync & 7 custom themes ready"}
        </div>
      </div>`
  }
];

function renderDemoPlaylist() {
  const playlist = document.getElementById("demoPlaylist");
  if (!playlist) return;
  playlist.innerHTML = DEMO_SCENES.map((s, idx) => `
    <button type="button" class="demo-scene-btn ${idx === demoIndex ? "active" : ""}" data-scene-idx="${idx}">
      <span class="ds-icon">${s.icon}</span>
      <span>${s.title[currentLang]}</span>
    </button>
  `).join("");
  playlist.querySelectorAll(".demo-scene-btn").forEach(btn => {
    btn.addEventListener("click", () => {
      renderDemoScene(Number(btn.dataset.sceneIdx), true);
    });
  });
}

function renderDemoScene(idx, resetProgress) {
  const screenEl = document.getElementById("demoScreen");
  if (!screenEl) return;
  demoIndex = (idx + DEMO_SCENES.length) % DEMO_SCENES.length;
  const scene = DEMO_SCENES[demoIndex];
  screenEl.innerHTML = scene.render(currentLang);
  document.getElementById("demoSceneBadge").textContent = scene.badge[currentLang];
  document.getElementById("demoSceneTitle").textContent = scene.title[currentLang];
  document.getElementById("demoSceneDesc").textContent = scene.desc[currentLang];
  document.getElementById("demoCounter").textContent = `${demoIndex + 1} / ${DEMO_SCENES.length}`;

  document.querySelectorAll("#demoPlaylist .demo-scene-btn").forEach((b, i) => {
    b.classList.toggle("active", i === demoIndex);
  });
  document.querySelectorAll(".demo-nav-bar .dnb-item").forEach(el => {
    const target = Number(el.dataset.dnb);
    const activeMap = [0, 1, 2, 2, 4, 4, 6, 0];
    el.classList.toggle("active", target === activeMap[demoIndex]);
  });

  if (resetProgress) {
    demoElapsed = 0;
    const fill = document.getElementById("demoProgressFill");
    if (fill) fill.style.width = "0%";
  }

  // Live ticking clock on Focus Timer scene
  clearInterval(demoTimerHandle);
  if (demoIndex === 1) {
    let sec = 25 * 60;
    demoTimerHandle = setInterval(() => {
      const clock = document.getElementById("demoLiveClock");
      if (!clock) { clearInterval(demoTimerHandle); return; }
      sec = Math.max(0, sec - 1);
      const m = String(Math.floor(sec / 60)).padStart(2, "0");
      const s = String(sec % 60).padStart(2, "0");
      clock.textContent = `${m}:${s}`;
    }, 1000);
  }
}

function startDemoLoop() {
  clearInterval(demoTickHandle);
  demoTickHandle = setInterval(() => {
    if (!demoPlaying) return;
    demoElapsed += 100;
    const pct = Math.min(100, (demoElapsed / DEMO_DURATION_MS) * 100);
    const fill = document.getElementById("demoProgressFill");
    if (fill) fill.style.width = `${pct}%`;
    if (demoElapsed >= DEMO_DURATION_MS) {
      renderDemoScene(demoIndex + 1, true);
    }
  }, 100);
}

function renderLightboxFrame() {
  const screen = currentLightboxList[currentLightboxIdx];
  if (!screen) return;
  const [title, desc] = screen[currentLang];
  const body = document.getElementById("lightboxBody");
  body.innerHTML = `<img src="${screen.file}" alt="${title}" id="lbImg" />`;
  const img = document.getElementById("lbImg");
  img.addEventListener("error", () => {
    body.innerHTML = `<div style="max-width:290px;aspect-ratio:9/19.5;margin:0 auto">${buildFallbackMarkup(screen)}</div>`;
  });
  document.getElementById("lightboxCounter").textContent = `${currentLightboxIdx + 1} / ${currentLightboxList.length}`;
  document.getElementById("lightboxTitle").textContent = `${screen.icon} ${title}`;
  document.getElementById("lightboxDesc").textContent = desc;
  const showNav = currentLightboxList.length > 1;
  document.getElementById("lbPrevBtn").style.visibility = showNav ? "visible" : "hidden";
  document.getElementById("lbNextBtn").style.visibility = showNav ? "visible" : "hidden";
}

function openLightbox(screenId) {
  currentLightboxList = currentFilter === "all" ? SCREENS : SCREENS.filter(s => s.cat === currentFilter);
  const idx = currentLightboxList.findIndex(s => s.id === screenId);
  if (idx === -1) return;
  currentLightboxIdx = idx;
  renderLightboxFrame();
  document.getElementById("lightboxModal").hidden = false;
}

function stepLightbox(delta) {
  if (!currentLightboxList.length) return;
  currentLightboxIdx = (currentLightboxIdx + delta + currentLightboxList.length) % currentLightboxList.length;
  renderLightboxFrame();
}

function openLegal(type) {
  const dict = I18N[currentLang];
  document.getElementById("legalTitle").textContent = type === "privacy" ? dict.privacyTitle : dict.termsTitle;
  const items = type === "privacy" ? dict.privacyBody : dict.termsBody;
  document.getElementById("legalBody").innerHTML = items.map(p => `<p>${p}</p>`).join("");
  document.getElementById("legalModal").hidden = false;
}

// Wire interactions
document.addEventListener("DOMContentLoaded", () => {
  renderThemeSwatches();
  applyLanguage(currentLang);
  startDemoLoop();

  // Demo controls
  document.getElementById("demoPrevBtn").addEventListener("click", () => renderDemoScene(demoIndex - 1, true));
  document.getElementById("demoNextBtn").addEventListener("click", () => renderDemoScene(demoIndex + 1, true));
  document.getElementById("demoPlayBtn").addEventListener("click", () => {
    demoPlaying = !demoPlaying;
    document.getElementById("demoPlayBtn").textContent = demoPlaying ? "⏸" : "▶";
  });

  // Language toggle
  document.getElementById("langToggle").addEventListener("click", () => {
    applyLanguage(currentLang === "bn" ? "en" : "bn");
  });

  // Mobile menu
  const menuBtn = document.getElementById("mobileMenuBtn");
  const mobileNav = document.getElementById("mobileNav");
  menuBtn.addEventListener("click", () => {
    const isHidden = mobileNav.hidden;
    mobileNav.hidden = !isHidden;
    menuBtn.setAttribute("aria-expanded", String(isHidden));
  });
  mobileNav.querySelectorAll("a").forEach(a => {
    a.addEventListener("click", () => {
      mobileNav.hidden = true;
      menuBtn.setAttribute("aria-expanded", "false");
    });
  });

  // Hero Real Screenshot Switcher
  const heroImg = document.getElementById("heroPreviewImg");
  const heroBadge = document.getElementById("heroLiveBadge");
  document.querySelectorAll(".hero-shot-switcher .shot-tab").forEach(tab => {
    tab.addEventListener("click", () => {
      const nextSrc = tab.dataset.shot;
      if (!heroImg || !nextSrc) return;
      document.querySelectorAll(".hero-shot-switcher .shot-tab").forEach(t => t.classList.remove("active"));
      tab.classList.add("active");
      heroImg.classList.add("fading");
      setTimeout(() => {
        heroImg.src = nextSrc;
        heroBadge.textContent = `🟢 ${tab.dataset.label}`;
        heroImg.classList.remove("fading");
      }, 140);
    });
  });

  // Screenshot filters
  document.querySelectorAll("#screenFilterTabs .filter-tab").forEach(tab => {
    tab.addEventListener("click", () => {
      currentFilter = tab.dataset.filter;
      document.querySelectorAll("#screenFilterTabs .filter-tab").forEach(t => t.classList.remove("active"));
      tab.classList.add("active");
      renderScreenshots();
    });
  });

  // Wire all APK download buttons & auto-sync live latest release from GitHub
  function applyReleaseToUi(info) {
    const cleanVer = String(info.version || CONFIG.version).replace(/^[vV]+/, "").trim() || CONFIG.version;
    const safeUrl = String(info.apkDownloadUrl || "").startsWith(`https://github.com/${CONFIG.githubRepo}/releases/`)
      ? info.apkDownloadUrl
      : CONFIG.apkDownloadUrl;
    const safeFile = String(info.apkFileName || CONFIG.apkFileName).replace(/[^a-zA-Z0-9._-]/g, "") || CONFIG.apkFileName;
    const sizeLabel = info.apkSizeLabel || CONFIG.apkSizeLabel;

    CONFIG.version = cleanVer;
    CONFIG.apkDownloadUrl = safeUrl;
    CONFIG.apkFileName = safeFile;
    CONFIG.apkSizeLabel = sizeLabel;

    I18N.bn.heroBtnDownload = `APK ডাউনলোড করুন (v${cleanVer})`;
    I18N.en.heroBtnDownload = `Download APK (v${cleanVer})`;
    I18N.bn.dlTitle = `Focus Master v${cleanVer} ডাউনলোড করুন`;
    I18N.en.dlTitle = `Download Focus Master v${cleanVer}`;
    I18N.bn.changelogTitle = `✨ v${cleanVer}-এ নতুন যা যুক্ত হয়েছে`;
    I18N.en.changelogTitle = `✨ What's New in v${cleanVer}`;
    I18N.bn.dlHelpBody = `১. ডাউনলোড করা <code>${safeFile}</code> ফাইলে ট্যাপ করুন। ২. ব্রাউজার বা ফাইল ম্যানেজার অনুমতি চাইলে <strong>"Allow from this source"</strong> অন করুন। ৩. <strong>Install</strong> চাপুন। ৪. Play Protect সতর্কবার্তা দিলে <strong>"More details → Install anyway"</strong> দিন (এটি এখনো Play Store-এ পাবলিশ করা হয়নি বলেই এই বার্তা দেখায়)।`;
    I18N.en.dlHelpBody = `1. Tap the downloaded <code>${safeFile}</code> file. 2. Enable <strong>"Allow from this source"</strong> if prompted. 3. Tap <strong>Install</strong>. 4. If Play Protect warns, tap <strong>"More details → Install anyway"</strong> (shown only because this app is distributed outside Play Store).`;

    ["headerDownloadBtn", "heroDownloadBtn", "directDownloadBtn"].forEach(id => {
      const btn = document.getElementById(id);
      if (!btn) return;
      btn.href = safeUrl;
      btn.setAttribute("rel", "noopener noreferrer");
      btn.setAttribute("download", safeFile);
    });

    const brandVer = document.getElementById("brandVersionBadge");
    if (brandVer) brandVer.textContent = `v${cleanVer}`;
    const heroBadge = document.getElementById("heroLiveBadge");
    if (heroBadge && heroBadge.textContent.includes("Live App")) {
      heroBadge.textContent = `🟢 Live App • v${cleanVer}`;
    }
    const verMeta = document.getElementById("dlVersionMeta");
    if (verMeta) verMeta.textContent = `📦 v${cleanVer}`;
    const sizeMeta = document.getElementById("dlSizeMeta");
    if (sizeMeta && sizeLabel) sizeMeta.textContent = `💾 ${sizeLabel}`;

    const heroLabel = document.querySelector('#heroDownloadBtn [data-i18n="heroBtnDownload"]');
    if (heroLabel) heroLabel.textContent = I18N[currentLang].heroBtnDownload;
    const dlTitleEl = document.querySelector('[data-i18n="dlTitle"]');
    if (dlTitleEl) dlTitleEl.textContent = I18N[currentLang].dlTitle;
    const chTitleEl = document.querySelector('[data-i18n="changelogTitle"]');
    if (chTitleEl) chTitleEl.textContent = I18N[currentLang].changelogTitle;
    const helpEl = document.querySelector('[data-i18n="dlHelpBody"]');
    if (helpEl) helpEl.innerHTML = I18N[currentLang].dlHelpBody;
  }

  async function autoSyncLatestRelease() {
    const cacheKey = "fm_latest_release_v1";
    try {
      const raw = sessionStorage.getItem(cacheKey);
      if (raw) {
        const cached = JSON.parse(raw);
        if (cached && Date.now() - cached.savedAt < 5 * 60 * 1000 && cached.info) {
          applyReleaseToUi(cached.info);
          return;
        }
      }
    } catch (_) {}

    try {
      const res = await fetch(`https://api.github.com/repos/${CONFIG.githubRepo}/releases/latest`, {
        headers: { Accept: "application/vnd.github+json" }
      });
      if (!res.ok) return;
      const data = await res.json();
      const assets = Array.isArray(data.assets) ? data.assets : [];
      const apkAsset = assets.find(a => String(a.name || "").toLowerCase().endsWith(".apk")) || assets[0];
      const permanentLatest = `https://github.com/${CONFIG.githubRepo}/releases/latest`;
      const downloadUrl = apkAsset?.browser_download_url || data.html_url || permanentLatest;
      const mb = apkAsset?.size ? `${(apkAsset.size / (1024 * 1024)).toFixed(1)} MB` : CONFIG.apkSizeLabel;
      const info = {
        version: String(data.tag_name || CONFIG.version).replace(/^[vV]+/, "").trim(),
        apkDownloadUrl: downloadUrl,
        apkFileName: apkAsset?.name || CONFIG.apkFileName,
        apkSizeLabel: mb
      };
      applyReleaseToUi(info);
      if (!apkAsset?.browser_download_url) {
        ["headerDownloadBtn", "heroDownloadBtn", "directDownloadBtn"].forEach(id => {
          document.getElementById(id)?.removeAttribute("download");
        });
      }
      try {
        sessionStorage.setItem(cacheKey, JSON.stringify({ savedAt: Date.now(), info }));
      } catch (_) {}
    } catch (_) {}
  }

  applyReleaseToUi(CONFIG);
  autoSyncLatestRelease();

  // Copy link
  document.getElementById("copySiteLinkBtn").addEventListener("click", async () => {
    try {
      await navigator.clipboard.writeText(CONFIG.websiteUrl);
    } catch (_) {
      const temp = document.createElement("input");
      temp.value = CONFIG.websiteUrl;
      document.body.appendChild(temp);
      temp.select();
      document.execCommand("copy");
      document.body.removeChild(temp);
    }
    showToast(I18N[currentLang].copiedToast);
  });

  // Lightbox controls & touch swipe
  const lightboxModal = document.getElementById("lightboxModal");
  document.getElementById("closeLightboxBtn").addEventListener("click", () => {
    lightboxModal.hidden = true;
  });
  document.getElementById("lbPrevBtn").addEventListener("click", () => stepLightbox(-1));
  document.getElementById("lbNextBtn").addEventListener("click", () => stepLightbox(1));
  lightboxModal.addEventListener("click", e => {
    if (e.target.id === "lightboxModal") e.currentTarget.hidden = true;
  });

  let touchStartX = 0;
  lightboxModal.addEventListener("touchstart", e => {
    touchStartX = e.changedTouches[0].screenX;
  }, { passive: true });
  lightboxModal.addEventListener("touchend", e => {
    const dx = e.changedTouches[0].screenX - touchStartX;
    if (Math.abs(dx) > 48) stepLightbox(dx < 0 ? 1 : -1);
  }, { passive: true });

  // Legal modals
  document.getElementById("openPrivacyBtn").addEventListener("click", () => openLegal("privacy"));
  document.getElementById("openTermsBtn").addEventListener("click", () => openLegal("terms"));
  document.getElementById("closeLegalBtn").addEventListener("click", () => {
    document.getElementById("legalModal").hidden = true;
  });
  document.getElementById("legalModal").addEventListener("click", e => {
    if (e.target.id === "legalModal") e.currentTarget.hidden = true;
  });

  document.addEventListener("keydown", e => {
    if (e.key === "Escape") {
      lightboxModal.hidden = true;
      document.getElementById("legalModal").hidden = true;
    } else if (!lightboxModal.hidden && e.key === "ArrowLeft") {
      stepLightbox(-1);
    } else if (!lightboxModal.hidden && e.key === "ArrowRight") {
      stepLightbox(1);
    }
  });

  // Active navigation highlight (click + scroll-spy)
  const navAnchors = Array.from(document.querySelectorAll('.nav-links a[href^="#"], .mobile-nav a[href^="#"]'));
  const navSectionIds = Array.from(
    new Set(
      navAnchors
        .map(a => a.getAttribute("href").slice(1))
        .filter(id => id && document.getElementById(id))
    )
  );
  let activeNavId = "";
  let navClickLockUntil = 0;

  function setActiveNav(id) {
    if (id === activeNavId) return;
    activeNavId = id;
    navAnchors.forEach(a => {
      const isActive = Boolean(id) && a.getAttribute("href") === `#${id}`;
      a.classList.toggle("active", isActive);
      if (isActive) {
        a.setAttribute("aria-current", "page");
      } else {
        a.removeAttribute("aria-current");
      }
    });
  }

  function updateActiveNavFromScroll() {
    if (Date.now() < navClickLockUntil) return;
    const headerHeight = document.querySelector(".site-header")?.offsetHeight || 68;
    const scrollPos = window.scrollY + headerHeight + 90;

    // Bottom-of-page safeguard so the last section (Developer) reliably activates
    const atBottom = window.innerHeight + window.scrollY >= document.documentElement.scrollHeight - 40;
    if (atBottom && navSectionIds.length) {
      setActiveNav(navSectionIds[navSectionIds.length - 1]);
      return;
    }

    let current = "";
    let bestTop = -Infinity;
    navSectionIds.forEach(id => {
      const sec = document.getElementById(id);
      if (!sec) return;
      const top = sec.offsetTop;
      if (top <= scrollPos && top > bestTop) {
        bestTop = top;
        current = id;
      }
    });
    setActiveNav(current);
  }

  navAnchors.forEach(a => {
    a.addEventListener("click", () => {
      const id = a.getAttribute("href").slice(1);
      if (!id || !document.getElementById(id)) return;
      setActiveNav(id);
      navClickLockUntil = Date.now() + 900;
    });
  });

  window.addEventListener("scroll", updateActiveNavFromScroll, { passive: true });
  window.addEventListener("hashchange", () => {
    const id = location.hash.replace("#", "");
    if (navSectionIds.includes(id)) setActiveNav(id);
  });
  updateActiveNavFromScroll();

  // Back to Top floating button
  const topBtn = document.getElementById("backToTopBtn");
  window.addEventListener("scroll", () => {
    topBtn.hidden = window.scrollY < 480;
  }, { passive: true });
  topBtn.addEventListener("click", () => {
    setActiveNav("");
    navClickLockUntil = Date.now() + 700;
    window.scrollTo({ top: 0, behavior: "smooth" });
  });

  // Subtle scroll reveal with safe fallback
  const revealTargets = document.querySelectorAll(".section .section-head, .mode-card, .feature-card, .download-card, .dev-card");
  if ("IntersectionObserver" in window) {
    revealTargets.forEach(el => el.classList.add("reveal"));
    const io = new IntersectionObserver((entries) => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          entry.target.classList.add("in-view");
          io.unobserve(entry.target);
        }
      });
    }, { threshold: 0.1 });
    revealTargets.forEach(el => io.observe(el));
  }
});
