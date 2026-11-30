#!/usr/bin/env python3
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET


def main(serial):
    def adb(*args):
        return subprocess.check_output(["adb", "-s", serial, *args], text=True)

    def hierarchy():
        target = "/sdcard/folk-preview-test.xml"
        for _ in range(4):
            if "dumped to" in adb("shell", "uiautomator", "dump", target):
                return ET.fromstring(adb("exec-out", "cat", target))
            time.sleep(0.5)
        raise AssertionError("Could not read the current window")

    def center(node):
        left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
        return (left + right) // 2, (top + bottom) // 2

    def tab(tree, label):
        return next(node for node in tree.iter("node") if
                    node.get("content-desc", "").split(",")[0] == label or node.get("text") == label)

    def assert_page(tree, page, label):
        assert any(node.get("resource-id") == f"theme_preview_{page}" for node in tree.iter("node")), page
        entry = tab(tree, label)
        x, y = center(entry)
        selected = [node for node in tree.iter("node") if node.get("selected") == "true"]
        assert len(selected) == 1, page
        left, top, right, bottom = map(int, re.findall(r"\d+", selected[0].get("bounds")))
        assert left <= x <= right and top <= y <= bottom, page

    def saved_state():
        return adb("shell", "run-as", "me.yuki.folk", "sh", "-c",
                   "'find shared_prefs files -type f | sort | while IFS= read -r path; do sha256sum \"$path\"; done'")

    before = saved_state()
    tree = hierarchy()
    assert_page(tree, "Home", "Home")
    for page, label in [("KModule", "KPModule"), ("SuperUser", "Superuser"), ("AModule", "System Module"),
                        ("Settings", "Settings"), ("Home", "Home"), ("Settings", "Settings")]:
        x, y = center(tab(tree, label))
        adb("shell", "input", "tap", str(x), str(y))
        time.sleep(0.45)
        tree = hierarchy()
        assert_page(tree, page, label)
    assert saved_state() == before, "Navigation changed saved application state"
    x, y = center(tab(tree, "Return to theme import"))
    adb("shell", "input", "tap", str(x), str(y))
    assert not any(node.get("resource-id", "").startswith("theme_preview_") for node in hierarchy().iter("node"))
    print("Five preview tabs, selected state, saved state and toolbar exit passed")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("Open a theme preview on an English-language debug device, then pass its adb serial.")
    main(sys.argv[1])
