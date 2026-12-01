"""Observe the existing delayed QA worker without polling or changing settings."""
import pathlib
import subprocess

DEVICE = "R5CT90ERNCD"
ROOT = pathlib.Path(__file__).parent

def adb(*args):
    return subprocess.run(["adb", "-s", DEVICE, *args], capture_output=True, check=True)

def broadcast(action):
    adb("shell", "am", "broadcast", "-n", "com.wallpaperstudio.app/.QaTestReceiver",
        "-a", "com.wallpaperstudio.app.QA_" + action)

stream = subprocess.Popen(
    ["adb", "-s", DEVICE, "logcat", "-T", "1", "-v", "brief",
     "WallpaperStudioQA:I", "RotationPipeline:I", "AutoChangeWorker:I", "AndroidRuntime:E", "*:S"],
    stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace"
)
try:
    broadcast("WALLPAPER_IDS")
    broadcast("PERIODIC_PROBE")
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    completed = False
    with (ROOT / "background-worker-log.txt").open("w", encoding="utf-8") as output:
        for line in stream.stdout:
            output.write(line)
            output.flush()
            print(line.strip(), flush=True)
            if "AutoChangeWorker" in line and "rotation stage=" in line:
                if "ok=true" not in line:
                    raise RuntimeError("Background rotation did not succeed")
                completed = True
                broadcast("WALLPAPER_IDS")
                broadcast("ROTATION_DIAGNOSE")
            if completed and "diag_status" in line:
                break
    if not completed:
        raise RuntimeError("No successful worker completion observed")
finally:
    stream.terminate()
