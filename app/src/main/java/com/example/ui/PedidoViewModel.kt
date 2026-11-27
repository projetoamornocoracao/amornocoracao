package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PedidoRepository
import com.example.data.friendlyFirestoreMessage
import com.example.model.CategoriaAjuda
import com.example.model.PedidoAjuda
import com.example.model.TamanhoFralda
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PedidosUiState {
    data object Loading : PedidosUiState
    data class Success(val pedidos: List<PedidoAjuda>) : PedidosUiState
    data class Error(val message: String) : PedidosUiState
}

class PedidoViewModel(
    private val repository: PedidoRepository,
    private val currentUserId: String
) : ViewModel() {

    val pedidosState: StateFlow<PedidosUiState> = repository.observePedidos(currentUserId)
        .map<List<PedidoAjuda>, PedidosUiState> { PedidosUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing pedidos", rootError)
            emit(PedidosUiState.Error(friendlyFirestoreMessage(rootError)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = PedidosUiState.Loading
        )

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _protocoloConfirmado = MutableStateFlow<String?>(null)
    val protocoloConfirmado: StateFlow<String?> = _protocoloConfirmado.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun criarPedido(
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
        observacoes: String?,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.criarPedido(
                categoria = categoria,
                nomeCompleto = nomeCompleto,
                enderecoCompleto = enderecoCompleto,
                telefone = telefone,
                pesoKg = pesoKg,
                tempoAmputacao = tempoAmputacao,
                detalheProtese = detalheProtese,
                tamanhoFralda = tamanhoFralda,
                nomeMedicacao = nomeMedicacao,
                fotoDocumentoBase64 = fotoDocumentoBase64,
                observacoes = observacoes
            )
            _isSubmitting.value = false
            result.onSuccess { protocolo ->
                _protocoloConfirmado.value = protocolo
                onSuccess()
            }.onFailure { error ->
                _feedbackMessage.value = friendlyFirestoreMessage(error)
            }
        }
    }

    fun atualizarPedido(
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
        observacoes: String?,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.atualizarPedido(
                pedido = pedido,
                nomeCompleto = nomeCompleto,
                enderecoCompleto = enderecoCompleto,
                telefone = telefone,
                pesoKg = pesoKg,
                tempoAmputacao = tempoAmputacao,
                detalheProtese = detalheProtese,
                tamanhoFralda = tamanhoFralda,
                nomeMedicacao = nomeMedicacao,
                fotoDocumentoBase64 = fotoDocumentoBase64,
                observacoes = observacoes
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Pedido atualizado com sucesso."
                onSuccess()
            }.onFailure { error ->
                _feedbackMessage.value = friendlyFirestoreMessage(error)
            }
        }
    }

    fun cancelarPedido(pedidoId: String) {
        viewModelScope.launch {
            val result = repository.cancelarPedido(pedidoId)
            result.onSuccess {
                _feedbackMessage.value = "Solicitação cancelada."
            }.onFailure { error ->
                _feedbackMessage.value = friendlyFirestoreMessage(error)
            }
        }
    }

    fun excluirPedido(pedidoId: String) {
        viewModelScope.launch {
            val result = repository.excluirPedido(pedidoId)
            result.onSuccess {
                _feedbackMessage.value = "Registro removido com sucesso."
            }.onFailure { error ->
                _feedbackMessage.value = friendlyFirestoreMessage(error)
            }
        }
    }

    fun limparProtocoloConfirmado() {
        _protocoloConfirmado.value = null
    }

    fun limparFeedback() {
        _feedbackMessage.value = null
    }

    private companion object {
        const val TAG = "PedidoVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
