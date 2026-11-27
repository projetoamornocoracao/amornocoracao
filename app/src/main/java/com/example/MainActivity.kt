package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.PedidoRepository
import com.example.model.CategoriaAjuda
import com.example.model.PedidoAjuda
import com.example.model.StatusPedido
import com.example.ui.PedidoViewModel
import com.example.ui.PedidosUiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MeusPedidosScreen
import com.example.ui.screens.SobreOngScreen
import com.example.ui.screens.SolicitarAjudaScreen
import com.example.ui.theme.AmorNoCoracaoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AbaPrincipal(val label: String) {
    INICIO("Início"),
    PEDIDOS("Meus Pedidos"),
    ONG("A ONG")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AmorNoCoracaoTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            MainAppScaffold(
                currentUserId = uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAppScaffold(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val viewModel: PedidoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PedidoViewModel(PedidoRepository(db), currentUserId)
            }
        }
    )

    val pedidosState by viewModel.pedidosState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val protocoloConfirmado by viewModel.protocoloConfirmado.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.limparFeedback()
        }
    }

    var abaSelecionada by remember { mutableStateOf(AbaPrincipal.INICIO) }
    var categoriaFormulario by remember { mutableStateOf<CategoriaAjuda?>(null) }
    var pedidoParaEditar by remember { mutableStateOf<PedidoAjuda?>(null) }

    val totalAtivos = when (val st = pedidosState) {
        is PedidosUiState.Success -> st.pedidos.count {
            it.statusEnum() == StatusPedido.EM_ANALISE || it.statusEnum() == StatusPedido.APROVADO
        }
        else -> 0
    }

    val formularioAberto = categoriaFormulario != null || pedidoParaEditar != null
    if (formularioAberto) {
        SolicitarAjudaScreen(
            categoriaInicial = categoriaFormulario ?: pedidoParaEditar?.categoriaEnum() ?: CategoriaAjuda.CADEIRA_RODAS,
            pedidoParaEditar = pedidoParaEditar,
            isSubmitting = isSubmitting,
            onBack = {
                categoriaFormulario = null
                pedidoParaEditar = null
            },
            onSubmit = { categoria, nome, endereco, telefone, peso, tempoAmp, detalheProtese, fralda, medicacao, fotoB64, obs ->
                val editando = pedidoParaEditar
                if (editando != null) {
                    viewModel.atualizarPedido(
                        pedido = editando,
                        nomeCompleto = nome,
                        enderecoCompleto = endereco,
                        telefone = telefone,
                        pesoKg = peso,
                        tempoAmputacao = tempoAmp,
                        detalheProtese = detalheProtese,
                        tamanhoFralda = fralda,
                        nomeMedicacao = medicacao,
                        fotoDocumentoBase64 = fotoB64,
                        observacoes = obs,
                        onSuccess = {
                            pedidoParaEditar = null
                            abaSelecionada = AbaPrincipal.PEDIDOS
                        }
                    )
                } else {
                    viewModel.criarPedido(
                        categoria = categoria,
                        nomeCompleto = nome,
                        enderecoCompleto = endereco,
                        telefone = telefone,
                        pesoKg = peso,
                        tempoAmputacao = tempoAmp,
                        detalheProtese = detalheProtese,
                        tamanhoFralda = fralda,
                        nomeMedicacao = medicacao,
                        fotoDocumentoBase64 = fotoB64,
                        observacoes = obs,
                        onSuccess = {
                            categoriaFormulario = null
                            abaSelecionada = AbaPrincipal.PEDIDOS
                        }
                    )
                }
            }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    CenterAlignedTopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.Surface(
                                    color = androidx.compose.ui.graphics.Color(0xFFF9FAF5),
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_projeto_amor),
                                        contentDescription = "Logo Projeto Amor no Coração",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(androidx.compose.foundation.shape.CircleShape)
                                    )
                                }
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(10.dp))
                                Column(horizontalAlignment = Alignment.Start) {
                                    Text(
                                        text = "Amor no Coração",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "PANC • ONG Assistencial",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = { categoriaFormulario = CategoriaAjuda.CADEIRA_RODAS },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("Pedir Ajuda") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_pedir_ajuda")
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp
                        ) {
                            AbaPrincipal.entries.forEach { aba ->
                                val selected = abaSelecionada == aba
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { abaSelecionada = aba },
                                    icon = { AbaIcon(aba = aba, selected = selected) },
                                    label = { Text(aba.label) },
                                    modifier = Modifier.testTag("nav_${aba.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AbaPrincipal.entries.forEach { aba ->
                                val selected = abaSelecionada == aba
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { abaSelecionada = aba },
                                    icon = { AbaIcon(aba = aba, selected = selected) },
                                    label = { Text(aba.label) },
                                    modifier = Modifier.testTag("rail_${aba.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (abaSelecionada) {
                            AbaPrincipal.INICIO -> HomeScreen(
                                userDisplayName = userDisplayName,
                                totalPedidosAtivos = totalAtivos,
                                onSolicitarCategoria = { cat -> categoriaFormulario = cat },
                                onVerMeusPedidos = { abaSelecionada = AbaPrincipal.PEDIDOS }
                            )
                            AbaPrincipal.PEDIDOS -> MeusPedidosScreen(
                                state = pedidosState,
                                onNovoPedido = { categoriaFormulario = CategoriaAjuda.CADEIRA_RODAS },
                                onEditarPedido = { pedido -> pedidoParaEditar = pedido },
                                onCancelarPedido = { id -> viewModel.cancelarPedido(id) },
                                onExcluirPedido = { id -> viewModel.excluirPedido(id) }
                            )
                            AbaPrincipal.ONG -> SobreOngScreen(
                                userDisplayName = userDisplayName,
                                userEmail = userEmail,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    protocoloConfirmado?.let { protocolo ->
        AlertDialog(
            onDismissRequest = { viewModel.limparProtocoloConfirmado() },
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = "Pedido recebido com carinho!",
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Seu protocolo de atendimento é:",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = protocolo,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Nossa equipe do Projeto Amor no Coração analisará os dados e entrará em contato.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.limparProtocoloConfirmado() },
                    modifier = Modifier.testTag("confirm_protocol_dialog_button")
                ) {
                    Text("Acompanhar pedidos")
                }
            }
        )
    }
}

@Composable
private fun AbaIcon(aba: AbaPrincipal, selected: Boolean) {
    val icon = when (aba) {
        AbaPrincipal.INICIO -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
        AbaPrincipal.PEDIDOS -> if (selected) Icons.AutoMirrored.Filled.ListAlt else Icons.AutoMirrored.Outlined.ListAlt
        AbaPrincipal.ONG -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    }
    Icon(imageVector = icon, contentDescription = aba.label)
}
