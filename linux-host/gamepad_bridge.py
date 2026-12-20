"""USB Gamepad detection, live /dev/input/js* reader, and xboxdrv bridge helper."""

from __future__ import annotations

import glob
import os
import select
import shutil
import struct
import subprocess
import threading
from dataclasses import dataclass
from pathlib import Path
from typing import Callable, Dict, List, Optional

JS_EVENT_FORMAT = "IhBB"  # time (uint32), value (int16), type (uint8), number (uint8)
JS_EVENT_SIZE = struct.calcsize(JS_EVENT_FORMAT)
JS_EVENT_BUTTON = 0x01
JS_EVENT_AXIS = 0x02
JS_EVENT_INIT = 0x80

# Standard SDL2 GameController mappings for common generic DInput / UCOM / Logitech F310 pads
SDL_MAPPING_PRESETS: Dict[str, str] = {
    "UCOM / Generic Twin USB (0079:0006)": (
        "03000000790000000600000010010000,Generic USB Joystick,"
        "a:b2,b:b1,x:b3,y:b0,back:b8,start:b9,leftshoulder:b4,rightshoulder:b5,"
        "lefttrigger:b6,righttrigger:b7,leftstick:b10,rightstick:b11,"
        "dpup:h0.1,dpdown:h0.4,dpleft:h0.8,dpright:h0.2,"
        "leftx:a0,lefty:a1,rightx:a2,righty:a3,platform:Linux,"
    ),
    "Logitech F310 (D-Input Mode 046d:c216)": (
        "030000006d04000016c2000010010000,Logitech Dual Action,"
        "a:b1,b:b2,x:b0,y:b3,back:b8,start:b9,leftshoulder:b4,rightshoulder:b5,"
        "lefttrigger:b6,righttrigger:b7,leftstick:b10,rightstick:b11,"
        "dpup:h0.1,dpdown:h0.4,dpleft:h0.8,dpright:h0.2,"
        "leftx:a0,lefty:a1,rightx:a2,righty:a3,platform:Linux,"
    ),
}


@dataclass
class GamepadDevice:
    path: str
    name: str
    source: str  # "js" or "evdev"


def list_gamepads() -> List[GamepadDevice]:
    devices: List[GamepadDevice] = []

    for js_path in sorted(glob.glob("/dev/input/js*")):
        name = _read_js_sysfs_name(js_path) or Path(js_path).name
        devices.append(GamepadDevice(path=js_path, name=name, source="js"))

    # Also detect evdev devices if evdev package is available and no js node matched
    try:
        import evdev  # type: ignore

        for ev_path in evdev.list_devices():
            try:
                dev = evdev.InputDevice(ev_path)
                caps = dev.capabilities()
                if evdev.ecodes.EV_KEY in caps and evdev.ecodes.BTN_GAMEPAD in caps[evdev.ecodes.EV_KEY]:
                    if not any(d.name == dev.name for d in devices):
                        devices.append(GamepadDevice(path=ev_path, name=dev.name, source="evdev"))
            except OSError:
                continue
    except ImportError:
        pass

    return devices


def _read_js_sysfs_name(js_path: str) -> Optional[str]:
    dev_name = Path(js_path).name
    sys_file = Path(f"/sys/class/input/{dev_name}/device/name")
    try:
        if sys_file.exists():
            return sys_file.read_text(encoding="utf-8").strip()
    except OSError:
        return None
    return None


class JoystickMonitor:
    """Lightweight non-blocking /dev/input/js* reader thread."""

    def __init__(self, on_event: Callable[[str, int, float], None], on_error: Callable[[str], None]):
        self._on_event = on_event
        self._on_error = on_error
        self._stop_event = threading.Event()
        self._thread: Optional[threading.Thread] = None

    def start(self, device_path: str) -> None:
        self.stop()
        if not device_path.startswith("/dev/input/js"):
            self._on_error("Live raw preview supports /dev/input/js* devices.")
            return
        self._stop_event.clear()
        self._thread = threading.Thread(target=self._run, args=(device_path,), daemon=True)
        self._thread.start()

    def stop(self) -> None:
        self._stop_event.set()
        if self._thread and self._thread.is_alive():
            self._thread.join(timeout=0.5)
        self._thread = None

    def _run(self, device_path: str) -> None:
        fd: Optional[int] = None
        try:
            fd = os.open(device_path, os.O_RDONLY | os.O_NONBLOCK)
            while not self._stop_event.is_set():
                ready, _, _ = select.select([fd], [], [], 0.15)
                if not ready:
                    continue
                data = os.read(fd, JS_EVENT_SIZE)
                if len(data) != JS_EVENT_SIZE:
                    continue
                _, value, ev_type, number = struct.unpack(JS_EVENT_FORMAT, data)
                base_type = ev_type & ~JS_EVENT_INIT
                if base_type == JS_EVENT_BUTTON:
                    self._on_event("button", int(number), 1.0 if value else 0.0)
                elif base_type == JS_EVENT_AXIS:
                    norm = max(-1.0, min(1.0, value / 32767.0))
                    self._on_event("axis", int(number), norm)
        except PermissionError:
            self._on_error(
                f"Permission denied reading {device_path}. Run: sudo usermod -aG input $USER"
            )
        except OSError as exc:
            self._on_error(f"Device disconnected or unreadable: {exc}")
        finally:
            if fd is not None:
                try:
                    os.close(fd)
                except OSError:
                    pass


class XboxDrvBridge:
    """Manages an optional xboxdrv process to expose generic DInput pads as Xbox 360 XInput."""

    def __init__(self) -> None:
        self._proc: Optional[subprocess.Popen] = None

    @staticmethod
    def is_installed() -> bool:
        return shutil.which("xboxdrv") is not None

    @property
    def running(self) -> bool:
        return self._proc is not None and self._proc.poll() is None

    def start(self, event_or_js_path: str) -> tuple[bool, str]:
        if not self.is_installed():
            return False, "xboxdrv is not installed. Install with: sudo apt install xboxdrv"
        if self.running:
            return True, "xboxdrv bridge is already running."

        cmd = ["xboxdrv", "--silent", "--mimic-xpad", "--detach-kernel-driver"]
        if event_or_js_path.startswith("/dev/input/event"):
            cmd.extend(["--evdev", event_or_js_path])
        try:
            self._proc = subprocess.Popen(
                cmd,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.PIPE,
                text=True,
                start_new_session=True,
            )
            return True, "Started xboxdrv XInput bridge."
        except OSError as exc:
            return False, f"Failed to start xboxdrv: {exc}"

    def stop(self) -> tuple[bool, str]:
        if self._proc is None:
            return True, "xboxdrv bridge is not running."
        try:
            self._proc.terminate()
            self._proc.wait(timeout=2)
        except (OSError, subprocess.TimeoutExpired):
            try:
                self._proc.kill()
            except OSError:
                pass
        finally:
            self._proc = None
        return True, "Stopped xboxdrv bridge."
