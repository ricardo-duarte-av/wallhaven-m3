package pt.aguiarvieira.fram3.data

enum class UsernameCheck { OK, UNKNOWN, NOT_THE_KEYS_OWNER }

fun cleanUsername(input: String) = input.trim().removePrefix("@")

/**
 * Whether [name] exists and, as far as can be told, owns the key this API uses. Wallhaven never says
 * whose key it is, and shows another user's name with the owner's collections as empty instead of
 * refusing it. So the name must lead to something of the owner's that is known to be there.
 *
 * Throws [ApiException] if it can't be checked.
 */
suspend fun WallhavenApi.checkUsername(name: String): UsernameCheck {
    // Without a name, or with dots that a URL resolves away, Wallhaven lists the owner's own collections.
    if (name.all { it == '.' }) return UsernameCheck.UNKNOWN
    val listed = try {
        // Answers with an empty list for users without public collections.
        collections(name).mapTo(mutableSetOf()) { it.id }
    } catch (e: ApiException) {
        if (e.error == ApiError.NOT_FOUND) return UsernameCheck.UNKNOWN else throw e
    }
    val own = collections(null)
    val public = own.filter { it.isPublic }
    val filled = own.firstOrNull { it.count > 0 }
    val owner = when {
        public.isNotEmpty() -> public.any { it.id in listed }
        filled != null -> {
            val everything = SearchParams(
                purities = Purity.entries.toSet(),
                collection = CollectionRef(name, filled.id),
            )
            search(everything, page = 1, seed = null).data.isNotEmpty()
        }
        // Nothing to compare with; the user at least exists.
        else -> true
    }
    return if (owner) UsernameCheck.OK else UsernameCheck.NOT_THE_KEYS_OWNER
}
