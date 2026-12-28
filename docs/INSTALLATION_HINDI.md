# बिजली अलर्ट बिहार (Bijli Alert Bihar) — इंस्टॉलेशन और उपयोग गाइड

## 1. APK कैसे बनाएं (Android Studio या GitHub Actions से)
1. इस प्रोजेक्ट फ़ोल्डर को **Android Studio** (Ladybug या नया, JDK 17) में खोलें या अपने GitHub रिपॉजिटरी पर अपलोड करें।
2. GitHub पर अपलोड करते ही `.github/workflows/build-apk.yml` अपने आप **Debug APK** और **Release APK** बना देगा।
3. Actions टैब से `BijliAlertBihar-Debug-APK` डाउनलोड करें।

## 2. फोन में इंस्टॉल कैसे करें
1. डाउनलोड की गई `.apk` फाइल पर टैप करें।
2. यदि Android **"Install unknown apps"** की अनुमति मांगे, तो उसे Allow करें।
3. **Install** पर टैप करें और ऐप खोलें।

## 3. पहली बार सेटअप (First-Time Setup)
1. ऐप खोलने पर **Notifications (सूचनाएं)** की अनुमति **Allow** करें ताकि माइनस बैलेंस अलर्ट और `CHUP KAREIN` बटन नोटिफिकेशन में दिख सके।
2. **Setup Account (अकाउंट सेटअप)** पर जाएं और अपना **SBPDCL Consumer Number (CA Number)** दर्ज करें। यह आपके फोन के Android Keystore में एन्क्रिप्ट होकर सेव होता है।
3. **आधिकारिक पोर्टल (Official Portal)** बटन पर टैप करें।
4. आधिकारिक बिहार स्मार्ट मीटर पोर्टल (`biharbijlismartmeter.edfeesl.com/portal/`) पर अपना **Registered Mobile Number / Username, Password, OTP या CAPTCHA** स्वयं दर्ज करके लॉगिन करें।
5. लॉगिन के बाद **Read Balance** बटन दबाएं। ऐप आपका सत्यापित बैलेंस पढ़कर डैशबोर्ड पर दिखा देगा।

## 4. हिंदी आवाज़ (Hindi Voice) कैसे सेट करें
1. फोन की **Settings -> System -> Languages & input -> Text-to-speech** में जाएं और **Speech Recognition & Synthesis from Google** में **Hindi (India)** डेटा डाउनलोड करें।
2. ऐप के **Settings -> हिंदी वॉइस अलर्ट** में जाकर **आवाज़ टेस्ट करें (Test Voice)** पर टैप करें।

## 5. आपातकालीन `CHUP KAREIN` बटन
- यदि बैलेंस माइनस में जाने पर अलार्म बज रहा है, तो डैशबोर्ड या नोटिफिकेशन पर बड़े लाल **CHUP KAREIN** बटन को दबाएं।
- आवाज़ तुरंत बंद हो जाएगी और रिमाइंडर रुक जाएंगे। बाद में आप **UNMUTE** से आवाज़ दोबारा चालू कर सकते हैं।
- जैसे ही रिचार्ज के बाद पोर्टल पर नया पॉजिटिव बैलेंस अपडेट होगा, अलर्ट अपने आप बंद हो जाएगा।
