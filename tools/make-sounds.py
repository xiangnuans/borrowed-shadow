"""Synthesize the original stage cues as mono WAV assets."""
from math import exp, sin, tau
from pathlib import Path
from random import Random
import struct
import wave

RATE = 24_000
TARGET = Path(__file__).resolve().parents[1] / "app/src/main/res/raw"


def tone(t, frequency, decay):
    return sin(tau * frequency * t) * exp(-decay * t)


def save(name, seconds, waveform):
    frames = []
    for index in range(round(seconds * RATE)):
        t = index / RATE
        value = waveform(t) * min(1, t * 450, (seconds - t) * 130)
        frames.append(struct.pack("<h", round(max(-1, min(1, value)) * 32767)))
    with wave.open(str(TARGET / f"{name}.wav"), "wb") as output:
        output.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        output.writeframes(b"".join(frames))


save("tap", 0.2, lambda t: 0.37 * tone(t, 530, 42) + 0.14 * tone(t, 1280, 37))
save("near", 0.28, lambda t: 0.30 * tone(t, 880, 9) + 0.13 * tone(t, 1320, 13))
save("drop", 0.46, lambda t: 0.45 * sin(tau * (242 * t - 165 * t * t)) * exp(-9 * t)
     + 0.17 * tone(t, 119, 15))
save("gong", 1.55, lambda t: 0.47 * tone(t, 172, 3.2) + 0.20 * tone(t, 287, 4.1)
     + 0.16 * tone(t, 413, 5.7) + 0.13 * tone(t, 739, 10) + 0.10 * tone(t, 1123, 14))


def texture(seed, smoothing):
    source = Random(seed)
    value = 0.0

    def sample():
        nonlocal value
        value += (source.uniform(-1, 1) - value) * smoothing
        return value

    return sample


breath = texture(41, 0.26)
splash = texture(78, 0.14)
save("sneeze", 0.42, lambda t: 0.86 * breath() * min(1, t * 70) * exp(-t * 7)
     + 0.17 * sin(tau * (194 * t - 215 * t * t)) * exp(-t * 13))
save("clasp", 0.20, lambda t: 0.35 * tone(t, 740, 65) + 0.17 * tone(t, 1730, 48)
     + (0.16 * tone(t - 0.040, 460, 63) if t > 0.040 else 0))
save("bank", 0.31, lambda t: 0.56 * splash() * exp(-t * 14)
     + 0.24 * sin(tau * (180 * t + 470 * t * t)) * exp(-t * 25))
save("lantern", 0.68, lambda t: 0.24 * tone(t, 741, 9) + 0.15 * tone(t, 1130, 13)
     + (0.14 * tone(t - 0.086, 1046, 10) if t > 0.086 else 0))
