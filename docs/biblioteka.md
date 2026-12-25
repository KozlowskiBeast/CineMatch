# Biblioteka CineMatch — etap 2

Punkt przywracania przed refaktoryzacją to 334f3ec. Ekrany, katalog i rekomendacje korzystają z LibraryRepository. Dla użytkowników Google i e-mail źródłem jest Cloud Firestore. Gość ma odrębną, wspólną dla urządzenia bazę Room guest_library_v2. Dotychczasowa baza movie_recommender_db służy wyłącznie do importu.

## Synchronizacja

| Ścieżka w Firestore | Dane | Uprawnienia |
| --- | --- | --- |
| profiles/{uid} | Istniejące alias i code | Obecne zasady kontaktów |
| users/{uid}/library/{type}_{id} | Typ movie lub tv, ID TMDB, tytuł, poster, reaction, watchedAt, rating, savedAt, daty zmian | Tylko właściciel |
| users/{uid}/preferences/discovery | Nazwa prywatna, mapa gatunków, platformy VOD i tryb odkrywania | Tylko właściciel |
| users/{uid}/matchHistory/{roundId} | Data i wspólne wyniki rundy bez cudzych głosów | Tylko właściciel |
| links/{link} | Istniejące znajomości | Obecne zasady uczestników |

Identyfikator użytkownika pochodzi z Firebase Auth. Gość pozostaje w osobnym magazynie lokalnym. Zmiana konta zatrzymuje nasłuchy, czyści widok i przełącza magazyn przed kolejnym odczytem. Operacje oczekujące zachowują UID pierwotnego właściciela. Motyw pozostaje ustawieniem urządzenia.

Przed włączeniem synchronizacji należy wdrożyć i przetestować reguły prywatnych kolekcji. Sprawdzić właściciela, pola, typy, zgodność klucza z typem i ID oraz zakres oceny 1–10. Reakcja może być pusta lub przyjąć LIKE, SUPER_LIKE albo REJECT. Nie umieszczać biblioteki w profilu dostępnym znajomym.

Aktualizować wyłącznie zmienione pola. Dla tej samej właściwości przyjąć ostatni zapis zatwierdzony na serwerze. Oznaczenie jako obejrzane i usunięcie z listy do obejrzenia stanowią jeden zapis. Wyzerowanie reakcji nie usuwa oceny. Rozróżniać brak danych, ładowanie, zapis oczekujący i błąd.

## Migracja

1. Odizolować dotychczasową wspólną bibliotekę. Nie przypisywać jej automatycznie pierwszemu zalogowanemu kontu.
2. Pokazać liczbę pozycji i konto docelowe. Można pominąć import lub zaakceptować całość wybranego źródła. Wymagać potwierdzenia importu.
3. Scalić po typie i ID. Zachować istniejące decyzje w chmurze. Transakcje przetwarzają po 40 pozycji. Po przerwaniu import ponownie sprawdza istniejące pola. Znacznik ukończenia jest lokalny dla UID, źródła i wersji migracji. Ponowienie po przerwaniu nie może duplikować wpisów.
4. Potwierdzić zapis na serwerze przed oznaczeniem migracji jako ukończonej. Pozostawić oryginał do osobnej decyzji właściciela.

## Kryteria odbioru etapu 2

Testy na dwóch kontach i dwóch urządzeniach obejmują zmianę konta offline, odmowę dostępu do cudzych danych, reinstalację, konflikt edycji, wznowienie importu oraz rozdzielenie filmu i serialu o tym samym ID. Sprawdzić też niezależność reakcji, oceny i listy do obejrzenia.

## Obsługa i wdrożenie

Zaloguj się przez Match, potem otwórz Profil. Wybierz import sprzed aktualizacji albo import danych gościa. Sprawdź konto i liczbę pozycji. Nie potwierdzaj importu danych innych osób. Nazwa w aplikacji jest prywatna, pseudonim dla znajomych pozostaje w profiles. Zdjęcie i motyw są lokalne. Import wymaga sieci. Historia pokazuje 30 ostatnich wyników. Czyszczenie historii w chmurze wymaga połączenia i dotyczy także starszych wyników.

Reguły dla bazy (default) w cinematch-985c3 opublikowano 16.12.2026 po porównaniu z 2c63290. Poprzednie ścieżki zachowano. Do testów uruchom lokalny emulator Firestore z projektem demo-cinematch, regułami z firestore.rules i adresem 127.0.0.1:18281. Następnie wykonaj polecenie node --test docs/firestore-library.test.mjs. Testy korzystają wyłącznie z danych syntetycznych. Nie potwierdzają synchronizacji na fizycznych urządzeniach.

## Etap 4 — stan synchronizacji

Profil pokazuje potwierdzenie synchronizacji po otrzymaniu danych z serwera dla filmów, preferencji i historii. Oczekujący zapis ma pierwszeństwo przed informacją o danych z pamięci podręcznej. Pusty odczyt z pamięci podręcznej bez lokalnych zmian zachowuje ostatni widok do czasu odpowiedzi serwera. Potwierdzone usunięcie czyści odpowiednie dane.

Przycisk „Ponów połączenie” uruchamia ponownie trzy nasłuchy. Aplikacja pomija spóźnione odpowiedzi poprzedniej sesji. Ponowienie połączenia nie odtwarza zapisu odrzuconego przez serwer. Po takim błędzie sprawdź stan biblioteki i powtórz zmianę.

Przed wydaniem sprawdź na koncie testowym utratę sieci w trakcie zapisu, ponowienie połączenia i przełączenie konta z oczekującą zmianą. Na drugim urządzeniu potwierdź zachowanie danych po odzyskaniu połączenia.

### Test na dwóch emulatorach

Test wymaga dwóch uruchomionych emulatorów z dostępem do sieci i wyłączonym trybem samolotowym. Wymaga też projektu CineMatch z logowaniem przez e-mail. Aplikacja używa osobnej instancji Firebase, aby odizolować sesję testową od konta użytkownika. Skrypt tworzy jednorazowe konto w działającym Firebase i na końcu zgłasza jego usunięcie do Workera.

1. Zbuduj zadania `:app:assembleDebug` i `:app:assembleDebugAndroidTest`. Zainstaluj na obu emulatorach zgodne APK aplikacji i testów przez `adb -s SERIAL install -r -t PLIK.apk`.
2. Sprawdź identyfikatory przez `adb devices`. Dodaj platform-tools do PATH lub ustaw zmienną ADB na ścieżkę do programu.
3. Z katalogu projektu uruchom `node docs/device-sync.mjs emulator-5554 emulator-5556`, podstawiając właściwe numery urządzeń. Pierwszy emulator na czas próby przejdzie w tryb samolotowy.
4. Sprawdź potwierdzenie obu testów i kod 200 usunięcia konta. Po przerwaniu procesu sprawdź stan trybu samolotowego pierwszego emulatora i ewentualne pozostałości konta testowego.

Pierwszy telefon dodaje film do listy, drugi potwierdza odbiór zmianą preferencji. Po utracie sieci pierwszy zapisuje polubienie oraz historię, ponawia nasłuchy i zmienia reakcję na SUPER_LIKE. Drugi oznacza film jako obejrzany, dodaje ocenę i zdejmuje go z listy. Po powrocie sieci oba telefony muszą pokazać ten sam wynik oraz stan pełnej synchronizacji. Test dotyczy zmian różnych pól. Przy równoczesnej modyfikacji tego samego pola obowiązuje kolejność zapisów w Firestore.

Wariant z argumentem `--interrupt` wymaga domyślnej prędkości emulatora. Skrypt ogranicza prędkość pierwszego urządzenia, czeka na stan oczekującego zapisu i dopiero wtedy odłącza sieć. Pierwsze polubienie lub historia mogą dotrzeć przed zerwaniem połączenia. Druga reakcja SUPER_LIKE powstaje już w trybie samolotowym. Skrypt przywraca pełną prędkość i łączność w bloku finally.

### Jeden emulator i drugi klient na komputerze

Po zainstalowaniu aplikacji i testów można użyć `node docs/device-sync.mjs emulator-5554 rest --interrupt`. Skrypt zakłada tymczasowe konto w rzeczywistym Firebase, ogranicza transfer, czeka na zapis oczekujący i odłącza sieć emulatora. Komputer zapisuje ocenę przez API Firestore z tokenem tego samego użytkownika. Po połączeniu obie strony sprawdzają wynik, a skrypt zleca usunięcie konta. Bez `--interrupt` zapis zaczyna się już offline. Ten wariant nie sprawdza działania drugiej instalacji Androida.
