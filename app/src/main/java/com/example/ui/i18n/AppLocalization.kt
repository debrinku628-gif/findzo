package com.example.ui.i18n

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val shortBadge: String
) {
    ENGLISH("en", "English", "English", "EN"),
    HINDI("hi", "हिन्दी", "Hindi", "हि"),
    BENGALI("bn", "বাংলা", "Bengali", "বা"),
    TAMIL("ta", "தமிழ்", "Tamil", "த"),
    SPANISH("es", "Español", "Spanish", "ES");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

object LanguagePrefs {
    private const val PREFS_NAME = "findzo_language_prefs"
    private const val KEY_LANGUAGE = "preferred_language"

    fun load(context: Context): AppLanguage {
        val code = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code)
        return AppLanguage.fromCode(code)
    }

    fun save(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.code)
            .apply()
    }
}

data class FindzoStrings(
    val tagline: String,
    val signInHeadline: String,
    val signInSubtitle: String,
    val chooseAccountRole: String,
    val roleLockedNotice: String,
    val customerLabel: String,
    val customerRoleDesc: String,
    val shopkeeperLabel: String,
    val shopkeeperRoleDesc: String,
    val signInWithGoogle: String,
    val signingIn: String,
    val languageLabel: String,
    val chooseLanguageTitle: String,
    val chooseLanguageSubtitle: String,
    val languageUpdatedPrefix: String,
    // Bottom navigation tabs
    val navHome: String,
    val navShops: String,
    val navSaved: String,
    val navPickups: String,
    val navProfile: String,
    val navDashboard: String,
    val navProducts: String,
    val navRequests: String,
    val navMyShop: String,
    // Home Screen
    val findzoNearby: String,
    val searchPlaceholder: String,
    val categoriesTitle: String,
    val allCategories: String,
    val recentlySearched: String,
    val featuredShops: String,
    val featuredShopsSubtitle: String,
    val nearbyPopularShops: String,
    val nearbyPopularShopsSubtitle: String,
    val popularProducts: String,
    val popularProductsSubtitle: String,
    val recentlyAddedProducts: String,
    val recentlyAddedSubtitle: String,
    val reset: String,
    val noMatchesFound: String,
    val emptyCatalogTitle: String,
    val emptyCatalogBody: String,
    val loadStarterData: String,
    val signOutToRegisterShop: String,
    val spotlightBadge: String,
    val spotlightTitle: String,
    val spotlightSubtitle: String,
    val discoverNearbyShops: String,
    val browseInStockNow: String,
    val perkCompareTitle: String,
    val perkCompareDesc: String,
    val perkStockTitle: String,
    val perkStockDesc: String,
    val perkPickupTitle: String,
    val perkPickupDesc: String,
    val trendingSearchesTitle: String,
    val sortAndFilter: String,
    val applyFilters: String,
    // Profile & Role Lock
    val accountRoleTitle: String,
    val registeredCustomer: String,
    val registeredShopkeeper: String,
    val customerLockedMessage: String,
    val shopkeeperLockedMessage: String,
    val signOutForShopkeeper: String,
    val accountAndContact: String,
    val fullName: String,
    val phoneNumberLabel: String,
    val saveProfile: String,
    val signOut: String,
    val statSaved: String,
    val statPickups: String,
    val statReviews: String,
    // Shopkeeper Hub
    val shopkeeperHub: String,
    val registerMyShop: String,
    val categoryNames: Map<String, String>
)

fun stringsFor(language: AppLanguage): FindzoStrings = when (language) {
    AppLanguage.ENGLISH -> FindzoStrings(
        tagline = "Find anything. Nearby.",
        signInHeadline = "Discover products in nearby local shops",
        signInSubtitle = "Search real local inventory, compare exact prices, and reserve for quick in-store pickup.",
        chooseAccountRole = "Register or Sign In As",
        roleLockedNotice = "Customer accounts cannot switch to Shopkeeper mode without signing out.",
        customerLabel = "Customer",
        customerRoleDesc = "Search nearby products, compare prices & reserve for pickup",
        shopkeeperLabel = "Shopkeeper",
        shopkeeperRoleDesc = "Register your physical shop, manage stock & pickup requests",
        signInWithGoogle = "Sign in with Google",
        signingIn = "Signing in...",
        languageLabel = "Language",
        chooseLanguageTitle = "Select App Language",
        chooseLanguageSubtitle = "Choose your preferred language for Findzo",
        languageUpdatedPrefix = "Language updated to",
        navHome = "Home",
        navShops = "Shops",
        navSaved = "Saved",
        navPickups = "Pickups",
        navProfile = "Profile",
        navDashboard = "Dashboard",
        navProducts = "Products",
        navRequests = "Requests",
        navMyShop = "My Shop",
        findzoNearby = "Findzo Nearby",
        searchPlaceholder = "What are you looking for?",
        categoriesTitle = "Categories",
        allCategories = "All Categories",
        recentlySearched = "Recently Searched",
        featuredShops = "Featured Local Shops",
        featuredShopsSubtitle = "Clearly labeled promotions",
        nearbyPopularShops = "Nearby Popular Shops",
        nearbyPopularShopsSubtitle = "Sorted by closest to you",
        popularProducts = "Popular Products Nearby",
        popularProductsSubtitle = "Tap any item to compare exact models & reserve",
        recentlyAddedProducts = "Recently Added Products",
        recentlyAddedSubtitle = "Fresh stock from local shopkeepers",
        reset = "Reset",
        noMatchesFound = "No nearby matches found",
        emptyCatalogTitle = "Your local Findzo catalog is ready",
        emptyCatalogBody = "No shops or products are listed yet. Load starter local shops & comparable products to explore right away, or sign out to register a shopkeeper account.",
        loadStarterData = "Load Starter Local Shops & Products",
        signOutToRegisterShop = "Sign Out to Register as Shopkeeper",
        spotlightBadge = "FINDZO LOCAL",
        spotlightTitle = "Shop Nearby.\nPick Up Today.",
        spotlightSubtitle = "Compare real prices & live stock at neighborhood stores.",
        discoverNearbyShops = "Discover Nearby Shops",
        browseInStockNow = "Browse In-Stock Now",
        perkCompareTitle = "Compare Prices",
        perkCompareDesc = "Exact models across shops",
        perkStockTitle = "Live Stock",
        perkStockDesc = "Verified by shopkeepers",
        perkPickupTitle = "Fast Pickup",
        perkPickupDesc = "Reserve & collect in store",
        trendingSearchesTitle = "Popular Local Searches",
        sortAndFilter = "Sort & Filter",
        applyFilters = "Apply Filters",
        accountRoleTitle = "Account Role",
        registeredCustomer = "Registered Customer",
        registeredShopkeeper = "Registered Shopkeeper",
        customerLockedMessage = "Customer accounts stay in Customer mode and cannot switch directly to Shopkeeper. To manage a physical shop, sign out as a customer first.",
        shopkeeperLockedMessage = "This account is registered as a Shopkeeper. Sign out to log in with a Customer account.",
        signOutForShopkeeper = "Sign Out as Customer",
        accountAndContact = "Account & Contact Details",
        fullName = "Full Name",
        phoneNumberLabel = "Phone Number (for pickup coordination)",
        saveProfile = "Save Profile",
        signOut = "Sign Out",
        statSaved = "Saved",
        statPickups = "Pickups",
        statReviews = "Reviews",
        shopkeeperHub = "Shopkeeper Hub",
        registerMyShop = "Register My Shop",
        categoryNames = mapOf(
            "cat_groceries" to "Groceries & Food",
            "cat_electronics" to "Electronics & Mobile",
            "cat_computers" to "Computer Hardware",
            "cat_hardware" to "Hardware & Tools",
            "cat_stationery" to "Stationery & Education",
            "cat_clothing" to "Clothing & Fashion",
            "cat_home" to "Home & Kitchen",
            "cat_auto" to "Auto Accessories & Parts",
            "cat_books" to "Books & Toys",
            "cat_sports" to "Sports & Misc"
        )
    )

    AppLanguage.HINDI -> FindzoStrings(
        tagline = "कुछ भी खोजें। अपने पास।",
        signInHeadline = "पास की स्थानीय दुकानों में उत्पाद खोजें",
        signInSubtitle = "असली स्थानीय स्टॉक देखें, सटीक कीमतों की तुलना करें और दुकान से पिकअप के लिए रिज़र्व करें।",
        chooseAccountRole = "खाता प्रकार चुनें",
        roleLockedNotice = "ग्राहक खाते बिना साइन आउट किए दुकानदार मोड में नहीं बदल सकते।",
        customerLabel = "ग्राहक",
        customerRoleDesc = "पास के उत्पाद खोजें, कीमत तुलना करें और पिकअप रिज़र्व करें",
        shopkeeperLabel = "दुकानदार",
        shopkeeperRoleDesc = "अपनी दुकान पंजीकृत करें, स्टॉक और पिकअप अनुरोध प्रबंधित करें",
        signInWithGoogle = "Google से साइन इन करें",
        signingIn = "साइन इन हो रहा है...",
        languageLabel = "भाषा",
        chooseLanguageTitle = "ऐप की भाषा चुनें",
        chooseLanguageSubtitle = "Findzo के लिए अपनी पसंदीदा भाषा चुनें",
        languageUpdatedPrefix = "भाषा बदली गई:",
        navHome = "होम",
        navShops = "दुकानें",
        navSaved = "सहेजे गए",
        navPickups = "पिकअप",
        navProfile = "प्रोफ़ाइल",
        navDashboard = "डैशबोर्ड",
        navProducts = "उत्पाद",
        navRequests = "अनुरोध",
        navMyShop = "मेरी दुकान",
        findzoNearby = "Findzo पास में",
        searchPlaceholder = "आप क्या खोज रहे हैं?",
        categoriesTitle = "श्रेणियाँ",
        allCategories = "सभी श्रेणियाँ",
        recentlySearched = "हाल की खोजें",
        featuredShops = "प्रमुख स्थानीय दुकानें",
        featuredShopsSubtitle = "स्पष्ट रूप से चिह्नित प्रमोशन",
        nearbyPopularShops = "पास की लोकप्रिय दुकानें",
        nearbyPopularShopsSubtitle = "सबसे नज़दीकी के अनुसार क्रमबद्ध",
        popularProducts = "पास के लोकप्रिय उत्पाद",
        popularProductsSubtitle = "समान मॉडल की तुलना और रिज़र्व के लिए टैप करें",
        recentlyAddedProducts = "हाल ही में जोड़े गए उत्पाद",
        recentlyAddedSubtitle = "स्थानीय दुकानदारों का नया स्टॉक",
        reset = "रीसेट",
        noMatchesFound = "पास में कोई मेल नहीं मिला",
        emptyCatalogTitle = "आपका स्थानीय Findzo कैटलॉग तैयार है",
        emptyCatalogBody = "अभी कोई दुकान या उत्पाद सूचीबद्ध नहीं है। तुरंत देखने के लिए स्टार्टर स्थानीय दुकानें लोड करें, या दुकानदार खाते के लिए साइन आउट करें।",
        loadStarterData = "स्टार्टर स्थानीय दुकानें और उत्पाद लोड करें",
        signOutToRegisterShop = "दुकानदार बनने के लिए साइन आउट करें",
        spotlightBadge = "FINDZO लोकल",
        spotlightTitle = "पास से खरीदें।\nआज ही पिकअप करें।",
        spotlightSubtitle = "अपने मोहल्ले की दुकानों के असली दाम और लाइव स्टॉक देखें।",
        discoverNearbyShops = "पास की दुकानें खोजें",
        browseInStockNow = "उपलब्ध उत्पाद देखें",
        perkCompareTitle = "कीमत तुलना",
        perkCompareDesc = "सटीक मॉडल के दाम",
        perkStockTitle = "लाइव स्टॉक",
        perkStockDesc = "दुकानदार द्वारा सत्यापित",
        perkPickupTitle = "तेज़ पिकअप",
        perkPickupDesc = "रिज़र्व करें और तुरंत लें",
        trendingSearchesTitle = "लोकप्रिय स्थानीय खोजें",
        sortAndFilter = "क्रमबद्ध और फ़िल्टर करें",
        applyFilters = "फ़िल्टर लागू करें",
        accountRoleTitle = "खाता भूमिका",
        registeredCustomer = "पंजीकृत ग्राहक",
        registeredShopkeeper = "पंजीकृत दुकानदार",
        customerLockedMessage = "ग्राहक खाते सीधे दुकानदार मोड में स्विच नहीं कर सकते। दुकान प्रबंधित करने के लिए पहले ग्राहक खाते से साइन आउट करें।",
        shopkeeperLockedMessage = "यह खाता दुकानदार के रूप में पंजीकृत है। ग्राहक खाते से लॉग इन करने के लिए साइन आउट करें।",
        signOutForShopkeeper = "ग्राहक खाते से साइन आउट करें",
        accountAndContact = "खाता और संपर्क विवरण",
        fullName = "पूरा नाम",
        phoneNumberLabel = "फ़ोन नंबर (पिकअप समन्वय के लिए)",
        saveProfile = "प्रोफ़ाइल सहेजें",
        signOut = "साइन आउट",
        statSaved = "सहेजे गए",
        statPickups = "पिकअप",
        statReviews = "समीक्षाएं",
        shopkeeperHub = "दुकानदार हब",
        registerMyShop = "मेरी दुकान पंजीकृत करें",
        categoryNames = mapOf(
            "cat_groceries" to "किराना और भोजन",
            "cat_electronics" to "इलेक्ट्रॉनिक्स और मोबाइल",
            "cat_computers" to "कंप्यूटर हार्डवेयर",
            "cat_hardware" to "हार्डवेयर और उपकरण",
            "cat_stationery" to "स्टेशनरी और शिक्षा",
            "cat_clothing" to "कपड़े और फैशन",
            "cat_home" to "घर और रसोई",
            "cat_auto" to "ऑटो पार्ट्स",
            "cat_books" to "किताबें और खिलौने",
            "cat_sports" to "खेल और विविध"
        )
    )

    AppLanguage.BENGALI -> FindzoStrings(
        tagline = "যেকোনো কিছু খুঁজুন। কাছেই।",
        signInHeadline = "কাছাকাছি স্থানীয় দোকানে পণ্য খুঁজুন",
        signInSubtitle = "দোকানের আসল স্টক দেখুন, সঠিক দাম তুলনা করুন এবং দোকান থেকে পিকআপের জন্য রিজার্ভ করুন।",
        chooseAccountRole = "অ্যাকাউন্টের ধরন বেছে নিন",
        roleLockedNotice = "গ্রাহক অ্যাকাউন্ট সাইন আউট না করে দোকানদার মোডে পরিবর্তন করতে পারবেন না।",
        customerLabel = "গ্রাহক",
        customerRoleDesc = "কাছাকাছি পণ্য খুঁজুন, দাম তুলনা করুন ও পিকআপ রিজার্ভ করুন",
        shopkeeperLabel = "দোকানদার",
        shopkeeperRoleDesc = "আপনার দোকান নিবন্ধন করুন, স্টক ও পিকআপ অনুরোধ পরিচালনা করুন",
        signInWithGoogle = "Google দিয়ে সাইন ইন করুন",
        signingIn = "সাইন ইন হচ্ছে...",
        languageLabel = "ভাষা",
        chooseLanguageTitle = "অ্যাপের ভাষা নির্বাচন করুন",
        chooseLanguageSubtitle = "Findzo-র জন্য আপনার পছন্দের ভাষা বেছে নিন",
        languageUpdatedPrefix = "ভাষা পরিবর্তন হয়েছে:",
        navHome = "হোম",
        navShops = "দোকান",
        navSaved = "সংরক্ষিত",
        navPickups = "পিকআপ",
        navProfile = "প্রোফাইল",
        navDashboard = "ড্যাশবোর্ড",
        navProducts = "পণ্য",
        navRequests = "অনুরোধ",
        navMyShop = "আমার দোকান",
        findzoNearby = "Findzo কাছেই",
        searchPlaceholder = "আপনি কী খুঁজছেন?",
        categoriesTitle = "বিভাগসমূহ",
        allCategories = "সব বিভাগ",
        recentlySearched = "সাম্প্রতিক অনুসন্ধান",
        featuredShops = "বিশেষ স্থানীয় দোকান",
        featuredShopsSubtitle = "স্পষ্টভাবে চিহ্নিত প্রচার",
        nearbyPopularShops = "কাছাকাছি জনপ্রিয় দোকান",
        nearbyPopularShopsSubtitle = "সবচেয়ে কাছের অনুযায়ী সাজানো",
        popularProducts = "কাছাকাছি জনপ্রিয় পণ্য",
        popularProductsSubtitle = "সঠিক মডেল তুলনা ও রিজার্ভ করতে ট্যাপ করুন",
        recentlyAddedProducts = "সম্প্রতি যোগ করা পণ্য",
        recentlyAddedSubtitle = "স্থানীয় দোকানদারদের নতুন স্টক",
        reset = "রিসেট",
        noMatchesFound = "কাছাকাছি কোনো পণ্য পাওয়া যায়নি",
        emptyCatalogTitle = "আপনার স্থানীয় Findzo ক্যাটালগ প্রস্তুত",
        emptyCatalogBody = "এখনো কোনো দোকান বা পণ্য যোগ হয়নি। শুরু করতে স্টার্টার দোকান ও পণ্য লোড করুন, অথবা দোকানদার হিসেবে নিবন্ধন করতে সাইন আউট করুন।",
        loadStarterData = "স্টার্টার স্থানীয় দোকান ও পণ্য লোড করুন",
        signOutToRegisterShop = "দোকানদার হতে সাইন আউট করুন",
        spotlightBadge = "FINDZO লোকাল",
        spotlightTitle = "কাছ থেকেই কিনুন।\nআজই পিকআপ করুন।",
        spotlightSubtitle = "পাশের দোকানগুলোর আসল দাম ও লাইভ স্টক তুলনা করুন।",
        discoverNearbyShops = "কাছাকাছি দোকান দেখুন",
        browseInStockNow = "স্টকে থাকা পণ্য দেখুন",
        perkCompareTitle = "দাম তুলনা",
        perkCompareDesc = "একই মডেলের সঠিক দাম",
        perkStockTitle = "লাইভ স্টক",
        perkStockDesc = "দোকানদার নিশ্চিত স্টক",
        perkPickupTitle = "দ্রুত পিকআপ",
        perkPickupDesc = "রিজার্ভ করে দোকানে নিন",
        trendingSearchesTitle = "জনপ্রিয় স্থানীয় অনুসন্ধান",
        sortAndFilter = "সাজান ও ফিল্টার করুন",
        applyFilters = "ফিল্টার প্রয়োগ করুন",
        accountRoleTitle = "অ্যাকাউন্টের ভূমিকা",
        registeredCustomer = "নিবন্ধিত গ্রাহক",
        registeredShopkeeper = "নিবন্ধিত দোকানদার",
        customerLockedMessage = "গ্রাহক অ্যাকাউন্ট সরাসরি দোকানদার মোডে যেতে পারবে না। দোকান পরিচালনা করতে প্রথমে গ্রাহক অ্যাকাউন্ট থেকে সাইন আউট করুন।",
        shopkeeperLockedMessage = "এই অ্যাকাউন্টটি দোকানদার হিসেবে নিবন্ধিত। গ্রাহক অ্যাকাউন্ট ব্যবহার করতে সাইন আউট করুন।",
        signOutForShopkeeper = "গ্রাহক হিসেবে সাইন আউট করুন",
        accountAndContact = "অ্যাকাউন্ট ও যোগাযোগের তথ্য",
        fullName = "পুরো নাম",
        phoneNumberLabel = "ফোন নম্বর (পিকআপ যোগাযোগের জন্য)",
        saveProfile = "প্রোফাইল সংরক্ষণ করুন",
        signOut = "সাইন আউট",
        statSaved = "সংরক্ষিত",
        statPickups = "পিকআপ",
        statReviews = "রিভিউ",
        shopkeeperHub = "দোকানদার হাব",
        registerMyShop = "আমার দোকান নিবন্ধন করুন",
        categoryNames = mapOf(
            "cat_groceries" to "মুদি ও খাদ্য",
            "cat_electronics" to "ইলেকট্রনিক্স ও মোবাইল",
            "cat_computers" to "কম্পিউটার হার্ডওয়্যার",
            "cat_hardware" to "হার্ডওয়্যার ও যন্ত্রপাতি",
            "cat_stationery" to "স্টেশনারি ও শিক্ষা",
            "cat_clothing" to "পোশাক ও ফ্যাশন",
            "cat_home" to "বাড়ি ও রান্নাঘর",
            "cat_auto" to "অটো পার্টস",
            "cat_books" to "বই ও খেলনা",
            "cat_sports" to "খেলাধুলা ও বিবিধ"
        )
    )

    AppLanguage.TAMIL -> FindzoStrings(
        tagline = "எதையும் கண்டறியுங்கள். அருகிலேயே.",
        signInHeadline = "அருகிலுள்ள உள்ளூர் கடைகளில் பொருட்களைக் கண்டறியவும்",
        signInSubtitle = "உண்மையான உள்ளூர் இருப்பைப் பார்த்து, விலையை ஒப்பிட்டு, கடையில் பெற முன்பதிவு செய்யுங்கள்.",
        chooseAccountRole = "கணக்கு வகையைத் தேர்ந்தெடுக்கவும்",
        roleLockedNotice = "வாடிக்கையாளர் கணக்குகள் வெளியேறாமல் கடைக்காரர் பயன்முறைக்கு மாற முடியாது.",
        customerLabel = "வாடிக்கையாளர்",
        customerRoleDesc = "அருகிலுள்ள பொருட்களைத் தேடுங்கள், விலையை ஒப்பிட்டு முன்பதிவு செய்யுங்கள்",
        shopkeeperLabel = "கடைக்காரர்",
        shopkeeperRoleDesc = "உங்கள் கடையைப் பதிவு செய்து, இருப்பு மற்றும் முன்பதிவுகளை நிர்வகிக்கவும்",
        signInWithGoogle = "Google மூலம் உள்நுழையவும்",
        signingIn = "உள்நுழைகிறது...",
        languageLabel = "மொழி",
        chooseLanguageTitle = "ஆப் மொழியைத் தேர்ந்தெடுக்கவும்",
        chooseLanguageSubtitle = "Findzo-க்கு உங்கள் விருப்ப மொழியைத் தேர்வுசெய்க",
        languageUpdatedPrefix = "மொழி மாற்றப்பட்டது:",
        navHome = "முகப்பு",
        navShops = "கடைகள்",
        navSaved = "சேமித்தவை",
        navPickups = "பிக்கப்",
        navProfile = "சுயவிவரம்",
        navDashboard = "டாஷ்போர்டு",
        navProducts = "பொருட்கள்",
        navRequests = "கோரிக்கைகள்",
        navMyShop = "என் கடை",
        findzoNearby = "Findzo அருகில்",
        searchPlaceholder = "நீங்கள் என்ன தேடுகிறீர்கள்?",
        categoriesTitle = "பிரிவுகள்",
        allCategories = "அனைத்து பிரிவுகள்",
        recentlySearched = "சமீபத்திய தேடல்கள்",
        featuredShops = "சிறப்பு உள்ளூர் கடைகள்",
        featuredShopsSubtitle = "தெளிவாகக் குறிக்கப்பட்ட விளம்பரங்கள்",
        nearbyPopularShops = "அருகிலுள்ள பிரபல கடைகள்",
        nearbyPopularShopsSubtitle = "மிக அருகிலுள்ளபடி வரிசைப்படுத்தப்பட்டது",
        popularProducts = "அருகிலுள்ள பிரபல பொருட்கள்",
        popularProductsSubtitle = "ஒப்பிட்டு முன்பதிவு செய்ய பொருளைத் தட்டவும்",
        recentlyAddedProducts = "சமீபத்தில் சேர்க்கப்பட்டவை",
        recentlyAddedSubtitle = "உள்ளூர் கடைகளின் புதிய இருப்பு",
        reset = "மீட்டமை",
        noMatchesFound = "அருகில் பொருத்தமானவை இல்லை",
        emptyCatalogTitle = "உங்கள் உள்ளூர் Findzo பட்டியல் தயாராக உள்ளது",
        emptyCatalogBody = "இன்னும் கடைகள் அல்லது பொருட்கள் சேர்க்கப்படவில்லை. உடனே பார்க்க மாதிரி கடைகளை ஏற்றவும், அல்லது கடைக்காரராக பதிவு செய்ய வெளியேறவும்.",
        loadStarterData = "மாதிரி கடைகள் மற்றும் பொருட்களை ஏற்றவும்",
        signOutToRegisterShop = "கடைக்காரராக பதிவு செய்ய வெளியேறவும்",
        spotlightBadge = "FINDZO உள்ளூர்",
        spotlightTitle = "அருகில் வாங்குங்கள்.\nஇன்றே பெறுங்கள்.",
        spotlightSubtitle = "உங்கள் பகுதி கடைகளின் உண்மையான விலை மற்றும் இருப்பை ஒப்பிடுங்கள்.",
        discoverNearbyShops = "அருகிலுள்ள கடைகளைப் பார்க்க",
        browseInStockNow = "கையிருப்பில் உள்ளவை",
        perkCompareTitle = "விலை ஒப்பீடு",
        perkCompareDesc = "சரியான மாடல் விலைகள்",
        perkStockTitle = "நேரடி இருப்பு",
        perkStockDesc = "கடைக்காரர் உறுதிசெய்தது",
        perkPickupTitle = "விரைவு பிக்கப்",
        perkPickupDesc = "முன்பதிவு செய்து பெறுங்கள்",
        trendingSearchesTitle = "பிரபல உள்ளூர் தேடல்கள்",
        sortAndFilter = "வரிசை & வடிகட்டி",
        applyFilters = "வடிகட்டிகளைப் பயன்படுத்து",
        accountRoleTitle = "கணக்கு வகை",
        registeredCustomer = "பதிவு செய்யப்பட்ட வாடிக்கையாளர்",
        registeredShopkeeper = "பதிவு செய்யப்பட்ட கடைக்காரர்",
        customerLockedMessage = "வாடிக்கையாளர் கணக்குகள் நேரடியாக கடைக்காரர் பயன்முறைக்கு மாற முடியாது. கடையை நிர்வகிக்க முதலில் வெளியேறவும்.",
        shopkeeperLockedMessage = "இந்த கணக்கு கடைக்காரராக பதிவு செய்யப்பட்டுள்ளது. வாடிக்கையாளர் கணக்கில் உள்நுழைய வெளியேறவும்.",
        signOutForShopkeeper = "வாடிக்கையாளராக வெளியேறவும்",
        accountAndContact = "கணக்கு மற்றும் தொடர்பு விவரங்கள்",
        fullName = "முழு பெயர்",
        phoneNumberLabel = "தொலைபேசி எண்",
        saveProfile = "சுயவிவரத்தை சேமி",
        signOut = "வெளியேறு",
        statSaved = "சேமித்தவை",
        statPickups = "பிக்கப்",
        statReviews = "மதிப்புரைகள்",
        shopkeeperHub = "கடைக்காரர் மையம்",
        registerMyShop = "என் கடையை பதிவு செய்",
        categoryNames = mapOf(
            "cat_groceries" to "மளிகை & உணவு",
            "cat_electronics" to "மின்னணு & மொபைல்",
            "cat_computers" to "கணினி வன்பொருள்",
            "cat_hardware" to "வன்பொருள் & கருவிகள்",
            "cat_stationery" to "எழுதுபொருள் & கல்வி",
            "cat_clothing" to "ஆடை & ஃபேஷன்",
            "cat_home" to "வீடு & சமையலறை",
            "cat_auto" to "வாகன உதிரிபாகங்கள்",
            "cat_books" to "புத்தகங்கள் & பொம்மைகள்",
            "cat_sports" to "விளையாட்டு & பிற"
        )
    )

    AppLanguage.SPANISH -> FindzoStrings(
        tagline = "Encuentra todo. Muy cerca.",
        signInHeadline = "Descubre productos en tiendas locales cercanas",
        signInSubtitle = "Explora inventario local real, compara precios exactos y reserva para recoger en tienda.",
        chooseAccountRole = "Registrarse o iniciar sesión como",
        roleLockedNotice = "Las cuentas de cliente no pueden cambiar a comerciante sin cerrar sesión.",
        customerLabel = "Cliente",
        customerRoleDesc = "Busca productos cercanos, compara precios y reserva recogida",
        shopkeeperLabel = "Comerciante",
        shopkeeperRoleDesc = "Registra tu tienda física, gestiona stock y reservas",
        signInWithGoogle = "Iniciar sesión con Google",
        signingIn = "Iniciando sesión...",
        languageLabel = "Idioma",
        chooseLanguageTitle = "Seleccionar idioma",
        chooseLanguageSubtitle = "Elige tu idioma preferido para Findzo",
        languageUpdatedPrefix = "Idioma cambiado a",
        navHome = "Inicio",
        navShops = "Tiendas",
        navSaved = "Guardados",
        navPickups = "Recogidas",
        navProfile = "Perfil",
        navDashboard = "Panel",
        navProducts = "Productos",
        navRequests = "Solicitudes",
        navMyShop = "Mi tienda",
        findzoNearby = "Findzo Cerca",
        searchPlaceholder = "¿Qué estás buscando?",
        categoriesTitle = "Categorías",
        allCategories = "Todas las categorías",
        recentlySearched = "Búsquedas recientes",
        featuredShops = "Tiendas locales destacadas",
        featuredShopsSubtitle = "Promociones claramente etiquetadas",
        nearbyPopularShops = "Tiendas populares cercanas",
        nearbyPopularShopsSubtitle = "Ordenadas por proximidad",
        popularProducts = "Productos populares cercanos",
        popularProductsSubtitle = "Toca un artículo para comparar modelos y reservar",
        recentlyAddedProducts = "Productos añadidos recientemente",
        recentlyAddedSubtitle = "Stock fresco de tiendas locales",
        reset = "Restablecer",
        noMatchesFound = "No se encontraron resultados cercanos",
        emptyCatalogTitle = "Tu catálogo local de Findzo está listo",
        emptyCatalogBody = "Aún no hay tiendas ni productos listados. Carga tiendas iniciales para explorar ahora, o cierra sesión para registrar una cuenta de comerciante.",
        loadStarterData = "Cargar tiendas y productos iniciales",
        signOutToRegisterShop = "Cerrar sesión para registrar tienda",
        spotlightBadge = "FINDZO LOCAL",
        spotlightTitle = "Compra cerca.\nRecoge hoy.",
        spotlightSubtitle = "Compara precios reales y stock en vivo en tiendas de tu barrio.",
        discoverNearbyShops = "Descubrir tiendas cercanas",
        browseInStockNow = "Ver disponibles ahora",
        perkCompareTitle = "Compara precios",
        perkCompareDesc = "Mismo modelo en tiendas",
        perkStockTitle = "Stock en vivo",
        perkStockDesc = "Confirmado por comercios",
        perkPickupTitle = "Recogida rápida",
        perkPickupDesc = "Reserva y recoge sin fila",
        trendingSearchesTitle = "Búsquedas locales populares",
        sortAndFilter = "Ordenar y filtrar",
        applyFilters = "Aplicar filtros",
        accountRoleTitle = "Rol de la cuenta",
        registeredCustomer = "Cliente registrado",
        registeredShopkeeper = "Comerciante registrado",
        customerLockedMessage = "Las cuentas de cliente no pueden cambiar directamente a comerciante. Para gestionar una tienda física, cierra sesión primero.",
        shopkeeperLockedMessage = "Esta cuenta está registrada como comerciante. Cierra sesión para entrar con una cuenta de cliente.",
        signOutForShopkeeper = "Cerrar sesión como cliente",
        accountAndContact = "Cuenta y contacto",
        fullName = "Nombre completo",
        phoneNumberLabel = "Teléfono (para coordinar recogida)",
        saveProfile = "Guardar perfil",
        signOut = "Cerrar sesión",
        statSaved = "Guardados",
        statPickups = "Recogidas",
        statReviews = "Reseñas",
        shopkeeperHub = "Centro de Comerciante",
        registerMyShop = "Registrar mi tienda",
        categoryNames = mapOf(
            "cat_groceries" to "Comestibles y comida",
            "cat_electronics" to "Electrónica y móviles",
            "cat_computers" to "Informática",
            "cat_hardware" to "Ferretería y herramientas",
            "cat_stationery" to "Papelería y educación",
            "cat_clothing" to "Ropa y moda",
            "cat_home" to "Hogar y cocina",
            "cat_auto" to "Accesorios de auto",
            "cat_books" to "Libros y juguetes",
            "cat_sports" to "Deportes y varios"
        )
    )
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }
val LocalAppStrings = staticCompositionLocalOf { stringsFor(AppLanguage.ENGLISH) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectorSheet(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = strings.chooseLanguageTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.chooseLanguageSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            AppLanguage.entries.forEach { lang ->
                val selected = lang == currentLanguage
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onSelectLanguage(lang)
                            onDismiss()
                        }
                        .testTag("language_option_${lang.code}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = lang.shortBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = lang.nativeName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = lang.englishName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
