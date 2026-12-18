package com.aistudio.synvorix.kxmpzq.protocol500

object Protocol500Catalog {
    val all500Features: List<ProtocolFeatureSpec> by lazy {
        Protocol500CatalogPart1.sectionA +
            Protocol500CatalogPart1.sectionB +
            Protocol500CatalogPart1.sectionC +
            Protocol500CatalogPart2.sectionD +
            Protocol500CatalogPart2.sectionE +
            Protocol500CatalogPart2.sectionF +
            Protocol500CatalogPart2.sectionG
    }

    data class SwarmAgentSpec(
        val index: Int,
        val codename: String,
        val specialty: String
    )

    val swarmAgents: List<SwarmAgentSpec> = listOf(
        SwarmAgentSpec(1, "Swarm-01 AffiliateOps", "Amazon, Flipkart & ClickBank Affiliate Links"),
        SwarmAgentSpec(2, "Swarm-02 MerchDesignOps", "POD Merch, Digital Templates & Creator Packs"),
        SwarmAgentSpec(3, "Swarm-03 SocialGraphOps", "Instagram Reels, Facebook Pages & Auto-DMs"),
        SwarmAgentSpec(4, "Swarm-04 VideoVoiceOps", "YouTube Shorts, Long-Form & ElevenLabs Voice"),
        SwarmAgentSpec(5, "Swarm-05 FreelanceOps", "Fiverr Gigs, Upwork Proposals & Lead Closing"),
        SwarmAgentSpec(6, "Swarm-06 SecurityAuditOps", "OWASP Web Audits, Bug Bounty & AI Red-Team"),
        SwarmAgentSpec(7, "Swarm-07 CryptoQuantOps", "Spot/Grid/DCA Signals & Crypto Sentiment"),
        SwarmAgentSpec(8, "Swarm-08 EquityTechOps", "Stock/Options Analytics & Market Scanners"),
        SwarmAgentSpec(9, "Swarm-09 GrowthOps", "WhatsApp Broadcasts, Client CRM & Uptime"),
        SwarmAgentSpec(10, "Swarm-10 CompounderOps", "Razorpay, Stripe, PayPal & UPI Reconciliation"),
        SwarmAgentSpec(11, "Swarm-11 TelegramXOps", "Telegram Deal Channels, Bots & X Auto-Threads"),
        SwarmAgentSpec(12, "Swarm-12 MusicStudioOps", "Original Audio, DJ Remix & Royalty-Free Beats"),
        SwarmAgentSpec(13, "Swarm-13 WordPressSeoOps", "WordPress Publishing, Backlinks & AdSense RPM"),
        SwarmAgentSpec(14, "Swarm-14 ShopifyEcomOps", "Shopify Stores, Product Catalogs & Fulfillment"),
        SwarmAgentSpec(15, "Swarm-15 KdpBookOps", "Kindle KDP eBooks, Audiobooks & Printables"),
        SwarmAgentSpec(16, "Swarm-16 AppPublishOps", "Google Play Store ASO, AdMob & SaaS Micro-Apps"),
        SwarmAgentSpec(17, "Swarm-17 VisionThumbOps", "Camera Product Scans & 16:9 High-CTR Thumbnails"),
        SwarmAgentSpec(18, "Swarm-18 LinkedInB2BOps", "LinkedIn B2B Outreach, Email Funnels & Retainers"),
        SwarmAgentSpec(19, "Swarm-19 TaxInvoiceOps", "GST Client Invoices, Expense Logs & Bank Reports"),
        SwarmAgentSpec(20, "Swarm-20 AutoQaMeshOps", "Pre-Delivery Quality Gate & Zero-Idle Auto-Fix")
    )

    val apiCredentialSlots: List<ApiCredentialSlot> = listOf(
        ApiCredentialSlot("YOUTUBE_API", "YouTube Data API / OAuth", "Syncs automatically with Vault YouTube Connect"),
        ApiCredentialSlot("ELEVENLABS_API", "ElevenLabs Voice API Key", "Syncs automatically with Vault Voice Key"),
        ApiCredentialSlot("AMAZON_API", "Amazon Affiliate / PA-API Key", "Activates Amazon Auto-Linker & FBA features"),
        ApiCredentialSlot("FLIPKART_API", "Flipkart Affiliate Token", "Activates Flipkart Auto-Linker"),
        ApiCredentialSlot("CLICKBANK_API", "ClickBank API Key", "Activates ClickBank Auto-Linker"),
        ApiCredentialSlot("INSTAGRAM_API", "Instagram Graph API Token", "Activates Instagram Auto-Poster, Reels & DM"),
        ApiCredentialSlot("FACEBOOK_API", "Facebook Page / Graph Token", "Activates FB Auto-Poster, Reels & Groups"),
        ApiCredentialSlot("WHATSAPP_API", "WhatsApp Business Cloud API", "Activates WhatsApp Broadcast & Chatbot"),
        ApiCredentialSlot("X_TWITTER_API", "X (Twitter) Bearer API Key", "Activates X Auto-Poster & Engager"),
        ApiCredentialSlot("TELEGRAM_BOT_API", "Telegram Bot Token", "Activates Telegram Channel & Group Bots"),
        ApiCredentialSlot("BINANCE_API", "Binance / Exchange API Key", "Activates Crypto Spot, Grid & DCA Bots"),
        ApiCredentialSlot("BROKER_STOCK_API", "Stock Broker Trading API", "Activates Equity & Options Analytics"),
        ApiCredentialSlot("ADSENSE_API", "Google AdSense API Key", "Activates AdSense Sync & Optimization"),
        ApiCredentialSlot("RAZORPAY_API", "Razorpay X / UPI API Key", "Activates Verified INR Payout & UPI Sync"),
        ApiCredentialSlot("STRIPE_API", "Stripe Secret API Key", "Activates SaaS, Course & Membership Payouts"),
        ApiCredentialSlot("PAYPAL_API", "PayPal Payouts API Key", "Activates PayPal Withdrawal Tracking"),
        ApiCredentialSlot("PLAY_STORE_API", "Google Play Developer API", "Activates Android App Publisher & AdMob"),
        ApiCredentialSlot("WORDPRESS_API", "WordPress / WooCommerce REST Key", "Activates Blog & Store Publishing"),
        ApiCredentialSlot("GOOGLE_ADS_API", "Google Ads Developer Token", "Activates Google Ads Optimizer"),
        ApiCredentialSlot("FACEBOOK_ADS_API", "Meta Marketing Ads Token", "Activates Facebook Ads Manager"),
        ApiCredentialSlot("SHOPIFY_API", "Shopify Admin API Token", "Activates Shopify Store & Fulfillment")
    )

    fun assignedAgentForFeature(featureId: Int): Int {
        return ((featureId - 1) % 20) + 1
    }
}
