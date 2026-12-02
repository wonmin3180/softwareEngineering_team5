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
    for (const img of document.querySelectorAll(".scene img[data-builtin]")) {
        const recover = () => {
            const source = img.closest("picture").querySelector("source");
            if (source) {
                source.remove();
                img.src = img.dataset.base;
            } else if (img.getAttribute("src") !== img.dataset.builtin) {
                img.src = img.dataset.builtin;
            }
        };
        img.addEventListener("error", recover);
        if (img.complete && !img.naturalWidth) recover();
    }

    const status = document.querySelector("[data-generation-status]");
    if (status) {
        const refresh = () => window.location.replace(status.href);
        const timer = window.setTimeout(refresh, 1800);
        window.addEventListener("pagehide", () => window.clearTimeout(timer), { once: true });
        window.addEventListener("pageshow", (event) => { if (event.persisted) refresh(); });
    }
    for (const action of document.querySelectorAll("[data-lock-submit]")) {
        const button = action.querySelector("button[type=submit]");
        action.addEventListener("submit", (event) => {
            if (button.disabled) event.preventDefault();
            else button.disabled = true;
        });
        window.addEventListener("pageshow", () => { button.disabled = false; });
    }

    const form = document.querySelector("#question-form");
    if (!form) return;

    const button = form.querySelector("button[type=submit]");
    const error = document.querySelector("#save-error");
    const idleLabel = button.textContent;

    function unlock() {
        button.disabled = false;
        button.textContent = idleLabel;
        form.removeAttribute("aria-busy");
    }

    window.addEventListener("pageshow", unlock);
    form.addEventListener("submit", async (event) => {
        if (button.disabled) {
            event.preventDefault();
            return;
        }
        button.disabled = true;
        button.textContent = "저장 중…";
        form.setAttribute("aria-busy", "true");
        error.textContent = "";

        // The team controller can use a regular form POST. Only the preview negotiates plain-text errors.
        if (form.dataset.preview !== "true" || !window.fetch) return;
        event.preventDefault();
        try {
            const response = await fetch(form.action, {
                method: "POST",
                body: new URLSearchParams(new FormData(form)),
                headers: { Accept: "text/plain" }
            });
            if (response.status === 401) {
                window.location.reload();
                return;
            }
            if (response.ok && response.redirected) {
                window.location.replace(response.url);
                return;
            }
            error.textContent = response.status === 422 ? await response.text() :
                "저장 결과를 확인하지 못했어요. 같은 답변으로 다시 시도해 주세요.";
        } catch {
            error.textContent = "연결을 확인한 뒤 다시 눌러 주세요. 입력한 답변은 그대로 있어요.";
        }
        unlock();
    });
})();
