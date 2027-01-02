#!/usr/bin/env python3
"""Walks the installed Bluffsy debug build through every feature on an emulator (offline) with adb + uiautomator.

Each step prints PASS/FAIL with the texts it saw and saves a screenshot to $OUT. Ends with a logcat crash scan.
Exit code 1 if any step failed. Helpers come from CrazyCircle's tour."""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

PKG = "com.bluffsy.game"
OUT = os.environ.get("OUT", "screenshots")
os.makedirs(OUT, exist_ok=True)
results = []
W, H = 1080, 2400


def adb(*a):
    return subprocess.run(["adb", *a], capture_output=True).stdout.decode("utf-8", errors="replace")


def screen_size():
    global W, H
    m = re.search(r"(\d+)x(\d+)", adb("shell", "wm", "size"))
    if m:
        W, H = int(m.group(1)), int(m.group(2))


def dump():
    for _ in range(4):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        xml = adb("exec-out", "cat", "/sdcard/ui.xml")
        if "<hierarchy" in xml:
            break
        time.sleep(1)
    nodes = []
    try:
        for n in ET.fromstring(xml).iter("node"):
            for t in (n.get("text") or "", n.get("content-desc") or ""):
                m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds") or "")
                if t and m:
                    x1, y1, x2, y2 = map(int, m.groups())
                    cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
                    if 0 < cy < H and 0 < cx < W and y2 > y1:
                        nodes.append((t, cx, cy))
    except ET.ParseError:
        pass
    # the emulator's own launcher sometimes stalls; tap Wait
    for t, x, y in nodes:
        if t == "Wait":
            adb("shell", "input", "tap", str(x), str(y))
            time.sleep(2)
            return dump()
    return nodes


def texts():
    return [t for t, _, _ in dump()]


def shot(name):
    with open(f"{OUT}/{name}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)


def swipe_up():
    adb("shell", "input", "swipe", str(W // 2), str(int(H * 0.72)), str(W // 2), str(int(H * 0.30)), "350")
    time.sleep(0.8)


def swipe_down():
    # starts low on the screen so it never lands on the bottle or the wheel (a drag there spins them)
    adb("shell", "input", "swipe", str(W // 2), str(int(H * 0.70)), str(W // 2), str(int(H * 0.92)), "300")
    time.sleep(0.7)


def tap(label, scroll=5, exact=False, wait=1.4):
    for i in range(scroll + 1):
        for t, x, y in dump():
            if (t == label) if exact else (label.lower() in t.lower()):
                adb("shell", "input", "tap", str(x), str(y))
                time.sleep(wait)
                return True
        if i < scroll:
            swipe_up()
    return False


def top():
    for _ in range(7):
        swipe_down()


def back():
    adb("shell", "input", "keyevent", "4")
    time.sleep(1.2)


def step(name, ok, detail=""):
    results.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {name}  {detail}", flush=True)


def expect(name, needles, shot_name=None, scroll=0):
    seen = []
    for i in range(scroll + 1):
        seen = texts()
        if all(any(n.lower() in t.lower() for t in seen) for n in needles):
            break
        if i < scroll:
            swipe_up()
    ok = all(any(n.lower() in t.lower() for t in seen) for n in needles)
    if shot_name:
        shot(shot_name)
    step(name, ok, f"expected={needles} visible={seen[:22]}")
    return ok


def pixel_luma(png_path, x, y):
    try:
        from PIL import Image
        im = Image.open(png_path).convert("RGB")
        r, g, b = im.getpixel((x, y))
        return 0.299 * r + 0.587 * g + 0.114 * b
    except Exception as e:
        print("pixel check skipped:", e)
        return None


def launch():
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(5)


def home():
    tap("Home", scroll=0, exact=True)
    top()



def find(label, exact=False):
    for t, x, y in dump():
        if (t == label) if exact else (label.lower() in t.lower()):
            return x, y
    return None


def hide_kb():
    """Closes the on-screen keyboard if it is up (Back would otherwise only close the keyboard)."""
    if "mInputShown=true" in adb("shell", "dumpsys", "input_method"):
        adb("shell", "input", "keyevent", "4")
        time.sleep(0.8)


def type_into(field_label, text):
    tap(field_label, scroll=3)
    adb("shell", "input", "text", text.replace(" ", "%s"))
    time.sleep(0.6)


IMP_TEXTS = []


def peek_all(n, tag="", check_lock=False):
    """Holds each chit, reads it, lets go and passes on. Returns {player: 'crew'|'imp', ...} and the words seen."""
    roles, words = {}, set()
    for i in range(n):
        seen = texts()
        name = None
        for k, t in enumerate(seen):
            if t == "Pass the phone to" and k + 1 < len(seen):
                name = seen[k + 1]
        if check_lock and i == 0:
            tap("Done. Pass to", scroll=0, wait=1)
            step("can't pass on before peeking", any("Chit 1 of" in t for t in texts()))
        pos = find("Hold to see your secret word")
        if not pos:
            step(f"chit {i + 1} is there", False, f"visible={seen[:15]}")
            return roles, words
        hold = subprocess.Popen(["adb", "shell", "input", "swipe", str(pos[0]), str(pos[1]), str(pos[0]), str(pos[1]), "5000"])
        time.sleep(1.6)
        open_txt = texts()
        if i < 2 or "You're the impostor" in open_txt:
            shot(f"{tag}chit_{i + 1}")
        hold.wait()
        time.sleep(0.6)
        closed = texts()
        if "You're the impostor" in open_txt:
            roles[name] = "imp"
            IMP_TEXTS[:] = open_txt
        elif "Your secret word" in open_txt:
            roles[name] = "crew"
            k = open_txt.index("Your secret word")
            if k + 1 < len(open_txt):
                words.add(open_txt[k + 1])
        else:
            roles[name] = "?"
        if i == 0:
            step("chit hides the word again after letting go", "Your secret word" not in closed and "You're the impostor" not in closed)
        if not (tap("Done. Pass to", scroll=1, wait=1.2) or tap("Everyone has seen it", scroll=1, wait=1.5)):
            step(f"pass button after chit {i + 1}", False, f"visible={closed[:15]}")
    return roles, words


def crash_scan():
    log = adb("logcat", "-d")
    lines = log.splitlines()
    crashes = [lines[i] for i, l in enumerate(lines) if "FATAL EXCEPTION" in l and any(f"Process: {PKG}" in x for x in lines[i + 1:i + 4])]
    anr = [l for l in lines if "ANR in " + PKG in l]
    step("no crashes in logcat", not crashes and not anr, "; ".join((crashes + anr)[:5]))
    if crashes:
        idx = log.find("FATAL EXCEPTION")
        print(log[idx: idx + 4000])


def main():
    screen_size()
    adb("logcat", "-c")
    adb("shell", "pm", "grant", PKG, "android.permission.POST_NOTIFICATIONS")
    adb("shell", "am", "force-stop", PKG)
    launch()

    expect("home opens", ["Bluffsy", "Bluff smart. Trust no one.", "Start a game", "Tonight's pick"], "01_home")
    expect("home rows", ["Game modes", "How to play", "Custom words", "Invite the gang on WhatsApp"], scroll=2)
    shot("01b_home_rows")
    top()

    tap("How to play", scroll=3)
    expect("how to play", ["Pass and peek", "Give clues", "Vote"], "02_how")
    back()
    tap("Game modes", scroll=3)
    expect("modes list", ["Classic", "Undercover", "Double trouble", "Question time", "Chaos"], "03_modes")
    tap("Classic", scroll=0)
    expect("setup opens with players", ["New game", "Players", "Amma", "Karthik"], "04_setup")

    # add and remove a player
    type_into("Add a name", "Ravi")
    tap("Add player", scroll=0, exact=True, wait=1)
    expect("player added", ["Ravi", "6 of 20"])
    hide_kb()
    tap("Remove Ravi", scroll=2, exact=True, wait=1)
    step("player removed", not any(t == "Ravi" for t in texts()))
    tap("Easy", scroll=4, exact=True)
    tap("1m", scroll=4, exact=True)
    expect("setup options", ["Round timer", "1m", "8m"], "05_setup_bottom", scroll=3)
    tap("Deal the chits", scroll=0)

    # ---- round 1: catch the impostor
    expect("first chit", ["Pass the phone to", "Chit 1 of 5"], "06_pass")
    roles, words = peek_all(5, "r1_", check_lock=True)
    imps = [n for n, r in roles.items() if r == "imp"]
    step("exactly one impostor in Classic", len(imps) == 1, f"roles={roles}")
    step("everyone else saw the same word", len(words) == 1, f"words={words}")
    step("impostor gets a clue (switch on by default)", any(t.startswith("Clue: ") for t in IMP_TEXTS), f"imp chit={IMP_TEXTS[:12]}")
    expect("round starts", ["Clue time", "Stop, let's vote", "Pause", "Giving a clue now"], "07_round")
    first = None
    seen_r = texts()
    if "Giving a clue now" in seen_r:
        first = seen_r[seen_r.index("Giving a clue now") + 1]
    tap("Next player", scroll=0, wait=1)
    seen_r = texts()
    second = seen_r[seen_r.index("Giving a clue now") + 1] if "Giving a clue now" in seen_r else None
    step("turn highlight moves to the next player", first and second and first != second, f"{first} -> {second}")
    shot("07b_round_next_turn")
    for _ in range(4):
        tap("Next", scroll=0, wait=0.5)
    expect("after everyone, clue round 2 starts", ["Clue round 2"], "07c_round_two")
    tap("Pause", scroll=0, exact=True, wait=1.5)
    t1 = [t for t in texts() if re.match(r"^\d:\d\d$", t)]
    time.sleep(2.2)
    t2 = [t for t in texts() if re.match(r"^\d:\d\d$", t)]
    step("pause stops the clock", t1 == t2 and t1, f"{t1} {t2}")
    tap("Resume", scroll=0, exact=True)
    tap("Stop, let's vote", scroll=1)
    expect("vote screen", ["Who's bluffing?", "Reveal the truth"], "08_vote")
    if imps:
        tap(imps[0], scroll=1, exact=True, wait=0.8)
    tap("Reveal the truth", scroll=2)
    expect("impostor gets a last guess", ["Caught you", "Show the word"], "09_guess")
    tap("Show the word", scroll=1)
    expect("word shown with yes/no", ["Did they guess it?", "No, crew wins"])
    tap("No, crew wins", scroll=1)
    expect("crew wins", ["Crew wins!", "Play again, same gang", "Brag on WhatsApp"], "10_result_crew")
    expect("scoreboard and nudge offer", ["Scoreboard", "Fancy a round tomorrow?"], scroll=3)
    shot("10b_result_bottom")
    tap("No thanks", scroll=2, exact=True)
    step("nudge offer goes away", not any("Fancy a round" in t for t in texts()))
    top()

    # ---- round 2: clue switched off, wrong accusation, impostor escapes
    tap("Change setup", scroll=2)
    expect("clue switch in setup", ["Clue for the impostor", "They see the category and one clue word"], "05b_clue_on", scroll=4)
    tap("Clue for the impostor", scroll=0, wait=1)
    expect("clue switch off", ["No clue at all. Much harder to bluff"], "05c_clue_off")
    tap("Deal the chits", scroll=0)
    IMP_TEXTS[:] = []
    roles, words = peek_all(5, "r2_")
    step("no clue when the switch is off", "No clue this time. Listen carefully and bluff." in IMP_TEXTS and not any(t.startswith("Clue: ") for t in IMP_TEXTS), f"imp chit={IMP_TEXTS[:12]}")
    imps = [n for n, r in roles.items() if r == "imp"]
    tap("Stop, let's vote", scroll=1)
    crew = [n for n, r in roles.items() if r == "crew"]
    if crew:
        tap(crew[0], scroll=1, exact=True, wait=0.8)
    tap("Reveal the truth", scroll=2)
    expect("impostor escapes", ["The impostor wins!"], "11_result_imp")
    tap("Back home", scroll=5, exact=True)

    # ---- history
    tap("History", scroll=0, exact=True)
    expect("history counts rounds", ["2 rounds played", "Caught", "Escaped"], "12_history")
    tap("Home", scroll=0, exact=True)
    tap("Start a game", scroll=0)
    tap("Clue for the impostor", scroll=4, wait=1)
    expect("clue switch back on and remembered", ["They see the category and one clue word"])
    back()
    tap("History", scroll=0, exact=True)

    # ---- settings: dark theme, text size
    tap("Settings", scroll=0, exact=True)
    expect("settings", ["Theme", "Text size", "Sounds", "Vibration", "Evening game pack"], "13_settings")
    tap("Midnight", scroll=0, exact=True, wait=1.5)
    shot("14_settings_dark")
    luma = pixel_luma(f"{OUT}/14_settings_dark.png", W // 2, int(H * 0.5))
    step("Midnight theme is dark", luma is not None and luma < 70, f"luma={luma}")
    tap("Home", scroll=0, exact=True)
    shot("15_home_dark")
    tap("Settings", scroll=0, exact=True)
    tap("Extra large", scroll=0, exact=True, wait=1.2)
    shot("16_text_xl")
    tap("Normal", scroll=0, exact=True)
    expect("settings rows", ["More apps from us", "Reset scoreboard"], scroll=2)
    top()
    tap("Ice blue", scroll=0, exact=True, wait=1.5)
    shot("17_settings_light")
    luma = pixel_luma(f"{OUT}/17_settings_light.png", W // 2, int(H * 0.5))
    step("Ice blue theme is light", luma is not None and luma > 200, f"luma={luma}")

    # ---- custom words
    tap("Custom words", scroll=3)
    expect("custom lists", ["Our family"], "18_custom")
    type_into("New list, like Office gang", "Office gang")
    tap("Create list", scroll=0, exact=True, wait=1.2)
    for w in ("Chai break", "Lift", "Payslip"):
        type_into("Add a word or phrase", w)
        tap("Add word", scroll=0, exact=True, wait=0.8)
    expect("three words added", ["3 words", "Payslip"], "19_custom_edit")
    hide_kb()
    back()
    expect("back to custom lists", ["Office gang", "3 words"])
    back()
    expect("back home from custom words", ["Start a game"])

    # ---- undercover: nobody's chit says impostor
    top()
    tap("Start a game", scroll=0)
    tap("Undercover", scroll=3, exact=True)
    expect("custom list is a category", ["Office gang"], scroll=4)
    tap("Deal the chits", scroll=0)
    roles, words = peek_all(5, "uc_")
    step("undercover impostor is not told", all(r == "crew" for r in roles.values()) and len(words) == 2, f"roles={roles} words={words}")
    tap("Stop, let's vote", scroll=1)
    names = ["Amma", "Appa", "Priya", "Arun", "Karthik"]
    tap(names[0], scroll=1, exact=True, wait=0.8)
    tap("Reveal the truth", scroll=2)
    expect("undercover result", ["the impostor had"], "20_result_undercover", scroll=2)
    top()
    tap("Change setup", scroll=3)

    # ---- chaos shows the Nobody button
    tap("Chaos", scroll=3, exact=True)
    tap("Deal the chits", scroll=0)
    peek_all(5, "ch_")
    tap("Stop, let's vote", scroll=1)
    expect("chaos vote has Nobody", ["Nobody. It's a trap!"], "21_vote_chaos", scroll=2)

    # ---- leaving a round asks first
    back()
    expect("leave asks first", ["Leave this round?", "Keep playing"], "22_leave")
    tap("Leave", scroll=0, exact=True)
    expect("back home after leaving", ["Start a game"])

    # ---- invite opens WhatsApp or the share sheet and we come back
    tap("Invite the gang", scroll=4)
    time.sleep(2)
    shot("23_invite")
    back(); back()
    launch()
    expect("app alive after share", ["Bluffsy"])

    crash_scan()
    passed = sum(1 for r in results if r)
    print(f"\nTOUR RESULT: {passed}/{len(results)} steps passed")
    sys.exit(0 if all(results) else 1)


if __name__ == "__main__":
    main()
