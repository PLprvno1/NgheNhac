# Đánh giá nhà cung cấp

Áp dụng Path B của Tavily cho chức năng chạy trong ứng dụng. Python 3.12 đã có sẵn trên PC. REST HTTPS có sẵn qua thư viện chuẩn, đủ cho Search và Usage. CLI, Agent Skills, SDK package và MCP không cần cho runtime này. [Hướng dẫn Path B](https://tavily.com/agent-setup/SKILL.md)

Search nhận bearer credential ở PC và dùng `basic`, `auto_parameters=false`, `include_domains=["soundcloud.com"]`, `include_domains_mode=restrict`, `max_results=20`, `include_usage=true`, với answer và raw content tắt. Một request basic dùng một credit. Free Researcher có 1.000 credit/tháng. [Search API](https://docs.tavily.com/documentation/api-reference/endpoint/search) · [Credits & Pricing](https://docs.tavily.com/documentation/api-credits)

oEmbed xác nhận khả năng nhúng và cung cấp metadata. Widget quyết định nội dung có thể phát và giới hạn preview trong phiên thực tế. [SoundCloud oEmbed](https://developers.soundcloud.com/docs/oembed) · [SoundCloud Widget](https://developers.soundcloud.com/docs/api/html5-widget)
