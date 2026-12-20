/* Focus Master Official Website Config
   Edit apkDownloadUrl once you upload your APK to GitHub Releases or Google Drive! */
const CONFIG = {
  version: "2.3.0",
  build: 5,
  websiteUrl: "https://focusmaster.vercel.app",
  // Example: "https://github.com/<username>/focus-master/releases/latest/download/FocusMaster-v2.3.0.apk"
  apkDownloadUrl: "",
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
    navFeatures: "ফিচার",
    navScreens: "স্ক্রিনশট",
    navGuide: "ব্যবহারবিধি",
    navAi: "AI ও ভয়েস",
    navDownload: "ডাউনলোড",
    navDev: "ডেভেলপার",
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
    mockHint: "উপরের মোড বাটনে ক্লিক করে রিং-কালার প্রিভিউ দেখুন",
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
    screenTag: "অ্যাপ গ্যালারি",
    screenTitle: "অ্যাপের প্রতিটি পেজ দেখে নিন",
    screenSub: "যে কোনো স্ক্রিনশটে ক্লিক করে বড় করে দেখুন। রিয়েল স্ক্রিনশট <code>screenshots/</code> ফোল্ডারে রাখলে স্বয়ংক্রিয়ভাবে এখানে দেখাবে।",
    filterAll: "সব পেজ",
    filterCore: "হোম ও ফোকাস",
    filterPlan: "টাস্ক ও রুটিন",
    filterAi: "AI ও ব্লকার",
    filterMore: "রিপোর্ট ও সেটিংস",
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
    dlHelpBody: "১. ডাউনলোড করা <code>FocusMaster.apk</code> ফাইলে ট্যাপ করুন। ২. ব্রাউজার বা ফাইল ম্যানেজার অনুমতি চাইলে <strong>\"Allow from this source\"</strong> অন করুন। ৩. <strong>Install</strong> চাপুন। ৪. Play Protect সতর্কবার্তা দিলে <strong>\"More details → Install anyway\"</strong> দিন (এটি এখনো Play Store-এ পাবলিশ করা হয়নি বলেই এই বার্তা দেখায়)।",
    devTag: "ডেভেলপার ও যোগাযোগ",
    devBio: "Focus Master-এর নির্মাতা ও ডিজাইনার। কোনো প্রশ্ন, মতামত বা নতুন ফিচার রিকোয়েস্ট থাকলে নিচের যে কোনো মাধ্যমে সরাসরি যোগাযোগ করুন।",
    footerPrivacy: "Privacy Policy",
    footerTerms: "Terms of Use",
    copiedToast: "ওয়েবসাইট লিংক কপি হয়েছে: focusmaster.vercel.app",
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
      "৩. অফিসিয়াল আপডেট ও নিরাপদ APK পেতে কেবল focusmaster.vercel.app বা ডেভেলপারের অফিসিয়াল লিংক ব্যবহার করুন।",
      "৪. যোগাযোগ: Mostafizar Rahman (Telegram / WhatsApp / Linktree)।"
    ]
  },
  en: {
    navFeatures: "Features",
    navScreens: "Screenshots",
    navGuide: "How to Use",
    navAi: "AI & Voice",
    navDownload: "Download",
    navDev: "Developer",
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
    mockHint: "Tap the mode buttons above to preview the ring accent",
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
    screenTag: "App Gallery",
    screenTitle: "Explore Every Screen of Focus Master",
    screenSub: "Click any screen to zoom in. Drop real screenshots inside <code>screenshots/</code> to show them automatically.",
    filterAll: "All Pages",
    filterCore: "Home & Focus",
    filterPlan: "Tasks & Routine",
    filterAi: "AI & Blocker",
    filterMore: "Reports & Settings",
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
    dlHelpBody: "1. Tap the downloaded <code>FocusMaster.apk</code> file. 2. Enable <strong>\"Allow from this source\"</strong> if prompted. 3. Tap <strong>Install</strong>. 4. If Play Protect warns, tap <strong>\"More details → Install anyway\"</strong> (shown only because this app is distributed outside Play Store).",
    devTag: "Developer & Contact",
    devBio: "Creator and designer of Focus Master. Reach out directly on Telegram, WhatsApp, or Linktree for feedback, support, or feature ideas.",
    footerPrivacy: "Privacy Policy",
    footerTerms: "Terms of Use",
    copiedToast: "Website link copied: focusmaster.vercel.app",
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
      "3. Download updates only from focusmaster.vercel.app or the developer's official channels.",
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
  { id: "home", file: "screenshots/home.png", cat: "core", icon: "🏠", accent: "#14B8A6", bn: ["হোম ড্যাশবোর্ড", "আজকের ফোকাস স্কোর, স্ট্রিক, রুটিন প্রগ্রেস, Morning Motivation ও এক ক্লিকে ফোকাস শুরু।"], en: ["Home Dashboard", "Daily Focus Score, streak, active routine progress, Morning Motivation & quick start."] },
  { id: "timer", file: "screenshots/timer.png", cat: "core", icon: "⏱️", accent: "#3B82F6", bn: ["ফোকাস টাইমার", "কাস্টম মিনিট, ব্রেক টাইমার ও অটো-Shield গার্ড চালু রেখে গভীর মনোযোগে কাজ করুন।"], en: ["Focus Timer", "Deep focus countdown with break modes and optional automatic Shield protection."] },
  { id: "tasks", file: "screenshots/tasks.png", cat: "plan", icon: "📋", accent: "#10B981", bn: ["টাস্ক ও প্রুফ ম্যানেজার", "বাধ্যতামূলক কাজ, ডেডলাইন, সাবটাস্ক চেকলিস্ট ও কাজ শেষের প্রুফ সিস্টেম।"], en: ["Tasks & Proof Manager", "Manage mandatory tasks, deadlines, subtask checklists, and completion proofs."] },
  { id: "routine", file: "screenshots/routine.png", cat: "plan", icon: "🗓️", accent: "#F59E0B", bn: ["ডেইলি রুটিন ও অ্যালার্ম", "Sun–Sat বার বা নির্দিষ্ট তারিখ সিলেক্ট করে রুটিন ব্লক ও ভয়েস অ্যালার্ম সেট করুন।"], en: ["Daily Routine & Alarms", "High-contrast weekday selector or specific date scheduling with voice alarms."] },
  { id: "coach", file: "screenshots/coach.png", cat: "ai", icon: "🎯", accent: "#F59E0B", bn: ["AI Coach (হেডমাস্টার)", "বাংলা/ইংরেজি/বাংলিশ কমান্ডে টাস্ক, রুটিন, টাইমার ও ব্লকার কন্ট্রোল করুন।"], en: ["AI Coach (Headmaster)", "Control tasks, routines, timer, and app limits using Bangla/English/Banglish."] },
  { id: "assistant", file: "screenshots/assistant.png", cat: "ai", icon: "💬", accent: "#14B8A6", bn: ["AI Assistant", "WhatsApp/SMS/Email ড্রাফট, YouTube প্লে, অ্যালার্ম, ম্যাপস ও স্ক্রিনশট রিডিং।"], en: ["AI Assistant", "Draft messages, play YouTube, set phone alarms, open Maps & read screenshots."] },
  { id: "blocker", file: "screenshots/blocker.png", cat: "ai", icon: "🛡️", accent: "#EF4444", bn: ["অ্যাপ ব্লকার ও Ironclad", "যেকোনো অ্যাপ ব্লক করুন, ডেইলি লিমিট বসান বা নির্ধারিত সময়ের Ironclad লক চালু করুন।"], en: ["App Blocker & Ironclad", "Block apps, set daily usage limits, or trigger timed Ironclad lock."] },
  { id: "reports", file: "screenshots/reports.png", cat: "more", icon: "📈", accent: "#3B82F6", bn: ["রিপোর্ট ও ডেইলি লগ", "অ্যাপ ব্যবহারের সময়, ফোকাস ইতিহাস ও প্রতিদিনের আত্ম-মূল্যায়ন।"], en: ["Reports & Daily Logs", "App usage analytics, focus history, and daily self-reflection logs."] },
  { id: "settings", file: "screenshots/settings.png", cat: "more", icon: "⚙️", accent: "#5EEAD4", bn: ["সেটিংস, ভয়েস ও থিম", "নাম/ডাকনাম, ভয়েস স্টাইল, ৭টি থিম, Help গাইড, Google ব্যাকআপ ও About।"], en: ["Settings, Voice & Themes", "Nickname, voice controls, 7 themes, interactive guide, backup & developer info."] }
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
}

function openLightbox(screenId) {
  const screen = SCREENS.find(s => s.id === screenId);
  if (!screen) return;
  const [title, desc] = screen[currentLang];
  const body = document.getElementById("lightboxBody");
  body.innerHTML = `<img src="${screen.file}" alt="${title}" id="lbImg" />`;
  const img = document.getElementById("lbImg");
  img.addEventListener("error", () => {
    body.innerHTML = `<div style="max-width:290px;aspect-ratio:9/17;margin:0 auto">${buildFallbackMarkup(screen)}</div>`;
  });
  document.getElementById("lightboxTitle").textContent = `${screen.icon} ${title}`;
  document.getElementById("lightboxDesc").textContent = desc;
  document.getElementById("lightboxModal").hidden = false;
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

  // Interactive Discipline Mode Ring Preview
  document.querySelectorAll(".mode-dot-btn").forEach(btn => {
    btn.addEventListener("click", () => {
      const mode = DISCIPLINE_MODES[btn.dataset.mode];
      if (!mode) return;
      document.querySelectorAll(".mode-dot-btn").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      document.getElementById("heroModeRing").style.borderColor = mode.color;
      const pill = document.getElementById("heroModePill");
      pill.textContent = mode.label;
      pill.style.background = mode.color;
      pill.style.color = btn.dataset.mode === "DEEP_FOCUS" ? "#111" : "#fff";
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

  // Download button
  const directBtn = document.getElementById("directDownloadBtn");
  if (CONFIG.apkDownloadUrl) {
    directBtn.href = CONFIG.apkDownloadUrl;
    directBtn.setAttribute("target", "_blank");
    directBtn.setAttribute("rel", "noopener noreferrer");
  } else {
    directBtn.addEventListener("click", e => {
      e.preventDefault();
      showToast(I18N[currentLang].apkNotReadyToast);
    });
  }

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

  // Modals
  document.getElementById("closeLightboxBtn").addEventListener("click", () => {
    document.getElementById("lightboxModal").hidden = true;
  });
  document.getElementById("lightboxModal").addEventListener("click", e => {
    if (e.target.id === "lightboxModal") e.currentTarget.hidden = true;
  });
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
      document.getElementById("lightboxModal").hidden = true;
      document.getElementById("legalModal").hidden = true;
    }
  });
});
