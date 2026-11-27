package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CategoriaAjuda
import com.example.model.GrupoFormulario
import com.example.model.PedidoAjuda
import com.example.model.StatusPedido
import com.example.model.TamanhoFralda
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class PedidoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Faça login com sua conta Google para enviar ou acompanhar pedidos.")
    }

    fun observePedidos(userId: String): Flow<List<PedidoAjuda>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado diferente do solicitado." }
        val path = "users/$userId/pedidos"
        emitAll(
            db.collection("users").document(userId).collection("pedidos")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PedidoAjuda::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun criarPedido(
        categoria: CategoriaAjuda,
        nomeCompleto: String,
        enderecoCompleto: String?,
        telefone: String?,
        pesoKg: Double?,
        tempoAmputacao: String?,
        detalheProtese: String?,
        tamanhoFralda: TamanhoFralda?,
        nomeMedicacao: String?,
        fotoDocumentoBase64: String?,
        observacoes: String?
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pedidos"
        return try {
            val uid = requireUserId()
            val nomeLimpo = nomeCompleto.trim()
            val enderecoLimpo = enderecoCompleto?.trim()?.takeIf { it.isNotEmpty() }
            val telefoneLimpo = telefone?.trim()?.takeIf { it.isNotEmpty() }
            val tempoLimpo = tempoAmputacao?.trim()?.takeIf { it.isNotEmpty() }
            val detalheProteseLimpo = detalheProtese?.trim()?.takeIf { it.isNotEmpty() }
            val nomeMedLimpo = nomeMedicacao?.trim()?.takeIf { it.isNotEmpty() }
            val obsLimpo = observacoes?.trim()?.takeIf { it.isNotEmpty() }
            val fotoLimpa = fotoDocumentoBase64?.takeIf { it.isNotBlank() }

            validateCampos(
                categoria = categoria,
                nomeLimpo = nomeLimpo,
                enderecoLimpo = enderecoLimpo,
                telefoneLimpo = telefoneLimpo,
                pesoKg = pesoKg,
                tempoLimpo = tempoLimpo,
                tamanhoFralda = tamanhoFralda,
                fotoLimpa = fotoLimpa,
                obsLimpo = obsLimpo
            )

            val docRef = db.collection("users").document(uid).collection("pedidos").document()
            docPath = docRef.path
            val protocolo = "AMC-${Random.nextInt(1000, 9999)}-${docRef.id.take(4).uppercase()}"

            val fotoLabel = when (categoria.grupo) {
                GrupoFormulario.MOBILIDADE_LEITO -> "RG (Frente)"
                GrupoFormulario.MEDICACOES -> "Receita Médica Atualizada"
                else -> null
            }

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "protocolo" to protocolo,
                "categoria" to categoria.name,
                "nomeCompleto" to nomeLimpo,
                "status" to StatusPedido.EM_ANALISE.name,
                "enderecoCompleto" to enderecoLimpo,
                "telefone" to telefoneLimpo,
                "pesoKg" to pesoKg,
                "tempoAmputacao" to tempoLimpo,
                "detalheProtese" to detalheProteseLimpo,
                "tamanhoFralda" to tamanhoFralda?.codigo,
                "nomeMedicacao" to nomeMedLimpo,
                "fotoDocumentoBase64" to fotoLimpa,
                "fotoDocumentoLabel" to fotoLabel,
                "observacoes" to obsLimpo,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(protocolo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun atualizarPedido(
        pedido: PedidoAjuda,
        nomeCompleto: String,
        enderecoCompleto: String?,
        telefone: String?,
        pesoKg: Double?,
        tempoAmputacao: String?,
        detalheProtese: String?,
        tamanhoFralda: TamanhoFralda?,
        nomeMedicacao: String?,
        fotoDocumentoBase64: String?,
        observacoes: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pedidos/${pedido.id}"
        return try {
            val uid = requireUserId()
            require(pedido.id.isNotBlank()) { "ID do pedido inválido." }
            val categoria = pedido.categoriaEnum()
            val nomeLimpo = nomeCompleto.trim()
            val enderecoLimpo = enderecoCompleto?.trim()?.takeIf { it.isNotEmpty() }
            val telefoneLimpo = telefone?.trim()?.takeIf { it.isNotEmpty() }
            val tempoLimpo = tempoAmputacao?.trim()?.takeIf { it.isNotEmpty() }
            val detalheProteseLimpo = detalheProtese?.trim()?.takeIf { it.isNotEmpty() }
            val nomeMedLimpo = nomeMedicacao?.trim()?.takeIf { it.isNotEmpty() }
            val obsLimpo = observacoes?.trim()?.takeIf { it.isNotEmpty() }
            val fotoLimpa = fotoDocumentoBase64?.takeIf { it.isNotBlank() }

            validateCampos(
                categoria = categoria,
                nomeLimpo = nomeLimpo,
                enderecoLimpo = enderecoLimpo,
                telefoneLimpo = telefoneLimpo,
                pesoKg = pesoKg,
                tempoLimpo = tempoLimpo,
                tamanhoFralda = tamanhoFralda,
                fotoLimpa = fotoLimpa,
                obsLimpo = obsLimpo
            )

            val docRef = db.collection("users").document(uid).collection("pedidos").document(pedido.id)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any>(
                "nomeCompleto" to nomeLimpo,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            enderecoLimpo?.let { updates["enderecoCompleto"] = it }
            telefoneLimpo?.let { updates["telefone"] = it }
            pesoKg?.let { updates["pesoKg"] = it }
            tempoLimpo?.let { updates["tempoAmputacao"] = it }
            detalheProteseLimpo?.let { updates["detalheProtese"] = it }
            tamanhoFralda?.let { updates["tamanhoFralda"] = it.codigo }
            nomeMedLimpo?.let { updates["nomeMedicacao"] = it }
            fotoLimpa?.let { updates["fotoDocumentoBase64"] = it }
            obsLimpo?.let { updates["observacoes"] = it }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelarPedido(pedidoId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pedidos/$pedidoId"
        return try {
            val uid = requireUserId()
            require(pedidoId.isNotBlank()) { "ID do pedido inválido." }
            val docRef = db.collection("users").document(uid).collection("pedidos").document(pedidoId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to StatusPedido.CANCELADO.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun excluirPedido(pedidoId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/pedidos/$pedidoId"
        return try {
            val uid = requireUserId()
            require(pedidoId.isNotBlank()) { "ID do pedido inválido." }
            val docRef = db.collection("users").document(uid).collection("pedidos").document(pedidoId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun validateCampos(
        categoria: CategoriaAjuda,
        nomeLimpo: String,
        enderecoLimpo: String?,
        telefoneLimpo: String?,
        pesoKg: Double?,
        tempoLimpo: String?,
        tamanhoFralda: TamanhoFralda?,
        fotoLimpa: String?,
        obsLimpo: String?
    ) {
        require(nomeLimpo.length in 3..120) {
            "Informe o nome completo (mínimo 3 caracteres)."
        }
        obsLimpo?.let {
            require(it.length <= 500) { "Observações devem ter no máximo 500 caracteres." }
        }
        when (categoria.grupo) {
            GrupoFormulario.MOBILIDADE_LEITO -> {
                require(!enderecoLimpo.isNullOrBlank() && enderecoLimpo.length in 5..300) {
                    "Informe o endereço completo (mínimo 5 caracteres)."
                }
                require(!telefoneLimpo.isNullOrBlank() && telefoneLimpo.length in 8..40) {
                    "Informe um telefone ou WhatsApp válido."
                }
                require(pesoKg != null && pesoKg > 0.0 && pesoKg <= 400.0) {
                    "Informe o peso da pessoa em kg (entre 1 e 400 kg)."
                }
                require(!fotoLimpa.isNullOrBlank() && fotoLimpa.length in 20..400_000) {
                    "Anexe a foto da frente do RG."
                }
            }
            GrupoFormulario.PROTESE_PERNA -> {
                require(!telefoneLimpo.isNullOrBlank() && telefoneLimpo.length in 8..40) {
                    "Informe um telefone ou WhatsApp válido."
                }
                require(!tempoLimpo.isNullOrBlank() && tempoLimpo.length in 2..120) {
                    "Informe o tempo de amputação."
                }
            }
            GrupoFormulario.FRALDAS_GERIATRICAS -> {
                require(!enderecoLimpo.isNullOrBlank() && enderecoLimpo.length in 5..300) {
                    "Informe o endereço completo."
                }
                require(!telefoneLimpo.isNullOrBlank() && telefoneLimpo.length in 8..40) {
                    "Informe um telefone ou WhatsApp válido."
                }
                require(tamanhoFralda != null) {
                    "Selecione o tamanho da fralda geriátrica."
                }
            }
            GrupoFormulario.MEDICACOES -> {
                require(!enderecoLimpo.isNullOrBlank() && enderecoLimpo.length in 5..300) {
                    "Informe o endereço completo."
                }
                require(!fotoLimpa.isNullOrBlank() && fotoLimpa.length in 20..400_000) {
                    "Anexe a foto da receita médica atualizada."
                }
            }
        }
    }
}
