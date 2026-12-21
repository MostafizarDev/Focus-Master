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
  getFirestore,
  onSnapshot,
  query,
  serverTimestamp,
  setDoc,
  updateDoc
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js";

// Synced with Focus Master Android app (app/google-services.json)
const FIREBASE_CONFIG = {
  apiKey: "AIzaSyBrzlit4KuL3K1LFi94V0rJwZVZ8PofYuI",
  authDomain: "gen-lang-client-0921270206.firebaseapp.com",
  projectId: "gen-lang-client-0921270206",
  storageBucket: "gen-lang-client-0921270206.firebasestorage.app",
  messagingSenderId: "454634887157"
};

const app = initializeApp(FIREBASE_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app);
const provider = new GoogleAuthProvider();
provider.setCustomParameters({ prompt: "select_account" });

const DASH_I18N = {
  bn: {
    liveBadge: "LIVE",
    backHome: "← হোম",
    signOut: "সাইন আউট",
    loading: "ক্লাউড সংযোগ পরীক্ষা করা হচ্ছে...",
    authTag: "Firebase Cloud Sync",
    authTitle: "আপনার Focus Master লাইভ ড্যাশবোর্ড",
    authDesc: "মোবাইল অ্যাপে যে Google অ্যাকাউন্ট দিয়ে Cloud Backup চালু করেছেন, সেই অ্যাকাউন্ট দিয়ে সাইন ইন করুন। সাথে সাথে আপনার টাস্ক, রুটিন, ফোকাস স্কোর ও ব্লকড অ্যাপস এখানে লাইভ দেখতে ও বদলাতে পারবেন।",
    signInBtn: "Google দিয়ে সাইন ইন করুন",
    authPrivacy: "নিরাপত্তা: শুধুমাত্র আপনার নিজস্ব ভেরিফায়েড Google অ্যাকাউন্টের ডেটাই আপনার ব্রাউজারে দেখাবে—অন্য কেউ দেখতে পাবে না।",
    kpiScore: "সর্বশেষ ফোকাস স্কোর",
    kpiNoLog: "এখনো লগ নেই",
    kpiTasks: "বাকি টাস্ক",
    kpiFocusGoal: "দৈনিক ফোকাস গোল",
    kpiBlocked: "ব্লকড অ্যাপস",
    emptySyncHint: "আপনার অ্যাকাউন্টে এখনো ক্লাউড ব্যাকআপ ডেটা পাওয়া যায়নি। মোবাইল অ্যাপে Settings → Cloud Sync & Backup → Backup Now চাপলেই সব টাস্ক, রুটিন ও রিপোর্ট এখানে সাথে সাথে চলে আসবে!",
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
    taskDeleted: "টাস্ক মুছে ফেলা হয়েছে।"
  },
  en: {
    liveBadge: "LIVE",
    backHome: "← Home",
    signOut: "Sign Out",
    loading: "Checking cloud connection...",
    authTag: "Firebase Cloud Sync",
    authTitle: "Your Focus Master Live Dashboard",
    authDesc: "Sign in with the same Google account you use for Cloud Backup in the Android app to view and manage your tasks, routines, focus score, and blocked apps live.",
    signInBtn: "Sign in with Google",
    authPrivacy: "Privacy: Only your own verified Google account data is ever accessible here.",
    kpiScore: "Latest Focus Score",
    kpiNoLog: "No logs yet",
    kpiTasks: "Tasks Left",
    kpiFocusGoal: "Daily Focus Goal",
    kpiBlocked: "Blocked Apps",
    emptySyncHint: "No cloud backup data found yet. Open the Android app and tap Settings → Cloud Sync & Backup → Backup Now to sync your data here.",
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
    taskDeleted: "Task deleted."
  }
};

let lang = localStorage.getItem("fm_lang") || "bn";
let currentTheme = localStorage.getItem("fm_theme") || "MIDNIGHT_COMMANDER";
let currentUser = null;
let taskFilter = "all";
let unsubscribers = [];
let toastHandle = null;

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
  const el = document.getElementById("dashToast");
  if (!el) return;
  el.textContent = msg;
  el.hidden = false;
  clearTimeout(toastHandle);
  toastHandle = setTimeout(() => { el.hidden = true; }, 2800);
}

function applyLang(next) {
  lang = next;
  localStorage.setItem("fm_lang", next);
  document.documentElement.lang = next;
  document.querySelectorAll("[data-dash-i18n]").forEach(el => {
    const key = el.getAttribute("data-dash-i18n");
    if (DASH_I18N[lang][key] !== undefined) el.textContent = DASH_I18N[lang][key];
  });
  document.querySelectorAll("[data-dash-placeholder]").forEach(el => {
    const key = el.getAttribute("data-dash-placeholder");
    if (DASH_I18N[lang][key] !== undefined) el.setAttribute("placeholder", DASH_I18N[lang][key]);
  });
  document.querySelectorAll("#dashLangToggle .lang-pill").forEach(p => {
    p.classList.toggle("active", p.dataset.lang === next);
  });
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

function clearSubscriptions() {
  unsubscribers.forEach(fn => {
    try { fn(); } catch (_) {}
  });
  unsubscribers = [];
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

function renderKpis() {
  const mode = state.settings?.disciplineMode || "NORMAL";
  document.getElementById("dashModePill").textContent = mode;

  const latestLog = state.logs[0];
  document.getElementById("kpiScore").textContent = latestLog ? `${latestLog.focusScoreSnapshot}/100` : "—";
  document.getElementById("kpiScoreDate").textContent = latestLog ? latestLog.dateKey : t("kpiNoLog");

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
  if (!currentUser) return;
  renderKpis();
  renderTasks();
  renderRoutines();
  renderReports();
  renderBlocked();
}

async function toggleTaskDone(task) {
  if (!currentUser) return;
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
  if (!currentUser) return;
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
  if (!currentUser) return;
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

  onAuthStateChanged(auth, user => {
    document.getElementById("dashLoading").hidden = true;
    currentUser = user;

    if (!user) {
      clearSubscriptions();
      document.getElementById("dashAuthCard").hidden = false;
      document.getElementById("dashContent").hidden = true;
      document.getElementById("dashSignOutBtn").hidden = true;
      return;
    }

    document.getElementById("dashAuthCard").hidden = true;
    document.getElementById("dashContent").hidden = false;
    document.getElementById("dashSignOutBtn").hidden = false;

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

    subscribeUserData(user.uid);
  });
});
