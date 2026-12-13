# CineMatch — wspólna runda

## Prezentacja bez konta

1. W zakładce Match wybierz „Utwórz pokój lokalny”.
2. Podaj pseudonim i wspólnie wybierzcie filmy, seriale lub oba typy. Zestaw TMDB pobiera do 8 tytułów z minimalną oceną. Przełącznik demonstracyjny daje 5 ustalonych tytułów bez sieci. Szczegóły tytułu wymagają internetu.
3. Na tym samym telefonie druga osoba podaje inny pseudonim oraz sześciocyfrowy kod wyświetlony na ekranie. Lokalnie kod służy wyłącznie prezentacji.
4. Najpierw głosuje gospodarz, potem druga osoba. Po obu turach aplikacja pokazuje wspólne tytuły. Aby zapisać wybrany tytuł, otwórz jego szczegóły i wybierz „+ Do obejrzenia”.
5. Dotychczasowe karty z gestami znajdują się pod „Odkrywaj solo”. Runda nie modyfikuje polubień ani ocen. Stan rundy pozostaje w ViewModelu do zamknięcia pokoju lub usunięcia procesu.

## Przygotowanie etapu 4B

Kod online jest nieaktywny bez konfiguracji. Nie utworzono projektu chmurowego ani nie opublikowano reguł.

- W Firebase Console utwórz projekt CineMatch i zarejestruj Androida z identyfikatorem `com.example.myapplication`. Dodaj SHA-1 certyfikatu debug dla logowania Google.
- W Authentication włącz logowanie anonimowe, e-mail z hasłem oraz Google. Pobierz aktualny plik `google-services.json` do katalogu `app/`. Zsynchronizuj Gradle i przebuduj aplikację. Przycisk Google wymaga wygenerowanego zasobu `default_web_client_id`.
- Prototyp zakłada domyślną bazę Firestore Standard w trybie produkcyjnym. Zweryfikuj `firestore.rules` na emulatorze Firebase przed publikacją. Do pracy z Firebase CLI na Windows potrzebny będzie Node.js LTS z npx.
- Test na dwóch urządzeniach wykonaj na różnych kontach. Wymień ID, prześlij i zaakceptuj zaproszenie. Utwórz pokój online, podaj drugiej osobie kod poza aplikacją i porównaj wyniki po obu turach. Znajomość nie jest wymagana do dołączenia. Pseudonimy w pokoju są odrębne od profilu lokalnego. Biblioteka nie jest synchronizowana i pozostaje wspólna dla urządzenia.

## Ograniczenia prototypu online

Dokumenty `links` zawierają pary UID i stan akceptacji. Zaproszenie na wpisane ID nie potwierdza istnienia konta. Dokumenty `rooms` zawierają pseudonimy, UID, zestaw tytułów i głosy. Reguły wykluczają listowanie pokojów. Dołączenie odbywa się przez aktualizację wolnego miejsca kodem. Pierwsze uwierzytelnione konto znające kod może zająć miejsce. Interfejs ukrywa głosy, ale obie osoby mają techniczny dostęp do dokumentu. Nie wpisuj danych osobowych.

Po 2 godzinach reguły blokują odczyt i zmianę pokoju. Nie usuwają automatycznie danych. Przed szerszym udostępnieniem trzeba ograniczyć próby dołączania po stronie serwera, rozdzielić prywatne głosy, zaplanować usuwanie porzuconych pokojów i sprawdzić reguły na niedozwolonych operacjach. Zakończenie pokoju przez jednego uczestnika zamyka go dla obu.
