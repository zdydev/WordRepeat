const wordEl = document.getElementById("word");
const statusEl = document.getElementById("status");

document.getElementById("add").addEventListener("click", () => {
  const word = wordEl.value.trim();
  if (!word) {
    statusEl.textContent = "请输入单词";
    return;
  }
  statusEl.textContent = "提交中…";
  chrome.runtime.sendMessage({ type: "add-word", word }, (result) => {
    statusEl.textContent = result?.message || (result?.ok ? "完成" : "失败");
    if (result?.ok) {
      wordEl.value = "";
    }
  });
});

document.getElementById("options").addEventListener("click", () => {
  chrome.runtime.openOptionsPage();
});

wordEl.focus();
