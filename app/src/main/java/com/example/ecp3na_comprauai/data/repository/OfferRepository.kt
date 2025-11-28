package com.example.ecp3na_comprauai.data.repository

import com.example.ecp3na_comprauai.data.model.Offer
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class OfferRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val offersCollection = firestore.collection("offers")

    /**
     * Criar nova oferta
     */
    suspend fun createOffer(offer: Offer): Result<String> {
        return try {
            val docRef = offersCollection.add(offer).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Obter ofertas de um produto
     */
    fun getProductOffers(productId: String): Flow<List<Offer>> = callbackFlow {
        val listener = offersCollection
            .whereEqualTo("productId", productId)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val offers = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Offer::class.java)?.copy(id = doc.id)
                } ?: emptyList()

                trySend(offers)
            }

        awaitClose { listener.remove() }
    }

    /**
     * Aceitar oferta
     */
    suspend fun acceptOffer(offerId: String): Result<Unit> {
        return try {
            offersCollection.document(offerId)
                .update("status", "accepted")
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Rejeitar oferta
     */
    suspend fun rejectOffer(offerId: String): Result<Unit> {
        return try {
            offersCollection.document(offerId)
                .update("status", "rejected")
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}