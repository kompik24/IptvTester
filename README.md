# IPTV Tester — Android

Простое Android-приложение для тестирования IPTV-плейлистов (M3U/M3U8).

## Возможности

- Загрузка плейлиста по **URL** или из **файла**
- Парсинг каналов (название, группа, URL)
- **Проверка** доступности потоков (по одному или всех сразу)
- **Воспроизведение** HLS / HTTP-потоков через ExoPlayer
- **Экспорт рабочих** каналов в новый `.m3u` файл (Share)
- Поиск по названию / группе

## Требования

- Android Studio Hedgehog (2023.1.1) или новее
- JDK 17
- minSdk 24 (Android 7.0+)

## Как открыть и собрать

1. Распакуйте / скопируйте папку `IptvTester` 
2. Откройте её в **Android Studio** (File → Open)
3. Дождитесь синхронизации Gradle
4. Подключите устройство или запустите эмулятор
5. Нажмите **Run** (▶)

При первом открытии Android Studio предложит создать иконки — можно согласиться (Generate) или добавить свои в `app/src/main/res/mipmap-*`.

Если иконок нет, временно закомментируйте строки `android:icon` и `android:roundIcon` в `AndroidManifest.xml` или создайте простые:

```
File → New → Image Asset → Launcher Icons
```

## Структура

```
app/src/main/java/com/iptv/tester/
  Channel.kt          — модель канала
  M3uParser.kt        — парсер и экспорт M3U
  StreamChecker.kt    — проверка HTTP-потоков (OkHttp)
  MainViewModel.kt    — логика
  PlayerScreen.kt     — ExoPlayer
  MainActivity.kt     — UI (Jetpack Compose)
```

## Использование

1. Вставьте URL плейлиста → **URL**  
   или нажмите **Файл** и выберите `.m3u` / `.m3u8`
2. Нажмите **✓** у канала — проверить один  
   или **Проверить** — проверить все
3. Нажмите **▶** — смотреть поток
4. Когда есть рабочие каналы — кнопка **Экспорт рабочих** (или иконка Share в шапке)

## Замечания

- Некоторые IPTV-серверы блокируют проверку (нужен правильный User-Agent / заголовки).  
  Воспроизведение через ExoPlayer часто работает даже когда HEAD/GET-проверка падает.
- Для HTTP (не HTTPS) включён cleartext traffic.
- Экспорт создаёт файл `working_channels.m3u` и открывает системное меню «Поделиться».

## Сборка APK на GitHub Actions

1. Создайте новый репозиторий на GitHub (например `IptvTester`)
2. Загрузите туда содержимое этой папки:

```bash
cd IptvTester
git init
git add .
git commit -m "IPTV Tester Android app"
git branch -M main
git remote add origin https://github.com/ВАШ_ЛОГИН/IptvTester.git
git push -u origin main
```

3. Откройте вкладку **Actions** в репозитории
4. Дождитесь workflow **Build APK** (1–3 минуты)
5. Откройте завершённый run → **Artifacts** → скачайте `iptv-tester-debug`
6. В архиве будет `app-debug.apk` — установите на телефон

Можно запустить сборку вручную: Actions → Build APK → **Run workflow**.

> Debug-APK можно ставить без подписи. Для Play Store нужна release-сборка с keystore.
