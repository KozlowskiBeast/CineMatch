# CineMatch

Projekt na studia napisany w Kotlinie na Androida. CineMatch pomaga grupie znajomych wybrać film lub serial na wspólny wieczór.

## Dokumentacja projektu

Opracowanie wersji 2.0.1 ma 49 stron. Zawiera 12 diagramów UML i galerię na stronach 41–49. W wersji Markdown kliknięcie miniatury otwiera pełny zrzut.

[PDF](docs/CineMatch-2.0.1/CineMatch-2.0.1-opracowanie.pdf) · [Wersja do czytania na GitHubie](docs/CineMatch-2.0.1/CineMatch-2.0.1-opracowanie.md) · [53 zrzuty ekranu](docs/CineMatch-2.0.1/ekrany) · [Diagramy UML i plik PlantUML](docs/CineMatch-2.0.1/diagramy)

## Jak działa głosowanie?

Każdy dostaje ten sam zestaw tytułów i zaznacza, co chce obejrzeć. Przed rozpoczęciem rundy grupa ustala, czy na film muszą się zgodzić wszyscy, czy wystarczy 70% głosów.

Przykładowo, jeśli z czterech osób trzy chcą obejrzeć „Interstellar”, film trafia na listę przy progu 70%. Przy jednomyślności odpada. Jeśli nikt nie znalazł wspólnego tytułu, można rozpocząć kolejną rundę.

Na jednym telefonie może grać od 2 do 8 osób. W trybie online do pokoju dołącza od 2 do 10 osób za pomocą sześciocyfrowego kodu.

Gdy jedna osoba chce komedię, a druga kryminał, zaznaczcie oba gatunki i włączcie „Wystarczy jeden z gatunków”. Bez tej opcji każdy tytuł musi pasować do obu gatunków.

## Instalacja na telefonie

Jeżeli masz plik **CineMatch-2.0.2.apk**, otwórz go na telefonie z Androidem 7.0 lub nowszym. Przy aktualizacji z poprzedniej wersji wybierz „Aktualizuj”. Biblioteka gościa jest zapisana na urządzeniu, więc przed odinstalowaniem aplikacji warto zaimportować ją na konto.

## Uruchomienie w Android Studio

1. Otwórz główny katalog projektu i poczekaj na synchronizację Gradle. Do kompilacji potrzebny jest Android SDK 35.
2. Wybierz moduł `app` oraz telefon lub emulator z Androidem 7.0 (API 24) lub nowszym.
3. Kliknij **Run**.

Żeby sprawdzić głosowanie bez konta i internetu, wybierz **Match → Utwórz pokój lokalny → Zestaw demonstracyjny offline**. Wybierz dwóch graczy i oceń kolejno te same pięć tytułów w imieniu każdej osoby. Po drugiej turze zobaczysz wynik.

Bieżący katalog wymaga internetu. Aplikacja korzysta z serwera wskazanego w `CATALOG_URL`, więc do jej kompilacji nie potrzeba własnego klucza TMDB. Logowanie, synchronizacja i pokoje online wymagają [konfiguracji Firebase](ETAP-4.md) oraz [serwera do obsługi głosowania](docs/prywatnosc.md).

## Biblioteka i rekomendacje

W zakładce **Odkrywaj** można filtrować tytuły według gatunku, roku, oceny i dostępności na platformach VOD w Polsce. Zakładka na plakacie dodaje tytuł do listy „Do obejrzenia”. Ikona oka przenosi go do obejrzanych. Po pomyłce można wybrać **Cofnij**. Polubienia zapisują się osobno.

Sekcja **Dla Ciebie** korzysta z maksymalnie czterech polubionych lub wysoko ocenionych tytułów (od 7/10). Aplikacja pobiera podobne filmy z TMDB i wyżej umieszcza te, które powtarzają się w kilku zestawach propozycji lub pasują do ulubionych gatunków. Superpolubienie ma na początku dwa razy większą wagę niż zwykłe polubienie. Można wykorzystać trzy dziennie. Licznik odnawia się o północy czasu polskiego. Filmy podobne do trzech ostatnio odrzuconych dostają mniej punktów. Na karcie widać powód polecenia.

## Odkrywaj

<img src="docs/ekrany/odkrywaj.png" width="290" alt="Ekran Odkrywaj z filtrami, podpowiedzią dla nowych osób i skrótami na plakatach">

## Pierwsze szkice

Na telefonie karta filmu zajmuje większość ekranu. Na tablecie obok plakatu mieści się też menu. Tak wyglądał pomysł na oba widoki na początku projektu.

<p>
  <img src="docs/makiety/match-telefon.jpg" height="340" alt="Szkic głosowania i historii na telefonie">
  <img src="docs/makiety/match-tablet.jpg" height="340" alt="Szkic karty filmu na tablecie">
</p>

## Od strony technicznej

Interfejs powstał w Jetpack Compose. Room przechowuje bibliotekę gościa na telefonie. Po zalogowaniu przez Google lub e-mail biblioteka synchronizuje się przez Cloud Firestore. W pokojach online Cloudflare Worker liczy głosy, dzięki czemu uczestnicy widzą wynik bez dostępu do indywidualnych odpowiedzi innych graczy.

[Architektura aplikacji i schemat Firestore](docs/architektura.md) · [Budowanie APK, testy i konfiguracja katalogu](docs/uruchomienie.md) · [Synchronizacja biblioteki](docs/biblioteka.md)

## Źródła danych

Opisy i plakaty pochodzą z [TMDB](https://www.themoviedb.org/), a informacje o dostępności w Polsce z [JustWatch](https://www.justwatch.com/pl) za pośrednictwem TMDB. Dostępność filmu na platformie nie gwarantuje polskich napisów ani dubbingu.

This product uses the TMDB API but is not endorsed or certified by TMDB.
