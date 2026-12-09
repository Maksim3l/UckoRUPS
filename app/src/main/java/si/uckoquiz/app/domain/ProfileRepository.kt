package si.uckoquiz.app.domain

/** Profil prijavljenega uporabnika v oblaku, da ga ima na vsakem telefonu. */
interface ProfileRepository {
    /** null, če uporabnik še nima shranjenega profila. */
    suspend fun load(): UserProfile?
    suspend fun save(profile: UserProfile)
}

/**
 * Izbere profil, ko ga imata telefon in oblak. XP nikoli ne pada, zato ima profil z več XP
 * novejši napredek; ob enakem XP velja oblak.
 */
fun newerProfile(local: UserProfile?, remote: UserProfile?): UserProfile? = when {
    local == null -> remote
    remote == null -> local
    local.xp > remote.xp -> local
    else -> remote
}
