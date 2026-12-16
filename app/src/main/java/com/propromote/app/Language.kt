package com.propromote.app

import androidx.compose.runtime.compositionLocalOf

internal val LocalLanguage = compositionLocalOf { UiLanguage.SIMPLIFIED }

internal enum class UiLanguage(val tag: String, val label: String) {
    SIMPLIFIED("zh-Hans", "简体"),
    TRADITIONAL("zh-Hant", "繁体"),
    ENGLISH("en", "English");

    operator fun get(source: String): String {
        if (this == SIMPLIFIED) return source
        val translation = translations[source] ?: return source
        return if (this == TRADITIONAL) translation.first else translation.second
    }

    // Translate app messages at display time, preserving names, timings and HTTP codes.
    fun message(value: String): String {
        if (this == SIMPLIFIED) return value
        val suffix = "，未覆盖原文。可复制原始回复或重试。"
        if (value.endsWith(suffix)) return this[value.removeSuffix(suffix)] + this[suffix]
        val prefix = value.substringBefore(" · ")
        if (prefix == "已保存" || prefix == "连接成功") {
            return this[prefix] + value.removePrefix(prefix)
        }
        if (prefix.startsWith("HTTP ") && prefix != value) {
            return prefix + " · " + this[value.substringAfter(" · ")]
        }
        backupCount.matchEntire(value)?.let { match ->
            val (action, count) = match.destructured
            return this["$action %s 条记录"].format(count)
        }
        return this[value]
    }
}

private val backupCount = Regex("(已导入|已导出) ([0-9]+) 条记录")

private val translations = mapOf(
    "系统" to Pair("系統", "System"),
    "跟随系统" to Pair("跟隨系統", "System"),
    "深色" to Pair("深色", "Dark"),
    "浅色" to Pair("淺色", "Light"),
    "已复制" to Pair("已複製", "Copied"),
    "整理" to Pair("整理", "Edit"),
    "历史" to Pair("歷史", "History"),
    "设置" to Pair("設定", "Settings"),
    "外观" to Pair("外觀", "Appearance"),
    "选择喜欢的颜色和显示方式" to Pair("選擇喜歡的顏色和顯示方式", "Choose your colors and display mode"),
    "主题颜色" to Pair("主題顏色", "Theme color"),
    "紫色" to Pair("紫色", "Purple"),
    "蓝色" to Pair("藍色", "Blue"),
    "绿色" to Pair("綠色", "Green"),
    "橙色" to Pair("橙色", "Orange"),
    "红色" to Pair("紅色", "Red"),
    "粉色" to Pair("粉色", "Pink"),
    "青色" to Pair("青色", "Teal"),
    "靛色" to Pair("靛色", "Indigo"),
    "棕色" to Pair("棕色", "Brown"),
    "跟随系统颜色" to Pair("跟隨系統顏色", "Use system colors"),
    "已选" to Pair("已選", "Selected"),
    "系统颜色" to Pair("系統顏色", "System colors"),
    "显示模式" to Pair("顯示模式", "Display mode"),
    "整理模型" to Pair("整理模型", "Editing model"),
    "需要重新配置" to Pair("需要重新設定", "Setup required"),
    "有未保存的修改" to Pair("有未儲存的變更", "Unsaved changes"),
    "配置 API 密钥和模型，确认后发送选文" to Pair("設定 API 金鑰和模型，確認後傳送選文", "Set your API key and model. Confirm to send selected text."),
    "历史备份" to Pair("歷史備份", "History backup"),
    "导入或导出历史记录和收藏" to Pair("匯入或匯出歷史紀錄和收藏", "Import or export history and favorites"),
    "项目仓库" to Pair("專案儲存庫", "Project repository"),
    "返回设置" to Pair("返回設定", "Back to settings"),
    "管理连接" to Pair("管理連線", "Manage"),
    "无法读取连接配置。重置后需要重新填写密钥，历史记录会保留。" to Pair("無法讀取連線設定。重設後需要重新輸入金鑰，歷史紀錄會保留。", "Cannot read connections. After resetting, enter your keys again. Your history will be kept."),
    "重置连接" to Pair("重設連線", "Reset connections"),
    "1  连接服务" to Pair("1  連線服務", "1  Connect to a service"),
    "使用服务商提供的地址和密钥" to Pair("使用服務商提供的網址和金鑰", "Use the URL and key from your provider"),
    "服务地址" to Pair("服務網址", "Base URL"),
    "API 密钥" to Pair("API 金鑰", "API key"),
    "2  选择模型" to Pair("2  選擇模型", "2  Choose a model"),
    "从列表选择，或直接填写模型名称" to Pair("從清單選擇，或直接輸入模型名稱", "Pick from the list or enter a model name"),
    "模型名称" to Pair("模型名稱", "Model name"),
    "获取列表" to Pair("取得清單", "Fetch list"),
    "选择模型" to Pair("選擇模型", "Choose model"),
    "尚未保存" to Pair("尚未儲存", "Unsaved"),
    "测试连接" to Pair("測試連線", "Test"),
    "保存并使用" to Pair("儲存並使用", "Save & use"),
    "测试为可选操作，可能产生少量费用。" to Pair("測試為選用操作，可能產生少量費用。", "Testing is optional and may incur a small charge."),
    "高级设置" to Pair("進階設定", "Advanced settings"),
    "通常无需修改" to Pair("通常無需修改", "Usually no changes are needed"),
    "展开或收起" to Pair("展開或收合", "Expand or collapse"),
    "保留原意的措辞偏好（可选）" to Pair("保留原意的措辭偏好（選填）", "Wording preferences that preserve meaning (optional)"),
    "附加 JSON 字段" to Pair("附加 JSON 欄位", "Extra JSON fields"),
    "结构化输出" to Pair("結構化輸出", "Structured output"),
    "自动" to Pair("自動", "Auto"),
    "提示词" to Pair("提示詞", "Prompt"),
    "使用中" to Pair("使用中", "Active"),
    "＋ 新增连接" to Pair("＋ 新增連線", "＋ Add connection"),
    "连接名称" to Pair("連線名稱", "Connection name"),
    "清除密钥" to Pair("清除金鑰", "Clear key"),
    "删除连接" to Pair("刪除連線", "Delete connection"),
    "返回配置" to Pair("返回設定", "Back to setup"),
    "清除密钥？" to Pair("清除金鑰？", "Clear key?"),
    "此连接需要重新填写密钥才能使用。" to Pair("此連線需要重新輸入金鑰才能使用。", "Enter the key again to use this connection."),
    "清除" to Pair("清除", "Clear"),
    "刷新列表" to Pair("重新整理清單", "Refresh list"),
    "关闭" to Pair("關閉", "Close"),
    "删除此连接？" to Pair("刪除此連線？", "Delete connection?"),
    "已保存的密钥和模型设置将一起删除。" to Pair("已儲存的金鑰和模型設定將一併刪除。", "The saved key and model settings will also be deleted."),
    "删除" to Pair("刪除", "Delete"),
    "清除所有连接配置？" to Pair("清除所有連線設定？", "Reset all connections?"),
    "操作无法撤销。" to Pair("操作無法復原。", "This cannot be undone."),
    "重置" to Pair("重設", "Reset"),
    "放弃未保存的修改？" to Pair("放棄未儲存的變更？", "Discard unsaved changes?"),
    "切换配置将丢弃当前编辑。" to Pair("切換設定將捨棄目前的編輯。", "Switching connections will discard your edits."),
    "切换" to Pair("切換", "Switch"),
    "导出历史" to Pair("匯出歷史", "Export history"),
    "保存全部历史、整理版本和收藏，不含密钥" to Pair("儲存全部歷史、整理版本和收藏，不含金鑰", "Save history, all revisions and favorites without API keys"),
    "导出的 JSON 文件为明文，请妥善保管。" to Pair("匯出的 JSON 檔案為明文，請妥善保管。", "The JSON file is unencrypted. Store it securely."),
    "导出" to Pair("匯出", "Export"),
    "导入历史" to Pair("匯入歷史", "Import history"),
    "从 JSON 备份中追加记录" to Pair("從 JSON 備份中新增紀錄", "Add entries from a JSON backup"),
    "不会覆盖已有记录。重复导入会生成副本。" to Pair("不會覆寫現有紀錄。重複匯入會產生副本。", "Existing entries are kept. Importing again creates duplicates."),
    "导入" to Pair("匯入", "Import"),
    "复制原始回复" to Pair("複製原始回覆", "Copy raw response"),
    "中止" to Pair("中止", "Stop"),
    "重试" to Pair("重試", "Retry"),
    "输入要整理的文字" to Pair("輸入要整理的文字", "Text to edit"),
    "写下或粘贴多段文字…" to Pair("寫下或貼上多段文字…", "Type or paste paragraphs…"),
    "确定" to Pair("確定", "OK"),
    "选择要整理的文字" to Pair("選擇要整理的文字", "Select text to edit"),
    "先横划再跨行，竖滑浏览。不选则整理全文" to Pair("先橫劃再跨行，直滑瀏覽。不選則整理全文", "Swipe sideways to select across lines, or vertically to scroll. Leave unselected to edit all."),
    "横划后可上下跨行，点按高亮字可取消" to Pair("橫劃後可上下跨行，點按反白文字可取消", "Swipe sideways, then up or down. Tap highlighted text to deselect."),
    "清空" to Pair("清空", "Clear"),
    "撤销" to Pair("復原", "Undo"),
    "完成" to Pair("完成", "Done"),
    "复制" to Pair("複製", "Copy"),
    "继续" to Pair("繼續", "Continue"),
    "返回历史" to Pair("返回歷史", "Back to history"),
    "段落收藏" to Pair("段落收藏", "Favorites"),
    "你的段落收藏" to Pair("你的段落收藏", "Your favorites"),
    "已保存 %d 条整理结果" to Pair("已儲存 %d 條整理結果", "Saved edits: %d"),
    "还没有收藏" to Pair("還沒有收藏", "No favorites yet"),
    "这里还没有记录" to Pair("這裡還沒有紀錄", "No history yet"),
    "在记录详情右上角点亮爱心即可收藏" to Pair("在紀錄詳情右上角點選愛心即可收藏", "Open an entry and tap the heart at the top right"),
    "完成一次整理，结果就会出现在这里" to Pair("完成一次整理，結果就會出現在這裡", "Your finished edits will appear here"),
    "时间未记录" to Pair("時間未記錄", "Time unavailable"),
    "返回" to Pair("返回", "Back"),
    "记录详情" to Pair("紀錄詳情", "Entry details"),
    "取消收藏" to Pair("取消收藏", "Remove from favorites"),
    "收藏" to Pair("收藏", "Add to favorites"),
    "删除记录" to Pair("刪除紀錄", "Delete entry"),
    "原始文字" to Pair("原始文字", "Original text"),
    "保存的结果" to Pair("儲存的結果", "Saved result"),
    "整理结果" to Pair("整理結果", "Edited text"),
    "第 %d 次选文" to Pair("第 %d 次選文", "Selection %d"),
    "第 %d 次整理结果" to Pair("第 %d 次整理結果", "Edit %d"),
    "继续编辑？" to Pair("繼續編輯？", "Continue editing?"),
    "将用这条记录的最新结果替换当前草稿。" to Pair("將用這筆紀錄的最新結果取代目前的草稿。", "The latest version of this entry will replace your draft."),
    "删除记录？" to Pair("刪除紀錄？", "Delete entry?"),
    "将同时删除所有版本。若正在编辑此记录，当前草稿也会清除。" to Pair("將一併刪除所有版本。若正在編輯此紀錄，目前的草稿也會清除。", "All versions will be deleted. If you are editing this entry, your draft will also be cleared."),
    "取消" to Pair("取消", "Cancel"),
    "请填写有效的 HTTPS 基础地址，不含账号、查询参数或锚点" to Pair("請輸入有效的 HTTPS 基礎網址，不含帳號、查詢參數或錨點", "Enter a valid HTTPS base URL without credentials, a query or a fragment"),
    "附加字段须为 JSON 对象" to Pair("附加欄位須為 JSON 物件", "Extra fields must be a JSON object"),
    "附加字段不能覆盖 model、messages 或 stream" to Pair("附加欄位不能覆寫 model、messages 或 stream", "Extra fields cannot override model, messages or stream"),
    "请填写有效密钥" to Pair("請輸入有效金鑰", "Enter a valid key"),
    "请填写模型名称" to Pair("請輸入模型名稱", "Enter a model name"),
    "请检查模型及请求参数" to Pair("請檢查模型及請求參數", "Check the model and request parameters"),
    "请检查 API 密钥" to Pair("請檢查 API 金鑰", "Check your API key"),
    "请检查账户余额或计费状态" to Pair("請檢查帳戶餘額或計費狀態", "Check your balance or billing status"),
    "请检查模型访问权限" to Pair("請檢查模型存取權限", "Check model access permissions"),
    "请检查接口地址或模型名称" to Pair("請檢查介面網址或模型名稱", "Check the endpoint or model name"),
    "请求过于频繁或额度不足，请稍后重试" to Pair("請求過於頻繁或額度不足，請稍後再試", "Rate limit or quota exceeded. Try again later."),
    "服务暂不可用，请稍后重试" to Pair("服務暫時無法使用，請稍後再試", "Service unavailable. Try again later."),
    "请求失败，请检查服务配置" to Pair("請求失敗，請檢查服務設定", "Request failed. Check service settings."),
    "请求失败" to Pair("請求失敗", "Request failed"),
    "请求超时，输入已保留" to Pair("請求逾時，已保留輸入內容", "Request timed out. Your input was kept."),
    "连接中断，请检查网络和服务地址" to Pair("連線中斷，請檢查網路和服務網址", "Connection lost. Check your network and service URL."),
    "接口返回异常，请检查模型和服务配置" to Pair("介面回傳異常，請檢查模型和服務設定", "Unexpected response. Check your model and service settings."),
    "读取草稿或迁移历史失败。原始记录已保留，请检查可用空间后重试。" to Pair("讀取草稿或移轉歷史失敗。原始紀錄已保留，請檢查可用空間後重試。", "Could not load your draft or migrate history. Original entries are safe. Check available storage and retry."),
    "未能保存或读取数据，请检查文件格式、权限和可用空间" to Pair("未能儲存或讀取資料，請檢查檔案格式、權限和可用空間", "Could not save or read data. Check file format, permissions and available storage."),
    "已中止，原文已保留" to Pair("已中止，原文已保留", "Stopped. Original text kept."),
    "草稿保存失败，请检查可用空间" to Pair("草稿儲存失敗，請檢查可用空間", "Could not save draft. Check available storage."),
    "请先在设置中保存 API 配置" to Pair("請先在設定中儲存 API 設定", "Save your API configuration in Settings first"),
    "已导入 %s 条记录" to Pair("已匯入 %s 筆紀錄", "Entries imported: %s"),
    "已导出 %s 条记录" to Pair("已匯出 %s 筆紀錄", "Entries exported: %s"),
    "已保存" to Pair("已儲存", "Saved"),
    "请填写配置名称" to Pair("請填寫設定名稱", "Enter a connection name"),
    "未找到可选模型，请手动输入模型名称" to Pair("找不到可選模型，請手動輸入模型名稱", "No models found. Enter the model name manually."),
    "模型未返回内容" to Pair("模型未回傳內容", "The model returned no content"),
    "连接成功" to Pair("連線成功", "Connected"),
    "语言" to Pair("語言", "Language"),
    "模型输出被截断" to Pair("模型輸出遭截斷", "Model output was truncated"),
    "返回的分句格式不正确" to Pair("回傳的分句格式不正確", "Invalid sentence format"),
    "，未覆盖原文。可复制原始回复或重试。" to Pair("，未覆寫原文。可複製原始回覆或重試。", ". Original text kept. Copy the raw response or retry."),
)
