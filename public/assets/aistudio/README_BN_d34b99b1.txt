QUOTEX FLOATING PANEL — ANDROID STUDIO PROJECT

এই প্রজেক্টে যা বাস্তবে কাজ করার জন্য তৈরি:
- Android-এর overlay permission ব্যবহার করে floating panel।
- Usage Access দিয়ে foreground app শনাক্ত করার চেষ্টা।
- Target package name-এর app সামনে থাকলেই panel দেখানো।
- Quotex app বন্ধ/পেছনে গেলে panel hide করা।
- Panel drag, collapse এবং close।
- 60-second local countdown।

গুরুত্বপূর্ণ সীমাবদ্ধতা:
1) Quotex-এর package name নিজে নিশ্চিত করে Main screen-এ লিখতে হবে। অনুমান করে package name বসানো হয়নি।
2) Usage Access Android/OEM অনুযায়ী foreground detection-এ delay বা সীমাবদ্ধতা দিতে পারে।
3) Countdown local timer; Quotex candle-এর server-synchronized timer নয়।
4) BUY/SELL signal engine, OTC live feed, candle extraction/OCR এই project-এ নেই। Panel-এ WAIT দেখানোই নিরাপদ; এটি কোনো real signal তৈরি করে না।
5) Screen overlay দিয়ে অন্য অ্যাপের protected/internal data বা reliable OTC market feed পাওয়া যায় না।
6) Android 13+ এ notification permission চাইতে পারে; প্রয়োজনে Settings থেকে notification allow করুন।

চালানোর ধাপ:
1. Android Studio-তে এই folder Open করুন।
2. Gradle sync করুন।
3. USB debugging দিয়ে Android ফোনে Run করুন।
4. App খুলে Display over other apps permission দিন।
5. Usage Access permission দিন।
6. Quotex-এর সঠিক package name বসিয়ে Start চাপুন।
7. Quotex খুলুন। Panel Quotex সামনে থাকলে দেখা যাওয়ার কথা।

এই প্রজেক্ট source code; সরাসরি install করার APK নয়।
