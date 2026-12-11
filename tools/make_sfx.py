#!/usr/bin/env python3
"""Synthesizes every sound effect and both music loops for The Malady of the Oort Cloud.

    python3 tools/make_sfx.py

Writes 22050 Hz mono 16-bit WAVs into assets/sfx and assets/music. These are placeholders:
drop in a real recording with the same file name and the game uses it instead.
"""
import os
import numpy as np
from scipy.io import wavfile
from scipy.signal import lfilter

SR = 22050
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets")
rng = np.random.default_rng(7)


def t(sec):
    return np.arange(int(SR * sec)) / SR


def env(n, a=0.005, r=0.1, sus=1.0):
    """Attack, then exponential decay over the whole length."""
    x = np.arange(n) / SR
    e = np.minimum(1, x / max(a, 1e-4))
    return e * np.exp(-x / max(r, 1e-4)) * sus


def sine(f, sec, ph=0.0):
    return np.sin(2 * np.pi * f * t(sec) + ph)


def sweep(f0, f1, sec, shape=np.sin):
    f = np.linspace(f0, f1, int(SR * sec))
    return shape(2 * np.pi * np.cumsum(f) / SR)


def square(x):
    return np.sign(np.sin(x))


def noise(sec):
    return rng.uniform(-1, 1, int(SR * sec))


def lowpass(x, cut):
    a = np.exp(-2 * np.pi * cut / SR)
    return lfilter([1 - a], [1, -a], x)


def highpass(x, cut):
    return x - lowpass(x, cut)


def cat(*parts):
    return np.concatenate(parts)


def gap(sec):
    return np.zeros(int(SR * sec))


def mix(*parts):
    n = max(len(p) for p in parts)
    out = np.zeros(n)
    for p in parts:
        out[: len(p)] += p
    return out


def at(x, sec, total):
    out = np.zeros(int(SR * total))
    i = int(sec * SR)
    out[i: i + len(x)] += x[: max(0, len(out) - i)]
    return out


def save(folder, name, x, peak=0.25):
    x = np.asarray(x, dtype=np.float64)
    m = np.max(np.abs(x)) or 1
    x = x / m * peak
    os.makedirs(os.path.join(ROOT, folder), exist_ok=True)
    wavfile.write(os.path.join(ROOT, folder, name + ".wav"), SR, (x * 32767).astype(np.int16))


def note(f, sec, a=0.004, r=0.15):
    return sine(f, sec) * env(int(SR * sec), a, r)


def rhodes(f, sec):
    """Electric piano-ish: sine + bell partial with fast decay + soft tremolo."""
    x = t(sec)
    body = np.sin(2 * np.pi * f * x) * np.exp(-x / 1.4)
    bell = 0.35 * np.sin(2 * np.pi * f * 3.98 * x) * np.exp(-x / 0.18)
    trem = 1 + 0.08 * np.sin(2 * np.pi * 4.5 * x)
    a = np.minimum(1, x / 0.004)
    return (body + bell) * trem * a


def mtof(m):
    return 440.0 * 2 ** ((m - 69) / 12)


# ------------------------- UI -------------------------
save("sfx", "ui_move", note(1800, 0.04, 0.002, 0.012), 0.12)
save("sfx", "ui_select", cat(note(660, 0.06, 0.003, 0.05), note(990, 0.08, 0.003, 0.06)), 0.18)
save("sfx", "ui_back", cat(note(700, 0.05, 0.003, 0.04), note(470, 0.06, 0.003, 0.05)), 0.14)
save("sfx", "ui_error", cat(square(2 * np.pi * 140 * t(0.06)) * 0.6, gap(0.03), square(2 * np.pi * 140 * t(0.06)) * 0.6), 0.14)
save("sfx", "ui_toggle", cat(lowpass(noise(0.01), 3000), sweep(900, 1200, 0.05) * env(int(SR * 0.05), 0.002, 0.02)), 0.14)
save("sfx", "ui_slider", note(800, 0.025, 0.001, 0.01), 0.10)
save("sfx", "ui_open", lowpass(noise(0.18), 1200) * np.linspace(0.2, 1, int(SR * 0.18)) * np.linspace(1, 0, int(SR * 0.18)) ** 0.5, 0.12)
save("sfx", "ui_close", lowpass(noise(0.18), 900) * np.linspace(1, 0.1, int(SR * 0.18)), 0.10)
save("sfx", "ui_reward", cat(*[note(mtof(m), 0.09, 0.003, 0.12) for m in (72, 76, 79, 84)], note(mtof(88), 0.25, 0.003, 0.3)), 0.2)

# ------------------------- world -------------------------
# soft icy footstep: filtered noise crunch
step = highpass(lowpass(noise(0.09), 2500), 300) * env(int(SR * 0.09), 0.002, 0.03)
save("sfx", "step", step, 0.10)
# pickup: sparkly rising arpeggio
save("sfx", "pickup", cat(*[note(mtof(m), 0.06, 0.002, 0.08) for m in (79, 83, 86, 91)]), 0.2)
# use: wooden thunk
thunk = sine(140, 0.12) * env(int(SR * 0.12), 0.002, 0.04) + 0.4 * lowpass(noise(0.12), 800) * env(int(SR * 0.12), 0.001, 0.02)
save("sfx", "use", thunk, 0.18)
# fail: cartoon bloop down
save("sfx", "fail", sweep(520, 180, 0.22) * env(int(SR * 0.22), 0.005, 0.15), 0.16)
# to-do done: chime
save("sfx", "todo", mix(rhodes(mtof(84), 0.9), at(rhodes(mtof(91), 0.8), 0.1, 0.9)), 0.2)
# death: sad trombone (wah wah wah waaaah)


def trombone(f0, f1, sec, vib=0.0):
    x = t(sec)
    f = np.linspace(f0, f1, len(x)) * (1 + vib * np.sin(2 * np.pi * 6 * x))
    ph = 2 * np.pi * np.cumsum(f) / SR
    tone = sum((0.6 ** k) * np.sin(ph * (k + 1)) for k in range(6))
    return lowpass(tone, 1400) * np.minimum(1, x / 0.03) * np.minimum(1, (sec - x) / 0.06)


save("sfx", "death", cat(trombone(mtof(58), mtof(57.6), 0.35), trombone(mtof(57), mtof(56.6), 0.35),
                          trombone(mtof(56), mtof(55.6), 0.35), trombone(mtof(55), mtof(54.5), 1.1, 0.03)), 0.22)
# rewind: tape whoosh going up
rw = sweep(200, 2400, 0.6, square) * 0.25 + lowpass(noise(0.6), 3000)
save("sfx", "rewind", rw * np.linspace(0.3, 1, len(rw)) * np.linspace(1, 0, len(rw)) ** 0.3, 0.14)
# insult landed: rimshot (ba-dum-tss)
tom = lambda f: sweep(f * 1.4, f, 0.14) * env(int(SR * 0.14), 0.001, 0.06)
cym = highpass(noise(0.5), 5000) * env(int(SR * 0.5), 0.001, 0.18)
save("sfx", "insult_ok", mix(tom(180), at(tom(140), 0.16, 0.9), at(cym, 0.32, 0.9)), 0.22)
# insult missed: crowd "ooooh" (formant-ish hum + noise)
oo = sum(np.sin(2 * np.pi * f * t(0.9)) * w for f, w in ((220, 1), (330, 0.4), (440, 0.25)))
oo = (oo + 0.3 * lowpass(noise(0.9), 600)) * np.sin(np.linspace(0, np.pi, int(SR * 0.9)))
oo *= 1 - 0.15 * np.linspace(0, 1, len(oo))
save("sfx", "insult_bad", oo, 0.18)
# vending clunk + gummies rattle
clunk = sine(90, 0.2) * env(int(SR * 0.2), 0.002, 0.06) + 0.5 * lowpass(noise(0.2), 600) * env(int(SR * 0.2), 0.001, 0.04)
rattle = sum(at(highpass(noise(0.03), 2000) * env(int(SR * 0.03), 0.001, 0.01), 0.25 + 0.05 * k, 0.7) for k in range(6))
save("sfx", "vend", mix(clunk, rattle), 0.22)
# thaw: sizzle that rises into a drip
sz = highpass(noise(1.0), 3000) * np.linspace(0.2, 1, int(SR * 1.0)) * np.linspace(1, 0, int(SR * 1.0)) ** 0.5
drip = sweep(600, 1400, 0.08) * env(int(SR * 0.08), 0.001, 0.03)
save("sfx", "thaw", mix(sz, at(drip, 0.95, 1.2)), 0.18)
# hint: ship computer beep-boop
save("sfx", "hint", cat(note(1047, 0.07, 0.002, 0.05), note(784, 0.07, 0.002, 0.05), note(1319, 0.1, 0.002, 0.08)), 0.15)
# learned a comeback: ding
save("sfx", "learn", rhodes(mtof(88), 0.6), 0.18)
# battle won / lost
save("sfx", "battle_win", cat(*[note(mtof(m), 0.1, 0.003, 0.12) for m in (67, 72, 76)], rhodes(mtof(79), 0.8)), 0.22)
save("sfx", "battle_lose", cat(note(mtof(60), 0.18, 0.005, 0.2), note(mtof(55), 0.5, 0.005, 0.4)), 0.18)
# chapter end fanfare
fan = cat(*[mix(rhodes(mtof(m), 0.22), 0.5 * rhodes(mtof(m - 12), 0.22)) for m in (72, 74, 76, 79)],
          mix(rhodes(mtof(84), 1.6), rhodes(mtof(79), 1.6), rhodes(mtof(76), 1.6)))
save("sfx", "end", fan, 0.24)
# talk blip (pitch-shifted per character at play time)
save("sfx", "blip", sweep(520, 560, 0.05, square) * env(int(SR * 0.05), 0.002, 0.02) * 0.6 + note(520, 0.05, 0.002, 0.02), 0.09)

# ------------------------- music -------------------------
BPM = 96
BEAT = 60 / BPM
BAR = 4 * BEAT


def groove(chords, bars, melody=None, lead=None):
    """Lazy bossa/lounge loop: Rhodes comping, walking bass, brush shuffle, optional melody."""
    total = bars * BAR
    out = np.zeros(int(SR * total) + SR)
    for b in range(bars):
        root, quality = chords[b % len(chords)]
        ivs = {"maj7": (0, 4, 7, 11), "m7": (0, 3, 7, 10), "7": (0, 4, 7, 10), "m7b5": (0, 3, 6, 10)}[quality]
        bar0 = b * BAR
        # bossa comp rhythm (in beats)
        for pos, ln in ((0, 1.0), (1.5, 0.5), (2.5, 1.0), (3.5, 0.5)):
            v = np.zeros(int(SR * ln * BEAT * 1.6))
            for iv in ivs:
                tone = rhodes(mtof(root + 12 + iv), ln * BEAT * 1.6)
                v[: len(tone)] += tone
            s = int(SR * (bar0 + pos * BEAT))
            out[s: s + len(v)] += 0.11 * v[: len(out) - s]
        # bass: root, fifth (bossa feel)
        for pos, iv in ((0, 0), (1.5, 7), (2, 7), (3.5, 0)):
            ln = 0.5 * BEAT if pos % 1 else BEAT
            f = mtof(root - 12 + iv)
            x = t(ln)
            bs = (np.sin(2 * np.pi * f * x) + 0.3 * np.sin(4 * np.pi * f * x)) * np.minimum(1, x / 0.01) * np.exp(-x / 0.35)
            s = int(SR * (bar0 + pos * BEAT))
            out[s: s + len(bs)] += 0.32 * bs
        # brushes: swishy noise on 8ths, rim click on the bossa clave
        for k in range(8):
            br = lowpass(highpass(noise(0.12), 2500), 7000) * env(int(SR * 0.12), 0.02, 0.05)
            s = int(SR * (bar0 + k * BEAT / 2))
            out[s: s + len(br)] += (0.05 if k % 2 else 0.035) * br
        for pos in (0, 1.5, 3) if b % 2 == 0 else (1, 2.5):
            rim = highpass(noise(0.03), 1500) * env(int(SR * 0.03), 0.001, 0.008) + 0.5 * note(1700, 0.03, 0.001, 0.01)
            s = int(SR * (bar0 + pos * BEAT))
            out[s: s + len(rim)] += 0.07 * rim
    if melody:
        pos = 0.0
        for m, ln in melody:
            if m is not None:
                f = mtof(m)
                x = t(ln * BEAT * 1.1)
                if lead == "steel":  # steel-drum-ish
                    tone = (np.sin(2 * np.pi * f * x) + 0.5 * np.sin(2 * np.pi * f * 2.0 * x) + 0.3 * np.sin(2 * np.pi * f * 3.01 * x)) * np.exp(-x / 0.45)
                else:  # vibraphone-ish
                    tone = (np.sin(2 * np.pi * f * x) + 0.25 * np.sin(2 * np.pi * f * 4 * x) * np.exp(-x / 0.1)) * np.exp(-x / 0.9) * (1 + 0.15 * np.sin(2 * np.pi * 5.5 * x))
                tone *= np.minimum(1, x / 0.004)
                s = int(SR * pos * BEAT)
                out[s: s + len(tone)] += 0.16 * tone[: len(out) - s]
            pos += ln
    out = out[: int(SR * total)]
    # wrap the tail into the start so the loop is seamless
    return out


menu_chords = [(62, "m7"), (67, "7"), (60, "maj7"), (57, "7"), (62, "m7"), (67, "7"), (64, "m7b5"), (57, "7")]
menu_melody = [(None, 1), (74, 1), (76, 0.5), (77, 1.5), (None, 1), (79, 1), (77, 0.5), (76, 0.5), (74, 2),
               (None, 1), (72, 1), (71, 0.5), (72, 1.5), (None, 2), (69, 2),
               (None, 1), (74, 1), (76, 0.5), (77, 1.5), (None, 1), (81, 1), (79, 0.5), (77, 0.5), (76, 2),
               (None, 1), (74, 1), (73, 0.5), (74, 1.5), (None, 4)]
save("music", "menu", groove(menu_chords, 8, menu_melody, "vibe"), 0.5)

game_chords = [(60, "maj7"), (57, "m7"), (62, "m7"), (67, "7")] * 2
game_melody = [(72, 0.5), (74, 0.5), (76, 1), (79, 1), (76, 1), (74, 1.5), (72, 0.5), (69, 2),
               (None, 1), (74, 0.5), (76, 0.5), (77, 1), (76, 0.5), (74, 0.5), (72, 1), (71, 2), (None, 2),
               (72, 0.5), (74, 0.5), (76, 1), (79, 1), (81, 1), (79, 1.5), (76, 0.5), (74, 2),
               (None, 1), (72, 0.5), (71, 0.5), (69, 1), (67, 1), (72, 3), (None, 1)]
save("music", "game", groove(game_chords, 8, game_melody, "steel"), 0.45)
print("wrote", sorted(os.listdir(os.path.join(ROOT, "sfx"))), sorted(os.listdir(os.path.join(ROOT, "music"))))
