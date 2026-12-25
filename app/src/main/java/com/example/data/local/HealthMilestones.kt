package com.example.data.local

data class HealthMilestone(
    val id: String,
    val durationSeconds: Long,
    val labelEn: String,
    val labelBn: String,
    val titleEn: String,
    val titleBn: String,
    val summaryEn: String,
    val summaryBn: String,
    val detailEn: String,
    val detailBn: String
)

object HealthMilestones {
    val all: List<HealthMilestone> = listOf(
        HealthMilestone(
            id = "m20m",
            durationSeconds = 20L * 60L,
            labelEn = "20 minutes",
            labelBn = "২০ মিনিট",
            titleEn = "Heart Rate Normalizes",
            titleBn = "হৃদস্পন্দন স্বাভাবিক হয়",
            summaryEn = "Heart rate and blood pressure begin to drop toward healthier levels.",
            summaryBn = "হৃদস্পন্দন ও রক্তচাপ স্বাভাবিকের দিকে নামতে শুরু করে।",
            detailEn = "Within just twenty minutes after your last cigarette, nicotine stimulation eases off. Your pulse steadies, blood vessels relax slightly, and peripheral warmth begins returning to your hands and feet.",
            detailBn = "শেষ সিগারেটের মাত্র ২০ মিনিটের মধ্যে নিকোটিনের উদ্দীপনা কমতে থাকে। নাড়ির গতি স্থির হয় এবং হাত-পায়ের রক্তনালী কিছুটা শিথিল হয়।"
        ),
        HealthMilestone(
            id = "m8h",
            durationSeconds = 8L * 3600L,
            labelEn = "8 hours",
            labelBn = "৮ ঘণ্টা",
            titleEn = "Oxygen Levels Rise",
            titleBn = "রক্তে অক্সিজেন বাড়ে",
            summaryEn = "Carbon monoxide levels drop by half; blood oxygen climbs back up.",
            summaryBn = "কার্বন মনোক্সাইড অর্ধেকে নামে এবং রক্তে অক্সিজেন বৃদ্ধি পায়।",
            detailEn = "Carbon monoxide from smoke displaces oxygen on red blood cells. Eight hours smoke-free allows oxygen saturation to approach normal, helping muscles and your brain feel clearer.",
            detailBn = "ধোঁয়ার কার্বন মনোক্সাইড রক্তে অক্সিজেনের জায়গা দখল করে। ৮ ঘণ্টা ধূমপানমুক্ত থাকলে অক্সিজেন স্বাভাবিকের কাছাকাছি ফিরে আসে।"
        ),
        HealthMilestone(
            id = "m24h",
            durationSeconds = 24L * 3600L,
            labelEn = "24 hours",
            labelBn = "২৪ ঘণ্টা",
            titleEn = "Heart Risk Begins Declining",
            titleBn = "হৃদরোগের ঝুঁকি কমতে শুরু করে",
            summaryEn = "A full smoke-free day lowers acute strain on your cardiovascular system.",
            summaryBn = "পুরো একদিন ধূমপানমুক্ত থাকলে হৃদযন্ত্রের ওপর চাপ কমে।",
            detailEn = "After one complete day, your blood carries more oxygen and less carbon monoxide, and blood clotting tendencies ease slightly — reducing acute heart attack risk.",
            detailBn = "একদিন পূর্ণ হলে রক্তে অক্সিজেন বাড়ে এবং রক্ত জমাট বাঁধার প্রবণতা কিছুটা কমে, ফলে হার্ট অ্যাটাকের তাৎক্ষণিক ঝুঁকি হ্রাস পায়।"
        ),
        HealthMilestone(
            id = "m48h",
            durationSeconds = 48L * 3600L,
            labelEn = "48 hours",
            labelBn = "৪৮ ঘণ্টা",
            titleEn = "Taste & Smell Awaken",
            titleBn = "স্বাদ ও ঘ্রাণ ফিরে আসে",
            summaryEn = "Damaged nerve endings start regrowing; food and cha taste richer.",
            summaryBn = "ক্ষতিগ্রস্ত স্নায়ুপ্রান্ত সেরে ওঠে; খাবার ও চায়ের স্বাদ আরও ভালো লাগে।",
            detailEn = "Smoke dulls olfactory and taste receptors. By day two, nicotine is largely cleared from your bloodstream and nerve endings begin repairing themselves, bringing back subtle aromas.",
            detailBn = "দুই দিনের মধ্যে রক্ত থেকে নিকোটিন প্রায় পরিষ্কার হয়ে যায় এবং স্বাদ ও ঘ্রাণের স্নায়ুগুলো নতুন করে কাজ করতে শুরু করে।"
        ),
        HealthMilestone(
            id = "m72h",
            durationSeconds = 72L * 3600L,
            labelEn = "72 hours",
            labelBn = "৭২ ঘণ্টা",
            titleEn = "Airways Relax",
            titleBn = "শ্বাসনালী শিথিল হয়",
            summaryEn = "Bronchial tubes relax and breathing feels noticeably easier.",
            summaryBn = "শ্বাসনালী প্রসারিত হয় এবং শ্বাস নিতে স্পষ্টভাবে আরাম লাগে।",
            detailEn = "Day three is typically when physical withdrawal peaks — and when lung capacity begins opening up. Bronchial tubes loosen, making deep breaths feel cooler and fuller.",
            detailBn = "তৃতীয় দিনে শারীরিক টান সর্বোচ্চ হলেও ফুসফুসের শ্বাসনালী খুলে যায় এবং গভীর শ্বাস নিতে অনেক হালকা লাগে।"
        ),
        HealthMilestone(
            id = "m2w",
            durationSeconds = 14L * 24L * 3600L,
            labelEn = "2 weeks",
            labelBn = "২ সপ্তাহ",
            titleEn = "Circulation Improves",
            titleBn = "রক্ত সঞ্চালন উন্নত হয়",
            summaryEn = "Circulation and lung function noticeably strengthen during walks and stairs.",
            summaryBn = "হাঁটা ও সিঁড়ি ওঠার সময় রক্ত সঞ্চালন ও ফুসফুসের কার্যক্ষমতা বাড়ে।",
            detailEn = "Within two weeks to three months, blood flows more smoothly through smaller vessels and lung efficiency increases. Cravings usually shift from constant to brief occasional thoughts.",
            detailBn = "দুই সপ্তাহের পর থেকে ক্ষুদ্র রক্তনালীতে রক্ত চলাচল ভালো হয় এবং হাঁটার দম বেড়ে যায়।"
        ),
        HealthMilestone(
            id = "m1m",
            durationSeconds = 30L * 24L * 3600L,
            labelEn = "1 month",
            labelBn = "১ মাস",
            titleEn = "Cilia Reactivate",
            titleBn = "ফুসফুস পরিষ্কার হওয়া শুরু",
            summaryEn = "Coughing and shortness of breath decrease as cilia clear trapped residue.",
            summaryBn = "কাশি ও শ্বাসকষ্ট কমে এবং ফুসফুসের সিলিয়া জমে থাকা ময়লা পরিষ্কার করে।",
            detailEn = "Tiny hair-like structures (cilia) lining your airways regain normal sweeping motion. They gradually move mucus and debris upward, reducing long-term infection risk.",
            detailBn = "শ্বাসনালীর সূক্ষ্ম সিলিয়াগুলো আবার স্বাভাবিক গতি ফিরে পায় এবং ফুসফুস থেকে কফ ও ময়লা পরিষ্কার করতে থাকে।"
        ),
        HealthMilestone(
            id = "m3m",
            durationSeconds = 90L * 24L * 3600L,
            labelEn = "3 months",
            labelBn = "৩ মাস",
            titleEn = "Stamina & Lung Boost",
            titleBn = "দম ও শক্তি অনেক বাড়ে",
            summaryEn = "Significant boost in stamina, oxygen delivery, and steady daily energy.",
            summaryBn = "শারীরিক সক্ষমতা, অক্সিজেন গ্রহণ ও প্রতিদিনের শক্তিতে বড় উন্নতি আসে।",
            detailEn = "By three months, lung function can improve notably, exercise recovery feels faster, and your body's natural stress regulation no longer relies on nicotine cycles.",
            detailBn = "তিন মাসে ফুসফুসের দক্ষতা অনেক বাড়ে এবং শরীর আর নিকোটিনের ওপর নির্ভর করে না।"
        ),
        HealthMilestone(
            id = "m1y",
            durationSeconds = 365L * 24L * 3600L,
            labelEn = "1 year",
            labelBn = "১ বছর",
            titleEn = "Heart Disease Risk Halved",
            titleBn = "হৃদরোগের ঝুঁকি প্রায় অর্ধেক",
            summaryEn = "Excess risk of coronary heart disease drops roughly by half.",
            summaryBn = "করোনারি হৃদরোগের বাড়তি ঝুঁকি প্রায় অর্ধেকে নেমে আসে।",
            detailEn = "One full smoke-free year is a transformative medical milestone. Your arteries are calmer, lung tissue has recovered markedly, and you have likely saved tens of thousands of taka.",
            detailBn = "এক বছর ধূমপানমুক্ত থাকা একটি অসাধারণ মাইলফলক। রক্তনালী সুস্থ থাকে এবং আপনি ইতোমধ্যেই বহু হাজার টাকা সঞ্চয় করেছেন।"
        )
    )
}
