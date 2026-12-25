package cn.subtrack.app;

import java.util.Locale;

/** Resolve only known services. Explicit badges always win, including on restored plans. */
final class BrandIcons {
    private BrandIcons() {}

    static int resolve(String name, String badge) {
        if (!badge.isEmpty()) return 0;
        switch (name.trim().toLowerCase(Locale.ROOT).replace(" ", "")) {
            case "哔哩哔哩": case "bilibili": case "b站": case "哔哩哔哩大会员": return R.drawable.brand_bili;
            case "腾讯视频": case "腾讯视频vip": return R.drawable.brand_tencent;
            case "爱奇艺": return R.drawable.brand_iqiyi;
            case "优酷": return R.drawable.brand_youku;
            case "netflix": return R.drawable.brand_netflix;
            case "网易云音乐": case "网易云": case "网易云音乐黑胶vip": return R.drawable.brand_netease;
            case "qq音乐": return R.drawable.brand_qqmusic;
            case "spotify": return R.drawable.brand_spotify;
            case "applemusic": case "苹果音乐": return R.drawable.brand_applemusic;
            case "chatgpt": return R.drawable.brand_chatgpt;
            case "claude": return R.drawable.brand_claude;
            case "gemini": return R.drawable.brand_gemini;
            case "midjourney": return R.drawable.brand_midjourney;
            case "百度网盘": case "百度云": return R.drawable.brand_baidu;
            case "夸克网盘": case "夸克": return R.drawable.brand_quark;
            case "icloud+": case "icloud": return R.drawable.brand_icloud;
            case "onedrive": return R.drawable.brand_onedrive;
            case "xboxgamepass": case "xgp": case "xbox": return R.drawable.brand_xbox;
            case "psplus": case "ps+": case "playstationplus": return R.drawable.brand_playstation;
            case "原神月卡": case "原神": return R.drawable.brand_genshin;
            case "明日方舟月卡": case "明日方舟": return R.drawable.brand_arknights;
            case "京东plus": case "京东": case "京东plus会员": return R.drawable.brand_jd;
            case "淘宝88vip": case "淘宝": case "88vip": return R.drawable.brand_taobao;
            case "美团会员": case "美团": return R.drawable.brand_meituan;
            case "wps": case "wpsoffice": return R.drawable.brand_wps;
            case "microsoft365": case "office365": case "微软365": return R.drawable.brand_microsoft;
            case "adobecreativecloud": case "adobecc": return R.drawable.brand_adobe;
            default: return 0;
        }
    }
}
