# yt-dlp trong Android
**PASS**, không chỉ import package. Phiên bản2026.11.23 trùng tool Windows và có sẵn trên PyPI; không chọn latest. [Bản pin](https://pypi.org/project/yt-dlp/2026.11.23/)

EmbeddedPythonBridge gọi audio_resolver.py trong cùng process Android. Instrumentation xác nhận Python 3.13.x, yt-dlp 2026.11.23, hàm2+3=5 và tạo YoutubeDL. Log Android ghi runtime thực3.13.16.

SingleCCC(auto_init=False) chỉ add CCCIE; extract_info(page,download=False) thật. Chặn playlist, multi_video, live và URL delegation. Không postprocessor, không FFmpeg, không JS runtime, không plugin/updater/code mạng. MIME/codec cuối do Java/Android kiểm.

Metadata transport của subclass dùng urllib HTTPS có xác minh TLS, chỉ host media.ccc.de, kiểm private/global DNS và từng redirect trước request, timeout12s, tối đa4redirect và2 MiB mỗi response. Không cookie jar/account/header từ người dùng. Đây là transport metadata; audio vẫn do AudioDownloadClient tải.

Python chọn audio HTTPS, vcodec=none và extension nằm trong phạm vi decoder cũ. Không lấy video hoặc manifest. File size CCC API được làm tròn, nên không trả nó như Content-Length; codec/duration là hint metadata, giá trị chưa biết trả null. Java không lưu toàn bộ info_dict.

Lỗi trả mã cố định: AUTHORIZATION_REQUIRED, UNSUPPORTED, UNSUPPORTED_FORMAT, IDENTITY_MISMATCH, SOURCE_REJECTED, SIZE_LIMIT, TIMEOUT hoặc EXTRACTION_FAILED. Exception thô/URL/header không đưa lên UI/log.

Exception JSON hỏng được kiểm thử trong Android; lỗi init và timeout có fault injection riêng. Không cưỡng bức phá CPython đang chạy. Hỗ trợ YouTube đầy đủ còn có dependency EJS riêng, ngoài scope này. [EJS upstream](https://github.com/yt-dlp/yt-dlp/wiki/EJS)
