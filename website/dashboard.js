import { initializeApp } from "https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js";
import {
  getAuth,
  getRedirectResult,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signInWithRedirect,
  signOut
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js";
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getFirestore,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js";

// Synced with Focus Master Android app (firebase_applet_config.xml)
const FIREBASE_CONFIG = {
  apiKey: "AIzaSyBrzlit4KuL3K1LFi94V0rJwZVZ8PofYuI",
  authDomain: "gen-lang-client-0921270206.firebaseapp.com",
  projectId: "gen-lang-client-0921270206",
  storageBucket: "gen-lang-client-0921270206.firebasestorage.app",
  messagingSenderId: "454634887157"
};

// CRITICAL: Android app uses this named Firestore database, not "(default)".
const FIRESTORE_DATABASE_ID =
  "ai-studio-android-focuscom-1a223ea6-d787-4600-8bc6-f29f1fbd3cdd";

const PBKDF2_ITERATIONS = 100_000;
const LINK_COLLECTION = "linked_devices";
const SESSION_STORE_KEY = "fm_linked_pc_session";

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DATABASE_ID);
const provider = new GoogleAuthProvider();
provider.setCustomParameters({ prompt: "select_account" });

const DASH_I18N = {
  bn: {
    liveBadge: "WEB",
    backHome: "← হোম",
    syncNow: "↻ সিঙ্ক",
    logOut: "লগআউট",
    loading: "সংযোগ পরীক্ষা করা হচ্ছে...",
    authTag: "WhatsApp-Style Full Access",
    authTitle: "Focus Master Web",
    authDesc: "সব টাস্ক, রুটিন, টাইমার ও সেটিংস সরাসরি PC থেকে চালান।",
    pairTitle: "Secret Code দিয়ে ঢুকুন",
    pairDesc: "ফোনের Settings → Secret Code থেকে কোডটি এনে এখানে বসান।",
    pairConnectBtn: "ঢুকুন",
    scanQrBtn: "QR স্ক্যান",
    orDivider: "অথবা Secret Code দিন",
    signInBtn: "Gmail দিয়ে লগইন করুন",
    authPrivacy: "Settings → Secret Code থেকে কোড এনে এখানে দিন।",
    kpiScore: "ফোকাস স্কোর",
    kpiTasks: "বাকি টাস্ক",
    kpiFocusGoal: "দৈনিক ফোকাস",
    kpiBlocked: "ব্লকড অ্যাপস",
    timerStart: "▶ শুরু করুন",
    timerPause: "⏸ পজ",
    timerResume: "▶ চালান",
    timerSkipBreak: "ব্রেক স্কিপ",
    timerEnd: "■ শেষ করুন",
    emptySyncHint:
      "এখনো কোনো ডেটা পাওয়া যায়নি। মোবাইল অ্যাপে Backup Now চাপুন অথবা এখানে থেকেই নতুন টাস্ক ও রুটিন তৈরি করুন!",
    tabHome: "হোম",
    tabTasks: "টাস্ক",
    tabFocus: "ফোকাস",
    tabRoutine: "রুটিন",
    tabBlocker: "ব্লকার",
    tabReports: "রিপোর্ট",
    tabHub: "পার্সোনাল",
    tabSettings: "সেটিংস",
    hubWallet: "ওয়ালেট",
    hubClients: "ক্লায়েন্ট",
    hubNotes: "নোটস",
    hubEvents: "ইভেন্ট",
    hubExport: "⬇ এক্সপোর্ট",
    hubAddWalletTitle: "নতুন লেনদেন যোগ করুন",
    hubAddClientTitle: "নতুন ক্লায়েন্ট যোগ করুন",
    hubAddNoteTitle: "নতুন নোট লিখুন",
    hubAddEventTitle: "নতুন ইভেন্ট যোগ করুন",
    quickStartFocus: "▶ ফোকাস শুরু",
    quickAddTask: "+ নতুন টাস্ক",
    progFocusLabel: "দৈনিক ফোকাস গোল",
    progTasksLabel: "আজকের টাস্ক অগ্রগতি",
    progSocialLabel: "সোশ্যাল মিডিয়া ব্যবহার",
    homeTopTasksTitle: "প্রধান টাস্ক",
    homeRoutineTitle: "আজকের রুটিন",
    seeAll: "সব দেখুন →",
    focusSubReady: "মনোযোগে কাজ করুন",
    focusSubFocusing: "ডিপ ফোকাস চলছে...",
    focusSubPaused: "বিরতিতে আছে",
    focusSubBreak: "হালকা ব্রেক নিন",
    focusSourceWeb: "সেশন শেষ হলে এখানে স্বয়ংক্রিয়ভাবে সেভ হবে।",
    weeklyChartTitle: "গত ৭ দিনের ফোকাস বনাম সোশ্যাল",
    addTaskTitle: "নতুন টাস্ক যোগ করুন",
    taskPlaceholder: "টাস্কের নাম লিখুন...",
    taskDescPlaceholder: "বিবরণ (ঐচ্ছিক)...",
    mandatoryLabel: "Required",
    addBtn: "+ যোগ করুন",
    filterAll: "সব",
    filterLeft: "বাকি",
    filterReq: "Required",
    filterDone: "সম্পন্ন",
    searchPlaceholder: "টাস্ক খুঁজুন...",
    addRoutineTitle: "নতুন রুটিন ব্লক যোগ করুন",
    routinePlaceholder: "রুটিনের নাম লিখুন...",
    startTime: "শুরু",
    endTime: "শেষ",
    globalLimitTitle: "দৈনিক সোশ্যাল মিডিয়া লিমিট",
    limitMinutesHint: "মিনিট/দিন (০ = কোনো লিমিট নেই)",
    saveBtn: "সেভ করুন",
    saveLogTitle: "আজকের ডেইলি রিপোর্ট লিখুন / আপডেট করুন",
    logCompletedPlaceholder: "আজ কী সম্পন্ন করেছেন...",
    logFailedPlaceholder: "কী বাকি থাকল...",
    logImprovePlaceholder: "আগামীকাল কীভাবে উন্নতি করবেন...",
    focusMinLabel: "Focus (m)",
    socialMinLabel: "Social (m)",
    saveLogBtn: "রিপোর্ট সেভ করুন",
    dailyLogsHeading: "ডেইলি লগ ও ফোকাস স্কোর",
    sessionsHeading: "সাম্প্রতিক ফোকাস সেশন",
    settingsControlTitle: "রিমোট অ্যাপ সেটিংস (মোবাইলে সাথে সাথে আপডেট হবে)",
    setTheme: "কালার থিম",
    setLanguage: "অ্যাপের ভাষা",
    setDiscipline: "ডিসিপ্লিন মোড",
    setFocusGoal: "দৈনিক ফোকাস গোল (মিনিট)",
    setSocialLimit: "সোশ্যাল লিমিট (মিনিট/দিন)",
    setBlockHours: "ব্লকিং সময় (শুরু – শেষ ঘণ্টা)",
    setBlockSchedule: "ব্লকিং সিডিউল চালু",
    setQuietHours: "Quiet Hours চালু",
    setTtsEnabled: "ভয়েস কোচ / TTS চালু",
    setAutoGuard: "ফোকাসে অটো শিল্ড চালু",
    setKeepScreen: "ফোকাসে স্ক্রিন অন রাখুন",
    setProtectEssential: "WhatsApp ও জরুরি মেসেজ সুরক্ষা",
    saveSettingsBtn: "সব সেটিংস মোবাইলে পাঠান ও সেভ করুন",
    editTaskHeading: "টাস্ক এডিট করুন",
    qrModalTitle: "QR কোড স্ক্যান করুন",
    qrModalHint: "মোবাইল অ্যাপে দেখানো Focus Master QR কোডটি ক্যামেরার সামনে ধরুন।",
    cancel: "বাতিল",
    noTasks: "কোনো টাস্ক পাওয়া যায়নি।",
    noRoutine: "কোনো রুটিন ব্লক নেই।",
    noLogs: "কোনো ডেইলি লগ এখনো নেই।",
    noSessions: "কোনো ফোকাস সেশন এখনো নেই।",
    noBlocked: "কোনো ব্লকড অ্যাপ এখনো সিঙ্ক হয়নি।",
    cmdSent: "মোবাইলে আপডেট পাঠানো হয়েছে!",
    savedCloud: "ক্লাউডে সেভ হয়েছে!",
    sessionClosedRemote: "মোবাইল থেকে সেশনটি লগআউট করা হয়েছে।",
    loggedOut: "সেশন বন্ধ ও লগআউট সম্পন্ন।",
    invalidCode: "সঠিক ১০-অক্ষরের Secret Code দিন (যেমন: XXXX-XXXX-XX)।",
    notFound: "এই Secret Code-টি পাওয়া যায়নি বা লগআউট হয়ে গেছে। ফোনের Settings → Secret Code থেকে নতুন কোড নিন।",
    decryptFail: "সেশন ডিক্রিপ্ট করা যায়নি। কোডটি আবার যাচাই করুন।",
    qrUnsupported: "এই ব্রাউজারে ওয়েবক্যাম QR স্ক্যানার নেই। মোবাইলের ক্যামেরা দিয়ে QR স্ক্যান করুন অথবা ১০-অক্ষরের কোডটি লিখুন।",
    qrPermissionDenied: "ক্যামেরা অনুমতি পাওয়া যায়নি। দয়া করে কোডটি লিখুন।",
    qrScanning: "ক্যামেরা চালু আছে... QR কোড খুঁজছে",
    timerLinkHint: "ফোনের লাইভ টাইমার দূর থেকে চালাতে Settings → Secret Code দিয়ে যুক্ত হোন।"
  },
  en: {
    liveBadge: "WEB",
    backHome: "← Home",
    syncNow: "↻ Sync",
    logOut: "Log Out",
    loading: "Checking connection...",
    authTag: "WhatsApp-Style Full Access",
    authTitle: "Focus Master Web",
    authDesc: "Control your tasks, routines, timer & settings right from PC.",
    pairTitle: "Enter Secret Code",
    pairDesc: "Copy the code from Settings → Secret Code on your phone.",
    pairConnectBtn: "Open",
    scanQrBtn: "Scan QR",
    orDivider: "Or enter Secret Code",
    signInBtn: "Sign in with Gmail",
    authPrivacy: "Copy the code from Settings → Secret Code and paste it here.",
    kpiScore: "Focus Score",
    kpiTasks: "Tasks Left",
    kpiFocusGoal: "Daily Focus",
    kpiBlocked: "Blocked Apps",
    timerStart: "▶ Start",
    timerPause: "⏸ Pause",
    timerResume: "▶ Resume",
    timerSkipBreak: "Skip Break",
    timerEnd: "■ End",
    emptySyncHint:
      "No data synced yet. Tap Backup Now in the Android app or create tasks and routines right here!",
    tabHome: "Home",
    tabTasks: "Tasks",
    tabFocus: "Focus",
    tabRoutine: "Routine",
    tabBlocker: "Blocker",
    tabReports: "Reports",
    tabHub: "Hub",
    tabSettings: "Settings",
    hubWallet: "Wallet",
    hubClients: "Clients",
    hubNotes: "Notes",
    hubEvents: "Events",
    hubExport: "⬇ Export",
    hubAddWalletTitle: "Add Wallet Entry",
    hubAddClientTitle: "Add Client",
    hubAddNoteTitle: "Add Note",
    hubAddEventTitle: "Add Event",
    quickStartFocus: "▶ Start Focus",
    quickAddTask: "+ New Task",
    progFocusLabel: "Daily Focus Goal",
    progTasksLabel: "Today's Task Progress",
    progSocialLabel: "Social Media Usage",
    homeTopTasksTitle: "Priority Tasks",
    homeRoutineTitle: "Today's Routine",
    seeAll: "See All →",
    focusSubReady: "Stay locked in",
    focusSubFocusing: "Deep focus active...",
    focusSubPaused: "Session paused",
    focusSubBreak: "Take a short break",
    focusSourceWeb: "Completed sessions save automatically.",
    weeklyChartTitle: "7-Day Focus vs Social",
    addTaskTitle: "Add New Task",
    taskPlaceholder: "Enter task title...",
    taskDescPlaceholder: "Description (optional)...",
    mandatoryLabel: "Required",
    addBtn: "+ Add",
    filterAll: "All",
    filterLeft: "Left",
    filterReq: "Required",
    filterDone: "Done",
    searchPlaceholder: "Search tasks...",
    addRoutineTitle: "Add Routine Block",
    routinePlaceholder: "Enter routine title...",
    startTime: "Start",
    endTime: "End",
    globalLimitTitle: "Daily Social Media Limit",
    limitMinutesHint: "min/day (0 = unlimited)",
    saveBtn: "Save",
    saveLogTitle: "Write / Update Today's Daily Report",
    logCompletedPlaceholder: "What you completed today...",
    logFailedPlaceholder: "What was missed...",
    logImprovePlaceholder: "How to improve tomorrow...",
    focusMinLabel: "Focus (m)",
    socialMinLabel: "Social (m)",
    saveLogBtn: "Save Report",
    dailyLogsHeading: "Daily Logs & Focus Score",
    sessionsHeading: "Recent Focus Sessions",
    settingsControlTitle: "Remote App Settings (syncs live to phone)",
    setTheme: "Color Theme",
    setLanguage: "App Language",
    setDiscipline: "Discipline Mode",
    setFocusGoal: "Daily Focus Goal (min)",
    setSocialLimit: "Social Limit (min/day)",
    setBlockHours: "Blocking Hours (start – end)",
    setBlockSchedule: "Blocking Schedule Enabled",
    setQuietHours: "Quiet Hours Enabled",
    setTtsEnabled: "Voice Coach / TTS Enabled",
    setAutoGuard: "Auto-start Shield on Focus",
    setKeepScreen: "Keep Screen On during Focus",
    setProtectEssential: "Protect WhatsApp & Urgent Messaging",
    saveSettingsBtn: "Save & Sync Settings to Phone",
    editTaskHeading: "Edit Task",
    qrModalTitle: "Scan QR Code",
    qrModalHint: "Hold the Focus Master QR code from your phone in front of the camera.",
    cancel: "Cancel",
    noTasks: "No tasks found.",
    noRoutine: "No routine blocks yet.",
    noLogs: "No daily logs yet.",
    noSessions: "No focus sessions yet.",
    noBlocked: "No blocked apps synced yet.",
    cmdSent: "Synced to mobile!",
    savedCloud: "Saved to cloud!",
    sessionClosedRemote: "Session logged out from your phone.",
    loggedOut: "Session closed and logged out.",
    invalidCode: "Enter a valid 10-character Secret Code (e.g. XXXX-XXXX-XX).",
    notFound: "Secret Code not found or logged out. Get a new code from Settings → Secret Code on your phone.",
    decryptFail: "Could not decrypt session. Double-check the Secret Code.",
    qrUnsupported: "Built-in webcam QR scanning is unavailable here. Scan with your phone camera or enter the 10-character key.",
    qrPermissionDenied: "Camera permission denied. Type the key instead.",
    qrScanning: "Camera active... scanning QR code",
    timerLinkHint: "Connect using Settings → Secret Code to remotely start or pause the phone timer."
  }
};

let lang = localStorage.getItem("fm_lang") || "bn";
let currentTheme = localStorage.getItem("fm_theme") || "MIDNIGHT_COMMANDER";
let currentUser = null;
let linkedCtx = null; // { sessionId, code, aesKey, lastSeq, unsub, deviceLabel }
let isLinking = false;
let taskFilter = "all";
let taskSearch = "";
let editingTask = null;
let unsubscribers = [];
let toastHandle = null;
let qrStream = null;
let qrScanRaf = 0;

const state = {
  displayName: "Focus User",
  focusScore: 0,
  streakDays: 0,
  todayFocusMinutes: 0,
  todaySocialMinutes: 0,
  isMonitorRunning: false,
  timer: null,
  tasks: [],
  routines: [],
  logs: [],
  sessions: [],
  blocked: [],
  settings: null,
  hub: { finance: [], clients: [], notes: [], habits: [], events: [] },
  hubCreatedAt: null
};

let activeHubTab = "wallet";
let hubClientFilter = "all";
let hubNoteSearch = "";

const DAYS_SHORT = ["S", "M", "T", "W", "T", "F", "S"];

function t(key) {
  return DASH_I18N[lang]?.[key] ?? DASH_I18N.en[key] ?? key;
}

function el(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined && text !== null) node.textContent = String(text);
  return node;
}

function showToast(msg) {
  const node = document.getElementById("dashToast");
  if (!node) return;
  node.textContent = msg;
  node.hidden = false;
  clearTimeout(toastHandle);
  toastHandle = setTimeout(() => { node.hidden = true; }, 2800);
}

function showPairError(msg) {
  const box = document.getElementById("pairErrorBox");
  if (!box) return;
  box.textContent = msg || "";
  box.hidden = !msg;
}

function pad2(n) {
  return String(Math.max(0, Number(n) || 0)).padStart(2, "0");
}

function formatHourMin(h, m) {
  const hh = Number(h) || 0;
  const ampm = hh >= 12 ? "PM" : "AM";
  const h12 = hh % 12 || 12;
  return `${h12}:${pad2(m)} ${ampm}`;
}

function formatMmSs(totalSec) {
  const s = Math.max(0, Math.floor(Number(totalSec) || 0));
  return `${pad2(Math.floor(s / 60))}:${pad2(s % 60)}`;
}

function todayDateKey() {
  const d = new Date();
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
}

function detectBrowserLabel() {
  const ua = navigator.userAgent || "";
  const browser = ua.includes("Edg") ? "Edge"
    : ua.includes("Chrome") ? "Chrome"
    : ua.includes("Firefox") ? "Firefox"
    : ua.includes("Safari") ? "Safari"
    : "Browser";
  const os = ua.includes("Win") ? "Windows"
    : ua.includes("Mac") ? "macOS"
    : ua.includes("Linux") ? "Linux"
    : ua.includes("Android") ? "Android"
    : ua.includes("iPhone") || ua.includes("iPad") ? "iOS"
    : "PC";
  return `${browser} • ${os}`;
}

function normalizeCode(raw) {
  return String(raw || "").toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 10);
}

function formatCode(raw) {
  const clean = normalizeCode(raw);
  if (clean.length <= 4) return clean;
  if (clean.length <= 8) return `${clean.slice(0, 4)}-${clean.slice(4)}`;
  return `${clean.slice(0, 4)}-${clean.slice(4, 8)}-${clean.slice(8, 10)}`;
}

function extractCode(raw) {
  const str = String(raw || "").trim();
  const m = str.match(/[#?&](?:link|pair)=([A-Za-z0-9\-]+)/i);
  return normalizeCode(m ? m[1] : str);
}

function getHashLinkCode() {
  const m = (window.location.hash || "").match(/(?:link|pair)=([A-Za-z0-9\-]+)/i);
  return m ? normalizeCode(m[1]) : "";
}

function bytesToBase64(bytes) {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) binary += String.fromCharCode(bytes[i]);
  return btoa(binary);
}

function base64ToBytes(b64) {
  const binary = atob(b64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

async function sha256Hex(str) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(str));
  return Array.from(new Uint8Array(digest)).map(b => b.toString(16).padStart(2, "0")).join("");
}

async function deriveAesKey(normalizedCode, saltB64) {
  const keyMaterial = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(normalizedCode),
    { name: "PBKDF2" },
    false,
    ["deriveKey"]
  );
  return crypto.subtle.deriveKey(
    {
      name: "PBKDF2",
      salt: base64ToBytes(saltB64),
      iterations: PBKDF2_ITERATIONS,
      hash: "SHA-256"
    },
    keyMaterial,
    { name: "AES-GCM", length: 256 },
    false,
    ["encrypt", "decrypt"]
  );
}

async function encryptJson(obj, aesKey) {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const plain = new TextEncoder().encode(JSON.stringify(obj));
  const cipherBuf = await crypto.subtle.encrypt({ name: "AES-GCM", iv }, aesKey, plain);
  return {
    cmdCipher: bytesToBase64(new Uint8Array(cipherBuf)),
    iv: bytesToBase64(iv)
  };
}

async function decryptJson(cipherB64, ivB64, aesKey) {
  const plainBuf = await crypto.subtle.decrypt(
    { name: "AES-GCM", iv: base64ToBytes(ivB64) },
    aesKey,
    base64ToBytes(cipherB64)
  );
  return JSON.parse(new TextDecoder().decode(plainBuf));
}

function applyLang(next) {
  lang = next;
  localStorage.setItem("fm_lang", next);
  document.documentElement.lang = next;
  document.querySelectorAll("[data-dash-i18n]").forEach(node => {
    const k = node.getAttribute("data-dash-i18n");
    if (DASH_I18N[lang][k] !== undefined) node.textContent = DASH_I18N[lang][k];
  });
  document.querySelectorAll("[data-dash-placeholder]").forEach(node => {
    const k = node.getAttribute("data-dash-placeholder");
    if (DASH_I18N[lang][k] !== undefined) node.setAttribute("placeholder", DASH_I18N[lang][k]);
  });
  document.querySelectorAll("#dashLangToggle .lang-pill").forEach(p => {
    p.classList.toggle("active", p.dataset.lang === next);
  });
  renderAll();
}

function clearSubscriptions() {
  unsubscribers.forEach(fn => { try { fn(); } catch (_) {} });
  unsubscribers = [];
}

function resetState() {
  state.displayName = "Focus User";
  state.focusScore = 0;
  state.streakDays = 0;
  state.todayFocusMinutes = 0;
  state.todaySocialMinutes = 0;
  state.isMonitorRunning = false;
  state.timer = null;
  state.tasks = [];
  state.routines = [];
  state.logs = [];
  state.sessions = [];
  state.blocked = [];
  state.settings = null;
}

function applyUiMode() {
  const isLinked = Boolean(linkedCtx);
  const isAuthed = Boolean(currentUser);
  const loading = document.getElementById("dashLoading");
  const authCard = document.getElementById("dashAuthCard");
  const content = document.getElementById("dashContent");
  const logOutBtn = document.getElementById("dashLogOutBtn");
  const syncNowBtn = document.getElementById("dashSyncNowBtn");
  const syncPill = document.getElementById("dashSyncStatus");

  if (!isLinked && !isAuthed) {
    loading.hidden = !isLinking;
    authCard.hidden = isLinking;
    content.hidden = true;
    logOutBtn.hidden = true;
    syncNowBtn.hidden = true;
    syncPill.hidden = true;
    return;
  }

  loading.hidden = true;
  authCard.hidden = true;
  content.hidden = false;
  logOutBtn.hidden = false;
  syncNowBtn.hidden = !isLinked;
  syncPill.hidden = false;
  syncPill.textContent = isLinked ? "● Live Sync" : "● Cloud Live";
}

function isLinkedMode() {
  return Boolean(linkedCtx);
}

async function sendLinkedCommand(payload) {
  if (!linkedCtx) return false;
  try {
    const cmdId = `cmd_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
    const encrypted = await encryptJson(payload, linkedCtx.aesKey);
    await setDoc(doc(db, LINK_COLLECTION, linkedCtx.sessionId, "commands", cmdId), {
      cmdCipher: encrypted.cmdCipher,
      iv: encrypted.iv,
      status: "PENDING",
      createdAt: serverTimestamp()
    });
    if (payload.type !== "SYNC_NOW") showToast(t("cmdSent"));
    return true;
  } catch (err) {
    console.warn("Command send error:", err?.code || err);
    if (err?.code === "permission-denied") {
      teardownLinkedSession(t("sessionClosedRemote"));
    } else {
      showToast(err?.message || "Sync command failed");
    }
    return false;
  }
}

function teardownLinkedSession(toastMsg) {
  if (linkedCtx?.unsub) {
    try { linkedCtx.unsub(); } catch (_) {}
  }
  linkedCtx = null;
  sessionStorage.removeItem(SESSION_STORE_KEY);
  resetState();
  const inp = document.getElementById("pairKeyInput");
  if (inp) inp.value = "";
  if (window.location.hash) {
    history.replaceState(null, "", window.location.pathname + window.location.search);
  }
  applyUiMode();
  if (toastMsg) showToast(toastMsg);
}

function applyLinkedStatePayload(payload) {
  state.displayName = payload.displayName || "Focus User";
  state.focusScore = Number(payload.focusScore) || 0;
  state.streakDays = Number(payload.streakDays) || 0;
  state.todayFocusMinutes = Number(payload.todayFocusMinutes) || 0;
  state.todaySocialMinutes = Number(payload.todaySocialMinutes) || 0;
  state.isMonitorRunning = Boolean(payload.isMonitorRunning);
  state.timer = payload.timer || null;
  state.tasks = Array.isArray(payload.tasks) ? payload.tasks : [];
  state.routines = Array.isArray(payload.routines) ? payload.routines : [];
  state.logs = Array.isArray(payload.logs) ? payload.logs : [];
  state.sessions = Array.isArray(payload.sessions) ? payload.sessions : [];
  state.blocked = Array.isArray(payload.blocked) ? payload.blocked : [];
  state.settings = payload.settings || null;

  if (state.settings?.appThemeStyle) {
    document.documentElement.setAttribute("data-theme", state.settings.appThemeStyle);
    localStorage.setItem("fm_theme", state.settings.appThemeStyle);
  }

  document.getElementById("dashUserName").textContent = state.displayName;
  document.getElementById("dashUserSubtitle").textContent =
    `${linkedCtx?.deviceLabel || "Linked PC"} • ${state.streakDays}d streak • Shield ${state.isMonitorRunning ? "ON" : "OFF"}`;
  const photoEl = document.getElementById("dashUserPhoto");
  const initEl = document.getElementById("dashUserInitial");
  photoEl.hidden = true;
  initEl.hidden = false;
  initEl.textContent = state.displayName.trim().charAt(0).toUpperCase() || "F";

  renderAll();
}

async function connectLinkedDevice(rawInput, { silentRestore = false } = {}) {
  const code = extractCode(rawInput);
  if (code.length !== 10) {
    if (!silentRestore) showPairError(t("invalidCode"));
    isLinking = false;
    applyUiMode();
    return false;
  }

  if (!silentRestore) showPairError("");
  const connectBtn = document.getElementById("pairConnectBtn");
  if (connectBtn) connectBtn.disabled = true;

  try {
    const sessionId = await sha256Hex(`fm_link_${code}`);
    const ref = doc(db, LINK_COLLECTION, sessionId);
    const snap = await getDoc(ref);
    if (!snap.exists() || snap.data().revoked === true) {
      sessionStorage.removeItem(SESSION_STORE_KEY);
      if (!silentRestore) showPairError(t("notFound"));
      return false;
    }

    const firstData = snap.data();
    let aesKey;
    let payload;
    try {
      aesKey = await deriveAesKey(code, firstData.stateSalt);
      payload = await decryptJson(firstData.stateCipher, firstData.stateIv, aesKey);
    } catch (_) {
      sessionStorage.removeItem(SESSION_STORE_KEY);
      if (!silentRestore) showPairError(t("decryptFail"));
      return false;
    }

    clearSubscriptions();
    if (linkedCtx?.unsub) {
      try { linkedCtx.unsub(); } catch (_) {}
    }

    const deviceLabel = detectBrowserLabel();
    linkedCtx = {
      sessionId,
      code,
      aesKey,
      lastSeq: Number(firstData.stateSeq) || 0,
      deviceLabel,
      unsub: null
    };

    // Persist only in sessionStorage so closing this browser tab/window auto-logs out!
    sessionStorage.setItem(SESSION_STORE_KEY, JSON.stringify({ code }));
    history.replaceState(null, "", window.location.pathname + window.location.search);

    applyLinkedStatePayload(payload);
    applyUiMode();

    // Report connected PC browser label back to mobile Linked Devices list
    updateDoc(ref, {
      deviceLabel,
      lastSeenByWebMillis: Date.now(),
      updatedAt: serverTimestamp()
    }).catch(() => {});

    // Attach real-time encrypted listener for live state pushes & remote logout
    linkedCtx.unsub = onSnapshot(
      ref,
      async liveSnap => {
        if (!linkedCtx) return;
        if (!liveSnap.exists() || liveSnap.data().revoked === true) {
          teardownLinkedSession(t("sessionClosedRemote"));
          return;
        }
        const d = liveSnap.data();
        const seq = Number(d.stateSeq) || 0;
        if (seq !== linkedCtx.lastSeq) {
          try {
            const nextPayload = await decryptJson(d.stateCipher, d.stateIv, linkedCtx.aesKey);
            linkedCtx.lastSeq = seq;
            applyLinkedStatePayload(nextPayload);
          } catch (_) {}
        }
      },
      err => {
        console.warn("Linked stream closed:", err?.code || err);
        teardownLinkedSession(t("sessionClosedRemote"));
      }
    );

    return true;
  } catch (err) {
    console.warn("Link error:", err?.code || err);
    if (!silentRestore) showPairError(err?.message || t("notFound"));
    return false;
  } finally {
    isLinking = false;
    if (connectBtn) connectBtn.disabled = false;
    applyUiMode();
  }
}

async function handleLogOut() {
  if (linkedCtx) {
    const sid = linkedCtx.sessionId;
    try {
      await updateDoc(doc(db, LINK_COLLECTION, sid), {
        revoked: true,
        updatedAt: serverTimestamp()
      });
    } catch (_) {}
    teardownLinkedSession(t("loggedOut"));
    return;
  }
  clearSubscriptions();
  resetState();
  await signOut(auth);
  showToast(t("loggedOut"));
}

/* ==================== Google Sign-In Direct Cloud Mode ==================== */
function subscribeUserData(uid) {
  clearSubscriptions();
  const handleErr = err => {
    console.warn("Firestore sync notice:", err?.code || err);
    document.getElementById("dashSyncStatus").textContent = "● Sync Issue";
  };

  const markLiveSynced = () => {
    const badge = document.getElementById("dashSyncStatus");
    if (!badge) return;
    const nowStr = new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", second: "2-digit" });
    badge.textContent = "● Live";
    badge.title = `Last synced at ${nowStr}`;
  };

  unsubscribers.push(
    onSnapshot(query(collection(db, "users", uid, "tasks")), snap => {
      state.tasks = snap.docs
        .map(d => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.updatedAtMillis || 0) - (a.updatedAtMillis || 0));
      markLiveSynced();
      renderAll();
    }, handleErr)
  );
  unsubscribers.push(
    onSnapshot(query(collection(db, "users", uid, "schedule_blocks")), snap => {
      state.routines = snap.docs
        .map(d => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (a.startHour * 60 + a.startMinute) - (b.startHour * 60 + b.startMinute));
      renderAll();
    }, handleErr)
  );
  unsubscribers.push(
    onSnapshot(query(collection(db, "users", uid, "daily_logs")), snap => {
      state.logs = snap.docs
        .map(d => ({ id: d.id, ...d.data() }))
        .sort((a, b) => String(b.dateKey || "").localeCompare(String(a.dateKey || "")));
      renderAll();
    }, handleErr)
  );
  unsubscribers.push(
    onSnapshot(query(collection(db, "users", uid, "focus_sessions")), snap => {
      state.sessions = snap.docs
        .map(d => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.startedAtMillis || 0) - (a.startedAtMillis || 0));
      renderAll();
    }, handleErr)
  );
  unsubscribers.push(
    onSnapshot(query(collection(db, "users", uid, "blocked_apps")), snap => {
      state.blocked = snap.docs
        .map(d => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (Number(b.isBlocked) - Number(a.isBlocked)) || (b.blockCount || 0) - (a.blockCount || 0));
      renderAll();
    }, handleErr)
  );
  unsubscribers.push(
    onSnapshot(doc(db, "users", uid, "settings", "preferences"), snap => {
      state.settings = snap.exists() ? snap.data() : null;
      if (state.settings?.appThemeStyle) {
        document.documentElement.setAttribute("data-theme", state.settings.appThemeStyle);
        localStorage.setItem("fm_theme", state.settings.appThemeStyle);
      }
      renderAll();
    }, handleErr)
  );
  unsubscribers.push(
    onSnapshot(doc(db, "users", uid, "personal_hub", "snapshot"), snap => {
      if (snap.exists()) {
        const data = snap.data();
        state.hubCreatedAt = data.createdAt || null;
        try {
          const parsed = JSON.parse(data.hubJson || "{}");
          state.hub = {
            finance: Array.isArray(parsed.finance) ? parsed.finance : [],
            clients: Array.isArray(parsed.clients) ? parsed.clients : [],
            notes: Array.isArray(parsed.notes) ? parsed.notes : [],
            habits: Array.isArray(parsed.habits) ? parsed.habits : [],
            events: Array.isArray(parsed.events) ? parsed.events : []
          };
        } catch (_) {}
      }
      renderPersonalHub();
    }, handleErr)
  );
}

/* ==================== Renderers ==================== */
function renderKpis() {
  const mode = state.settings?.disciplineMode || "NORMAL";
  document.getElementById("dashModePill").textContent = String(mode).replace(/_/g, " ");

  const latestLog = state.logs[0];
  const scoreVal = isLinkedMode() ? state.focusScore : (latestLog?.focusScoreSnapshot ?? null);
  document.getElementById("kpiScore").textContent = scoreVal !== null && scoreVal !== undefined ? `${scoreVal}/100` : "—";
  document.getElementById("kpiScoreDate").textContent = isLinkedMode()
    ? `${state.streakDays}d streak`
    : (latestLog?.dateKey || "—");

  const doneCount = state.tasks.filter(x => x.status === "COMPLETED").length;
  document.getElementById("kpiTasksLeft").textContent = String(state.tasks.length - doneCount);
  document.getElementById("kpiTasksDone").textContent = `${doneCount} Done`;

  const goal = state.settings?.dailyFocusGoalMinutes ?? 180;
  const socLim = state.settings?.dailySocialLimitMinutes || 0;
  const todayFoc = isLinkedMode() ? state.todayFocusMinutes : (latestLog?.focusedWorkMinutes || 0);
  const todaySoc = isLinkedMode() ? state.todaySocialMinutes : (latestLog?.socialMediaWastedMinutes || 0);
  document.getElementById("kpiFocusGoal").textContent = `${todayFoc} / ${goal}m`;
  document.getElementById("kpiSocialLimit").textContent = socLim > 0 ? `Social: ${todaySoc} / ${socLim}m` : `Social: ${todaySoc}m`;

  const activeBlocked = state.blocked.filter(b => b.isBlocked).length;
  const totalHits = state.blocked.reduce((acc, b) => acc + (Number(b.blockCount) || 0), 0);
  document.getElementById("kpiBlockedCount").textContent = String(activeBlocked);
  document.getElementById("kpiBlockHits").textContent = `${totalHits}x blocked`;

  const empty = !state.tasks.length && !state.routines.length && !state.logs.length && !state.sessions.length && !state.blocked.length;
  document.getElementById("dashEmptySyncHint").hidden = !empty;

  const avatarRing = document.getElementById("dashAvatarRing");
  if (avatarRing) avatarRing.setAttribute("data-mode", mode);

  const navBadge = document.getElementById("navTasksCount");
  const leftCount = state.tasks.length - doneCount;
  if (navBadge) {
    navBadge.textContent = String(leftCount);
    navBadge.hidden = leftCount <= 0;
  }

  renderHome(scoreVal, goal, socLim, todayFoc, todaySoc, doneCount);
}

const APP_THEMES_META = [
  { id: "MIDNIGHT_COMMANDER", name: "Midnight", bg: "#0D1B2A", dot: "#14B8A6" },
  { id: "OCEAN_SLATE", name: "Ocean", bg: "#0F172A", dot: "#0EA5E9" },
  { id: "FOREST_NIGHT", name: "Forest", bg: "#0B1F1A", dot: "#10B981" },
  { id: "AMOLED_NOIR", name: "AMOLED", bg: "#06080D", dot: "#5EEAD4" },
  { id: "NATURAL_DAYLIGHT", name: "Daylight", bg: "#F2F7F6", dot: "#0D9488" },
  { id: "WARM_SUNRISE", name: "Sunrise", bg: "#FBF8F3", dot: "#D97706" },
  { id: "LAVENDER_BLOOM", name: "Lavender", bg: "#FAF9FF", dot: "#5F33E1" }
];

function applyWebTheme(themeId) {
  currentTheme = themeId;
  document.documentElement.setAttribute("data-theme", themeId);
  localStorage.setItem("fm_theme", themeId);
  const sel = document.getElementById("setThemeSelect");
  if (sel) sel.value = themeId;
  document.querySelectorAll("[data-theme-pick]").forEach(btn => {
    btn.classList.toggle("active", btn.dataset.themePick === themeId);
  });
}

function initThemePickers() {
  const dots = document.getElementById("sidebarThemeDots");
  if (dots) {
    dots.replaceChildren();
    APP_THEMES_META.forEach(th => {
      const btn = el("button", `theme-dot-btn${currentTheme === th.id ? " active" : ""}`, "");
      btn.type = "button";
      btn.dataset.themePick = th.id;
      btn.title = th.name;
      btn.style.background = `linear-gradient(135deg, ${th.bg} 45%, ${th.dot} 45%)`;
      btn.addEventListener("click", () => applyWebTheme(th.id));
      dots.appendChild(btn);
    });
  }
}

function switchTab(tabName) {
  document.querySelectorAll(".dash-tabs .filter-tab").forEach(b => {
    b.classList.toggle("active", b.dataset.tab === tabName);
  });
  document.querySelectorAll(".dash-panel").forEach(p => { p.hidden = true; });
  const target = document.getElementById(`panel-${tabName}`);
  if (target) target.hidden = false;
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function getRankForScore(score) {
  if (score >= 85) return lang === "bn" ? "ফোকাস কমান্ডার" : "Focus Commander";
  if (score >= 65) return lang === "bn" ? "ডিসিপ্লিন প্রো" : "Discipline Pro";
  if (score >= 40) return lang === "bn" ? "রাইজিং ফোকাসার" : "Rising Focuser";
  return lang === "bn" ? "ফোকাস রিক্রুট" : "Focus Recruit";
}

function renderHome(scoreVal, goal, socLim, todayFoc, todaySoc, doneCount) {
  const hr = new Date().getHours();
  const userName = (document.getElementById("dashUserName")?.textContent || "Focus User").split(" ")[0];
  const greetEl = document.getElementById("homeGreeting");
  if (greetEl) {
    if (lang === "bn") {
      greetEl.textContent = hr < 12 ? `শুভ সকাল, ${userName}` : hr < 17 ? `শুভ দুপুর, ${userName}` : hr < 20 ? `শুভ সন্ধ্যা, ${userName}` : `শুভ রাত্রি, ${userName}`;
    } else {
      greetEl.textContent = hr < 12 ? `Good morning, ${userName}` : hr < 17 ? `Good afternoon, ${userName}` : `Good evening, ${userName}`;
    }
  }
  const dateEl = document.getElementById("homeDateLabel");
  if (dateEl) {
    dateEl.textContent = new Date().toLocaleDateString(lang === "bn" ? "bn-BD" : "en-US", {
      weekday: "long", month: "short", day: "numeric"
    });
  }

  const numericScore = scoreVal !== null && scoreVal !== undefined ? Math.max(0, Math.min(100, Number(scoreVal))) : 0;
  const arc = document.getElementById("homeScoreRingArc");
  if (arc) {
    const circ = 364.42;
    arc.style.strokeDashoffset = String(circ * (1 - numericScore / 100));
  }
  const scoreNumEl = document.getElementById("homeScoreNum");
  if (scoreNumEl) scoreNumEl.textContent = scoreVal !== null && scoreVal !== undefined ? String(Math.round(numericScore)) : "—";

  const rankEl = document.getElementById("homeRankPill");
  if (rankEl) rankEl.textContent = getRankForScore(numericScore);
  const streakEl = document.getElementById("homeStreakPill");
  if (streakEl) streakEl.textContent = `🔥 ${state.streakDays || 0}d Streak`;

  const focPct = Math.min(100, Math.round((todayFoc / Math.max(1, goal)) * 100));
  const taskPct = state.tasks.length ? Math.round((doneCount / state.tasks.length) * 100) : 0;
  const socPct = socLim > 0 ? Math.min(100, Math.round((todaySoc / socLim) * 100)) : Math.min(100, todaySoc);

  const fBar = document.getElementById("homeFocusBarFill");
  if (fBar) fBar.style.width = `${focPct}%`;
  const tBar = document.getElementById("homeTaskBarFill");
  if (tBar) tBar.style.width = `${taskPct}%`;
  const sBar = document.getElementById("homeSocialBarFill");
  if (sBar) {
    sBar.style.width = `${socPct}%`;
    sBar.className = `dash-bar-fill ${socLim > 0 && todaySoc >= socLim ? "fill-crimson" : "fill-amber"}`;
  }
  const fMeta = document.getElementById("homeFocusMeta");
  if (fMeta) fMeta.textContent = `${todayFoc} / ${goal}m (${focPct}%)`;
  const tMeta = document.getElementById("homeTaskMeta");
  if (tMeta) tMeta.textContent = `${doneCount} / ${state.tasks.length} (${taskPct}%)`;
  const sMeta = document.getElementById("homeSocialMeta");
  if (sMeta) sMeta.textContent = socLim > 0 ? `${todaySoc} / ${socLim}m` : `${todaySoc}m`;

  // Top pending tasks preview
  const topBox = document.getElementById("homeTopTasksList");
  if (topBox) {
    topBox.replaceChildren();
    const topTasks = state.tasks.filter(x => x.status !== "COMPLETED").slice(0, 4);
    if (!topTasks.length) {
      topBox.appendChild(el("div", "dash-empty", t("noTasks")));
    } else {
      topTasks.forEach(tk => {
        const row = el("div", "dash-compact-item");
        const left = el("div", "dash-compact-left");
        const chk = el("button", "dash-check-circle", "✓");
        chk.type = "button";
        chk.addEventListener("click", () => toggleTaskDone(tk));
        const info = el("div", "");
        info.append(el("strong", "", tk.title || "Task"), el("small", "", `${tk.priority || "MEDIUM"} • ${tk.estimatedMinutes || 30}m`));
        left.append(chk, info);
        row.appendChild(left);
        if (tk.mandatory) row.appendChild(el("span", "dash-badge req", "REQ"));
        topBox.appendChild(row);
      });
    }
  }

  // Today's routine preview
  const routBox = document.getElementById("homeTodayRoutineList");
  if (routBox) {
    routBox.replaceChildren();
    const blocks = state.routines.slice(0, 4);
    const todayKey = todayDateKey();
    if (!blocks.length) {
      routBox.appendChild(el("div", "dash-empty", t("noRoutine")));
    } else {
      blocks.forEach(bl => {
        const doneToday = bl.completedDateKey === todayKey;
        const row = el("div", "dash-compact-item");
        const left = el("div", "dash-compact-left");
        const chk = el("button", `dash-check-circle${doneToday ? " checked" : ""}`, "✓");
        chk.type = "button";
        chk.addEventListener("click", () => toggleRoutineDone(bl));
        const info = el("div", "");
        info.append(el("strong", "", bl.title || "Routine"), el("small", "", `${formatHourMin(bl.startHour, bl.startMinute)} – ${formatHourMin(bl.endHour, bl.endMinute)}`));
        left.append(chk, info);
        row.appendChild(left);
        if (bl.blockType) row.appendChild(el("span", "dash-badge", bl.blockType));
        routBox.appendChild(row);
      });
    }
  }
}

/* ==================== Built-in Web Pomodoro Timer (when not linked to phone) ==================== */
let localTimer = {
  isRunning: false, isPaused: false, isBreakPhase: false,
  taskTitle: "Deep Focus Work", plannedSeconds: 1500,
  remainingSeconds: 1500, breakRemainingSeconds: 300,
  intervalId: null
};

function stopLocalTimerInterval() {
  if (localTimer.intervalId) { clearInterval(localTimer.intervalId); localTimer.intervalId = null; }
}

function playFocusChime() {
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = "sine";
    osc.frequency.setValueAtTime(660, ctx.currentTime);
    osc.frequency.exponentialRampToValueAtTime(880, ctx.currentTime + 0.18);
    gain.gain.setValueAtTime(0.16, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.45);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + 0.45);
  } catch (_) {}
}

const DEFAULT_PAGE_TITLE = "Focus Master — Web App";
const collapsedTaskDays = new Set();
let prevTimerPhaseKey = "READY";

function updateNotifyBtnUI() {
  const btn = document.getElementById("timerNotifyBtn");
  if (!btn) return;
  if (!("Notification" in window)) {
    btn.hidden = true;
    return;
  }
  const granted = Notification.permission === "granted";
  btn.classList.toggle("is-enabled", granted);
  btn.textContent = granted
    ? (lang === "bn" ? "🔔 অ্যালার্ট চালু" : "🔔 Alerts ON")
    : (lang === "bn" ? "🔔 অ্যালার্ট" : "🔔 Alerts");
}

function sendFocusDesktopNotification(title, body) {
  try {
    if ("Notification" in window && Notification.permission === "granted") {
      const n = new Notification(title, {
        body,
        icon: "assets/logo.jpg",
        tag: "focus-master-timer"
      });
      setTimeout(() => n.close(), 7000);
    }
  } catch (_) {}
}

function tickLocalTimer() {
  if (!localTimer.isRunning || localTimer.isPaused) return;
  if (localTimer.isBreakPhase) {
    localTimer.breakRemainingSeconds = Math.max(0, localTimer.breakRemainingSeconds - 1);
    if (localTimer.breakRemainingSeconds === 0) {
      playFocusChime();
      localTimer.isRunning = false;
      localTimer.isBreakPhase = false;
      stopLocalTimerInterval();
      const msg = lang === "bn" ? "ব্রেক শেষ! পরের ফোকাস শুরু করুন।" : "Break complete! Ready for the next round.";
      showToast(msg);
      sendFocusDesktopNotification("Focus Master", msg);
    }
  } else {
    localTimer.remainingSeconds = Math.max(0, localTimer.remainingSeconds - 1);
    if (localTimer.remainingSeconds === 0) {
      playFocusChime();
      localTimer.isBreakPhase = true;
      localTimer.breakRemainingSeconds = 5 * 60;
      const msg = lang === "bn" ? "দারুণ! ফোকাস সেশন সম্পন্ন — ৫ মিনিট ব্রেক।" : "Focus session complete! Enjoy a 5-min break.";
      showToast(msg);
      sendFocusDesktopNotification("Focus Session Complete!", msg);
    }
  }
  renderTimerBar();
}

function renderTimerBar() {
  const badge = document.getElementById("timerPhaseBadge");
  const titleEl = document.getElementById("timerTaskTitle");
  const clockEl = document.getElementById("timerClockDisplay");
  const startBtn = document.getElementById("timerStartBtn");
  const pauseBtn = document.getElementById("timerPauseBtn");
  const resumeBtn = document.getElementById("timerResumeBtn");
  const skipBreakBtn = document.getElementById("timerSkipBreakBtn");
  const endBtn = document.getElementById("timerEndBtn");
  const taskSelect = document.getElementById("timerTaskSelect");
  const minInput = document.getElementById("timerMinutesInput");

  // Populate task selector without resetting selection unnecessarily
  const prevVal = taskSelect.value;
  taskSelect.replaceChildren();
  const freeOpt = el("option", "", "Deep Focus Work");
  freeOpt.value = "";
  taskSelect.appendChild(freeOpt);
  state.tasks.filter(x => x.status !== "COMPLETED").slice(0, 30).forEach(tk => {
    const opt = el("option", "", tk.title || "Task");
    opt.value = String(tk.id);
    taskSelect.appendChild(opt);
  });
  if (prevVal) taskSelect.value = prevVal;

  const tm = isLinkedMode() ? state.timer : (localTimer.isRunning ? localTimer : null);
  const isActive = Boolean(tm && (tm.isRunning || tm.isBreakPhase));
  const subEl = document.getElementById("timerModeSubLabel");
  const ringArc = document.getElementById("focusRingArc");
  const focusDot = document.getElementById("navFocusDot");
  const RING_CIRC = 691.15;

  badge.classList.remove("is-paused", "is-break");
  if (ringArc) ringArc.classList.remove("is-break");
  if (focusDot) focusDot.hidden = !isActive;

  if (!isActive) {
    badge.textContent = "READY";
    titleEl.textContent = "Deep Focus Session";
    clockEl.textContent = `${pad2(minInput.value || 25)}:00`;
    if (subEl) subEl.textContent = t("focusSubReady");
    if (ringArc) ringArc.style.strokeDashoffset = "0";
    startBtn.hidden = false;
    pauseBtn.hidden = true;
    resumeBtn.hidden = true;
    skipBreakBtn.hidden = true;
    endBtn.hidden = true;
    return;
  }

  titleEl.textContent = tm.taskTitle || "Deep Focus Work";
  startBtn.hidden = true;
  endBtn.hidden = false;

  if (tm.isBreakPhase) {
    badge.textContent = "BREAK";
    badge.classList.add("is-break");
    if (ringArc) {
      ringArc.classList.add("is-break");
      const frac = Math.min(1, Math.max(0, (tm.breakRemainingSeconds || 0) / 300));
      ringArc.style.strokeDashoffset = String(RING_CIRC * (1 - frac));
    }
    if (subEl) subEl.textContent = t("focusSubBreak");
    clockEl.textContent = formatMmSs(tm.breakRemainingSeconds);
    pauseBtn.hidden = true;
    resumeBtn.hidden = true;
    skipBreakBtn.hidden = false;
  } else if (tm.isPaused) {
    badge.textContent = "PAUSED";
    badge.classList.add("is-paused");
    if (subEl) subEl.textContent = t("focusSubPaused");
    const total = Number(tm.plannedSeconds) || (Number(tm.plannedMinutes || 25) * 60);
    if (ringArc) ringArc.style.strokeDashoffset = String(RING_CIRC * (1 - Math.min(1, (tm.remainingSeconds || 0) / Math.max(1, total))));
    clockEl.textContent = formatMmSs(tm.remainingSeconds);
    pauseBtn.hidden = true;
    resumeBtn.hidden = false;
    skipBreakBtn.hidden = true;
  } else {
    badge.textContent = "FOCUSING";
    if (subEl) subEl.textContent = t("focusSubFocusing");
    const total = Number(tm.plannedSeconds) || (Number(tm.plannedMinutes || 25) * 60);
    if (ringArc) ringArc.style.strokeDashoffset = String(RING_CIRC * (1 - Math.min(1, (tm.remainingSeconds || 0) / Math.max(1, total))));
    clockEl.textContent = formatMmSs(tm.remainingSeconds);
    pauseBtn.hidden = false;
    resumeBtn.hidden = true;
    skipBreakBtn.hidden = true;
  }

  // Live tab title countdown + desktop notification for linked phone timer phase transitions
  const phaseKey = !isActive ? "READY" : tm.isBreakPhase ? "BREAK" : tm.isPaused ? "PAUSED" : "RUNNING";
  if (isLinkedMode() && prevTimerPhaseKey === "RUNNING" && phaseKey === "BREAK") {
    playFocusChime();
    sendFocusDesktopNotification(
      "Focus Session Complete!",
      lang === "bn" ? "দারুণ! ৫ মিনিটের ব্রেক শুরু হয়েছে।" : "Great work! Your 5-minute break has started."
    );
  } else if (isLinkedMode() && prevTimerPhaseKey === "BREAK" && phaseKey === "READY") {
    playFocusChime();
    sendFocusDesktopNotification(
      "Break Complete!",
      lang === "bn" ? "ব্রেক শেষ — পরের ফোকাস সেশন শুরু করুন।" : "Break is over — ready for your next focus session."
    );
  }
  prevTimerPhaseKey = phaseKey;

  if (isActive && !tm.isPaused) {
    const secs = tm.isBreakPhase ? tm.breakRemainingSeconds : tm.remainingSeconds;
    const prefix = tm.isBreakPhase ? "☕" : "⏱";
    document.title = `${prefix} ${formatMmSs(secs)} — Focus Master`;
  } else {
    document.title = DEFAULT_PAGE_TITLE;
  }
  updateNotifyBtnUI();
}

function startOfDayTs(ms) {
  const d = new Date(Number(ms) || Date.now());
  d.setHours(0, 0, 0, 0);
  return d.getTime();
}

function formatTaskGroupLabel(dayStart) {
  const todayStart = startOfDayTs(Date.now());
  const diffDays = Math.round((dayStart - todayStart) / 86_400_000);
  if (diffDays === 0) return lang === "bn" ? "আজ (Today)" : "Today";
  if (diffDays === -1) return lang === "bn" ? "গতকাল (Yesterday)" : "Yesterday";
  if (diffDays === 1) return lang === "bn" ? "আগামীকাল (Tomorrow)" : "Tomorrow";
  return new Date(dayStart).toLocaleDateString("en-GB", { day: "2-digit", month: "short", year: "numeric" });
}

function renderTasks() {
  const list = document.getElementById("dashTaskList");
  list.replaceChildren();
  const q = taskSearch.trim().toLowerCase();
  const filtered = state.tasks.filter(task => {
    if (taskFilter === "left" && task.status === "COMPLETED") return false;
    if (taskFilter === "done" && task.status !== "COMPLETED") return false;
    if (taskFilter === "required" && !task.mandatory) return false;
    if (q && !String(task.title || "").toLowerCase().includes(q) && !String(task.description || "").toLowerCase().includes(q)) return false;
    return true;
  });

  const totalTasks = state.tasks.length;
  const doneTotal = state.tasks.filter(x => x.status === "COMPLETED").length;
  const pct = totalTasks ? Math.round((doneTotal / totalTasks) * 100) : 0;
  const tpText = document.getElementById("taskProgressText");
  if (tpText) tpText.textContent = `${doneTotal} / ${totalTasks} (${pct}%)`;
  const tpBar = document.getElementById("taskProgressBarFill");
  if (tpBar) tpBar.style.width = `${pct}%`;

  if (!filtered.length) {
    list.appendChild(el("div", "dash-empty", t("noTasks")));
    return;
  }

  // Group tasks by date (completed tasks by completedAtMillis/updatedAtMillis; pending by deadlineMillis/createdAtMillis)
  const groupsMap = new Map();
  filtered.forEach(task => {
    const isDone = task.status === "COMPLETED";
    const anchor = isDone
      ? (task.completedAtMillis || task.updatedAtMillis || task.deadlineMillis || Date.now())
      : (task.deadlineMillis || task.createdAtMillis || task.updatedAtMillis || Date.now());
    const dayKey = startOfDayTs(anchor);
    if (!groupsMap.has(dayKey)) groupsMap.set(dayKey, []);
    groupsMap.get(dayKey).push(task);
  });

  const sortedDayKeys = [...groupsMap.keys()].sort((a, b) => b - a);
  sortedDayKeys.forEach(dayKey => {
    const dayTasks = groupsMap.get(dayKey).sort((a, b) => {
      const aDone = a.status === "COMPLETED" ? 1 : 0;
      const bDone = b.status === "COMPLETED" ? 1 : 0;
      if (aDone !== bDone) return aDone - bDone;
      return (b.updatedAtMillis || 0) - (a.updatedAtMillis || 0);
    });
    const doneCount = dayTasks.filter(x => x.status === "COMPLETED").length;
    const totalCount = dayTasks.length;
    const totalMins = dayTasks.reduce((sum, x) => sum + (Number(x.estimatedMinutes) || 0), 0);
    const allDone = totalCount > 0 && doneCount === totalCount;
    const dayPct = totalCount ? Math.round((doneCount / totalCount) * 100) : 0;
    const isCollapsed = collapsedTaskDays.has(dayKey);

    const header = el("div", `dash-date-group-header${isCollapsed ? " is-collapsed" : ""}`);
    const top = el("div", "dash-date-group-top");
    const left = el("div", "dash-date-group-left");
    left.append(
      el("span", "dash-date-chevron", "▾"),
      el("span", "dash-date-title", formatTaskGroupLabel(dayKey))
    );
    const doneWord = lang === "bn" ? "শেষ" : "done";
    const pillText = totalMins > 0 ? `${doneCount}/${totalCount} ${doneWord} • ${totalMins}m` : `${doneCount}/${totalCount} ${doneWord}`;
    const pill = el("span", `dash-date-pill${allDone ? " all-done" : ""}`, pillText);
    top.append(left, pill);

    const barTrack = el("div", "dash-date-bar-track");
    const barFill = el("div", `dash-date-bar-fill${allDone ? " all-done" : ""}`);
    barFill.style.width = `${dayPct}%`;
    barTrack.appendChild(barFill);

    header.append(top, barTrack);
    header.addEventListener("click", () => {
      if (collapsedTaskDays.has(dayKey)) collapsedTaskDays.delete(dayKey);
      else collapsedTaskDays.add(dayKey);
      renderTasks();
    });
    list.appendChild(header);

    if (isCollapsed) return;

    dayTasks.forEach(task => {
      const isDone = task.status === "COMPLETED";
      const prio = task.priority || "MEDIUM";
      const row = el("article", `dash-item prio-${prio}${isDone ? " is-done" : ""}`);
      const checkBtn = el("button", `dash-check-circle${isDone ? " checked" : ""}`, "✓");
      checkBtn.type = "button";
      checkBtn.title = isDone ? "Mark pending" : "Mark completed";
      checkBtn.addEventListener("click", () => toggleTaskDone(task));

      const main = el("div", "dash-item-main");
      main.appendChild(el("h4", "dash-item-title", task.title || "Untitled"));
      if (task.description) main.appendChild(el("p", "dash-item-desc", task.description));

      const meta = el("div", "dash-item-meta");
      if (task.mandatory) meta.appendChild(el("span", "dash-badge req", "REQUIRED"));
      const prioClass = prio === "CRITICAL" ? "req" : prio === "HIGH" ? "high" : "";
      meta.appendChild(el("span", `dash-badge ${prioClass}`.trim(), prio));
      meta.appendChild(el("span", "dash-badge", `${task.estimatedMinutes || 30}m`));
      if (task.recurrence && task.recurrence !== "NONE") meta.appendChild(el("span", "dash-badge", task.recurrence));
      if (task.category) meta.appendChild(el("span", "", String(task.category).replace(/_/g, " ")));
      main.appendChild(meta);

      const actions = el("div", "dash-item-actions");
      const editBtn = el("button", "dash-icon-btn", "✎");
      editBtn.type = "button";
      editBtn.title = "Edit task";
      editBtn.addEventListener("click", () => openEditTaskModal(task));

      const delBtn = el("button", "dash-icon-btn del", "🗑");
      delBtn.type = "button";
      delBtn.title = "Delete task";
      delBtn.addEventListener("click", () => removeTask(task.id));

      actions.append(editBtn, delBtn);
      row.append(checkBtn, main, actions);
      list.appendChild(row);
    });
  });
}

function renderRoutines() {
  const list = document.getElementById("dashRoutineList");
  list.replaceChildren();
  if (!state.routines.length) {
    list.appendChild(el("div", "dash-empty", t("noRoutine")));
    return;
  }
  const todayKey = todayDateKey();
  state.routines.forEach(block => {
    const doneToday = block.completedDateKey === todayKey;
    const row = el("article", `dash-item dash-timeline-node${doneToday ? " is-done" : ""}`);
    const main = el("div", "dash-item-main");
    main.appendChild(el("h4", "dash-item-title", block.title || "Routine"));
    const meta = el("div", "dash-item-meta");
    meta.appendChild(el("span", "dash-badge ok", `${formatHourMin(block.startHour, block.startMinute)} – ${formatHourMin(block.endHour, block.endMinute)}`));
    if (block.blockType) meta.appendChild(el("span", "dash-badge", block.blockType));
    const mask = Number(block.daysOfWeekMask) || 0;
    if (mask > 0) {
      const daysText = DAYS_SHORT.filter((_, i) => (mask & (1 << i)) !== 0).join(" ");
      if (daysText) meta.appendChild(el("span", "", daysText));
    }
    main.appendChild(meta);

    const actions = el("div", "dash-item-actions");
    const doneBtn = el("button", `dash-icon-btn${doneToday ? " is-active" : ""}`, doneToday ? "↺" : "✓");
    doneBtn.type = "button";
    doneBtn.title = "Toggle done today";
    doneBtn.addEventListener("click", () => toggleRoutineDone(block));

    const alarmBtn = el("button", `dash-icon-btn${block.alarmEnabled ? " is-active" : ""}`, "⏰");
    alarmBtn.type = "button";
    alarmBtn.title = "Toggle alarm";
    alarmBtn.addEventListener("click", () => toggleRoutineFlag(block, "alarmEnabled"));

    const voiceBtn = el("button", `dash-icon-btn${block.voiceEnabled ? " is-active" : ""}`, "🎙");
    voiceBtn.type = "button";
    voiceBtn.title = "Toggle voice";
    voiceBtn.addEventListener("click", () => toggleRoutineFlag(block, "voiceEnabled"));

    const delBtn = el("button", "dash-icon-btn del", "🗑");
    delBtn.type = "button";
    delBtn.title = "Delete routine";
    delBtn.addEventListener("click", () => deleteRoutine(block.id));

    actions.append(doneBtn, alarmBtn, voiceBtn, delBtn);
    row.append(main, actions);
    list.appendChild(row);
  });
}

function renderBlocked() {
  const globalInput = document.getElementById("globalSocialLimitInput");
  if (globalInput && document.activeElement !== globalInput) {
    globalInput.value = String(state.settings?.dailySocialLimitMinutes ?? 0);
  }

  const list = document.getElementById("dashBlockedList");
  list.replaceChildren();
  if (!state.blocked.length) {
    list.appendChild(el("div", "dash-empty", t("noBlocked")));
    return;
  }
  state.blocked.forEach(appItem => {
    const row = el("article", "dash-item");
    const main = el("div", "dash-item-main");
    main.appendChild(el("h4", "dash-item-title", appItem.appLabel || appItem.packageName));
    const meta = el("div", "dash-item-meta");
    meta.appendChild(el("span", `dash-badge ${appItem.isBlocked ? "req" : "ok"}`, appItem.isBlocked ? "BLOCKED" : "ALLOWED"));
    meta.appendChild(el("span", "dash-badge", `Blocked ${appItem.blockCount || 0}x`));
    if (appItem.dailyLimitMinutes > 0) meta.appendChild(el("span", "dash-badge high", `Limit: ${appItem.dailyLimitMinutes}m`));
    main.appendChild(meta);

    const actions = el("div", "dash-item-actions");
    const limInput = el("input", "dash-limit-input");
    limInput.type = "number";
    limInput.min = "0";
    limInput.max = "480";
    limInput.value = String(appItem.dailyLimitMinutes || 0);
    limInput.title = "Daily limit (min)";
    const saveLimBtn = el("button", "dash-icon-btn", "m");
    saveLimBtn.type = "button";
    saveLimBtn.title = "Save daily limit";
    saveLimBtn.addEventListener("click", () => setAppLimit(appItem, parseInt(limInput.value, 10) || 0));

    const toggleBtn = el("button", `dash-icon-btn${appItem.isBlocked ? " is-active" : ""}`, appItem.isBlocked ? "Unblock" : "Block");
    toggleBtn.type = "button";
    toggleBtn.addEventListener("click", () => toggleBlocked(appItem));

    actions.append(limInput, saveLimBtn, toggleBtn);
    row.append(main, actions);
    list.appendChild(row);
  });
}

function renderReports() {
  const today = state.logs.find(l => l.dateKey === todayDateKey());
  const activeTag = document.activeElement?.id || "";
  if (!activeTag.startsWith("log")) {
    document.getElementById("logCompletedInput").value = today?.completedToday || "";
    document.getElementById("logFailedInput").value = today?.failedToComplete || "";
    document.getElementById("logImproveInput").value = today?.improveTomorrow || "";
    document.getElementById("logFocusMin").value = String(today?.focusedWorkMinutes ?? state.todayFocusMinutes ?? 0);
    document.getElementById("logSocialMin").value = String(today?.socialMediaWastedMinutes ?? state.todaySocialMinutes ?? 0);
  }

  const chartBox = document.getElementById("reportsChartBars");
  if (chartBox) {
    chartBox.replaceChildren();
    const recent = [...state.logs].slice(0, 7).reverse();
    const maxVal = Math.max(60, ...recent.map(l => Math.max(l.focusedWorkMinutes || 0, l.socialMediaWastedMinutes || 0)));
    const slots = recent.length ? recent : Array.from({ length: 7 }, (_, i) => ({ dateKey: `D${i + 1}`, focusedWorkMinutes: 0, socialMediaWastedMinutes: 0 }));
    slots.forEach(item => {
      const col = el("div", "chart-col");
      const pair = el("div", "chart-pair");
      const fH = Math.max(4, Math.round(((item.focusedWorkMinutes || 0) / maxVal) * 108));
      const sH = Math.max(4, Math.round(((item.socialMediaWastedMinutes || 0) / maxVal) * 108));
      const fBar = el("div", "chart-bar fill-teal", "");
      fBar.style.height = `${fH}px`;
      fBar.title = `Focus: ${item.focusedWorkMinutes || 0}m`;
      const sBar = el("div", "chart-bar fill-crimson", "");
      sBar.style.height = `${sH}px`;
      sBar.title = `Social: ${item.socialMediaWastedMinutes || 0}m`;
      pair.append(fBar, sBar);
      const lbl = String(item.dateKey || "").slice(-5);
      col.append(pair, el("span", "chart-day", lbl));
      chartBox.appendChild(col);
    });
  }

  const logsList = document.getElementById("dashLogsList");
  logsList.replaceChildren();
  if (!state.logs.length) {
    logsList.appendChild(el("div", "dash-empty", t("noLogs")));
  } else {
    state.logs.slice(0, 14).forEach(log => {
      const row = el("article", "dash-item");
      const main = el("div", "dash-item-main");
      main.appendChild(el("h4", "dash-item-title", `${log.dateKey} • Score ${log.focusScoreSnapshot}/100`));
      const meta = el("div", "dash-item-meta");
      meta.appendChild(el("span", "dash-badge ok", `Focus: ${log.focusedWorkMinutes || 0}m`));
      meta.appendChild(el("span", "dash-badge req", `Social: ${log.socialMediaWastedMinutes || 0}m`));
      main.appendChild(meta);
      if (log.completedToday) main.appendChild(el("p", "dash-item-desc", log.completedToday));
      row.appendChild(main);
      logsList.appendChild(row);
    });
  }

  const sessList = document.getElementById("dashSessionsList");
  sessList.replaceChildren();
  if (!state.sessions.length) {
    sessList.appendChild(el("div", "dash-empty", t("noSessions")));
  } else {
    state.sessions.slice(0, 15).forEach(s => {
      const row = el("article", "dash-item");
      const main = el("div", "dash-item-main");
      main.appendChild(el("h4", "dash-item-title", s.taskTitle || "Focus Session"));
      const mins = Math.round((Number(s.actualFocusedSeconds) || 0) / 60);
      const meta = el("div", "dash-item-meta");
      meta.appendChild(el("span", `dash-badge ${s.completed ? "ok" : "high"}`, s.completed ? "COMPLETED" : "ENDED"));
      meta.appendChild(el("span", "dash-badge", `${mins} / ${s.plannedMinutes || 25}m`));
      main.appendChild(meta);
      row.appendChild(main);
      sessList.appendChild(row);
    });
  }
}

function renderSettingsForm() {
  const s = state.settings;
  if (!s) return;
  if (document.activeElement?.closest("#dashSettingsForm")) return;
  document.getElementById("setThemeSelect").value = s.appThemeStyle || "MIDNIGHT_COMMANDER";
  document.getElementById("setLanguageSelect").value = s.uiLanguage || "ENGLISH";
  document.getElementById("setDisciplineSelect").value = s.disciplineMode || "NORMAL";
  document.getElementById("setFocusGoalInput").value = String(s.dailyFocusGoalMinutes ?? 180);
  document.getElementById("setSocialLimitInput").value = String(s.dailySocialLimitMinutes ?? 0);
  document.getElementById("setBlockStartHour").value = String(s.blockingStartHour ?? 7);
  document.getElementById("setBlockEndHour").value = String(s.blockingEndHour ?? 23);
  document.getElementById("setBlockScheduleToggle").checked = Boolean(s.blockingScheduleEnabled);
  document.getElementById("setQuietHoursToggle").checked = Boolean(s.quietHoursEnabled);
  document.getElementById("setTtsToggle").checked = Boolean(s.ttsEnabled);
  document.getElementById("setAutoGuardToggle").checked = Boolean(s.autoStartGuardOnFocus);
  document.getElementById("setKeepScreenToggle").checked = Boolean(s.keepScreenOnDuringFocus);
  document.getElementById("setProtectEssentialToggle").checked = Boolean(s.allowEssentialCommunicationApps);
}

function renderAll() {
  if (!currentUser && !linkedCtx) return;
  renderKpis();
  renderTimerBar();
  renderTasks();
  renderRoutines();
  renderBlocked();
  renderReports();
  renderPersonalHub();
  renderSettingsForm();
}

/* ==================== Mutations (work in BOTH Linked & Google modes) ==================== */
async function addTaskFromForm(e) {
  e.preventDefault();
  const title = document.getElementById("newTaskTitle").value.trim();
  if (!title) return;
  const description = document.getElementById("newTaskDesc").value.trim();
  const category = document.getElementById("newTaskCategory").value;
  const priority = document.getElementById("newTaskPriority").value;
  const recurrence = document.getElementById("newTaskRecurrence").value;
  const estimatedMinutes = Math.min(480, Math.max(5, parseInt(document.getElementById("newTaskMinutes").value, 10) || 30));
  const mandatory = document.getElementById("newTaskMandatory").checked;

  if (isLinkedMode()) {
    await sendLinkedCommand({
      type: "TASK_CREATE", title, description, category, priority, recurrence, estimatedMinutes, mandatory
    });
  } else if (currentUser) {
    const now = Date.now();
    await setDoc(doc(db, "users", currentUser.uid, "tasks", `web_${now}`), {
      userId: currentUser.uid,
      localId: Math.floor(now / 1000),
      title: title.slice(0, 160),
      description: description.slice(0, 2000),
      category, priority, recurrence, status: "PENDING", mandatory,
      deadlineMillis: now + 86_400_000,
      estimatedMinutes,
      createdAtMillis: now, updatedAtMillis: now,
      createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    });
    showToast(t("savedCloud"));
  }
  document.getElementById("newTaskTitle").value = "";
  document.getElementById("newTaskDesc").value = "";
  document.getElementById("newTaskMandatory").checked = false;
}

function openEditTaskModal(task) {
  editingTask = task;
  document.getElementById("editTaskTitle").value = task.title || "";
  document.getElementById("editTaskDesc").value = task.description || "";
  document.getElementById("editTaskCategory").value = task.category || "OFFICE_WORK";
  document.getElementById("editTaskPriority").value = task.priority || "MEDIUM";
  document.getElementById("editTaskMinutes").value = String(task.estimatedMinutes || 30);
  document.getElementById("editTaskMandatory").checked = Boolean(task.mandatory);
  document.getElementById("editTaskModal").hidden = false;
}

async function saveEditedTask(e) {
  e.preventDefault();
  if (!editingTask) return;
  const title = document.getElementById("editTaskTitle").value.trim();
  if (!title) return;
  const description = document.getElementById("editTaskDesc").value.trim();
  const category = document.getElementById("editTaskCategory").value;
  const priority = document.getElementById("editTaskPriority").value;
  const estimatedMinutes = Math.min(480, Math.max(5, parseInt(document.getElementById("editTaskMinutes").value, 10) || 30));
  const mandatory = document.getElementById("editTaskMandatory").checked;

  if (isLinkedMode()) {
    await sendLinkedCommand({
      type: "TASK_UPDATE", id: Number(editingTask.id), title, description, category, priority, estimatedMinutes, mandatory
    });
  } else if (currentUser) {
    await updateDoc(doc(db, "users", currentUser.uid, "tasks", String(editingTask.id)), {
      title: title.slice(0, 160), description: description.slice(0, 2000),
      category, priority, estimatedMinutes, mandatory,
      updatedAtMillis: Date.now(), updatedAt: serverTimestamp()
    });
    showToast(t("savedCloud"));
  }
  editingTask = null;
  document.getElementById("editTaskModal").hidden = true;
}

async function toggleTaskDone(task) {
  const nextStatus = task.status === "COMPLETED" ? "PENDING" : "COMPLETED";
  if (isLinkedMode()) {
    await sendLinkedCommand({ type: "TASK_TOGGLE_STATUS", id: Number(task.id), status: nextStatus });
  } else if (currentUser) {
    const now = Date.now();
    await updateDoc(doc(db, "users", currentUser.uid, "tasks", String(task.id)), {
      status: nextStatus, updatedAtMillis: now, updatedAt: serverTimestamp(),
      ...(nextStatus === "COMPLETED" ? { completedAtMillis: now } : {})
    });
    showToast(t("savedCloud"));
  }
}

async function removeTask(taskId) {
  if (isLinkedMode()) {
    await sendLinkedCommand({ type: "TASK_DELETE", id: Number(taskId) });
  } else if (currentUser) {
    await deleteDoc(doc(db, "users", currentUser.uid, "tasks", String(taskId)));
    showToast(t("savedCloud"));
  }
}

async function addRoutineFromForm(e) {
  e.preventDefault();
  const title = document.getElementById("newRoutineTitle").value.trim();
  if (!title) return;
  const [sh, sm] = (document.getElementById("newRoutineStart").value || "09:00").split(":").map(Number);
  const [eh, em] = (document.getElementById("newRoutineEnd").value || "10:00").split(":").map(Number);
  const blockType = document.getElementById("newRoutineType").value;
  const alarmEnabled = document.getElementById("newRoutineAlarm").checked;
  const voiceEnabled = document.getElementById("newRoutineVoice").checked;

  if (isLinkedMode()) {
    await sendLinkedCommand({
      type: "ROUTINE_CREATE", title, startHour: sh, startMinute: sm, endHour: eh, endMinute: em,
      blockType, alarmEnabled, voiceEnabled, daysOfWeekMask: 127
    });
  } else if (currentUser) {
    const now = Date.now();
    await setDoc(doc(db, "users", currentUser.uid, "schedule_blocks", `web_${now}`), {
      userId: currentUser.uid, localId: Math.floor(now / 1000),
      startHour: sh, startMinute: sm, endHour: eh, endMinute: em,
      title: title.slice(0, 160), description: "", blockType,
      isCommitted: true, sortOrder: state.routines.length,
      alarmEnabled, voiceEnabled, completedDateKey: "", specificDateKey: "",
      daysOfWeekMask: 127, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    });
    showToast(t("savedCloud"));
  }
  document.getElementById("newRoutineTitle").value = "";
}

async function toggleRoutineDone(block) {
  if (isLinkedMode()) {
    await sendLinkedCommand({ type: "ROUTINE_TOGGLE_DONE", id: Number(block.id) });
  } else if (currentUser) {
    const today = todayDateKey();
    await updateDoc(doc(db, "users", currentUser.uid, "schedule_blocks", String(block.id)), {
      completedDateKey: block.completedDateKey === today ? "" : today,
      updatedAt: serverTimestamp()
    });
    showToast(t("savedCloud"));
  }
}

async function toggleRoutineFlag(block, key) {
  const nextVal = !block[key];
  if (isLinkedMode()) {
    await sendLinkedCommand({ type: "ROUTINE_TOGGLE_FLAGS", id: Number(block.id), [key]: nextVal });
  } else if (currentUser) {
    await updateDoc(doc(db, "users", currentUser.uid, "schedule_blocks", String(block.id)), {
      [key]: nextVal, updatedAt: serverTimestamp()
    });
    showToast(t("savedCloud"));
  }
}

async function deleteRoutine(blockId) {
  if (isLinkedMode()) {
    await sendLinkedCommand({ type: "ROUTINE_DELETE", id: Number(blockId) });
  } else if (currentUser) {
    await deleteDoc(doc(db, "users", currentUser.uid, "schedule_blocks", String(blockId)));
    showToast(t("savedCloud"));
  }
}

async function toggleBlocked(appItem) {
  if (isLinkedMode()) {
    await sendLinkedCommand({
      type: "BLOCKED_TOGGLE",
      packageName: appItem.packageName,
      appLabel: appItem.appLabel || appItem.packageName,
      isBlocked: !appItem.isBlocked
    });
  } else if (currentUser) {
    await updateDoc(doc(db, "users", currentUser.uid, "blocked_apps", String(appItem.id)), {
      isBlocked: !appItem.isBlocked, updatedAt: serverTimestamp()
    });
    showToast(t("savedCloud"));
  }
}

async function setAppLimit(appItem, minutes) {
  const clamped = Math.min(480, Math.max(0, minutes));
  if (isLinkedMode()) {
    await sendLinkedCommand({
      type: "BLOCKED_SET_LIMIT",
      packageName: appItem.packageName,
      appLabel: appItem.appLabel || appItem.packageName,
      dailyLimitMinutes: clamped
    });
  } else if (currentUser) {
    await updateDoc(doc(db, "users", currentUser.uid, "blocked_apps", String(appItem.id)), {
      dailyLimitMinutes: clamped, updatedAt: serverTimestamp()
    });
    showToast(t("savedCloud"));
  }
}

async function saveGlobalSocialLimit(e) {
  e.preventDefault();
  const limitMinutes = Math.min(480, Math.max(0, parseInt(document.getElementById("globalSocialLimitInput").value, 10) || 0));
  if (isLinkedMode()) {
    await sendLinkedCommand({ type: "BLOCKED_GLOBAL_LIMIT", limitMinutes });
  } else if (currentUser) {
    try {
      await updateDoc(doc(db, "users", currentUser.uid, "settings", "preferences"), {
        dailySocialLimitMinutes: limitMinutes, updatedAt: serverTimestamp()
      });
      showToast(t("savedCloud"));
    } catch (_) {
      showToast("Backup once from Android app first to sync settings.");
    }
  }
}

async function saveDailyLogForm(e) {
  e.preventDefault();
  const completedToday = document.getElementById("logCompletedInput").value.trim();
  const failedToComplete = document.getElementById("logFailedInput").value.trim();
  const improveTomorrow = document.getElementById("logImproveInput").value.trim();
  const focusedWorkMinutes = Math.min(1440, Math.max(0, parseInt(document.getElementById("logFocusMin").value, 10) || 0));
  const socialMediaWastedMinutes = Math.min(1440, Math.max(0, parseInt(document.getElementById("logSocialMin").value, 10) || 0));

  if (isLinkedMode()) {
    await sendLinkedCommand({
      type: "LOG_SAVE", completedToday, failedToComplete, improveTomorrow, focusedWorkMinutes, socialMediaWastedMinutes
    });
  } else if (currentUser) {
    const dateKey = todayDateKey();
    await setDoc(doc(db, "users", currentUser.uid, "daily_logs", dateKey), {
      userId: currentUser.uid, dateKey,
      completedToday, failedToComplete, improveTomorrow,
      focusedWorkMinutes, socialMediaWastedMinutes,
      focusScoreSnapshot: state.logs[0]?.focusScoreSnapshot ?? 50,
      createdAt: serverTimestamp(), updatedAt: serverTimestamp()
    }, { merge: true });
    showToast(t("savedCloud"));
  }
}

async function saveSettingsForm(e) {
  e.preventDefault();
  const patch = {
    appThemeStyle: document.getElementById("setThemeSelect").value,
    uiLanguage: document.getElementById("setLanguageSelect").value,
    disciplineMode: document.getElementById("setDisciplineSelect").value,
    dailyFocusGoalMinutes: Math.min(720, Math.max(15, parseInt(document.getElementById("setFocusGoalInput").value, 10) || 180)),
    dailySocialLimitMinutes: Math.min(480, Math.max(0, parseInt(document.getElementById("setSocialLimitInput").value, 10) || 0)),
    blockingStartHour: Math.min(23, Math.max(0, parseInt(document.getElementById("setBlockStartHour").value, 10) || 7)),
    blockingEndHour: Math.min(23, Math.max(0, parseInt(document.getElementById("setBlockEndHour").value, 10) || 23)),
    blockingScheduleEnabled: document.getElementById("setBlockScheduleToggle").checked,
    quietHoursEnabled: document.getElementById("setQuietHoursToggle").checked,
    ttsEnabled: document.getElementById("setTtsToggle").checked,
    autoStartGuardOnFocus: document.getElementById("setAutoGuardToggle").checked,
    keepScreenOnDuringFocus: document.getElementById("setKeepScreenToggle").checked,
    allowEssentialCommunicationApps: document.getElementById("setProtectEssentialToggle").checked
  };

  document.documentElement.setAttribute("data-theme", patch.appThemeStyle);
  localStorage.setItem("fm_theme", patch.appThemeStyle);

  if (isLinkedMode()) {
    await sendLinkedCommand({ type: "SETTINGS_UPDATE", ...patch });
  } else if (currentUser) {
    try {
      await updateDoc(doc(db, "users", currentUser.uid, "settings", "preferences"), {
        ...patch, updatedAt: serverTimestamp()
      });
      showToast(t("savedCloud"));
    } catch (_) {
      showToast("Backup once from Android app first to sync settings.");
    }
  }
}

/* ==================== Webcam QR Scanner ==================== */
function stopQrScanner() {
  if (qrScanRaf) { cancelAnimationFrame(qrScanRaf); qrScanRaf = 0; }
  if (qrStream) {
    qrStream.getTracks().forEach(tr => { try { tr.stop(); } catch (_) {} });
    qrStream = null;
  }
  const v = document.getElementById("qrVideo");
  if (v) v.srcObject = null;
  const qrModal = document.getElementById("qrScannerModal");
  if (qrModal) qrModal.hidden = true;
}

async function startQrScanner() {
  showPairError("");
  if (!("BarcodeDetector" in window) || !navigator.mediaDevices?.getUserMedia) {
    showPairError(t("qrUnsupported"));
    return;
  }
  let detector;
  try {
    detector = new window.BarcodeDetector({ formats: ["qr_code"] });
  } catch (_) {
    showPairError(t("qrUnsupported"));
    return;
  }
  const modal = document.getElementById("qrScannerModal");
  const video = document.getElementById("qrVideo");
  modal.hidden = false;
  document.getElementById("qrScannerStatus").textContent = t("qrScanning");
  try {
    qrStream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" }, audio: false });
    video.srcObject = qrStream;
    await video.play();
  } catch (_) {
    stopQrScanner();
    showPairError(t("qrPermissionDenied"));
    return;
  }
  const tick = async () => {
    if (!qrStream || modal.hidden) return;
    if (video.readyState >= 2) {
      try {
        const codes = await detector.detect(video);
        for (const c of codes) {
          const code = extractCode(c.rawValue);
          if (code.length === 10) {
            stopQrScanner();
            await connectLinkedDevice(code);
            return;
          }
        }
      } catch (_) {}
    }
    qrScanRaf = requestAnimationFrame(tick);
  };
  qrScanRaf = requestAnimationFrame(tick);
}

/* ==================== Bootstrap ==================== */
document.addEventListener("DOMContentLoaded", () => {
  document.documentElement.setAttribute("data-theme", currentTheme);
  applyLang(lang);

  document.getElementById("dashLangToggle").addEventListener("click", () => applyLang(lang === "bn" ? "en" : "bn"));
  document.getElementById("dashLogOutBtn").addEventListener("click", handleLogOut);
  document.getElementById("dashSyncNowBtn").addEventListener("click", () => {
    if (isLinkedMode()) {
      sendLinkedCommand({ type: "SYNC_NOW" });
      showToast(t("cmdSent"));
    }
  });

  // Linked Device controls
  const keyInput = document.getElementById("pairKeyInput");
  keyInput.addEventListener("input", () => { keyInput.value = formatCode(keyInput.value); });
  document.getElementById("pairKeyForm").addEventListener("submit", async e => {
    e.preventDefault();
    await connectLinkedDevice(keyInput.value);
  });
  document.getElementById("pairScanQrBtn")?.addEventListener("click", startQrScanner);
  document.getElementById("qrCancelBtn")?.addEventListener("click", stopQrScanner);
  document.getElementById("qrScannerModal")?.addEventListener("click", e => {
    if (e.target.id === "qrScannerModal") stopQrScanner();
  });

  // Handle result if returning from redirect-based Google Sign-In
  getRedirectResult(auth).catch(err => {
    const errBox = document.getElementById("dashAuthError");
    if (!errBox || !err) return;
    if (err?.code === "auth/unauthorized-domain") {
      errBox.textContent = "Firebase Console → Authentication → Settings → Authorized domains-এ 'focusmaster-app.vercel.app' ডোমেইনটি যোগ করুন।";
    } else if (err?.code === "auth/popup-closed-by-user") {
      return;
    } else {
      errBox.textContent = err?.message || "Sign-in failed.";
    }
    errBox.hidden = false;
  });

  // Google Sign-In (auto-falls back to full-page redirect if browser blocks popups)
  document.getElementById("dashGoogleSignInBtn").addEventListener("click", async () => {
    const errBox = document.getElementById("dashAuthError");
    errBox.hidden = true;
    try {
      await signInWithPopup(auth, provider);
    } catch (err) {
      if (
        err?.code === "auth/popup-blocked" ||
        err?.code === "auth/cancelled-popup-request" ||
        err?.code === "auth/operation-not-supported-in-this-environment"
      ) {
        try {
          await signInWithRedirect(auth, provider);
          return;
        } catch (redirErr) {
          errBox.textContent = redirErr?.message || "Sign-in redirect failed.";
          errBox.hidden = false;
          return;
        }
      }
      if (err?.code === "auth/unauthorized-domain") {
        errBox.textContent = "Firebase Console → Authentication → Settings → Authorized domains-এ 'focusmaster-app.vercel.app' ডোমেইনটি যোগ করুন।";
      } else if (err?.code === "auth/popup-closed-by-user") {
        return;
      } else {
        errBox.textContent = err?.message || "Sign-in failed.";
      }
      errBox.hidden = false;
    }
  });

  // Focus Timer Controls (works on BOTH Linked phone AND standalone Browser!)
  document.querySelectorAll(".timer-preset-btn").forEach(btn => {
    btn.addEventListener("click", () => {
      const mins = parseInt(btn.dataset.mins, 10) || 25;
      document.getElementById("timerMinutesInput").value = String(mins);
      document.querySelectorAll(".timer-preset-btn").forEach(b => b.classList.toggle("active", b === btn));
      renderTimerBar();
    });
  });
  document.getElementById("timerMinutesInput").addEventListener("input", () => renderTimerBar());
  document.getElementById("timerNotifyBtn")?.addEventListener("click", async () => {
    if (!("Notification" in window)) {
      showToast(lang === "bn" ? "এই ব্রাউজারে ডেস্কটপ নোটিফিকেশন নেই।" : "Desktop notifications not supported in this browser.");
      return;
    }
    const perm = Notification.permission === "granted" ? "granted" : await Notification.requestPermission();
    updateNotifyBtnUI();
    if (perm === "granted") {
      playFocusChime();
      sendFocusDesktopNotification(
        "Focus Master Alerts Active",
        lang === "bn" ? "ফোকাস বা ব্রেক শেষ হলে আপনাকে জানানো হবে।" : "You will be notified when focus or break ends."
      );
    } else {
      showToast(lang === "bn" ? "ব্রাউজারে নোটিফিকেশন অনুমতি বন্ধ আছে।" : "Notifications blocked in browser settings.");
    }
  });
  updateNotifyBtnUI();

  document.getElementById("timerStartBtn").addEventListener("click", () => {
    const sel = document.getElementById("timerTaskSelect");
    const taskIdVal = sel.value;
    const taskTitle = sel.options[sel.selectedIndex]?.text || "Deep Focus Work";
    const minutes = Math.min(180, Math.max(1, parseInt(document.getElementById("timerMinutesInput").value, 10) || 25));
    if (isLinkedMode()) {
      sendLinkedCommand({ type: "FOCUS_START", taskId: taskIdVal ? Number(taskIdVal) : -1, minutes, breakMinutes: 5 });
      return;
    }
    stopLocalTimerInterval();
    localTimer = {
      isRunning: true, isPaused: false, isBreakPhase: false,
      taskTitle, plannedSeconds: minutes * 60, remainingSeconds: minutes * 60,
      breakRemainingSeconds: 5 * 60,
      intervalId: setInterval(tickLocalTimer, 1000)
    };
    renderTimerBar();
  });
  document.getElementById("timerPauseBtn").addEventListener("click", () => {
    if (isLinkedMode()) { sendLinkedCommand({ type: "FOCUS_PAUSE" }); return; }
    localTimer.isPaused = true;
    renderTimerBar();
  });
  document.getElementById("timerResumeBtn").addEventListener("click", () => {
    if (isLinkedMode()) { sendLinkedCommand({ type: "FOCUS_RESUME" }); return; }
    localTimer.isPaused = false;
    renderTimerBar();
  });
  document.getElementById("timerEndBtn").addEventListener("click", () => {
    if (isLinkedMode()) { sendLinkedCommand({ type: "FOCUS_END" }); return; }
    stopLocalTimerInterval();
    localTimer.isRunning = false; localTimer.isPaused = false; localTimer.isBreakPhase = false;
    renderTimerBar();
  });
  document.getElementById("timerSkipBreakBtn").addEventListener("click", () => {
    if (isLinkedMode()) { sendLinkedCommand({ type: "FOCUS_SKIP_BREAK" }); return; }
    stopLocalTimerInterval();
    localTimer.isRunning = false; localTimer.isBreakPhase = false;
    renderTimerBar();
  });

  // Home Quick Actions
  document.getElementById("homeQuickStartBtn")?.addEventListener("click", () => switchTab("focus"));
  document.getElementById("homeQuickAddTaskBtn")?.addEventListener("click", () => {
    switchTab("tasks");
    setTimeout(() => document.getElementById("newTaskTitle")?.focus(), 120);
  });
  document.getElementById("homeSeeAllTasksBtn")?.addEventListener("click", () => switchTab("tasks"));
  document.getElementById("homeSeeAllRoutineBtn")?.addEventListener("click", () => switchTab("routine"));

  initThemePickers();

  // Forms
  document.getElementById("dashAddTaskForm").addEventListener("submit", addTaskFromForm);
  document.getElementById("editTaskForm").addEventListener("submit", saveEditedTask);
  document.getElementById("editTaskCancelBtn").addEventListener("click", () => {
    editingTask = null;
    document.getElementById("editTaskModal").hidden = true;
  });
  document.getElementById("editTaskModal").addEventListener("click", e => {
    if (e.target.id === "editTaskModal") {
      editingTask = null;
      document.getElementById("editTaskModal").hidden = true;
    }
  });
  document.getElementById("dashAddRoutineForm").addEventListener("submit", addRoutineFromForm);
  document.getElementById("globalSocialLimitForm").addEventListener("submit", saveGlobalSocialLimit);
  document.getElementById("dashDailyLogForm").addEventListener("submit", saveDailyLogForm);
  document.getElementById("dashSettingsForm").addEventListener("submit", saveSettingsForm);

  // Filters & Tabs (syncs desktop rail + mobile bottom bar!)
  document.getElementById("taskSearchInput").addEventListener("input", e => {
    taskSearch = e.target.value;
    renderTasks();
  });
  document.querySelectorAll("[data-tfilter]").forEach(btn => {
    btn.addEventListener("click", () => {
      taskFilter = btn.dataset.tfilter;
      document.querySelectorAll("[data-tfilter]").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      renderTasks();
    });
  });
  document.querySelectorAll(".dash-tabs .filter-tab").forEach(btn => {
    btn.addEventListener("click", () => switchTab(btn.dataset.tab));
  });

  // Personal Hub tabs, forms & export
  initPersonalHubBindings();

  // Restore Linked Device session from URL hash (#link=...) or sessionStorage (auto-clears on tab close!)
  const hashCode = getHashLinkCode();
  let savedCode = "";
  try {
    const raw = sessionStorage.getItem(SESSION_STORE_KEY);
    if (raw) savedCode = JSON.parse(raw)?.code || "";
  } catch (_) {}

  if (hashCode || savedCode) {
    isLinking = true;
    applyUiMode();
    connectLinkedDevice(hashCode || savedCode, { silentRestore: !hashCode });
  }

  onAuthStateChanged(auth, user => {
    currentUser = user;
    if (linkedCtx || isLinking) return;
    if (!user) {
      clearSubscriptions();
      applyUiMode();
      return;
    }
    const name = user.displayName || "Focus User";
    document.getElementById("dashUserName").textContent = name;
    document.getElementById("dashUserSubtitle").textContent = user.email || "";
    const photoEl = document.getElementById("dashUserPhoto");
    const initEl = document.getElementById("dashUserInitial");
    if (user.photoURL) {
      photoEl.src = user.photoURL;
      photoEl.hidden = false;
      initEl.hidden = true;
    } else {
      initEl.textContent = name.trim().charAt(0).toUpperCase() || "F";
      photoEl.hidden = true;
      initEl.hidden = false;
    }
    applyUiMode();
    subscribeUserData(user.uid);
  });
});

/* ==================== Personal Hub Sync & Render (Wallet, Clients, Notes, Events) ==================== */
const CURRENCY_SYMBOLS = { USD: "$", EUR: "€", GBP: "£", CAD: "CA$", BDT: "৳" };

function fmtCur(amount, code = "USD") {
  const n = Number(amount) || 0;
  const numStr = n % 1 === 0 ? n.toLocaleString("en-US") : n.toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  const key = String(code || "USD").trim().toUpperCase();
  return CURRENCY_SYMBOLS[key] ? `${CURRENCY_SYMBOLS[key]}${numStr}` : `${key} ${numStr}`;
}

function fmtBdt(amount) {
  return fmtCur(amount, "BDT");
}

function groupedHubAmounts(list, selector, fallback = "USD") {
  const map = new Map();
  list.forEach(c => {
    const val = Number(selector(c)) || 0;
    if (val <= 0) return;
    const cur = String(c.currency || fallback).trim().toUpperCase() || fallback;
    map.set(cur, (map.get(cur) || 0) + val);
  });
  if (map.size === 0) return fmtCur(0, fallback);
  return Array.from(map.entries()).map(([k, v]) => fmtCur(v, k)).join(" · ");
}

async function persistPersonalHub() {
  if (!currentUser) {
    showToast(lang === "bn" ? "সিঙ্ক করতে Gmail দিয়ে লগইন করুন।" : "Sign in with Gmail to sync Personal Hub.");
    return;
  }
  const hubJson = JSON.stringify(state.hub);
  if (hubJson.length > 390000) {
    showToast("Personal Hub size limit reached (400 KB).");
    return;
  }
  const ref = doc(db, "users", currentUser.uid, "personal_hub", "snapshot");
  const payload = {
    userId: currentUser.uid,
    hubJson,
    updatedAtMillis: Date.now(),
    createdAt: state.hubCreatedAt || serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  await setDoc(ref, payload);
  showToast(t("savedCloud"));
}

function downloadTextFile(filename, content, mime) {
  const blob = new Blob([content], { type: mime });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

function csvCell(v) {
  return `"${String(v ?? "").replace(/"/g, '""').replace(/[\r\n]+/g, " ")}"`;
}

function renderPersonalHub() {
  renderHubWallet();
  renderHubClients();
  renderHubNotes();
  renderHubEvents();
}

function renderHubWallet() {
  const sumEl = document.getElementById("hubWalletSummary");
  const listEl = document.getElementById("hubWalletList");
  if (!sumEl || !listEl) return;
  const items = [...state.hub.finance].sort((a, b) => (b.dateMillis || 0) - (a.dateMillis || 0));
  const income = items.filter(e => e.type === "INCOME").reduce((s, e) => s + (Number(e.amount) || 0), 0);
  const expense = items.filter(e => e.type === "EXPENSE").reduce((s, e) => s + (Number(e.amount) || 0), 0);
  const balance = income - expense;

  sumEl.innerHTML = "";
  [
    ["is-income", lang === "bn" ? "আয়" : "Income", fmtBdt(income)],
    ["is-expense", lang === "bn" ? "খরচ" : "Expense", fmtBdt(expense)],
    ["is-balance", lang === "bn" ? "ব্যালেন্স" : "Balance", fmtBdt(balance)]
  ].forEach(([cls, lbl, val]) => {
    const box = el("div", `hub-kpi-box ${cls}`);
    box.appendChild(el("small", "", lbl));
    box.appendChild(el("strong", "", val));
    sumEl.appendChild(box);
  });

  listEl.innerHTML = "";
  if (items.length === 0) {
    listEl.appendChild(el("p", "dash-muted-text", lang === "bn" ? "কোনো লেনদেন নেই।" : "No wallet entries yet."));
    return;
  }
  items.slice(0, 60).forEach(entry => {
    const row = el("div", "hub-item-row");
    const main = el("div", "hub-item-main");
    main.appendChild(el("div", "hub-item-title", entry.categoryKey || entry.type));
    const dStr = entry.dateMillis ? new Date(entry.dateMillis).toLocaleDateString() : "";
    main.appendChild(el("div", "hub-item-sub", [dStr, entry.personName, entry.note].filter(Boolean).join(" • ")));
    row.appendChild(main);

    const actions = el("div", "hub-item-actions");
    const isDue = entry.type === "DUE_TO_PAY" || entry.type === "DUE_TO_RECEIVE";
    const amtCls = entry.type === "INCOME" ? "is-income" : entry.type === "EXPENSE" ? "is-expense" : "is-due";
    const sign = entry.type === "INCOME" ? "+" : entry.type === "EXPENSE" ? "-" : "";
    actions.appendChild(el("span", `hub-amount-tag ${amtCls}`, `${sign}${fmtBdt(entry.amount)}`));

    if (isDue) {
      const payBtn = el("button", "hub-status-btn is-paid", entry.type === "DUE_TO_PAY" ? "Paid" : "Received");
      payBtn.type = "button";
      payBtn.addEventListener("click", async () => {
        entry.type = entry.type === "DUE_TO_PAY" ? "EXPENSE" : "INCOME";
        entry.isSettled = true;
        entry.dateMillis = Date.now();
        await persistPersonalHub();
      });
      actions.appendChild(payBtn);
    }

    const delBtn = el("button", "btn btn-sm btn-danger-outline", "×");
    delBtn.type = "button";
    delBtn.addEventListener("click", async () => {
      state.hub.finance = state.hub.finance.filter(x => x.id !== entry.id);
      await persistPersonalHub();
    });
    actions.appendChild(delBtn);
    row.appendChild(actions);
    listEl.appendChild(row);
  });
}

function renderHubClients() {
  const listEl = document.getElementById("hubClientList");
  if (!listEl) return;
  const all = state.hub.clients;
  const clientDue = c => Math.max(0, (Number(c.totalBill) || 0) - (c.payments || []).reduce((s, p) => s + (Number(p.amount) || 0), 0));
  const clientPaid = c => (c.payments || []).reduce((s, p) => s + (Number(p.amount) || 0), 0);
  const dueList = all.filter(c => clientDue(c) > 0);
  const paidList = all.filter(c => (Number(c.totalBill) || 0) > 0 && clientDue(c) <= 0);
  const fallback = all[0]?.currency || "USD";

  const setStat = (id, label, count, amountStr) => {
    const b = document.getElementById(id);
    if (!b) return;
    b.innerHTML = "";
    b.appendChild(el("span", "hs-label", `${label} (${count})`));
    b.appendChild(el("span", "hs-amount", amountStr));
  };
  setStat("hubClientStatAll", lang === "bn" ? "মোট" : "Total", all.length, groupedHubAmounts(all, c => c.totalBill, fallback));
  setStat("hubClientStatDue", lang === "bn" ? "বাকি" : "Due", dueList.length, groupedHubAmounts(dueList, clientDue, fallback));
  setStat("hubClientStatPaid", lang === "bn" ? "পরিশোধ" : "Paid", paidList.length, groupedHubAmounts(all, clientPaid, fallback));

  const shown = hubClientFilter === "due" ? dueList : hubClientFilter === "paid" ? paidList : all;
  listEl.innerHTML = "";
  if (shown.length === 0) {
    listEl.appendChild(el("p", "dash-muted-text", lang === "bn" ? "কোনো ক্লায়েন্ট নেই।" : "No clients found."));
    return;
  }
  shown.forEach(c => {
    const row = el("div", "hub-item-row");
    const main = el("div", "hub-item-main");
    main.appendChild(el("div", "hub-item-title", c.name));
    main.appendChild(el("div", "hub-item-sub", [c.countryCode, c.contact, c.notes].filter(Boolean).join(" • ")));
    row.appendChild(main);

    const actions = el("div", "hub-item-actions");
    actions.appendChild(el("span", "hub-amount-tag", fmtCur(c.totalBill, c.currency)));
    const isPaid = (Number(c.totalBill) || 0) > 0 && clientDue(c) <= 0;
    const statusBtn = el("button", `hub-status-btn ${isPaid ? "is-paid" : "is-unpaid"}`, isPaid ? "Paid" : "Unpaid");
    statusBtn.type = "button";
    statusBtn.addEventListener("click", async () => {
      if ((Number(c.totalBill) || 0) <= 0) return;
      c.payments = isPaid ? [] : [{ id: Date.now(), amount: Number(c.totalBill), note: "Paid", dateMillis: Date.now() }];
      await persistPersonalHub();
    });
    actions.appendChild(statusBtn);

    const delBtn = el("button", "btn btn-sm btn-danger-outline", "×");
    delBtn.type = "button";
    delBtn.addEventListener("click", async () => {
      state.hub.clients = state.hub.clients.filter(x => x.id !== c.id);
      await persistPersonalHub();
    });
    actions.appendChild(delBtn);
    row.appendChild(actions);
    listEl.appendChild(row);
  });
}

function renderHubNotes() {
  const listEl = document.getElementById("hubNoteList");
  if (!listEl) return;
  const q = hubNoteSearch.trim().toLowerCase();
  const shown = [...state.hub.notes]
    .filter(n => !q || String(n.title || "").toLowerCase().includes(q) || String(n.content || "").toLowerCase().includes(q))
    .sort((a, b) => (Number(Boolean(b.isPinned)) - Number(Boolean(a.isPinned))) || ((b.updatedAtMillis || 0) - (a.updatedAtMillis || 0)));

  listEl.innerHTML = "";
  if (shown.length === 0) {
    listEl.appendChild(el("p", "dash-muted-text", lang === "bn" ? "কোনো নোট নেই।" : "No notes yet."));
    return;
  }
  shown.forEach(n => {
    const row = el("div", "dash-card");
    const head = el("div", "dash-card-head");
    head.appendChild(el("h3", "", `${n.isPinned ? "📌 " : ""}${n.title}`));
    const btns = el("div", "hub-item-actions");
    const pinBtn = el("button", "btn btn-sm btn-secondary", n.isPinned ? "Unpin" : "Pin");
    pinBtn.type = "button";
    pinBtn.addEventListener("click", async () => {
      n.isPinned = !n.isPinned;
      await persistPersonalHub();
    });
    const delBtn = el("button", "btn btn-sm btn-danger-outline", "×");
    delBtn.type = "button";
    delBtn.addEventListener("click", async () => {
      state.hub.notes = state.hub.notes.filter(x => x.id !== n.id);
      await persistPersonalHub();
    });
    btns.appendChild(pinBtn);
    btns.appendChild(delBtn);
    head.appendChild(btns);
    row.appendChild(head);
    if (n.content) row.appendChild(el("p", "hub-note-body", n.content));
    listEl.appendChild(row);
  });
}

function renderHubEvents() {
  const listEl = document.getElementById("hubEventList");
  if (!listEl) return;
  const shown = [...state.hub.events].sort((a, b) => (a.dateMillis || 0) - (b.dateMillis || 0));
  listEl.innerHTML = "";
  if (shown.length === 0) {
    listEl.appendChild(el("p", "dash-muted-text", lang === "bn" ? "কোনো ইভেন্ট নেই।" : "No events scheduled."));
    return;
  }
  const todayStart = new Date(); todayStart.setHours(0, 0, 0, 0);
  shown.forEach(ev => {
    const d = new Date(ev.dateMillis || Date.now());
    const evStart = new Date(d); evStart.setHours(0, 0, 0, 0);
    const diffDays = Math.round((evStart.getTime() - todayStart.getTime()) / 86400000);
    const countdown = diffDays === 0 ? (lang === "bn" ? "আজ" : "Today")
      : diffDays === 1 ? (lang === "bn" ? "আগামীকাল" : "Tomorrow")
      : diffDays > 1 ? `${diffDays}d` : `${-diffDays}d ago`;

    const row = el("div", "hub-item-row");
    const main = el("div", "hub-item-main");
    main.appendChild(el("div", "hub-item-title", ev.title));
    main.appendChild(el("div", "hub-item-sub", [d.toLocaleString(), ev.note].filter(Boolean).join(" • ")));
    row.appendChild(main);

    const actions = el("div", "hub-item-actions");
    actions.appendChild(el("span", `dash-pill ${diffDays < 0 ? "" : "pill-amber"}`, countdown));
    const delBtn = el("button", "btn btn-sm btn-danger-outline", "×");
    delBtn.type = "button";
    delBtn.addEventListener("click", async () => {
      state.hub.events = state.hub.events.filter(x => x.id !== ev.id);
      await persistPersonalHub();
    });
    actions.appendChild(delBtn);
    row.appendChild(actions);
    listEl.appendChild(row);
  });
}

function initPersonalHubBindings() {
  document.querySelectorAll("[data-hubtab]").forEach(btn => {
    btn.addEventListener("click", () => {
      activeHubTab = btn.dataset.hubtab;
      document.querySelectorAll("[data-hubtab]").forEach(b => b.classList.toggle("active", b.dataset.hubtab === activeHubTab));
      document.getElementById("hubPaneWallet").hidden = activeHubTab !== "wallet";
      document.getElementById("hubPaneClients").hidden = activeHubTab !== "clients";
      document.getElementById("hubPaneNotes").hidden = activeHubTab !== "notes";
      document.getElementById("hubPaneEvents").hidden = activeHubTab !== "events";
    });
  });

  document.querySelectorAll("[data-cfilter]").forEach(btn => {
    btn.addEventListener("click", () => {
      hubClientFilter = btn.dataset.cfilter;
      document.querySelectorAll("[data-cfilter]").forEach(b => b.classList.toggle("active", b.dataset.cfilter === hubClientFilter));
      renderHubClients();
    });
  });

  document.getElementById("hubNoteSearch")?.addEventListener("input", e => {
    hubNoteSearch = e.target.value;
    renderHubNotes();
  });

  const dateInput = document.getElementById("hubFinDate");
  if (dateInput && !dateInput.value) dateInput.value = todayDateKey();

  document.getElementById("hubWalletForm")?.addEventListener("submit", async e => {
    e.preventDefault();
    const amount = parseFloat(document.getElementById("hubFinAmount").value);
    if (!amount || amount <= 0) return;
    const rawDate = document.getElementById("hubFinDate").value;
    const dateMillis = rawDate ? new Date(`${rawDate}T12:00:00`).getTime() : Date.now();
    state.hub.finance.unshift({
      id: Date.now(),
      type: document.getElementById("hubFinType").value,
      amount,
      categoryKey: document.getElementById("hubFinCategory").value.trim() || "OTHER",
      personName: document.getElementById("hubFinPerson").value.trim(),
      note: document.getElementById("hubFinNote").value.trim(),
      dateMillis,
      isSettled: false
    });
    e.target.reset();
    if (dateInput) dateInput.value = todayDateKey();
    await persistPersonalHub();
  });

  document.getElementById("hubClientForm")?.addEventListener("submit", async e => {
    e.preventDefault();
    const name = document.getElementById("hubClName").value.trim();
    if (!name) return;
    const bill = Math.max(0, parseFloat(document.getElementById("hubClBill").value) || 0);
    const paid = document.getElementById("hubClPaid").checked;
    state.hub.clients.unshift({
      id: Date.now(),
      name,
      countryCode: document.getElementById("hubClCountry").value.trim() || "US",
      contact: document.getElementById("hubClContact").value.trim(),
      notes: "",
      totalBill: bill,
      currency: document.getElementById("hubClCurrency").value || "USD",
      payments: paid && bill > 0 ? [{ id: Date.now() + 1, amount: bill, note: "Paid", dateMillis: Date.now() }] : [],
      createdAtMillis: Date.now()
    });
    e.target.reset();
    await persistPersonalHub();
  });

  document.getElementById("hubNoteForm")?.addEventListener("submit", async e => {
    e.preventDefault();
    const title = document.getElementById("hubNoteTitle").value.trim();
    if (!title) return;
    state.hub.notes.unshift({
      id: Date.now(),
      title,
      content: document.getElementById("hubNoteContent").value.trim(),
      tag: "",
      isPinned: false,
      updatedAtMillis: Date.now()
    });
    e.target.reset();
    await persistPersonalHub();
  });

  document.getElementById("hubEventForm")?.addEventListener("submit", async e => {
    e.preventDefault();
    const title = document.getElementById("hubEvTitle").value.trim();
    const dtVal = document.getElementById("hubEvDateTime").value;
    if (!title || !dtVal) return;
    state.hub.events.push({
      id: Date.now(),
      title,
      dateMillis: new Date(dtVal).getTime(),
      category: "",
      note: document.getElementById("hubEvNote").value.trim()
    });
    e.target.reset();
    await persistPersonalHub();
  });

  document.getElementById("hubExportBtn")?.addEventListener("click", () => {
    if (activeHubTab === "wallet") {
      const header = "Date,Type,Category,Amount,Person,Note,Settled";
      const rows = state.hub.finance.map(e =>
        [new Date(e.dateMillis || Date.now()).toISOString().slice(0, 10), e.type, e.categoryKey, e.amount, e.personName, e.note, e.isSettled].map(csvCell).join(",")
      );
      downloadTextFile("wallet_export.csv", [header, ...rows].join("\n"), "text/csv;charset=utf-8");
    } else if (activeHubTab === "clients") {
      const header = "Name,Country,Contact,Currency,TotalBill,Paid,Due";
      const rows = state.hub.clients.map(c => {
        const paid = (c.payments || []).reduce((s, p) => s + (Number(p.amount) || 0), 0);
        const due = Math.max(0, (Number(c.totalBill) || 0) - paid);
        return [c.name, c.countryCode, c.contact, c.currency, c.totalBill, paid, due].map(csvCell).join(",");
      });
      downloadTextFile("clients_export.csv", [header, ...rows].join("\n"), "text/csv;charset=utf-8");
    } else if (activeHubTab === "notes") {
      const txt = state.hub.notes.map(n => `${n.title}\n${n.content || ""}`).join("\n\n---\n\n");
      downloadTextFile("notes_export.txt", txt, "text/plain;charset=utf-8");
    } else {
      const txt = state.hub.events.map(ev => `${ev.title}\n${new Date(ev.dateMillis || 0).toLocaleString()}\n${ev.note || ""}`).join("\n\n");
      downloadTextFile("events_export.txt", txt, "text/plain;charset=utf-8");
    }
  });
}
