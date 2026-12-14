const DEFAULTS = {
  endpoint: "http://192.168.1.2:8787",
  token: "",
};

ensureContextMenu();

chrome.runtime.onInstalled.addListener(() => {
  ensureContextMenu();
});

chrome.contextMenus.onClicked.addListener((info, tab) => {
  if (info.menuItemId !== "wordrepeat-add") {
    return;
  }
  const word = (info.selectionText || "").trim();
  const tabId = tab?.id;
  if (!word) {
    flashResult(false, "没有选中文字", tabId);
    return;
  }
  addWord(word)
    .then((result) => {
      flashResult(!!result?.ok, result?.message || (result?.ok ? "完成" : "失败"), tabId);
    })
    .catch((err) => {
      flashResult(false, String(err), tabId);
    });
});

chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
  if (message?.type === "add-word") {
    addWord(String(message.word || ""))
      .then(async (result) => {
        const tabId = await getActiveTabId();
        flashResult(!!result?.ok, result?.message || (result?.ok ? "完成" : "失败"), tabId);
        sendResponse(result);
      })
      .catch(async (err) => {
        const fail = { ok: false, message: String(err) };
        const tabId = await getActiveTabId();
        flashResult(false, fail.message, tabId);
        sendResponse(fail);
      });
    return true;
  }
  if (message?.type === "test-health") {
    testHealth()
      .then((result) => sendResponse(result))
      .catch((err) => sendResponse({ ok: false, message: String(err) }));
    return true;
  }
  return false;
});

function ensureContextMenu() {
  chrome.contextMenus.removeAll(() => {
    chrome.contextMenus.create({
      id: "wordrepeat-add",
      title: "加入单词复读：%s",
      contexts: ["selection"],
    });
  });
}

async function getSettings() {
  const stored = await chrome.storage.sync.get(DEFAULTS);
  return {
    endpoint: String(stored.endpoint || DEFAULTS.endpoint).replace(/\/$/, ""),
    token: String(stored.token || ""),
  };
}

async function getActiveTabId() {
  try {
    const tabs = await chrome.tabs.query({ active: true, currentWindow: true });
    return tabs?.[0]?.id;
  } catch (_) {
    return undefined;
  }
}

async function addWord(rawWord) {
  const word = String(rawWord || "").trim();
  if (!word) {
    return { ok: false, message: "单词为空" };
  }
  const { endpoint, token } = await getSettings();
  if (!endpoint || !token) {
    return { ok: false, message: "请先在插件选项里填写地址和 Token" };
  }

  try {
    const response = await fetch(`${endpoint}/add`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${token}`,
      },
      body: JSON.stringify({ word, token }),
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok || data.ok === false) {
      const message = data.message || `HTTP ${response.status}`;
      return { ok: false, message: `失败：${message}` };
    }
    const tip = data.wasNew ? `已添加 ${data.word}` : `已更新 ${data.word}`;
    return { ok: true, message: tip, data };
  } catch (err) {
    return {
      ok: false,
      message: `连不上 App（同 Wi‑Fi？已开接收？）${String(err?.message || err)}`,
    };
  }
}

async function testHealth() {
  const { endpoint } = await getSettings();
  if (!endpoint) {
    return { ok: false, message: "未配置地址" };
  }
  try {
    const response = await fetch(`${endpoint}/health`, { method: "GET" });
    const data = await response.json().catch(() => ({}));
    if (!response.ok || data.ok === false) {
      return { ok: false, message: data.message || `HTTP ${response.status}` };
    }
    return { ok: true, message: "连接正常" };
  } catch (err) {
    return { ok: false, message: String(err?.message || err) };
  }
}

function flashResult(ok, message, tabId) {
  const text = String(message || "").slice(0, 120);
  showPageToast(tabId, ok, text);
  showBadge(ok, text);
  showSystemNotification(ok, text);
}

function showBadge(ok, text) {
  const badge = ok ? "OK" : "!";
  const color = ok ? "#0F766E" : "#BA1A1A";
  try {
    chrome.action.setBadgeText({ text: badge });
    chrome.action.setBadgeBackgroundColor({ color });
    chrome.action.setTitle({ title: `单词复读：${text}` });
  } catch (_) {
    // ignore
  }
  setTimeout(() => {
    try {
      chrome.action.setBadgeText({ text: "" });
      chrome.action.setTitle({ title: "单词复读划词" });
    } catch (_) {
      // ignore
    }
  }, 5000);
}

function showSystemNotification(ok, text) {
  const iconUrl = chrome.runtime.getURL("icons/icon128.png");
  chrome.notifications.create(
    `wordrepeat-${Date.now()}`,
    {
      type: "basic",
      iconUrl,
      title: ok ? "单词复读 · 成功" : "单词复读 · 失败",
      message: text || (ok ? "完成" : "失败"),
      priority: 2,
    },
    () => {
      void chrome.runtime.lastError;
    }
  );
}

/** 在当前网页右下角弹出 Toast（最直观） */
async function showPageToast(tabId, ok, message) {
  if (!tabId && tabId !== 0) {
    return;
  }
  try {
    await chrome.scripting.executeScript({
      target: { tabId },
      world: "MAIN",
      func: injectToast,
      args: [!!ok, String(message || "")],
    });
  } catch (_) {
    // chrome://、商店页等无法注入，忽略
    void chrome.runtime.lastError;
  }
}

function injectToast(ok, message) {
  const existing = document.getElementById("wordrepeat-toast-root");
  if (existing) {
    existing.remove();
  }

  const root = document.createElement("div");
  root.id = "wordrepeat-toast-root";
  root.style.cssText = [
    "position:fixed",
    "right:20px",
    "bottom:24px",
    "z-index:2147483647",
    "max-width:min(360px,calc(100vw - 32px))",
    "padding:12px 16px",
    "border-radius:14px",
    "box-shadow:0 10px 28px rgba(15,23,42,.22)",
    "font:14px/1.45 system-ui,-apple-system,Segoe UI,sans-serif",
    "color:#fff",
    `background:${ok ? "#0F766E" : "#BA1A1A"}`,
    "opacity:0",
    "transform:translateY(8px)",
    "transition:opacity .18s ease,transform .18s ease",
    "pointer-events:none",
  ].join(";");

  const title = document.createElement("div");
  title.textContent = ok ? "单词复读 · 成功" : "单词复读 · 失败";
  title.style.cssText = "font-weight:600;margin-bottom:4px;";

  const body = document.createElement("div");
  body.textContent = message || (ok ? "完成" : "失败");
  body.style.cssText = "opacity:.95;word-break:break-word;";

  root.appendChild(title);
  root.appendChild(body);
  document.documentElement.appendChild(root);

  requestAnimationFrame(() => {
    root.style.opacity = "1";
    root.style.transform = "translateY(0)";
  });

  setTimeout(() => {
    root.style.opacity = "0";
    root.style.transform = "translateY(8px)";
    setTimeout(() => root.remove(), 220);
  }, 3200);
}
