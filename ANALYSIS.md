# TUBE HOME (`TubeHome_v102.apk`) — আর্কিটেকচার ও টেকনিক্যাল বিশ্লেষণ রিপোর্ট

এই রিপোর্টটি `TubeHome_v102.apk` (ডিকম্পাইলকৃত সোর্স/রিসোর্স/ম্যানিফেস্ট) বিশ্লেষণ করে সিনিয়র Android আর্কিটেক্টের দৃষ্টিকোণ থেকে তৈরি করা হয়েছে। কোনো সিক্রেট/API কী বা লাইসেন্স চেক বাইপাস বা এক্সট্র্যাক্ট করা হয়নি।

---

## ১. পরিচিতি: অ্যাপের উদ্দেশ্য, টার্গেট ইউজার, min/target SDK

- **অ্যাপের নাম:** TUBE HOME (**নিশ্চিত** — `res/values/strings.xml`: `app_name = "TUBE HOME"`, `u3/m.smali`: `"TUBE HOME v1.0.2 (Build 102) • Production Certified"`)
- **প্যাকেজ নেম ও ভার্সন:**
  - `package="com.tubehome.app"` (**নিশ্চিত** — `AndroidManifest.xml`)
  - ইন্টারনাল কোড প্যাকেজ: `com.cineverse.ultra` (**নিশ্চিত** — `AndroidManifest.xml`-এ `TubeHomeApplication`, `MainActivity`, `CastOptionsProvider`)
  - `versionCode: 102`, `versionName: 1.0.2` (**নিশ্চিত** — `apktool.yml`)
- **SDK ভার্সন:**
  - `minSdkVersion: 26` (Android 8.0 Oreo) (**নিশ্চিত** — `apktool.yml`)
  - `targetSdkVersion: 35` (Android 15) (**নিশ্চিত** — `apktool.yml`)
  - `compileSdkVersion: 35` (Android 15) (**নিশ্চিত** — `AndroidManifest.xml`)
- **অ্যাপের উদ্দেশ্য:** মুভি, ওয়েব সিরিজ, অ্যানিমে এবং শর্ট ক্লিপস স্ট্রিমিং অ্যাপ (বিশেষত 4K/Ultra HD এবং হিন্দি ডাবড/ডুয়াল অডিও কন্টেন্ট ফোকাসড), যেখানে Chromecast সাপোর্ট, ক্লিপস (Reels/Shorts-এর মতো ভার্টিক্যাল প্লেয়ার), ওয়াচলিস্ট, ওয়াচ হিস্ট্রি এবং বায়োমেট্রিক অ্যাপ লক রয়েছে (**নিশ্চিত** — `A3/R0.smali`, `A3/J0.smali`, `A3/C.smali`, `y3/c.smali`, `com/cineverse/ultra/model/MediaType.smali`)।
- **টার্গেট ইউজার:** ভারতীয়/দক্ষিণ এশীয় দর্শক যারা হিন্দি ডাবড ও ইংরেজি (Hollywood, Bollywood, Marvel/DC, Sci-Fi, Series, Anime) কন্টেন্ট মোবাইল ও Android TV/Chromecast-এ স্ট্রিম করতে চান (**নিশ্চিত** — `z3/B.smali`-তে ইংরেজি ও হিন্দি দ্বিভাষিক UI, `A3/F0.smali` ও `A3/R0.smali`-তে `"Hindi Dubbed"`, `"Bollywood"`, `"Hollywood in Hindi"` ক্যাটাগরি; **অনুমান** — নির্দিষ্ট বয়স/দেশ ভিত্তিক ডেমোগ্রাফিক)।

---

## ২. টেক স্ট্যাক: ভাষা, UI ফ্রেমওয়ার্ক, লাইব্রেরি, আর্কিটেকচার

- **প্রোগ্রামিং ভাষা:** Kotlin (কো-রুটিন `kotlinx-coroutines` 1.9.0, Kotlin Metadata ও `DebugProbesKt.bin` বিদ্যমান) (**নিশ্চিত** — `unknown/META-INF/kotlinx_coroutines_*.version`, `apk` রুট)।
- **বিল্ড টুল:** Android Gradle Plugin (AGP) `8.7.3`, R8/ProGuard মিনিফিকেশন ও অবফাস্কেশন চালু (UI ক্লাসসমূহ `u3`, `z3`, `A3`, `B3`, `C3` ইত্যাদি শর্ট নামে অবফাস্কেটেড) (**নিশ্চিত** — `app-metadata.properties`, `smali/` ডিরেক্টরি স্ট্রাকচার)।
- **UI ফ্রেমওয়ার্ক:**
  - **Jetpack Compose** (`1.7.5`) + **Material 3** (`1.3.1`) + Material Icons Extended (`1.7.5`) (**নিশ্চিত** — `META-INF/androidx.compose.*.version`)।
  - সিঙ্গেল-অ্যাক্টিভিটি আর্কিটেকচার: `MainActivity` (`androidx.fragment.app.FragmentActivity` সাবক্লাস, `BiometricPrompt` সাপোর্টের জন্য) (**নিশ্চিত** — `MainActivity.smali`)।
- **প্রধান লাইব্রেরি ও সংস্করণ:**
  - **Media3 / ExoPlayer:** `androidx.media3.*` (DASH `.mpd`, HLS `.m3u8`, `PlaybackParameters`, `LoudnessEnhancer` ভয়েস বুস্টার সহ) (**নিশ্চিত** — `smali/androidx/media3/`, `y3/c.smali`)।
  - **নেটওয়ার্কিং:** `OkHttp3` (`smali/okhttp3/`), `Gson` (`smali/com/google/gson/`) (**নিশ্চিত** — সরাসরি ডাইরেক্ট কল; Retrofit পাওয়া যায়নি)।
  - **ইমেজ লোডিং:** `Coil` (`TubeHomeApplication` ইমপ্লিমেন্ট করে `Lf3/f;` যা `ImageLoaderFactory`) (**নিশ্চিত** — `smali/coil/`, `TubeHomeApplication.smali`)।
  - **লোকাল ডাটাবেস:** `Room` (`2.6.1`) + SQLite (`2.4.0`) (**নিশ্চিত** — `META-INF/androidx.room_*.version`, `AppDatabase_Impl.smali`)।
  - **ব্যাকগ্রাউন্ড টাস্ক:** `WorkManager` (`2.10.0`) (**নিশ্চিত** — `META-INF/androidx.work_*.version`, `NewMovieWorker.smali`)।
  - **কাস্টিং:** Google Play Services Cast Framework + `androidx.mediarouter` (`1.6.0`) + `androidx.media` (`1.7.0`) (**নিশ্চিত** — `AndroidManifest.xml`, `CastOptionsProvider.smali`)।
  - **সিকিউরিটি ও বায়োমেট্রিক্স:** `androidx.biometric` (`1.2.0-alpha05`), `androidx.security:security-crypto` (`1.1.0-alpha06`), Java `AES/GCM/NoPadding` ও `SHA-256` (`CryptoEngine.smali`) (**নিশ্চিত** — `META-INF/`, `CryptoEngine.smali`, `BiometricLockHelper.smali`)।
  - **অন্যান্য Jetpack:** `Lifecycle` (`2.8.7`), `Activity Compose` (`1.9.3`), `Core KTX` (`1.15.0`), `AppCompat` (`1.6.1`), `ProfileInstaller` (`1.3.1`), `Startup Runtime` (`1.1.1`) (**নিশ্চিত** — `META-INF/*.version`)।
- **আর্কিটেকচার প্যাটার্ন:**
  - সিঙ্গেল-অ্যাক্টিভিটি (`MainActivity`) + Compose স্টেট-বেসড নেভিগেশন (`AnimatedContent` / `Crossfade` / স্টেট ভ্যারিয়েবল) — কোনো `androidx.navigation` (`NavHost`) পাওয়া যায়নি (**নিশ্চিত** — `smali/androidx/`-এ `navigation` অনুপস্থিত, `u3/m.smali` ও `u3/t.smali`-এ স্টেট-চালিত রেন্ডারিং)।
  - ফিচার-লেয়ার ভিত্তিক প্যাকেজ (`api`, `model`, `db`, `security`, `cast`, `download`, `notifications`) + কম্পোজেবল স্টেট হোল্ডার (`HomeStateManager`, `SearchPagination`, `CinePlayer`) (**নিশ্চিত** — `smali/com/cineverse/ultra/` ও `A3/F0.smali`, `A3/B2.smali`, `y3/c.smali`)।
  - কোনো DI ফ্রেমওয়ার্ক (Hilt/Dagger/Koin) ব্যবহৃত হয়নি; ম্যানুয়াল সিঙ্গেলটন (`INSTANCE` অবজেক্ট) ও ডিরেক্ট ইনস্ট্যান্সিয়েশন ব্যবহৃত হয়েছে (**নিশ্চিত** — `MainActivity.smali`-এ `new MovieBoxApiService()`, `DeviceIdentityManager.INSTANCE`)।

---

## ৩. সব স্ক্রিনের তালিকা ও নেভিগেশন ম্যাপ

### স্ক্রিনের তালিকা (**নিশ্চিত** — UI টেক্সট ও কম্পোজেবল কল থেকে):
1. **Splash Screen** (`u3/m.smali`, `u3/t.smali`): `"TUBE HOME"`, `"Verifying Integrity & Catalog..."`
2. **Security Lockdown / Force Update / Maintenance Screen** (`A3/J0.smali`, `FirebaseConfigManager$verifyAndSync$2.smali`): অখণ্ডতা ভঙ্গ, সার্ভার লকডাউন, মেইনটেন্যান্স বা ফোর্স আপডেট স্ক্রিন।
3. **Terms of Service & Privacy Onboarding Screen/Dialog** (`z3/B.smali`, `u3/t.smali`): প্রথমবার চালুতে ইংরেজি/হিন্দি টগলসহ শর্তাবলী গ্রহণ।
4. **Biometric / PIN Unlock Screen** (`u3/d.smali`, `u3/a.smali`): অ্যাপ লক চালু থাকলে প্রদর্শিত হয়।
5. **Main Shell (Bottom Navigation + Persistent Mini Player)** (`z3/e.smali`, `u3/t.smali`): ৫টি ট্যাব ও মিনি-প্লেয়ার ওভারলে:
   - **Tab 0 — Home** (`A3/F0.smali`, `A3/Z1.smali`, `A3/h0.smali`)
   - **Tab 1 — Clips** (`A3/E.smali`, `A3/C.smali`)
   - **Tab 2 — Search** (`A3/N.smali`, `A3/B2.smali`, `A3/z2.smali`)
   - **Tab 3 — My List** (`A3/G.smali`, `A3/h0.smali`, `v3/h.smali`)
   - **Tab 4 — Profile & Settings** (`A3/R0.smali`, `z3/t.smali`)
6. **Movie / Series Detail Screen** (`A3/l1.smali`, `A3/S2.smali`, `A3/I1.smali`): মুভি/সিরিজের বিস্তারিত, সিজন ও এপিসোড লিস্ট, অডিও/সাবটাইটেল/শেয়ার অপশন।
7. **Fullscreen Video Player Screen** (`A3/S1.smali`, `A3/U1.smali`, `A3/G.smali`, `y3/c.smali`): ল্যান্ডস্কেপ/ফুলস্ক্রিন ExoPlayer HUD, কোয়ালিটি/অডিও/স্পিড/ফ্রেমিং/ভয়েস বুস্টার/লক/নেক্সট এপিসোড/কাস্ট কন্ট্রোল।
8. **Modals / Bottom Sheets / Guides:**
   - Chromecast / Google TV Connection Guide (`A3/A.smali`, `A3/s1.smali`, `A3/G.smali`)
   - Security & Privacy Charter / Policy Viewer (`A3/G.smali`, `assets/tubehome_security_charter.pdf`, `assets/tubehome_policy.pdf`)
   - Clear My List Confirmation Dialog (`A3/G.smali`)
   - Audio Language / Stream Quality / Playback Speed / Framing Mode / Season Selector Sheets (`A3/x1.smali`, `A3/y1.smali`, `A3/B1.smali`, `A3/l1.smali`)

### নেভিগেশন ম্যাপ (**নিশ্চিত** — `u3/m.smali`, `u3/t.smali`, `MainActivity.smali`):

```text
[App Launch / Deep Link (tubehome://movie) / Notification (extra_target_movie_id)]
       │
       ▼
  [Splash Screen] ──(Integrity / Firebase Check)──► [Lockdown / Force Update / Maintenance Screen]
       │ (Passed)
       ▼
  [Terms & Privacy Screen] (যদি has_accepted_terms_and_privacy == false)
       │ (Accepted)
       ▼
  [Biometric Lock Screen] (যদি App Lock এনাবল থাকে)
       │ (Unlocked)
       ▼
  [Main Shell + Bottom Nav Bar] ◄───► [Persistent Mini Player Bar] ──(Expand)──► [Fullscreen Player]
   ├── Home Tab ──────────(Card/Banner Tap)──► [Detail Screen] ──(Play/Episode)──► [Fullscreen Player]
   ├── Clips Tab ─────────(Watch Full / Info)──► [Detail / Fullscreen Player]
   ├── Search Tab ────────(Result Tap)────────► [Detail Screen]
   ├── My List Tab ───────(Saved/History Tap)─► [Detail Screen / Player]
   └── Profile/Settings ──(Cast Guide / Charter / Toggles)──► [Sheets / Telegram Intent]
```

---

## ৪. প্রতিটি স্ক্রিন: লেআউট, বাটন, ইনপুট, অ্যাকশন এবং Loading/Empty/Error অবস্থা

### ৪.১ Splash Screen (`u3/m.smali`, `u3/t.smali`)
- **লেআউট ও উপাদান:** ডার্ক ব্যাকগ্রাউন্ড (`LB3/a;->a`), অ্যাপ লোগো/টাইটেল `"TUBE HOME"`, প্রোগ্রেস/স্ট্যাটাস টেক্সট `"Verifying Integrity & Catalog..."`, নিচে `"TUBE HOME v1.0.2 (Build 102) • Production Certified"` (**নিশ্চিত**)।
- **ইন্টারঅ্যাকশন:** কোনো ইউজার বাটন নেই; অটোমেটিক `AppIntegrityShield` ও `FirebaseConfigManager.verifyAndSync` এবং হোম ফিড প্রি-লোডিং চালায় (**নিশ্চিত**)।
- **Loading/Error:** লোডিং অবস্থায় `splashCrossfade` অ্যানিমেশন দেখায়; এরর বা লকডাউন হলে সরাসরি `A3/J0.smali` লকডাউন স্ক্রিনে পাঠায় (**নিশ্চিত**)।

### ৪.২ Lockdown / Maintenance / Force Update Screen (`A3/J0.smali`)
- **লেআউট ও বাটন:** টাইটেল (`"Update Required"` / `"Scheduled Maintenance"` / `"Service Notice"`), মেসেজ টেক্সট, অ্যাকশন বাটন: `"Download Update Now"`, `"Join Telegram for Live Status"`, `"Join Official Telegram"`, `"Check Server Status"` (**নিশ্চিত**)।
- **ক্লিক অ্যাকশন:** `"Download Update Now"` চাপলে `update_download_url` ওপেন করে (**অনুমান** — ব্রাউজার ইন্টেন্ট); `"Join Telegram..."` চাপলে `t.me`/`telegram.me` লিংক `org.telegram.messenger` বা ব্রাউজারে খোলে (`z3/x.smali`) (**নিশ্চিত**); `"Check Server Status"` পুনরায় Firebase sync করে (**অনুমান**)।

### ৪.৩ Terms & Privacy Screen (`z3/B.smali`)
- **লেআউট ও ইনপুট:** হেডার `"Terms of Service & Privacy"` (হিন্দি টগল করলে `"नियम एवं गोपनीयता"`), ভাষা সুইচার (`en` / `hi`), ট্যাগলাইন `"Simple, secure & 100% private"`, চেকবক্স `"I understand and agree to the terms"`, কনফার্ম বাটন (**নিশ্চিত**)।
- **অ্যাকশন:** চেকবক্স টিক দিয়ে কনফার্ম করলে `tubehome_prefs`-এ `has_accepted_terms_and_privacy = true` সেভ হয় এবং মূল অ্যাপে প্রবেশ করে (**নিশ্চিত** — `u3/t.smali`)।

### ৪.৪ Biometric Unlock Screen (`u3/d.smali`, `u3/a.smali`)
- **লেআউট ও বাটন:** `"Unlock TUBE HOME"`, সাবটাইটেল `"Verify fingerprint or device pattern/PIN"`, বাটন `"Tap to Unlock"` (**নিশ্চিত**)।
- **অ্যাকশন:** `BiometricPrompt` ট্রিগার করে ফিঙ্গারপ্রিন্ট বা ডিভাইস PIN/Pattern যাচাই করে; সফল হলে Main Shell দেখায় (**নিশ্চিত**)।

### ৪.৫ Home Screen (`A3/F0.smali`, `A3/Z1.smali`, `A3/h0.smali`, `A3/s1.smali`)
- **লেআউট:**
  - টপ হেডার: `"Tube Home"` ব্র্যান্ডিং, কাস্ট আইকন (`"Cast"`), নোটিফিকেশন আইকন (`"Notifications"`), সার্চ/ফিল্টার শর্টকাট (**নিশ্চিত** — `A3/G.smali`, `A3/Z1.smali`)।
  - হিরো ব্যানার ক্যারোসেল (`HorizontalPager`): ব্যাকড্রপ ইমেজ, `"4K HDR • DOLBY ATMOS"` ব্যাজ, `"Play"` / `"Play S1:E1"` বাটন, `"My List"` / `"In List"` টগল বাটন (**নিশ্চিত** — `A3/h0.smali`, `A3/G.smali`)।
  - হরাইজন্টাল কন্টেন্ট রো (`LazyRow`): `Latest`, `Blockbusters`, `Series`, `Hindi`, `Marvel`, `DC`, `Indian`, `Sci-Fi` ক্যাটাগরি (`C3/a.smali`, `A3/F0.smali`)।
  - টেলিগ্রাম কমিউনিটি ব্যানার কার্ড: `"Telegram Channel & Updates"`, `"Join Telegram"` বাটন (`A3/Z1.smali`, `z3/d.smali`)।
- **Loading/Empty/Error:**
  - অফলাইন/ক্যাশ: প্রথমে `home_feed_cache.json` থেকে ডেটা লোড করে; ইন্টারনেট না থাকলে `"NO INTERNET CONNECTION"` / `"No Internet Connection • Connect to Wi-Fi"` ব্যানার দেখায় (`A3/G.smali`, `A3/Q2.smali`) (**নিশ্চিত**)।
  - ইন্টারনেট ফিরে এলে `"Internet connected! Loading..."` (`A3/V0.smali`) দেখিয়ে সিঙ্ক করে (**নিশ্চিত**)।
  - ব্যর্থ হলে `"Tap to Retry"` বা `"Retry"` বাটন দেখায় (`A3/J.smali`) (**নিশ্চিত**)।

### ৪.৬ Clips Screen (`A3/E.smali`, `A3/C.smali`)
- **লেআউট:** `VerticalPager` ভিত্তিক TikTok/Reels-স্টাইল ফুল-স্ক্রিন শর্ট ক্লিপ প্লেয়ার (`ExoPlayer` প্রিলোডার `ClipsPreloader` সহ) (**নিশ্চিত** — `A3/C.smali`, `A3/b.smali`)।
- **বাটন ও অ্যাকশন:**
  - সাইড অ্যাকশন বার: `"Like"` / `"Liked"` (স্কেল অ্যানিমেশন `likeScale` সহ), `"My List"` / `"Added"` (Room ওয়াচলিস্টে সেভ), `"Share"` (`ShareSheet`), `"Muted"` মিউট/আনমিউট টগল (**নিশ্চিত** — `A3/C.smali`)।
  - ক্যাটাগরি/ফিল্টার চিপস: `Action`, `Marvel`, `Avengers`, `DC`, `Sci-Fi`, `Bollywood`, `Hollywood`, `Thriller` (`A3/E.smali`)।
- **Loading/Error:** ক্লিপ ফেচ ব্যর্থ হলে `"Error fetching clips"` লগ/স্টেট ও রিট্রাই হ্যান্ডলিং (**নিশ্চিত** — `A3/E.smali`)।

### ৪.৭ Search Screen (`A3/N.smali`, `A3/B2.smali`, `A3/z2.smali`)
- **লেআউট ও ইনপুট:** সার্চ টেক্সট ফিল্ড + `"Clear search"` বাটন, `"Trending Searches"` চিপস (`Avengers`, `Avatar`, `Interstellar`, `Oppenheimer`, `Dune`, `Batman`, `2025`, `Hollywood`, `Hollywood in Hindi`), `"Categories Filter"` (**নিশ্চিত** — `A3/N.smali`, `A3/n0.smali`, `A3/B2.smali`, `A3/A.smali`)।
- **কন্টেন্ট ফিল্টারিং:** `18+` এবং `Other / Low-Quality Content` সেকশন ইউজার প্রেফারেন্স (`ContentFilterManager`, `ContentQualityDetector`) অনুযায়ী ফিল্টার বা প্রদর্শিত হয় (**নিশ্চিত** — `A3/B2.smali`, `A3/c2.smali`)।
- **Loading/Empty/Error:**
  - `SearchPaginationState`: `isInitialLoading`, `isLoadingMore` (`"Loading more titles..."`), `isError` (`"Retry Search"`) (**নিশ্চিত** — `A3/i2.smali`, `A3/J.smali`)।

### ৪.৮ My List Screen (`A3/G.smali`, `A3/h0.smali`, `v3/h.smali`, `v3/e.smali`)
- **লেআউট ও বাটন:** সেভ করা মুভি/সিরিজের গ্রিড/লিস্ট এবং Watch History। হেডারে `"Clear All"` বাটন (`A3/J.smali`) যা চাপলে `"Clear My List?"` কনফার্মেশন ডায়ালগ দেখায় (`"This will remove all saved movies and watch history from your library and Home screen."`) (**নিশ্চিত** — `A3/G.smali`)।
- **অ্যাকশন:** কোনো কার্ডে চাপলে Detail স্ক্রিনে যায়; `"Remove"` চাপলে `"Removed from My List"` টোস্ট/স্ন্যাকবার দেখায় (`A3/N0.smali`) (**নিশ্চিত**)।
- **Empty State:** তালিকা খালি হলে খালি স্টেট UI দেখায় (**অনুমান** — `state_empty` স্ট্রিং এবং ডায়ালগ আচরণ থেকে, তবে নির্দিষ্ট empty-state টেক্সট স্ট্রিং হিসেবে পাওয়া যায়নি)।

### ৪.৯ Profile & Settings Screen (`A3/R0.smali`, `z3/t.smali`, `A3/G.smali`)
- **লেআউট ও সেটিংস আইটেম:**
  - `"PRIME MEMBER"` ব্যাজ/কার্ড (`A3/G.smali`)
  - `"App Lock (Biometrics & Pattern)"` সুইচ (`"Enable App Lock"` / `"Disable App Lock"`) (`A3/R0.smali`, `A3/c2.smali`)
  - `"New Release Notifications"` সুইচ (`A3/J0.smali`)
  - `"18+ Adult Content"` সুইচ (`A3/R0.smali`)
  - `"Other / Low-Quality Content"` সুইচ (`A3/R0.smali`)
  - `"Default Audio Language"` সিলেক্টর (`Hindi` / `English` ইত্যাদি) (`A3/R0.smali`, `A3/N.smali`)
  - `"Streaming Quality"` / `"Streaming Quality Preference"` সিলেক্টর (`A3/R0.smali`, `A3/N.smali`)
  - `"Cast & TV Streaming"` / `"Chromecast / Google TV Guide"` (`A3/W0.smali`, `A3/A.smali`)
  - `"Clear Media Cache"` (`A3/q1.smali`)
  - `"Security & Privacy Charter"` -> `"Open Charter"` (`A3/G.smali`)
  - `"Share with Friends"` (`A3/d2.smali`, `A3/s.smali`)

### ৪.১০ Movie / Series Detail Screen (`A3/l1.smali`, `A3/S2.smali`, `A3/G2.smali`, `A3/F1.smali`)
- **লেআউট ও বাটন:** পোস্টার/ব্যাকড্রপ, টাইটেল, রিলিজ ইয়ার, IMDb রেটিং, ডিউরেশন, জেনার, বর্ণনা; `"Play"` / `"Play Series"` বাটন, `"My List"` / `"In My List"` টগল, `"Share"` বাটন (**নিশ্চিত** — `A3/S2.smali`, `A3/G.smali`)।
- **সিরিজ ফিচার:** `"Select Season"` ড্রপডাউন/শিট (`"Season 1"`, `"X Seasons"`), এপিসোড লিস্ট (`"EP 1"`, `"Play Episode"` বাটন) (**নিশ্চিত** — `A3/l1.smali`, `A3/H1.smali`, `A3/G2.smali`)।
- **Error State:** `Outlined.ErrorOutline` আইকনসহ এরর/রিট্রাই স্টেট (`A3/l1.smali`) (**নিশ্চিত**)।

### ৪.১১ Fullscreen Video Player & Mini Player (`A3/S1.smali`, `A3/G.smali`, `z3/e.smali`, `y3/c.smali`)
- **মিনি প্লেয়ার (`z3/e.smali`):** নিচের বারে টাইটেল, Play/Pause বাটন, Expand বাটন ও `"Close Mini Player"` বাটন (**নিশ্চিত**)।
- **ফুলস্ক্রিন প্লেয়ার HUD (`A3/G.smali`, `A3/S1.smali`):**
  - টপ বার: `"Back"`, টাইটেল, `"Cast"` বাটন।
  - সেন্টার কন্ট্রোল: `"Seek Back 10 Seconds"`, Play/Pause, `"Seek Forward 10 Seconds"`।
  - বটম/সাইড কন্ট্রোল: `"Lock Screen"` (`"Locked"` + `"Double-tap to Unlock"`), `"Audio Language"`, `"Resolution Quality"`, `"Playback Speed"` (`1.0x (Normal)` ইত্যাদি), `"Voice Booster"` (`LoudnessEnhancer`), `"Toggle Mute"`, `"Framing Mode"`, `"Episodes"` / `"Next Episode"`, `"Save to My List"` (**নিশ্চিত** — `A3/G.smali`, `A3/A.smali`, `A3/B1.smali`, `y3/c.smali`)।
- **Loading/Error:** বাফারিং ও CDN মিরর অটো-ফলব্যাক (`"Falling back to mirror index..."`); সব মিরর ব্যর্থ হলে `"Playback stream temporarily unavailable. Tap Retry to reconnect to CDN."` ও `"Retry Connection"` বাটন (**নিশ্চিত** — `y3/b.smali`, `A3/W0.smali`, `A3/S1.smali`)।

---

## ৫. ফিচার তালিকা (ইনপুট, প্রসেস, আউটপুট)

| ID | ফিচার | ইনপুট | প্রসেস | আউটপুট | নিশ্চিত/অনুমান |
|---|---|---|---|---|---|
| F01 | রিমোট কনফিগ ও সিকিউরিটি সিঙ্ক | রিমোট সার্ভার কনফিগ JSON | `FirebaseConfigManager` JSON ফেচ করে `status`/`min_version_code` যাচাই করে ও `AES-256-GCM` দিয়ে `security_payload` ডিক্রিপ্ট করে `tubehome_sec_vault`-এ ক্যাশ করে | আনলকড স্টেট + অ্যাক্টিভ হোস্ট লিস্ট অথবা `LockdownState` | **নিশ্চিত** (`FirebaseConfigManager*.smali`, `CryptoEngine.smali`) |
| F02 | অ্যাপ ইন্টিগ্রিটি শিল্ড | ডিভাইস এনভায়রনমেন্ট, প্রক্সি, `/proc/self/maps`, APK সিগনেচার | `AppIntegrityShield` ডিবাগার, Frida/Xposed, MITM প্রক্সি/প্যাকেজ এবং SHA-256 সিগনেচার চেক করে | `IntegrityResult(isSafe, violationReason)` | **নিশ্চিত** (`AppIntegrityShield.smali`) |
| F03 | বায়োমেট্রিক/পিন অ্যাপ লক | ফিঙ্গারপ্রিন্ট / ডিভাইস PIN/Pattern | `BiometricLockHelper` `BiometricPrompt` দেখায় এবং `tubehome_prefs`-এ লক স্টেট যাচাই করে | অ্যাপ আনলক বা অ্যাক্সেস ব্লক | **নিশ্চিত** (`BiometricLockHelper.smali`) |
| F04 | হোম ফিড ও ক্যাটাগরি ব্রাউজিং | ট্যাব আইডি, পেজ নম্বর, ক্যাশ ফাইল | `MovieBoxApiService.getHomepageFeed` এপিআই থেকে ব্যানার ও সেকশন আনে; `home_feed_cache.json`-এ সেভ/লোড করে | `HomepageFeed` (হিরো ব্যানার + ক্যাটাগরি রো) | **নিশ্চিত** (`MovieBoxApiService$getHomepageFeed$2.smali`, `C3/a.smali`) |
| F05 | সার্চ ও পেজিনেশন | সার্চ কুয়েরি, পেজ, ফিল্টার | `MovieBoxApiService.search` কল করে `ContentFilterManager` ও `ContentQualityDetector` দিয়ে 18+/Other ফিল্টার করে | পেজিনেটেড `MediaItem` লিস্ট | **নিশ্চিত** (`MovieBoxApiService$search$2.smali`, `A3/B2.smali`) |
| F06 | কন্টেন্ট ডিটেইল ও এপিসোড | `subjectId`, `MediaItem` | `getDetails` ও `/wefeed-mobile-bff/subject-api/season-info` থেকে সিজন ও এপিসোড ফেচ করে | সম্পূর্ণ মেটাডাটা, সিজন ও এপিসোড লিস্ট | **নিশ্চিত** (`MovieBoxApiService$getDetails$2.smali`) |
| F07 | স্ট্রিমিং প্লেব্যাক ও মিরর ফলব্যাক | `subjectId`, `season`, `episode` | `getStreamSources` থেকে স্ট্রিম URL (MP4/HLS/DASH) ও `Referer` নেয়; `ExoPlayer` প্লে করে এবং এরর হলে পরের মিররে যায় | অ্যাডাপ্টিভ ভিডিও/অডিও প্লেব্যাক + পজিশন সেভ | **নিশ্চিত** (`MovieBoxApiService$getStreamSources$2.smali`, `y3/c.smali`, `y3/b.smali`) |
| F08 | অডিও ট্র্যাক, স্পিড ও ভয়েস বুস্টার | ইউজার সিলেকশন (ভাষা, স্পিড, গেইন) | `ExoPlayer` ট্র্যাক ও `PlaybackParameters` আপডেট করে এবং `LoudnessEnhancer` অডিও সেশনে যুক্ত করে | পছন্দের ভাষা, স্পিড ও বুস্টেড ভয়েস | **নিশ্চিত** (`y3/c.smali`, `A3/B1.smali`) |
| F09 | শর্ট ক্লিপস (Vertical Feed) | ক্যাটাগরি চিপ ও সোয়াইপ জেসচার | `VerticalPager` + `ClipsPreloader` দিয়ে ক্লিপ প্রিলোড ও অটো-প্লে করে | মসৃণ শর্ট ভিডিও স্ট্রিমিং + লাইক/সেভ | **নিশ্চিত** (`A3/C.smali`, `A3/E.smali`, `A3/b.smali`) |
| F10 | ওয়াচলিস্ট ও ওয়াচ হিস্ট্রি | `MediaItem`, প্লেব্যাক পজিশন | `Room` (`AppDatabase`) টেবিল `watchlist` ও `watch_history`-তে CRUD অপারেশন চালায় | অফলাইনেও সেভড লিস্ট ও Resume পজিশন | **নিশ্চিত** (`AppDatabase_Impl.smali`, `v3/*.smali`, `A3/h1.smali`) |
| F11 | Chromecast / Google TV কাস্টিং | Wi-Fi Cast ডিভাইস ও মিডিয়া URL | `CastOptionsProvider` (`CC1AD845` ডিফল্ট মিডিয়া রিসিভার) দিয়ে সেশন ম্যানেজ করে | টিভিতে ভিডিও কাস্ট | **নিশ্চিত** (`CastOptionsProvider.smali`, `AndroidManifest.xml`) |
| F12 | ব্যাকগ্রাউন্ড রিলিজ নোটিফিকেশন | WorkManager ট্রিগার (অ্যাপ `onStop`-এ ১৮ মিনিট ডিলে ও পিরিয়ডিক) | `NewMovieWorker` লাইভ ফিড চেক করে নতুন ২০২৬ টাইটেল পেলে পোস্টারসহ নোটিফিকেশন দেয় (`delivered_notif_ids`-এ ডুপ্লিকেট আটকায়) | ডিপ-লিংকযুক্ত পুশ নোটিফিকেশন | **নিশ্চিত** (`NewMovieWorker.smali`, `MainActivity.smali`) |
| F13 | অফলাইন ডাউনলোড সার্ভিস (অসম্পূর্ণ/সাইলেন্ট) | `ACTION_DOWNLOAD_START/PAUSE/CANCEL` | `TubeHomeDownloadService` ও `downloads` Room টেবিল কোডে আছে কিন্তু ম্যানিফেস্টে সার্ভিস রেজিস্টার্ড নয় | কোডে থাকলেও রানটাইমে কাজ না করার কথা | **নিশ্চিত** (`TubeHomeDownloadService.smali`, `AndroidManifest.xml`) |
| F14 | পিকচার-ইন-পিকচার (PiP) | প্লেয়ার অ্যাক্টিভ থাকা অবস্থায় হোম/ব্যাক | `MainActivity` ম্যানিফেস্টে `supportsPictureInPicture="true"` ও `resizeableActivity="true"` সেট করা | ফ্লোটিং মিনি-উইন্ডো প্লেব্যাক | **নিশ্চিত** (`AndroidManifest.xml`) |

---

## ৬. ডেটা মডেল ও লোকাল স্টোরেজ

### ৬.১ কোড ডেটা মডেল (`com.cineverse.ultra.model`) — **নিশ্চিত**
- `MediaItem`: `id`, `title`, `releaseYear`, `posterUrl`, `backdropUrl`, `description`, `imdbScore`, `duration`, `genres`, `mediaType` (`MOVIE`, `SERIES`, `ANIME`, `LIVE_TV`), `seasonsCount`, `currentSeason`, `currentEpisode`, `episodeTitle`, `seasons`, `dubs`, `language`, `country`।
- `SeasonInfo` ও `EpisodeItem`: `episodeNumber`, `seasonNumber`, `title`, `duration`, `description`, `posterUrl`, `releaseDate`।
- `StreamSource`, `SubtitleTrack`, `DubTrack` (`subjectId`, `lanName`, `lanCode`, `isOriginal`), `FranchiseCollection` (`id`, `title`, `subtitle`, `bannerUrl`, `items`)।

### ৬.২ Room ডাটাবেস (`AppDatabase`, `T2/t.smali`) — **নিশ্চিত**
৩টি মূল টেবিল:
1. **`watchlist`:** `id` (PK), `title`, `releaseYear`, `posterUrl`, `backdropUrl`, `imdbScore`, `duration`, `genres`, `mediaType`, `addedAt`
2. **`watch_history`:** `id` (PK), `title`, `releaseYear`, `posterUrl`, `backdropUrl`, `imdbScore`, `durationMs`, `positionMs`, `progressPercent`, `lastWatchedAt`
3. **`downloads`:** `id` (PK), `title`, `releaseYear`, `posterUrl`, `localFilePath`, `downloadUrl`, `quality`, `audioLanguage`, `totalBytes`, `downloadedBytes`, `status`, `speedBytesPerSec`, `isEncrypted`, `createdAt`

### ৬.৩ SharedPreferences ও ফাইল ক্যাশ — **নিশ্চিত**
- `tubehome_prefs`: `has_accepted_terms_and_privacy`, `allow_18_plus`, `allow_other_content`, বায়োমেট্রিক লক, অডিও/কোয়ালিটি প্রেফারেন্স।
- `tubehome_sec_vault`: ডিক্রিপ্টেড সিকিউরিটি বান্ডেল (`cached_bundle`, `active_hosts`, `hmac_secret_hex`, `stream_referer`, `api_version_code`, `user_agent_format`)।
- `tubehome_device_vault`: স্পুফড ডিভাইস আইডেন্টিটি (`device_id`, `gaid`, `model`, `brand`, `os_version`, `build_id`, `spoofed_ip`)।
- `tubehome_session_vault`: ভিজিটর সেশন `token` ও `expiry_ms`।
- `tubehome_playback_positions`: এপিসোড/মুভি অনুযায়ী পজিশন ও ডিউরেশন (`_s`, `_e`, `_timestamp`, `_duration`)।
- `tubehome_notification_prefs` ও `tubehome_notification_center_prefs`: নোটিফিকেশন টগল ও `delivered_notif_ids`।
- `tubehome_telegram_identity_cache`: টেলিগ্রাম চ্যানেলের নাম ও লোগো ক্যাশ।
- `tubehome_banner_prefs`, `tubehome_home_session`: ব্যানার ও হোম সেশন স্টেট।
- ফাইল ক্যাশ: `home_feed_cache.json` (`C3/a.smali`, `C3/b.smali`) ও Coil ইমেজ ক্যাশ (`TubeHomeApplication.smali`)।

---

## ৭. নেটওয়ার্ক: কোন ধরনের সার্ভিস ও ব্যাকএন্ড দরকার

1. **রিমোট কনফিগ ও কিল-সুইচ ব্যাকএন্ড (Firebase):**
   - `FirebaseConfigManager` HTTP `GET` রিকোয়েস্টের মাধ্যমে Firebase থেকে JSON কনফিগ ফেচ করে যাতে `status`, `min_version_code`, `maintenance_mode`, `update_download_url` এবং `AES-256-GCM` এনক্রিপ্টেড `security_payload` থাকে (**নিশ্চিত** — `FirebaseConfigManager$verifyAndSync$2.smali`)।
2. **মিডিয়া ক্যাটালগ ও স্ট্রিমিং API (`MovieBoxApiService`):**
   - ডিক্রিপ্টেড বান্ডেল থেকে প্রাপ্ত একাধিক হোস্টে (`api4.aoneroom.com`, `api4sg.aoneroom.com`, `api6.aoneroom.com`, `api5.aoneroom.com`, `api3.aoneroom.com`, `api.inmoviebox.com`) হোস্ট রোটেশনসহ HTTP `GET`/`POST` কল করে (**নিশ্চিত** — `FirebaseConfigManager.smali`, `MovieBoxApiService$executeRequestInternal$2.smali`)।
   - এন্ডপয়েন্ট প্যাটার্ন: `/wefeed-mobile-bff/tab-operating?page=...`, `/wefeed-mobile-bff/subject-api/season-info?subjectId=...`, সেশন টোকেন (`x-user`), সার্চ, ডিটেইলস ও স্ট্রিম সোর্স (**নিশ্চিত** — `MovieBoxApiService*.smali`)।
   - স্ট্রিম প্লেব্যাকের জন্য `Referer` (যেমন `https://h5.aoneroom.com`), `User-Agent`, এবং CloudFront সাইনড পলিসি/কুকি (`CloudFront-Policy=`) ও CDN মিরর হ্যান্ডলিং রয়েছে (**নিশ্চিত** — `MovieBoxApiService.smali`, `FirebaseConfigManager.smali`)।
   - `https://sportslive.wine` স্ট্রিম সোর্স হ্যান্ডলারের মধ্যে উল্লেখ আছে (**নিশ্চিত** — `MovieBoxApiService$getStreamSources$2.smali`)।
3. **টেলিগ্রাম ওয়েব স্ক্র্যাপিং:**
   - `z3/v.smali` মোবাইল ব্রাউজার `User-Agent` ব্যবহার করে টেলিগ্রাম ইনভাইট লিংক থেকে `<meta property="og:title">` এবং `<meta property="og:image">` রেজেক্স দিয়ে স্ক্র্যাপ করে চ্যানেল নাম ও লোগো দেখায় (**নিশ্চিত**)।

---

## ৮. পারমিশন, সার্ভিস, রিসিভার এবং কেন লাগে

### পারমিশনসমূহ (`AndroidManifest.xml`) — **নিশ্চিত**
- `INTERNET` ও `ACCESS_NETWORK_STATE`: API কল, স্ট্রিমিং এবং `NetworkMonitor` (`ConnectivityManager.NetworkCallback`) দিয়ে অনলাইন/অফলাইন শনাক্ত করতে।
- `WAKE_LOCK`: ভিডিও প্লেব্যাক ও ব্যাকগ্রাউন্ড ওয়ার্কার চলাকালীন CPU/স্ক্রিন সজাগ রাখতে।
- `POST_NOTIFICATIONS`: Android 13+ এ নতুন মুভি রিলিজ ও ডাউনলোড নোটিফিকেশন দেখাতে।
- `ACCESS_WIFI_STATE` ও `CHANGE_WIFI_MULTICAST_STATE`: Chromecast / `MediaRouter` দিয়ে লোকাল Wi-Fi নেটওয়ার্কে টিভি ডিভাইস খুঁজতে।
- `FOREGROUND_SERVICE`: Cast `ReconnectionService`, WorkManager `SystemForegroundService` বা ডাউনলোড সার্ভিসের জন্য।
- `USE_BIOMETRIC` ও `USE_FINGERPRINT`: বায়োমেট্রিক অ্যাপ লকের (`BiometricPrompt`) জন্য।
- `RECEIVE_BOOT_COMPLETED`: ডিভাইস রিবুট হলে `WorkManager` জব রিসিডিউল করতে।

### সার্ভিস, রিসিভার ও প্রোভাইডার (`AndroidManifest.xml`) — **নিশ্চিত**
- **Cast:** `MediaIntentReceiver`, `ReconnectionService`
- **WorkManager:** `SystemAlarmService`, `SystemJobService`, `SystemForegroundService`, এবং ব্যাটারি/স্টোরেজ/নেটওয়ার্ক/বুট কনস্ট্রেইন্ট রিসিভারসমূহ (`ConstraintProxy$*`, `RescheduleReceiver`, `DiagnosticsReceiver`)
- **Room & Startup:** `MultiInstanceInvalidationService`, `InitializationProvider`, `ProfileInstallReceiver`
- **Google Play Services / DataTransport:** `GoogleApiActivity`, `TransportBackendDiscovery`, `JobInfoSchedulerService`, `AlarmManagerSchedulerBroadcastReceiver` (Cast SDK-এর ট্রানজিটিভ ডিপেন্ডেন্সি হিসেবে যুক্ত)

---

## ৯. অ্যানিমেশন ও ইন্টারঅ্যাকশন

- **স্ক্রিন ট্রানজিশন:** `AnimatedContent` ও `Crossfade` (`splashCrossfade`) দিয়ে স্প্ল্যাশ থেকে মেইন ও ট্যাব সুইচিং (**নিশ্চিত** — `u3/m.smali`, `u3/t.smali`)।
- **ভিডিও ও ব্যানার পেজার:**
  - হোম হিরো ব্যানারে `HorizontalPager` (**নিশ্চিত** — `A3/h0.smali`)।
  - ক্লিপস ট্যাবে `VerticalPager` (**নিশ্চিত** — `A3/C.smali`)।
- **মাইক্রো-ইন্টারঅ্যাকশন:**
  - `AnimatedVisibility` দিয়ে প্লেয়ার HUD, মিনি-প্লেয়ার, নো-ইন্টারনেট ব্যানার ও শিট দেখানো/লুকানো (**নিশ্চিত** — `A3/Q2.smali`, `A3/l1.smali`, `A3/s1.smali`)।
  - ক্লিপস ট্যাবে `likeScale` অ্যানিমেশন (**নিশ্চিত** — `A3/C.smali`)।
  - প্লেয়ার স্ক্রিনে স্ক্রিন-লক এবং আনলক করার জন্য `"Double-tap to Unlock"` জেসচার (**নিশ্চিত** — `A3/G.smali`)।

---

## ১০. ঝুঁকি: ট্র্যাকার, সন্দেহজনক আচরণ, অপ্রয়োজনীয় পারমিশন

1. **ক্লিয়ারটেক্সট ট্রাফিক কনফিগ কনফ্লিক্ট (মাঝারি ঝুঁকি — নিশ্চিত):**
   - `AndroidManifest.xml`-এ `android:usesCleartextTraffic="false"` থাকলেও `@xml/network_security_config`-এ `<base-config cleartextTrafficPermitted="true">` দেওয়া আছে! ফলে অ্যাপটি অসুরক্ষিত `http://` ট্রাফিক অনুমোদন করে।
2. **সেন্সিটিভ ভল্ট এনক্রিপশন না থাকা (উচ্চ ঝুঁকি — নিশ্চিত):**
   - ডিপেন্ডেন্সিতে `androidx.security:security-crypto` থাকলেও `FirebaseConfigManager`, `DeviceIdentityManager` ও `MovieBoxApiService` `EncryptedSharedPreferences`-এর বদলে সাধারণ `Context.getSharedPreferences()` ব্যবহার করে (`tubehome_sec_vault`, `tubehome_device_vault`, `tubehome_session_vault`)।
3. **ডিভাইস আইডেন্টিটি ও আইপি স্পুফিং (সন্দেহজনক আচরণ — নিশ্চিত):**
   - `DeviceIdentityManager` হার্ডকোডেড Redmi ডিভাইস মডেল ও ভুয়া ভারতীয় IP (`spoofed_ip`), ভুয়া `device_id` ও `gaid` তৈরি করে এবং HTTP 406/ব্লক পেলে আইডেন্টিটি রোটেট করে থার্ড-পার্টি API বাইপাস করার চেষ্টা করে।
4. **অরেজিস্টার্ড ফোরগ্রাউন্ড সার্ভিস ও অসম্পূর্ণ ডাউনলোড ফিচার (বাগ/ঝুঁকি — নিশ্চিত):**
   - `TubeHomeDownloadService` কোডে থাকলেও `AndroidManifest.xml`-এ `<service>` হিসেবে ডিক্লেয়ার করা নেই এবং `targetSdk 35`-এর জন্য প্রয়োজনীয় `FOREGROUND_SERVICE_DATA_SYNC` পারমিশন/টাইপও নেই। এটি রান করলে ক্র্যাশ হতে পারে।
5. **ব্যাকআপ নিষ্ক্রিয় ও অনানুষ্ঠানিক কন্টেন্ট সোর্স (আইনি/নীতিমালা ঝুঁকি — নিশ্চিত/অনুমান):**
   - `android:allowBackup="false"` (**নিশ্চিত**)। থার্ড-পার্টি ডোমেইন (`aoneroom.com`, `inmoviebox.com`, `sportslive.wine`) থেকে স্ট্রিমিং ও অটো-এপিসোড স্ক্র্যাপিং কপিরাইট ও Play Store নীতিমালার ঝুঁকি তৈরি করতে পারে (**অনুমান**)।
6. **এক্সিট নোটিফিকেশন স্প্যাম ঝুঁকি (মাঝারি ঝুঁকি — নিশ্চিত):**
   - `MainActivity.onStop()` প্রতিবার অ্যাপ বন্ধ করলে ১৮ মিনিট পর একটি `NewMovieWorker` নোটিফিকেশন শিডিউল করে, যা ইউজারের কাছে বিরক্তিকর হতে পারে।
7. **ট্র্যাকার:**
   - কোনো তৃতীয়-পক্ষ অ্যাড SDK (AdMob, Facebook) বা Firebase Analytics/Crashlytics পাওয়া যায়নি (**নিশ্চিত** — `smali/` ও `AndroidManifest.xml`)। তবে `com.google.android.datatransport` (`cct`) রয়েছে যা Google Play Services Cast SDK-এর সাথে যুক্ত (**অনুমান** — সরাসরি নিজস্ব ট্র্যাকার হিসেবে ব্যবহারের প্রমাণ পাওয়া যায়নি)।

---

## ১১. ফিচার চেকলিস্ট (F01 – F14)

- [ ] **F01:** রিমোট কনফিগ (Firebase/নিজস্ব সার্ভার) ও এনক্রিপ্টেড কনফিগ সিঙ্ক
- [ ] **F02:** অ্যাপ ইন্টিগ্রিটি, রুট/Frida/প্রক্সি ও সিগনেচার চেক (অপশনাল/কনফিগারেবল)
- [ ] **F03:** বায়োমেট্রিক ও ডিভাইস পিন অ্যাপ লক
- [ ] **F04:** হোম ফিড (হিরো ব্যানার ক্যারোসেল + ক্যাটাগরি রো + লোকাল JSON ক্যাশ)
- [ ] **F05:** সার্চ, ট্রেন্ডিং ট্যাগ, ক্যাটাগরি ফিল্টার ও পেজিনেশন + কন্টেন্ট ফিল্টার (18+/Other)
- [ ] **F06:** মুভি ও সিরিজ ডিটেইল স্ক্রিন (সিজন ও এপিসোড সিলেক্টরসহ)
- [ ] **F07:** Media3 ExoPlayer ভিডিও প্লেয়ার (HLS/DASH/MP4 + মিরর ফলব্যাক + মিনি প্লেয়ার)
- [ ] **F08:** অডিও ট্র্যাক সিলেকশন, প্লেব্যাক স্পিড ও ভয়েস বুস্টার (`LoudnessEnhancer`)
- [ ] **F09:** শর্ট ক্লিপস ফিড (`VerticalPager` + প্রিলোডিং + লাইক/বুকমার্ক/শেয়ার)
- [ ] **F10:** লোকাল Room ডাটাবেস (`watchlist`, `watch_history`, `downloads`)
- [ ] **F11:** Chromecast / Google TV কাস্টিং ও কানেকশন গাইড
- [ ] **F12:** WorkManager ব্যাকগ্রাউন্ড নিউ রিলিজ নোটিফিকেশন
- [ ] **F13:** অফলাইন ডাউনলোড ম্যানেজার (সঠিক ম্যানিফেস্ট সার্ভিস ও `FOREGROUND_SERVICE_DATA_SYNC` সহ)
- [ ] **F14:** Picture-in-Picture (PiP) ও ডিপ-লিংকিং (`tubehome://movie`)

---

## ১২. প্রস্তাবিত ডেভেলপমেন্ট ফেজ

1. **ফেজ ১: ফাউন্ডেশন ও কোর আর্কিটেকচার**
   - Gradle সেটআপ (Kotlin, Compose BOM, Material 3, Media3, Room, Coil, OkHttp, Hilt/Koin বা ক্লিন DI)।
   - কোর থিম, নেভিগেশন শেল (৫ ট্যাব + মিনি-প্লেয়ার স্লট), `NetworkMonitor`, `AppDatabase` (Room) ও `EncryptedSharedPreferences`।
2. **ফেজ ২: সিকিউরিটি, অনবোর্ডিং ও রিমোট কনফিগ**
   - Splash স্ক্রিন, রিমোট কনফিগ ও Lockdown/Force Update স্ক্রিন, Terms & Privacy স্ক্রিন, Biometric App Lock।
3. **ফেজ ৩: ক্যাটালগ, সার্চ ও ডিটেইলস**
   - API সার্ভিস লেয়ার ও ক্যাশিং, Home স্ক্রিন (ব্যানার + ক্যাটাগরি), Search স্ক্রিন (পেজিনেশন + ফিল্টার), Movie/Series Detail স্ক্রিন (সিজন/এপিসোড)।
4. **ফেজ ৪: ভিডিও প্লেয়ার, ক্লিপস ও কাস্টিং**
   - Fullscreen ExoPlayer HUD (কোয়ালিটি, অডিও ট্র্যাক, স্পিড, ভয়েস বুস্টার, স্ক্রিন লক, PiP), Persistent Mini Player, Vertical Clips ফিড, Chromecast ইন্টিগ্রেশন।
5. **ফেজ ৫: অফলাইন, নোটিফিকেশন ও পলিশ**
   - My List ও Watch History ম্যানেজমেন্ট, ফিক্সড `DownloadService` (Android 15 কমপ্লায়েন্ট), `NewMovieWorker` নোটিফিকেশন, Profile/Settings, স্ট্যাটিক অ্যানালাইসিস ও টেস্টিং।

---

## ১৩. তোমার জন্য প্রশ্ন (পরবর্তী ধাপের আগে সিদ্ধান্ত প্রয়োজন)

নতুন করে অ্যাপটি তৈরি বা রিবিল্ড করার আগে নিচের বিষয়গুলো নিশ্চিত করো:
1. **ব্যাকএন্ড ও কন্টেন্ট সোর্স:** আমরা কি একই ধরনের থার্ড-পার্টি API স্ট্রাকচার অনুসরণ করব, নাকি তোমার নিজস্ব/নতুন কোনো API বা ব্যাকএন্ড (যেমন TMDB + নিজস্ব স্ট্রিমিং সার্ভার) ব্যবহার করা হবে?
2. **সিকিউরিটি ও স্পুফিং:** `DeviceIdentityManager`-এর ডিভাইস/আইপি স্পুফিং এবং রিমোট কিল-সুইচ কি নতুন প্রজেক্টে রাখতে চাও, নাকি ক্লিন ও স্ট্যান্ডার্ড API অথেনটিকেশন ব্যবহার করবে?
3. **অফলাইন ডাউনলোড (`F13`):** মূল APK-তে ডাউনলোড সার্ভিসটি ম্যানিফেস্টে অসম্পূর্ণ ছিল—নতুন ভার্সনে কি ডাউনলোড ফিচারটি সম্পূর্ণভাবে চালু থাকবে?
4. **প্যাকেজ নেম ও নামকরণ:** নতুন অ্যাপের প্যাকেজ নেম কি `com.tubehome.app` থাকবে, নাকি ওয়ার্কস্পেস অনুযায়ী `noutube` বা অন্য কিছু হবে?
