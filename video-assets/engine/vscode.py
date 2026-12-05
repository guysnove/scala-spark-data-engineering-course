"""Real VS Code (code-server) driven by Playwright, for code screenshots. Window 1600x900 at device scale 1.2, so a
screenshot is exactly 1920x1080 (as in Chapters 1-25). line_box(a, b) gives the pixel box of editor lines a..b in that image."""
import json, os, subprocess, time, shutil
from playwright.sync_api import sync_playwright

class VS:
    def __init__(self, folder, port, settings=None):
        self.folder, self.port = folder, port
        ud = f"/tmp/vs-user-{port}"; shutil.rmtree(ud, ignore_errors=True); os.makedirs(f"{ud}/User", exist_ok=True)
        base = {"workbench.colorTheme": "Default Dark Modern", "workbench.startupEditor": "none", "editor.fontSize": 19,
                "editor.minimap.enabled": False, "workbench.tips.enabled": False, "telemetry.telemetryLevel": "off",
                "security.workspace.trust.enabled": False, "editor.renderWhitespace": "none", "window.commandCenter": False,
                "workbench.layoutControl.enabled": True, "update.mode": "none", "extensions.ignoreRecommendations": True,
                "editor.stickyScroll.enabled": False, "breadcrumbs.enabled": True, "editor.glyphMargin": True,
                "chat.disableAIFeatures": True, "workbench.secondarySideBar.defaultVisibility": "hidden", "window.menuBarVisibility": "compact", "window.customTitleBarVisibility": "never",
                "editor.smoothScrolling": False, "editor.mouseWheelScrollSensitivity": 1, "workbench.list.smoothScrolling": False}
        base.update(settings or {})
        json.dump(base, open(f"{ud}/User/settings.json", "w"))
        self.proc = subprocess.Popen([os.path.expanduser("~/.local/bin/code-server"), "--auth", "none", "--bind-addr", f"127.0.0.1:{port}",
                                      "--user-data-dir", ud, "--extensions-dir", os.path.expanduser("~/.local/share/code-server/extensions"), "--disable-telemetry", "--disable-workspace-trust", folder],
                                     stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
                                     env={**os.environ, "PATH": os.path.expanduser("~/.local/bin") + ":" + os.environ["PATH"]})
        for _ in range(60):
            try:
                import urllib.request; urllib.request.urlopen(f"http://127.0.0.1:{port}/healthz", timeout=1); break
            except Exception: time.sleep(1)
        self.pw = sync_playwright().start(); self.b = self.pw.chromium.launch()
        # the browser's VS Code shows a title bar that a desktop window hides: make the page taller by its height and crop it off
        self.TB = 35
        self.pg = self.b.new_page(viewport={"width": 1600, "height": 900 + self.TB}, device_scale_factor=1.2)
        self.pg.goto(f"http://127.0.0.1:{port}/?folder={folder}"); self.pg.wait_for_selector(".monaco-workbench", timeout=90000); self.wait(4000)
        tb = self.pg.evaluate("() => { const t = document.querySelector('.part.titlebar'); return t ? t.getBoundingClientRect().height : 0 }")
        if tb and abs(tb - self.TB) > 0.5:
            self.TB = tb; self.pg.set_viewport_size({"width": 1600, "height": int(900 + tb)}); self.wait(1500)

    def wait(self, ms): self.pg.wait_for_timeout(ms)
    def esc(self): self.pg.keyboard.press("Escape")
    def command(self, name, ms=1000):
        self.pg.keyboard.press("Control+Shift+P"); self.wait(500); self.pg.keyboard.type(name); self.wait(700); self.pg.keyboard.press("Enter"); self.wait(ms)

    def panel_visible(self):
        return self.pg.evaluate("() => { const p = document.querySelector('.part.panel'); return !!p && p.offsetHeight > 0 && getComputedStyle(p).display !== 'none'; }")

    def hide_panel(self):
        for _ in range(3):
            if not self.panel_visible(): return
            self.pg.keyboard.press("Control+J"); self.wait(700)

    def idle(self, timeout=180):
        t0 = time.time()
        while time.time() - t0 < timeout and any(w in self.status() for w in ("ndexing", "ompiling", "mporting")): self.wait(1500)

    def open(self, rel, top=1):
        name = os.path.basename(rel)
        for attempt in range(3):
            self.esc(); self.wait(300)
            self.pg.keyboard.press("Control+P"); self.wait(700); self.pg.keyboard.type(rel); self.wait(1200); self.pg.keyboard.press("Enter"); self.wait(1500)
            tab = self.pg.locator(".tabs-container .tab.active").first
            if tab.count() and name in tab.inner_text(): break
        self.pg.wait_for_selector(".editor-instance .monaco-editor .view-line", timeout=20000)
        self.esc(); self.hide_panel(); self.idle()
        self.pg.mouse.click(1000, 500); self.pg.keyboard.press("Control+Home"); self.wait(300)
        lh = self.pg.evaluate("() => parseFloat(getComputedStyle(document.querySelector('.editor-instance .monaco-editor .view-line')).height)")
        self.pg.mouse.move(1000, 500)
        for _ in range(4):                                   # Ctrl+Down scrolls one line: exact and deterministic
            first = self.first_line()
            if first == top: break
            key = "Control+ArrowDown" if first < top else "Control+ArrowUp"
            for _ in range(abs(top - first)): self.pg.keyboard.press(key)
            self.wait(300)
        self.pg.keyboard.press("Escape"); self.wait(300)
        self.top, self.lh = top, lh

    def first_line(self):
        return self.pg.evaluate("""() => { const v = document.querySelector('.editor-instance .monaco-editor .view-lines').getBoundingClientRect();
            const ls = [...document.querySelectorAll('.editor-instance .monaco-editor .margin-view-overlays .line-numbers')]
              .map(e => [parseInt(e.textContent), e.getBoundingClientRect().top]).filter(([n, y]) => y >= v.top - 1).sort((a, b) => a[1] - b[1]);
            return ls.length ? ls[0][0] : 1; }""")

    def line_box(self, a, b):
        """Box (x, y, w, h) in the 1920x1080 screenshot around lines a..b of the open editor."""
        r = self.pg.evaluate("""() => { const v = document.querySelector('.editor-instance .monaco-editor .view-lines').getBoundingClientRect();
                                         const lines = [...document.querySelectorAll('.editor-instance .monaco-editor .margin-view-overlays .line-numbers')]
                                           .map(e => [parseInt(e.textContent), e.getBoundingClientRect().top]);
                                         return {left: v.left, right: Math.min(v.right, window.innerWidth - 20), lines}; }""")
        ys = {n: y for n, y in r["lines"]}
        y0 = ys[a]; y1 = ys[b] + self.lh; s = 1.2
        return [round((r["left"] - 8) * s), round((y0 - 3 - self.TB) * s), round((r["right"] - r["left"] + 4) * s), round((y1 - y0 + 6) * s)]

    def status(self):
        return self.pg.evaluate("() => document.querySelector('.statusbar') ? document.querySelector('.statusbar').innerText : ''")

    def import_build(self, timeout=900):
        """Metals: import the sbt build (Bloop) and wait until compiled, as in Chapters 1-25. Returns True when ready."""
        t0 = time.time(); clicked = False
        while time.time() - t0 < 120 and not clicked:          # the prompt may sit in the notification centre, not as a toast
            self.wait(5000); self.command("Notifications: Show Notifications", 1000)
            btn = self.pg.locator(".notifications-center .monaco-button, .notifications-toasts .monaco-button", has_text="Import build")
            if btn.count(): btn.first.click(); clicked = True
        if not clicked: self.command("Metals: Import build", 2000)
        self.command("Notifications: Hide Notifications", 500)
        while time.time() - t0 < timeout:
            st = self.status()
            if "Bloop" in st and "ompiling" not in st and "ndexing" not in st and "mporting" not in st and "no target" not in st: self.wait(3000); break
            self.wait(2000)
        else: return False
        self.command("Notifications: Clear All Notifications", 800); self.hide_panel(); return True

    def shot(self, path):
        self.hide_panel(); self.pg.mouse.move(1599, 899); self.wait(200)
        self.pg.screenshot(path=path, clip={"x": 0, "y": self.TB, "width": 1600, "height": 900})
    def close(self):
        try: self.b.close(); self.pw.stop()
        finally: self.proc.terminate()
