"""Taps the first thing on screen whose text matches. An optional second argument waits that many seconds first."""
import re, subprocess, sys, time
want = sys.argv[1]
for _ in range(6):
    subprocess.run(["adb", "shell", "uiautomator", "dump", "/sdcard/ui.xml"], capture_output=True)
    xml = subprocess.run(["adb", "exec-out", "cat", "/sdcard/ui.xml"], capture_output=True).stdout.decode("utf-8", "replace")
    for node in re.findall(r"<node [^>]*>", xml):
        text = re.search(r' text="([^"]*)"', node).group(1)
        if text.lower() == want.lower():
            x1, y1, x2, y2 = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node).groups())
            time.sleep(float(sys.argv[2]) if len(sys.argv) > 2 else 0)
            subprocess.run(["adb", "shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)], check=True)
            sys.exit(0)
    time.sleep(2)
sys.exit(f"Not on screen: {want}")
