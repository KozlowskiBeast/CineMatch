# Biblioteka CineMatch — etap 1

Punkt przywracania przed refaktoryzacją to 334f3ec. Ekrany, katalog i rekomendacje korzystają z LibraryRepository. Obecna implementacja deleguje do MovieDao. Dane nadal są wspólne dla instalacji. W tym etapie nie zmieniamy schematu Room ani reguł Firestore.

## Projekt synchronizacji na etap 2

| Ścieżka w Firestore | Dane | Uprawnienia |
| --- | --- | --- |
| profiles/{uid} | Istniejące alias i code | Obecne zasady kontaktów |
| users/{uid}/library/{type}_{id} | Typ movie lub tv, ID TMDB, tytuł, posterPath, reaction, watched, rating, watchlist, daty zmian | Tylko właściciel |
| users/{uid}/preferences/discovery | Identyfikatory gatunków i platform VOD | Tylko właściciel |
| users/{uid}/matchHistory/{roundId} | Data i wspólne wyniki rundy bez cudzych głosów | Tylko właściciel |
| links/{link} | Istniejące znajomości | Obecne zasady uczestników |

Identyfikator użytkownika pochodzi z Firebase Auth. Gość pozostaje w osobnym magazynie lokalnym. Zmiana konta zatrzymuje nasłuchy, czyści widok i przełącza magazyn przed kolejnym odczytem. Operacje oczekujące zachowują UID pierwotnego właściciela. Motyw pozostaje ustawieniem urządzenia.

Przed włączeniem synchronizacji należy wdrożyć i przetestować reguły prywatnych kolekcji. Sprawdzić właściciela, pola, typy, zgodność klucza z typem i ID oraz zakres oceny 1–10. Reakcja może być pusta lub przyjąć LIKE, SUPER_LIKE albo REJECT. Nie umieszczać biblioteki w profilu dostępnym znajomym.

Aktualizować wyłącznie zmienione pola. Dla tej samej właściwości przyjąć ostatni zapis zatwierdzony na serwerze. Oznaczenie jako obejrzane i usunięcie z listy do obejrzenia stanowią jeden zapis. Wyzerowanie reakcji nie usuwa oceny. Rozróżniać brak danych, ładowanie, zapis oczekujący i błąd.

## Migracja

1. Odizolować dotychczasową wspólną bibliotekę. Nie przypisywać jej automatycznie pierwszemu zalogowanemu kontu.
2. Pokazać liczbę pozycji i konto docelowe. Umożliwić pominięcie lub wybór pozycji. Wymagać potwierdzenia importu.
3. Scalić po typie i ID. Zachować istniejące decyzje w chmurze. Zapisać postęp według UID i wersji migracji. Ponowienie po przerwaniu nie może duplikować wpisów.
4. Potwierdzić zapis na serwerze przed oznaczeniem migracji jako ukończonej. Pozostawić oryginał do osobnej decyzji właściciela.

## Kryteria odbioru etapu 2

Testy na dwóch kontach i dwóch urządzeniach obejmują zmianę konta offline, odmowę dostępu do cudzych danych, reinstalację, konflikt edycji, wznowienie importu oraz rozdzielenie filmu i serialu o tym samym ID. Sprawdzić też niezależność reakcji, oceny i listy do obejrzenia.
