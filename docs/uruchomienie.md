# Budowanie i testowanie CineMatch

Polecenia uruchamiaj w głównym katalogu projektu. Gradle korzysta z ustawień JVM w `gradle/gradle-daemon-jvm.properties`.

## Budowanie i testy

W PowerShell w katalogu projektu uruchom

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

Dla emulatora testowego użyj `.\gradlew.bat :app:connectedDebugAndroidTest`. Wyniki testów JVM trafiają do `app/build/reports/tests/testDebugUnitTest/index.html`. Plik instalacyjny debug znajduje się w `app/build/outputs/apk/debug/app-debug.apk`. Można go zainstalować przez `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Aktualizacja wymaga zgodnego podpisu.

## Własny serwer katalogu

Nie dodawaj do Git lokalnych ustawień, kluczy podpisu, konfiguracji Firebase ani APK. Klucz TMDB v3 zapisuj jako sekret `TMDB_API_KEY` w Cloudflare Workers. Aby uruchomić własny katalog, w folderze `worker` wykonaj `npm ci`, `npm test`, `npx wrangler login`, `npx wrangler deploy` oraz `npx wrangler secret put TMDB_API_KEY`. Wklej klucz w interaktywnym polu. Ustaw adres HTTPS serwera zakończony ukośnikiem w `CATALOG_URL`. Katalog jest publiczny i ogranicza liczbę żądań na adres IP. [Archiwalny raport Firebase](audyt-firebase.json) dotyczy prototypu sprzed wydzielenia głosów. Bieżący model opisano w [architekturze](architektura.md).

## Biblioteka

[Warstwa dostępu do biblioteki i plan synchronizacji](biblioteka.md) opisuje konfigurację Firestore i migrację z urządzenia.

## Test integracyjny pokoju

Test OnlineRoundTest łączy się z rzeczywistym projektem Firebase i Workerem CineMatch. Tworzy dwie niezależne sesje anonimowe, sprawdza głosowanie, wynik, zamknięcie pokoju i usuwa konta testowe. Domyślnie jest pomijany. Na emulatorze z konfiguracją CineMatch uruchom go świadomie poleceniem w PowerShell

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.liveRooms=true"
```

## Rekomendacje i wyszukiwanie

W „Odkrywaj” filtry gatunków, lat, ocen i platform działają również po wpisaniu tytułu. Odrzucone i obejrzane pozycje można znaleźć po nazwie. Poza wyszukiwaniem są pomijane w propozycjach. Sortowanie według oceny lub daty obejmuje załadowane wyniki.

„Dla Ciebie” wykorzystuje maksymalnie cztery tytuły z oceną co najmniej 7/10 lub pozytywną reakcją. Przy tej samej wadze pierwszeństwo ma nowsza decyzja. Polubienie daje 6 punktów, superpolubienie 12, a ocena od 7 do 10 tyle punktów, ile wynosi jej część całkowita. Własna ocena zastępuje reakcję. Wskazania z różnych źródeł sumują się. Ulubiony gatunek daje 8 punktów. Podobieństwo do przynajmniej jednego z trzech ostatnio odrzuconych tytułów odejmuje łącznie 5 punktów. Waga tytułu źródłowego spada o punkt za każde 30 dni, maksymalnie o 3. Przy filmach ocenionych liczy się data oznaczenia jako obejrzany. Jeśli dwa kolejne tytuły mają ten sam główny gatunek, aplikacja szuka odmiany wśród czterech następnych propozycji. Ten ostatni krok działa też przy układaniu zestawu dla grupy. Wcześniej wyświetlane pozycje mają niższy priorytet. Przy niedoborze trafień aplikacja uzupełnia listę propozycjami z katalogu. Powód rekomendacji jest widoczny na karcie.

Testy CatalogFlowTest używają tymczasowej biblioteki Room. Dodatkowy test z bieżącym polskim katalogiem wymaga internetu. Dane o dostępności zmieniają się w czasie.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.example.myapplication.CatalogFlowTest" "-Pandroid.testInstrumentationRunnerArguments.liveCatalog=true"
```

## Jak sprawdzić APK przed przekazaniem do testów

W katalogu projektu uruchom w PowerShellu poniższe polecenie. Potrzebujesz JDK i Android SDK Build Tools.

```powershell
.\docs\sprawdz-apk.ps1 -Apk .\app\build\outputs\apk\debug\app-debug.apk
```

Skrypt sprawdza podpis i pokazuje wersję aplikacji, identyfikator pakietu oraz odcisk certyfikatu. Ostatni wiersz to SHA-256 całego pliku. Porównaj go z wynikiem z drugiego komputera, żeby sprawdzić, czy obie osoby testują ten sam plik.

## Wersja dla testerów i wydanie

Wersja 2.0.1 ma kod 4. Poprzednie wydania to 2.0 (3) i 1.1 (2). Żeby zaktualizować wcześniejsze APK bez utraty danych, użyj tego samego identyfikatora i certyfikatu co wcześniej. Jeśli Android odrzuca aktualizację, porównaj te wartości w obu plikach przed odinstalowaniem aplikacji. Odinstalowanie usuwa lokalne dane gościa.

Wariant release ma wyłączone debugowanie. Poniższe polecenie buduje niepodpisane pliki do kontroli kompilacji.

```powershell
.\gradlew.bat :app:assembleRelease :app:bundleRelease
```

Dla osobnej aplikacji w sklepie zarejestruj wybrany identyfikator w Firebase. Dodaj odciski certyfikatów używanych do logowania Google i pobierz konfigurację google-services.json z odpowiednim klientem do katalogu app. Zachowaj też klienta dla dotychczasowych testerów. Zmiana identyfikatora tworzy osobną instalację.

W osobnej kopii projektu ustaw w lokalnym gradle.properties właściwość cineMatchApplicationId na zarejestrowany identyfikator. Dotyczy ona wszystkich wariantów w tej kopii. Nie wysyłaj tej zmiany na GitHuba. W Android Studio wybierz Build → Generate Signed Bundle / APK, następnie wariant release. Klucz trzymaj poza repozytorium i zachowaj kopię zapasową.

Dla podpisanego APK podaj oczekiwany identyfikator i odcisk SHA-256 z zaufanego certyfikatu, niezależnie od sprawdzanego pliku.

```powershell
.\docs\sprawdz-apk.ps1 -Apk .\app\release\app-release.apk -Release -ApplicationId $id -CertificateSha256 $odcisk
```

Skrypt odrzuca też przykładowy identyfikator, podpis Android Debug i włączone debugowanie. Sprawdza APK, nie sprawdza pakietów AAB.

Przed przekazaniem wydania sprawdź na dwóch kontach testowych logowanie Google, zapis filmu po odzyskaniu sieci, zaproszenie znajomego i wynik wspólnej rundy. Po wdrożeniu Workera sprawdź też, czy blokada uniemożliwia wejście kodem do pokoju.

## Wyniki dla CineMatch 2.0.1

Wersja debug dla testerów ma kod 4. Instalacja jako aktualizacja na emulatorze Androida 17 i uruchomienie po zatrzymaniu procesu zakończyły się powodzeniem.

| Zakres | Wynik |
| --- | --- |
| Testy jednostkowe Kotlin | 49/49 |
| Worker i lokalny emulator Firestore | 25/25 |
| Android, w tym polski katalog, runda lokalna i pokój z dwiema sesjami Firebase | 15/15 |
| Synchronizacja z klientem REST na komputerze | 2/2 scenariusze |
| Android Lint | 0 błędów, 37 ostrzeżeń |

W pierwszej próbie odłączyłem internet po rozpoczęciu zapisu, w drugiej przed zapisem. Drugi klient zmieniał ocenę filmu. Po powrocie sieci oba klienty zachowały ocenę i reakcję. Próby objęły też cofnięcie oznaczenia filmu jako obejrzanego i ochronę nowszej oceny. Test nie obejmował dwóch fizycznych telefonów.

Sumę SHA-256 pliku CineMatch-2.0.1.apk można porównać z wynikiem polecenia Get-FileHash.

```text
18460A99295C7000F144C915A3AD4D85D089D4C149F143968F51D3C35A3F9AAC
```
