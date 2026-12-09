import asyncio
import json
import secrets
import socket
import threading
import tkinter as tk
from tkinter import ttk
from io import BytesIO

from PIL import Image, ImageTk
from websockets.legacy.server import serve

HOST = "0.0.0.0"
PORT = 8765
TOKEN = secrets.token_urlsafe(6)
clients = set()
loop = None
root = None
image_label = None
status_var = None
photo_ref = None
last_size = (1, 1)
mouse_down = False
last_xy = None

def lan_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"
    finally:
        s.close()

async def handler(ws):
    global last_size
    try:
        async for message in ws:
            if isinstance(message, bytes):
                try:
                    image = Image.open(BytesIO(message)).convert("RGB")
                    last_size = image.size
                    def update():
                        global photo_ref
                        max_w, max_h = 1000, 760
                        image.thumbnail((max_w, max_h))
                        photo_ref = ImageTk.PhotoImage(image)
                        image_label.configure(image=photo_ref, text="")
                        status_var.set(f"Connected · phone screen {last_size[0]}×{last_size[1]}")
                    root.after(0, update)
                except Exception:
                    pass
            else:
                try:
                    data = json.loads(message)
                    if data.get("type") == "hello":
                        if data.get("token") != TOKEN:
                            await ws.close(code=4001, reason="Invalid pairing token")
                            return
                        clients.add(ws)
                        root.after(0, lambda: status_var.set("Android connected"))
                except json.JSONDecodeError:
                    pass
    finally:
        clients.discard(ws)
        root.after(0, lambda: status_var.set("Android disconnected"))

async def send_control(payload):
    dead = []
    message = json.dumps(payload)
    for client in list(clients):
        try:
            await client.send(message)
        except Exception:
            dead.append(client)
    for client in dead:
        clients.discard(client)

def send(payload):
    if loop and loop.is_running():
        asyncio.run_coroutine_threadsafe(send_control(payload), loop)

def coords(event):
    w = max(1, image_label.winfo_width())
    h = max(1, image_label.winfo_height())
    return max(0.0, min(1.0, event.x / w)), max(0.0, min(1.0, event.y / h))

def on_press(event):
    global mouse_down, last_xy
    mouse_down = True
    last_xy = coords(event)
    send({"type": "touch", "action": "down", "x": last_xy[0], "y": last_xy[1]})

def on_drag(event):
    global last_xy
    if mouse_down:
        x, y = coords(event)
        last_xy = (x, y)
        send({"type": "touch", "action": "move", "x": x, "y": y})

def on_release(event):
    global mouse_down
    if mouse_down:
        x, y = coords(event)
        send({"type": "touch", "action": "up", "x": x, "y": y})
    mouse_down = False

def on_key(event):
    if event.keysym == "Escape":
        send({"type": "key", "key": "BACK"})
    elif event.keysym == "Home":
        send({"type": "key", "key": "HOME"})
    elif event.keysym == "Return":
        send({"type": "text", "text": "\n"})
    elif event.keysym == "BackSpace":
        send({"type": "key", "key": "BACKSPACE"})
    elif event.char and event.char.isprintable():
        send({"type": "text", "text": event.char})

def start_server():
    global loop
    loop = asyncio.new_event_loop()
    asyncio.set_event_loop(loop)
    async def main():
        async with serve(handler, HOST, PORT, max_size=8 * 1024 * 1024, ping_interval=20):
            loop_ready.set()
            await asyncio.Future()
    loop.run_until_complete(main())

loop_ready = threading.Event()

def main():
    global root, image_label, status_var
    root = tk.Tk()
    root.title("PC Phone Remote — Windows Viewer")
    root.geometry("1080x850")
    root.minsize(700, 550)

    header = ttk.Frame(root, padding=10)
    header.pack(fill="x")
    ip = lan_ip()
    ttk.Label(header, text=f"PC address: {ip}:{PORT}", font=("Segoe UI", 11, "bold")).pack(anchor="w")
    ttk.Label(header, text=f"Pairing token: {TOKEN}", font=("Consolas", 12)).pack(anchor="w")
    ttk.Label(header, text="Android: enter the PC address + token, then start mirroring. Click/drag on the screen to control the phone.").pack(anchor="w", pady=(5, 0))
    status_var = tk.StringVar(value="Waiting for Android…")
    ttk.Label(root, textvariable=status_var, padding=(10, 4)).pack(anchor="w")

    image_label = tk.Label(root, text="Waiting for phone screen…", bg="#202020", fg="white", takefocus=True)
    image_label.pack(fill="both", expand=True, padx=10, pady=10)
    image_label.bind("<ButtonPress-1>", on_press)
    image_label.bind("<B1-Motion>", on_drag)
    image_label.bind("<ButtonRelease-1>", on_release)
    image_label.bind("<Key>", on_key)
    image_label.focus_set()

    controls = ttk.Frame(root, padding=8)
    controls.pack(fill="x")
    ttk.Button(controls, text="Back", command=lambda: send({"type":"key","key":"BACK"})).pack(side="left", padx=4)
    ttk.Button(controls, text="Home", command=lambda: send({"type":"key","key":"HOME"})).pack(side="left", padx=4)
    ttk.Button(controls, text="Recents", command=lambda: send({"type":"key","key":"RECENTS"})).pack(side="left", padx=4)

    threading.Thread(target=start_server, daemon=True).start()
    root.mainloop()

if __name__ == "__main__":
    main()
