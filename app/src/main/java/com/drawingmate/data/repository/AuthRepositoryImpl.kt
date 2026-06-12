package com.drawingmate.data.repository

import com.drawingmate.data.model.UserDto
import com.drawingmate.domain.model.User
import com.drawingmate.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    override suspend fun getCurrentUser(): User? {
        val firebaseUser = auth.currentUser ?: return null
        return try {
            val document = firestore.collection("users").document(firebaseUser.uid).get().await()
            val userDto = document.toObject(UserDto::class.java)
            val domainUser = userDto?.toDomain()
            if (domainUser != null && domainUser.uid.isNotEmpty()) {
                domainUser
            } else {
                User(uid = firebaseUser.uid, isAnonymous = firebaseUser.isAnonymous)
            }
        } catch (e: Exception) {
            User(uid = firebaseUser.uid, isAnonymous = firebaseUser.isAnonymous)
        }
    }

    override fun observeCurrentUser(): Flow<User?> = callbackFlow {
        var docListener: ListenerRegistration? = null
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val firebaseUser = firebaseAuth.currentUser
            docListener?.remove()
            if (firebaseUser == null) {
                trySend(null)
            } else {
                val docRef = firestore.collection("users").document(firebaseUser.uid)
                docListener = docRef.addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(User(uid = firebaseUser.uid, isAnonymous = firebaseUser.isAnonymous))
                        return@addSnapshotListener
                    }
                    val userDto = snapshot?.toObject(UserDto::class.java)
                    val domainUser = userDto?.toDomain()
                    val user = if (domainUser != null && domainUser.uid.isNotEmpty()) {
                        domainUser
                    } else {
                        User(uid = firebaseUser.uid, isAnonymous = firebaseUser.isAnonymous)
                    }
                    trySend(user)
                }
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose {
            auth.removeAuthStateListener(listener)
            docListener?.remove()
        }
    }

    override suspend fun signInAnonymously(): Result<User> {
        return try {
            val authResult = auth.signInAnonymously().await()
            val firebaseUser = authResult.user ?: throw Exception("사용자 정보를 가져올 수 없습니다.")
            
            val docRef = firestore.collection("users").document(firebaseUser.uid)
            val docSnapshot = docRef.get().await()
            
            val user = if (docSnapshot.exists()) {
                docSnapshot.toObject(UserDto::class.java)?.toDomain() ?: User(uid = firebaseUser.uid, isAnonymous = true)
            } else {
                val newUser = User(uid = firebaseUser.uid, isAnonymous = true)
                docRef.set(UserDto.fromDomain(newUser)).await()
                newUser
            }
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun linkWithSocialAccount(providerId: String, token: String): Result<User> {
        return try {
            val firebaseUser = auth.currentUser ?: throw Exception("로그인된 사용자가 없습니다.")
            val updatedUserDto = UserDto(
                uid = firebaseUser.uid,
                isAnonymous = false,
                displayName = firebaseUser.displayName
            )
            firestore.collection("users").document(firebaseUser.uid).set(updatedUserDto).await()
            Result.success(updatedUserDto.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return try {
            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
