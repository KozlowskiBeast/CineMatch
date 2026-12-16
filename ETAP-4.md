# CineMatch — konfiguracja gry online

## Uruchomienie na własnym projekcie

1. W Firebase dodaj aplikację Android z identyfikatorem `com.example.myapplication`. Dla Google dodaj SHA-1 certyfikatu, którym podpisujesz aplikację. Dla wariantu debug odczytaj go przez `.\gradlew.bat :app:signingReport`.
2. W Authentication włącz logowanie anonimowe, e-mail z hasłem oraz Google. Pobierz aktualny plik konfiguracji Android i umieść go w `app/google-services.json`. Nie dodawaj go do Git.
3. Utwórz Firestore Standard z domyślną bazą w trybie produkcyjnym. W zakładce Rules sprawdź i opublikuj [reguły projektu](firestore.rules) na swojej bazie. Nie zastępuj istniejących reguł innej aplikacji bez ich porównania.
4. Zsynchronizuj Gradle i zbuduj APK od nowa. Plik konfiguracyjny musi istnieć w czasie konfiguracji projektu. Bez niego aplikacja udostępnia tryby lokalne.

## Wspólny seans

Każdy uczestnik potrzebuje innego konta lub odrębnej sesji gościa. Na pierwszym urządzeniu wejdź w **Match → Pokoje i znajomi → Utwórz pokój online**. Wybierz liczbę kart, próg i filtry. Na drugim urządzeniu użyj **Dołącz z kodem** i wpisz sześć cyfr. Gospodarz uruchamia głosowanie, gdy wszyscy dołączą. Po zakończeniu może rozpocząć następną rundę w tym samym pokoju.

Aby zaprosić znajomego, wymieńcie się ośmioznakowym ID, zaakceptujcie zaproszenie i skorzystajcie z przycisku w poczekalni. Polecenia tytułów są dostępne z ekranu szczegółów. Odbiorca otwiera skrzynkę w aplikacji. Status online oznacza aktywność w ciągu ostatnich dwóch minut.

## Dane i ograniczenia

- `groupRooms` przechowuje skład, talię, próg, numer rundy i głosy. `rooms` to starszy format dla dwóch osób.
- `profiles`, `friendCodes`, `links`, `presence` i podkolekcja `inbox` obsługują kontakty i zaproszenia.
- Głosy są ukrywane przez interfejs. Członkowie pokoju mają techniczny dostęp do dokumentu z głosami. Nie używaj tej funkcji do poufnego głosowania.
- Przed instalacją wersji z synchronizacją porównaj i wdróż reguły Firestore dla users/{uid}. Szczegóły w [opisie biblioteki](docs/biblioteka.md).
- Przed szerszym udostępnieniem przejrzyj [raport](docs/audyt-firebase.json). Testy emulatora dotyczą lokalnego pliku reguł, nie dowodzą zgodności konfiguracji wdrożonej w chmurze.
