# Etap 3 — wdrożenie prywatności

Projekt Firebase Spark `cinematch-985c3`, oddzielny Worker `cinematch-privacy`. Zachowaj istniejący Worker katalogu. Nie publikuj APK przed uruchomieniem usługi i reguł.

## Przygotowanie

1. Porównaj aktywne reguły z `git show 6774398:firestore.rules`. Zapisz bieżącą wersję reguł i indeksów. Rozwiąż różnice przed publikacją. Poinformuj użytkowników, że stare wersje utracą pokoje online.
2. Po zatwierdzeniu zmian IAM utwórz osobne konto usługi. Ogranicz dostęp do wymaganej bazy i operacji datastore.entities.get, list, create, update i delete. [Dostęp serwerowy](https://firebase.google.com/docs/firestore/use-rest-api) wymaga własnej kontroli dostępu. Sprawdź operacje na danych testowych.
3. Połącz definicje z `docs/firestore-privacy.indexes.json` z istniejącymi indeksami. Zachowaj pozostałe ustawienia. Poczekaj na gotowość indeksów grupy inbox dla sent i sender.
4. Uruchom emulator Firestore na 127.0.0.1:18281 z projektem demo-cinematch i plikiem firestore.rules. W katalogu projektu wykonaj

```powershell
node --test --test-concurrency=1 worker/index.test.mjs worker/privacy/room.test.mjs docs/firestore-library.test.mjs docs/firestore-privacy.test.mjs
node worker/node_modules/wrangler/bin/wrangler.js deploy --dry-run --config worker/privacy/wrangler.jsonc
```

## Publikacja po zatwierdzeniu

1. W Cloudflare skonfiguruj sekrety Workera FIRESTORE_SERVICE (JSON odrębnego konta usługi) i FIREBASE_WEB_KEY (klucz Firebase dla [Auth REST](https://firebase.google.com/docs/reference/rest/auth)). Nie zapisuj sekretów w Git, APK ani w logach. Upewnij się, że klucz pozwala na wywołania Auth z serwera.
2. Najpierw przetestuj na oddzielnym projekcie testowym z odpowiednio zmienionym identyfikatorem i adresem klienta. Harmonogram co 15 minut usuwa wygasłe pokoje, w tym stare po dwóch godzinach, i wiadomości starsze niż 30 dni. Zweryfikuj koszty operacji i limity obu usług.
3. W oknie aktualizacji opublikuj Workera z konfiguracją worker/privacy/wrangler.jsonc, sprawdź adres w aplikacji i odmowę żądań bez tokenu. Opublikuj sprawdzone reguły Firestore. Na dwóch kontach testowych sprawdź głosowanie, brak dostępu do cudzych głosów, blokady, ukrywanie statusu i synchronizację biblioteki. Dopiero wtedy wydaj APK.
4. Na jednorazowym koncie testowym sprawdź ponowne logowanie, potwierdzenie usunięcia i zakończenie czyszczenia po kolejnych cyklach. Monitoruj błędy harmonogramu i zaległe zadania. Jeśli dokument deletions/{uid} pozostaje pending, sprawdź wynik w Firebase Authentication. Wznów czyszczenie wyłącznie po potwierdzeniu usunięcia konta. Jeśli konto nadal istnieje, wyjaśnij błąd przed zdjęciem blokady.

## Wycofanie

Wstrzymaj wydawanie APK i obsługę nowych żądań. Rozlicz rozpoczęte usunięcia kont i zapewnij dalsze czyszczenie danych. Przed przywróceniem wcześniejszych reguł sprawdź, czy zachowują blokady i ograniczenia usuwanych kont. W razie potrzeby pozostaw pokoje wyłączone. Przywróć zgodną wersję aplikacji z etapu 2, sprawdź bibliotekę i logowanie. Po zakończeniu czyszczenia wyłącz harmonogram i odbierz zbędny dostęp usługi. Wycofanie kodu nie odtwarza usuniętych danych.

## Etap 7 – ponowienie usuwania konta

Po niejednoznacznej odpowiedzi Firebase blokada pozostaje aktywna. Jeśli konto nadal istnieje i właściciel nadal chce je usunąć, może po dwóch minutach ponownie potwierdzić usuwanie w tej samej sesji gościa lub po świeżym logowaniu na konto stałe. Worker sprawdza wersję dokumentu przy każdej zmianie blokady. Sam upływ czasu nie zatwierdza usuwania.

Jeśli Firebase usunął konto, ale Worker nie zapisał potwierdzenia, obowiązuje ręczna weryfikacja z punktu 4. Nie wylogowuj gościa w celu odświeżenia sesji. Firebase nadal samodzielnie weryfikuje żądanie usunięcia.

### Odzyskanie przerwanego zadania przez operatora

W osobnym katalogu administracyjnym umieść recover-deletion.mjs i zainstaluj firebase-admin (npm install firebase-admin). Użyj własnych Application Default Credentials operatora z odczytem Firebase Authentication i odczytem oraz zapisem w Firestore dla cinematch-985c3. Nie kopiuj klucza Workera.

Uruchom node recover-deletion.mjs UID. Tylko wynik ready po zweryfikowaniu zgłoszenia pozwala powtórzyć polecenie z opcją --apply. Skrypt ponownie weryfikuje brak użytkownika, sprawdza wersję dokumentu w transakcji i planuje czyszczenie za dwie godziny. Nie usuwa konta. Wynik account-exists oznacza, że właściciel może ponowić żądanie w aplikacji. Błąd usługi, zmiana wersji i aktywne konto pozostawiają blokadę bez zmian. Nie przypisuj ponownie UID w trakcie tej procedury.

## Blokady i pokoje

Przy dołączaniu nowej osoby Worker sprawdza blokady w obu kierunkach względem wszystkich obecnych graczy. Odczyt blokad i zapis składu odbywają się w jednej transakcji. Odmowa wejścia nie ujawnia, kto kogo zablokował. Blokada nie wyrzuca osób, które już są w pokoju.

Blokady i ponawianie usuwania konta wdrożono w Workerze cinematch-privacy (wersja 78e70232-6658-497c-8d6d-b174563749e1). Sama aktualizacja APK nie zmienia działania serwera. Testy w docs/firestore-privacy.test.mjs używają Firestore Emulator i projektu demo-cinematch.
