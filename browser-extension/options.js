const endpointEl = document.getElementById("endpoint");
const tokenEl = document.getElementById("token");
const statusEl = document.getElementById("status");

chrome.storage.sync.get({ endpoint: "http://192.168.1.2:8787", token: "" }, (data) => {
  endpointEl.value = data.endpoint || "";
  tokenEl.value = data.token || "";
});

document.getElementById("save").addEventListener("click", async () => {
  const endpoint = endpointEl.value.trim().replace(/\/$/, "");
  const token = tokenEl.value.trim();
  await chrome.storage.sync.set({ endpoint, token });
  statusEl.textContent = "已保存";
});

document.getElementById("test").addEventListener("click", () => {
  statusEl.textContent = "测试中…";
  chrome.runtime.sendMessage({ type: "test-health" }, (result) => {
    statusEl.textContent = result?.ok ? result.message : `失败：${result?.message || "未知错误"}`;
  });
});
