"""H7-1 sound: the planar rift hum, three seconds, every component an exact number of cycles so it loops without a click.
Needs numpy and soundfile, so run it with plain python (not -I) from the module root; the ogg is committed and gen_all.py does not run this.
    python tools/gen_h7_sound.py"""
import os
import numpy as np
import soundfile as sf

SR = 44100
SECONDS = 3.0
N = int(SR * SECONDS)
t = np.arange(N) / SR
rng = np.random.default_rng(7)

# a low drone: frequencies are multiples of 1/3 Hz, so each has a whole number of cycles in the loop
sig = 0.0
for hz, amp in ((54.0, 0.50), (81.0, 0.30), (108.0, 0.18), (162.33333333333334, 0.08)):
    hz = round(hz * SECONDS) / SECONDS
    sig = sig + amp * np.sin(2 * np.pi * hz * t + rng.uniform(0, 6.28))

# a slow beat (whole cycles again) and a swirl of band-limited noise built in the frequency domain (periodic by construction)
sig = sig * (0.75 + 0.25 * np.sin(2 * np.pi * (2.0 / SECONDS) * t))
spec = np.zeros(N // 2 + 1, dtype=complex)
lo, hi = int(120 * SECONDS), int(900 * SECONDS)
k = np.arange(lo, hi)
spec[lo:hi] = (rng.normal(size=hi - lo) + 1j * rng.normal(size=hi - lo)) / np.sqrt(k / lo)
noise = np.fft.irfft(spec, N)
noise = noise / np.max(np.abs(noise))
sig = sig + 0.22 * noise * (0.6 + 0.4 * np.sin(2 * np.pi * (1.0 / SECONDS) * t + 1.0))

sig = 0.8 * sig / np.max(np.abs(sig))
out = os.path.join('src', 'main', 'resources', 'assets', 'thaumichorizons', 'sounds', 'planar_vortex_hum.ogg')
os.makedirs(os.path.dirname(out), exist_ok=True)
sf.write(out, sig.astype('float32'), SR, format='OGG', subtype='VORBIS')
print('wrote', out)
