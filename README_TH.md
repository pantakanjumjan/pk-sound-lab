# PK SOUND LAB — Android Native Global DSP (.apk)

แอป Android จริง (Kotlin + `android.media.audiofx.DynamicsProcessing`) สำหรับปรับเสียง **YouTube Premium, Spotify และทุกแอปในเครื่องแบบสดๆ** โดยไม่ต้องต่อคอม (รองรับ Android 9 ขึ้นไป เช่น Samsung Galaxy S22 / A37 5G)

## ฟีเจอร์หลัก
- **Global Output Mix (`audioSession = 0`)**: ดักเสียงจาก YouTube / Spotify / ทุกแอปในเครื่องทันที
- **30-Band Graphic EQ (`25 Hz – 20 kHz`)** + **🔥 SUPER BASS**
- **3-Way Active Crossover (`SUB / MID / HIGH`)** ผ่าน 3-Band MBC + PostEQ HPF/LPF พร้อม MUTE / SOLO และกราฟจุดตัดสด
- **Output Limiter** กันเสียงแตกเมื่อดันเบสหนัก
- **Foreground Service** แจ้งเตือนค้างไว้ กัน Android ปิดแอปตอนสลับไปดู YouTube

## วิธีบิลด์เป็นไฟล์ `.apk` (เลือกได้ 2 วิธี)

### วิธีที่ 1: บิลด์ฟรีบนคลาวด์ด้วย GitHub Actions (แนะนำ! ไม่ต้องลง Android Studio)
1. สมัคร/ล็อกอิน [GitHub.com](https://github.com) → กด **New Repository** (ตั้งชื่อเช่น `pk-sound-lab-android`)
2. อัปโหลดไฟล์ทั้งหมดในโฟลเดอร์ `pk_sound_lab_android` (รวมโฟลเดอร์ `.github`) ขึ้นไปใน Repo
3. เข้าแท็บ **Actions** → กด **Build PK SOUND LAB APK** → รอประมาณ 2–3 นาที
4. กดโหลดไฟล์ **`PK-SOUND-LAB-APK`** → แตกซิปจะได้ **`app-debug.apk`** ส่งเข้ามือถือ Samsung กดติดตั้งได้เลย!

### วิธีที่ 2: บิลด์บนคอมด้วย Android Studio
1. เปิด **Android Studio** → เลือก **Open** → เลือกโฟลเดอร์ `pk_sound_lab_android`
2. รอ Gradle Sync เสร็จ
3. กดเมนู **Build → Build Bundle(s) / APK(s) → Build APK(s)**
4. นำไฟล์ `app/build/outputs/apk/debug/app-debug.apk` ไปติดตั้งบนมือถือ Android ได้เลย
