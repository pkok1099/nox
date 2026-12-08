package com.onlasdan.nox.data.repository

import com.onlasdan.nox.data.local.AdFilterSubscriptionDao
import com.onlasdan.nox.data.local.AdFilterSubscriptionEntity
import kotlinx.coroutines.flow.Flow

/** The ad-filter subscription operations of [NoxRepository]. */
public interface AdSubscriptionOperations {
    /**
     * The ad filter subscriptions as a flow.
     */
    public val adFilterSubscriptions: Flow<List<AdFilterSubscriptionEntity>>

    /**
     * Updates the ad subscription.
     * @param sub the sub.
     * @return the ad subscription.
     */
    public suspend fun saveAdSubscription(sub: AdFilterSubscriptionEntity): Long

    /**
     * Sets the ad subscription enabled.
     * @param id the id.
     * @param enabled the enabled.
     */
    public suspend fun setAdSubscriptionEnabled(id: Long, enabled: Boolean)

    /**
     * Deletes the ad subscription.
     * @param id the id.
     */
    public suspend fun deleteAdSubscription(id: Long)

    /**
     * Returns a snapshot of the ad subscriptions snapshot.
     * @return the ad subscriptions snapshot.
     */
    public suspend fun getAdSubscriptionsSnapshot(): List<AdFilterSubscriptionEntity>
}

/** Implements [AdSubscriptionOperations] over [AdFilterSubscriptionDao]. */
internal class AdSubscriptionStore(private val adFilterSubscriptionDao: AdFilterSubscriptionDao) :
    AdSubscriptionOperations {
    override val adFilterSubscriptions: Flow<List<AdFilterSubscriptionEntity>> =
        adFilterSubscriptionDao.observeAll()

    override suspend fun saveAdSubscription(sub: AdFilterSubscriptionEntity): Long = adFilterSubscriptionDao.upsert(sub)

    override suspend fun setAdSubscriptionEnabled(id: Long, enabled: Boolean) {
        adFilterSubscriptionDao.setEnabled(id, enabled)
    }

    override suspend fun deleteAdSubscription(id: Long) {
        adFilterSubscriptionDao.deleteById(id)
    }

    override suspend fun getAdSubscriptionsSnapshot(): List<AdFilterSubscriptionEntity> =
        adFilterSubscriptionDao.getAllSnapshot()
}
