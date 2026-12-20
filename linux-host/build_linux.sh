#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

python3 -m PyInstaller \
  --noconfirm \
  --clean \
  --onefile \
  --windowed \
  --name padbridge-host \
  --collect-all customtkinter \
  --hidden-import tkinter \
  --hidden-import evdev \
  app.py

PKG_DIR="build_deb/padbridge-host_1.0.0_amd64"
rm -rf build_deb
mkdir -p "$PKG_DIR/DEBIAN" "$PKG_DIR/usr/bin" "$PKG_DIR/usr/share/applications"

cat > "$PKG_DIR/DEBIAN/control" <<'EOF'
Package: padbridge-host
Version: 1.0.0
Section: games
Priority: optional
Architecture: amd64
Maintainer: PadBridge
Depends: python3, libtk8.6
Recommends: sunshine, xboxdrv
Description: PadBridge Linux Host (Sunshine manager, USB HID->XInput bridge, quick launcher)
EOF

cp dist/padbridge-host "$PKG_DIR/usr/bin/padbridge-host"
chmod 755 "$PKG_DIR/usr/bin/padbridge-host"
cp padbridge-host.desktop "$PKG_DIR/usr/share/applications/padbridge-host.desktop"

dpkg-deb --build "$PKG_DIR" "dist/padbridge-host_1.0.0_amd64.deb"
echo "Built: linux-host/dist/padbridge-host and linux-host/dist/padbridge-host_1.0.0_amd64.deb"
