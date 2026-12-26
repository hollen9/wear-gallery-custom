# 安裝與使用 / Installation and setup

[繁體中文](#繁體中文) · [English](#english)

## 繁體中文

### 安裝

本專案提供 Android 手機版與 Wear OS 手錶版。Debug 版套件名稱為 `cc.chenhe.weargallery.custom`。舊式 Canvas 錶面需裝置支援其執行環境，Pixel Watch 2 已驗證。部分新款 Wear OS 裝置僅支援 Watch Face Format。

1. 安裝 Android Studio 與 JDK 17，開啟專案並同步 Gradle。安裝 Android SDK 31、33、34 與對應的 Build Tools。
2. 在專案根目錄建置 Debug APK。

   ```bash
   ./gradlew :mobile:assembleDebug :wear:assembleDebug
   ```

3. 手機 APK 位於 `mobile/build/outputs/apk/debug/mobile-debug.apk`，手錶 APK 位於 `wear/build/outputs/apk/debug/wear-debug.apk`。使用同一次建置的兩個 APK。
4. 在手錶開啟開發人員選項及無線偵錯。使用畫面上的**配對連接埠**與配對碼執行 `adb pair`。配對完成後，使用無線偵錯主畫面上的**連線連接埠**執行 `adb connect`。

   ```bash
   adb pair WATCH_IP:PAIR_PORT
   adb connect WATCH_IP:CONNECT_PORT
   adb devices
   adb -s WATCH_IP:CONNECT_PORT install -r wear/build/outputs/apk/debug/wear-debug.apk
   ```

   將大寫欄位換成手錶顯示的位址與連接埠。配對與連線通常使用不同連接埠。覆蓋更新需使用相同簽章，若簽章不同，Android 會拒絕安裝。

5. 如需手機傳圖，將手機連上 ADB 後執行 `adb -s PHONE_SERIAL install -r mobile/build/outputs/apk/debug/mobile-debug.apk`，並依提示授予照片與通知權限。

### 設定錶面

在手錶開啟腕間圖庫 Custom，進入探索 → 錶面設定。從背景選取圖片，並在錶面元件中新增及調整時鐘、日期或其他資訊。

![錶面設定](images/watch-face-settings.png)

![元件編輯預覽](images/watch-editor.png)

![新增元件](images/watch-add-element.png)

### 切換語言

在手機設定或手錶探索／錶面設定中選擇「應用程式語言」，即可分別設定兩端語言或跟隨系統。

![手錶設定](images/watch-settings.png)

![語言選單](images/watch-language.png)

## English

### Install

The project includes Android phone and Wear OS watch apps. Debug builds use the package `cc.chenhe.weargallery.custom`. The legacy Canvas watch face requires a compatible runtime. Pixel Watch 2 has been verified. Some newer Wear OS devices only support Watch Face Format.

1. Install Android Studio and JDK 17, open the project and sync Gradle. Install Android SDK platforms 31, 33 and 34 and the corresponding Build Tools.
2. Build both debug APKs from the project root.

   ```bash
   ./gradlew :mobile:assembleDebug :wear:assembleDebug
   ```

3. Find the phone APK in `mobile/build/outputs/apk/debug/mobile-debug.apk` and the watch APK in `wear/build/outputs/apk/debug/wear-debug.apk`. Use both APKs from the same build.
4. Enable developer options and wireless debugging on the watch. Pair using the **pairing port** and code shown in the pairing dialog. Then connect using the **connection port** on the main wireless debugging screen.

   ```bash
   adb pair WATCH_IP:PAIR_PORT
   adb connect WATCH_IP:CONNECT_PORT
   adb devices
   adb -s WATCH_IP:CONNECT_PORT install -r wear/build/outputs/apk/debug/wear-debug.apk
   ```

   Replace the uppercase placeholders with the watch address and ports. Updating with `install -r` requires the same signing key as the installed app.

5. To send photos from Android, connect the phone to ADB and run `adb -s PHONE_SERIAL install -r mobile/build/outputs/apk/debug/mobile-debug.apk`. Grant photo and notification permissions when prompted.

### Set up the watch face

Open Wear Gallery Custom on the watch, then Explore → Watch Face. Choose a background and use Face elements to add and position clocks, dates and other information.

![Watch face settings](images/watch-face-settings.png)

![Element editor preview](images/watch-editor.png)

![Add an element](images/watch-add-element.png)

### Change language

Choose App language in phone preferences or the watch Explore / Watch Face settings. Each device can use its own language or follow the system.

![Watch settings](images/watch-settings.png)

![Language picker](images/watch-language.png)
