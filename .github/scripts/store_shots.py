"""Store screenshots: signs in to the demo account on a local backend and captures the main screens."""
import json, re, subprocess, sys, time, os

PKG = "com.sustainablesolution360.jobradar.debug"
ACT = "com.sustainablesolution360.jobradar.MainActivity"
OUT = sys.argv[1] if len(sys.argv) > 1 else "shots"
ids = json.load(open(f"{OUT}/ids.json"))

def adb(*a, check=False):
    return subprocess.run(["adb", *a], capture_output=True, text=True, check=check).stdout

def shot(name, wait=4):
    time.sleep(wait)
    with open(f"{OUT}/{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)
    print("screenshot", name, flush=True)

def dump():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    return adb("shell", "cat", "/sdcard/ui.xml")

def nodes(xml):
    for m in re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        yield m.group(1), tuple(map(int, m.groups()[1:]))

def tap_text(text, exact=True, timeout=20, last=False):
    end = time.time() + timeout
    while time.time() < end:
        hits = [b for t, b in nodes(dump()) if ((t == text) if exact else (text.lower() in t.lower()))]
        if hits:
            x1, y1, x2, y2 = hits[-1] if last else hits[0]
            adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)); print("tapped", text, flush=True)
            return True
        time.sleep(1)
    print("NOT FOUND:", text, flush=True); return False

def link(uri):
    adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW", "-d", uri, PKG)

# Clean status bar (9:41, full battery and signal)
adb("shell", "settings", "put", "global", "sysui_demo_allowed", "1")
for cmd in (["enter"], ["clock", "-e", "hhmm", "0941"], ["battery", "-e", "level", "100", "-e", "plugged", "false"],
            ["network", "-e", "wifi", "show", "-e", "level", "4"], ["network", "-e", "mobile", "show", "-e", "datatype", "4g", "-e", "level", "4"],
            ["notifications", "-e", "visible", "false"]):
    adb("shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", *cmd)

adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
adb("shell", "cmd", "uimode", "night", "no")
adb("shell", "am", "start", "-W", "-n", f"{PKG}/{ACT}"); time.sleep(6)

# Sign in
tap_text("Sign in", last=True); time.sleep(2)
fields = [tuple(map(int, m.groups())) for m in re.finditer(r'class="android.widget.EditText"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', dump())]
for (x1, y1, x2, y2), val in zip(fields[:2], [ids["email"], ids["password"]]):
    adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)); time.sleep(0.6)
    adb("shell", "input", "text", val); time.sleep(0.6)
adb("shell", "input", "keyevent", "111"); time.sleep(0.5)
tap_text("Sign in", last=True)
time.sleep(10)
shot("01_home")

link("jobradar://job/tab/browse"); shot("02_jobs", 7)
link(f"jobradar://job/{ids['detail']}"); shot("03_job_detail", 7)
adb("shell", "input", "swipe", "540", "1700", "540", "700", "500"); shot("04_job_detail_more", 3)
link("jobradar://job/tab/deadlines"); shot("05_deadlines", 6)
link("jobradar://job/tab/tracker"); shot("06_tracker", 6)
link("jobradar://job/tab/matches"); shot("07_matches", 8)
link(f"jobradar://job/{ids['match']}"); shot("08_match_detail", 7)
link("jobradar://job/tab/home")
if tap_text("Profile", last=True): shot("09_profile", 5)
if tap_text("Pro", exact=False, timeout=8): shot("10_pro", 5)

adb("shell", "cmd", "uimode", "night", "yes"); time.sleep(3)
link("jobradar://job/tab/home"); shot("11_dark_home", 7)
link("jobradar://job/tab/browse"); shot("12_dark_jobs", 7)
adb("shell", "cmd", "uimode", "night", "no")

with open(f"{OUT}/logcat.txt", "w") as f:
    f.write(adb("logcat", "-d", "*:W")[-200000:])
print("DONE")
