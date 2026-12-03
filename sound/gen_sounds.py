"""Movement Gear: original, fully synthesized sounds (no recordings, no samples, no game sounds).
  grapple-fire     compressed-gas launch: short pneumatic burst plus a rising cable whizz
  grapple-attach   hook bites: metallic clank with a short ring
  grapple-release  latch click and a slack cable flutter
  grapple-reel     winch motor loop (seamless, 1 s): geared hum with a soft ratchet
  glide-wind       wind loop (seamless, 2 s): filtered noise with slow gusts
  jump-pad         launch: low pneumatic thump with an air burst
  pad-click        power selector click
  range-ping       rangefinder on/off: short two-tone electronic chirp
Usage: python3 sound/gen_sounds.py <output folder>   (Python 3 + numpy)
"""
import numpy as np, wave, sys, os
SR = 44100
OUT = sys.argv[1] if len(sys.argv) > 1 else '.'
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(20261202)

def save(name, sig, peak=0.8):
    sig = sig / np.max(np.abs(sig)) * peak
    pcm = (sig * 32767).astype('<i2')
    w = wave.open(os.path.join(OUT, name + '.wav'), 'wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes(pcm.tobytes()); w.close()
    print(name, f'{len(pcm) / SR:.2f} s')

def bandnoise(n, lo, hi):
    x = rng.standard_normal(n)
    f = np.fft.rfft(x); fr = np.fft.rfftfreq(n, 1 / SR)
    f[(fr < lo) | (fr > hi)] = 0
    return np.fft.irfft(f, n)

def T(d): return np.arange(int(SR * d)) / SR
def env_ad(t, a, d): return np.minimum(1, t / a) * np.exp(-t * d)

def ring(t, freqs, decay):
    return sum(np.sin(2 * np.pi * f * t + i) * np.exp(-t * decay * (1 + 0.3 * i)) / (1 + i) for i, f in enumerate(freqs))

# grapple-fire
t = T(0.55)
burst = bandnoise(len(t), 400, 7000) * env_ad(t, 0.002, 18)
whizz_f = 900 + 2600 * t / t[-1]
whizz = np.sin(2 * np.pi * np.cumsum(whizz_f) / SR) * 0.25 * np.minimum(1, t / 0.05) * np.exp(-t * 4) * (1 + 0.5 * np.sin(2 * np.pi * 37 * t))
thunk = np.sin(2 * np.pi * 95 * t) * env_ad(t, 0.001, 30) * 0.8
save('grapple-fire', burst + whizz + thunk)

# grapple-attach
t = T(0.6)
hit = bandnoise(len(t), 800, 9000) * env_ad(t, 0.0005, 60)
save('grapple-attach', hit * 0.9 + 0.55 * ring(t, [1180, 1630, 2470, 3320], 9) + 0.5 * np.sin(2 * np.pi * 140 * t) * env_ad(t, 0.001, 25))

# grapple-release
t = T(0.4)
latch = bandnoise(len(t), 1500, 8000) * env_ad(t, 0.0005, 120)
flutter = bandnoise(len(t), 150, 1200) * np.exp(-t * 7) * 0.35 * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 28 * t)))
save('grapple-release', latch + 0.3 * ring(t, [2100, 3150], 25) + flutter)

# grapple-reel (1 s seamless: all components have whole-number cycles per second)
t = T(1.0)
hum = 0.5 * np.sin(2 * np.pi * 110 * t) + 0.3 * np.sin(2 * np.pi * 220 * t + 0.4) + 0.15 * np.sin(2 * np.pi * 330 * t)
gear = 0.25 * np.sign(np.sin(2 * np.pi * 440 * t)) * (0.6 + 0.4 * np.sin(2 * np.pi * 6 * t))
ticks = np.zeros_like(t)
for k in range(24):
    i0 = int(k * SR / 24); n = int(0.006 * SR)
    ticks[i0:i0 + n] += bandnoise(n, 2000, 9000) * np.exp(-np.arange(n) / SR * 600)
save('grapple-reel', hum + gear * 0.5 + ticks * 0.5, 0.6)

# glide-wind (2 s seamless: circular noise via FFT, gusts with whole cycles)
n = 2 * SR; t = np.arange(n) / SR
x = rng.standard_normal(n); f = np.fft.rfft(x); fr = np.fft.rfftfreq(n, 1 / SR)
shape = np.exp(-((np.log(np.maximum(fr, 1)) - np.log(500)) ** 2) / 1.2)
w = np.fft.irfft(f * shape, n)
x2 = rng.standard_normal(n); f2 = np.fft.rfft(x2)
hiss = np.fft.irfft(f2 * np.exp(-((np.log(np.maximum(fr, 1)) - np.log(2500)) ** 2) / 0.5), n)
gust = 0.75 + 0.25 * np.sin(2 * np.pi * 0.5 * t) + 0.1 * np.sin(2 * np.pi * 1.5 * t + 1)
save('glide-wind', (w / np.std(w) + 0.35 * hiss / np.std(hiss)) * gust, 0.6)

# jump-pad
t = T(0.7)
f_sweep = 160 * np.exp(-t * 5) + 45
thump = np.sin(2 * np.pi * np.cumsum(f_sweep) / SR) * env_ad(t, 0.002, 7)
air = bandnoise(len(t), 300, 6000) * env_ad(t, 0.004, 11) * 0.45
save('jump-pad', thump + air + 0.12 * ring(t, [620, 930], 14))

# pad-click
t = T(0.15)
save('pad-click', bandnoise(len(t), 1200, 9000) * env_ad(t, 0.0003, 180) + 0.4 * ring(t, [2600, 3900], 60))

# range-ping
t = T(0.22)
tone = np.where(t < 0.08, np.sin(2 * np.pi * 1320 * t), np.sin(2 * np.pi * 1980 * t))
save('range-ping', tone * np.minimum(1, t / 0.004) * np.where(t < 0.08, 1, np.exp(-(t - 0.08) * 22)) * 0.8)
