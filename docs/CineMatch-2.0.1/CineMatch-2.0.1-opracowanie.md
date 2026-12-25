<p align="center"><a href="https://www.ur.edu.pl/pl/uniwersytet/pliki-do-pobrania"><img src="logo-ur.png" alt="Uniwersytet Rzeszowski" width="420"></a></p>

Informatyka i ekonometria

Rok III  •  Semestr V

# CineMatch

**Dokumentacja projektu • wersja 2.0.1**

Aplikacja mobilna do wspólnego wyboru filmów i seriali

**Autor**  Kacper Kozłowski

**Przedmiot**  Programowanie urządzeń mobilnych

**Prowadzący**  dr inż. Przemysław Pardel

Rzeszów 2026

---

[Repozytorium i kod wersji 2.0.1](https://github.com/KozlowskiBeast/CineMatch/tree/fbfc59d8a478cb289e0601c93b5eb33a2bc3a8a2)

## Spis treści

1. [Problem i zakres projektu](#s1)
2. [Wymagania funkcjonalne](#s2)
3. [Wymagania jakościowe](#s3)
4. [Przypadki użycia](#s4)
5. [Przebieg trzech scenariuszy](#s5)
6. [Reguły wspólnego wyboru](#s6)
7. [Skąd biorą się polecenia](#s7)
8. [Wykorzystane technologie i narzędzia](#s8)
9. [Usługi sieciowe i przechowywanie danych](#s9)
10. [Środowisko pracy i testowanie](#s10)
11. [Architektura aplikacji](#s11)
12. [Klasy rundy lokalnej](#s12)
13. [Podział kodu na pakiety](#s13)
14. [Komponenty i interfejsy](#s14)
15. [Organizacja danych w Firestore](#s15)
16. [Synchronizacja i prywatność](#s16)
17. [Sekwencja zapisu tytułu](#s17)
18. [Sekwencja głosowania](#s18)
19. [Przebieg rundy demonstracyjnej](#s19)
20. [Plan testów odbiorowych](#s20)
21. [Wartości graniczne i automatyzacja](#s21)
22. [Uruchomienie i utrzymanie](#s22)
23. [Budowanie i weryfikacja wydania](#s23)
24. [Źródła i zakres opracowania](#s24)
25. [Jak korzystać z CineMatch](#s25)
26. [Pierwsze uruchomienie](#s26)
27. [Filmy i seriale](#s27)
28. [Gdzie obejrzeć film?](#s28)
29. [Wyszukiwanie tytułu](#s29)
30. [Film i serial w szczegółach](#s30)
31. [Wybór trybu](#s31)
32. [Filtry solo](#s32)
33. [Skróty na plakacie](#s33)
34. [Rozpoczęcie gry lokalnej](#s34)
35. [Runda lokalna](#s35)
36. [Zmiana gracza i przerwanie gry](#s36)
37. [Wyniki rundy](#s37)
38. [Historia dopasowań](#s38)
39. [Polecenia i ulubione gatunki](#s39)
40. [Lista do obejrzenia](#s40)
41. [Obejrzane filmy i oceny](#s41)
42. [Polubienia z Match](#s42)
43. [Ustawienia użytkownika](#s43)
44. [Ciemny motyw i kolory](#s44)
45. [Platformy w ustawieniach](#s45)
46. [Prywatność i historia decyzji](#s46)
47. [Wejście do gry online](#s47)
48. [Znajomi i skrzynka](#s48)
49. [Blokowanie i usunięcie konta](#s49)
50. [Dwa sposoby wejścia do pokoju](#s50)
51. [Zapraszanie uczestników](#s51)
52. [Skład i głosowanie](#s52)
53. [Oczekiwanie i wynik](#s53)

<a id="s1"></a>

## Problem i zakres projektu

Trzy osoby chcą wspólnie obejrzeć film. Każda ma kilka propozycji, ale pierwsza głośno wyrażona opinia może wpłynąć na pozostałe. CineMatch pozwala każdemu ocenić ten sam zestaw, zanim grupa zobaczy wynik.

### Cel i miara powodzenia

Runda kończy się po oddaniu wszystkich głosów. Wynik zawiera dokładnie te tytuły, które spełniły ustalony próg. Pusta lista też jest poprawnym wynikiem. Aplikacja nie powinna wówczas wskazywać przypadkowego zwycięzcy.

### Odbiorcy i role

Użytkownik wyszukuje filmy i prowadzi bibliotekę. Gospodarz ustala reguły i rozpoczyna rundę. Gracz ocenia karty. Jedna osoba może pełnić wszystkie trzy role. Zespół utrzymujący aplikację odpowiada za konfigurację usług i kontrolę dostępu.

### Granice systemu

Projekt obejmuje aplikację Android oraz serwery katalogu i głosowania. TMDB dostarcza metadane, a Firebase obsługuje konta i przechowuje dane. CineMatch nie odtwarza filmów, nie sprzedaje dostępu i nie gwarantuje aktualności ofert VOD.

### Zakres dokumentu

Opis dotyczy wersji 2.0.1. Wymagania odtworzono na podstawie działania i kodu aplikacji. Priorytety są propozycją autora opracowania. Numery ekranów w specyfikacji odpowiadają podpisom w galerii.

<a id="s2"></a>

## Wymagania funkcjonalne

Każdy wiersz łączy funkcję z celem użytkownika, testem i ekranem. P1 oznacza funkcję podstawową dla danego scenariusza, P2 oznacza funkcję uzupełniającą. Ostatnia kolumna podaje warunek odbioru.

| ID | Priorytet | Przypadek | Test / ekran | Kryterium akceptacji |
|---|---|---|---|---|
| FR01 | P1 | UC01 | T01 / 06–07 | Zmiana filtra zachowuje wpisany tytuł. |
| FR02 | P1 | UC02 | T02 / 15, 28 | Zakładka dodaje tytuł do kolejki bez otwierania szczegółów. |
| FR03 | P1 | UC03 | T03 / 16, 29 | Oko przenosi tytuł z kolejki na listę obejrzanych. |
| FR04 | P2 | UC04 | T04 / 30 | Po ponownym otwarciu widnieje zapisana ocena użytkownika. |
| FR05 | P2 | UC05 | T05 / 12, 31 | Polubienie z trybu solo pojawia się na liście polubionych. |
| FR06 | P1 | UC06, UC10 | T06 / 17–23 | W rundzie jednomyślnej wynik obejmuje tylko wspólne wybory. |
| FR07 | P1 | UC07 | T07 / 47–48 | Gospodarz widzi sześciocyfrowy kod nowego pokoju. |
| FR08 | P1 | UC08 | T08 / 46, 50 | Uczestnik z poprawnym kodem trafia do poczekalni. |
| FR09 | P1 | UC09 | T09 / 51–53 | Ostatni głos kończy zbieranie odpowiedzi i pozwala wyświetlić wynik. |

<a id="s3"></a>

## Wymagania jakościowe

Kryteria opisują zachowanie możliwe do sprawdzenia. Są celami odbioru wersji, a poniższe procedury nie oznaczają wykonania dodatkowych testów.

### NFR01   •   P1   •   Poufność głosów

T10. W trakcie głosowania sprawdź stan pokoju widoczny dla drugiego gracza. Liczba ujawnionych indywidualnych odpowiedzi ma wynosić zero. Sam postęp nie wystarcza do wyświetlenia wyniku. Dotyczy UC09.

### NFR02   •   P1   •   Praca bez sieci

T11. Po instalacji włącz tryb samolotowy. Dwóch graczy ma ukończyć rundę demonstracyjną z pięcioma kartami na osobę bez połączenia z katalogiem. Dotyczy UC06.

### NFR03   •   P1   •   Trwałość danych

T12. Na koncie testowym zapisz tytuł podczas przerwy w sieci. Po powrocie połączenia i potwierdzeniu synchronizacji sprawdź drugi klient. Dla tej pary typu i ID ma istnieć dokładnie jeden wpis w kolejce. Dotyczy UC02.

### NFR04   •   P2   •   Zgodność z Androidem

T13. Na urządzeniu z Androidem 7.0 (API 24) zainstaluj APK, otwórz Match i rozpocznij demonstrację. Kryterium stanowi wyświetlenie pierwszej karty bez awarii. Sam wpis minSdk nie potwierdza wyniku. Dotyczy UC06.

<a id="s4"></a>

## Przypadki użycia

Diagram pokazuje cele trzech ról. Gospodarz może też głosować jako gracz. Numer UC pozwala odnaleźć odpowiednie wymaganie i procedurę testową.

![Przypadki użycia](diagramy/d0.png)

### Relacje między przypadkami

Runda lokalna zawsze obejmuje zebranie głosów («include»). Zapis tytułu jest opcjonalnym rozszerzeniem wyszukiwania po dotknięciu zakładki («extend»).

<a id="s5"></a>

## Przebieg trzech scenariuszy

Scenariusze opisują stan początkowy, czynności, odgałęzienia i stan końcowy. Przykłady dotyczą pojedynczej biblioteki, wspólnego telefonu i osobnych urządzeń.

### UC02   •   Zapisanie filmu na później

Użytkownik widzi niezapisany film. Dotyka zakładki i otwiera bibliotekę. Film pojawia się w kolejce. Jeśli wybierze „Cofnij”, wpis znika. W przypadku utraty połączenia na koncie w chmurze należy odróżnić lokalną zmianę ikony od potwierdzenia zapisu przez serwer.

### UC06   •   Wspólny wybór przy jednym telefonie

Gospodarz podaje dwa imiona i wybiera demonstrację. Każdy gracz ocenia pięć kart, po czym aplikacja wyświetla wspólne propozycje. Powtórzone imiona trzeba poprawić przed rozpoczęciem. Jeśli nikt nie wybrał tego samego tytułu, grupa otrzymuje komunikat o braku dopasowań.

### UC08   •   Dołączenie do pokoju

Gospodarz utworzył pokój i jeszcze nie rozpoczął głosowania. Gracz z aktywną sesją wpisuje pseudonim oraz kod. Po przyjęciu zgłoszenia pojawia się na liście. Jeśli pokój jest pełny albo nieaktywny, gracz pozostaje poza nim i może poprosić o nowy kod.

<a id="s6"></a>

## Reguły wspólnego wyboru

Każdy gracz dostaje ten sam zestaw. Dla każdego tytułu CineMatch liczy głosy „Chcę obejrzeć”. Przy jednomyślności wszyscy muszą wyrazić zgodę. Przy progu 70% aplikacja zaokrągla wymaganą liczbę osób w górę.

### Wymagane głosy

Przy 2 graczach potrzeba 2 głosów. Przy 3 potrzeba 3, przy 4 potrzeba 3, a przy 5 potrzeba 4. Dla grupy 10 osób wystarczy 7. Przy dwóch i trzech graczach oba tryby dają ten sam wynik.

### Jeden telefon

W grze lokalnej bierze udział od 2 do 8 osób. Telefon przechodzi do następnego gracza po zakończeniu całej tury. Zestaw demonstracyjny ma 5 pozycji. Dla zestawu z katalogu można wybrać 10, 15, 20, 25 albo 30 tytułów.

### Osobne telefony

W pokoju online gra od 2 do 10 osób. Gospodarz przekazuje sześciocyfrowy kod i rozpoczyna głosowanie. Uczestnicy widzą postęp. Serwer wyznacza wynik. W małej grupie można niekiedy wywnioskować decyzję drugiej osoby na podstawie własnego głosu i wyniku.

<a id="s7"></a>

## Skąd biorą się polecenia

Sekcja „Dla Ciebie” korzysta z propozycji TMDB i własnej punktacji. Algorytm wybiera do czterech tytułów źródłowych. Rezerwuje miejsca zarówno dla wysoko ocenionych pozycji, jak i dla polubień. Ocena użytkownika zastępuje reakcję dotyczącą tego samego tytułu.

### Waga decyzji

Polubienie daje 6 punktów, superpolubienie 12. Przy ocenie od 7/10 liczy się jej część całkowita. Waga maleje o 1 punkt za każde 30 dni, maksymalnie o 3. W przypadku ocen używana jest data oznaczenia filmu jako obejrzanego.

### Przykład obliczenia

Film pojawia się na listach podobnych tytułów dla świeżego polubienia i superpolubienia. Dostaje 6 + 12 punktów. Ulubiony gatunek dodaje 8, podobieństwo do jednej z trzech ostatnich odrzuconych pozycji odejmuje 5. Łącznie to 21 punktów przed uwzględnieniem historii wyświetleń.

### Kolejność i dostępność

Niedawne wyświetlenie obniża wynik o 10 punktów. Aplikacja ogranicza serie podobnych gatunków i sprawdza dostępność na wybranych platformach. Jeśli brakuje trafień, uzupełnia listę tytułami z katalogu. Zestaw może zawierać do 20 propozycji.

<a id="s8"></a>

## Wykorzystane technologie i narzędzia

CineMatch składa się z aplikacji na Androida napisanej w Kotlinie oraz dwóch usług napisanych w JavaScripcie. Ich współpracę można prześledzić od wyświetlenia plakatu po zapis filmu i wybór wspólnego seansu.

### Kotlin i współprogramy

Kotlin służy do obsługi ekranów i reguł działania aplikacji. Przykładowo LocalRound.vote tworzy nowy stan rundy po każdym głosie. Współprogramy pozwalają czekać na odpowiedź serwera bez blokowania interfejsu, a Flow przekazuje kolejne zmiany biblioteki.

### Jetpack Compose, Material 3 i Navigation Compose

Compose buduje widok na podstawie aktualnych danych. Gdy film trafia do kolejki, na plakacie zmienia się kolor zakładki. Material 3 dostarcza przyciski, karty i motywy. Navigation Compose obsługuje przejścia między ekranami, na przykład z katalogu do opisu filmu.

### ViewModel i Hilt

ViewModel przechowuje stan ekranu przy zmianach konfiguracji telefonu. SearchViewModel obsługuje wyszukiwanie, a PosterViewModel odpowiada za skróty na plakacie. Hilt przekazuje potrzebne obiekty, np. LibraryRepository, dzięki czemu ekrany korzystają ze wspólnej obsługi biblioteki.

### Retrofit, OkHttp, Gson i Coil

Retrofit opisuje operacje dostępne przez interfejs TmdbApi. OkHttp przesyła żądania HTTP, a konwerter Gson zamienia odpowiedź JSON na obiekty aplikacji. Pobranie listy filmów i wyświetlenie obrazów to osobne zadania. Coil ładuje plakaty dla kart widocznych na ekranie.

<a id="s9"></a>

## Usługi sieciowe i przechowywanie danych

Otwarcie katalogu, zapisanie zakładki i oddanie głosu korzystają z różnych usług. Podział wynika z tego, kto powinien mieć dostęp do danych i w którym miejscu można wykonać daną operację.

### JavaScript i Cloudflare Workers

Cloudflare Workers uruchamia kod JavaScript po stronie serwera. Moduł worker/index.mjs pośredniczy w pobieraniu katalogu, więc klucza TMDB nie trzeba umieszczać w APK. Druga usługa, w worker/privacy, obsługuje pokoje, liczenie głosów i usuwanie wygasłych danych.

### TMDB i JustWatch

TMDB udostępnia między innymi identyfikatory, opisy, oceny i ścieżki do plakatów. Informacje o dostawcach VOD pochodzą z JustWatch za pośrednictwem TMDB. Dzięki temu karta tytułu może pokazać platformy dostępne w Polsce obok informacji o filmie.

### Firebase Authentication i Cloud Firestore

Firebase Authentication identyfikuje użytkownika i wydaje token sesji. Cloud Firestore przechowuje dokumenty, m.in. bibliotekę konta, znajomości oraz stan pokoju. Użytkownik może więc otworzyć tę samą bibliotekę na drugim urządzeniu. Indywidualne głosy przetwarza usługa serwerowa.

### Room i SQLite

Room udostępnia w Kotlinie operacje na lokalnej bazie SQLite. Dla gościa LibraryRepository kieruje zapis zakładki do MovieDao. Taki zapis pozostaje na telefonie po zamknięciu aplikacji. Po zalogowaniu na stałe konto repozytorium korzysta z osobnej biblioteki w chmurze.

<a id="s10"></a>

## Środowisko pracy i testowanie

Aplikacja na Androida i usługi sieciowe mają osobne zestawy narzędzi. Zmianę w regułach głosowania można dzięki temu sprawdzić niezależnie od wyglądu kart na telefonie.

### Android Studio, Android SDK i Gradle

Android Studio służy do pracy z kodem, uruchamiania emulatora i analizy logów. Android SDK dostarcza narzędzia platformy. Gradle pobiera zależności, kompiluje aplikację i tworzy APK. Plik app/build.gradle.kts określa konfigurację modułu i używane biblioteki.

### JUnit i testy interfejsu Compose

JUnit pozwala sprawdzać reguły rundy w środowisku JVM. Przykładowo LocalRoundTest weryfikuje jednomyślność graczy. Testy Compose wykonują czynności na urządzeniu lub emulatorze. PosterButtonsTest sprawdza, czy dotknięcie skrótu na plakacie pozostawia użytkownika w katalogu.

### Node.js, npm i Wrangler

Node.js uruchamia testy JavaScript poleceniem node --test. W katalogu worker skrypt npm test wywołuje ten mechanizm. Pozwala to sprawdzić logikę przed publikacją. Wrangler służy do wdrażania kodu w Cloudflare Workers i ustawiania sekretów usług.

### Git, GitHub i PlantUML

Git zapisuje historię zmian, a GitHub udostępnia kod i dokumentację projektu. Dzięki identyfikatorowi commitu można wrócić do kodu opisywanego wydania. PlantUML generuje diagramy z tekstu w pliku diagramy/modele.puml. Zmianę modelu można więc porównać w Git tak samo jak zmianę kodu.

<a id="s11"></a>

## Architektura aplikacji

Ekrany napisano w Kotlinie z użyciem Jetpack Compose. ViewModel przechowuje stan ekranu, a przepływy Flow przekazują aktualizacje danych. Hilt dostarcza zależności. Schemat pokazuje trzy główne drogi przepływu danych.

| Obszar | Obsługa | Dane |
|---|---|---|
| Ekran Compose | ViewModel | Repozytorium |
| Biblioteka | Room lub Firestore | Listy użytkownika |
| Katalog | Worker katalogu | TMDB |
| Pokój online | Worker prywatności | Firestore |

### Dane użytkownika

LibraryRepository rozdziela dane gościa od danych stałego konta. Room obsługuje lokalne listy. CloudLibrary odbiera zmiany dokumentów Firestore i przekazuje aktualny stan do interfejsu.

### Katalog

Retrofit i OkHttp przekazują żądania do Workera katalogu. Klucz usługi TMDB pozostaje na serwerze. Coil pobiera plakaty. Dostępność platform w Polsce pochodzi z JustWatch za pośrednictwem TMDB.

### Głosowanie

Firebase Authentication identyfikuje uczestników. Osobny Worker przyjmuje głosy i aktualizuje stan pokoju. Na telefon wracają informacje o postępie i wyniku.

<a id="s12"></a>

## Klasy rundy lokalnej

Model obejmuje stan rundy i obliczanie wyniku dla FR06. Metoda vote zwraca nowy stan. Ustawienia i tytuły mogą być współdzielone przez kolejne stany.

![Klasy rundy lokalnej](diagramy/d1.png)

### Krotności i odpowiedzialność

TogetherViewModel dziedziczy po ViewModel. Przechowuje najwyżej jedną bieżącą rundę. Pusty romb oznacza agregację tytułów istniejących także poza rundą. Dozwolone rozmiary to 5 w demonstracji oraz 10, 15, 20, 25 i 30 w katalogu.

<a id="s13"></a>

## Podział kodu na pakiety

Strzałka prowadzi od pakietu używającego do wykorzystywanego. Pokazano wybrane zależności kodu Androida, bez klas generowanych i konfiguracji Hilt.

![Podział kodu na pakiety](diagramy/d2.png)

### Od ekranu do danych

SearchViewModel odpowiada za FR01. PosterViewModel i LibraryRepository obsługują skróty FR02–03. HistoryViewModel obsługuje oceny FR04, a MatchViewModel karty solo FR05. TogetherViewModel koordynuje FR06–09 i korzysta z Online przy komunikacji z pokojem.

<a id="s14"></a>

## Komponenty i interfejsy

Diagram rozdziela elementy działające na telefonie i zewnętrzne usługi. Strzałka wskazuje usługę wywoływaną przez dany komponent.

![Komponenty i interfejsy](diagramy/d3.png)

### Granica zaufania

Aplikacja zarządza biblioteką przez SDK. W przypadku głosów wysyła żądanie do Workera, który rozpoznaje uczestnika i oblicza wynik. Rozdzielenie tych ścieżek pozwala ukryć pojedyncze odpowiedzi przed klientami.

<a id="s15"></a>

## Organizacja danych w Firestore

Identyfikator konta rozdziela prywatne biblioteki. Klucz tytułu zawiera typ i numer TMDB, np. movie_157336. Film i serial z tym samym numerem mają odrębne wpisy.

    users/{uid}     →     library/{key}     ·     preferences/discovery     ·     matchHistory/{round}
    profiles/{uid}     →     inbox/{message}     ·     blocks/{other}
    privateRooms/{code}     ↔     Worker     ↔     roomSecrets/{code}

### users/{uid}

Podkolekcja library zawiera decyzje, oznaczenie obejrzenia, ocenę i zakładkę. Dokument preferences/discovery przechowuje preferencje. W matchHistory zapisywane są wyniki rund.

### profiles/{uid}

Skrzynka inbox zawiera polecenia i zaproszenia. Podkolekcja blocks przechowuje blokady. Dokumenty friendCodes pomagają znaleźć profil, links opisują znajomości, a presence odpowiada za widoczność aktywności.

### privateRooms/{code}

Stan widoczny dla uczestników obejmuje skład, zestaw, postęp i wynik. Serwer przechowuje indywidualne odpowiedzi w roomSecrets. Po obliczeniu wyniku czyści głosy. Pokój wygasa po dwóch godzinach.

<a id="s16"></a>

## Synchronizacja i prywatność

Biblioteka gościa jest wspólna dla osób korzystających z trybu gościa na jednym urządzeniu. Konto e-mail lub Google ma odrębną bibliotekę w chmurze. Import kopiuje dane gościa, pozostawiając oryginał na urządzeniu.

### Kiedy znika internet

Zmiana na ekranie może pojawić się przed potwierdzeniem zapisu przez serwer. Stan synchronizacji sprawdzisz w profilu. Po odzyskaniu sieci poczekaj na potwierdzenie. Przy błędzie użyj przycisku ponownego połączenia.

### Cofanie zmian

Po oznaczeniu filmu jako obejrzanego przycisk „Cofnij” może przywrócić zakładkę. Room wykonuje tę operację w transakcji. Firestore sprawdza wersję wpisu i ewentualną ocenę. Cofnięcie w chmurze wymaga połączenia, aby nie nadpisać nowszej decyzji.

### Usuwanie danych

Wyczyszczenie decyzji Match usuwa polubienia, superpolubienia i odrzucenia. Usunięcie konta jest osobną operacją. Nie usuwa lokalnej biblioteki gościa ani wyników zapisanych u innych graczy. Wiadomości są przeznaczone do usunięcia po 30 dniach, a zadanie porządkowe działa co 15 minut.

<a id="s17"></a>

## Sekwencja zapisu tytułu

UC02 / FR02. Uproszczony przebieg pokazuje, jak jedna czynność prowadzi do wyboru magazynu danych. Karta reprezentuje interfejs wraz z obsługującym ją modelem widoku.

![Sekwencja zapisu tytułu](diagramy/d4.png)

### Jak odczytać wynik

Fragment alt rozdziela zapis gościa i zapis na koncie. Odświeżenie widoku przez obserwowaną listę nie dowodzi jeszcze, że serwer przyjął zmianę. Trwałość zapisu weryfikuje T12.

<a id="s18"></a>

## Sekwencja głosowania

UC06 / FR06. Każda poprawna odpowiedź przesuwa rundę o jedną kartę. W przykładzie pominięto zapis historii oraz obsługę przerwania gry.

![Sekwencja głosowania](diagramy/d5.png)

### Kiedy wolno pokazać wynik

Pętla obejmuje wszystkich uczestników. Przed ostatnim głosem lista matches pozostaje pusta. Po zakończeniu głosowania pusta lista oznacza już brak wspólnych tytułów. Rozróżnienie zapewnia właściwość finished.

<a id="s19"></a>

## Przebieg rundy demonstracyjnej

Scenariusz UC06 obejmuje przygotowanie gry, oddanie głosów i prezentację wyniku. Tory rozdzielają czynności gospodarza, graczy i aplikacji.

![Przebieg rundy demonstracyjnej](diagramy/d6.png)

### Trzy zakończenia

Prawidłowa runda może dać listę dopasowań albo pusty wynik. Błąd w formularzu kończy bieżącą próbę przed głosowaniem. Po korekcie można rozpocząć ponownie.

<a id="s20"></a>

## Plan testów odbiorowych

Każdy przypadek zaczyna się od osobnego zestawu danych. Użyj profilu testowego i nie wykonuj operacji na koncie innej osoby. Poniższe kroki są specyfikacją testów.

| ID | Wymaganie | Warunek i dane | Czynność | Oczekiwany wynik |
|---|---|---|---|---|
| T01 | FR01 | Katalog online | Wpisz Interstellar i zmień filtr. | Zapytanie pozostaje w polu. |
| T02 | FR02 | Pusta kolejka | Dotknij zakładki filmu A. | Katalog pozostaje otwarty. A jest w kolejce. |
| T03 | FR03 | A w kolejce | Dotknij oka na A. | A tylko w obejrzanych spośród tych dwóch list. |
| T04 | FR04 | A obejrzany | Nadaj 9/10 i wróć do listy. | Własna ocena A to 9/10. |
| T05 | FR05 | Nowa karta A | Wybierz serce. | A widnieje w polubionych. |
| T06 | FR06 | Demo, 2 osoby | Wybory A, B oraz A, C. Próg 100%. | Po 10 głosach wynikiem jest tylko A. |
| T07 | FR07 | Sesja online | Utwórz pokój dla filmów. | Kod ma 6 cyfr, gospodarz jest na liście. |
| T08 | FR08 | Wolny pokój | Wpisz aktualny kod na drugim urządzeniu. | Oba ekrany pokazują nowego gracza. |
| T09 | FR09 | 2 graczy, obaj za A | Dokończ głosowanie. | Oba urządzenia pokazują A w wynikach. |

<a id="s21"></a>

## Wartości graniczne i automatyzacja

Dla liczby graczy lokalnych prawidłowy przedział to 2–8. Testujemy wartości po obu stronach granic. Dla grupy online granica górna jest inna.

### T14   •   FR06   •   Liczba graczy

Przygotuj ustawienia demonstracji z różnymi nazwami. Dla 1 i 9 osób konstruktor LocalSettings powinien odrzucić dane. Dla 2, 5 i 8 osób powinien je przyjąć. Kontrola modelu pozwala sprawdzić także wartości niedostępne w interfejsie.

### T15   •   FR06   •   Próg zgodności

W grupie czteroosobowej ustaw próg 70%. Dwa głosy za filmem A nie wystarczą, trzy wystarczą. Zmień próg na jednomyślność. Ten sam film wymaga teraz czterech głosów.

### Przykłady z kodu testowego

LocalRoundTest.onlyUnanimousPicksAfterLastPlayer tworzy nową rundę, oddaje głosy i sprawdza listę wspólnych tytułów. GroupRoundTest.refuseEleventhPlayer sprawdza odrzucenie jedenastego gracza. Testy znajdują się w app/src/test.

### Co wymaga emulatora

PosterButtonsTest.actionsDoNotOpenDetails sprawdza skróty na plakacie, a TogetherTest.twoPeopleCanFinishAnOfflineRound przechodzi pełną demonstrację. Pliki są w app/src/androidTest. Wynik danego wydania należy odczytać z raportów uruchomienia.

<a id="s22"></a>

## Uruchomienie i utrzymanie

W Android Studio otwórz katalog główny. Zainstaluj SDK 35. Konfiguracja gradle/gradle-daemon-jvm.properties wskazuje JVM 25 dla demona Gradle. Polecenia PowerShell uruchamiaj w katalogu projektu.

### 1. Przygotuj środowisko

Do demonstracji użyj lokalnej rundy offline. Katalog korzysta z CATALOG_URL. Do pracy z własnym Firebase skonfiguruj app/google-services.json oraz serwer pokoi zgodnie z ETAP-4.md i docs/prywatnosc.md. Nie umieszczaj kluczy w repozytorium.

### 2. Zbuduj aplikację i uruchom testy JVM

Wykonaj .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest. Raport znajdziesz w app/build/reports/tests/testDebugUnitTest/index.html. Plik instalacyjny to app/build/outputs/apk/debug/app-debug.apk.

### 3. Sprawdź interfejs

Uruchom emulator testowy i wykonaj .\gradlew.bat :app:connectedDebugAndroidTest. Testy wymagające usług zewnętrznych uruchamiaj na osobnej konfiguracji. Instrukcje dotyczące serwerów zawiera docs/uruchomienie.md.

### 4. Aktualizuj dokumentację

Po zmianie funkcji porównaj wymaganie, scenariusz i test. Zaktualizuj właściwy zrzut oraz źródło diagramu w diagramy/modele.puml. Proponowany etap CI obejmuje testy JVM, kontrolę odnośników i publikację dokumentów. W tym opracowaniu nie wdrażano potoku.

<a id="s23"></a>

## Budowanie i weryfikacja wydania

Dokumentacja opisuje wydanie 2.0.1, kod wersji 4. W repozytorium odpowiada mu commit fbfc59d. Poniższe wyniki pochodzą z testów wydania. Tworzenie galerii było oddzielną sesją.

### Środowisko

Otwórz katalog projektu w Android Studio z Android SDK 35. Do logowania i synchronizacji potrzebna jest lokalna konfiguracja app/google-services.json. Polecenie gradlew.bat :app:assembleDebug tworzy plik app/build/outputs/apk/debug/app-debug.apk.

### Wyniki wydania

Przeszło 49 testów jednostkowych, 25 testów backendu i 15 testów na emulatorze. Dodatkowo sprawdzono dwa scenariusze synchronizacji z klientem REST na komputerze. Android Lint zgłosił 0 błędów i 37 ostrzeżeń.

### Zakres i ograniczenia

Sprawdzono utratę sieci przed zapisem i podczas zapisu. Nie był to test na dwóch fizycznych telefonach. Wydanie korzysta z podpisu debug. Przed dystrybucją sklepową potrzebna jest osobna konfiguracja aplikacji i podpisu oraz test na urządzeniach użytkowników.

<a id="s24"></a>

## Źródła i zakres opracowania

Opis funkcji pochodzi z kodu CineMatch i dokumentacji wydania. Materiały laboratorium posłużyły do uporządkowania wymagań, modeli i testów. Dokument nie przedstawia warunków zaliczenia przedmiotu.

[CineMatch 2.0.1  /  kod wersji fbfc59d](https://github.com/KozlowskiBeast/CineMatch/tree/fbfc59d8a478cb289e0601c93b5eb33a2bc3a8a2)

[Dokumentacja projektu i instrukcje uruchomienia](https://github.com/KozlowskiBeast/CineMatch/tree/fbfc59d8a478cb289e0601c93b5eb33a2bc3a8a2/docs)

### Uniwersytet Rzeszowski • Inżynieria oprogramowania

[1   Problem, interesariusze i zakres funkcji](https://dorota0501.github.io/Inzynieria_oprogramowania/docs/spotkanie-01.html)

[2   Wymagania, przypadki użycia i macierz śledzenia](https://dorota0501.github.io/Inzynieria_oprogramowania/docs/spotkanie-02.html)

[3   Struktura klas i podział na pakiety](https://dorota0501.github.io/Inzynieria_oprogramowania/docs/spotkanie-03.html)

[4   Komponenty i sekwencje](https://dorota0501.github.io/Inzynieria_oprogramowania/docs/spotkanie-04.html)

[5   Procesy, wartości brzegowe i testy](https://dorota0501.github.io/Inzynieria_oprogramowania/docs/spotkanie-05.html)

[6   Dokumentacja techniczna i automatyzacja](https://dorota0501.github.io/Inzynieria_oprogramowania/docs/spotkanie-06.html)

[7   Podsumowanie materiałów laboratoryjnych](https://dorota0501.github.io/Inzynieria_oprogramowania/docs/spotkanie-07.html)

Diagramy opracowano dla CineMatch w PlantUML. Zrzuty przedstawiają interfejs aplikacji. Dane filmowe i plakaty pochodzą z TMDB, a informacje o ofertach VOD z JustWatch za pośrednictwem TMDB.

<a id="s25"></a>

## Jak korzystać z CineMatch

Celem aplikacji jest znalezienie filmu lub serialu na wspólny wieczór. Jedna osoba może przeglądać katalog, a grupa może głosować na wspólną listę tytułów. Wystarczy jeden telefon, jeśli uczestnicy są w tym samym miejscu.

### Instalacja

Na telefonie z Androidem 7.0 lub nowszym otwórz plik CineMatch-2.0.1.apk. Wybierz aktualizację, jeśli masz wcześniejszą wersję z tym samym podpisem. Odinstalowanie usuwa lokalną bibliotekę gościa. To wersja debug przeznaczona do prezentacji i testów.

### Pokaz na zajęciach

Otwórz Match, wybierz „Utwórz pokój lokalny” i włącz zestaw demonstracyjny offline. Wpisz dwa imiona. Pierwszy gracz wybiera jeden tytuł, a drugi zaznacza ten sam film. Przy jednomyślności na ekranie wyniku zostanie tylko wspólny wybór.

### Jak czytać galerię

Zrzuty pochodzą z interfejsu Androida. Wpisy biblioteki, wyniki rund, nazwy graczy i kody pokojów są przykładowe. Widoki online pokazano na przygotowanych stanach aplikacji, bez publikowania danych prawdziwych użytkowników. Plakaty i oferty VOD mogą z czasem się zmieniać. Ujęcia pochodzą z różnych sesji, dlatego liczba filmów i motyw mogą się zmieniać.

Wersja Markdown używa względnych ścieżek do katalogów **ekrany** i **diagramy**. Po rozpakowaniu ZIP pozostaw je wraz z logo-ur.png obok pliku Markdown.

<a id="s26"></a>

## Pierwsze uruchomienie

Po uruchomieniu CineMatch przechodzi do katalogu. Dolny pasek służy do zmiany głównych sekcji. Do przeglądania filmów i gry na jednym urządzeniu nie trzeba tworzyć konta.

### 01 · Ekran startowy

Znak CineMatch pojawia się na czas powitania. Dotknięcie ekranu pozwala je pominąć.

<img src="ekrany/01-start.png" width="285" alt="Ekran startowy">

### 02 · Odkrywaj

Podpowiedź „Pierwszy seans” przedstawia katalog i sekcję Match. Oko na plakacie oznacza obejrzany tytuł, a zakładka zapisuje go na później.

<img src="ekrany/02-odkrywaj.png" width="285" alt="Odkrywaj">

<a id="s27"></a>

## Filmy i seriale

Przełączniki pod polem wyszukiwania zmieniają rodzaj wyświetlanych tytułów. Wybierz „Wszystko”, aby wrócić do mieszanego katalogu.

### 03 · Filmy

Dotknięcie plakatu otwiera szczegóły. Oko przenosi tytuł do obejrzanych, a zakładka zapisuje go na później.

<img src="ekrany/03-filmy.png" width="285" alt="Filmy">

### 04 · Seriale

Karta pokazuje rodzaj produkcji i rok. Lista seriali korzysta z osobnych identyfikatorów i gatunków.

<img src="ekrany/04-seriale.png" width="285" alt="Seriale">

<a id="s28"></a>

## Gdzie obejrzeć film?

Ustawienia VOD określają interesujące Cię serwisy w Polsce. Filtry zaawansowane pozwalają dodatkowo ograniczyć zbiór wyników. Dostępność oferty i polskiej wersji językowej warto potwierdzić u dostawcy.

### 05 · Moje VOD

Wyszukaj dostawcę i zaznacz platformy. Pusty wybór pozwala przeglądać kino oraz cały katalog VOD.

<img src="ekrany/05-vod.png" width="285" alt="Moje VOD">

### 06 · Filtry zaawansowane

Wybierz zakres ocen i lat produkcji. Przy wyszukiwaniu konkretnego tytułu aktywne filtry również mają znaczenie.

<img src="ekrany/06-filtry.png" width="285" alt="Filtry zaawansowane">

<a id="s29"></a>

## Wyszukiwanie tytułu

Wpisanie nazwy pozwala ponownie znaleźć również pozycje obejrzane lub odrzucone. To przydatne, gdy chcesz wrócić do konkretnego filmu pominiętego w propozycjach.

### 07 · Wyniki wyszukiwania

Wyniki dla tytułu Interstellar. Jeżeli lista jest pusta, usuń część filtrów albo skróć zapytanie.

<img src="ekrany/07-szukaj.png" width="285" alt="Wyniki wyszukiwania">

### 08 · Edycja zapytania

Dotknij pola wyszukiwania, aby poprawić nazwę. Krzyżyk po prawej stronie usuwa zapytanie.

<img src="ekrany/08-szczegoly.png" width="285" alt="Edycja zapytania">

<a id="s30"></a>

## Film i serial w szczegółach

Dotknij plakatu, by przeczytać opis i sprawdzić, gdzie można obejrzeć tytuł w Polsce. Na obu ekranach można zmienić status w bibliotece.

### 09 · Interstellar

Obok średniej ocen znajdziesz czas trwania i rok premiery. Film jest już w kolejce, dlatego przycisk pozwala go z niej usunąć.

<img src="ekrany/09-vod.png" width="285" alt="Interstellar">

### 10 · Gra o tron

Karta serialu podaje liczbę sezonów i odcinków oraz status produkcji. Tutaj można jeszcze dodać serial do kolejki.

<img src="ekrany/10-vod.png" width="285" alt="Gra o tron">

<a id="s31"></a>

## Wybór trybu

Match łączy trzy sposoby wyboru. W trybie solo budujesz własne preferencje. W trybie lokalnym uczestnicy przekazują sobie telefon. Pokój online służy do głosowania z osobnych urządzeń.

### 11 · Menu Match

Wybierz wspólną rundę, odkrywanie solo lub historię. Opcje gry przez internet znajdują się niżej.

<img src="ekrany/11-match.png" width="285" alt="Menu Match">

### 12 · Odkrywaj solo

Przesuń kartę w lewo, by ją odrzucić, w prawo, by polubić, albo w górę, by przyznać superpolubienie.

<img src="ekrany/12-solo.png" width="285" alt="Odkrywaj solo">

<a id="s32"></a>

## Filtry solo

W trybie solo możesz ograniczyć karty do wybranego typu produkcji. Zestaw gatunków zależy od tego, czy wybierzesz film, czy serial.

### 13 · Rodzaj produkcji

Opcja „Wszystko” łączy filmy i seriale. Preferowane platformy wybierzesz w sekcji „Moje VOD”.

<img src="ekrany/13-filtry.png" width="285" alt="Rodzaj produkcji">

### 14 · Gatunki filmów

Po wybraniu filmów pojawiają się przyciski gatunków. Tytuł musi spełniać wszystkie zaznaczone warunki.

<img src="ekrany/14-filtr.png" width="285" alt="Gatunki filmów">

<a id="s33"></a>

## Skróty na plakacie

Dwa przyciski w prawym górnym rogu karty pozwalają zmienić status filmu bez otwierania jego opisu.

### 15 · Zakładka

Po dodaniu do kolejki zakładka staje się żółta. Dotknij „Cofnij”, jeśli film trafił tam przez pomyłkę.

<img src="ekrany/15-zakladka.png" width="285" alt="Zakładka">

### 16 · Oko

Po oznaczeniu filmu jako obejrzanego pojawia się kolejna karta. Komunikat u dołu dotyczy poprzedniego tytułu.

<img src="ekrany/16-oko.png" width="285" alt="Oko">

<a id="s34"></a>

## Rozpoczęcie gry lokalnej

Na jednym telefonie może grać od dwóch do ośmiu osób. Po wpisaniu imion przewiń formularz do ustawień rundy.

### 17 · Lokalny pokój

Ustal liczbę osób i wpisz różne imiona. Puste pola pozostawią domyślne nazwy graczy.

<img src="ekrany/17-lokalny.png" width="285" alt="Lokalny pokój">

<a id="s35"></a>

## Runda lokalna

W trybie demonstracyjnym można przejść całą rundę bez internetu. Zwykła runda wymaga pobrania zestawu z katalogu. Każdy gracz otrzymuje te same tytuły.

### 18 · Dobór tytułów

Ustal długość rundy, typ produkcji i minimalną ocenę. Próg 70% odnosi się do głosów uczestników, a nie do oceny TMDB.

<img src="ekrany/18-opcje.png" width="285" alt="Dobór tytułów">

### 19 · Głosowanie

Na każdej karcie wybierz „Chcę obejrzeć” lub „Pomijam”. Pasek pokazuje postęp bieżącej osoby.

<img src="ekrany/19-glos.png" width="285" alt="Głosowanie">

<a id="s36"></a>

## Zmiana gracza i przerwanie gry

Po zakończeniu swojej tury przekaż urządzenie następnej osobie. Jeżeli ktoś przypadkowo wybierze zamknięcie pokoju, aplikacja poprosi o potwierdzenie.

### 20 · Przekazanie telefonu

Poprzednie odpowiedzi pozostają ukryte. Nowy uczestnik rozpoczyna własną turę przyciskiem „Zaczynam turę”.

<img src="ekrany/20-przekaz.png" width="285" alt="Przekazanie telefonu">

### 21 · Potwierdzenie wyjścia

Wybierz „Wróć”, żeby kontynuować grę. Zakończenie przerywa bieżącą rundę.

<img src="ekrany/21-wyjscie.png" width="285" alt="Potwierdzenie wyjścia">

<a id="s37"></a>

## Wyniki rundy

Po ostatniej turze aplikacja porównuje odpowiedzi dla każdego tytułu z ustalonym progiem. Jeśli nic nie spełnia warunku, grupa może zmienić ustawienia i spróbować ponownie.

### 22 · Mamy dopasowanie

Lista obejmuje produkcje, które uzyskały wymaganą liczbę głosów. Dotknij tytułu, by przejść do szczegółów.

<img src="ekrany/22-wynik.png" width="285" alt="Mamy dopasowanie">

### 23 · Brak wspólnego wyboru

Spróbujcie zmienić wymagane gatunki albo rozpocząć następną rundę z innym zestawem.

<img src="ekrany/23-brak.png" width="285" alt="Brak wspólnego wyboru">

<a id="s38"></a>

## Historia dopasowań

Historia dotyczy wyników wspólnych rund. Polubienia z trybu solo i osobista lista do obejrzenia znajdują się w bibliotece.

### 24 · Poprzednie rundy

Otwórz Match i wybierz „Historia dopasowań”. Tutaj możesz wrócić do wcześniejszego wyboru grupy.

<img src="ekrany/24-historia.png" width="285" alt="Poprzednie rundy">

<a id="s39"></a>

## Polecenia i ulubione gatunki

Sekcja „Dla Ciebie” łączy historię decyzji z zainteresowaniami użytkownika. Filmy ocenione na co najmniej 7/10, polubienia i superpolubienia pomagają znaleźć kolejne tytuły.

### 25 · Dla Ciebie

Podpowiedź przy filmie wyjaśnia, dlaczego pojawił się na liście. Użyj odświeżenia, aby zobaczyć kolejny zestaw.

<img src="ekrany/25-dlaciebie.png" width="285" alt="Dla Ciebie">

### 26 · Ulubione gatunki

Wskaż gatunki, do których chcesz częściej wracać. Zapisanie wyboru zmienia punktację następnych propozycji.

<img src="ekrany/26-gatunki.png" width="285" alt="Ulubione gatunki">

<a id="s40"></a>

## Lista do obejrzenia

Zakładka to sposób na odłożenie filmu na później. Otwórz sekcję „Do obejrzenia” w bibliotece, aby wrócić do zapisanych pozycji.

### 27 · Pusta kolejka

Wróć do katalogu i dotknij zakładki na plakacie, aby dodać pierwszy tytuł.

<img src="ekrany/27-pusta.png" width="285" alt="Pusta kolejka">

### 28 · Do obejrzenia

Lista zapisanych tytułów pozwala otworzyć szczegóły filmu bez ponownego wyszukiwania.

<img src="ekrany/28-kolejka.png" width="285" alt="Do obejrzenia">

<a id="s41"></a>

## Obejrzane filmy i oceny

Po seansie użyj ikony oka na plakacie. Na liście obejrzanych tytułów możesz wystawić własną ocenę i później ją zmienić.

### 29 · Obejrzane

Każdy obejrzany film można ocenić. Wynik należy do użytkownika i jest niezależny od średniej z TMDB.

<img src="ekrany/29-obejrzane.png" width="285" alt="Obejrzane">

### 30 · Moja ocena

Wybierz wartość na skali do 10 i zatwierdź przyciskiem „Zapisz ocenę”. Anulowanie pozostawia poprzednią wartość.

<img src="ekrany/30-ocena.png" width="285" alt="Moja ocena">

<a id="s42"></a>

## Polubienia z Match

Zakładka na plakacie zapisuje tytuł na później. Serce w trybie solo wyraża zainteresowanie i ma wpływ na rekomendacje.

### 31 · Polubione

Na tej liście znajdziesz polubienia oraz superpolubienia. Dostępne są trzy superpolubienia dziennie według czasu polskiego.

<img src="ekrany/31-polubione.png" width="285" alt="Polubione">

<a id="s43"></a>

## Ustawienia użytkownika

Profil pokazuje dane użytkownika, statystyki i stan biblioteki. Lokalna biblioteka gościa pozostaje na telefonie. Logowanie przez Google lub e-mail umożliwia używanie biblioteki w chmurze.

### 32 · Profil i wygląd

Sprawdź, gdzie zapisywane są dane. Niżej możesz włączyć ciemny motyw i wybrać jeden z sześciu kolorów.

<img src="ekrany/32-motyw.png" width="285" alt="Profil i wygląd">

### 33 · Edycja profilu

Zmień nazwę użytkownika lub wybierz zdjęcie. Zdjęcie profilowe jest przechowywane na urządzeniu.

<img src="ekrany/33-edycja.png" width="285" alt="Edycja profilu">

<a id="s44"></a>

## Ciemny motyw i kolory

Przełącznik „Ciemny motyw” zmienia tło. Kolor akcentów możesz dobrać osobno. Na obu zdjęciach widać ten sam profil.

### 34 · Malina

Różowy kolor wyróżnia kartę profilu, aktywny przełącznik i wybraną zakładkę.

<img src="ekrany/34-motyw.png" width="285" alt="Malina">

### 35 · Mięta

Po dotknięciu próbki zmiany widać od razu. Znacznik przy nazwie pokazuje bieżący wybór.

<img src="ekrany/35-mieta.png" width="285" alt="Mięta">

<a id="s45"></a>

## Platformy w ustawieniach

Panel „Moje odkrycia” można otworzyć także z profilu. Wybór sposobu sortowania i platform wpływa na katalog.

### 36 · Moje VOD

Wybierz pozycje popularne, najlepiej oceniane lub najnowsze.

<img src="ekrany/36-platformy.png" width="285" alt="Moje VOD">

### 37 · Lista dostawców

Przewiń listę lub wyszukaj platformę po nazwie. Zatwierdź przyciskiem „Zastosuj”.

<img src="ekrany/37-lista.png" width="285" alt="Lista dostawców">

<a id="s46"></a>

## Prywatność i historia decyzji

Informacje o danych i narzędzia porządkowania biblioteki znajdują się w profilu. Przed potwierdzeniem przeczytaj listę usuwanych elementów, szczególnie po zalogowaniu na kilku urządzeniach.

### 38 · Prywatność i dane

Okno opisuje przechowywanie biblioteki, aktywność znajomych, działanie pokojów oraz dostęp do katalogu.

<img src="ekrany/38-prywatnosc.png" width="285" alt="Prywatność i dane">

### 39 · Czyszczenie decyzji

Potwierdzenie usuwa reakcje Match. Obejrzane filmy, oceny i historia rozegranych rund pozostają zapisane.

<img src="ekrany/39-czyszczenie.png" width="285" alt="Czyszczenie decyzji">

<a id="s47"></a>

## Wejście do gry online

W sekcji Match wybierz „Zaloguj się lub graj jako gość”. Możesz skorzystać z konta e-mail, Google albo tymczasowej sesji gościa. Po wylogowaniu sesja gościa nie jest odzyskiwana.

### 40 · Logowanie

Wpisz adres e-mail i hasło lub użyj innego sposobu logowania. Lokalna gra nie wymaga zakładania konta.

<img src="ekrany/40-logowanie.png" width="285" alt="Logowanie">

### 41 · Rejestracja

Dodaj pseudonim oraz podaj adres e-mail i hasło. Ten widok pokazuje formularz przed wysłaniem danych.

<img src="ekrany/41-rejestracja.png" width="285" alt="Rejestracja">

<a id="s48"></a>

## Znajomi i skrzynka

Do odtworzenia widoków społecznościowych użyto przykładowego profilu Oli. Osoby, kody i wiadomości są fikcyjne. W działającej aplikacji zaproszenia i polecenia pojawiają się w skrzynce.

### 42 · Pokoje i znajomi

Utwórz pokój lub dołącz do istniejącego. Polecenie tytułu od znajomego można otworzyć bez wpisywania nazwy filmu.

<img src="ekrany/42-konto.png" width="285" alt="Pokoje i znajomi">

### 43 · Kontakty

Wyszukaj znajomego po pseudonimie, przyjmij zaproszenie albo przejdź do historii wspólnych dopasowań.

<img src="ekrany/43-znajomi.png" width="285" alt="Kontakty">

<a id="s49"></a>

## Blokowanie i usunięcie konta

Zrzuty pokazują okna przed potwierdzeniem. W trakcie przygotowywania tej galerii żaden kontakt nie został zablokowany i nie wysłano żądania usunięcia konta.

### 44 · Blokada kontaktu

Blokada usuwa znajomość lub zaproszenie. Worker przy dołączaniu sprawdza blokady obu stron. Nie usuwa graczy już obecnych w pokoju.

<img src="ekrany/44-blokada.png" width="285" alt="Blokada kontaktu">

### 45 · Usunięcie konta

Przeczytaj zakres usuwanych danych. Operacja jest trwała i wymaga wpisania słowa potwierdzającego.

<img src="ekrany/45-usuniecie.png" width="285" alt="Usunięcie konta">

<a id="s50"></a>

## Dwa sposoby wejścia do pokoju

Widoki pokazują rolę gościa oraz gospodarza. Dołączenie wymaga kodu z aktywnego pokoju. Numery użyte w dokumentacji służą wyłącznie jako ilustracja.

### 46 · Dołącz z kodem

Podaj imię i sześciocyfrowy kod od gospodarza. Po dołączeniu poczekaj na rozpoczęcie gry.

<img src="ekrany/46-dolacz.png" width="285" alt="Dołącz z kodem">

### 47 · Utwórz pokój online

Gospodarz wybiera długość rundy, typ tytułów, próg zgodności i filtry. Pozostali gracze otrzymają taki sam zestaw.

<img src="ekrany/47-pokoj.png" width="285" alt="Utwórz pokój online">

<a id="s51"></a>

## Zapraszanie uczestników

Gospodarz może przekazać kod wybranym osobom lub skorzystać z listy znajomych. Gra rozpoczyna się dopiero po dołączeniu co najmniej dwóch graczy łącznie z gospodarzem.

### 48 · Kod pokoju

Skopiuj numer i przekaż go uczestnikom poza publicznymi kanałami. Poniżej kodu widać aktualny skład pokoju.

<img src="ekrany/48-kod.png" width="285" alt="Kod pokoju">

### 49 · Zaproś znajomych

Zaznacz osoby, z którymi chcesz zagrać. W tym przykładzie nie wysłano żadnego zaproszenia.

<img src="ekrany/49-zapros.png" width="285" alt="Zaproś znajomych">

<a id="s52"></a>

## Skład i głosowanie

Na przykładzie trzech osób widać zaokrąglenie progu. Przy wyborze 70% dla trzech graczy potrzebne są trzy głosy za filmem. Indywidualne odpowiedzi nie pojawiają się na ekranach pozostałych osób.

### 50 · Poczekalnia

Sprawdź listę osób i minimalną liczbę zgodnych głosów. Tylko gospodarz rozpoczyna głosowanie.

<img src="ekrany/50-grupa.png" width="285" alt="Poczekalnia">

### 51 · Własna tura

Wybierz, czy chcesz obejrzeć daną pozycję. Numer rundy i liczba zakończonych tur pomagają śledzić postęp.

<img src="ekrany/51-online.png" width="285" alt="Własna tura">

<a id="s53"></a>

## Oczekiwanie i wynik

Po oddaniu ostatniego głosu uczestnik czeka na pozostałe osoby. Lista wspólnych tytułów jest gotowa po zakończeniu głosowania przez całą grupę.

### 52 · Oczekiwanie

Ekran wskazuje osoby, które jeszcze głosują, bez pokazywania treści ich odpowiedzi.

<img src="ekrany/52-czekanie.png" width="285" alt="Oczekiwanie">

### 53 · Wspólny wynik

W przykładzie dwa filmy uzyskały wymagane poparcie. Gospodarz może rozpocząć następną rundę lub zakończyć grę.

<img src="ekrany/53-final.png" width="285" alt="Wspólny wynik">
