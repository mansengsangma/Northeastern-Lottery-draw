package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_account")
data class UserAccount(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val credits: Int = 0, // Starting balance
    val name: String = "",
    val phone: String = "",
    val referralCode: String = "",
    val passwordHash: String = "",
    val isLoggedIn: Boolean = false,
    val bankHolderName: String = "",
    val bankIfscCode: String = "",
    val bankAccountNumber: String = ""
)

@Entity(tableName = "tickets")
data class Ticket(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int = 0,
    val number: Int = 0,
    val isDrawn: Boolean = false,
    val won: Boolean = false,
    val payout: Int = 0,
    val amount: Int = 10
)

@Entity(tableName = "draw_results")
data class DrawResult(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val winningNumber: Int = 0
)

@Entity(tableName = "admin_draw_settings")
data class AdminDrawSettings(
    @PrimaryKey val id: Int = 1,
    val targetTimeHH: Int = 0,
    val targetTimeMM: Int = 0,
    val targetTimeSS: Int = 0,
    val isDrawActive: Boolean = false,
    val declaredWinningNumber: Int? = null
)

@Entity(tableName = "withdrawal_requests")
data class WithdrawalRequest(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int = 0,
    val userName: String = "",
    val userPhone: String = "",
    val amount: Int = 0,
    val status: String = "pending" // "pending", "success", "failed"
)

@Entity(tableName = "deposit_requests")
data class DepositRequest(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int = 0,
    val userName: String = "",
    val userPhone: String = "",
    val amount: Int = 0,
    val status: String = "pending" // "pending", "success", "failed"
)

@Entity(tableName = "notifications")
data class Notification(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String = "",
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_message")
data class SupportMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int = 0,
    val userName: String = "",
    val message: String = "",
    val isFromAdmin: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface LotteryDao {
    @Query("SELECT * FROM user_account WHERE isLoggedIn = 1 LIMIT 1")
    fun getUserAccount(): Flow<UserAccount?>

    @Query("SELECT * FROM user_account WHERE phone = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): UserAccount?

    @Query("SELECT id FROM user_account WHERE isLoggedIn = 1 LIMIT 1")
    suspend fun getLoggedInUserId(): Int?
    
    @Query("SELECT * FROM admin_draw_settings WHERE id = 1")
    fun getAdminDrawSettings(): Flow<AdminDrawSettings?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUserAccount(account: UserAccount): Long
    
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAdminDrawSettings(settings: AdminDrawSettings)

    @Query("UPDATE user_account SET credits = credits + :amount WHERE isLoggedIn = 1")
    suspend fun addCredits(amount: Int)

    @Query("UPDATE user_account SET credits = credits + :amount WHERE id = :userId")
    suspend fun refundCredits(userId: Int, amount: Int)
    
    @Query("UPDATE user_account SET credits = credits - :amount WHERE isLoggedIn = 1")
    suspend fun deductCredits(amount: Int)

    @Query("UPDATE user_account SET isLoggedIn = 1 WHERE phone = :phone AND passwordHash = :passwordHash")
    suspend fun loginUser(phone: String, passwordHash: String): Int

    @Query("UPDATE user_account SET passwordHash = :newPasswordHash WHERE phone = :phone")
    suspend fun resetPassword(phone: String, newPasswordHash: String): Int
    
    @Query("UPDATE user_account SET isLoggedIn = 0 WHERE isLoggedIn = 1")
    suspend fun logoutUser()

    @Query("UPDATE user_account SET isLoggedIn = 0")
    suspend fun logoutAllUsers()

    @Query("UPDATE user_account SET bankHolderName = :holderName, bankIfscCode = :ifscCode, bankAccountNumber = :accountNumber WHERE isLoggedIn = 1")
    suspend fun updateBankDetails(holderName: String, ifscCode: String, accountNumber: String)

    @Query("UPDATE admin_draw_settings SET targetTimeHH = :hh, targetTimeMM = :mm, targetTimeSS = :ss, isDrawActive = :active, declaredWinningNumber = :winningNumber WHERE id = 1")
    suspend fun updateAdminDrawSettings(hh: Int, mm: Int, ss: Int, active: Boolean, winningNumber: Int?)

    @Query("SELECT * FROM tickets WHERE userId = (SELECT id FROM user_account WHERE isLoggedIn = 1 LIMIT 1) AND isDrawn = 0 ORDER BY id DESC")
    fun getActiveTicketsForLoggedInUser(): Flow<List<Ticket>>

    @Query("SELECT * FROM tickets WHERE userId = (SELECT id FROM user_account WHERE isLoggedIn = 1 LIMIT 1) ORDER BY id DESC")
    fun getAllTicketsForLoggedInUser(): Flow<List<Ticket>>

    @Query("SELECT * FROM tickets WHERE isDrawn = 0")
    suspend fun getUndrawnTickets(): List<Ticket>

    @Insert
    suspend fun insertTicket(ticket: Ticket)

    @Query("UPDATE tickets SET isDrawn = 1, won = (number = :winningNumber), payout = CASE WHEN number = :winningNumber THEN amount * 85 ELSE 0 END WHERE isDrawn = 0")
    suspend fun processDraw(winningNumber: Int)

    @Query("""
        UPDATE user_account 
        SET credits = credits + COALESCE((
            SELECT SUM(amount * 85) 
            FROM tickets 
            WHERE tickets.userId = user_account.id AND tickets.isDrawn = 0 AND tickets.number = :winningNumber
        ), 0)
        WHERE id IN (
            SELECT DISTINCT userId 
            FROM tickets 
            WHERE isDrawn = 0 AND number = :winningNumber
        )
    """)
    suspend fun creditWinners(winningNumber: Int)

    @Insert
    suspend fun insertDrawResult(result: DrawResult)

    @Query("SELECT * FROM draw_results ORDER BY timestamp DESC LIMIT 100")
    fun getRecentDraws(): Flow<List<DrawResult>>

    @Query("SELECT COUNT(*) FROM draw_results WHERE timestamp = :timestamp")
    suspend fun countDrawsWithTimestamp(timestamp: Long): Int

    @Insert
    suspend fun insertWithdrawalRequest(request: WithdrawalRequest)

    @Query("SELECT * FROM withdrawal_requests ORDER BY id DESC")
    fun getAllWithdrawalRequests(): Flow<List<WithdrawalRequest>>

    @Query("SELECT * FROM withdrawal_requests WHERE id = :id")
    suspend fun getWithdrawalRequestById(id: Int): WithdrawalRequest?

    @Query("UPDATE withdrawal_requests SET status = :status WHERE id = :id")
    suspend fun updateWithdrawalRequestStatus(id: Int, status: String)

    @Insert
    suspend fun insertDepositRequest(request: DepositRequest)

    @Query("SELECT * FROM deposit_requests ORDER BY id DESC")
    fun getAllDepositRequests(): Flow<List<DepositRequest>>

    @Query("SELECT * FROM deposit_requests WHERE id = :id")
    suspend fun getDepositRequestById(id: Int): DepositRequest?

    @Query("UPDATE deposit_requests SET status = :status WHERE id = :id")
    suspend fun updateDepositRequestStatus(id: Int, status: String)

    @Query("UPDATE user_account SET credits = credits + :amount WHERE id = :userId")
    suspend fun addCreditsToUser(userId: Int, amount: Int)

    @Query("UPDATE user_account SET credits = credits + :amount WHERE phone = :phone")
    suspend fun addCreditsToUserByPhone(phone: String, amount: Int)

    @Query("SELECT COUNT(*) FROM user_account")
    fun getTotalMembersCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM user_account WHERE isLoggedIn = 1")
    fun getActiveUsersCount(): Flow<Int>

    @Insert
    suspend fun insertNotification(notification: Notification)

    @Query("SELECT * FROM notifications ORDER BY timestamp DESC")
    fun getAllNotifications(): Flow<List<Notification>>
    
    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotification(id: Int)

    @Query("SELECT * FROM support_message WHERE userId = :userId ORDER BY timestamp ASC")
    fun getSupportMessagesForUser(userId: Int): Flow<List<SupportMessage>>

    @Query("SELECT * FROM support_message ORDER BY timestamp ASC")
    fun getAllSupportMessages(): Flow<List<SupportMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupportMessage(message: SupportMessage)
}

@Database(entities = [UserAccount::class, Ticket::class, DrawResult::class, AdminDrawSettings::class, WithdrawalRequest::class, DepositRequest::class, Notification::class, SupportMessage::class], version = 11, exportSchema = false)
abstract class LotteryDatabase : RoomDatabase() {
    abstract fun lotteryDao(): LotteryDao

    companion object {
        @Volatile
        private var INSTANCE: LotteryDatabase? = null

        fun getDatabase(context: Context): LotteryDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LotteryDatabase::class.java,
                    "lottery_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class LotteryRepository(private val dao: LotteryDao) {
    val userAccount: Flow<UserAccount?> = dao.getUserAccount()
    val adminDrawSettings: Flow<AdminDrawSettings?> = dao.getAdminDrawSettings()
    val activeTickets: Flow<List<Ticket>> = dao.getActiveTicketsForLoggedInUser()
    val allTickets: Flow<List<Ticket>> = dao.getAllTicketsForLoggedInUser()
    val recentDraws: Flow<List<DrawResult>> = dao.getRecentDraws()
    
    val allSupportMessages: Flow<List<SupportMessage>> = dao.getAllSupportMessages()
    fun getSupportMessagesForUser(userId: Int): Flow<List<SupportMessage>> = dao.getSupportMessagesForUser(userId)
    suspend fun sendSupportMessage(userId: Int, userName: String, message: String, isFromAdmin: Boolean) {
        dao.insertSupportMessage(SupportMessage(userId = userId, userName = userName, message = message, isFromAdmin = isFromAdmin))
    }

    suspend fun initializeAccount() {
        dao.insertAdminDrawSettings(AdminDrawSettings())
        val ownerPhone = "8132036111"
        val ownerPassword = "manseng123***#"
        val ownerName = "Manseng A Sangma"
        val owner = dao.getUserByPhone(ownerPhone)
        
        dao.logoutAllUsers()
        if (owner == null) {
            dao.insertUserAccount(
                UserAccount(
                    name = ownerName,
                    phone = ownerPhone,
                    referralCode = ownerPhone,
                    passwordHash = ownerPassword,
                    isLoggedIn = true,
                    credits = 1000000 
                )
            )
        } else {
            dao.loginUser(ownerPhone, ownerPassword)
        }
    }

    suspend fun registerUser(name: String, phone: String, passwordHash: String, referralCode: String? = null) {
        dao.logoutAllUsers()
        var startingCredits = 0
        val cleanRefCode = referralCode?.trim()

        if (!cleanRefCode.isNullOrBlank() && cleanRefCode != phone) {
            val referrer = dao.getUserByPhone(cleanRefCode)
            if (referrer != null) {
                // Reward referrer with +50 credits
                dao.addCreditsToUserByPhone(cleanRefCode, 50)
                dao.insertNotification(Notification(
                    title = "🎁 Referral Reward!",
                    message = "$name registered using your invite code ($cleanRefCode)! You received +50 credits."
                ))
            }
            // Reward new invitee with +20 welcome bonus credits
            startingCredits += 20
        }

        val newUser = UserAccount(
            name = name,
            phone = phone,
            referralCode = phone,
            passwordHash = passwordHash,
            isLoggedIn = true,
            credits = startingCredits
        )
        dao.insertUserAccount(newUser)

        if (!cleanRefCode.isNullOrBlank() && cleanRefCode != phone) {
            dao.insertNotification(Notification(
                title = "🎉 Welcome Referral Bonus!",
                message = "You received +20 bonus credits for joining using invite code $cleanRefCode!"
            ))
        }
    }

    suspend fun loginUser(phone: String, passwordHash: String): Boolean {
        dao.logoutAllUsers()
        val updated = dao.loginUser(phone, passwordHash)
        return updated > 0
    }

    suspend fun resetPassword(phone: String, newPasswordHash: String): Boolean {
        val updated = dao.resetPassword(phone, newPasswordHash)
        return updated > 0
    }

    suspend fun logoutUser() {
        dao.logoutUser()
    }

    suspend fun updateBankDetails(holderName: String, ifscCode: String, accountNumber: String) {
        dao.updateBankDetails(holderName, ifscCode, accountNumber)
    }

    suspend fun updateAdminDrawSettings(hh: Int, mm: Int, ss: Int, active: Boolean, winningNumber: Int?) {
        dao.updateAdminDrawSettings(hh, mm, ss, active, winningNumber)
    }

    suspend fun getUndrawnTickets(): List<Ticket> {
        return dao.getUndrawnTickets()
    }

    suspend fun buyTicket(number: Int, cost: Int) {
        dao.deductCredits(cost)
        val loggedInUserId = dao.getLoggedInUserId() ?: 0
        dao.insertTicket(Ticket(userId = loggedInUserId, number = number, amount = cost))
    }

    suspend fun performDraw(winningNumber: Int): Int {
        dao.insertDrawResult(DrawResult(winningNumber = winningNumber))
        dao.creditWinners(winningNumber)
        dao.processDraw(winningNumber)
        return winningNumber
    }
    
    suspend fun addCredits(amount: Int) {
        dao.addCredits(amount)
    }

    suspend fun addCreditsToUser(userId: Int, amount: Int) {
        dao.addCreditsToUser(userId, amount)
    }

    suspend fun deductCredits(amount: Int) {
        dao.deductCredits(amount)
    }

    suspend fun createWithdrawalRequest(amount: Int, user: UserAccount) {
        dao.insertWithdrawalRequest(
            WithdrawalRequest(
                userId = user.id,
                userName = user.name,
                userPhone = user.phone,
                amount = amount,
                status = "pending"
            )
        )
    }

    fun getAllWithdrawalRequests(): Flow<List<WithdrawalRequest>> = dao.getAllWithdrawalRequests()

    suspend fun updateWithdrawalRequestStatus(id: Int, status: String) {
        if (status == "failed") {
            val req = dao.getWithdrawalRequestById(id)
            if (req != null && req.status == "pending") {
                dao.refundCredits(req.userId, req.amount)
            }
        }
        dao.updateWithdrawalRequestStatus(id, status)
    }

    suspend fun createDepositRequest(amount: Int, user: UserAccount) {
        dao.insertDepositRequest(
            DepositRequest(
                userId = user.id,
                userName = user.name,
                userPhone = user.phone,
                amount = amount,
                status = "pending"
            )
        )
    }

    fun getAllDepositRequests(): Flow<List<DepositRequest>> = dao.getAllDepositRequests()

    suspend fun updateDepositRequestStatus(id: Int, status: String) {
        if (status == "success") {
            val req = dao.getDepositRequestById(id)
            if (req != null && req.status == "pending") {
                dao.addCreditsToUser(req.userId, req.amount)
            }
        }
        dao.updateDepositRequestStatus(id, status)
    }

    fun getTotalMembersCount(): Flow<Int> = dao.getTotalMembersCount()
    fun getActiveUsersCount(): Flow<Int> = dao.getActiveUsersCount()

    fun getAllNotifications(): Flow<List<Notification>> = dao.getAllNotifications()
    
    suspend fun sendNotification(title: String, message: String) {
        dao.insertNotification(Notification(title = title, message = message))
    }
    
    suspend fun deleteNotification(id: Int) {
        dao.deleteNotification(id)
    }
}
