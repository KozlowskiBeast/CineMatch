package com.example.myapplication.data.repository

enum class LibraryStatus(val message: String, val retry: Boolean = false) {
    GUEST("Biblioteka gościa • tylko na tym urządzeniu"),
    CONNECTING("Łączenie z chmurą…"),
    PENDING("Oczekiwanie na zapis w chmurze"),
    CACHED("Dane z pamięci podręcznej • czekam na serwer", true),
    SYNCED("Zsynchronizowano z chmurą"),
    NETWORK("Nie udało się połączyć z chmurą. Sprawdź połączenie z internetem.", true),
    ACCESS("Brak dostępu do biblioteki. Sprawdź konto i zaloguj się ponownie.", true),
    LIMIT("Limit usługi został osiągnięty. Spróbuj ponownie później.", true),
    WRITE("Nie udało się zapisać zmiany. Sprawdź bibliotekę i powtórz operację.", true),
    DATA("Nie udało się odczytać części danych biblioteki.", true),
    ERROR("Błąd synchronizacji. Ponów połączenie.", true)
}

internal enum class LibraryPart { FILMS, PREFS, HISTORY }

internal class LibrarySync {
    private val parts = mutableMapOf<LibraryPart, LibraryStatus>()
    private var failure: LibraryStatus? = null
    val status: LibraryStatus get() = failure ?: when {
        LibraryStatus.PENDING in parts.values -> LibraryStatus.PENDING
        LibraryStatus.CACHED in parts.values -> LibraryStatus.CACHED
        parts.size < LibraryPart.entries.size -> LibraryStatus.CONNECTING
        else -> LibraryStatus.SYNCED
    }

    fun fail(reason: LibraryStatus) { failure = reason }

    fun received(part: LibraryPart, cached: Boolean, pending: Boolean) {
        parts[part] = when {
            pending -> LibraryStatus.PENDING
            cached -> LibraryStatus.CACHED
            else -> LibraryStatus.SYNCED
        }
    }

    // An empty cache after reconnect is not proof of a server-side deletion.
    fun replace(cached: Boolean, empty: Boolean, pending: Boolean) = !cached || !empty || pending
}
