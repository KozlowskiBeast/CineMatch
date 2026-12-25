# Jak działa CineMatch

## Od plakatu do biblioteki

```mermaid
flowchart LR
    UI[Jetpack Compose] --> VM[ViewModel]
    VM --> Lib[LibraryRepository]
    Lib -->|Gość| Local[Room i SharedPreferences]
    Lib -->|Konto stałe| Cloud[CloudLibrary]
    Cloud <--> DB[(Cloud Firestore)]
    VM --> Catalog[PolishCatalog i ForYou]
    Catalog --> API[Retrofit]
    API --> Proxy[Worker katalogu]
    Proxy --> TMDB[TMDB]
    VM --> Online[Online i Social]
    Online --> Auth[Firebase Authentication]
    Online <--> DB
    Online --> Worker[Worker prywatności]
    Worker <--> DB
```

Po dotknięciu oka na plakacie aplikacja oznacza film jako obejrzany i usuwa go z kolejki. Jeśli użytkownik wybierze „Cofnij”, aplikacja sprawdza, czy od tego czasu wpis się zmienił. Jeżeli film był wcześniej w kolejce, przywraca zakładkę z pierwotną datą.

## Zapis, import i historia

Biblioteka gościa korzysta z Room. SharedPreferences przechowują m.in. historię dopasowań gościa oraz lokalną listę ostatnio proponowanych tytułów. Import do stałego konta uzupełnia brakujące pola, zachowuje lokalny oryginał i respektuje jawne usunięcie wartości przez zapis null. Przy synchronizacji równoczesnych zmian tego samego pola rozstrzyga kolejność zapisów w Firestore.

Historia pomija rundy demonstracyjne i wyniki bez dopasowań. W widoku pojawia się do 30 najnowszych wpisów. W chmurze jest to limit odczytu listy.

## Dokumenty w Firestore

```mermaid
flowchart TD
    U["users/{uid}"] --> L["library/{key}"]
    U --> P["preferences/discovery"]
    U --> H["matchHistory/{round}"]
    A["profiles/{uid}"] --> B["blocks/{other}"]
    A --> I["inbox/{message}"]
    F["friendCodes/{code}"] -.-> A
    R["links/{link}"] -.-> A
    S["presence/{uid}"] -.-> A
    W[Worker prywatności] --> V["roomSecrets/{code}"]
    W --> G["privateRooms/{code}"]
```

Pod użytkownikiem i profilem ciągłe strzałki pokazują ścieżki do dokumentów w podkolekcjach. Linie przerywane oznaczają powiązania przez identyfikator użytkownika. Dokument biblioteki ma klucz złożony z typu i numeru TMDB. Dzięki temu film i serial o tym samym numerze mają oddzielne wpisy.

## Jak grupa wybiera film

Uczestnicy obserwują wspólny stan pokoju w privateRooms. Głosy trafiają do Workera, który weryfikuje tożsamość gracza, przelicza wynik i aktualizuje pokój. Dane potrzebne do liczenia głosów w roomSecrets pozostają po stronie serwera. W trybie lokalnym uczestnicy przekazują sobie jeden telefon.
