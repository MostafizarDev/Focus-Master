import { initializeApp } from "https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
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
    tabTasks: "টাস্ক",
    tabRoutine: "রুটিন",
    tabBlocker: "অ্যাপ ব্লকার",
    tabReports: "রিপোর্ট ও লগ",
    tabSettings: "সেটিংস",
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
    tabTasks: "Tasks",
    tabRoutine: "Routine",
    tabBlocker: "App Blocker",
    tabReports: "Reports & Logs",
    tabSettings: "Settings",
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
  settings: null
};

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
    return;
  }

  loading.hidden = true;
  authCard.hidden = true;
  content.hidden = false;
  logOutBtn.hidden = false;
  syncNowBtn.hidden = !isLinked;
  syncPill.textContent = isLinked ? "● Linked PC • Live" : "● Cloud • Live";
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

  unsubscribers.push(
    onSnapshot(query(collection(db, "users", uid, "tasks")), snap => {
      state.tasks = snap.docs
        .map(d => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (b.updatedAtMillis || 0) - (a.updatedAtMillis || 0));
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
}

/* ==================== Renderers ==================== */
function renderKpis() {
  const mode = state.settings?.disciplineMode || "NORMAL";
  document.getElementById("dashModePill").textContent = mode;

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

  const tm = state.timer;
  const isActive = Boolean(tm && (tm.isRunning || tm.isBreakPhase));
  badge.classList.remove("is-paused", "is-break");

  if (!isActive) {
    badge.textContent = "READY";
    titleEl.textContent = "Deep Focus Session";
    clockEl.textContent = `${pad2(minInput.value || 25)}:00`;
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
    clockEl.textContent = formatMmSs(tm.breakRemainingSeconds);
    pauseBtn.hidden = true;
    resumeBtn.hidden = true;
    skipBreakBtn.hidden = false;
  } else if (tm.isPaused) {
    badge.textContent = "PAUSED";
    badge.classList.add("is-paused");
    clockEl.textContent = formatMmSs(tm.remainingSeconds);
    pauseBtn.hidden = true;
    resumeBtn.hidden = false;
    skipBreakBtn.hidden = true;
  } else {
    badge.textContent = "FOCUSING";
    clockEl.textContent = formatMmSs(tm.remainingSeconds);
    pauseBtn.hidden = false;
    resumeBtn.hidden = true;
    skipBreakBtn.hidden = true;
  }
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

  if (!filtered.length) {
    list.appendChild(el("div", "dash-empty", t("noTasks")));
    return;
  }

  filtered.forEach(task => {
    const isDone = task.status === "COMPLETED";
    const row = el("article", `dash-item${isDone ? " is-done" : ""}`);
    const main = el("div", "dash-item-main");
    main.appendChild(el("h4", "dash-item-title", task.title || "Untitled"));
    if (task.description) main.appendChild(el("p", "dash-item-desc", task.description));

    const meta = el("div", "dash-item-meta");
    if (task.mandatory) meta.appendChild(el("span", "dash-badge req", "REQUIRED"));
    const prioClass = task.priority === "CRITICAL" ? "req" : task.priority === "HIGH" ? "high" : "";
    meta.appendChild(el("span", `dash-badge ${prioClass}`.trim(), task.priority || "MEDIUM"));
    meta.appendChild(el("span", "dash-badge", `${task.estimatedMinutes || 30}m`));
    if (task.recurrence && task.recurrence !== "NONE") meta.appendChild(el("span", "dash-badge", task.recurrence));
    if (task.category) meta.appendChild(el("span", "", String(task.category).replace(/_/g, " ")));
    main.appendChild(meta);

    const actions = el("div", "dash-item-actions");
    const toggleBtn = el("button", "dash-icon-btn", isDone ? "↺" : "✓");
    toggleBtn.type = "button";
    toggleBtn.title = isDone ? "Mark pending" : "Mark completed";
    toggleBtn.addEventListener("click", () => toggleTaskDone(task));

    const editBtn = el("button", "dash-icon-btn", "✎");
    editBtn.type = "button";
    editBtn.title = "Edit task";
    editBtn.addEventListener("click", () => openEditTaskModal(task));

    const delBtn = el("button", "dash-icon-btn del", "🗑");
    delBtn.type = "button";
    delBtn.title = "Delete task";
    delBtn.addEventListener("click", () => removeTask(task.id));

    actions.append(toggleBtn, editBtn, delBtn);
    row.append(main, actions);
    list.appendChild(row);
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
    const row = el("article", `dash-item${doneToday ? " is-done" : ""}`);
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

  // Google Sign-In
  document.getElementById("dashGoogleSignInBtn").addEventListener("click", async () => {
    const errBox = document.getElementById("dashAuthError");
    errBox.hidden = true;
    try {
      await signInWithPopup(auth, provider);
    } catch (err) {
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

  // Focus Timer Controls
  document.getElementById("timerStartBtn").addEventListener("click", () => {
    if (!isLinkedMode()) { showToast(t("timerLinkHint")); return; }
    const taskIdVal = document.getElementById("timerTaskSelect").value;
    const minutes = Math.min(180, Math.max(1, parseInt(document.getElementById("timerMinutesInput").value, 10) || 25));
    sendLinkedCommand({ type: "FOCUS_START", taskId: taskIdVal ? Number(taskIdVal) : -1, minutes, breakMinutes: 5 });
  });
  document.getElementById("timerPauseBtn").addEventListener("click", () => sendLinkedCommand({ type: "FOCUS_PAUSE" }));
  document.getElementById("timerResumeBtn").addEventListener("click", () => sendLinkedCommand({ type: "FOCUS_RESUME" }));
  document.getElementById("timerEndBtn").addEventListener("click", () => sendLinkedCommand({ type: "FOCUS_END" }));
  document.getElementById("timerSkipBreakBtn").addEventListener("click", () => sendLinkedCommand({ type: "FOCUS_SKIP_BREAK" }));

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

  // Filters & Tabs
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
    btn.addEventListener("click", () => {
      document.querySelectorAll(".dash-tabs .filter-tab").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      document.querySelectorAll(".dash-panel").forEach(p => { p.hidden = true; });
      const target = document.getElementById(`panel-${btn.dataset.tab}`);
      if (target) target.hidden = false;
    });
  });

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
