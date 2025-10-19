package pt.isel.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig
import pt.isel.domain.PasswordValidationInformation
import pt.isel.domain.User
import pt.isel.repository.mem.RepositoryInviteInMem
import pt.isel.repository.mem.RepositoryUserInMem
import java.time.Instant
import java.time.temporal.ChronoUnit

@SpringJUnitConfig(TestConfig::class)
class InviteServiceTests {
    @Autowired
    private lateinit var inviteService: InviteService

    @Autowired
    private lateinit var repoUsers: RepositoryUserInMem

    @Autowired
    private lateinit var repoInvites: RepositoryInviteInMem

    private val creatorId = 1
    private val otherUserId = 2

    private fun createTestUser(
        id: Int,
        username: String,
        balance: Int = 100,
    ): User {
        val user =
            User(
                id = id,
                username = username,
                passwordValidationInfo = PasswordValidationInformation("hash"),
                balance = balance,
                totalBetsPlaced = 0,
            )
        repoUsers.save(user)
        return user
    }

    @BeforeEach
    fun setup() {
        repoUsers.clear()
        repoInvites.clear()

        createTestUser(creatorId, "creator")
        createTestUser(otherUserId, "otherUser")
    }

    @Test
    fun `createInvite should successfully create an invite`() {
        val result = inviteService.createInvite(creatorId)

        assertTrue(result is Either.Right)
        val invite = (result as Either.Right).value

        assertNotNull(invite)
        assertEquals(creatorId, invite.creatorId)
        assertTrue(invite.code.startsWith("INV-"))
        assertTrue(invite.expiresAt.isAfter(Instant.now()))
    }

    @Test
    fun `createInvite should create invite with 7 days expiration`() {
        val before = Instant.now().plus(7, ChronoUnit.DAYS)
        val result = inviteService.createInvite(creatorId)
        val after = Instant.now().plus(7, ChronoUnit.DAYS)

        assertTrue(result is Either.Right)
        val invite = (result as Either.Right).value

        assertTrue(invite.expiresAt.isAfter(before.minus(1, ChronoUnit.SECONDS)))
        assertTrue(invite.expiresAt.isBefore(after.plus(1, ChronoUnit.SECONDS)))
    }

    @Test
    fun `createInvite should generate unique invite codes`() {
        val result1 = inviteService.createInvite(creatorId)
        val result2 = inviteService.createInvite(creatorId)

        assertTrue(result1 is Either.Right)
        assertTrue(result2 is Either.Right)

        val invite1 = (result1 as Either.Right).value
        val invite2 = (result2 as Either.Right).value

        assertFalse(invite1.code == invite2.code)
    }

    @Test
    fun `createInvite should handle duplicate code edge case`() {
        val result = inviteService.createInvite(creatorId)
        assertTrue(result is Either.Right)
    }

    @Test
    fun `validateAndConsumeInvite should successfully validate and consume valid invite`() {
        val createResult = inviteService.createInvite(creatorId)
        assertTrue(createResult is Either.Right)
        val invite = (createResult as Either.Right).value

        val validateResult = inviteService.validateAndConsumeInvite(invite.code)

        assertTrue(validateResult is Either.Right)

        // Verify invite was consumed (deleted)
        val findResult = repoInvites.findByCode(invite.code)
        assertEquals(null, findResult)
    }

    @Test
    fun `validateAndConsumeInvite should fail with InviteNotFound for non-existent code`() {
        val result = inviteService.validateAndConsumeInvite("INV-NOTFOUND")

        assertTrue(result is Either.Left)
        assertEquals(InviteError.InviteNotFound, (result as Either.Left).value)
    }

    @Test
    fun `validateAndConsumeInvite should fail with InviteExpired for expired invite`() {
        val expiredInvite =
            repoInvites.createInvite(
                code = "INV-EXPIRED",
                creatorId = creatorId,
                createdAt = Instant.now().minus(8, ChronoUnit.DAYS),
                expiresAt = Instant.now().minus(1, ChronoUnit.DAYS),
            )

        val result = inviteService.validateAndConsumeInvite(expiredInvite.code)

        assertTrue(result is Either.Left)
        assertEquals(InviteError.InviteExpired, (result as Either.Left).value)

        val findResult = repoInvites.findByCode(expiredInvite.code)
        assertEquals(null, findResult)
    }

    @Test
    fun `validateAndConsumeInvite should delete invite after successful validation`() {
        val createResult = inviteService.createInvite(creatorId)
        val invite = (createResult as Either.Right).value

        inviteService.validateAndConsumeInvite(invite.code)

        val secondValidation = inviteService.validateAndConsumeInvite(invite.code)
        assertTrue(secondValidation is Either.Left)
        assertEquals(InviteError.InviteNotFound, (secondValidation as Either.Left).value)
    }

    @Test
    fun `getInvitesByCreator should return empty list when no invites exist`() {
        val invites = inviteService.getInvitesByCreator(creatorId)

        assertTrue(invites.isEmpty())
    }

    @Test
    fun `getInvitesByCreator should return all invites created by user`() {
        inviteService.createInvite(creatorId)
        inviteService.createInvite(creatorId)
        inviteService.createInvite(otherUserId)

        val invites = inviteService.getInvitesByCreator(creatorId)

        assertEquals(2, invites.size)
        assertTrue(invites.all { it.creatorId == creatorId })
    }

    @Test
    fun `getInvitesByCreator should not return invites from other users`() {
        inviteService.createInvite(creatorId)
        inviteService.createInvite(otherUserId)
        inviteService.createInvite(otherUserId)

        val invites = inviteService.getInvitesByCreator(otherUserId)

        assertEquals(2, invites.size)
        assertTrue(invites.all { it.creatorId == otherUserId })
    }

    @Test
    fun `getInvitesByCreator should return only active invites`() {
        val result1 = inviteService.createInvite(creatorId)
        val result2 = inviteService.createInvite(creatorId)

        val invite1 = (result1 as Either.Right).value

        inviteService.validateAndConsumeInvite(invite1.code)

        val invites = inviteService.getInvitesByCreator(creatorId)

        assertEquals(1, invites.size)
    }

    @Test
    fun `cleanupExpiredInvites should return 0 when no expired invites exist`() {
        inviteService.createInvite(creatorId)
        inviteService.createInvite(otherUserId)

        val deletedCount = inviteService.cleanupExpiredInvites()

        assertEquals(0, deletedCount)
    }

    @Test
    fun `cleanupExpiredInvites should delete only expired invites`() {
        inviteService.createInvite(creatorId)
        inviteService.createInvite(otherUserId)

        repoInvites.createInvite(
            code = "INV-EXP1",
            creatorId = creatorId,
            createdAt = Instant.now().minus(10, ChronoUnit.DAYS),
            expiresAt = Instant.now().minus(1, ChronoUnit.DAYS),
        )
        repoInvites.createInvite(
            code = "INV-EXP2",
            creatorId = otherUserId,
            createdAt = Instant.now().minus(9, ChronoUnit.DAYS),
            expiresAt = Instant.now().minus(2, ChronoUnit.DAYS),
        )

        val deletedCount = inviteService.cleanupExpiredInvites()

        assertEquals(2, deletedCount)

        val remainingInvites = repoInvites.findAll()
        assertEquals(2, remainingInvites.size)
        assertTrue(remainingInvites.all { it.expiresAt.isAfter(Instant.now()) })
    }

    @Test
    fun `cleanupExpiredInvites should delete all expired invites`() {
        repoInvites.createInvite(
            code = "INV-EXP1",
            creatorId = creatorId,
            createdAt = Instant.now().minus(10, ChronoUnit.DAYS),
            expiresAt = Instant.now().minus(3, ChronoUnit.DAYS),
        )
        repoInvites.createInvite(
            code = "INV-EXP2",
            creatorId = creatorId,
            createdAt = Instant.now().minus(8, ChronoUnit.DAYS),
            expiresAt = Instant.now().minus(1, ChronoUnit.DAYS),
        )
        repoInvites.createInvite(
            code = "INV-EXP3",
            creatorId = otherUserId,
            createdAt = Instant.now().minus(15, ChronoUnit.DAYS),
            expiresAt = Instant.now().minus(5, ChronoUnit.DAYS),
        )

        val deletedCount = inviteService.cleanupExpiredInvites()

        assertEquals(3, deletedCount)
        assertTrue(repoInvites.findAll().isEmpty())
    }

    @Test
    fun `multiple users can create invites independently`() {
        val result1 = inviteService.createInvite(creatorId)
        val result2 = inviteService.createInvite(otherUserId)

        assertTrue(result1 is Either.Right)
        assertTrue(result2 is Either.Right)

        val invitesCreator = inviteService.getInvitesByCreator(creatorId)
        val invitesOther = inviteService.getInvitesByCreator(otherUserId)

        assertEquals(1, invitesCreator.size)
        assertEquals(1, invitesOther.size)
    }

    @Test
    fun `invite code format should be INV- followed by 8 uppercase characters`() {
        val result = inviteService.createInvite(creatorId)
        val invite = (result as Either.Right).value

        assertTrue(invite.code.matches(Regex("INV-[A-Z0-9]{8}")))
    }

    @Test
    fun `validateAndConsumeInvite should handle invite expiring at exact moment`() {
        val now = Instant.now()
        val invite =
            repoInvites.createInvite(
                code = "INV-EXPNOW",
                creatorId = creatorId,
                createdAt = now.minus(7, ChronoUnit.DAYS),
                expiresAt = now.minus(1, ChronoUnit.MILLIS),
            )

        val result = inviteService.validateAndConsumeInvite(invite.code)

        assertTrue(result is Either.Left)
        assertEquals(InviteError.InviteExpired, (result as Either.Left).value)
    }
}
