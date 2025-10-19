package pt.isel.repositoryjdbi

object Environment {
    fun getDbUrl() = System.getenv(KEY_DB_URL) ?: throw Exception("Missing env var $KEY_DB_URL")

    fun getDbUser() = System.getenv(KEY_DB_USER) ?: throw Exception("Missing env var $KEY_DB_USER")

    fun getDbPassword() = System.getenv(KEY_DB_PASSWORD) ?: throw Exception("Missing env var $KEY_DB_PASSWORD")

    private const val KEY_DB_USER = "POSTGRES_USER"
    private const val KEY_DB_PASSWORD = "POSTGRES_PASSWORD"
    private const val KEY_DB_URL = "DB_URL"
}
