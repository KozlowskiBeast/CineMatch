# Budowanie i testowanie CineMatch

Polecenia uruchamiaj w głównym katalogu projektu. Gradle korzysta z ustawień JVM w `gradle/gradle-daemon-jvm.properties`.

## Budowanie i testy

W PowerShell w katalogu projektu uruchom

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

Dla emulatora testowego użyj `.\gradlew.bat :app:connectedDebugAndroidTest`. Wyniki testów JVM trafiają do `app/build/reports/tests/testDebugUnitTest/index.html`. Plik instalacyjny debug znajduje się w `app/build/outputs/apk/debug/app-debug.apk`. Można go zainstalować przez `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Aktualizacja wymaga zgodnego podpisu.

## Własny serwer katalogu

Nie dodawaj do Git lokalnych ustawień, kluczy podpisu, konfiguracji Firebase ani APK. Klucz TMDB v3 zapisuj jako sekret `TMDB_API_KEY` w Cloudflare Workers. Aby uruchomić własny katalog, w folderze `worker` wykonaj `npm ci`, `npm test`, `npx wrangler login`, `npx wrangler deploy` oraz `npx wrangler secret put TMDB_API_KEY`. Wklej klucz w interaktywnym polu. Ustaw adres HTTPS serwera zakończony ukośnikiem w `CATALOG_URL`. Katalog jest publiczny i ogranicza liczbę żądań na adres IP. [Raport Firebase](audyt-firebase.json) opisuje ograniczenia prototypu.

## Biblioteka

[Warstwa dostępu do biblioteki i plan synchronizacji](biblioteka.md) opisuje konfigurację Firestore i migrację z urządzenia.

## Test integracyjny pokoju

Test OnlineRoundTest łączy się z rzeczywistym projektem Firebase i Workerem CineMatch. Tworzy dwie niezależne sesje anonimowe, sprawdza głosowanie, wynik, zamknięcie pokoju i usuwa konta testowe. Domyślnie jest pomijany. Na emulatorze z konfiguracją CineMatch uruchom go świadomie poleceniem w PowerShell

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.liveRooms=true"
```

## Rekomendacje i wyszukiwanie

W „Odkrywaj” filtry gatunków, lat, ocen i platform działają również po wpisaniu tytułu. Odrzucone i obejrzane pozycje można znaleźć po nazwie. Poza wyszukiwaniem są pomijane w propozycjach. Sortowanie według oceny lub daty obejmuje załadowane wyniki.

„Dla Ciebie” wykorzystuje maksymalnie cztery tytuły z oceną co najmniej 7/10 lub pozytywną reakcją. Wspólne wskazania i ulubione gatunki zwiększają wagę propozycji. Wcześniej wyświetlane pozycje mają niższy priorytet. Przy niedoborze trafień aplikacja uzupełnia listę propozycjami z katalogu. Powód rekomendacji jest widoczny na karcie.

Testy CatalogFlowTest używają tymczasowej biblioteki Room. Dodatkowy test z bieżącym polskim katalogiem wymaga internetu. Dane o dostępności zmieniają się w czasie.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.example.myapplication.CatalogFlowTest" "-Pandroid.testInstrumentationRunnerArguments.liveCatalog=true"
```
