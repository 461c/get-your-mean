# 拾句

沿用 [pro-promote](https://github.com/461c/pro-promote/tree/e02ba3384ce0ec6b721a31abe5fe8110ee060ff7) 的 Android 界面，改为选文和轻度整理。保留原项目 Apache 2.0 许可。

1. 在设置中配置兼容 OpenAI Chat Completions 的 HTTPS 地址、API 密钥和模型。
2. 输入多段文字，点确定打开本地选文卡片。自动清理 Markdown 表格的边框和对齐行，单元格间留一个空格，原文仍保留在输入页和历史中。点选或横向划选，可多次选择和撤销。从高亮处起划可取消选区。竖向滑动浏览，系统返回键可回到输入页。
3. 再点确定，仅将选文按原顺序交给模型。未选中时发送全文。模型可能误解原意，请核对结果。
4. 历史在本机保存原文、各次选文和结果。备份文件为明文，不含 API 密钥。

[下载 APK](https://github.com/461c/get-your-mean/raw/refs/heads/apk/GetYourMean.apk) · [自动构建](https://github.com/461c/get-your-mean/actions)

推送 main 后构建 Release，使用原项目公开的固定测试签名，验证后发布到 apk 分支。此签名只适合测试，无法验证发布者身份。请仅从可信仓库下载安装。
