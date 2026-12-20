"""Sunshine host controller and apps.json manager for PadBridge Linux Host."""

from __future__ import annotations

import json
import os
import shutil
import socket
import subprocess
import webbrowser
from dataclasses import dataclass
from pathlib import Path
from typing import List, Optional

SUNSHINE_WEB_UI = "https://localhost:47990"
SUNSHINE_FLATPAK_ID = "dev.lizardbyte.app.Sunshine"


@dataclass
class SunshineStatus:
    installed: bool
    install_mode: str  # "native", "flatpak", or "missing"
    running: bool
    pid: Optional[int]
    lan_ip: str
    config_path: Path


def get_lan_ip() -> str:
    """Return the primary local LAN IPv4 address without sending external traffic."""
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        sock.connect(("10.255.255.255", 1))
        ip = sock.getsockname()[0]
        if ip and not ip.startswith("127."):
            return ip
    except OSError:
        pass
    finally:
        sock.close()

    try:
        hostname = socket.gethostname()
        ip = socket.gethostbyname(hostname)
        if ip and not ip.startswith("127."):
            return ip
    except OSError:
        pass
    return "127.0.0.1"


def detect_sunshine_install() -> str:
    if shutil.which("sunshine"):
        return "native"
    if shutil.which("flatpak"):
        try:
            proc = subprocess.run(
                ["flatpak", "info", SUNSHINE_FLATPAK_ID],
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
                check=False,
                timeout=3,
            )
            if proc.returncode == 0:
                return "flatpak"
        except (OSError, subprocess.SubprocessError):
            pass
    return "missing"


def get_sunshine_config_dir(install_mode: str) -> Path:
    if install_mode == "flatpak":
        return Path.home() / ".var" / "app" / SUNSHINE_FLATPAK_ID / "config" / "sunshine"
    return Path.home() / ".config" / "sunshine"


def get_sunshine_pid() -> Optional[int]:
    if not shutil.which("pgrep"):
        return None
    try:
        proc = subprocess.run(
            ["pgrep", "-x", "sunshine"],
            capture_output=True,
            text=True,
            check=False,
            timeout=2,
        )
        if proc.returncode == 0 and proc.stdout.strip():
            first = proc.stdout.strip().splitlines()[0]
            return int(first)
    except (OSError, ValueError, subprocess.SubprocessError):
        return None
    return None


def get_status() -> SunshineStatus:
    mode = detect_sunshine_install()
    pid = get_sunshine_pid()
    cfg_dir = get_sunshine_config_dir(mode)
    return SunshineStatus(
        installed=(mode != "missing"),
        install_mode=mode,
        running=(pid is not None),
        pid=pid,
        lan_ip=get_lan_ip(),
        config_path=cfg_dir / "apps.json",
    )


def start_sunshine() -> tuple[bool, str]:
    status = get_status()
    if not status.installed:
        return False, "Sunshine is not installed. Install native .deb or Flatpak Sunshine first."
    if status.running:
        return True, f"Sunshine is already running (PID {status.pid})."

    cmd = ["sunshine"] if status.install_mode == "native" else ["flatpak", "run", SUNSHINE_FLATPAK_ID]
    try:
        subprocess.Popen(
            cmd,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
            start_new_session=True,
        )
        return True, "Sunshine started. Wait 2 seconds, then refresh status."
    except OSError as exc:
        return False, f"Failed to launch Sunshine: {exc}"


def stop_sunshine() -> tuple[bool, str]:
    if not shutil.which("pkill"):
        return False, "pkill utility not found on system."
    try:
        proc = subprocess.run(
            ["pkill", "-x", "sunshine"],
            capture_output=True,
            text=True,
            check=False,
            timeout=5,
        )
        if proc.returncode in (0, 1):
            return True, "Sunshine stopped."
        return False, proc.stderr.strip() or "Unable to stop Sunshine."
    except (OSError, subprocess.SubprocessError) as exc:
        return False, f"Failed to stop Sunshine: {exc}"


def open_pairing_ui() -> None:
    webbrowser.open(SUNSHINE_WEB_UI)


def load_apps(config_path: Path) -> List[dict]:
    if not config_path.exists():
        return []
    try:
        data = json.loads(config_path.read_text(encoding="utf-8"))
        apps = data.get("apps", [])
        return apps if isinstance(apps, list) else []
    except (OSError, json.JSONDecodeError):
        return []


def save_apps(config_path: Path, apps: List[dict]) -> tuple[bool, str]:
    try:
        config_path.parent.mkdir(parents=True, exist_ok=True)
        existing_env = {"PATH": "$(PATH):$(HOME)/.local/bin"}
        if config_path.exists():
            try:
                old_data = json.loads(config_path.read_text(encoding="utf-8"))
                if isinstance(old_data.get("env"), dict):
                    existing_env = old_data["env"]
            except (OSError, json.JSONDecodeError):
                pass
            backup = config_path.with_suffix(".json.bak")
            shutil.copy2(config_path, backup)

        payload = {"env": existing_env, "apps": apps}
        config_path.write_text(json.dumps(payload, indent=2), encoding="utf-8")
        return True, f"Saved {len(apps)} app entries to {config_path}"
    except OSError as exc:
        return False, f"Failed to save apps.json: {exc}"


def build_app_entry(name: str, command: str, working_dir: str = "") -> dict:
    entry = {
        "name": name.strip(),
        "output": "",
        "cmd": command.strip(),
        "exclude-global-prep-cmd": "false",
        "elevated": "false",
    }
    if working_dir.strip():
        entry["working-dir"] = working_dir.strip()
    return entry


def tv_low_latency_preset(lan_ip: str) -> str:
    return (
        "# PadBridge 1 GB RAM Android 14 TV Preset\n"
        f"host_ip={lan_ip}\n"
        f"sunshine_webui=https://{lan_ip}:47990\n"
        "resolution=1280x720\n"
        "fps=60\n"
        "bitrate_kbps=12000\n"
        "codec=h264\n"
        "frame_pacing=lowest_latency\n"
        "audio=stereo\n"
    )


def preset_emulators() -> List[dict]:
    """Return common Linux emulator entries if installed on PATH."""
    found = []
    candidates = [
        ("RetroArch", "retroarch"),
        ("Dolphin Emulator", "dolphin-emu"),
        ("PPSSPP", "PPSSPPQt"),
        ("PCSX2", "pcsx2-qt"),
        ("Steam Big Picture", "steam -bigpicture"),
    ]
    for label, cmd in candidates:
        exe = cmd.split()[0]
        if shutil.which(exe) or os.path.exists(f"/usr/games/{exe}"):
            found.append(build_app_entry(label, cmd))
    return found
