# Audio Focus và lifecycle

AudioPlaybackService tiếp tục sở hữu một ExoPlayer/MediaSession. Media3 quản AudioAttributes(USAGE_MEDIA/MUSIC,handleAudioFocus=true), handleAudioBecomingNoisy=true và wake mode local. Không cài AudioFocus listener thứ hai trong production.

Instrumentation dùng AudioManager trên emulator để yêu cầu transient/permanent focus: player ngừng playing; sau user pause trong transient, abandon focus không tự phát lại; permanent loss cũng không tự resume. Đây là Android focus interaction thực trên emulator, không phép thử cuộc gọi/thiết bị vật lý.

Background/screen-off native: position833→1936ms ở Home,2160→3189ms khi màn hình tắt trong lượt native cuối; notification tồn tại. Android media_session dispatch pause/play tác động player thật. Screenshot notification không tự chứng minh mọi nút lockscreen; lockscreen controls trực quan và tai nghe/Bluetooth còn cần thiết bị/ca riêng.

Activity connect/disconnect không sở hữu ExoPlayer. MediaController future/tick được release khi hết UI clients, service vẫn tiếp tục native listening. Mở/đóng Full Player và recreation giữ identity; online mount parks native, unmount không tự resume.

YouTube chỉ load ở visible+resumed+focus, unload khi rời foreground. SoundCloud Widget chỉ mount foreground, pause/unmount theo lifecycle; không hidden WebView/audio extraction. Sleep Timer bị hủy khi đổi sang embedded theo behavior cũ; test timer native pause thật đã qua.

NOT_TESTED: Bluetooth vật lý, rút tai nghe, headset button, actual ACTION_AUDIO_BECOMING_NOISY delivery, lockscreen button từng loại, Android service timeout/OEM battery restrictions. Source setHandleAudioBecomingNoisy được rà đúng nhưng không được gắn PASS phần cứng.
