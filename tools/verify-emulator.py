"""Play the Android app through the PICO Emulator's keyboard and record its display."""
from pathlib import Path
import json
import os
import queue
import re
import shlex
import subprocess
import sys
import threading
import time

ROOT = Path(__file__).resolve().parents[1]
EMULATOR = Path(os.environ.get('PICO_EMULATOR_DIR',
    ROOT.parent / 'pico-water-clock/tooling/pico-home/6.3/emulator'))
ADB = [str(EMULATOR / 'system-images/platform-tools/adb'), '-s',
       os.environ.get('PICO_VERIFY_SERIAL', 'emulator-5572')]
CLIENT = EMULATOR / 'skills/emulator-test-server-client/client.py'
PACKAGE = 'com.xiangnuan.shadowtheatre'
EVIDENCE = Path(os.environ.get('PICO_VERIFY_EVIDENCE', ROOT / 'evidence/opening-review'))
CAPTURE = '/sdcard/Download/shadow-theatre-opening-test.mp4'
SPATIAL = '--spatial' in sys.argv
HAND_OPENING = '--hand-opening' in sys.argv
VIDEO_ONLY = '--video-only' in sys.argv
RECORD_LIMIT = 96 if SPATIAL else 85


def adb(*args):
    return subprocess.run([*ADB, *args], check=True, capture_output=True, timeout=50)


def keys(*codes):
    adb('shell', 'cmd', 'input', 'keyevent', *map(str, codes))


def screenshot(name):
    if not VIDEO_ONLY:
        (EVIDENCE / f'{name}.png').write_bytes(adb('exec-out', 'screencap', '-p').stdout)


def audio_probe(action, *args):
    for port in (20179, 20178):
        call = subprocess.run(
            ['python3', str(CLIENT), '--port', str(port), '--timeout', '2',
             'probe', 'audio_output_metrics_v1', action, *args],
            capture_output=True, text=True, timeout=4,
        )
        if call.returncode == 0 and call.stdout:
            payload = json.loads(call.stdout)
            if payload.get('ok'):
                (EVIDENCE / f'audio-{action}.json').write_text(call.stdout)
                return payload.get('data', {})
    (EVIDENCE / f'audio-{action}.json').write_text('{}\n')
    return {}


def pull_grip_with_hand():
    port = os.environ.get('PICO_VERIFY_TEST_PORT', '20178')
    x = float(os.environ.get('PICO_VERIFY_GRIP_X', '0.38'))
    y = float(os.environ.get('PICO_VERIFY_GRIP_Y', '0.378'))
    client = ['python3', str(CLIENT), '--port', port, '--timeout', '5']

    def call(*args):
        return subprocess.run([*client, *args], check=True, capture_output=True, text=True, timeout=10).stdout

    state = json.loads(call('state'))['data']
    assert state.get('uiControlEnabled')
    for capability in ('spatial_hand_input_v1', 'gaze_input_v1'):
        assert state['capabilities'][capability]['supported']
    call('mode', 'eye_hand')
    gaze = {'keyframes': [{'atMs': 0, 'x': x, 'y': y, 'depthMeters': 0.91}]}
    tracks = [{'hand': 'right', 'keyframes': [
        {'atMs': 0, 'x': x, 'y': y, 'depthMeters': 0.89, 'gesture': 'open'},
        {'atMs': 450, 'x': x, 'y': y, 'depthMeters': 0.89, 'gesture': 'pinch'},
        {'atMs': 710, 'x': x, 'y': y, 'depthMeters': 0.88},
        {'atMs': 1200, 'x': x + 0.05, 'y': y - 0.138, 'depthMeters': 0.55},
        {'atMs': 1550, 'x': x + 0.05, 'y': y - 0.138, 'depthMeters': 0.55, 'gesture': 'release'},
    ]}]
    result = call('hand-sequence', '--gaze', json.dumps(gaze), '--tracks', json.dumps(tracks), '--wait')
    (EVIDENCE / 'opening-hand.json').write_text(result)


def main():
    EVIDENCE.mkdir(parents=True, exist_ok=True)
    adb('wait-for-device')
    adb('install', '-r', str(ROOT / 'app/build/outputs/apk/debug/app-debug.apk'))
    adb('shell', 'am', 'force-stop', PACKAGE)
    reader = subprocess.Popen(
        [*ADB, 'logcat', '-T', '1', '-v', 'epoch', '-s', 'ShadowTheatre:I', 'AndroidRuntime:E'],
        stdout=subprocess.PIPE, text=True, encoding='utf-8',
    )
    rows = queue.Queue()
    events = []
    record = None

    def receive():
        with (EVIDENCE / 'playthrough.log').open('w') as log:
            for line in reader.stdout:
                log.write(line)
                log.flush()
                rows.put(line)

    def seen(token, seconds=23):
        stop = time.monotonic() + seconds
        while time.monotonic() < stop:
            try:
                row = rows.get(timeout=max(0.001, stop - time.monotonic()))
            except queue.Empty:
                break
            if token in row:
                print(row.strip(), flush=True)
                if 'cue=' in token:
                    assert 'stream=0' not in row, row
                events.append(row.strip())
                return
        raise RuntimeError(f'Missing {token}. Check playthrough.log.')

    worker = threading.Thread(target=receive, daemon=True)
    worker.start()
    try:
        adb('shell', 'am', 'start', '-n', f'{PACKAGE}/.LaunchActivity')
        seen('Theatre stage attached', 65)
        time.sleep(4)
        screenshot('preview')
        adb('shell', 'rm', '-f', CAPTURE)
        audio_probe('start', '--max-duration-ms', '30000')
        with (EVIDENCE / 'screenrecord.log').open('w') as screen_log:
            record = subprocess.Popen(
                [*ADB, 'shell', 'log -t ShadowTheatre CAPTURE_START; exec screenrecord '
                 f'--verbose --size 960x960 --bit-rate 5M --time-limit {RECORD_LIMIT} {shlex.quote(CAPTURE)}'],
                stdout=screen_log, stderr=subprocess.STDOUT,
            )
            seen('CAPTURE_START')
            time.sleep(1.3)

            if HAND_OPENING:
                pull_grip_with_hand()
                seen('grip=Start kind=')
                seen('grip=Release target=1.0')
            else:
                keys(62)
            seen('cue=Borrow ')
            time.sleep(1.40)
            screenshot('opening')
            keys(22,22,22,22,19,19,19)
            seen('cue=Bite ')
            time.sleep(1)
            keys(21,21,20,51,51)
            time.sleep(1.1)
            screenshot('loom')
            keys(51,51)
            seen('cue=Sneeze ')
            time.sleep(3.0)
            keys(62)
            seen('cue=Saved ')
            time.sleep(1.4)
            screenshot('ambush')
            keys(62)
            seen('cue=Replay ')
            time.sleep(.65)
            keys(*([21]*5),*([19]*4),51,51,51)
            seen('cue=Lock ')
            seen('cue=Lantern ')
            time.sleep(.5)
            screenshot('turn')
            # Hold the first hiding spot to prove the second seal cannot be skipped.
            seen('cue=Drop ')
            time.sleep(1.2)
            keys(62)
            seen('cue=Retry ')
            time.sleep(.7)
            keys(*([21]*9),*([20]*9),47,47,47)
            seen('cue=Lock ')
            seen('cue=Catch ')
            time.sleep(1.75)
            screenshot('river')
            keys(*([22]*8))
            seen('cue=Follow ')
            seen('cue=Lantern ')
            time.sleep(1)
            keys(*([21]*16))
            seen('cue=Lantern ')
            time.sleep(1)
            keys(*([22]*8))
            time.sleep(1)
            screenshot('baby')
            keys(19,19,19,19)
            time.sleep(1)
            keys(51,51,51,51)
            time.sleep(1)
            screenshot('bridge')
            seen('cue=Harbour ')
            time.sleep(4.2)
            screenshot('home')
            if SPATIAL:
                keys(61)
                seen('view=RearSettled')
                screenshot('rear')
                keys(61)
                seen('view=FrontSettled')
            keys(62)
            time.sleep(1)
            screenshot('reset')
            audio_probe('stop')
            assert record.wait(timeout=115) == 0, 'Android screenrecord failed'
        adb('pull', CAPTURE, str(EVIDENCE / 'pico-screen.mp4'))
        log = (EVIDENCE / 'playthrough.log').read_text()
        start = re.search(r'^\s*(\d+\.\d+).*ShadowTheatre\s*:\s*CAPTURE_START', log, re.M)
        assert start
        cues = re.findall(r'^\s*(\d+\.\d+).*ShadowTheatre\s*:\s*cue=(\w+) stream=([1-9]\d*)', log[start.end():], re.M)
        expected = ['Borrow','Bite','Sneeze','Saved','Replay','Lock','Lantern','Drop','Retry',
                    'Lock','Catch','Follow','Lantern','Lantern','Harbour']
        assert [name for _,name,_ in cues if name not in ('Guard','Bank','Near')] == expected,cues
        timed_events = [(round(float(epoch) - float(start[1]), 3), name) for epoch, name, _ in cues]
        assert timed_events[-1][0] < RECORD_LIMIT - 0.6, timed_events
        (EVIDENCE / 'events.json').write_text(json.dumps(timed_events, indent=2) + '\n')
        print(timed_events)
    finally:
        reader.terminate()
        reader.wait(timeout=6)
        worker.join(timeout=4)
        if record and record.poll() is None:
            record.terminate()
            record.wait(timeout=8)


if __name__ == '__main__':
    main()
