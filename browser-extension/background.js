const DEFAULTS = {
  endpoint: "http://192.168.1.2:8787",
  token: "",
};

chrome.runtime.onInstalled.addListener(() => {
  chrome.contextMenus.removeAll(() => {
    chrome.contextMenus.create({
      id: "wordrepeat-add",
      title: "加入单词复读：%s",
      contexts: ["selection"],
    });
  });
});

chrome.contextMenus.onClicked.addListener(async (info) => {
  if (info.menuItemId !== "wordrepeat-add") {
    return;
  }
  const word = (info.selectionText || "").trim();
  if (!word) {
    notify("没有选中文字");
    return;
  }
  await addWord(word);
});

chrome.runtime.onMessage.addListener((message, _sender, sendResponse) => {
  if (message?.type === "add-word") {
    addWord(String(message.word || ""))
      .then((result) => sendResponse(result))
      .catch((err) => sendResponse({ ok: false, message: String(err) }));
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
    notify("请先在插件选项里填写地址和 Token");
    return { ok: false, message: "未配置地址或 Token" };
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
      notify(`失败：${message}`);
      return { ok: false, message };
    }
    const tip = data.wasNew ? `已添加 ${data.word}` : `已更新 ${data.word}`;
    notify(tip);
    return { ok: true, message: tip, data };
  } catch (err) {
    const message = `连不上 App，请确认同 Wi‑Fi 且已开启接收：${err}`;
    notify(message);
    return { ok: false, message };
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
    return { ok: false, message: String(err) };
  }
}

function notify(message) {
  chrome.notifications.create({
    type: "basic",
    iconUrl: "icons/icon128.png",
    title: "单词复读",
    message: String(message).slice(0, 120),
  });
}
