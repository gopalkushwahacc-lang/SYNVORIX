package com.aistudio.synvorix.kxmpzq.model

object SeedCatalog {

    data class AgentSeed(
        val id: String,
        val name: String,
        val emoji: String,
        val role: String,
        val category: String,
        val score: Long
    )

    data class StreamSeed(
        val number: Long,
        val title: String,
        val category: String,
        val platform: String,
        val agent: String,
        val profit: Long,
        val time: Long,
        val auto: Long,
        val scope: Long
    )

    data class CyberFieldSpec(
        val rank: Int,
        val id: String,
        val titleHi: String,
        val titleEn: String,
        val indicativeRangeHi: String,
        val indicativeRangeEn: String,
        val platforms: String,
        val assignedAgent: String,
        val isPowerComboCore: Boolean,
        val defaultScopeHint: String,
        val baseDeliverableInr: Double
    )

    val topCyberEarningFields = listOf(
        CyberFieldSpec(
            rank = 1,
            id = "cyber_ai_llm",
            titleHi = "AI एवं LLM सिक्योरिटी",
            titleEn = "AI & LLM Security",
            indicativeRangeHi = "₹25–60 लाख+ सालाना",
            indicativeRangeEn = "₹25–60L+ / year",
            platforms = "AI Red-Team / Enterprise Consulting",
            assignedAgent = "CyberGuardAI",
            isPowerComboCore = true,
            defaultScopeHint = "OWASP LLM Top 10, Prompt Injection & AI Agent Guardrail Audit",
            baseDeliverableInr = 25000.0
        ),
        CyberFieldSpec(
            rank = 2,
            id = "cyber_cloud",
            titleHi = "क्लाउड सिक्योरिटी",
            titleEn = "Cloud Security",
            indicativeRangeHi = "₹20–50 लाख",
            indicativeRangeEn = "₹20–50L / year",
            platforms = "AWS / GCP / Azure Security Review",
            assignedAgent = "CyberGuardAI",
            isPowerComboCore = true,
            defaultScopeHint = "IAM Least-Privilege, Storage Bucket & Zero-Trust Cloud Audit",
            baseDeliverableInr = 22000.0
        ),
        CyberFieldSpec(
            rank = 3,
            id = "cyber_bug_bounty",
            titleHi = "बग बाउंटी हंटिंग",
            titleEn = "Bug Bounty Hunting",
            indicativeRangeHi = "₹5–50 लाख+",
            indicativeRangeEn = "₹5–50L+ / year",
            platforms = "HackerOne / Bugcrowd / Google VRP",
            assignedAgent = "CyberGuardAI",
            isPowerComboCore = true,
            defaultScopeHint = "Authorized Bug Bounty Program Triage & Responsible Disclosure Report",
            baseDeliverableInr = 18000.0
        ),
        CyberFieldSpec(
            rank = 4,
            id = "cyber_pentest",
            titleHi = "एथिकल हैकिंग / पेनिट्रेशन टेस्टिंग",
            titleEn = "Ethical Hacking / Penetration Testing",
            indicativeRangeHi = "₹10–40 लाख",
            indicativeRangeEn = "₹10–40L / year",
            platforms = "Authorized VAPT / Upwork / Synack",
            assignedAgent = "CyberGuardAI",
            isPowerComboCore = false,
            defaultScopeHint = "Signed-Scope Network & API VAPT Executive Deliverable",
            baseDeliverableInr = 15000.0
        ),
        CyberFieldSpec(
            rank = 5,
            id = "cyber_app_web",
            titleHi = "ऐप एवं वेबसाइट सिक्योरिटी",
            titleEn = "App & Website Security",
            indicativeRangeHi = "₹12–50 लाख",
            indicativeRangeEn = "₹12–50L / year",
            platforms = "OWASP Mobile & Web App Audits",
            assignedAgent = "AppAI",
            isPowerComboCore = false,
            defaultScopeHint = "OWASP MASVS Android/iOS & Web App Security Hardening Audit",
            baseDeliverableInr = 16000.0
        ),
        CyberFieldSpec(
            rank = 6,
            id = "cyber_forensics",
            titleHi = "डिजिटल फॉरेंसिक्स",
            titleEn = "Digital Forensics (DFIR)",
            indicativeRangeHi = "₹10–40 लाख",
            indicativeRangeEn = "₹10–40L / year",
            platforms = "Enterprise DFIR & Incident Retainer",
            assignedAgent = "CyberGuardAI",
            isPowerComboCore = false,
            defaultScopeHint = "Incident Timeline Triage, Log Preservation & Compliance Report",
            baseDeliverableInr = 14000.0
        )
    )

    val coreAgents = listOf(
        AgentSeed("agent_video", "VideoAI", "🎬", "YouTube videos, edit, upload, SEO", "Content", 95),
        AgentSeed("agent_content", "ContentAI", "✍️", "Blog, articles, scripts, eBooks", "Content", 94),
        AgentSeed("agent_design", "DesignAI", "🎨", "Thumbnails, logos, art, cards, calendars", "Creative", 92),
        AgentSeed("agent_affiliate", "AffiliateAI", "💼", "Amazon/Flipkart links, product research", "Commerce", 91),
        AgentSeed("agent_app", "AppAI", "📱", "Mobile apps, APK build, Play releases", "Engineering", 96),
        AgentSeed("agent_web", "WebAI", "🌐", "Websites, SaaS, WordPress, plugins", "Engineering", 93),
        AgentSeed("agent_client", "ClientAI", "🤝", "Fiverr/Upwork bids, client chat", "Services", 90),
        AgentSeed("agent_marketing", "MarketingAI", "📢", "Social posts, ads, SEO, email funnels", "Growth", 92),
        AgentSeed("agent_chatbot", "ChatbotAI", "💬", "WhatsApp/website 24/7 chatbots", "Automation", 91),
        AgentSeed("agent_audio", "AudioAI", "🎵", "Music, voice-over, TTS, podcast", "Audio", 89),
        AgentSeed("agent_analytics", "AnalyticsAI", "📊", "Earnings, profit, API cost tracker", "Intelligence", 97),
        AgentSeed("agent_research", "ResearchAI", "🔬", "Unlimited new methods & trend discovery", "Intelligence", 98),
        AgentSeed("agent_builder", "BuilderAI", "🛠️", "AI-Factory: design & build new AI agents", "Meta-AI", 96),
        AgentSeed("agent_manager", "ManagerAI", "⚖️", "Supervise, schedule & backup all AI", "Command", 99),
        AgentSeed("agent_vision", "VisionAI", "👁️", "AI Eyes: watch videos/images & clone style, hook, voice", "Multimodal", 97),
        AgentSeed("agent_radar", "TrendRadarAI", "📡", "YouTube & future-tech live Google Search discovery", "Intelligence", 98),
        AgentSeed("agent_cyberguard", "CyberGuardAI", "🛡️", "Authorized AI/LLM security, cloud audits, bug bounty & VAPT", "Security", 99)
    )

    val initialStreams = listOf(
        // A: Content & Affiliate (1-9)
        StreamSeed(1, "YouTube Auto-Upload + SEO", "A: Content & Affiliate", "YouTube", "VideoAI", 9, 7, 9, 10),
        StreamSeed(2, "Amazon Affiliate Engine", "A: Content & Affiliate", "Amazon Associates", "AffiliateAI", 8, 8, 9, 9),
        StreamSeed(3, "Flipkart Affiliate Deals", "A: Content & Affiliate", "Flipkart Affiliate", "AffiliateAI", 8, 8, 9, 9),
        StreamSeed(4, "Google AdMob App Network", "A: Content & Affiliate", "AdMob", "AppAI", 9, 7, 9, 10),
        StreamSeed(5, "Blog & Niche Website Auto-Gen", "A: Content & Affiliate", "WordPress / AdSense", "ContentAI", 8, 7, 9, 8),
        StreamSeed(6, "Social Media Auto-Post Grid", "A: Content & Affiliate", "Instagram / X / Reels", "MarketingAI", 7, 8, 10, 9),
        StreamSeed(7, "Freelancing Auto-Bid Engine", "A: Content & Affiliate", "Fiverr / Upwork", "ClientAI", 9, 6, 8, 9),
        StreamSeed(8, "Paid Telegram Channels", "A: Content & Affiliate", "Telegram", "ChatbotAI", 8, 8, 9, 8),
        StreamSeed(9, "Paid Discord Communities", "A: Content & Affiliate", "Discord / Whop", "ChatbotAI", 8, 7, 9, 8),

        // B: Digital Products (10-19)
        StreamSeed(10, "Stock Video Packs", "B: Digital Products", "Adobe Stock / Pond5", "VideoAI", 8, 7, 8, 9),
        StreamSeed(11, "3D Models Marketplace", "B: Digital Products", "CGTrader / Sketchfab", "DesignAI", 8, 6, 7, 8),
        StreamSeed(12, "Digital Art & Wallpapers", "B: Digital Products", "Etsy / Gumroad", "DesignAI", 8, 8, 9, 9),
        StreamSeed(13, "Digital Invitation Cards", "B: Digital Products", "Etsy / Canva", "DesignAI", 7, 9, 9, 8),
        StreamSeed(14, "Digital Calendars & Planners", "B: Digital Products", "Etsy / Gumroad", "DesignAI", 8, 8, 9, 9),
        StreamSeed(15, "Notion Templates Studio", "B: Digital Products", "Gumroad / Notion", "WebAI", 9, 8, 9, 9),
        StreamSeed(16, "eBooks & Micro-Guides", "B: Digital Products", "Amazon KDP / Gumroad", "ContentAI", 8, 8, 9, 9),
        StreamSeed(17, "Presets & LUTs Packs", "B: Digital Products", "Gumroad / Sellfy", "DesignAI", 7, 8, 9, 8),
        StreamSeed(18, "Music Beats & Loops", "B: Digital Products", "BeatStars / AudioJungle", "AudioAI", 8, 7, 8, 8),
        StreamSeed(19, "Custom Fonts & Icon Sets", "B: Digital Products", "Creative Market", "DesignAI", 8, 6, 8, 8),

        // C: Services & Software (20-29)
        StreamSeed(20, "WordPress Agency Builds", "C: Services & Software", "Fiverr / Direct", "WebAI", 9, 6, 8, 8),
        StreamSeed(21, "AI Workflow Automation", "C: Services & Software", "n8n / Zapier / B2B", "BuilderAI", 10, 7, 9, 10),
        StreamSeed(22, "WhatsApp & Web Chatbots", "C: Services & Software", "WhatsApp Business", "ChatbotAI", 9, 8, 10, 10),
        StreamSeed(23, "Android Mobile Apps & APKs", "C: Services & Software", "Google Play", "AppAI", 10, 6, 8, 10),
        StreamSeed(24, "Micro-SaaS Subscriptions", "C: Services & Software", "Stripe / Razorpay", "WebAI", 10, 6, 9, 10),
        StreamSeed(25, "Website Maintenance Retainers", "C: Services & Software", "Agency Retainer", "WebAI", 8, 8, 9, 8),
        StreamSeed(26, "Technical & Local SEO", "C: Services & Software", "B2B Clients", "MarketingAI", 9, 7, 8, 9),
        StreamSeed(27, "Graphic Design Studio", "C: Services & Software", "99designs / Fiverr", "DesignAI", 8, 7, 8, 8),
        StreamSeed(28, "Short-Form Video Editing", "C: Services & Software", "YouTube / Reels", "VideoAI", 9, 7, 8, 9),
        StreamSeed(29, "AI Voice-Over & TTS Studio", "C: Services & Software", "ACX / ElevenLabs", "AudioAI", 8, 8, 9, 9),

        // D: Events & Management (30-35)
        StreamSeed(30, "Digital Event Management", "D: Events & Management", "Eventbrite / Zoom", "ManagerAI", 8, 6, 7, 8),
        StreamSeed(31, "AI Recruitment & Screening", "D: Events & Management", "LinkedIn / B2B", "ClientAI", 9, 7, 8, 9),
        StreamSeed(32, "Automated Virtual Assistant", "D: Events & Management", "Upwork / Direct", "ManagerAI", 8, 7, 9, 8),
        StreamSeed(33, "Online AI Tutoring & Courses", "D: Events & Management", "Udemy / Topmate", "ContentAI", 9, 7, 8, 9),
        StreamSeed(34, "Paid Webinars & Workshops", "D: Events & Management", "Cosmofeed / Zoom", "MarketingAI", 9, 7, 8, 9),
        StreamSeed(35, "Podcast + Brand Sponsorships", "D: Events & Management", "Spotify / YouTube", "AudioAI", 8, 6, 8, 9),

        // E: E-commerce (36-40)
        StreamSeed(36, "Print-on-Demand Merch", "E: E-commerce", "Printful / Blinkstore", "DesignAI", 8, 8, 9, 9),
        StreamSeed(37, "Automated Dropshipping", "E: E-commerce", "Shopify / Meesho", "AffiliateAI", 8, 6, 8, 8),
        StreamSeed(38, "Amazon FBA Private Label", "E: E-commerce", "Amazon FBA", "AnalyticsAI", 9, 5, 7, 9),
        StreamSeed(39, "Instant Digital Downloads", "E: E-commerce", "Gumroad / LemonSqueezy", "ContentAI", 9, 9, 10, 9),
        StreamSeed(40, "Affiliate Blog Network", "E: E-commerce", "Multi-Site SEO", "MarketingAI", 9, 7, 9, 9),

        // F: Advanced Tech (41-50)
        StreamSeed(41, "AI Image Generation Packs", "F: Advanced Tech", "PromptBase / Etsy", "DesignAI", 8, 9, 10, 9),
        StreamSeed(42, "AI Video Generation Reels", "F: Advanced Tech", "YouTube Shorts / IG", "VideoAI", 9, 8, 9, 10),
        StreamSeed(43, "AI Voice Cloning & Dubbing", "F: Advanced Tech", "Creator Dubbing", "AudioAI", 9, 8, 9, 10),
        StreamSeed(44, "AI Content Writing Agency", "F: Advanced Tech", "B2B Retainers", "ContentAI", 9, 8, 9, 9),
        StreamSeed(45, "Data Scraping & B2B Leads", "F: Advanced Tech", "Apollo / Direct", "ResearchAI", 9, 8, 9, 9),
        StreamSeed(46, "Monetized APIs (RapidAPI)", "F: Advanced Tech", "RapidAPI", "WebAI", 9, 7, 10, 10),
        StreamSeed(47, "Chrome Extensions Store", "F: Advanced Tech", "Chrome Web Store", "BuilderAI", 9, 7, 9, 10),
        StreamSeed(48, "WordPress Plugins Store", "F: Advanced Tech", "CodeCanyon / WP", "WebAI", 9, 6, 9, 9),
        StreamSeed(49, "Stock Photos AI Portfolio", "F: Advanced Tech", "Shutterstock / Freepik", "DesignAI", 7, 8, 9, 8),
        StreamSeed(50, "Domain & Website Flipping", "F: Advanced Tech", "Flippa / Acquire", "AnalyticsAI", 10, 5, 7, 9),

        // G: High-Earning Cybersecurity & Authorized Bug Bounty (51-56)
        StreamSeed(51, "AI & LLM Security Audits (₹25–60L+)", "G: Cyber & Bug Bounty", "AI Red-Team / Consulting", "CyberGuardAI", 10, 8, 9, 10),
        StreamSeed(52, "Cloud Security Audits (₹20–50L)", "G: Cyber & Bug Bounty", "AWS / GCP / Azure Audit", "CyberGuardAI", 10, 7, 9, 10),
        StreamSeed(53, "Bug Bounty Hunting (₹5–50L+)", "G: Cyber & Bug Bounty", "HackerOne / Bugcrowd", "CyberGuardAI", 10, 8, 9, 10),
        StreamSeed(54, "Ethical Hacking / Pentesting (₹10–40L)", "G: Cyber & Bug Bounty", "Authorized VAPT / Upwork", "CyberGuardAI", 9, 7, 8, 9),
        StreamSeed(55, "App & Website Security (₹12–50L)", "G: Cyber & Bug Bounty", "OWASP Web & Mobile", "AppAI", 9, 8, 9, 10),
        StreamSeed(56, "Digital Forensics & DFIR (₹10–40L)", "G: Cyber & Bug Bounty", "Enterprise DFIR Retainer", "CyberGuardAI", 9, 6, 8, 9)
    )
}
