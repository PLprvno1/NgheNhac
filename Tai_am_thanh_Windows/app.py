from __future__ import annotations

import os
import re
import shutil
import subprocess
import sys
import tkinter as tk
from itertools import chain
from pathlib import Path
from queue import Empty, SimpleQueue
from tempfile import TemporaryDirectory
from threading import Event, Thread
from tkinter import filedialog, messagebox, ttk
from urllib.parse import parse_qs, urlsplit


APP_DIR = Path(__file__).resolve().parent
DEFAULT_FOLDER = Path.home() / "Downloads" / "AmThanh"
YOUTUBE = {"youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be"}
SOUNDCLOUD = {"soundcloud.com", "www.soundcloud.com", "m.soundcloud.com"}
SOUNDCLOUD_SHORT = {"on.soundcloud.com", "soundcloud.app.goo.gl"}
VIDEO_ID = re.compile(r"[A-Za-z0-9_-]{11}")
WINGET_PACKAGES = {"ffmpeg": "Gyan.FFmpeg", "deno": "DenoLand.Deno"}


class DownloadCancelled(Exception):
    pass


def source_url(text):
    text = text.strip()
    try:
        url = urlsplit(text)
        if (url.scheme not in {"https", "http"} or url.username is not None
                or url.port is not None or any(char.isspace() or ord(char) < 32 for char in text)):
            raise ValueError
    except ValueError:
        raise ValueError("Hãy dán một liên kết YouTube hoặc SoundCloud hợp lệ.") from None

    host = url.hostname
    parts = url.path.strip("/").split("/")
    if host in YOUTUBE:
        if host == "youtu.be" and len(parts) == 1:
            video = parts[0]
        elif url.path.rstrip("/") == "/watch":
            video = parse_qs(url.query).get("v", [""])[0]
        elif len(parts) == 2 and parts[0] in {"shorts", "live", "embed"}:
            video = parts[1]
        else:
            video = ""
        if VIDEO_ID.fullmatch(video):
            return "YouTube", f"https://www.youtube.com/watch?v={video}"
        raise ValueError("Hãy dán liên kết đến một video YouTube cụ thể.")

    if host in SOUNDCLOUD or host in SOUNDCLOUD_SHORT:
        track = host in SOUNDCLOUD and len(parts) >= 2 and parts[0] and parts[1] not in {"", "sets"}
        share_link = host in SOUNDCLOUD_SHORT and len(parts) == 1 and bool(parts[0])
        if track or share_link:
            return "SoundCloud", url._replace(scheme="https", netloc=host, fragment="").geturl()
        raise ValueError("Hãy dán liên kết đến một bài nhạc SoundCloud cụ thể.")

    raise ValueError("Ứng dụng hỗ trợ liên kết YouTube và SoundCloud.")


def windows_path_entries():
    import winreg

    # WinGet can change PATH after this process has inherited its environment.
    for hive, key in (
        (winreg.HKEY_LOCAL_MACHINE, r"SYSTEM\CurrentControlSet\Control\Session Manager\Environment"),
        (winreg.HKEY_CURRENT_USER, "Environment"),
    ):
        try:
            with winreg.OpenKey(hive, key) as registry_key:
                value, kind = winreg.QueryValueEx(registry_key, "Path")
            if kind in (winreg.REG_SZ, winreg.REG_EXPAND_SZ):
                yield from winreg.ExpandEnvironmentStrings(value).split(";")
        except OSError:
            continue


def binary_candidates(name):
    windows = os.name == "nt"
    executable = f"{name}.exe" if windows else name
    yield APP_DIR / "bin" / executable
    if not windows:
        path = shutil.which(executable)
        if path:
            yield Path(path)
        return

    roots = dict.fromkeys(
        Path(os.environ[key]) / subfolder
        for key, subfolder in (
            ("LOCALAPPDATA", "Microsoft/WinGet"),
            ("ProgramW6432", "WinGet"),
            ("ProgramFiles", "WinGet"),
            ("ProgramFiles(x86)", "WinGet"),
        )
        if os.environ.get(key)
    )
    for root in roots:
        yield root / "Links" / executable

    for entry in chain(os.get_exec_path(), windows_path_entries()):
        folder = Path(entry.strip().strip('"'))
        if folder.is_absolute():
            yield folder / executable

    package_id = WINGET_PACKAGES.get(name)
    if not package_id:
        return
    for root in roots:
        packages = root / "Packages"
        try:
            for package in chain((packages / package_id,), packages.glob(f"{package_id}_*")):
                yield from package.rglob(executable)
        except OSError:
            continue


def find_binary(name, *, companion=None):
    extension = ".exe" if os.name == "nt" else ""
    for candidate in binary_candidates(name):
        try:
            if not candidate.is_file():
                continue
            if not companion or candidate.with_name(f"{companion}{extension}").is_file():
                return str(candidate)
            target = candidate.resolve(strict=True)
            if target.name == candidate.name and target.with_name(f"{companion}{extension}").is_file():
                return str(target)
        except (OSError, RuntimeError, ValueError):
            continue
    return None


def find_ffmpeg():
    return find_binary("ffmpeg", companion="ffprobe")


def save_audio(source, folder):
    for copy_number in range(1, 10_000):
        suffix = "" if copy_number == 1 else f" ({copy_number})"
        target = folder / f"{source.stem}{suffix}{source.suffix}"
        try:
            with target.open("xb"):
                pass
        except FileExistsError:
            continue
        try:
            source.replace(target)
        except OSError:
            target.unlink(missing_ok=True)
            raise
        return target
    raise OSError("Thư mục đã có quá nhiều tệp trùng tên.")


class DownloadLog:
    def __init__(self):
        self.warnings = []

    def debug(self, _message):
        pass

    info = debug

    def warning(self, message):
        self.warnings.append(message)

    error = warning


def download_audio(source, url, extension, folder, stop, emit):
    try:
        from yt_dlp import YoutubeDL
        from yt_dlp.utils import DownloadError
    except ImportError as error:
        raise RuntimeError("Hãy chạy Cai_dat.bat để cài yt-dlp.") from error

    ffmpeg = find_ffmpeg()
    deno = find_binary("deno")
    if not ffmpeg:
        raise RuntimeError("Cần FFmpeg và FFprobe. Hãy chạy Cai_dat.bat.")
    if source == "YouTube" and not deno:
        raise RuntimeError("Cần Deno để xử lý liên kết YouTube. Hãy chạy Cai_dat.bat.")

    def check_stop():
        if stop.is_set():
            raise DownloadCancelled

    class SingleTrack(YoutubeDL):
        def process_ie_result(self, ie_result, download=True, extra_info=None):
            check_stop()
            if ie_result.get("_type") in {"playlist", "multi_video", "compat_list"}:
                raise ValueError("Hãy dán liên kết của một video hoặc bài nhạc.")
            return super().process_ie_result(ie_result, download, extra_info)

    def check_track(info, *, incomplete=False):
        check_stop()
        if info.get("is_live") or info.get("live_status") in {"is_live", "is_upcoming"}:
            raise ValueError("Hãy chọn video đã phát xong hoặc bản ghi đã được đăng.")

    last_progress = -1

    def progress(update):
        nonlocal last_progress
        check_stop()
        if update["status"] == "finished":
            emit("processing", None)
        elif update["status"] == "downloading":
            total = update.get("total_bytes") or update.get("total_bytes_estimate")
            percent = min(99, int(100 * (update.get("downloaded_bytes") or 0) / total)) if total else None
            if percent != last_progress:
                last_progress = percent
                emit("downloading", percent)

    check_stop()
    folder.mkdir(parents=True, exist_ok=True)
    log = DownloadLog()
    with TemporaryDirectory(prefix=".tai-am-thanh-", dir=folder) as temp:
        work = Path(temp)
        options = {
            "format": "bestaudio[ext=m4a]/bestaudio/best" if extension == "m4a" else "bestaudio/best",
            "paths": {"home": str(work)},
            "outtmpl": {"default": "%(title).100B [%(id).28B].%(ext)s"},
            "ffmpeg_location": ffmpeg,
            "postprocessors": [{
                "key": "FFmpegExtractAudio", "preferredcodec": extension, "preferredquality": "192",
            }],
            "progress_hooks": [progress],
            "match_filter": check_track,
            "noplaylist": True,
            "windowsfilenames": True,
            "quiet": True,
            "noprogress": True,
            "nocolor": True,
            "logger": log,
            "socket_timeout": 20,
            "retries": 2,
            "fragment_retries": 2,
        }
        if deno:
            options["js_runtimes"] = {"deno": {"path": deno}}
        try:
            with SingleTrack(options) as downloader:
                downloader.extract_info(url, download=True)
        except DownloadError as error:
            check_stop()
            messages = dict.fromkeys([*log.warnings[-3:], str(error)])
            raise RuntimeError("\n\n".join(messages)) from error
        check_stop()
        files = [path for path in work.glob(f"*.{extension}") if path.is_file() and path.stat().st_size]
        if len(files) != 1:
            raise RuntimeError("Nguồn chưa trả về tệp âm thanh. Hãy kiểm tra liên kết hoặc thử lại.")
        return save_audio(files[0], folder)


class AudioApp:
    def __init__(self, root):
        self.root = root
        self.events = SimpleQueue()
        self.stop = None
        self.close_after_job = False
        self.last_error = ""
        self.saved_file = None
        self.link = tk.StringVar()
        self.extension = tk.StringVar(value="MP3")
        self.folder = tk.StringVar(value=str(DEFAULT_FOLDER))
        self.prompt_for_folder = tk.BooleanVar(value=True)

        root.title("Tải âm thanh")
        root.configure(background="#f3f5fa")
        root.protocol("WM_DELETE_WINDOW", self.close)
        style = ttk.Style(root)
        style.theme_use("clam")
        style.configure("TFrame", background="#f3f5fa")
        style.configure("TLabel", background="#f3f5fa", foreground="#18243b", font=("Segoe UI", 10))
        style.configure("Heading.TLabel", font=("Segoe UI", 24, "bold"), foreground="#111c33")
        style.configure("Hint.TLabel", foreground="#4a5771")
        style.configure("TEntry", padding=6, fieldbackground="#ffffff")
        style.configure("TCombobox", padding=5)
        style.configure("TCheckbutton", background="#f3f5fa", foreground="#18243b", font=("Segoe UI", 10))
        style.configure("TButton", padding=(12, 6), font=("Segoe UI", 10))
        style.configure("Primary.TButton", background="#274ee4", foreground="#ffffff", font=("Segoe UI", 10, "bold"))
        style.map("Primary.TButton", background=[("disabled", "#d9def1"), ("active", "#2241bd")],
                  foreground=[("disabled", "#4a5771")])
        style.configure("Horizontal.TProgressbar", background="#274ee4", troughcolor="#dce2f0", thickness=7)

        main = ttk.Frame(root, padding=(28, 22, 28, 20))
        main.pack(fill="both", expand=True)
        main.columnconfigure(0, weight=1)
        ttk.Label(main, text="Tải âm thanh", style="Heading.TLabel").grid(row=0, column=0, sticky="w")
        ttk.Label(main, text="YouTube và SoundCloud", style="Hint.TLabel").grid(row=1, column=0, sticky="w", pady=(1, 20))

        form = ttk.Frame(main)
        form.grid(row=2, column=0, sticky="ew")
        form.columnconfigure(0, weight=1)
        ttk.Label(form, text="Liên kết video hoặc bài nhạc").grid(row=0, column=0, columnspan=2, sticky="w", pady=(0, 5))
        link_entry = ttk.Entry(form, textvariable=self.link, width=51)
        link_entry.grid(row=1, column=0, sticky="ew")
        paste = ttk.Button(form, text="Dán", command=self.paste)
        paste.grid(row=1, column=1, sticky="e", padx=(9, 0))

        ttk.Label(form, text="Định dạng").grid(row=2, column=0, sticky="w", pady=(14, 5))
        format_box = ttk.Combobox(form, textvariable=self.extension, values=("MP3", "M4A"), state="readonly", width=11)
        format_box.grid(row=3, column=0, sticky="w")

        ttk.Label(form, text="Thư mục lưu").grid(row=4, column=0, sticky="w", pady=(14, 5))
        folder_entry = ttk.Entry(form, textvariable=self.folder)
        folder_entry.grid(row=5, column=0, sticky="ew")
        choose = ttk.Button(form, text="Chọn thư mục…", command=self.choose_folder)
        choose.grid(row=5, column=1, sticky="e", padx=(9, 0))
        prompt = ttk.Checkbutton(form, text="Hỏi nơi lưu mỗi lần tải", variable=self.prompt_for_folder)
        prompt.grid(row=6, column=0, columnspan=2, sticky="w", pady=(8, 0))

        actions = ttk.Frame(main)
        actions.grid(row=3, column=0, sticky="ew", pady=(17, 14))
        download = ttk.Button(actions, text="Tải âm thanh", style="Primary.TButton", command=self.start)
        download.pack(side="left")
        self.cancel_button = ttk.Button(actions, text="Hủy", command=self.cancel, state="disabled")
        self.cancel_button.pack(side="left", padx=(8, 0))
        self.open_button = ttk.Button(actions, text="Mở thư mục", state="disabled", command=self.open_folder)
        self.open_button.pack(side="right")
        self.inputs = (link_entry, paste, format_box, folder_entry, choose, prompt, download)

        self.progress_bar = ttk.Progressbar(main, mode="determinate", maximum=100)
        self.progress_bar.grid(row=4, column=0, sticky="ew")
        self.status = ttk.Label(main, text="Sẵn sàng", style="Hint.TLabel", wraplength=480, justify="left")
        self.status.grid(row=5, column=0, sticky="w", pady=(8, 0))
        self.details = ttk.Button(main, text="Chi tiết lỗi", command=self.show_error)
        self.details.grid(row=6, column=0, sticky="w", pady=(8, 0))
        self.details.grid_remove()
        main.bind("<Configure>", lambda event: self.status.configure(wraplength=max(100, event.width - 56)))
        root.update_idletasks()
        root.minsize(root.winfo_reqwidth(), root.winfo_reqheight())
        link_entry.bind("<Return>", lambda _event: self.start())
        link_entry.focus_set()
        root.after(90, self.poll)

    def paste(self):
        try:
            self.link.set(self.root.clipboard_get().strip())
        except tk.TclError:
            self.set_status("Bộ nhớ tạm chưa có liên kết.", 0)

    def choose_folder(self):
        try:
            current = Path(self.folder.get().strip() or DEFAULT_FOLDER).expanduser()
            initial = current if current.is_dir() else current.parent
            if not initial.is_dir():
                initial = Path.home()
        except (OSError, ValueError, RuntimeError):
            initial = Path.home()
        directory = filedialog.askdirectory(
            parent=self.root,
            title="Chọn thư mục lưu âm thanh",
            initialdir=str(initial),
            mustexist=True,
        )
        if directory:
            self.folder.set(directory)
        return directory

    def start(self):
        if self.stop is not None:
            return
        self.details.grid_remove()
        try:
            source, url = source_url(self.link.get())
            if self.prompt_for_folder.get() and not self.choose_folder():
                self.set_status("Đã hủy chọn thư mục lưu.", 0)
                return
            destination = self.folder.get().strip()
            if not destination:
                raise ValueError("Hãy chọn thư mục lưu.")
            folder = Path(destination).expanduser().resolve()
        except (OSError, ValueError, RuntimeError) as error:
            self.set_status(str(error), 0)
            return

        self.stop = Event()
        self.set_busy(True)
        self.set_status(f"Đang kết nối {source}…")
        Thread(target=self.run_job, args=(source, url, self.extension.get().lower(), folder, self.stop)).start()

    def run_job(self, source, url, extension, folder, stop):
        try:
            saved = download_audio(source, url, extension, folder, stop, lambda *event: self.events.put(event))
        except DownloadCancelled:
            self.events.put(("cancelled", None))
        except Exception as error:
            self.events.put(("error", str(error)))
        else:
            self.events.put(("done", saved))

    def set_busy(self, busy):
        for control in self.inputs:
            control.state(["disabled"] if busy else ["!disabled"])
        self.cancel_button.state(["!disabled"] if busy else ["disabled"])

    def set_status(self, text, percent=None):
        self.status.configure(text=text)
        if percent is None:
            if str(self.progress_bar["mode"]) != "indeterminate":
                self.progress_bar.configure(mode="indeterminate")
                self.progress_bar.start(14)
        else:
            self.progress_bar.stop()
            self.progress_bar.configure(mode="determinate", value=percent)

    def cancel(self):
        if self.stop is not None:
            self.stop.set()
            self.cancel_button.state(["disabled"])
            self.set_status("Đang dừng…")

    def poll(self):
        try:
            while True:
                state, detail = self.events.get_nowait()
                if state in {"downloading", "processing"}:
                    if self.stop is not None and self.stop.is_set():
                        continue
                    if state == "processing":
                        self.set_status("Đang xử lý tệp âm thanh…")
                    else:
                        label = f"Đang tải · {detail}%" if detail is not None else "Đang tải…"
                        self.set_status(label, detail)
                    continue

                self.stop = None
                if self.close_after_job:
                    self.root.destroy()
                    return
                self.set_busy(False)
                if state == "done":
                    self.saved_file = detail
                    self.open_button.state(["!disabled"])
                    self.set_status(f"Đã lưu {detail.name}", 100)
                elif state == "cancelled":
                    self.set_status("Đã hủy tải.", 0)
                else:
                    self.last_error = detail
                    self.set_status("Không thể hoàn tất lượt tải.", 0)
                    self.details.grid()
        except Empty:
            self.root.after(90, self.poll)

    def show_error(self):
        messagebox.showerror("Chi tiết lỗi", self.last_error[-2600:], parent=self.root)

    def open_folder(self):
        folder = self.saved_file.parent
        try:
            if os.name == "nt":
                os.startfile(folder)
            else:
                subprocess.Popen(["open" if sys.platform == "darwin" else "xdg-open", str(folder)])
        except OSError as error:
            messagebox.showerror("Không mở được thư mục", str(error), parent=self.root)

    def close(self):
        if self.stop is None:
            self.root.destroy()
        else:
            self.close_after_job = True
            self.cancel()


def check_dependencies(component):
    if component in {"ffmpeg", "all"} and not find_ffmpeg():
        print("FFmpeg and FFprobe were not found.")
        return 1
    if component in {"deno", "all"} and not find_binary("deno"):
        print("Deno was not found.")
        return 1
    if component in {"ytdlp", "all"}:
        try:
            import yt_dlp  # noqa: F401
        except ImportError:
            print("yt-dlp was not found.")
            return 1
    return 0


if __name__ == "__main__":
    if len(sys.argv) == 3 and sys.argv[1] == "--check":
        raise SystemExit(check_dependencies(sys.argv[2]))
    root = tk.Tk()
    AudioApp(root)
    root.mainloop()
