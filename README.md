# CineMatch 🍿

Aplikacja na Androida do wybierania filmów i seriali dostępnych w Polsce. Każda osoba w pokoju ocenia ten sam zestaw tytułów, a po głosowaniu grupa dostaje listę wspólnych wyborów.

## Etap 3 — prywatne pokoje online

Dla CineMatch wdrożono reguły Firestore, indeksy i usługę Cloudflare Workers. Przy konfiguracji własnego projektu skorzystaj z [instrukcji wdrożenia](docs/prywatnosc.md). Reguły etapu 3 wyłączają starszy protokół pokojów. Nie aktualizuj samej produkcyjnej bazy bez przygotowania klientów i serwera.

## Pierwsze uruchomienie

1. Otwórz katalog główny w Android Studio. Zainstaluj Android SDK 35. Użyj dołączonego Gradle Wrappera. Projekt kompiluje kod do JVM 17, a wersja JVM demona Gradle jest określona w `gradle/gradle-daemon-jvm.properties`.
2. Aplikacja używa adresu `CATALOG_URL` z `app/build.gradle.kts`. Kompilacja nie wymaga klucza TMDB.
3. Do gry online skonfiguruj Firebase zgodnie z [instrukcją](ETAP-4.md). Bez pliku konfiguracyjnego Firebase pozostają dostępne funkcje lokalne.
4. Zsynchronizuj Gradle i uruchom moduł **app** na Androidzie 7.0 (API 24) lub nowszym.

Bez połączenia z katalogiem możesz pokazać głosowanie. Wybierz **Match → Utwórz pokój lokalny → Zestaw demonstracyjny offline**. Demo korzysta z pięciu zapisanych tytułów. Szczegóły filmu i bieżący katalog wymagają internetu.

## Co można zrobić

| Ekran | Funkcje |
| --- | --- |
| Odkrywaj | Wyszukiwanie, premiery, filtry gatunków, lat i ocen, wybór polskich platform VOD. Przeciągnij listę w dół lub ponownie wybierz zakładkę, żeby ją odświeżyć. |
| Match | Głosowanie solo, 2–8 osób na jednym telefonie albo 2–10 kont online. W zwykłej rundzie każdy ocenia od 10 do 30 tytułów. |
| Pokoje i znajomi | Ośmioznakowe ID znajomego, sześciocyfrowy kod pokoju, zaproszenia i polecenia w aplikacji. |
| Biblioteka | Lista do obejrzenia, oceny, polubienia oraz rekomendacje z uzasadnieniem. |
| Profil | Stan synchronizacji, import, statystyki, jasny i ciemny motyw oraz sześć kolorów. „Moje VOD” otwiera te same ustawienia co w Odkrywaj. |

W trybie jednomyślnym potrzebna jest zgoda wszystkich uczestników. Próg 70% zaokrąglamy w górę. Dla czterech osób potrzeba trzech zgód. W trybie lokalnym uczestnicy przekazują sobie telefon. W trybie online gospodarz uruchamia głosowanie po zebraniu grupy.

## Architektura i dane

- Kotlin, Jetpack Compose, Material 3 i Navigation Compose tworzą interfejs. Na szerokim ekranie nawigacja przenosi się na bok.
- ViewModel udostępnia stan ekranom przez StateFlow i stan Compose. Hilt dostarcza zależności, a korutyny obsługują operacje asynchroniczne.
- Retrofit i OkHttp pobierają dane TMDB przez Cloudflare Worker. PolishCatalog łączy polskie premiery z ofertami VOD. Klucz tytułu zawiera typ i ID, więc film oraz serial o identycznym ID pozostają osobnymi pozycjami.
- Konto e-mail lub Google korzysta z prywatnej biblioteki Cloud Firestore po wdrożeniu reguł. Gość ma odrębną bazę Room na urządzeniu. Import wcześniejszej biblioteki wymaga potwierdzenia w Profilu. Zdjęcie i motyw pozostają na urządzeniu.
- Firebase Authentication i Cloud Firestore obsługują sesje, znajomych, wiadomości i pokoje. Dostęp do aktywnego pokoju wygasa po dwóch godzinach. Usuwanie wygasłych dokumentów wykonuje harmonogram Workera.
- ForYou wykorzystuje do czterech ocenionych lub polubionych tytułów. Uwzględnia oceny od 7/10, superpolubienia, powtarzające się wskazania TMDB, ulubione gatunki i wcześniejsze wyświetlenia. Pomija tytuły obejrzane i ocenione w Match. Przy braku danych korzysta z katalogu. Jest to ranking regułowy.

## Budowanie i testy

W PowerShell w katalogu projektu uruchom

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

Dla emulatora testowego użyj `.\gradlew.bat :app:connectedDebugAndroidTest`. Wyniki testów JVM trafiają do `app/build/reports/tests/testDebugUnitTest/index.html`. Plik instalacyjny debug znajduje się w `app/build/outputs/apk/debug/app-debug.apk`. Można go zainstalować przez `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Aktualizacja wymaga zgodnego podpisu.

## Przed udostępnieniem

Nie dodawaj do Git lokalnych ustawień, kluczy podpisu, konfiguracji Firebase ani APK. Klucz TMDB v3 zapisuj jako sekret `TMDB_API_KEY` w Cloudflare Workers. Aby uruchomić własny katalog, w folderze `worker` wykonaj `npm ci`, `npm test`, `npx wrangler login`, `npx wrangler deploy` oraz `npx wrangler secret put TMDB_API_KEY`. Wklej klucz w interaktywnym polu. Ustaw adres HTTPS serwera zakończony ukośnikiem w `CATALOG_URL`. Katalog jest publiczny i ogranicza liczbę żądań na adres IP. [Raport Firebase](docs/audyt-firebase.json) opisuje ograniczenia prototypu.

## Źródła

This product uses the TMDB API but is not endorsed or certified by TMDB.

Dane i plakaty pochodzą z [TMDB](https://www.themoviedb.org/), informacje o dostępności VOD z [JustWatch](https://www.justwatch.com/pl) za pośrednictwem TMDB. Oferta może wymagać dopłaty. Dostępność w Polsce nie gwarantuje polskiej ścieżki dźwiękowej ani napisów.

## Rozwój biblioteki

[Warstwa dostępu do biblioteki i plan synchronizacji](docs/biblioteka.md) opisuje konfigurację Firestore i migrację z urządzenia.

### Test integracyjny pokoju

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
