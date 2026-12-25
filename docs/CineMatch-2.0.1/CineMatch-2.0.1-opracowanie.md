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
3. [Konto, rekomendacje i kontakty](#s3)
4. [Wymagania jakościowe](#s4)
5. [Przypadki użycia](#s5)
6. [Cele użytkownika i właściciela konta](#s6)
7. [Przebieg trzech scenariuszy](#s7)
8. [Reguły wspólnego wyboru](#s8)
9. [Skąd biorą się polecenia](#s9)
10. [Wykorzystane technologie i narzędzia](#s10)
11. [Usługi sieciowe i przechowywanie danych](#s11)
12. [Środowisko pracy i testowanie](#s12)
13. [Architektura aplikacji](#s13)
14. [Klasy rundy lokalnej](#s14)
15. [Podział kodu na pakiety](#s15)
16. [Komponenty i interfejsy](#s16)
17. [Rozmieszczenie usług](#s17)
18. [Organizacja danych w Firestore](#s18)
19. [Lokalna baza Room](#s19)
20. [Słownik danych biblioteki](#s20)
21. [Dostęp do danych](#s21)
22. [Synchronizacja i prywatność](#s22)
23. [Synchronizacja dwóch klientów](#s23)
24. [Sekwencja zapisu tytułu](#s24)
25. [Sekwencja głosowania](#s25)
26. [Stany pokoju online](#s26)
27. [Głosowanie przez Internet](#s27)
28. [Przebieg rundy demonstracyjnej](#s28)
29. [Problemy z siecią i katalogiem](#s29)
30. [Pokoje i usuwanie konta](#s30)
31. [Plan testów odbiorowych](#s31)
32. [Testy konta i personalizacji](#s32)
33. [Wartości graniczne i automatyzacja](#s33)
34. [Uruchomienie i utrzymanie](#s34)
35. [Budowanie i weryfikacja wydania](#s35)
36. [Wnioski i dalszy rozwój](#s36)
37. [Źródła i zakres opracowania](#s37)
38. [Jak korzystać z CineMatch](#s38)
39. [Katalog i filtry](#s39)
40. [Od wyszukania do głosowania](#s40)
41. [Skróty i ustawienia rundy](#s41)
42. [Głosy, wyniki i historia](#s42)
43. [Polecenia i własne listy](#s43)
44. [Polubienia i wygląd](#s44)
45. [Prywatność i logowanie](#s45)
46. [Znajomi i tworzenie pokoju](#s46)
47. [Od zaproszenia do wyniku](#s47)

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

Opis dotyczy wersji 2.0.1. Wymagania odtworzono na podstawie działania i kodu aplikacji. Priorytety są propozycją autora opracowania. Numery ekranów w specyfikacji odpowiadają plikom w folderze ekrany. Galeria zawiera wybrane ujęcia.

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
| FR06 | P1 | UC06, UC10 | T06, T14, T15 / 17–23 | W rundzie jednomyślnej wynik obejmuje tylko wspólne wybory. |
| FR07 | P1 | UC07 | T07 / 47–48 | Gospodarz widzi sześciocyfrowy kod nowego pokoju. |
| FR08 | P1 | UC08 | T08 / 46, 50 | Gracz bez blokady z ważną sesją, nazwą i kodem dołącza do otwartej poczekalni z miejscem. |
| FR09 | P1 | UC09 | T09 / 51–53 | Ostatni głos kończy zbieranie odpowiedzi i pozwala wyświetlić wynik. |

<a id="s3"></a>

## Konto, rekomendacje i kontakty

Dalsza część wymagań obejmuje personalizację oraz operacje zależne od konta. Numer ekranu wskazuje miejsce rozpoczęcia czynności lub widok jej wyniku.

| ID | Priorytet | Przypadek | Test / ekran | Kryterium akceptacji |
|---|---|---|---|---|
| FR10 | P2 | UC11 | T16 / 25–26 | Propozycje uwzględniają oceny i zainteresowania użytkownika. |
| FR11 | P1 | UC12 | T17 / 41 | Nowy użytkownik może utworzyć konto e-mail i uzyskać sesję. |
| FR12 | P1 | UC13 | T18 / 40 | Po zalogowaniu otwiera się biblioteka właściwego konta. |
| FR13 | P2 | UC14 | T19 / 32 | Import uzupełnia brakujące dane i zachowuje oryginał gościa. |
| FR14 | P1 | UC15 | T20 / 28 | Drugi klient widzi zakładkę po potwierdzonym zapisie. |
| FR15 | P2 | UC16 | T21 / 42–43 | Po przyjęciu zaproszenia obie strony widzą znajomość. |
| FR16 | P1 | UC17 | T22 / 44 | Blokada uniemożliwia nowe zaproszenie od tej osoby. |
| FR17 | P2 | UC18 | T23 / 42 | Odbiorca może otworzyć polecony tytuł ze skrzynki. |
| FR18 | P1 | UC19 | T24 / 45 | Po zakończeniu usuwania konto nie pozwala się zalogować. |

<a id="s4"></a>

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

<a id="s5"></a>

## Przypadki użycia

Diagram pokazuje cele trzech ról. Gospodarz może też głosować jako gracz. Numer UC pozwala odnaleźć odpowiednie wymaganie i procedurę testową.

![Przypadki użycia](diagramy/d0.png)

### Relacje między przypadkami

Runda lokalna zawsze obejmuje zebranie głosów («include»). Zapis tytułu jest opcjonalnym rozszerzeniem wyszukiwania po dotknięciu zakładki («extend»).

<a id="s6"></a>

## Cele użytkownika i właściciela konta

Druga część diagramu obejmuje UC11–UC19. Jedna osoba może występować w obu rolach. Konto stałe jest potrzebne do przeniesienia lokalnej biblioteki i odczytania jej na innym urządzeniu.

![Cele użytkownika i właściciela konta](diagramy/d11.png)

### Kontakty i status

Nową osobę zaprasza się przez ID. Pseudonim filtruje istniejące kontakty i zaproszenia. Kod Social.online przyjmuje próg czterech minut. W wersji 2.0.1 komunikat o dwóch minutach na ekranie znajomych jest nieaktualny.

<a id="s7"></a>

## Przebieg trzech scenariuszy

Scenariusze opisują stan początkowy, czynności, odgałęzienia i stan końcowy. Przykłady dotyczą pojedynczej biblioteki, wspólnego telefonu i osobnych urządzeń.

### UC02   •   Zapisanie filmu na później

Użytkownik widzi niezapisany film. Dotyka zakładki i otwiera bibliotekę. Film pojawia się w kolejce. Jeśli wybierze „Cofnij”, wpis znika. W przypadku utraty połączenia na koncie w chmurze należy odróżnić lokalną zmianę ikony od potwierdzenia zapisu przez serwer.

### UC06   •   Wspólny wybór przy jednym telefonie

Gospodarz podaje dwa imiona i wybiera demonstrację. Każdy gracz ocenia pięć kart, po czym aplikacja wyświetla wspólne propozycje. Powtórzone imiona trzeba poprawić przed rozpoczęciem. Jeśli nikt nie wybrał tego samego tytułu, grupa otrzymuje komunikat o braku dopasowań.

### UC08   •   Dołączenie do pokoju

Gospodarz utworzył pokój i jeszcze nie rozpoczął głosowania. Gracz z aktywną sesją wpisuje pseudonim oraz kod. Po przyjęciu zgłoszenia pojawia się na liście. Jeśli pokój jest pełny albo nieaktywny, gracz pozostaje poza nim i może poprosić o nowy kod.

<a id="s8"></a>

## Reguły wspólnego wyboru

Każdy gracz dostaje ten sam zestaw. Dla każdego tytułu CineMatch liczy głosy „Chcę obejrzeć”. Przy jednomyślności wszyscy muszą wyrazić zgodę. Przy progu 70% aplikacja zaokrągla wymaganą liczbę osób w górę.

### Wymagane głosy

Przy 2 graczach potrzeba 2 głosów. Przy 3 potrzeba 3, przy 4 potrzeba 3, a przy 5 potrzeba 4. Dla grupy 10 osób wystarczy 7. Przy dwóch i trzech graczach oba tryby dają ten sam wynik.

### Jeden telefon

W grze lokalnej bierze udział od 2 do 8 osób. Telefon przechodzi do następnego gracza po zakończeniu całej tury. Zestaw demonstracyjny ma 5 pozycji. Dla zestawu z katalogu można wybrać 10, 15, 20, 25 albo 30 tytułów.

### Osobne telefony

W pokoju online gra od 2 do 10 osób. Gospodarz przekazuje sześciocyfrowy kod i rozpoczyna głosowanie. Uczestnicy widzą postęp. Serwer wyznacza wynik. W małej grupie można niekiedy wywnioskować decyzję drugiej osoby na podstawie własnego głosu i wyniku.

<a id="s9"></a>

## Skąd biorą się polecenia

Sekcja „Dla Ciebie” korzysta z propozycji TMDB i własnej punktacji. Algorytm wybiera do czterech tytułów źródłowych. Rezerwuje miejsca zarówno dla wysoko ocenionych pozycji, jak i dla polubień. Ocena użytkownika zastępuje reakcję dotyczącą tego samego tytułu.

### Waga decyzji

Polubienie daje 6 punktów, superpolubienie 12. Przy ocenie od 7/10 liczy się jej część całkowita. Waga maleje o 1 punkt za każde 30 dni, maksymalnie o 3. W przypadku ocen używana jest data oznaczenia filmu jako obejrzanego.

### Przykład obliczenia

Film pojawia się na listach podobnych tytułów dla świeżego polubienia i superpolubienia. Dostaje 6 + 12 punktów. Ulubiony gatunek dodaje 8, podobieństwo do jednej z trzech ostatnich odrzuconych pozycji odejmuje 5. Łącznie to 21 punktów przed uwzględnieniem historii wyświetleń.

### Kolejność i dostępność

Najpierw aplikacja preferuje tytuły spoza poprzedniego zestawu. W każdej grupie porównuje punkty, odejmując 10 za obecność w lokalnej historii propozycji. Sprawdza dostępność, urozmaica gatunki i uzupełnia zestaw z katalogu do 20 pozycji. Odrzucony tytuł nie jest dodatnim źródłem nawet przy wysokiej ocenie.

<a id="s10"></a>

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

<a id="s11"></a>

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

<a id="s12"></a>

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

<a id="s13"></a>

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

<a id="s14"></a>

## Klasy rundy lokalnej

Model obejmuje stan rundy i obliczanie wyniku dla FR06. Metoda vote zwraca nowy stan. Ustawienia i tytuły mogą być współdzielone przez kolejne stany.

![Klasy rundy lokalnej](diagramy/d1.png)

### Krotności i odpowiedzialność

TogetherViewModel dziedziczy po ViewModel. Przechowuje najwyżej jedną bieżącą rundę. Pusty romb oznacza agregację tytułów istniejących także poza rundą. Dozwolone rozmiary to 5 w demonstracji oraz 10, 15, 20, 25 i 30 w katalogu.

<a id="s15"></a>

## Podział kodu na pakiety

Strzałka prowadzi od pakietu używającego do wykorzystywanego. Pokazano wybrane zależności kodu Androida, bez klas generowanych i konfiguracji Hilt.

![Podział kodu na pakiety](diagramy/d2.png)

### Zależność zwrotna w kodzie

Kod katalogu w data.api korzysta z LibraryRepository. Pakiet together zależy od data.repository, który z kolei używa klasy MatchRecord z together. Ten cykl utrudnia rozdzielenie modułów. Można go usunąć, przenosząc MatchRecord do wspólnego modelu.

### Od funkcji do klas

SearchViewModel i PosterViewModel obsługują katalog i skróty. HistoryViewModel odpowiada za bibliotekę, MatchViewModel za wybór solo, a TogetherViewModel za rundy.

<a id="s16"></a>

## Komponenty i interfejsy

Diagram rozdziela elementy działające na telefonie i zewnętrzne usługi. Strzałka wskazuje usługę wywoływaną przez dany komponent.

![Komponenty i interfejsy](diagramy/d3.png)

### Granica zaufania

Aplikacja zarządza biblioteką przez SDK. W przypadku głosów wysyła żądanie do Workera, który rozpoznaje uczestnika i oblicza wynik. Rozdzielenie tych ścieżek pozwala ukryć pojedyncze odpowiedzi przed klientami.

<a id="s17"></a>

## Rozmieszczenie usług

Aplikacja działa na telefonie. Dwa zadania wymagające serwera to pośredniczenie w dostępie do TMDB i obsługa prywatnych operacji, w tym przeliczanie głosów.

![Rozmieszczenie usług](diagramy/d7.png)

### Co pozostaje dostępne offline

Telefon przechowuje lokalne dane i zestaw demonstracyjny. Wyszukanie nowego tytułu oraz głosowanie w pokoju sieciowym wymagają połączenia. Node.js służy do prac deweloperskich i testów.

<a id="s18"></a>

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

Stan widoczny dla uczestników obejmuje skład, zestaw, postęp i wynik. Serwer przechowuje indywidualne odpowiedzi w roomSecrets. Po obliczeniu wyniku czyści głosy. Pokój wygasa po dwóch godzinach. Zadania usunięcia kont obsługuje kolekcja deletions.

<a id="s19"></a>

## Lokalna baza Room

MovieDatabase w wersji schematu 5 udostępnia MovieDao. Cztery tabele bazy guest_library_v2 przechowują bibliotekę gościa. Starsza baza movie_recommender_db służy do importu.

### watchlist   •   kolejka

Klucz tworzą type i id. Pola title, posterPath i year opisują pozycję, a addedAt przechowuje czas dodania. Po oznaczeniu filmu jako obejrzanego aplikacja usuwa go z kolejki.

### watched_movies   •   obejrzane

Para type i id identyfikuje tytuł. voteAverage to średnia katalogowa, a opcjonalne userRating jest oceną użytkownika w skali 1–10. timestamp przechowuje czas oznaczenia obejrzenia.

### matched_movies   •   decyzje solo

Ten sam klucz identyfikuje reakcję matchType. Wartości LIKE, SUPER_LIKE i REJECT odpowiadają polubieniu, superpolubieniu i odrzuceniu. Film może jednocześnie występować w tabeli reakcji i w kolejce.

### favorite_genres   •   gatunki

Każdy gatunek ma liczbowy klucz id oraz nazwę name. Historia rund gościa i ostatnio proponowane tytuły są przechowywane oddzielnie w SharedPreferences. Tabele łączy logika aplikacji wykorzystująca identyfikatory produkcji.

<a id="s20"></a>

## Słownik danych biblioteki

Dokument users/{uid}/library/movie_157336 łączy kilka decyzji dotyczących jednego tytułu. Poniżej pokazano przykład dla filmu Interstellar. Czasy są przykładowymi liczbami milisekund od początku epoki Unix.

### Identyfikacja tytułu

type to tekst movie lub tv, id to liczba całkowita TMDB, a title to tekst. Opcjonalne poster, year, release i overview zawierają odpowiednio ścieżkę plakatu, rok, datę premiery oraz opis.

### Stan i oceny

savedAt, watchedAt i reactedAt to opcjonalne czasy całkowite. reaction zawiera tekst decyzji. Opcjonalne liczby rating i average przechowują ocenę użytkownika i średnią katalogową. Usunięcie zakładki może ustawić savedAt na null.

### Przykład dokumentu w formacie JSON

{"type":"movie", "id":157336, "title":"Interstellar", "savedAt":1760000000000, "reaction":"LIKE", "reactedAt":1760000005000}

### Odczyt przykładu

Użytkownik zapisał film, a pięć sekund później go polubił. Wpis trafi na dwie listy. Brak watchedAt oznacza, że w tym przykładzie film nie został jeszcze oznaczony jako obejrzany.

<a id="s21"></a>

## Dostęp do danych

Zestawienie dotyczy operacji klientów w regułach firestore.rules oraz wybranych operacji Workera. Sesja anonimowa umożliwia grę online, ale nie daje dostępu do chmurowej biblioteki stałego konta.

| Zasób | Gość | Konto stałe | Warunek | Zakres |
|---|---|---|---|---|
| Room | Lokalnie | Import | Ten sam telefon | Dane gościa wspólne na urządzeniu. |
| library | Brak | Właściciel | Zgodny UID | Własne wpisy po walidacji. |
| inbox | Z sesją | Z sesją | Własna skrzynka | Odczyt wiadomości. Wysyłka podlega osobnym regułom. |
| presence | Z sesją | Z sesją | Właściciel lub znajomy | Pobranie dostępnego statusu. |
| Pokój | Z sesją | Z sesją | Uczestnik przed wygaśnięciem | Odczyt privateRooms. Zapis wykonuje Worker. |
| Głosy | Brak | Brak | Wyłącznie serwer | Klient nie odczytuje roomSecrets. |
| Usuwanie | Brak | Brak | Zadania serwera | Klient zgłasza żądanie przez usługę. Nie edytuje kolekcji deletions. |

<a id="s22"></a>

## Synchronizacja i prywatność

Biblioteka gościa jest wspólna dla osób korzystających z trybu gościa na jednym urządzeniu. Konto e-mail lub Google ma odrębną bibliotekę w chmurze. Import kopiuje dane gościa, pozostawiając oryginał na urządzeniu.

### Kiedy znika internet

Zmiana na ekranie może pojawić się przed potwierdzeniem zapisu przez serwer. Stan synchronizacji sprawdzisz w profilu. Po odzyskaniu sieci poczekaj na potwierdzenie. Przy błędzie użyj przycisku ponownego połączenia.

### Cofanie zmian

Po oznaczeniu filmu jako obejrzanego przycisk „Cofnij” może przywrócić zakładkę. Room wykonuje tę operację w transakcji. Firestore sprawdza wersję wpisu i ewentualną ocenę. Cofnięcie w chmurze wymaga połączenia, aby nie nadpisać nowszej decyzji.

### Usuwanie danych

Wyczyszczenie decyzji Match usuwa polubienia, superpolubienia i odrzucenia. Usunięcie konta jest osobną operacją. Nie usuwa lokalnej biblioteki gościa ani wyników zapisanych u innych graczy. Wiadomości są przeznaczone do usunięcia po 30 dniach, a zadanie porządkowe działa co 15 minut.

<a id="s23"></a>

## Synchronizacja dwóch klientów

UC15. Klient A zapisuje reakcję, a drugi klient może w tym czasie ocenić ten sam film. Oba urządzenia korzystają ze wspólnego konta i tego samego klucza dokumentu.

![Synchronizacja dwóch klientów](diagramy/d9.png)

### Konflikty i import danych gościa

Zapis scala wskazane pola. Przy zmianie tego samego pola decyduje kolejność zapisów w Firestore. Import z profilu uzupełnia brakujące pola w transakcjach. Wartość null na koncie oznacza świadome usunięcie i nie jest traktowana jak brak pola.

<a id="s24"></a>

## Sekwencja zapisu tytułu

UC02 / FR02. Uproszczony przebieg pokazuje, jak jedna czynność prowadzi do wyboru magazynu danych. Karta reprezentuje interfejs wraz z obsługującym ją modelem widoku.

![Sekwencja zapisu tytułu](diagramy/d4.png)

### Jak odczytać wynik

Fragment alt rozdziela zapis gościa i zapis na koncie. Odświeżenie widoku przez obserwowaną listę nie dowodzi jeszcze, że serwer przyjął zmianę. Trwałość zapisu weryfikuje T12.

<a id="s25"></a>

## Sekwencja głosowania

UC06 / FR06. Każda poprawna odpowiedź przesuwa rundę o jedną kartę. W przykładzie pominięto zapis historii oraz obsługę przerwania gry.

![Sekwencja głosowania](diagramy/d5.png)

### Kiedy wolno pokazać wynik

Pętla obejmuje wszystkich uczestników. Przed ostatnim głosem lista matches pozostaje pusta. Po zakończeniu głosowania pusta lista oznacza już brak wspólnych tytułów. Rozróżnienie zapewnia właściwość finished.

<a id="s26"></a>

## Stany pokoju online

Gospodarz uruchamia głosowanie od dwóch uczestników. Wyjście gracza usuwa jego głosy i może zmienić wymagany próg. Przy mniej niż dwóch osobach nie można zakończyć liczenia nowego wyniku.

![Stany pokoju online](diagramy/d8.png)

### Koniec dostępu

Zamknięcie przez gospodarza lub upływ dwóch godzin od utworzenia kończy dostęp. Następna runda używa nowego zestawu tej samej długości i zachowuje termin wygaśnięcia pokoju.

<a id="s27"></a>

## Głosowanie przez Internet

UC09. Telefon przekazuje odpowiedź wraz z identyfikatorem rundy i pozycją karty. Worker sprawdza sesję i stan gry. Schemat pomija ponawianie operacji przy równoczesnych zmianach.

![Głosowanie przez Internet](diagramy/d10.png)

### Spójność wyniku

Worker zapisuje widok uczestników i stan prywatny we wspólnej operacji. Po zakończeniu rundy w widoku pozostają indeksy dopasowań. Zawartość indywidualnych kart głosowania jest czyszczona.

<a id="s28"></a>

## Przebieg rundy demonstracyjnej

Scenariusz UC06 obejmuje przygotowanie gry, oddanie głosów i prezentację wyniku. Tory rozdzielają czynności gospodarza, graczy i aplikacji.

![Przebieg rundy demonstracyjnej](diagramy/d6.png)

### Trzy zakończenia

Prawidłowa runda może dać listę dopasowań albo pusty wynik. Błąd w formularzu kończy bieżącą próbę przed głosowaniem. Po korekcie można rozpocząć ponownie.

<a id="s29"></a>

## Problemy z siecią i katalogiem

Przy diagnozie najpierw ustal, czy błąd dotyczy pobierania katalogu, zapisu biblioteki czy gry online. Każda z tych operacji korzysta z innej ścieżki.

### Katalog nie odpowiada

Sprawdź połączenie i ponów pobranie. Jeżeli otrzymujesz odpowiedź bez wyników, wyłącz filtry i skróć tytuł. Brak wyniku przy aktywnych filtrach nie przesądza o awarii. Bez internetu wybierz zestaw demonstracyjny w Match.

### Nie widać filmu na drugim telefonie

Sprawdź, czy oba urządzenia używają tego samego stałego konta. Otwórz profil i odczytaj stan zapisu. Przy zmianach oczekujących przywróć sieć i poczekaj na potwierdzenie. Przy błędzie ponów połączenie. Nie usuwaj danych aplikacji w trakcie synchronizacji.

### Usługa osiągnęła limit

Ograniczenia liczby zapytań do katalogu i limity Firestore mogą wystąpić niezależnie. Odczekaj przed ponowieniem. Jeśli problem wraca, zapisz godzinę, nazwę ekranu i komunikat. Opiekun usługi powinien sprawdzić wykorzystanie limitu po stronie odpowiedniej usługi.

### Logowanie się nie udaje

Sprawdź połączenie, metodę logowania i adres konta. Przy własnej kompilacji porównaj identyfikator aplikacji, konfigurację Firebase i podpis dla Google. W zgłoszeniu pomiń hasła, tokeny i dane innych osób.

<a id="s30"></a>

## Pokoje i usuwanie konta

Poniższe przypadki uzupełniają podstawowe scenariusze. Przy operacjach nieodwracalnych sprawdź stan konta, zanim ponowisz żądanie.

### Odmowa dołączenia

Sprawdź sześć cyfr kodu i pseudonim. Gospodarz powinien potwierdzić, że pokój jest otwarty i ma wolne miejsce. Rozpoczęta runda, dziesięciu uczestników, wygaśnięcie lub blokada mogą uniemożliwić wejście.

### Wyjście gracza i utrata połączenia

Gdy zapis głosu się nie uda, sprawdź aktualną kartę i postęp przed ponowieniem. Samo rozłączenie telefonu nie jest równoznaczne z opuszczeniem pokoju. Gdy uczestnik wybierze wyjście, jego głosy przestają się liczyć. Gospodarz może zamknąć pokój dla wszystkich.

### Potwierdzenie usunięcia

W sekcji konta wybierz usuwanie i przeczytaj listę danych. Dla stałego konta wymagane jest niedawne logowanie, w ciągu pięciu minut. Wpisanie USUŃ i wybranie „Usuń trwale” uruchamia operację. Lokalne dane gościa oraz wyniki innych osób pozostają.

### Brak potwierdzenia

Nie wylogowuj sesji gościa. Odczekaj dwie minuty i ponów próbę tylko wtedy, gdy konto wciąż istnieje i nadal chcesz je usunąć. Przy niejednoznacznym stanie opiekun usługi powinien skorzystać z procedury w docs/prywatnosc.md.

<a id="s31"></a>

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

<a id="s32"></a>

## Testy konta i personalizacji

Przypadki T16–T24 uzupełniają plan odbioru. Każdy test wymaga odrębnych danych, a usuwanie należy sprawdzać wyłącznie na jednorazowym koncie testowym.

| ID | Wymaganie | Warunek i dane | Czynność | Oczekiwany wynik |
|---|---|---|---|---|
| T16 | FR10 | Zestaw kontrolny | Dodaj ulubiony gatunek jednej z równych propozycji. | Jej wynik rośnie o 8 punktów. |
| T17 | FR11 | Wolny e-mail | Zarejestruj konto i otwórz profil. | Sesja wskazuje nowe konto. |
| T18 | FR12 | Zapisany film A | Zaloguj się na to samo konto. | A wraca po synchronizacji. |
| T19 | FR13 | Ocena 9 na koncie | Importuj dane gościa z oceną 6. | Pozostaje 9 na koncie i 6 u gościa. |
| T20 | FR14 | Dwa klienty | Na A zapisz film i poczekaj na synchronizację. | B widzi jeden wpis filmu. |
| T21 | FR15 | Dwa profile | Zaproś przez ID i przyjmij na B. | Po obu stronach widać znajomość. |
| T22 | FR16 | Blokada A przez B | Spróbuj zaprosić B z konta A. | Do B nie trafia zaproszenie. |
| T23 | FR17 | Znajomość A i B | Poleć film z A i otwórz go na B. | Otwiera się właściwy tytuł. |
| T24 | FR18 | Świeża sesja | Potwierdź usunięcie i odczekaj do końca operacji. | Logowanie tym samym kontem e-mail się nie udaje. |

<a id="s33"></a>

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

<a id="s34"></a>

## Uruchomienie i utrzymanie

W Android Studio otwórz katalog główny. Zainstaluj SDK 35. Konfiguracja gradle/gradle-daemon-jvm.properties wskazuje JVM 25 dla demona Gradle. Polecenia PowerShell uruchamiaj w katalogu projektu.

### 1. Przygotuj środowisko

Do demonstracji użyj lokalnej rundy offline. Katalog korzysta z CATALOG_URL. Do pracy z własnym Firebase skonfiguruj app/google-services.json oraz serwer pokoi zgodnie z ETAP-4.md i docs/prywatnosc.md. Nie umieszczaj kluczy w repozytorium.

### 2. Zbuduj aplikację i uruchom testy JVM

Wykonaj .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest. Raport znajdziesz w app/build/reports/tests/testDebugUnitTest/index.html. Plik instalacyjny to app/build/outputs/apk/debug/app-debug.apk.

### 3. Sprawdź interfejs

Uruchom emulator testowy i wykonaj .\gradlew.bat :app:connectedDebugAndroidTest. Testy wymagające usług zewnętrznych uruchamiaj na osobnej konfiguracji. Instrukcje dotyczące serwerów zawiera docs/uruchomienie.md.

### 4. Testy usług zewnętrznych

Domyślny zestaw pomija OnlineRoundTest bez argumentu liveRooms=true oraz DeviceSyncTest bez ustawionej roli. Instrukcje znajdują się w docs/uruchomienie.md oraz docs/biblioteka.md. Próby wykonuj w odizolowanym środowisku testowym. W raporcie podaj wersję, datę, urządzenie i liczbę testów pominiętych.

<a id="s35"></a>

## Budowanie i weryfikacja wydania

Dokumentacja opisuje wydanie 2.0.1, kod wersji 4. W repozytorium odpowiada mu commit fbfc59d. Poniższe wyniki pochodzą z testów wydania. Tworzenie galerii było oddzielną sesją.

### Środowisko

Otwórz katalog projektu w Android Studio z Android SDK 35. Do logowania i synchronizacji potrzebna jest lokalna konfiguracja app/google-services.json. Polecenie gradlew.bat :app:assembleDebug tworzy plik app/build/outputs/apk/debug/app-debug.apk.

### Wyniki wydania

Przeszło 49 testów jednostkowych, 25 testów backendu i 15 testów na emulatorze. Dodatkowo sprawdzono dwa scenariusze synchronizacji z klientem REST na komputerze. Android Lint zgłosił 0 błędów i 37 ostrzeżeń.

### Zakres i ograniczenia

Sprawdzono utratę sieci przed zapisem i podczas zapisu. Nie był to test na dwóch fizycznych telefonach. Wydanie korzysta z podpisu debug. Przed dystrybucją sklepową potrzebna jest osobna konfiguracja aplikacji i podpisu oraz test na urządzeniach użytkowników.

<a id="s36"></a>

## Wnioski i dalszy rozwój

CineMatch pozwala wybrać film zarówno przy jednym telefonie, jak i w grupie korzystającej z osobnych urządzeń. Najważniejszą decyzją projektową było oddzielenie prywatnych odpowiedzi od wyniku widocznego dla grupy.

### Realizacja celu

Tryb lokalny zmniejsza próg wejścia, bo uczestnicy nie potrzebują kont. W pokoju online wszyscy widzą ten sam zestaw oraz postęp. Brak dopasowania jest poprawnym wynikiem i pozwala grupie świadomie zmienić zasady następnej rundy.

### Problem i rozwiązanie

Podczas przerwy w sieci jeden klient może ocenić film, a drugi zmienić reakcję. Zapisywanie wybranych pól pozwala zachować obie zmiany. Przy jednoczesnej edycji tej samej oceny nadal znaczenie ma kolejność zapisów.

### Granice oceny projektu

Testy logiki potwierdzają sposób liczenia głosów. Nie mierzą satysfakcji widzów ani czasu potrzebnego na wybór filmu. Dostępność VOD zależy od danych zewnętrznych. Próba synchronizacji z klientem REST nie zastępuje testu na dwóch fizycznych telefonach.

### Kolejne prace

W pierwszej kolejności warto ujednolicić opis statusu online oraz sprawdzić synchronizację na dwóch telefonach. Następnie można zmierzyć czas wyboru filmu w kilku grupach i porównać odsetek rund z dopasowaniem przy obu progach.

<a id="s37"></a>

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

<a id="s38"></a>

## Jak korzystać z CineMatch

Celem aplikacji jest znalezienie filmu lub serialu na wspólny wieczór. Jedna osoba może przeglądać katalog, a grupa może głosować na wspólną listę tytułów. Wystarczy jeden telefon, jeśli uczestnicy są w tym samym miejscu.

### Instalacja

Na telefonie z Androidem 7.0 lub nowszym otwórz plik CineMatch-2.0.1.apk. Wybierz aktualizację, jeśli masz wcześniejszą wersję z tym samym podpisem. Odinstalowanie usuwa lokalną bibliotekę gościa. To wersja debug przeznaczona do prezentacji i testów.

### Pokaz na zajęciach

Otwórz Match, wybierz „Utwórz pokój lokalny” i włącz zestaw demonstracyjny offline. Wpisz dwa imiona. Pierwszy gracz wybiera jeden tytuł, a drugi zaznacza ten sam film. Przy jednomyślności na ekranie wyniku zostanie tylko wspólny wybór.

### Jak czytać galerię

Kolaże obejmują 53 ujęcia z różnych sesji emulatora. Nazwy, kody i wyniki są przykładowe. Widoki online przygotowano na danych demonstracyjnych. Numery podpisów odpowiadają pełnym plikom PNG.

Wersja Markdown używa względnych ścieżek do katalogów **ekrany** i **diagramy**. Po rozpakowaniu ZIP pozostaw je wraz z logo-ur.png obok pliku Markdown. Kliknij miniaturę, aby otworzyć cały zrzut.

<a id="s39"></a>

## Katalog i filtry

Wybierz filmy lub seriale. „Moje VOD” zawęża katalog do dostawców w Polsce. Dostępność oferty sprawdź u dostawcy.

<table><tr><td align="center"><a href="ekrany/01-start.png"><img width="205" src="ekrany/01-start.png" alt="Ekran startowy"></a><br><b>01 · Ekran startowy</b></td><td align="center"><a href="ekrany/02-odkrywaj.png"><img width="205" src="ekrany/02-odkrywaj.png" alt="Odkrywaj"></a><br><b>02 · Odkrywaj</b></td><td align="center"><a href="ekrany/03-filmy.png"><img width="205" src="ekrany/03-filmy.png" alt="Filmy"></a><br><b>03 · Filmy</b></td></tr></table>

<table><tr><td align="center"><a href="ekrany/04-seriale.png"><img width="205" src="ekrany/04-seriale.png" alt="Seriale"></a><br><b>04 · Seriale</b></td><td align="center"><a href="ekrany/05-vod.png"><img width="205" src="ekrany/05-vod.png" alt="Moje VOD"></a><br><b>05 · Moje VOD</b></td><td align="center"><a href="ekrany/06-filtry.png"><img width="205" src="ekrany/06-filtry.png" alt="Filtry zaawansowane"></a><br><b>06 · Filtry zaawansowane</b></td></tr></table>

<a id="s40"></a>

## Od wyszukania do głosowania

Wpisz nazwę i otwórz plakat. W trybie solo ruch w lewo odrzuca, w prawo oznacza polubienie, a w górę przyznaje superpolubienie.

<table><tr><td align="center"><a href="ekrany/07-szukaj.png"><img width="205" src="ekrany/07-szukaj.png" alt="Wyniki wyszukiwania"></a><br><b>07 · Wyniki wyszukiwania</b></td><td align="center"><a href="ekrany/08-szczegoly.png"><img width="205" src="ekrany/08-szczegoly.png" alt="Edycja zapytania"></a><br><b>08 · Edycja zapytania</b></td><td align="center"><a href="ekrany/09-vod.png"><img width="205" src="ekrany/09-vod.png" alt="Interstellar"></a><br><b>09 · Interstellar</b></td></tr></table>

<table><tr><td align="center"><a href="ekrany/10-vod.png"><img width="205" src="ekrany/10-vod.png" alt="Gra o tron"></a><br><b>10 · Gra o tron</b></td><td align="center"><a href="ekrany/11-match.png"><img width="205" src="ekrany/11-match.png" alt="Menu Match"></a><br><b>11 · Menu Match</b></td><td align="center"><a href="ekrany/12-solo.png"><img width="205" src="ekrany/12-solo.png" alt="Odkrywaj solo"></a><br><b>12 · Odkrywaj solo</b></td></tr></table>

<a id="s41"></a>

## Skróty i ustawienia rundy

Zakładka zapisuje na później, oko oznacza obejrzenie. Po pomyłce wybierz „Cofnij”. W grze lokalnej wpisz różne imiona lub zostaw domyślne.

<table><tr><td align="center"><a href="ekrany/13-filtry.png"><img width="205" src="ekrany/13-filtry.png" alt="Rodzaj produkcji"></a><br><b>13 · Rodzaj produkcji</b></td><td align="center"><a href="ekrany/14-filtr.png"><img width="205" src="ekrany/14-filtr.png" alt="Gatunki filmów"></a><br><b>14 · Gatunki filmów</b></td><td align="center"><a href="ekrany/15-zakladka.png"><img width="205" src="ekrany/15-zakladka.png" alt="Zakładka"></a><br><b>15 · Zakładka</b></td></tr></table>

<table><tr><td align="center"><a href="ekrany/16-oko.png"><img width="205" src="ekrany/16-oko.png" alt="Oko"></a><br><b>16 · Oko</b></td><td align="center"><a href="ekrany/17-lokalny.png"><img width="205" src="ekrany/17-lokalny.png" alt="Lokalny pokój"></a><br><b>17 · Lokalny pokój</b></td><td align="center"><a href="ekrany/18-opcje.png"><img width="205" src="ekrany/18-opcje.png" alt="Dobór tytułów"></a><br><b>18 · Dobór tytułów</b></td></tr></table>

<a id="s42"></a>

## Głosy, wyniki i historia

Po swojej turze przekaż telefon kolejnej osobie. Historia pokazuje do 30 ostatnich rund z dopasowaniem i pomija demonstracje.

<table><tr><td align="center"><a href="ekrany/19-glos.png"><img width="205" src="ekrany/19-glos.png" alt="Głosowanie"></a><br><b>19 · Głosowanie</b></td><td align="center"><a href="ekrany/20-przekaz.png"><img width="205" src="ekrany/20-przekaz.png" alt="Przekazanie telefonu"></a><br><b>20 · Przekazanie telefonu</b></td><td align="center"><a href="ekrany/21-wyjscie.png"><img width="205" src="ekrany/21-wyjscie.png" alt="Potwierdzenie wyjścia"></a><br><b>21 · Potwierdzenie wyjścia</b></td></tr></table>

<table><tr><td align="center"><a href="ekrany/22-wynik.png"><img width="205" src="ekrany/22-wynik.png" alt="Mamy dopasowanie"></a><br><b>22 · Mamy dopasowanie</b></td><td align="center"><a href="ekrany/23-brak.png"><img width="205" src="ekrany/23-brak.png" alt="Brak wspólnego wyboru"></a><br><b>23 · Brak wspólnego wyboru</b></td><td align="center"><a href="ekrany/24-historia.png"><img width="205" src="ekrany/24-historia.png" alt="Poprzednie rundy"></a><br><b>24 · Poprzednie rundy</b></td></tr></table>

<a id="s43"></a>

## Polecenia i własne listy

Zaznacz ulubione gatunki. W bibliotece znajdziesz kolejkę i obejrzane produkcje. Własną ocenę możesz później zmienić.

<table><tr><td align="center"><a href="ekrany/25-dlaciebie.png"><img width="205" src="ekrany/25-dlaciebie.png" alt="Dla Ciebie"></a><br><b>25 · Dla Ciebie</b></td><td align="center"><a href="ekrany/26-gatunki.png"><img width="205" src="ekrany/26-gatunki.png" alt="Ulubione gatunki"></a><br><b>26 · Ulubione gatunki</b></td><td align="center"><a href="ekrany/27-pusta.png"><img width="205" src="ekrany/27-pusta.png" alt="Pusta kolejka"></a><br><b>27 · Pusta kolejka</b></td></tr></table>

<table><tr><td align="center"><a href="ekrany/28-kolejka.png"><img width="205" src="ekrany/28-kolejka.png" alt="Do obejrzenia"></a><br><b>28 · Do obejrzenia</b></td><td align="center"><a href="ekrany/29-obejrzane.png"><img width="205" src="ekrany/29-obejrzane.png" alt="Obejrzane"></a><br><b>29 · Obejrzane</b></td><td align="center"><a href="ekrany/30-ocena.png"><img width="205" src="ekrany/30-ocena.png" alt="Moja ocena"></a><br><b>30 · Moja ocena</b></td></tr></table>

<a id="s44"></a>

## Polubienia i wygląd

Polubienia są niezależne od kolejki. Dzienny limit trzech superpolubień odnawia się o północy czasu polskiego. W profilu zmienisz wygląd aplikacji.

<table><tr><td align="center"><a href="ekrany/31-polubione.png"><img width="205" src="ekrany/31-polubione.png" alt="Polubione"></a><br><b>31 · Polubione</b></td><td align="center"><a href="ekrany/32-motyw.png"><img width="205" src="ekrany/32-motyw.png" alt="Profil i wygląd"></a><br><b>32 · Profil i wygląd</b></td><td align="center"><a href="ekrany/33-edycja.png"><img width="205" src="ekrany/33-edycja.png" alt="Edycja profilu"></a><br><b>33 · Edycja profilu</b></td></tr></table>

<table><tr><td align="center"><a href="ekrany/34-motyw.png"><img width="205" src="ekrany/34-motyw.png" alt="Malina"></a><br><b>34 · Malina</b></td><td align="center"><a href="ekrany/35-mieta.png"><img width="205" src="ekrany/35-mieta.png" alt="Mięta"></a><br><b>35 · Mięta</b></td><td align="center"><a href="ekrany/36-platformy.png"><img width="205" src="ekrany/36-platformy.png" alt="Moje VOD"></a><br><b>36 · Moje VOD</b></td></tr></table>

<a id="s45"></a>

## Prywatność i logowanie

Wyczyszczenie decyzji Match zachowuje oceny i historię rund. Po zalogowaniu możesz korzystać z biblioteki konta i funkcji społecznościowych.

<table><tr><td align="center"><a href="ekrany/37-lista.png"><img width="205" src="ekrany/37-lista.png" alt="Lista dostawców"></a><br><b>37 · Lista dostawców</b></td><td align="center"><a href="ekrany/38-prywatnosc.png"><img width="205" src="ekrany/38-prywatnosc.png" alt="Prywatność i dane"></a><br><b>38 · Prywatność i dane</b></td><td align="center"><a href="ekrany/39-czyszczenie.png"><img width="205" src="ekrany/39-czyszczenie.png" alt="Czyszczenie decyzji"></a><br><b>39 · Czyszczenie decyzji</b></td></tr></table>

<table><tr><td align="center"><a href="ekrany/40-logowanie.png"><img width="205" src="ekrany/40-logowanie.png" alt="Logowanie"></a><br><b>40 · Logowanie</b></td><td align="center"><a href="ekrany/41-rejestracja.png"><img width="205" src="ekrany/41-rejestracja.png" alt="Rejestracja"></a><br><b>41 · Rejestracja</b></td><td align="center"><a href="ekrany/42-konto.png"><img width="205" src="ekrany/42-konto.png" alt="Pokoje i znajomi"></a><br><b>42 · Pokoje i znajomi</b></td></tr></table>

<a id="s46"></a>

## Znajomi i tworzenie pokoju

Zaproś znajomego przez ID. Pseudonim filtruje kontakty. Widoczny na zdjęciach opis dwóch minut jest nieaktualny. Kod przyjmuje cztery minuty.

<table><tr><td align="center"><a href="ekrany/43-znajomi.png"><img width="205" src="ekrany/43-znajomi.png" alt="Kontakty"></a><br><b>43 · Kontakty</b></td><td align="center"><a href="ekrany/44-blokada.png"><img width="205" src="ekrany/44-blokada.png" alt="Blokada kontaktu"></a><br><b>44 · Blokada kontaktu</b></td><td align="center"><a href="ekrany/45-usuniecie.png"><img width="205" src="ekrany/45-usuniecie.png" alt="Usunięcie konta"></a><br><b>45 · Usunięcie konta</b></td></tr></table>

<table><tr><td align="center"><a href="ekrany/46-dolacz.png"><img width="205" src="ekrany/46-dolacz.png" alt="Dołącz z kodem"></a><br><b>46 · Dołącz z kodem</b></td><td align="center"><a href="ekrany/47-pokoj.png"><img width="205" src="ekrany/47-pokoj.png" alt="Utwórz pokój online"></a><br><b>47 · Utwórz pokój online</b></td><td align="center"><a href="ekrany/48-kod.png"><img width="205" src="ekrany/48-kod.png" alt="Kod pokoju"></a><br><b>48 · Kod pokoju</b></td></tr></table>

<a id="s47"></a>

## Od zaproszenia do wyniku

Kody są przykładowe. Na potrzeby prezentacji użyto pięciu kart. W zwykłym formularzu online wybiera się 10, 15, 20, 25 lub 30 tytułów.

<table><tr><td align="center"><a href="ekrany/49-zapros.png"><img width="205" src="ekrany/49-zapros.png" alt="Zaproś znajomych"></a><br><b>49 · Zaproś znajomych</b></td><td align="center"><a href="ekrany/50-grupa.png"><img width="205" src="ekrany/50-grupa.png" alt="Poczekalnia"></a><br><b>50 · Poczekalnia</b></td><td align="center"><a href="ekrany/51-online.png"><img width="205" src="ekrany/51-online.png" alt="Własna tura"></a><br><b>51 · Własna tura</b></td></tr></table>

<table><tr><td align="center"><a href="ekrany/52-czekanie.png"><img width="205" src="ekrany/52-czekanie.png" alt="Oczekiwanie"></a><br><b>52 · Oczekiwanie</b></td><td align="center"><a href="ekrany/53-final.png"><img width="205" src="ekrany/53-final.png" alt="Wspólny wynik"></a><br><b>53 · Wspólny wynik</b></td></tr></table>
