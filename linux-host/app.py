#!/usr/bin/env python3
"""PadBridge Linux Host — Sunshine control panel, HID->XInput bridge, and apps.json launcher."""

from __future__ import annotations

import tkinter as tk
from tkinter import filedialog, messagebox
from typing import List

import customtkinter as ctk

import gamepad_bridge as gb
import sunshine_manager as sm

BG_OBSIDIAN = "#0A0E14"
SURFACE_SLATE = "#121822"
SURFACE_ALT = "#1A2230"
ACCENT_CYAN = "#00E5FF"
ACCENT_GREEN = "#2EE6A6"
ACCENT_AMBER = "#FFB020"
ACCENT_CORAL = "#FF5C6C"
TEXT_PRIMARY = "#F2F6FA"
TEXT_MUTED = "#8FA0B8"


class PadBridgeLinuxHost(ctk.CTk):
    def __init__(self) -> None:
        super().__init__()
        ctk.set_appearance_mode("dark")
        ctk.set_default_color_theme("dark-blue")

        self.title("PadBridge Linux Host")
        self.geometry("860x640")
        self.minsize(740, 540)
        self.configure(fg_color=BG_OBSIDIAN)

        self.status = sm.get_status()
        self.apps: List[dict] = sm.load_apps(self.status.config_path)
        self.devices: List[gb.GamepadDevice] = []
        self.xbox_bridge = gb.XboxDrvBridge()
        self.js_monitor = gb.JoystickMonitor(self._on_js_event_thread, self._on_js_error_thread)
        self.button_widgets: dict[int, ctk.CTkLabel] = {}
        self.axis_bars: dict[int, ctk.CTkProgressBar] = {}

        self._build_header()
        self._build_tabs()
        self._refresh_sunshine_status()
        self._refresh_devices()
        self._render_apps_list()

        self.protocol("WM_DELETE_WINDOW", self._on_close)

    def _build_header(self) -> None:
        header = ctk.CTkFrame(self, fg_color=SURFACE_SLATE, corner_radius=0, height=64)
        header.pack(fill="x")
        header.pack_propagate(False)

        title_lbl = ctk.CTkLabel(
            header,
            text="PadBridge Linux Host",
            font=ctk.CTkFont(size=20, weight="bold"),
            text_color=TEXT_PRIMARY,
        )
        title_lbl.pack(side="left", padx=20)

        self.header_ip_lbl = ctk.CTkLabel(
            header,
            text=f"LAN IP: {self.status.lan_ip}",
            font=ctk.CTkFont(family="monospace", size=13),
            text_color=ACCENT_CYAN,
        )
        self.header_ip_lbl.pack(side="right", padx=20)

        self.header_status_lbl = ctk.CTkLabel(
            header,
            text="Sunshine: Checking…",
            font=ctk.CTkFont(size=12, weight="bold"),
            text_color=ACCENT_AMBER,
        )
        self.header_status_lbl.pack(side="right", padx=12)

    def _build_tabs(self) -> None:
        self.tabview = ctk.CTkTabview(
            self,
            fg_color=BG_OBSIDIAN,
            segmented_button_fg_color=SURFACE_SLATE,
            segmented_button_selected_color="#00363F",
            segmented_button_selected_hover_color="#004C58",
        )
        self.tabview.pack(fill="both", expand=True, padx=16, pady=12)

        self.tab_sunshine = self.tabview.add("Sunshine Host")
        self.tab_gamepad = self.tabview.add("Gamepad Bridge")
        self.tab_launcher = self.tabview.add("Quick Game Launcher")

        self._build_sunshine_tab()
        self._build_gamepad_tab()
        self._build_launcher_tab()

    # region Sunshine Tab
    def _build_sunshine_tab(self) -> None:
        card = ctk.CTkFrame(self.tab_sunshine, fg_color=SURFACE_SLATE, corner_radius=14)
        card.pack(fill="x", padx=8, pady=8)

        self.sunshine_info_lbl = ctk.CTkLabel(
            card,
            text="Checking Sunshine installation…",
            font=ctk.CTkFont(size=15, weight="bold"),
            text_color=TEXT_PRIMARY,
            anchor="w",
        )
        self.sunshine_info_lbl.pack(fill="x", padx=18, pady=(16, 4))

        self.sunshine_detail_lbl = ctk.CTkLabel(
            card,
            text="",
            font=ctk.CTkFont(family="monospace", size=12),
            text_color=TEXT_MUTED,
            anchor="w",
            justify="left",
        )
        self.sunshine_detail_lbl.pack(fill="x", padx=18, pady=(0, 12))

        btn_row = ctk.CTkFrame(card, fg_color="transparent")
        btn_row.pack(fill="x", padx=18, pady=(0, 16))

        ctk.CTkButton(
            btn_row,
            text="Start Sunshine",
            fg_color=ACCENT_GREEN,
            text_color="#051318",
            hover_color="#25C990",
            command=self._start_sunshine,
        ).pack(side="left", padx=(0, 8))

        ctk.CTkButton(
            btn_row,
            text="Stop Sunshine",
            fg_color=ACCENT_CORAL,
            text_color="#051318",
            hover_color="#E14959",
            command=self._stop_sunshine,
        ).pack(side="left", padx=(0, 8))

        ctk.CTkButton(
            btn_row,
            text="Open Pairing UI (47990)",
            fg_color=ACCENT_CYAN,
            text_color="#051318",
            hover_color="#00C4DC",
            command=sm.open_pairing_ui,
        ).pack(side="left", padx=(0, 8))

        ctk.CTkButton(
            btn_row,
            text="Refresh",
            fg_color=SURFACE_ALT,
            command=self._refresh_sunshine_status,
        ).pack(side="right")

        self.sunshine_msg_lbl = ctk.CTkLabel(
            self.tab_sunshine, text="", text_color=ACCENT_CYAN, anchor="w"
        )
        self.sunshine_msg_lbl.pack(fill="x", padx=14, pady=2)

        preset_card = ctk.CTkFrame(self.tab_sunshine, fg_color=SURFACE_SLATE, corner_radius=14)
        preset_card.pack(fill="both", expand=True, padx=8, pady=8)

        ctk.CTkLabel(
            preset_card,
            text="1 GB RAM Android 14 TV Recommended Preset (Moonlight)",
            font=ctk.CTkFont(size=14, weight="bold"),
            text_color=TEXT_PRIMARY,
            anchor="w",
        ).pack(fill="x", padx=18, pady=(14, 6))

        self.preset_box = ctk.CTkTextbox(
            preset_card,
            fg_color=BG_OBSIDIAN,
            text_color=ACCENT_CYAN,
            font=ctk.CTkFont(family="monospace", size=12),
            height=150,
        )
        self.preset_box.pack(fill="x", padx=18, pady=(0, 10))
        self.preset_box.insert("1.0", sm.tv_low_latency_preset(self.status.lan_ip))
        self.preset_box.configure(state="disabled")

        ctk.CTkButton(
            preset_card,
            text="Copy TV Preset to Clipboard",
            fg_color=SURFACE_ALT,
            command=lambda: self._copy_text(
                sm.tv_low_latency_preset(self.status.lan_ip), "Copied TV streaming preset."
            ),
        ).pack(anchor="w", padx=18, pady=(0, 14))

    def _refresh_sunshine_status(self) -> None:
        self.status = sm.get_status()
        self.header_ip_lbl.configure(text=f"LAN IP: {self.status.lan_ip}")
        if not self.status.installed:
            self.header_status_lbl.configure(text="Sunshine: Missing", text_color=ACCENT_CORAL)
            self.sunshine_info_lbl.configure(text="Sunshine is NOT installed")
            self.sunshine_detail_lbl.configure(
                text=f"LAN IP: {self.status.lan_ip}\n"
                "Install Sunshine (.deb from github.com/LizardByte/Sunshine/releases or Flatpak)."
            )
        elif self.status.running:
            self.header_status_lbl.configure(
                text=f"Sunshine: Running (PID {self.status.pid})", text_color=ACCENT_GREEN
            )
            self.sunshine_info_lbl.configure(
                text=f"Sunshine Active ({self.status.install_mode}) — PID {self.status.pid}"
            )
            self.sunshine_detail_lbl.configure(
                text=f"LAN IP: {self.status.lan_ip}   |   Pairing UI: {sm.SUNSHINE_WEB_UI}\n"
                f"apps.json: {self.status.config_path}"
            )
        else:
            self.header_status_lbl.configure(text="Sunshine: Stopped", text_color=ACCENT_AMBER)
            self.sunshine_info_lbl.configure(text=f"Sunshine Installed ({self.status.install_mode}) — Stopped")
            self.sunshine_detail_lbl.configure(
                text=f"LAN IP: {self.status.lan_ip}   |   apps.json: {self.status.config_path}"
            )

    def _start_sunshine(self) -> None:
        _, msg = sm.start_sunshine()
        self.sunshine_msg_lbl.configure(text=msg)
        self.after(1500, self._refresh_sunshine_status)

    def _stop_sunshine(self) -> None:
        _, msg = sm.stop_sunshine()
        self.sunshine_msg_lbl.configure(text=msg)
        self.after(700, self._refresh_sunshine_status)
    # endregion

    # region Gamepad Bridge Tab
    def _build_gamepad_tab(self) -> None:
        top = ctk.CTkFrame(self.tab_gamepad, fg_color=SURFACE_SLATE, corner_radius=14)
        top.pack(fill="x", padx=8, pady=8)

        row = ctk.CTkFrame(top, fg_color="transparent")
        row.pack(fill="x", padx=16, pady=12)

        ctk.CTkLabel(row, text="USB Gamepad:", text_color=TEXT_PRIMARY).pack(side="left", padx=(0, 8))
        self.device_var = tk.StringVar(value="No gamepads found")
        self.device_menu = ctk.CTkOptionMenu(row, variable=self.device_var, values=["No gamepads found"], width=300)
        self.device_menu.pack(side="left", padx=(0, 8))

        ctk.CTkButton(row, text="Rescan", width=90, fg_color=SURFACE_ALT, command=self._refresh_devices).pack(
            side="left", padx=(0, 8)
        )
        ctk.CTkButton(row, text="Test Live", width=100, fg_color=ACCENT_CYAN, text_color="#051318", command=self._start_monitor).pack(
            side="left"
        )

        # xboxdrv bridge row
        xrow = ctk.CTkFrame(top, fg_color="transparent")
        xrow.pack(fill="x", padx=16, pady=(0, 12))

        xinstalled = "Installed" if gb.XboxDrvBridge.is_installed() else "Not installed (apt install xboxdrv)"
        ctk.CTkLabel(
            xrow,
            text=f"xboxdrv XInput Bridge: {xinstalled}",
            text_color=TEXT_MUTED,
        ).pack(side="left")

        ctk.CTkButton(xrow, text="Stop xboxdrv", width=110, fg_color=ACCENT_CORAL, text_color="#051318", command=self._stop_xboxdrv).pack(
            side="right", padx=(8, 0)
        )
        ctk.CTkButton(xrow, text="Start xboxdrv", width=110, fg_color=ACCENT_GREEN, text_color="#051318", command=self._start_xboxdrv).pack(
            side="right"
        )

        self.gamepad_msg_lbl = ctk.CTkLabel(self.tab_gamepad, text="", text_color=ACCENT_AMBER, anchor="w")
        self.gamepad_msg_lbl.pack(fill="x", padx=14)

        # Live Tester grid
        tester = ctk.CTkFrame(self.tab_gamepad, fg_color=SURFACE_SLATE, corner_radius=14)
        tester.pack(fill="x", padx=8, pady=6)

        ctk.CTkLabel(
            tester, text="Live Button & Axis Monitor", font=ctk.CTkFont(size=14, weight="bold"), anchor="w"
        ).pack(fill="x", padx=16, pady=(12, 6))

        btn_grid = ctk.CTkFrame(tester, fg_color="transparent")
        btn_grid.pack(fill="x", padx=16, pady=(0, 8))
        for idx in range(12):
            lbl = ctk.CTkLabel(
                btn_grid,
                text=f"B{idx}",
                width=52,
                height=34,
                corner_radius=8,
                fg_color=SURFACE_ALT,
                text_color=TEXT_MUTED,
            )
            lbl.grid(row=0 if idx < 6 else 1, column=idx % 6, padx=4, pady=4)
            self.button_widgets[idx] = lbl

        axes_frame = ctk.CTkFrame(tester, fg_color="transparent")
        axes_frame.pack(fill="x", padx=16, pady=(0, 12))
        for axis in range(4):
            arow = ctk.CTkFrame(axes_frame, fg_color="transparent")
            arow.pack(fill="x", pady=2)
            ctk.CTkLabel(arow, text=f"Axis {axis}", width=60, anchor="w", text_color=TEXT_MUTED).pack(side="left")
            bar = ctk.CTkProgressBar(arow, progress_color=ACCENT_CYAN)
            bar.set(0.5)
            bar.pack(side="left", fill="x", expand=True, padx=8)
            self.axis_bars[axis] = bar

        # SDL2 mapping preset copy card
        sdl_card = ctk.CTkFrame(self.tab_gamepad, fg_color=SURFACE_SLATE, corner_radius=14)
        sdl_card.pack(fill="x", padx=8, pady=6)

        srow = ctk.CTkFrame(sdl_card, fg_color="transparent")
        srow.pack(fill="x", padx=16, pady=12)
        self.sdl_var = tk.StringVar(value=next(iter(gb.SDL_MAPPING_PRESETS)))
        ctk.CTkOptionMenu(srow, variable=self.sdl_var, values=list(gb.SDL_MAPPING_PRESETS.keys()), width=320).pack(
            side="left", padx=(0, 10)
        )
        ctk.CTkButton(
            srow,
            text="Copy SDL_GAMECONTROLLERCONFIG",
            fg_color=SURFACE_ALT,
            command=lambda: self._copy_text(
                f'export SDL_GAMECONTROLLERCONFIG="{gb.SDL_MAPPING_PRESETS[self.sdl_var.get()]}"',
                "Copied SDL2 mapping export command (add to ~/.profile or Steam).",
            ),
        ).pack(side="left")

    def _refresh_devices(self) -> None:
        self.devices = gb.list_gamepads()
        if not self.devices:
            self.device_menu.configure(values=["No gamepads found"])
            self.device_var.set("No gamepads found")
        else:
            labels = [f"{d.name} ({d.path})" for d in self.devices]
            self.device_menu.configure(values=labels)
            self.device_var.set(labels[0])

    def _selected_device_path(self) -> str:
        sel = self.device_var.get()
        for d in self.devices:
            if d.path in sel:
                return d.path
        return ""

    def _start_monitor(self) -> None:
        path = self._selected_device_path()
        if not path:
            self.gamepad_msg_lbl.configure(text="Plug in a USB controller and click Rescan.")
            return
        self.gamepad_msg_lbl.configure(text=f"Listening on {path} — press buttons or move sticks.")
        self.js_monitor.start(path)

    def _on_js_event_thread(self, kind: str, number: int, value: float) -> None:
        self.after(0, lambda: self._apply_js_event(kind, number, value))

    def _on_js_error_thread(self, msg: str) -> None:
        self.after(0, lambda: self.gamepad_msg_lbl.configure(text=msg))

    def _apply_js_event(self, kind: str, number: int, value: float) -> None:
        if kind == "button" and number in self.button_widgets:
            active = value > 0.5
            self.button_widgets[number].configure(
                fg_color=ACCENT_GREEN if active else SURFACE_ALT,
                text_color="#051318" if active else TEXT_MUTED,
            )
        elif kind == "axis" and number in self.axis_bars:
            self.axis_bars[number].set((value + 1.0) / 2.0)

    def _start_xboxdrv(self) -> None:
        _, msg = self.xbox_bridge.start(self._selected_device_path())
        self.gamepad_msg_lbl.configure(text=msg)

    def _stop_xboxdrv(self) -> None:
        _, msg = self.xbox_bridge.stop()
        self.gamepad_msg_lbl.configure(text=msg)
    # endregion

    # region Quick Game Launcher Tab
    def _build_launcher_tab(self) -> None:
        form = ctk.CTkFrame(self.tab_launcher, fg_color=SURFACE_SLATE, corner_radius=14)
        form.pack(fill="x", padx=8, pady=8)

        ctk.CTkLabel(
            form,
            text="Add Game / Emulator to Sunshine apps.json",
            font=ctk.CTkFont(size=14, weight="bold"),
            anchor="w",
        ).pack(fill="x", padx=16, pady=(12, 6))

        fields = ctk.CTkFrame(form, fg_color="transparent")
        fields.pack(fill="x", padx=16, pady=(0, 10))

        self.app_name_entry = ctk.CTkEntry(fields, placeholder_text="Display Name (e.g., RetroArch)", width=220)
        self.app_name_entry.pack(side="left", padx=(0, 8))

        self.app_cmd_entry = ctk.CTkEntry(fields, placeholder_text="Command / Executable path", width=320)
        self.app_cmd_entry.pack(side="left", padx=(0, 8), fill="x", expand=True)

        ctk.CTkButton(fields, text="Browse", width=80, fg_color=SURFACE_ALT, command=self._browse_app).pack(side="left")

        actions = ctk.CTkFrame(form, fg_color="transparent")
        actions.pack(fill="x", padx=16, pady=(0, 12))

        ctk.CTkButton(
            actions, text="Add Entry", fg_color=ACCENT_CYAN, text_color="#051318", command=self._add_app
        ).pack(side="left", padx=(0, 8))

        ctk.CTkButton(
            actions, text="Auto-Detect Emulators", fg_color=SURFACE_ALT, command=self._auto_add_emulators
        ).pack(side="left", padx=(0, 8))

        ctk.CTkButton(
            actions,
            text="Save apps.json",
            fg_color=ACCENT_GREEN,
            text_color="#051318",
            command=self._save_apps,
        ).pack(side="right")

        self.launcher_msg_lbl = ctk.CTkLabel(self.tab_launcher, text="", text_color=ACCENT_CYAN, anchor="w")
        self.launcher_msg_lbl.pack(fill="x", padx=14)

        self.apps_scroll = ctk.CTkScrollableFrame(self.tab_launcher, fg_color=SURFACE_SLATE, corner_radius=14)
        self.apps_scroll.pack(fill="both", expand=True, padx=8, pady=6)

    def _browse_app(self) -> None:
        chosen = filedialog.askopenfilename(title="Select Game or Emulator Binary")
        if chosen:
            self.app_cmd_entry.delete(0, "end")
            self.app_cmd_entry.insert(0, chosen)

    def _add_app(self) -> None:
        name = self.app_name_entry.get().strip()
        cmd = self.app_cmd_entry.get().strip()
        if not name or not cmd:
            messagebox.showwarning("Missing Fields", "Enter both a display name and a command/path.")
            return
        self.apps.append(sm.build_app_entry(name, cmd))
        self.app_name_entry.delete(0, "end")
        self.app_cmd_entry.delete(0, "end")
        self._render_apps_list()
        self.launcher_msg_lbl.configure(text=f"Added '{name}'. Click 'Save apps.json' to apply.")

    def _auto_add_emulators(self) -> None:
        found = sm.preset_emulators()
        existing_names = {a.get("name", "") for a in self.apps}
        added = 0
        for entry in found:
            if entry["name"] not in existing_names:
                self.apps.append(entry)
                added += 1
        self._render_apps_list()
        self.launcher_msg_lbl.configure(
            text=f"Added {added} detected emulator(s)." if added else "No new emulators found on PATH."
        )

    def _remove_app(self, idx: int) -> None:
        if 0 <= idx < len(self.apps):
            removed = self.apps.pop(idx)
            self._render_apps_list()
            self.launcher_msg_lbl.configure(text=f"Removed '{removed.get('name', 'entry')}'.")

    def _save_apps(self) -> None:
        _, msg = sm.save_apps(self.status.config_path, self.apps)
        self.launcher_msg_lbl.configure(text=msg)

    def _render_apps_list(self) -> None:
        for child in self.apps_scroll.winfo_children():
            child.destroy()
        if not self.apps:
            ctk.CTkLabel(
                self.apps_scroll,
                text="No apps configured yet. Add a game/emulator above or click Auto-Detect Emulators.",
                text_color=TEXT_MUTED,
            ).pack(pady=24)
            return

        for idx, entry in enumerate(self.apps):
            row = ctk.CTkFrame(self.apps_scroll, fg_color=SURFACE_ALT, corner_radius=10)
            row.pack(fill="x", padx=8, pady=5)
            info = ctk.CTkFrame(row, fg_color="transparent")
            info.pack(side="left", fill="x", expand=True, padx=12, pady=8)
            ctk.CTkLabel(
                info, text=entry.get("name", "Untitled"), font=ctk.CTkFont(size=14, weight="bold"), anchor="w"
            ).pack(fill="x")
            ctk.CTkLabel(
                info,
                text=entry.get("cmd", ""),
                font=ctk.CTkFont(family="monospace", size=11),
                text_color=TEXT_MUTED,
                anchor="w",
            ).pack(fill="x")
            ctk.CTkButton(
                row,
                text="Remove",
                width=80,
                fg_color=ACCENT_CORAL,
                text_color="#051318",
                command=lambda i=idx: self._remove_app(i),
            ).pack(side="right", padx=12)
    # endregion

    def _copy_text(self, value: str, notice: str) -> None:
        self.clipboard_clear()
        self.clipboard_append(value)
        self.sunshine_msg_lbl.configure(text=notice)
        self.gamepad_msg_lbl.configure(text=notice)

    def _on_close(self) -> None:
        self.js_monitor.stop()
        self.xbox_bridge.stop()
        self.destroy()


if __name__ == "__main__":
    app = PadBridgeLinuxHost()
    app.mainloop()
