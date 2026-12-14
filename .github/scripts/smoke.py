"""Emulator smoke test: launches the release APK, walks the signed-out flow, checks for crashes, saves screenshots."""
import re, subprocess, sys, time, os

PKG = "com.sustainablesolution360.jobradar"
OUT = sys.argv[1] if len(sys.argv) > 1 else "shots"
os.makedirs(OUT, exist_ok=True)

def adb(*a, check=True):
    return subprocess.run(["adb", *a], capture_output=True, text=True, check=check).stdout

def shot(name):
    with open(f"{OUT}/{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)
    print("screenshot", name)

def dump():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
    return adb("shell", "cat", "/sdcard/ui.xml", check=False)

def tap_text(text, exact=True, timeout=20):
    end = time.time() + timeout
    while time.time() < end:
        xml = dump()
        for m in re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
            t = m.group(1)
            if (t == text) if exact else (text.lower() in t.lower()):
                x1, y1, x2, y2 = map(int, m.groups()[1:])
                adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
                print("tapped", text)
                return True
        time.sleep(1)
    print("NOT FOUND:", text)
    return False

def has_text(text, timeout=20):
    end = time.time() + timeout
    while time.time() < end:
        if text.lower() in dump().lower():
            return True
        time.sleep(1)
    return False

def crashed():
    log = adb("logcat", "-d", "-b", "crash", check=False)
    return PKG in log and ("FATAL EXCEPTION" in log), log

ok = True
adb("logcat", "-c", check=False)
adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS", check=False)
adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")
time.sleep(6)
shot("01_welcome")
if not has_text("Every job in Pakistan"):
    print("FAIL: welcome screen text missing"); ok = False

if tap_text("Create free account"):
    time.sleep(2); shot("02_signup")
    if tap_text("Country you live in", exact=False):
        time.sleep(2); shot("03_country_picker")
        adb("shell", "input", "keyevent", "4"); time.sleep(1)
    adb("shell", "input", "keyevent", "4"); time.sleep(2)

if tap_text("Sign in"):
    time.sleep(2)
    xml = dump()
    fields = [tuple(map(int, m.groups())) for m in re.finditer(r'class="android.widget.EditText"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml)]
    print("edit fields:", fields)
    if len(fields) >= 2:
        for (x1, y1, x2, y2), val in zip(fields[:2], ["smoke.test.jobradar@example.com", "WrongPass123"]):
            adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)); time.sleep(0.6)
            adb("shell", "input", "text", val); time.sleep(0.6)
        adb("shell", "input", "keyevent", "111"); time.sleep(0.5)  # hide keyboard
        tap_text("Sign in")
        if has_text("Wrong email or password", timeout=30) or has_text("Too many", timeout=1):
            print("OK: live API answered the login with a readable error")
        else:
            print("WARN: expected login error text not found")
        shot("04_signin_error")
    else:
        print("FAIL: sign-in fields not found"); ok = False

# Dark theme look
adb("shell", "cmd", "uimode", "night", "yes", check=False); time.sleep(3)
adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity"); time.sleep(3)
shot("05_dark")
adb("shell", "cmd", "uimode", "night", "no", check=False)

c, log = crashed()
if c:
    print("FAIL: app crashed\n", log[-6000:]); ok = False
with open(f"{OUT}/logcat.txt", "w") as f:
    f.write(adb("logcat", "-d", "*:W", check=False)[-200000:])
print("SMOKE", "PASSED" if ok else "FAILED")
sys.exit(0 if ok else 1)
