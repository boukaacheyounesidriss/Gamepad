#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

VERSION="1.0.1"
PYTHON_BIN="${PYTHON_BIN:-/usr/bin/python3}"

if [ ! -x "$PYTHON_BIN" ]; then
  echo "ERROR: $PYTHON_BIN not found or not executable." >&2
  exit 1
fi

echo "Using Python interpreter: $PYTHON_BIN ($("$PYTHON_BIN" --version))"
LIBPYTHON="$("$PYTHON_BIN" -c 'import sysconfig, os; print(os.path.join(sysconfig.get_config_var("LIBDIR"), sysconfig.get_config_var("LDLIBRARY") or ""))')"
echo "Linked libpython: $LIBPYTHON"

if command -v objdump >/dev/null 2>&1 && [ -f "$LIBPYTHON" ] && [[ "$LIBPYTHON" == *.so* || "$LIBPYTHON" == *.a ]]; then
  if objdump -d "$LIBPYTHON" | grep -E -m1 -q '\b(vinserti128|vextracti128|vperm2i128|vpbroadcast[bdqw]|vpgather)'; then
    echo "ERROR: $LIBPYTHON contains AVX2 instructions and will crash on non-AVX2 CPUs!" >&2
    exit 1
  fi
  echo "ISA check passed: $LIBPYTHON contains no AVX2 instructions."
fi

export CFLAGS="-O2 -march=x86-64 -mtune=generic"
export CXXFLAGS="-O2 -march=x86-64 -mtune=generic"

rm -rf build dist build_deb

"$PYTHON_BIN" -m PyInstaller \
  --noconfirm \
  --clean \
  --onefile \
  --windowed \
  --name padbridge-host \
  --collect-all customtkinter \
  --hidden-import tkinter \
  --hidden-import evdev \
  app.py

PKG_DIR="build_deb/padbridge-host_${VERSION}_amd64"
mkdir -p "$PKG_DIR/DEBIAN" "$PKG_DIR/usr/bin" "$PKG_DIR/usr/share/applications"

cat > "$PKG_DIR/DEBIAN/control" <<EOF
Package: padbridge-host
Version: ${VERSION}
Section: games
Priority: optional
Architecture: amd64
Maintainer: PadBridge
Depends: libx11-6, libxft2, libfontconfig1
Recommends: sunshine, xboxdrv
Description: PadBridge Linux Host (baseline x86-64, no AVX2; Sunshine manager, USB HID->XInput bridge)
EOF

cp dist/padbridge-host "$PKG_DIR/usr/bin/padbridge-host"
chmod 755 "$PKG_DIR/usr/bin/padbridge-host"
cp padbridge-host.desktop "$PKG_DIR/usr/share/applications/padbridge-host.desktop"

dpkg-deb --build "$PKG_DIR" "dist/padbridge-host_${VERSION}_amd64.deb"
echo "Built baseline x86-64 artifacts:"
echo "  - linux-host/dist/padbridge-host"
echo "  - linux-host/dist/padbridge-host_${VERSION}_amd64.deb"
