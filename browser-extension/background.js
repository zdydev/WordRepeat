const DEFAULTS = {
  endpoint: "http://192.168.1.2:8787",
  token: "",
};

ensureContextMenu();

chrome.runtime.onInstalled.addListener(() => {
  ensureContextMenu();
});

chrome.contextMenus.onClicked.addListener((info) => {
  if (info.menuItemId !== "wordrepeat-add") {
    return;
  }
  const word = (info.selectionText || "").trim();
  if (!word) {
    flashResult(false, "没有选中文字");
    return;
  }
  // 不用 async 监听器，避免 MV3 service worker 提前休眠丢结果
  addWord(word).then((result) => {
    flashResult(!!result?.ok, result?.message || (result?.ok ? "完成" : "失败"));
  }).catch((err) => {
    flashResult(false, String(err));
  });
});

chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
  if (message?.type === "add-word") {
    addWord(String(message.word || ""))
      .then((result) => {
        flashResult(!!result?.ok, result?.message || (result?.ok ? "完成" : "失败"));
        sendResponse(result);
      })
      .catch((err) => {
        const fail = { ok: false, message: String(err) };
        flashResult(false, fail.message);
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

/** 工具栏徽章 + 系统通知，失败时一定能看见徽章 */
function flashResult(ok, message) {
  const text = String(message || "").slice(0, 120);
  const badge = ok ? "OK" : "!";
  const color = ok ? "#0F766E" : "#BA1A1A";

  try {
    chrome.action.setBadgeText({ text: badge });
    chrome.action.setBadgeBackgroundColor({ color });
    chrome.action.setTitle({ title: `单词复读：${text}` });
  } catch (_) {
    // ignore
  }

  // 几秒后清徽章，避免一直挂着
  setTimeout(() => {
    try {
      chrome.action.setBadgeText({ text: "" });
      chrome.action.setTitle({ title: "单词复读划词" });
    } catch (_) {
      // ignore
    }
  }, 5000);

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
      // 通知被系统关掉时至少还有徽章；这里只清 lastError
      void chrome.runtime.lastError;
    }
  );
}
