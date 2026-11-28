package dev.thotaupiqueur.brewos.domain.catalog

/** Why the catalogue could not be loaded. Messages are shown to the user, so they are in French. */
sealed class CatalogException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    class ResourceMissing(val resourceName: String, cause: Throwable? = null) : CatalogException(
        "Le fichier du catalogue « $resourceName » est introuvable dans l'application.",
        cause,
    )

    class Unreadable(val reason: String, cause: Throwable? = null) :
        CatalogException("Le catalogue est illisible : $reason", cause)

    /** [problems] holds every problem found; the message only quotes the first three. */
    class Invalid(val problems: List<String>) : CatalogException(
        "Le catalogue est invalide (${problems.size} problème(s)) : " + problems.take(3).joinToString(" ; "),
    )
}

/** Loads the catalogue. The domain does not know where the data comes from. */
fun interface CatalogRepository {
    /**
     * Returns a validated catalogue or throws [CatalogException]: never a partial or default one.
     * This call reads storage, so it must not run on the main thread.
     */
    fun loadCatalog(): Catalog
}
