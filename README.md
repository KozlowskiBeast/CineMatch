# CineMatch

Aplikacja na Androida do wyszukiwania filmów, oceniania obejrzanych tytułów i przeglądania rekomendacji. Decyzje Match są obecnie lokalne.

## Uruchomienie

1. Otwórz projekt w Android Studio z zainstalowanym Android SDK 35.
2. Dodaj linię `TMDB_API_KEY=twoj_klucz_v3` do pliku `local.properties` w katalogu głównym. Zachowaj istniejący wpis `sdk.dir`. Możesz też ustawić zmienną środowiskową `TMDB_API_KEY`, która ma pierwszeństwo.
3. Zsynchronizuj Gradle i uruchom moduł app na Androidzie 7.0 lub nowszym.

Bez klucza aplikacja się zbuduje, ale nie pobierze danych TMDB. Nie dodawaj pliku local.properties do repozytorium. Klucz trafia do wynikowego APK.

## Weryfikacja

W PowerShell uruchom `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest` z ustawionym JAVA_HOME.

Na urządzeniu sprawdź zachowanie motywu po ponownym uruchomieniu, ponowienie zapytania po powrocie sieci, ładowanie kolejnej strony oraz zachowanie ocen po wyczyszczeniu decyzji Match.