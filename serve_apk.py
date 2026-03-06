#!/usr/bin/env python3
"""
Simple HTTP server to serve the Comic Reader APK over local network.
Run: python3 serve_apk.py
Then open the printed URL on your Android device.
"""

import http.server
import os
import socket
import socketserver
import sys
import threading

APK_PATH = "app/build/outputs/apk/debug/app-debug.apk"
PORT = 8080

# ANSI colors
GREEN  = "\033[92m"
YELLOW = "\033[93m"
CYAN   = "\033[96m"
RESET  = "\033[0m"
BOLD   = "\033[1m"


def get_local_ip():
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except Exception:
        return "127.0.0.1"


def print_qr(url):
    """Print a basic QR code in the terminal using block characters."""
    try:
        import urllib.parse
        # Try using qrcode library if available
        import qrcode
        qr = qrcode.QRCode(border=1)
        qr.add_data(url)
        qr.make(fit=True)
        qr.print_ascii(invert=True)
        return
    except ImportError:
        pass

    # Fallback: print a simple ASCII border with the URL
    line = "=" * 54
    print(f"\n{CYAN}{line}{RESET}")
    print(f"{CYAN}  Scan this URL or type it on your Android browser:{RESET}")
    print(f"\n  {BOLD}{GREEN}{url}{RESET}\n")
    print(f"{CYAN}{line}{RESET}\n")


class APKHandler(http.server.BaseHTTPRequestHandler):

    def log_message(self, format, *args):
        # Custom compact log
        print(f"  {YELLOW}→{RESET} {self.address_string()} — {format % args}")

    def do_GET(self):
        if self.path == "/" or self.path == "/index.html":
            self.serve_index()
        elif self.path == "/app-debug.apk":
            self.serve_apk()
        else:
            self.send_error(404, "Not found")

    def serve_index(self):
        apk_size = os.path.getsize(APK_PATH)
        apk_size_mb = apk_size / (1024 * 1024)
        html = f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Comic Reader APK</title>
  <style>
    * {{ box-sizing: border-box; margin: 0; padding: 0; }}
    body {{
      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
      background: #121212;
      color: #e0e0e0;
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px;
    }}
    .card {{
      background: #1e1e1e;
      border-radius: 16px;
      padding: 40px 32px;
      max-width: 420px;
      width: 100%;
      text-align: center;
      box-shadow: 0 8px 32px rgba(0,0,0,0.4);
    }}
    .icon {{ font-size: 64px; margin-bottom: 16px; }}
    h1 {{ font-size: 24px; font-weight: 700; margin-bottom: 8px; color: #fff; }}
    .version {{ color: #9e9e9e; font-size: 14px; margin-bottom: 8px; }}
    .size {{ color: #9e9e9e; font-size: 13px; margin-bottom: 32px; }}
    a.btn {{
      display: block;
      background: #6650A4;
      color: white;
      text-decoration: none;
      padding: 16px 24px;
      border-radius: 12px;
      font-size: 18px;
      font-weight: 600;
      letter-spacing: 0.5px;
      transition: background 0.2s;
      margin-bottom: 16px;
    }}
    a.btn:hover {{ background: #7965af; }}
    .note {{
      font-size: 12px;
      color: #757575;
      line-height: 1.6;
      margin-top: 24px;
    }}
    .note strong {{ color: #bdbdbd; }}
  </style>
</head>
<body>
  <div class="card">
    <div class="icon">📚</div>
    <h1>Comic Reader</h1>
    <div class="version">v1.0 — Debug Build</div>
    <div class="size">Size: {apk_size_mb:.1f} MB</div>
    <a href="/app-debug.apk" class="btn">⬇ Download APK</a>
    <div class="note">
      <strong>Before installing:</strong><br>
      Go to <em>Settings → Apps → Special access →<br>
      Install unknown apps</em> and allow your browser.
    </div>
  </div>
</body>
</html>"""
        encoded = html.encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", "text/html; charset=utf-8")
        self.send_header("Content-Length", str(len(encoded)))
        self.end_headers()
        self.wfile.write(encoded)

    def serve_apk(self):
        apk_size = os.path.getsize(APK_PATH)
        self.send_response(200)
        self.send_header("Content-Type", "application/vnd.android.package-archive")
        self.send_header("Content-Disposition", 'attachment; filename="ComicReader.apk"')
        self.send_header("Content-Length", str(apk_size))
        self.end_headers()
        with open(APK_PATH, "rb") as f:
            while chunk := f.read(65536):
                self.wfile.write(chunk)


def main():
    script_dir = os.path.dirname(os.path.abspath(__file__))
    os.chdir(script_dir)

    if not os.path.exists(APK_PATH):
        print(f"\n{YELLOW}APK not found at: {APK_PATH}{RESET}")
        print("Build it first with:  ./gradlew assembleDebug\n")
        sys.exit(1)

    ip = get_local_ip()
    url = f"http://{ip}:{PORT}"

    print(f"\n{BOLD}{GREEN}  Comic Reader APK Server{RESET}")
    print(f"  {'-' * 36}")
    print(f"  APK  : {CYAN}{APK_PATH}{RESET}")
    apk_mb = os.path.getsize(APK_PATH) / (1024 * 1024)
    print(f"  Size : {apk_mb:.1f} MB")
    print(f"  {'-' * 36}")
    print_qr(url)
    print(f"  Open on your phone: {BOLD}{GREEN}{url}{RESET}")
    print(f"\n  {YELLOW}Make sure your phone is on the same Wi-Fi!{RESET}")
    print(f"  {YELLOW}Press Ctrl+C to stop{RESET}\n")

    socketserver.TCPServer.allow_reuse_address = True
    with socketserver.TCPServer(("", PORT), APKHandler) as httpd:
        try:
            httpd.serve_forever()
        except KeyboardInterrupt:
            print(f"\n\n  {YELLOW}Server stopped.{RESET}\n")


if __name__ == "__main__":
    main()
