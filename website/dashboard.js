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
const PAIR_COLLECTION = "pair_sessions";

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DATABASE_ID);
const provider = new GoogleAuthProvider();
provider.setCustomParameters({ prompt: "select_account" });

const DASH_I18N = {
  bn: {
    liveBadge: "LIVE",
    backHome: "← হোম",
    signOut: "সাইন আউট",
    refreshPair: "↻ রিফ্রেশ",
    disconnectPair: "ডিসকানেক্ট",
    loading: "ক্লাউড সংযোগ পরীক্ষা করা হচ্ছে...",
    authTag: "Firebase Cloud Sync",
    authTitle: "আপনার Focus Master লাইভ ড্যাশবোর্ড",
    authDesc:
      "মোবাইল অ্যাপে যে Google অ্যাকাউন্ট দিয়ে Cloud Backup চালু করেছেন, সেই অ্যাকাউন্ট দিয়ে সাইন ইন করুন। সাথে সাথে আপনার টাস্ক, রুটিন, ফোকাস স্কোর ও ব্লকড অ্যাপস এখানে লাইভ দেখতে ও বদলাতে পারবেন।",
    signInBtn: "Google দিয়ে সাইন ইন করুন",
    orDivider: "অথবা",
    pairTitle: "QR বা Temporary Key দিয়ে PC কানেক্ট করুন",
    pairDesc:
      "মোবাইল অ্যাপে Settings → Cloud Sync → Connect PC থেকে পাওয়া ১০-অক্ষরের কোডটি লিখুন অথবা QR কোড স্ক্যান করুন (সুরক্ষিত AES-256 এনক্রিপ্টেড, ১০ মিনিট মেয়াদ)।",
    pairConnectBtn: "কানেক্ট",
    scanQrBtn: "ওয়েবক্যাম দিয়ে QR স্ক্যান করুন",
    readOnlyNote:
      "আপনি Temporary Key / QR দিয়ে Read-Only মোডে যুক্ত আছেন। টাস্ক যোগ, এডিট বা ডিলিট করতে উপরে ডিসকানেক্ট করে Google দিয়ে সাইন ইন করুন।",
    qrModalTitle: "QR কোড স্ক্যান করুন",
    qrModalHint: "মোবাইল অ্যাপে দেখানো Focus Master QR কোডটি ক্যামেরার সামনে ধরুন।",
    cancel: "বাতিল",
    authPrivacy:
      "নিরাপত্তা: আপনার ডেটা শুধুমাত্র ভেরিফায়েড Google অ্যাকাউন্ট অথবা আপনার দেওয়া এনক্রিপ্টেড Temporary Key দিয়েই খোলা যাবে।",
    kpiScore: "সর্বশেষ ফোকাস স্কোর",
    kpiNoLog: "এখনো লগ নেই",
    kpiTasks: "বাকি টাস্ক",
    kpiFocusGoal: "দৈনিক ফোকাস গোল",
    kpiBlocked: "ব্লকড অ্যাপস",
    emptySyncHint:
      "আপনার অ্যাকাউন্টে এখনো ক্লাউড ব্যাকআপ ডেটা পাওয়া যায়নি। মোবাইল অ্যাপে Settings → Cloud Sync & Backup → Backup Now চাপলেই সব টাস্ক, রুটিন ও রিপোর্ট এখানে সাথে সাথে চলে আসবে!",
    tabTasks: "টাস্ক",
    tabRoutine: "রুটিন",
    tabReports: "রিপোর্ট ও সেশন",
    tabBlocker: "ব্লকড অ্যাপস",
    addTaskTitle: "নতুন টাস্ক যোগ করুন",
    taskPlaceholder: "টাস্কের নাম লিখুন...",
    mandatoryLabel: "Required",
    addBtn: "+ যোগ করুন",
    filterAll: "সব",
    filterLeft: "বাকি",
    filterDone: "সম্পন্ন",
    dailyLogsHeading: "ডেইলি লগ ও ফোকাস স্কোর",
    sessionsHeading: "সাম্প্রতিক ফোকাস সেশন",
    noTasks: "কোনো টাস্ক পাওয়া যায়নি।",
    noRoutine: "কোনো রুটিন ব্লক এখনো সিঙ্ক হয়নি।",
    noLogs: "কোনো ডেইলি লগ এখনো পাওয়া যায়নি।",
    noSessions: "কোনো ফোকাস সেশন এখনো পাওয়া যায়নি।",
    noBlocked: "কোনো ব্লকড অ্যাপ এখনো সিঙ্ক হয়নি।",
    taskAdded: "টাস্ক ক্লাউডে সেভ হয়েছে!",
    taskUpdated: "টাস্ক আপডেট হয়েছে।",
    taskDeleted: "টাস্ক মুছে ফেলা হয়েছে।",
    pairInvalidKey: "সঠিক ১০-অক্ষরের Temporary Key দিন (যেমন: XXXX-XXXX-XX)।",
    pairNotFound: "এই Key টি পাওয়া যায়নি অথবা মেয়াদ শেষ হয়ে গেছে। মোবাইল অ্যাপ থেকে নতুন Key তৈরি করুন।",
    pairExpired: "এই সেশনের মেয়াদ শেষ হয়েছে। মোবাইল অ্যাপ থেকে Refresh দিয়ে নতুন Key নিন।",
    pairDecryptFail: "সেশন ডিক্রিপ্ট করা যায়নি। কোডটি আবার যাচাই করুন।",
    pairRefreshed: "স্ন্যাপশট রিফ্রেশ হয়েছে!",
    pairDisconnected: "পেয়ারড সেশন ডিসকানেক্ট করা হয়েছে।",
    qrUnsupported:
      "এই ব্রাউজারে ওয়েবক্যাম QR স্ক্যানার সাপোর্ট নেই। মোবাইলের ক্যামেরা দিয়ে QR স্ক্যান করুন অথবা Chrome/Edge ব্যবহার করুন বা ১০-অক্ষরের Key লিখুন।",
    qrPermissionDenied: "ক্যামেরা অনুমতি পাওয়া যায়নি। দয়া করে ব্রাউজার সেটিংস থেকে ক্যামেরা অনুমতি দিন অথবা Key লিখুন।",
    qrScanning: "ক্যামেরা চালু আছে... QR কোড খুঁজছে"
  },
  en: {
    liveBadge: "LIVE",
    backHome: "← Home",
    signOut: "Sign Out",
    refreshPair: "↻ Refresh",
    disconnectPair: "Disconnect",
    loading: "Checking cloud connection...",
    authTag: "Firebase Cloud Sync",
    authTitle: "Your Focus Master Live Dashboard",
    authDesc:
      "Sign in with the same Google account you use for Cloud Backup in the Android app to view and manage your tasks, routines, focus score, and blocked apps live.",
    signInBtn: "Sign in with Google",
    orDivider: "OR",
    pairTitle: "Connect PC via QR or Temporary Key",
    pairDesc:
      "Enter the 10-character key from Settings → Cloud Sync → Connect PC in the Android app, or scan the QR code (AES-256 encrypted, expires in 10 min).",
    pairConnectBtn: "Connect",
    scanQrBtn: "Scan QR with Webcam",
    readOnlyNote:
      "Connected via Temporary Key / QR in Read-Only mode. Disconnect above and sign in with Google to add, edit, or delete tasks.",
    qrModalTitle: "Scan QR Code",
    qrModalHint: "Hold the Focus Master QR code from your phone in front of the camera.",
    cancel: "Cancel",
    authPrivacy:
      "Privacy: Your data can only be accessed with your verified Google account or your encrypted Temporary Key.",
    kpiScore: "Latest Focus Score",
    kpiNoLog: "No logs yet",
    kpiTasks: "Tasks Left",
    kpiFocusGoal: "Daily Focus Goal",
    kpiBlocked: "Blocked Apps",
    emptySyncHint:
      "No cloud backup data found yet. Open the Android app and tap Settings → Cloud Sync & Backup → Backup Now to sync your data here.",
    tabTasks: "Tasks",
    tabRoutine: "Routine",
    tabReports: "Reports & Sessions",
    tabBlocker: "Blocked Apps",
    addTaskTitle: "Add New Task",
    taskPlaceholder: "Enter task title...",
    mandatoryLabel: "Required",
    addBtn: "+ Add",
    filterAll: "All",
    filterLeft: "Left",
    filterDone: "Done",
    dailyLogsHeading: "Daily Logs & Focus Score",
    sessionsHeading: "Recent Focus Sessions",
    noTasks: "No tasks found.",
    noRoutine: "No routine blocks synced yet.",
    noLogs: "No daily logs found yet.",
    noSessions: "No focus sessions found yet.",
    noBlocked: "No blocked apps synced yet.",
    taskAdded: "Task saved to cloud!",
    taskUpdated: "Task updated.",
    taskDeleted: "Task deleted.",
    pairInvalidKey: "Enter a valid 10-character Temporary Key (e.g. XXXX-XXXX-XX).",
    pairNotFound: "Key not found or expired. Generate a fresh key from the mobile app.",
    pairExpired: "This paired session has expired. Tap Refresh in the mobile app for a new key.",
    pairDecryptFail: "Could not decrypt snapshot. Double-check the temporary key.",
    pairRefreshed: "Snapshot refreshed!",
    pairDisconnected: "Paired session disconnected.",
    qrUnsupported:
      "Built-in webcam QR scanning is not supported in this browser. Scan with your phone camera, use Chrome/Edge, or type the 10-character key.",
    qrPermissionDenied: "Camera permission denied. Allow camera access or type the temporary key instead.",
    qrScanning: "Camera active... looking for QR code"
  }
};

let lang = localStorage.getItem("fm_lang") || "bn";
let currentTheme = localStorage.getItem("fm_theme") || "MIDNIGHT_COMMANDER";
let currentUser = null;
let pairSession = null; // { code, expiresAtMillis, displayName, focusScore, streakDays, todayFocusMinutes }
let isAutoPairing = false;
let pairCountdownTimer = null;
let taskFilter = "all";
let unsubscribers = [];
let toastHandle = null;
let qrStream = null;
let qrScanRaf = 0;

const state = {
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

function showToast(msg) {
  const elNode = document.getElementById("dashToast");
  if (!elNode) return;
  elNode.textContent = msg;
  elNode.hidden = false;
  clearTimeout(toastHandle);
  toastHandle = setTimeout(() => { elNode.hidden = true; }, 2800);
}

function applyLang(next) {
  lang = next;
  localStorage.setItem("fm_lang", next);
  document.documentElement.lang = next;
  document.querySelectorAll("[data-dash-i18n]").forEach(node => {
    const key = node.getAttribute("data-dash-i18n");
    if (DASH_I18N[lang][key] !== undefined) node.textContent = DASH_I18N[lang][key];
  });
  document.querySelectorAll("[data-dash-placeholder]").forEach(node => {
    const key = node.getAttribute("data-dash-placeholder");
    if (DASH_I18N[lang][key] !== undefined) node.setAttribute("placeholder", DASH_I18N[lang][key]);
  });
  document.querySelectorAll("#dashLangToggle .lang-pill").forEach(p => {
    p.classList.toggle("active", p.dataset.lang === next);
  });
  updatePairBadge();
  renderAll();
}

function el(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined && text !== null) node.textContent = String(text);
  return node;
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

function normalizePairCode(raw) {
  return String(raw || "").toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 10);
}

function formatPairCode(raw) {
  const clean = normalizePairCode(raw);
  if (clean.length <= 4) return clean;
  if (clean.length <= 8) return `${clean.slice(0, 4)}-${clean.slice(4)}`;
  return `${clean.slice(0, 4)}-${clean.slice(4, 8)}-${clean.slice(8, 10)}`;
}

function extractPairCodeFromText(raw) {
  const str = String(raw || "").trim();
  const hashMatch = str.match(/[#?&]pair=([A-Za-z0-9\-]+)/i);
  if (hashMatch) return normalizePairCode(hashMatch[1]);
  return normalizePairCode(str);
}

function getHashPairCode() {
  const hash = window.location.hash || "";
  const match = hash.match(/pair=([A-Za-z0-9\-]+)/i);
  return match ? normalizePairCode(match[1]) : "";
}

function base64ToBytes(b64) {
  const binary = atob(b64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

async function sha256Hex(input) {
  const encoded = new TextEncoder().encode(input);
  const digest = await crypto.subtle.digest("SHA-256", encoded);
  return Array.from(new Uint8Array(digest))
    .map(b => b.toString(16).padStart(2, "0"))
    .join("");
}

async function decryptPairPayload(cipherB64, ivB64, saltB64, normalizedCode) {
  const keyMaterial = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(normalizedCode),
    { name: "PBKDF2" },
    false,
    ["deriveKey"]
  );
  const aesKey = await crypto.subtle.deriveKey(
    {
      name: "PBKDF2",
      salt: base64ToBytes(saltB64),
      iterations: PBKDF2_ITERATIONS,
      hash: "SHA-256"
    },
    keyMaterial,
    { name: "AES-GCM", length: 256 },
    false,
    ["decrypt"]
  );
  const plainBuf = await crypto.subtle.decrypt(
    { name: "AES-GCM", iv: base64ToBytes(ivB64) },
    aesKey,
    base64ToBytes(cipherB64)
  );
  return JSON.parse(new TextDecoder().decode(plainBuf));
}

function showPairError(msg) {
  const box = document.getElementById("pairErrorBox");
  if (!box) return;
  if (!msg) {
    box.hidden = true;
    box.textContent = "";
    return;
  }
  box.textContent = msg;
  box.hidden = false;
}

function clearSubscriptions() {
  unsubscribers.forEach(fn => {
    try { fn(); } catch (_) {}
  });
  unsubscribers = [];
}

function stopPairCountdown() {
  clearInterval(pairCountdownTimer);
  pairCountdownTimer = null;
}

function updatePairBadge() {
  const badge = document.getElementById("dashPairBadge");
  if (!badge) return;
  if (!pairSession) {
    badge.hidden = true;
    return;
  }
  badge.hidden = false;
  const remSec = Math.max(0, Math.floor((pairSession.expiresAtMillis - Date.now()) / 1000));
  const mm = pad2(Math.floor(remSec / 60));
  const ss = pad2(remSec % 60);
  badge.textContent = remSec > 0
    ? `Paired • Read-Only • ${mm}:${ss}`
    : "Paired • Expired";
}

function applyUiMode() {
  const isPaired = Boolean(pairSession);
  const isAuthed = Boolean(currentUser);
  const loadingEl = document.getElementById("dashLoading");
  const authCard = document.getElementById("dashAuthCard");
  const content = document.getElementById("dashContent");
  const signOutBtn = document.getElementById("dashSignOutBtn");
  const refreshPairBtn = document.getElementById("dashRefreshPairBtn");
  const disconnectPairBtn = document.getElementById("dashDisconnectPairBtn");
  const addTaskCard = document.getElementById("dashAddTaskCard");
  const readOnlyNote = document.getElementById("dashReadOnlyNote");
  const syncStatus = document.getElementById("dashSyncStatus");

  if (!isPaired && !isAuthed) {
    loadingEl.hidden = isAutoPairing;
    authCard.hidden = isAutoPairing;
    content.hidden = true;
    signOutBtn.hidden = true;
    refreshPairBtn.hidden = true;
    disconnectPairBtn.hidden = true;
    return;
  }

  loadingEl.hidden = true;
  authCard.hidden = true;
  content.hidden = false;

  signOutBtn.hidden = isPaired || !isAuthed;
  refreshPairBtn.hidden = !isPaired;
  disconnectPairBtn.hidden = !isPaired;
  addTaskCard.hidden = isPaired;
  readOnlyNote.hidden = !isPaired;
  syncStatus.textContent = isPaired ? "● Paired Snapshot" : "● Live";
  updatePairBadge();
}

function resetDataState() {
  state.tasks = [];
  state.routines = [];
  state.logs = [];
  state.sessions = [];
  state.blocked = [];
  state.settings = null;
}

function populatePairedUI(payload, normalizedCode, expiresAtMillis) {
  clearSubscriptions();
  stopPairCountdown();

  pairSession = {
    code: normalizedCode,
    expiresAtMillis: Number(payload.expiresAtMillis || expiresAtMillis || 0),
    displayName: payload.displayName || "Focus User",
    focusScore: Number(payload.focusScore) || 0,
    streakDays: Number(payload.streakDays) || 0,
    todayFocusMinutes: Number(payload.todayFocusMinutes) || 0
  };

  state.tasks = Array.isArray(payload.tasks) ? payload.tasks : [];
  state.routines = Array.isArray(payload.routines) ? payload.routines : [];
  state.logs = Array.isArray(payload.logs) ? payload.logs : [];
  state.sessions = Array.isArray(payload.sessions) ? payload.sessions : [];
  state.blocked = Array.isArray(payload.blocked) ? payload.blocked : [];
  state.settings = {
    appThemeStyle: payload.appThemeStyle || "MIDNIGHT_COMMANDER",
    disciplineMode: payload.disciplineMode || "NORMAL",
    dailyFocusGoalMinutes: Number(payload.dailyFocusGoalMinutes) || 180,
    dailySocialLimitMinutes: Number(payload.dailySocialLimitMinutes) || 0
  };

  if (state.settings.appThemeStyle) {
    document.documentElement.setAttribute("data-theme", state.settings.appThemeStyle);
    localStorage.setItem("fm_theme", state.settings.appThemeStyle);
  }

  document.getElementById("dashUserName").textContent = pairSession.displayName;
  document.getElementById("dashUserEmail").textContent =
    `Key: ${formatPairCode(normalizedCode)} • ${pairSession.streakDays}d streak • Today ${pairSession.todayFocusMinutes}m`;

  const photoEl = document.getElementById("dashUserPhoto");
  const initEl = document.getElementById("dashUserInitial");
  photoEl.hidden = true;
  initEl.hidden = false;
  initEl.textContent = pairSession.displayName.trim().charAt(0).toUpperCase() || "F";

  pairCountdownTimer = setInterval(() => {
    if (!pairSession) {
      stopPairCountdown();
      return;
    }
    updatePairBadge();
    if (Date.now() >= pairSession.expiresAtMillis) {
      stopPairCountdown();
      showToast(t("pairExpired"));
    }
  }, 1000);

  applyUiMode();
  renderAll();
}

async function connectWithTempKey(rawInput, { isRefresh = false } = {}) {
  const normalizedCode = extractPairCodeFromText(rawInput);
  if (normalizedCode.length !== 10) {
    showPairError(t("pairInvalidKey"));
    if (isAutoPairing) {
      isAutoPairing = false;
      applyUiMode();
    }
    return false;
  }

  showPairError("");
  const connectBtn = document.getElementById("pairConnectBtn");
  if (connectBtn) connectBtn.disabled = true;

  try {
    const sessionId = await sha256Hex(`fm_pair_${normalizedCode}`);
    const snap = await getDoc(doc(db, PAIR_COLLECTION, sessionId));
    if (!snap.exists()) {
      showPairError(t("pairNotFound"));
      if (isRefresh) showToast(t("pairNotFound"));
      return false;
    }

    const data = snap.data();
    const expiresAtMillis = Number(data.expiresAtMillis) || 0;
    if (expiresAtMillis > 0 && Date.now() >= expiresAtMillis) {
      showPairError(t("pairExpired"));
      if (isRefresh) showToast(t("pairExpired"));
      return false;
    }

    let payload;
    try {
      payload = await decryptPairPayload(
        data.cipherText,
        data.iv,
        data.salt,
        normalizedCode
      );
    } catch (_) {
      showPairError(t("pairDecryptFail"));
      if (isRefresh) showToast(t("pairDecryptFail"));
      return false;
    }

    populatePairedUI(payload, normalizedCode, expiresAtMillis);
    const inputEl = document.getElementById("pairKeyInput");
    if (inputEl) inputEl.value = formatPairCode(normalizedCode);
    if (window.location.hash !== `#pair=${formatPairCode(normalizedCode)}`) {
      history.replaceState(null, "", `#pair=${formatPairCode(normalizedCode)}`);
    }
    if (isRefresh) showToast(t("pairRefreshed"));
    return true;
  } catch (err) {
    console.warn("Pair connect notice:", err?.code || err);
    const msg =
      err?.code === "permission-denied" ? t("pairNotFound") : (err?.message || t("pairNotFound"));
    showPairError(msg);
    if (isRefresh) showToast(msg);
    return false;
  } finally {
    if (connectBtn) connectBtn.disabled = false;
    if (isAutoPairing) {
      isAutoPairing = false;
      applyUiMode();
    }
  }
}

function disconnectPairedSession() {
  stopPairCountdown();
  pairSession = null;
  resetDataState();
  showPairError("");
  const inputEl = document.getElementById("pairKeyInput");
  if (inputEl) inputEl.value = "";
  if (window.location.hash.includes("pair=")) {
    history.replaceState(null, "", window.location.pathname + window.location.search);
  }
  if (currentUser) {
    populateSignedInUser(currentUser);
  } else {
    applyUiMode();
  }
  showToast(t("pairDisconnected"));
}

function stopQrScanner() {
  if (qrScanRaf) {
    cancelAnimationFrame(qrScanRaf);
    qrScanRaf = 0;
  }
  if (qrStream) {
    qrStream.getTracks().forEach(track => {
      try { track.stop(); } catch (_) {}
    });
    qrStream = null;
  }
  const video = document.getElementById("qrVideo");
  if (video) video.srcObject = null;
  const modal = document.getElementById("qrScannerModal");
  if (modal) modal.hidden = true;
}

async function startQrScanner() {
  showPairError("");
  if (!("BarcodeDetector" in window)) {
    showPairError(t("qrUnsupported"));
    return;
  }
  if (!navigator.mediaDevices?.getUserMedia) {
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
  const statusEl = document.getElementById("qrScannerStatus");
  modal.hidden = false;
  statusEl.textContent = t("qrScanning");

  try {
    qrStream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: "environment" },
      audio: false
    });
    video.srcObject = qrStream;
    await video.play();
  } catch (_) {
    stopQrScanner();
    showPairError(t("qrPermissionDenied"));
    return;
  }

  const scanFrame = async () => {
    if (!qrStream || modal.hidden) return;
    if (video.readyState >= 2) {
      try {
        const codes = await detector.detect(video);
        for (const item of codes) {
          const candidate = extractPairCodeFromText(item.rawValue);
          if (candidate.length === 10) {
            stopQrScanner();
            await connectWithTempKey(candidate);
            return;
          }
        }
      } catch (_) {}
    }
    qrScanRaf = requestAnimationFrame(scanFrame);
  };
  qrScanRaf = requestAnimationFrame(scanFrame);
}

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

function populateSignedInUser(user) {
  const name = user.displayName || "Focus User";
  document.getElementById("dashUserName").textContent = name;
  document.getElementById("dashUserEmail").textContent = user.email || "";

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
}

function renderKpis() {
  const mode = state.settings?.disciplineMode || "NORMAL";
  document.getElementById("dashModePill").textContent = mode;

  const latestLog = state.logs[0];
  if (latestLog) {
    document.getElementById("kpiScore").textContent = `${latestLog.focusScoreSnapshot}/100`;
    document.getElementById("kpiScoreDate").textContent = latestLog.dateKey;
  } else if (pairSession) {
    document.getElementById("kpiScore").textContent = `${pairSession.focusScore}/100`;
    document.getElementById("kpiScoreDate").textContent = `${pairSession.streakDays}d streak`;
  } else {
    document.getElementById("kpiScore").textContent = "—";
    document.getElementById("kpiScoreDate").textContent = t("kpiNoLog");
  }

  const doneCount = state.tasks.filter(x => x.status === "COMPLETED").length;
  const leftCount = state.tasks.length - doneCount;
  document.getElementById("kpiTasksLeft").textContent = String(leftCount);
  document.getElementById("kpiTasksDone").textContent = `${doneCount} Done`;

  const goal = state.settings?.dailyFocusGoalMinutes ?? 180;
  const socLim = state.settings?.dailySocialLimitMinutes;
  document.getElementById("kpiFocusGoal").textContent = `${goal}m`;
  document.getElementById("kpiSocialLimit").textContent = socLim ? `Social limit: ${socLim}m` : "Social: —";

  const activeBlocked = state.blocked.filter(b => b.isBlocked).length;
  const totalHits = state.blocked.reduce((acc, b) => acc + (Number(b.blockCount) || 0), 0);
  document.getElementById("kpiBlockedCount").textContent = String(activeBlocked);
  document.getElementById("kpiBlockHits").textContent = `${totalHits}x blocked`;

  const nothingSynced =
    !pairSession &&
    !state.tasks.length &&
    !state.routines.length &&
    !state.logs.length &&
    !state.sessions.length &&
    !state.blocked.length;
  document.getElementById("dashEmptySyncHint").hidden = !nothingSynced;
}

function renderTasks() {
  const list = document.getElementById("dashTaskList");
  list.replaceChildren();
  const isReadOnly = Boolean(pairSession);
  const filtered = state.tasks.filter(task => {
    if (taskFilter === "left") return task.status !== "COMPLETED";
    if (taskFilter === "done") return task.status === "COMPLETED";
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

    const meta = el("div", "dash-item-meta");
    if (task.mandatory) meta.appendChild(el("span", "dash-badge req", "REQUIRED"));
    const prioClass = task.priority === "CRITICAL" ? "req" : task.priority === "HIGH" ? "high" : "";
    meta.appendChild(el("span", `dash-badge ${prioClass}`.trim(), task.priority || "MEDIUM"));
    meta.appendChild(el("span", "dash-badge", `${task.estimatedMinutes || 30}m`));
    if (task.category) meta.appendChild(el("span", "", String(task.category).replace(/_/g, " ")));
    main.appendChild(meta);

    row.appendChild(main);

    if (!isReadOnly) {
      const actions = el("div", "dash-item-actions");
      const toggleBtn = el("button", "dash-icon-btn", isDone ? "↺" : "✓");
      toggleBtn.type = "button";
      toggleBtn.title = isDone ? "Mark pending" : "Mark completed";
      toggleBtn.addEventListener("click", () => toggleTaskDone(task));

      const delBtn = el("button", "dash-icon-btn del", "🗑");
      delBtn.type = "button";
      delBtn.title = "Delete task";
      delBtn.addEventListener("click", () => removeTask(task.id));

      actions.append(toggleBtn, delBtn);
      row.appendChild(actions);
    }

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
  state.routines.forEach(block => {
    const row = el("article", "dash-item");
    const main = el("div", "dash-item-main");
    main.appendChild(el("h4", "dash-item-title", block.title || "Routine"));

    const meta = el("div", "dash-item-meta");
    meta.appendChild(el("span", "dash-badge ok", `${formatHourMin(block.startHour, block.startMinute)} – ${formatHourMin(block.endHour, block.endMinute)}`));
    if (block.blockType) meta.appendChild(el("span", "dash-badge", block.blockType));
    if (block.alarmEnabled) meta.appendChild(el("span", "", "⏰ Alarm"));
    if (block.voiceEnabled) meta.appendChild(el("span", "", "🎙 Voice"));
    const mask = Number(block.daysOfWeekMask) || 0;
    if (mask > 0) {
      const daysText = DAYS_SHORT.filter((_, i) => (mask & (1 << i)) !== 0).join(" ");
      if (daysText) meta.appendChild(el("span", "", daysText));
    }
    main.appendChild(meta);
    row.appendChild(main);
    list.appendChild(row);
  });
}

function renderReports() {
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
      if (log.completedToday) {
        main.appendChild(el("p", "dash-item-meta", log.completedToday));
      }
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

function renderBlocked() {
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
    meta.appendChild(el("span", `dash-badge ${appItem.isBlocked ? "req" : ""}`, appItem.isBlocked ? "BLOCKED" : "ALLOWED"));
    if (appItem.dailyLimitMinutes > 0) meta.appendChild(el("span", "dash-badge high", `Limit: ${appItem.dailyLimitMinutes}m/day`));
    meta.appendChild(el("span", "dash-badge", `Blocked ${appItem.blockCount || 0}x`));
    main.appendChild(meta);
    row.appendChild(main);
    list.appendChild(row);
  });
}

function renderAll() {
  if (!currentUser && !pairSession) return;
  renderKpis();
  renderTasks();
  renderRoutines();
  renderReports();
  renderBlocked();
}

async function toggleTaskDone(task) {
  if (!currentUser || pairSession) return;
  const nextStatus = task.status === "COMPLETED" ? "PENDING" : "COMPLETED";
  const now = Date.now();
  try {
    await updateDoc(doc(db, "users", currentUser.uid, "tasks", task.id), {
      status: nextStatus,
      updatedAtMillis: now,
      updatedAt: serverTimestamp(),
      ...(nextStatus === "COMPLETED" ? { completedAtMillis: now } : {})
    });
    showToast(t("taskUpdated"));
  } catch (err) {
    console.error("Task update failed:", err);
    showToast(err?.message || "Update failed");
  }
}

async function removeTask(taskId) {
  if (!currentUser || pairSession) return;
  try {
    await deleteDoc(doc(db, "users", currentUser.uid, "tasks", taskId));
    showToast(t("taskDeleted"));
  } catch (err) {
    console.error("Task delete failed:", err);
    showToast(err?.message || "Delete failed");
  }
}

async function addTaskFromForm(e) {
  e.preventDefault();
  if (!currentUser || pairSession) return;
  const titleEl = document.getElementById("newTaskTitle");
  const title = titleEl.value.trim();
  if (!title) return;

  const category = document.getElementById("newTaskCategory").value;
  const priority = document.getElementById("newTaskPriority").value;
  const estimatedMinutes = Math.min(600, Math.max(1, parseInt(document.getElementById("newTaskMinutes").value, 10) || 30));
  const mandatory = document.getElementById("newTaskMandatory").checked;

  const now = Date.now();
  const taskId = `web_${now}`;
  const submitBtn = document.getElementById("addTaskSubmitBtn");
  submitBtn.disabled = true;

  try {
    await setDoc(doc(db, "users", currentUser.uid, "tasks", taskId), {
      userId: currentUser.uid,
      localId: Math.floor(now / 1000),
      title: title.slice(0, 160),
      category,
      priority,
      status: "PENDING",
      mandatory,
      deadlineMillis: now + 24 * 60 * 60 * 1000,
      estimatedMinutes,
      createdAtMillis: now,
      updatedAtMillis: now,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    titleEl.value = "";
    document.getElementById("newTaskMandatory").checked = false;
    showToast(t("taskAdded"));
  } catch (err) {
    console.error("Add task failed:", err);
    showToast(err?.message || "Could not save task");
  } finally {
    submitBtn.disabled = false;
  }
}

document.addEventListener("DOMContentLoaded", () => {
  document.documentElement.setAttribute("data-theme", currentTheme);
  applyLang(lang);

  document.getElementById("dashLangToggle").addEventListener("click", () => {
    applyLang(lang === "bn" ? "en" : "bn");
  });

  document.getElementById("dashGoogleSignInBtn").addEventListener("click", async () => {
    const errBox = document.getElementById("dashAuthError");
    errBox.hidden = true;
    try {
      await signInWithPopup(auth, provider);
    } catch (err) {
      if (err?.code === "auth/unauthorized-domain") {
        errBox.textContent = "Firebase Console → Authentication → Settings → Authorized domains-এ 'focusmaster-app.vercel.app' ডোমেইনটি যোগ করুন, তারপর আবার সাইন ইন করুন।";
      } else if (err?.code === "auth/popup-closed-by-user") {
        return;
      } else {
        errBox.textContent = err?.message || "Sign-in failed. Please try again.";
      }
      errBox.hidden = false;
    }
  });

  document.getElementById("dashSignOutBtn").addEventListener("click", async () => {
    clearSubscriptions();
    await signOut(auth);
  });

  document.getElementById("dashRefreshPairBtn").addEventListener("click", () => {
    if (pairSession?.code) connectWithTempKey(pairSession.code, { isRefresh: true });
  });

  document.getElementById("dashDisconnectPairBtn").addEventListener("click", disconnectPairedSession);

  const pairKeyInput = document.getElementById("pairKeyInput");
  pairKeyInput.addEventListener("input", () => {
    pairKeyInput.value = formatPairCode(pairKeyInput.value);
  });

  document.getElementById("pairKeyForm").addEventListener("submit", async e => {
    e.preventDefault();
    await connectWithTempKey(pairKeyInput.value);
  });

  document.getElementById("pairScanQrBtn").addEventListener("click", startQrScanner);
  document.getElementById("qrCancelBtn").addEventListener("click", stopQrScanner);
  document.getElementById("qrScannerModal").addEventListener("click", e => {
    if (e.target.id === "qrScannerModal") stopQrScanner();
  });

  document.getElementById("dashAddTaskForm").addEventListener("submit", addTaskFromForm);

  document.querySelectorAll(".dash-tabs .filter-tab").forEach(btn => {
    btn.addEventListener("click", () => {
      document.querySelectorAll(".dash-tabs .filter-tab").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      document.querySelectorAll(".dash-panel").forEach(p => { p.hidden = true; });
      const target = document.getElementById(`panel-${btn.dataset.tab}`);
      if (target) target.hidden = false;
    });
  });

  document.querySelectorAll("[data-tfilter]").forEach(btn => {
    btn.addEventListener("click", () => {
      taskFilter = btn.dataset.tfilter;
      document.querySelectorAll("[data-tfilter]").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      renderTasks();
    });
  });

  // Auto-connect when opened via QR link (#pair=XXXX-XXXX-XX)
  const initialHashCode = getHashPairCode();
  if (initialHashCode) {
    isAutoPairing = true;
    pairKeyInput.value = formatPairCode(initialHashCode);
    connectWithTempKey(initialHashCode);
  }

  onAuthStateChanged(auth, user => {
    currentUser = user;
    if (pairSession || isAutoPairing) {
      return;
    }
    if (!user) {
      clearSubscriptions();
      applyUiMode();
      return;
    }
    populateSignedInUser(user);
  });
});
