"""Sync the exact in-app samples to the events in Android's screen recording."""
from array import array
import json
from math import ceil
import os
from pathlib import Path
import sys
import wave

ROOT = Path(__file__).resolve().parents[1]
RATE = 24_000
EVIDENCE = Path(os.environ.get("PICO_VERIFY_EVIDENCE", ROOT / "evidence"))
ASSETS = ROOT / "app/src/main/res/raw"
CUES = {
    "Splash": "splash", "Flutter": "flutter", "Borrow": "near", "Near": "near", "Drop": "drop", "Catch": "gong", "Follow": "near",
    "Sneeze": "sneeze", "Lock": "clasp", "Bank": "bank", "Lantern": "lantern", "Harbour": "gong",
}

events = json.loads((EVIDENCE / "events.json").read_text())
if len(sys.argv) > 1:
    visual_events = json.loads(Path(sys.argv[1]).read_text())
    assert [cue for _, cue in visual_events] == [cue for _, cue in events]
    events = visual_events

duration = max(21, ceil(max(time for time, _ in events)) + 2)
mixed = array("i", [0]) * (RATE * duration)

for t, cue in events:
    with wave.open(str(ASSETS / f"{CUES.get(cue, 'tap')}.wav"), "rb") as source:
        assert (source.getframerate(), source.getnchannels(), source.getsampwidth()) == (RATE, 1, 2)
        sample = array("h", source.readframes(source.getnframes()))
    if cue in ("Guard", "Bite", "Harbour"):
        sample = array("h", (sample[int(index * 0.72)] for index in range(int(len(sample) / 0.72))))
    start = max(0, round(t * RATE))
    for index, value in enumerate(sample, start=start):
        if index == len(mixed):
            break
        mixed[index] += round(value * 0.90)

with wave.open(str(EVIDENCE / "app-cues.wav"), "wb") as target:
    target.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
    target.writeframes(array("h", (max(-32768, min(32767, value)) for value in mixed)).tobytes())
