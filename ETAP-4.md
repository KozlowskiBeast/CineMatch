# CineMatch — konfiguracja gry online

## Uruchomienie na własnym projekcie

1. W Firebase dodaj aplikację Android z identyfikatorem `com.example.myapplication`. Dla Google dodaj SHA-1 certyfikatu, którym podpisujesz aplikację. Dla wariantu debug odczytaj go przez `.\gradlew.bat :app:signingReport`.
2. W Authentication włącz logowanie anonimowe, e-mail z hasłem oraz Google. Pobierz aktualny plik konfiguracji Android i umieść go w `app/google-services.json`. Nie dodawaj go do Git.
3. Przed zmianą reguł sprawdź [plan wdrożenia etapu 3](docs/prywatnosc.md). Wersja serwerowa wymaga osobnego Workera i indeksów.
4. Zsynchronizuj Gradle i zbuduj APK od nowa. Plik konfiguracyjny musi istnieć w czasie konfiguracji projektu. Bez niego aplikacja udostępnia tryby lokalne.

## Wspólny seans

Każdy uczestnik potrzebuje innego konta lub odrębnej sesji gościa. Na pierwszym urządzeniu wejdź w **Match → Pokoje i znajomi → Utwórz pokój online**. Wybierz liczbę kart, próg i filtry. Na drugim urządzeniu użyj **Dołącz z kodem** i wpisz sześć cyfr. Gospodarz uruchamia głosowanie, gdy wszyscy dołączą. Po zakończeniu może rozpocząć następną rundę w tym samym pokoju.

Aby zaprosić znajomego, wymieńcie się ośmioznakowym ID, zaakceptujcie zaproszenie i skorzystajcie z przycisku w poczekalni. Polecenia tytułów są dostępne z ekranu szczegółów. Odbiorca otwiera skrzynkę w aplikacji. Status online jest widoczny przez około cztery minuty od ostatniej aktualizacji. Tekst o dwóch minutach w widoku znajomych w wersji 2.0.1 jest nieaktualny.

## Dane i ograniczenia

- `privateRooms` zawiera skład, talię, postęp i wspólny wynik. Głosy przetwarza Worker.
- `profiles`, `friendCodes`, `links`, `presence` i podkolekcja `inbox` obsługują kontakty i zaproszenia.
- Wynik może pozwolić na odgadnięcie decyzji, zwłaszcza dla dwóch uczestników. Nie używaj tej funkcji do poufnych głosowań.
- Przed instalacją wersji z synchronizacją porównaj i wdróż reguły Firestore dla users/{uid}. Szczegóły w [opisie biblioteki](docs/biblioteka.md).
- Przed szerszym udostępnieniem sprawdź [aktualny model danych](docs/architektura.md) i [procedurę wdrożenia](docs/prywatnosc.md). [Raport historyczny](docs/audyt-firebase.json) opisuje wcześniejszy prototyp. Testy emulatora dotyczą lokalnego pliku reguł, nie dowodzą zgodności konfiguracji wdrożonej w chmurze.
