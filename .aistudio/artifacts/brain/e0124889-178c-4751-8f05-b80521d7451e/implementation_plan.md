# SYNVORIX: YouTube SEO & Ranking Optimizer (Technical Plan)

यह प्लान **AI Music Empire** के अंदर नया **"YouTube SEO & Ranking Optimizer"** मॉड्यूल जोड़ने के लिए है, जो लाइव कीवर्ड रिसर्च, हाई-CTR टाइटल/टैग्स, आकर्षक बड़े टेक्स्ट वाला थंबनेल ऑप्टिमाइजेशन, और बेस्ट टाइम शेड्यूल/अपलोड को पूरी तरह बैकग्राउंड में बिना किसी अनिवार्य लॉगिन के चलाएगा।

## User Review & Critical Decisions

> [!IMPORTANT]
> **No Fake Success (असली तकनीकी कार्यप्रणाली):**
> - **Best Time पर Auto Upload कैसे काम करेगा?**
>   1. **YouTube OAuth Token जुड़ा होने पर (सबसे भरोसेमंद):** ऐप तुरंत YouTube Data API v3 (`videos.insert`) से वीडियो को `private` स्टेटस और **`publishAt` (ISO-8601 UTC)** के साथ अपलोड कर देगा—ताकि **YouTube खुद** चुने हुए बेस्ट दिन और समय पर वीडियो को पब्लिक कर दे (भले ही बाद में फोन बंद हो या नेट न हो)।
>   2. **OAuth Token न होने पर:** कोई नकली "Scheduled" धोखा नहीं दिया जाएगा; शेड्यूल **Room DB** में लोकल सेव होगा और Android **`AlarmManager` + Notification** ठीक उसी बेस्ट दिन/समय पर यूजर को अलर्ट देगा (`"बेस्ट अपलोड टाइम आ गया! अपलोड के लिए Key डालें"`).
> - **बड़े और साफ टेक्स्ट वाला Thumbnail कैसे बनेगा?** AI इमेज मॉडल अक्सर हिंदी/अंग्रेजी टेक्स्ट की स्पेलिंग बिगाड़ देते हैं। इसलिए हम **2-स्टेज पाइपलाइन** अपनाएंगे: पहले Gemini इमेज मॉडल चमकीले रंग और आकर्षक चेहरे/सीन का बैकग्राउंड बनाएगा, फिर Android `Canvas` उस पर एकदम साफ, मोटा, 3D-आउटलाइन वाला **बड़ा हिंदी/हिंग्लिश टेक्स्ट** और हाई-कंट्रास्ट लेयर जोड़ेगा।

- **Zero Mandatory Login & Offline Persistence:** ऐप खुलते ही सीधे Command Center खुलेगा; सभी SEO रिपोर्ट्स, कीवर्ड सेट्स, ऑप्टिमाइज़्ड थंबनेल और शेड्यूल **Room Database** में लोकल सेव रहेंगे।
- **100% Royalty-Free Guarantee:** SEO प्लान से नया गाना बनाने पर केवल ऑन-डिवाइस DSP बीट और AI जनरेटेड आवाज़ इस्तेमाल होगी।

## 1. Overview & Core Concept

- **1. Live Keyword Research (`Love`, `Sad`, `DJ`, `Bhakti`, `Punjabi`, `Bhojpuri`):**
  - चुनी गई कैटेगरी के लिए YouTube की असली पब्लिक Autocomplete/Suggest API + Google Search Grounding (और Vault में YouTube API Key होने पर `YouTube search.list`) से ट्रेंडिंग कीवर्ड्स निकालना।
  - हर कीवर्ड के साथ **Search Demand** और **Competition Level (Low / Medium / High)** स्कोर दिखाना।
- **2. High-CTR Title, Description & Ranking Tags:**
  - AI 3 अलग-अलग **High-CTR Title** विकल्प (इमोशन + कीवर्ड के साथ), सर्च-अनुकूल **Description**, और **15 Ranking Tags** बनाएगा।
  - यूजर 1-टैप में इसे किसी भी सेव किए गए गाने (Simple या DJ Remix MP4) पर लागू कर सकेगा या सीधे नया गाना बना सकेगा।
- **3. Thumbnail Optimization (चमकीले रंग + बड़ा टेक्स्ट + आकर्षक चेहरा):**
  - 16:9 हाई-CTR इमेज जनरेशन + कस्टमाइज़ करने योग्य बड़ा हेडलाइन टेक्स्ट (जैसे `"SUPERHIT DJ 🔥"`, `"दिल टूटा 💔"`, `"भक्ति स्पेशल 🙏"`), वाइब्रेंट नियॉन बॉर्डर और पिल बैज।
  - नए ऑप्टिमाइज़्ड थंबनेल के साथ मौजूद `.mp4` वीडियो को 1-क्लिक में दोबारा रेंडर करने का विकल्प भी रहेगा।
- **4. Best Day & Best Time Auto-Upload / Schedule:**
  - कैटेगरी के हिसाब से AI ऑडियंस पीक टाइम का चुनाव (जैसे Bhakti के लिए सुबह 6:30–8:00 AM, Party/DJ/Punjabi के लिए शुक्रवार/शनिवार शाम 6:30–8:30 PM, Sad/Love के लिए रात 8:30–10:30 PM)।

## 2. User Experience & Visual Design

- **Music Studio के अंदर नया `SEO Rank` टैब:**
  - म्यूजिक हब के टॉप बार में 4 साफ सब-टैब होंगे: **`Create & Remix`** | **`Link Analysis`** | **`SEO Rank`** | **`Studio`** — बॉटम नेविगेशन बिना भीड़ के साफ रहेगा।
- **SEO & Ranking Optimizer फ्लो:**
  1. **कैटेगरी और कीवर्ड खोज:** ऊपर 6 मुख्य कैटेगरी चिप्स (`Love`, `Sad`, `DJ`, `Bhakti`, `Punjabi`, `Bhojpuri`) + वैकल्पिक विषय इनपुट + **"Research Trending Keywords"** बटन।
  2. **CTR & Tags पैक:** AI द्वारा बने 3 टाइटल कार्ड (रेडियो/चिप सिलेक्शन), कॉपी/एडिट करने योग्य Description, और टैग चिप्स।
  3. **Thumbnail Optimizer स्टूडियो:** हेडलाइन टेक्स्ट इनपुट + **"Generate High-CTR Thumbnail"** बटन + लाइव 16:9 प्रिव्यू।
  4. **Best Time Scheduler कार्ड:** AI द्वारा सुझाया गया **बेस्ट दिन व समय**, और नीचे दो स्पष्ट एक्शन: **"Apply to Saved Track & Schedule Upload"** या **"Create New Song + Schedule at Best Time"**।
- **Zero UI Freeze:** सभी नेटवर्क कॉल्स, इमेज प्रोसेसिंग और `.mp4` री-रेंडरिंग `Dispatchers.IO` / `Dispatchers.Default` पर चलेंगी; टच टारगेट न्यूनतम 48dp रहेंगे।

## 3. Key Product Decisions & Trade-Offs (APIs & Technical Stack)

- **Decision 1: Real YouTube Keyword Signals Without Paid Third-Party SEO Tools**
  - *Chosen Approach:* YouTube पब्लिक Autocomplete (`suggestqueries.google.com`) + Gemini Google Search Grounding (+ वैकल्पिक YouTube Data API `search.list` यदि Vault में Key हो)।
  - *Why:* बिना VidIQ/TubeBuddy जैसी महंगी पेड API के असली लाइव YouTube सर्च ट्रेंड्स मिल जाते हैं।
- **Decision 2: Hybrid AI + Canvas Thumbnail Text Rendering**
  - *Chosen Approach:* Gemini इमेज जनरेशन + `MusicVideoMuxer` में `Canvas` द्वारा बड़ा, बोल्ड, आउटलाइन्ड टेक्स्ट ओवरले।
  - *Why:* शुद्ध AI इमेज में हिंदी/हिंग्लिश टेक्स्ट की अक्षर-त्रुटि नहीं आती और थंबनेल प्रोफेशनल क्रिएटर जैसा दिखता है।
- **Decision 3: YouTube `publishAt` + Local `AlarmManager` Scheduling**
  - *Chosen Approach:* OAuth Token होने पर `videos.insert` में `publishAt` पैरामीटर से सीधे YouTube पर शेड्यूल अपलोड; Token न होने पर Room DB में शेड्यूल सेव + Android `AlarmManager` रिमाइंडर।
  - *Why:* असली बैकग्राउंड पब्लिशिंग और शून्य फेक सक्सेस।

## 4. Technical Architecture & Data Strategy

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                Music Studio → "SEO Rank" Tab (Jetpack Compose)              │
│  [6 Categories]  [Live Keywords]  [3 High-CTR Titles]  [Thumb]  [Best Time] │
└──────────────┬────────────────────────┬──────────────────────────┬──────────┘
               │ Dispatchers.IO         │ Dispatchers.Default      │ Schedule
               ▼                        ▼                          ▼
┌──────────────────────────┐  ┌─────────────────────────┐  ┌──────────────────┐
│ YouTube SEO & AI Engine  │  │ Thumbnail Enhancer      │  │ Upload Scheduler │
│ ├─ YT Suggest + API v3   │  │ ├─ AI High-CTR Visual   │  │ ├─ YT publishAt  │
│ ├─ Gemini Search Ground  │  │ └─ Bold Canvas Headline │  │ │  (If OAuth OK) │
│ └─ Best Day/Time Model   │  │    ──► Re-Muxes MP4     │  │ └─ AlarmManager  │
└──────────────┬───────────┘  └────────────┬────────────┘  │    Alert (Local) │
               │                           │               └────────┬─────────┘
               └───────────────────────────┴────────────────────────┘
                                           ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                   Room Database v4 (100% Local Persistence)                 │
│  ├─ SeoOptimizationReport (Keywords, 3 Titles, Tags, BestTime, ThumbPath)   │
│  └─ MusicTrackProject (Linked Optimized SEO, Thumb, Simple/Remix MP4)       │
└─────────────────────────────────────────────────────────────────────────────┘
```

- **Data Persistence (Room v4):** नई `seo_reports` टेबल (खोजे गए कीवर्ड्स, हाई-CTR टाइटल्स, टैग्स, बेस्ट टाइम व स्टेटस ऑफलाइन देखने के लिए) और मौजूदा `MusicTrackProject` में `scheduledPublishAtIso` / `bestTimeLabel` फ़ील्ड्स।
- **System Integration:** `AlarmManager` के लिए मेनिफेस्ट में रिसीवर रजिस्ट्रेशन (`SeoUploadReminderReceiver`) ताकि शेड्यूल किए गए बेस्ट टाइम पर सटीक नोटिफिकेशन मिले।
