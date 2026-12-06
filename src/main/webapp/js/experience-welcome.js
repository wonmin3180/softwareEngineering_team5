/*
 *    Copyright 2010-2026 the original author or authors.
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *       https://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */
(() => {
    const dialog = document.querySelector("#experience-welcome");
    if (!dialog) return;
    const today = new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Seoul" }).format(new Date());
    const key = "jpetstore-experience-dismissed-v2";
    const rememberForToday = () => {
        if (document.querySelector("#experience-dismiss-today").checked) {
            try { localStorage.setItem(key, today); } catch { /* Storage may be disabled. */ }
        }
    };
    const close = () => {
        rememberForToday();
        if (dialog.open) dialog.close();
    };
    let dismissed = false;
    try { dismissed = localStorage.getItem(key) === today; } catch { /* Storage may be disabled. */ }
    if (!dismissed) dialog.showModal();
    dialog.querySelector(".experience-welcome-close").addEventListener("click", close);
    dialog.addEventListener("click", (event) => { if (event.target === dialog) close(); });
    dialog.querySelector("[data-welcome-continue]")?.addEventListener("click", rememberForToday);
    dialog.addEventListener("cancel", (event) => {
        event.preventDefault();
        close();
    });
})();
