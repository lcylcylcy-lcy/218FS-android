package com.example.data.catalog

import com.example.data.model.DailyQuestDef
import com.example.data.model.GachaPoolDef
import com.example.data.model.HeroDef
import com.example.data.model.SkillDef
import com.example.data.model.XmasMilestoneDef

object GameCatalogs {
    const val DEFAULT_WEBHOOK_URL =
        "https://script.google.com/macros/s/AKfycbzcQNCtDxR2jJiFPlf5c4-A4S3s9C7lvDH9SzHevedY_Bnz8BH48NHz_LOPgvCRXRHl/exec"

    const val XMAS_CALLING_CARD_URL =
        "https://i.postimg.cc/25FQg28F/dong-ri-xue-jing-jie-qing-zi-pai.png"

    val defaultHeroes: List<HeroDef> = listOf(
        HeroDef("pudding", "布丁姊姊", "遠程控場", "https://i.postimg.cc/Rq5zDzP8/IMG-9409.png", null,
            "🍓 草莓大福 · 💤 睡覺 · 💩 丟大便 · 🛑 路牌迴旋鏢", 120, 100, 100, 1.0f,
            "creamShot", listOf("sleepBubble", "throwPoop", "stopSign"),
            listOf("pudding_cream", "pudding_pillow", "pudding_syrup", "pudding_heart")),
        HeroDef("bigSteelGate", "大鋼門", "鈔能力重裝 · 攻速噴射 UR", "https://i.postimg.cc/k4JyMpr0/IMG-9580.png", null,
            "💸 大撒幣 · 🚪 夾緊鋼門 · 🔥 屁股噴火別惹我 · ☢️ 川普核彈", 135, 102, 102, 1.02f,
            "moneyScatter", listOf("steelGateClamp", "buttFlameBoost", "trumpNuke"),
            listOf("bsg_wallet", "bsg_hinge", "bsg_nitro", "bsg_button")),
        HeroDef("naKeYa", "納可芽", "美宣爆破 · 安卓機甲 UR", "https://i.postimg.cc/VLXp65dN/IMG-9589.png", null,
            "🌱 芽芽普攻 · 🐻 狗熊哆嗦毛 · 🎨 憤怒美宣 · 🤖 安卓之力", 132, 102, 104, 1.04f,
            "sproutShot", listOf("shiveringBear", "angryArtDept", "androidPower"),
            listOf("nakeya_fertilizer", "nakeya_fur", "nakeya_palette", "nakeya_chip")),
        HeroDef("aooni", "青鬼", "陰森跳彈 · 雷鳴突刺 UR", "https://i.postimg.cc/Rhmn9Vpj/IMG-9521.png", null,
            "🥚 奶蛋彈射 · 😈 奸笑 · 🦵 打小腿 · 👻 青鬼衝撞", 142, 114, 108, 1.08f,
            "eggBounce", listOf("evilLaugh", "shinSlap", "aooniRush"),
            listOf("aooni_shell", "aooni_gaze", "aooni_step", "aooni_body")),
        HeroDef("bigPartner", "大伙伴", "召喚秩序 · UR", "https://i.postimg.cc/v84cJq77/IMG-9530.png", null,
            "🐾 小夥伴 · ✝️ 大十字 · 📋 風紀股長 · 📘 明天收公民講義", 125, 105, 100, 1.0f,
            "littlePartners", listOf("grandCross", "disciplinePrefect", "civicsHandout"),
            listOf("bp_biscuit", "bp_chalk", "bp_register", "bp_redpen")),
        HeroDef("bear", "熊熊", "熊掌近戰 · 控場支援", "https://i.postimg.cc/qqGv2vt4/IMG-9537.png", null,
            "🐾 熊掌拍擊 · 🧋 你今天喝什麼飲料 · 🛩️ 我知道你家在哪 · 💘 熊熊魅惑", 145, 105, 95, 0.98f,
            "bearPaws", listOf("bearDrink", "bearNavigator", "bearCharm"),
            listOf("bear_hugs", "bear_drinks", "bear_nav", "bear_charm")),
        HeroDef("gloryGod", "榮光滅式神", "終末神域 · 原地破陣 UR", "https://i.postimg.cc/13TYFz3b/IMG-9605.png", null,
            "🌀 迴旋劍氣 · ⚔️ 光劍橫掃 · 🕳️ 黑洞引力炮 · 🌟 榮光開道", 148, 118, 106, 1.06f,
            "glorySpinSlash", listOf("lightBladeSweep", "blackHoleCannon", "gloryRoad"),
            listOf("gg_blade", "gg_prism", "gg_gravity", "gg_banner")),
        HeroDef("mudCat", "泥貓", "終末神域 · 甜美處刑 UR", "https://i.postimg.cc/VkTHtNN8/IMG-9606.png", null,
            "🍫 發射巧克力 · 🍳 好吃魔法 · 🚪 主人我回家了 · 🦑 鞋帶觸手", 146, 120, 109, 1.09f,
            "chocoFinger", listOf("deliciousMagic", "welcomeHomeDoor", "shoelaceTentacles"),
            listOf("mc_cocoa", "mc_pan", "mc_door", "mc_lace")),
        HeroDef("moonYue", "月野莫邪", "幻月星穹 · 雙形態星裁 UR", "https://i.postimg.cc/k5GMj3Bd/IMG-9612.png", null,
            "🌙 星光月牙刃 · 🪄 代替月亮懲罰你 · 🍶 李白撈月 · 🦖 奶龍 cosplay", 142, 117, 106, 1.06f,
            "moonCrescentBlade", listOf("moonPunish", "libaiMoon", "milkDragonCosplay"),
            listOf("my_crescent", "my_scepter", "my_moonwater", "my_dragon")),
        HeroDef("danDing", "蛋定", "深海幻夢 · 🪼水母繪師 UR", "https://i.postimg.cc/SRSCGBZV/IMG-9643.png", null,
            "🪼 霓光水母速寫 · 🐟 琉璃錦魚雙尾 · 🖌️ 透明感手帳筆刷 · 🫧 脆脆拍立得水泡", 152, 118, 108, 1.08f,
            "copypastaBarrage", listOf("uncannySmileField", "ibisSeriousBrush", "threadsPublicRoast"),
            listOf("dd_memo", "dd_smile", "dd_stylus", "dd_threads")),
        HeroDef("sakuraClock", "百變小鐘", "封印櫻庭 · 庫洛魔法 UR", "https://i.postimg.cc/BbXddhpR/IMG-9675.png", null,
            "🪄 鳥頭魔杖揮擊 · 🃏 庫洛牌・元素輪替 · 🔑 隱藏著黑暗力量的鑰匙 · 🦁 守護獸召喚", 156, 122, 108, 1.08f,
            "birdWandSlash", listOf("clowElementCycle", "darknessKeySeal", "keroGuardian"),
            listOf("sc_wand", "sc_cards", "sc_key", "sc_kero")),
        HeroDef("purpleCow", "紫牛仙子", "封印櫻庭 · 熱食星牛 UR", "https://i.postimg.cc/TYFBLMJy/IMG-9683.png", null,
            "🥪 熱食部狂熱投擲 · 🐮 馬英九還我牛 · 👍 腹黑鄙視與大睡一波 · 🦆 好想回家・旱鴨子暴走", 158, 122, 108, 1.08f,
            "hotFoodFrenzy", listOf("returnMyCow", "cynicalNapWave", "duckHomeDash"),
            listOf("pc_toast", "pc_cowbell", "pc_thumbsup", "pc_duckring")),
        HeroDef("xiYuXu", "溪魚許", "塗鴉搖滾 · 狂躁重火 UR", "https://i.postimg.cc/WzmPdFnK/IMG-9808.png", "sprites/xiyuxu.png",
            "🔫 砰砰加特林 · 🎸 重低音貝斯重擊 · 💣 咬咬手雷陷阱 · 🦈 超究極死神飛彈・低音砲", 150, 122, 112, 1.12f,
            "powPowGatling", listOf("bassHeavySmash", "chomperGrenadeTrap", "superMegaBassRocket"),
            listOf("xyx_drum", "xyx_amp", "xyx_spring", "xyx_skate")),
        HeroDef("dongGua", "冬瓜哥哥", "兒童台霸主 · 歡樂暴走 UR", "https://i.postimg.cc/mDsHtSck/IMG-9815.png", "sprites/donggua.png",
            "🎤 MOMO家族大出動 · 🧨 67 革命 · 🚛 垃圾車碾壓 · 💦 尿床", 152, 120, 110, 1.10f,
            "momoFamilyGo", listOf("revolution67", "garbageTruckCrush", "bedwettingFlood"),
            listOf("dg_mic", "dg_fuse", "dg_speaker", "dg_diaper")),
        HeroDef("bigYan", "大皮炎", "超規格後期角色 · 吸血護體", "https://i.postimg.cc/zvc8QQKF/IMG-9581.png", null,
            "⚡ 連鎖激光 · 🎁 回血小禮物 · 🃏 P醜照 · 🌊 孟寶wave", 220, 160, 105, 1.06f,
            "bigYanLaser", listOf("bigYanGift", "bigYanCards", "bigYanWave"),
            listOf("by_laser", "by_gifts", "by_cards", "by_wave"), developerOnly = true)
    )

    val defaultGachaPools: List<GachaPoolDef> = listOf(
        GachaPoolDef("graffitiRock", "🎸 塗鴉搖滾池", "6-5 塗鴉兒童台", "第六章 · 6-5", "chapter", "6-5",
            "graffitiPityCount", 50, "graffitiFateTargetId", "graffitiFatePoints", "xiYuXu",
            listOf("xiYuXu", "dongGua"), "🎸 最新開放：第六章 6-5 通關池・【溪魚許 × 冬瓜哥哥】雙 UR UP"),
        GachaPoolDef("sakuraCourt", "🌸 封印櫻庭池", "5-5 封印櫻庭", "第五章 · 5-5", "chapter", "5-5",
            "sakuraPityCount", 50, "sakuraFateTargetId", "sakuraFatePoints", "sakuraClock",
            listOf("sakuraClock", "purpleCow"), "🌸 第五章 5-5 通關池・【百變小鐘 × 紫牛仙子】雙 UR UP"),
        GachaPoolDef("moonlight", "🌙 幻月星穹池", "4-5 幻月", "第四章 · 4-5", "chapter", "4-5",
            "moonPityCount", 50, "moonFateTargetId", "moonFatePoints", "moonYue",
            listOf("moonYue", "danDing"), "🌙 第四章 4-5 通關池・【月野莫邪 × 蛋定】雙 UR UP"),
        GachaPoolDef("sanctum", "👑 終末神域池", "3-5 神域", "第三章 · 3-5", "chapter", "3-5",
            "sanctumPityCount", 50, "sanctumFateTargetId", "sanctumFatePoints", "gloryGod",
            listOf("gloryGod", "mudCat"), "👑 第三章 3-5 通關池・【榮光滅式神 × 泥貓】雙 UR UP"),
        GachaPoolDef("bear", "✨ 星海精選池", "2-5 星海", "第二章 · 2-5", "chapter", "2-5",
            "bearPityCount", 50, "featuredFateTargetId", "featuredFatePoints", "bear",
            listOf("bear", "bigPartner"), "✨ 第二章 2-5 通關池・【熊熊 × 大伙伴】雙 UR UP"),
        GachaPoolDef("star", "👻 秘境常駐池", "1-5 秘境", "第一章 · 1-5", "chapter", "1-5",
            "pityCount", 50, "fateTargetId", "fatePoints", "aooni",
            listOf("aooni", "naKeYa"), "👻 第一章 1-5 通關池・【青鬼 × 納可芽】雙 UR UP"),
        GachaPoolDef("starter", "🌱 新手角色池", "新手常駐", "新手入學", "starter", null,
            "starterPityCount", 25, "starterFateTargetId", "starterFatePoints", "pudding",
            listOf("pudding", "bigSteelGate"), "🌱 25 抽保底新手池・【布丁姊姊 × 大鋼門】")
    )

    val skills: Map<String, SkillDef> = mapOf(
        // Active hero skills
        "creamShot" to SkillDef("creamShot", "草莓大福連環泡", "🍓", "朝最近敵人連發甜美草莓大福飛彈，LV.MAX 覺醒雙重追蹤！", false, 28f, 0.85f, 5, "#FB7185"),
        "sleepBubble" to SkillDef("sleepBubble", "睡覺領域", "💤", "展開催眠睡覺氣泡結界，震退並減速靠近的怪物。", false, 22f, 2.2f, 5, "#93C5FD"),
        "throwPoop" to SkillDef("throwPoop", "丟大便", "💩", "拋出高拋物線炸彈，落地引起大範圍毒氣爆破！", false, 44f, 1.9f, 5, "#FBBF24"),
        "stopSign" to SkillDef("stopSign", "路牌迴旋鏢", "🛑", "投擲穿透一切的旋轉路牌，去程與回程皆造成切割傷害。", false, 35f, 1.6f, 5, "#F87171"),

        "moneyScatter" to SkillDef("moneyScatter", "大撒幣", "💸", "向四周灑出高速金鈔扇形彈幕，鈔能力壓制全場！", false, 26f, 0.88f, 5, "#FACC15"),
        "steelGateClamp" to SkillDef("steelGateClamp", "夾緊鋼門", "🚪", "召喚雙側重型鋼門夾擊並眩暈範圍敵人。", false, 52f, 2.3f, 5, "#94A3B8"),
        "buttFlameBoost" to SkillDef("buttFlameBoost", "屁股噴火別惹我", "🔥", "噴射灼熱烈焰波紋並短暫提升移動速度。", false, 34f, 1.7f, 5, "#FB923C"),
        "trumpNuke" to SkillDef("trumpNuke", "川普核彈", "☢️", "空降戰術核彈造成毀滅性全場震波爆炸！", false, 78f, 3.2f, 5, "#FDE047"),

        "sproutShot" to SkillDef("sproutShot", "芽芽普攻", "🌱", "高速發射多向翡翠芽苗光彈，穿透小怪防線。", false, 27f, 0.82f, 5, "#34D399"),
        "shiveringBear" to SkillDef("shiveringBear", "狗熊哆嗦毛", "🐻", "抖落大量電靜電熊毛針刺形成護體旋風。", false, 30f, 1.8f, 5, "#A78BFA"),
        "angryArtDept" to SkillDef("angryArtDept", "憤怒美宣", "🎨", "潑灑七彩顏料爆裂區，持續灼燒踩中敵人。", false, 38f, 2.0f, 5, "#F472B6"),
        "androidPower" to SkillDef("androidPower", "安卓之力", "🤖", "召喚機甲軌道雷射縱橫掃射戰場！", false, 64f, 2.7f, 5, "#4ADE80"),

        "eggBounce" to SkillDef("eggBounce", "奶蛋彈射", "🥚", "射出在敵人之間高速彈跳的反彈奶蛋！", false, 32f, 0.9f, 5, "#60A5FA"),
        "evilLaugh" to SkillDef("evilLaugh", "奸笑", "😈", "放出詭異音波震盪波，恐懼減速周圍敵人。", false, 36f, 2.1f, 5, "#C084FC"),
        "shinSlap" to SkillDef("shinSlap", "許光漢打小腿", "🦵", "近距離連續高速掃腿暴擊前方敵陣！", false, 48f, 1.5f, 5, "#38BDF8"),
        "aooniRush" to SkillDef("aooniRush", "青鬼衝撞", "👻", "釋放狂暴青鬼分身衝鋒橫掃路徑所有目標！", false, 66f, 2.6f, 5, "#818CF8"),

        "littlePartners" to SkillDef("littlePartners", "小夥伴", "🐾", "召喚環繞護衛的小夥伴星辰球體撞擊敵人。", false, 26f, 0.95f, 5, "#F472B6"),
        "grandCross" to SkillDef("grandCross", "大十字", "✝️", "十字聖光斬擊四象限，高額貫穿傷害。", false, 44f, 1.9f, 5, "#FDE047"),
        "disciplinePrefect" to SkillDef("disciplinePrefect", "風紀股長小夥伴", "📋", "鎖定高威脅目標開單制裁造成單體重創。", false, 52f, 2.1f, 5, "#FB923C"),
        "civicsHandout" to SkillDef("civicsHandout", "明天收公民講義", "📘", "全場降下密集講義雨覆蓋轟炸！", false, 58f, 2.8f, 5, "#38BDF8"),

        "bearPaws" to SkillDef("bearPaws", "熊掌拍擊", "🐾", "左右交替拍出巨型熊掌氣勁震碎敵群。", false, 36f, 1.0f, 5, "#FBBF24"),
        "bearDrink" to SkillDef("bearDrink", "你今天喝什麼飲料", "🧋", "投出珍珠奶茶炸彈並回復少許生命！", false, 42f, 2.4f, 5, "#F472B6"),
        "bearNavigator" to SkillDef("bearNavigator", "我知道你家在哪", "📍", "導航飛彈自動追蹤場上血量最高敵人。", false, 54f, 2.0f, 5, "#38BDF8"),
        "bearCharm" to SkillDef("bearCharm", "熊熊魅惑", "💘", "粉紅愛心魅惑光波大幅減速並持續造成傷害。", false, 46f, 2.3f, 5, "#FB7185"),

        "glorySpinSlash" to SkillDef("glorySpinSlash", "迴旋劍氣", "🌀", "圍繞自身斬出高速紫金迴旋劍氣環！", false, 34f, 0.9f, 5, "#C084FC"),
        "lightBladeSweep" to SkillDef("lightBladeSweep", "光劍橫掃", "⚔️", "雙段大弧度光劍橫掃前方敵群。", false, 48f, 1.6f, 5, "#FDE047"),
        "blackHoleCannon" to SkillDef("blackHoleCannon", "黑洞引力炮", "🕳️", "發射引力奇點球將敵人吸附後引爆！", false, 68f, 2.7f, 5, "#818CF8"),
        "gloryRoad" to SkillDef("gloryRoad", "榮光開道", "🌟", "六道榮光聖劍齊發貫穿直線敵軍！", false, 72f, 2.9f, 5, "#FACC15"),

        "chocoFinger" to SkillDef("chocoFinger", "發射巧克力", "🍫", "連發可可碎片追蹤彈攻擊最近敵人。", false, 32f, 0.85f, 5, "#F59E0B"),
        "deliciousMagic" to SkillDef("deliciousMagic", "好吃魔法", "🍳", "鑄鐵平底鍋重擊並噴發愛心蛋包飯烈焰。", false, 46f, 1.8f, 5, "#FB7185"),
        "welcomeHomeDoor" to SkillDef("welcomeHomeDoor", "主人我回家了", "🚪", "開啟哥德聖門釋放粉金魔陣掃蕩！", false, 56f, 2.4f, 5, "#E879F9"),
        "shoelaceTentacles" to SkillDef("shoelaceTentacles", "鞋帶觸手", "🪢", "伸出多條纏繞觸手鞭打並束縛周遭目標。", false, 44f, 1.7f, 5, "#FB923C"),

        "moonCrescentBlade" to SkillDef("moonCrescentBlade", "星光月牙刃", "🌙", "發射交錯銀粉月牙刃切割前排敵潮。", false, 34f, 0.86f, 5, "#F472B6"),
        "moonPunish" to SkillDef("moonPunish", "代替月亮懲罰你", "🪄", "粉金星月聖裁光束貫穿螢幕！", false, 62f, 2.3f, 5, "#FDE047"),
        "libaiMoon" to SkillDef("libaiMoon", "李白撈月", "🍶", "銀色醉月酒浪環繞擴散擊退敵群。", false, 48f, 2.0f, 5, "#93C5FD"),
        "milkDragonCosplay" to SkillDef("milkDragonCosplay", "奶龍 cosplay", "🦖", "奶龍跳躍震地造成可愛但致命的衝擊波！", false, 66f, 2.7f, 5, "#FACC15"),

        "copypastaBarrage" to SkillDef("copypastaBarrage", "霓光水母速寫", "🪼", "釋放發光電子水母追蹤電擊附近怪物。", false, 34f, 0.88f, 5, "#22D3EE"),
        "uncannySmileField" to SkillDef("uncannySmileField", "琉璃錦魚雙尾", "🐟", "雙尾琉璃錦魚環繞角色高速游動切裂敵人。", false, 40f, 1.6f, 5, "#FB7185"),
        "ibisSeriousBrush" to SkillDef("ibisSeriousBrush", "透明感手帳筆刷", "🖌️", "電容筆刷揮灑虹彩軌跡封鎖區域！", false, 50f, 2.1f, 5, "#34D399"),
        "threadsPublicRoast" to SkillDef("threadsPublicRoast", "脆脆拍立得水泡", "🫧", "爆裂水泡連環擴散造成大範圍控場！", false, 60f, 2.5f, 5, "#C084FC"),

        "birdWandSlash" to SkillDef("birdWandSlash", "鳥頭魔杖揮擊", "🪄", "魔杖釋放櫻花星輝斬擊扇形範圍。", false, 36f, 0.88f, 5, "#F472B6"),
        "clowElementCycle" to SkillDef("clowElementCycle", "庫洛牌・元素輪替", "🃏", "輪替發射火/風/水三色元素魔法牌！", false, 48f, 1.7f, 5, "#FACC15"),
        "darknessKeySeal" to SkillDef("darknessKeySeal", "隱藏著黑暗力量的鑰匙", "🔑", "展開封印魔法陣對領域內敵人降下天罰。", false, 64f, 2.4f, 5, "#C084FC"),
        "keroGuardian" to SkillDef("keroGuardian", "守護獸・可魯貝洛斯", "🦁", "召喚太陽守護獸噴射烈焰吐息轟炸前方！", false, 70f, 2.8f, 5, "#FB923C"),

        "hotFoodFrenzy" to SkillDef("hotFoodFrenzy", "熱食部狂熱投擲", "🥪", "連續拋出滾燙三明治與熱食炸彈掃射敵群。", false, 35f, 0.85f, 5, "#FBBF24"),
        "returnMyCow" to SkillDef("returnMyCow", "馬英九還我牛", "🐮", "召喚紫光幽靈牛群衝鋒撞飛直線敵人！", false, 56f, 2.1f, 5, "#A78BFA"),
        "cynicalNapWave" to SkillDef("cynicalNapWave", "腹黑鄙視與大睡一波", "👍", "比讚震盪波擊退敵人並恢復少量生命。", false, 44f, 2.3f, 5, "#F472B6"),
        "duckHomeDash" to SkillDef("duckHomeDash", "好想回家・旱鴨子暴走", "🦆", "呼叫鴨鴨暴走大軍四散突襲全場！", false, 62f, 2.6f, 5, "#FDE047"),

        "powPowGatling" to SkillDef("powPowGatling", "砰砰加特林", "🔫", "極高射速塗鴉子彈連射壓制敵群！", false, 22f, 0.45f, 5, "#38BDF8"),
        "bassHeavySmash" to SkillDef("bassHeavySmash", "重低音貝斯重擊", "🎸", "重摔電貝斯引爆超重低音震波！", false, 52f, 1.8f, 5, "#F472B6"),
        "chomperGrenadeTrap" to SkillDef("chomperGrenadeTrap", "咬咬手雷陷阱", "💣", "丟出定時咬咬手雷造成連鎖爆破。", false, 58f, 2.2f, 5, "#FB923C"),
        "superMegaBassRocket" to SkillDef("superMegaBassRocket", "超究極死神飛彈・低音砲", "🦈", "發射鯊魚塗鴉巨型飛彈引爆全螢幕重擊！", false, 84f, 3.0f, 5, "#22D3EE"),

        "momoFamilyGo" to SkillDef("momoFamilyGo", "MOMO家族大出動", "🎤", "揮舞黃金麥克風召喚歡樂星光音浪連擊！", false, 34f, 0.86f, 5, "#FB7185"),
        "revolution67" to SkillDef("revolution67", "67 革命", "🧨", "拋出雙手 6-7 節奏爆竹引發連環爆破！", false, 50f, 1.8f, 5, "#FACC15"),
        "garbageTruckCrush" to SkillDef("garbageTruckCrush", "垃圾車碾壓", "🚛", "給愛麗絲響起！召喚巨大垃圾車橫掃戰場！", false, 68f, 2.6f, 5, "#34D399"),
        "bedwettingFlood" to SkillDef("bedwettingFlood", "尿床浪潮", "💦", "席捲全場的黃金洪水衝擊波大幅擊退敵人！", false, 56f, 2.4f, 5, "#60A5FA"),

        "bigYanLaser" to SkillDef("bigYanLaser", "連鎖激光", "⚡", "高壓連鎖電弧在多隻敵人間瞬間跳躍！", false, 48f, 0.75f, 5, "#22D3EE"),
        "bigYanGift" to SkillDef("bigYanGift", "回血小禮物", "🎁", "拋出爆裂聖誕禮盒並固定恢復生命！", false, 54f, 2.0f, 5, "#34D399"),
        "bigYanCards" to SkillDef("bigYanCards", "P醜照", "🃏", "漫天飛舞 P 醜照小卡對全向敵人切割。", false, 50f, 1.6f, 5, "#F472B6"),
        "bigYanWave" to SkillDef("bigYanWave", "孟寶wave", "🌊", "超規格海潮蛋糕衝擊波席捲全場！", false, 88f, 2.7f, 5, "#FACC15"),

        // Universal & hero passives
        "bonus_feast" to SkillDef("bonus_feast", "豪華聖代大餐", "🍰", "每級 +15% 最大生命並立即回復 20% 生命。", true),
        "bonus_treasury" to SkillDef("bonus_treasury", "218 家族寶藏袋", "💰", "每級 +22% 拾取範圍與 +12% 全傷害。", true),
        "pudding_cream" to SkillDef("pudding_cream", "頂級北海道鮮奶油", "🥛", "每級 +12% 全武器傷害。", true),
        "pudding_pillow" to SkillDef("pudding_pillow", "蓬鬆雲朵抱枕", "🧸", "每級 +12% 最大生命值。", true),
        "pudding_syrup" to SkillDef("pudding_syrup", "彩虹聖代糖漿", "🍧", "每級縮短 7% 技能冷卻。", true),
        "pudding_heart" to SkillDef("pudding_heart", "焦糖布丁護心", "🍮", "每級 +8% 移動速度與拾取範圍。", true)
    )

    val dailyQuestPool: List<DailyQuestDef> = listOf(
        DailyQuestDef("q_kills_150", "屍潮清道夫", "在戰鬥中累計擊倒 150 隻敵人", "kills", 150, 1, 80),
        DailyQuestDef("q_kills_400", "無雙割草大師", "在戰鬥中累計擊倒 400 隻敵人", "kills", 400, 2, 150),
        DailyQuestDef("q_kills_800", "秘境清場行動", "在戰鬥中累計擊倒 800 隻敵人", "kills", 800, 3, 260),
        DailyQuestDef("q_crates_3", "木箱破壞狂", "擊碎 3 個地圖隨機刷新的補給木箱", "crates", 3, 1, 60),
        DailyQuestDef("q_crates_8", "尋寶獵人", "累計擊碎 8 個補給木箱", "crates", 8, 2, 140),
        DailyQuestDef("q_clear_1", "秘境制霸者", "成功通關任意 1 道關卡（擊敗關底 Boss）", "clears", 1, 2, 120),
        DailyQuestDef("q_clear_3", "遠征常勝軍", "累計成功通關 3 道關卡", "clears", 3, 3, 280),
        DailyQuestDef("q_survive_180", "生存專家", "累計在秘境中存活滿 3 分鐘（180 秒）", "survive", 180, 1, 90),
        DailyQuestDef("q_survive_600", "長夜遠征者", "累計在秘境中存活滿 10 分鐘（600 秒）", "survive", 600, 2, 240),
        DailyQuestDef("q_awaken_1", "終極奧義覺醒", "將任意主動招式覺醒至 LV.MAX", "awakens", 1, 2, 150),
        DailyQuestDef("q_coins_200", "黃金大富翁", "在戰鬥中累計獲得 200 金幣", "coinsEarned", 200, 1, 100),
        DailyQuestDef("q_coins_800", "金庫搬運隊", "在戰鬥中累計獲得 800 金幣", "coinsEarned", 800, 2, 260)
    )

    val xmasMilestones: List<XmasMilestoneDef> = listOf(
        XmasMilestoneDef(40, "frame_xmas_frost", "⛄", "聖誕限定頭像框", "雪花雪人框",
            "立體聖誕帽小雪人、冬青漿果與結晶雪花環繞的專屬個人頭像框（永久保留）。"),
        XmasMilestoneDef(100, "title_bing", "🏷️", "限定稱號「冰冰冰冰蹦」", "冰冰冰冰蹦",
            "於個人檔案與大廳閃耀的 2026 聖誕限定稱號（永久保留）。"),
        XmasMilestoneDef(160, "card_xmas_snow", "🪪", "聖誕限定名片", "聖誕限定名片",
            "冬日雪景節慶自拍插畫專屬個人名片背景（永久保留）。"),
        XmasMilestoneDef(220, "collectible_50_mice", "🐭", "收藏品「50奶鼠」", "50 奶鼠",
            "實際立即發放 50 張遊戲內抽獎券（50 奶鼠）並永久收錄迷你雪人紀念章！"),
        XmasMilestoneDef(300, "gear_elsa_beiruta", "❄️", "SSR「Elsa 的貝如塔」", "Elsa 貝如塔",
            "2026 聖誕限定頭飾 SSR 裝備！附帶命中 10% 觸發冰緩/凍結領域（永久保留）。"),
        XmasMilestoneDef(400, "badge_snowman_master", "🎖️", "傳奇雪人宗師徽章", "雪人宗師",
            "解鎖 40 雪特「聖誕補給箱」無限兌換資格（可重複開出金幣與奶鼠）！")
    )

    fun getSkillDef(id: String): SkillDef =
        skills[id] ?: SkillDef(
            id = id,
            name = id.replace('_', ' '),
            icon = if (id.contains("_")) "✨" else "⚡",
            desc = if (id.contains("_")) "強化角色核心屬性與戰鬥效能。" else "對周遭敵人發動強力攻擊。",
            isPassive = id.contains("_")
        )
}
