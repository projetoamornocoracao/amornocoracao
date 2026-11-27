package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CategoriaAjuda
import com.example.model.GrupoFormulario
import com.example.model.PedidoAjuda
import com.example.model.TamanhoFralda
import com.example.ui.components.categoriaAccent
import com.example.util.ImageAttachmentHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SolicitarAjudaScreen(
    categoriaInicial: CategoriaAjuda,
    pedidoParaEditar: PedidoAjuda? = null,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSubmit: (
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
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val emEdicao = pedidoParaEditar != null

    var categoria by remember(categoriaInicial, pedidoParaEditar) {
        mutableStateOf(pedidoParaEditar?.categoriaEnum() ?: categoriaInicial)
    }
    var nomeCompleto by remember(pedidoParaEditar) {
        mutableStateOf(pedidoParaEditar?.nomeCompleto ?: "")
    }
    var enderecoCompleto by remember(pedidoParaEditar) {
        mutableStateOf(pedidoParaEditar?.enderecoCompleto ?: "")
    }
    var telefone by remember(pedidoParaEditar) {
        mutableStateOf(pedidoParaEditar?.telefone ?: "")
    }
    var pesoTexto by remember(pedidoParaEditar) {
        mutableStateOf(
            pedidoParaEditar?.pesoKg?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            } ?: ""
        )
    }
    var tempoAmputacao by remember(pedidoParaEditar) {
        mutableStateOf(pedidoParaEditar?.tempoAmputacao ?: "")
    }
    var detalheProtese by remember(pedidoParaEditar) {
        mutableStateOf(pedidoParaEditar?.detalheProtese ?: "")
    }
    var tamanhoFralda by remember(pedidoParaEditar) {
        mutableStateOf(TamanhoFralda.fromRaw(pedidoParaEditar?.tamanhoFralda))
    }
    var nomeMedicacao by remember(pedidoParaEditar) {
        mutableStateOf(pedidoParaEditar?.nomeMedicacao ?: "")
    }
    var fotoBase64 by remember(pedidoParaEditar) {
        mutableStateOf(pedidoParaEditar?.fotoDocumentoBase64)
    }
    var observacoes by remember(pedidoParaEditar) {
        mutableStateOf(pedidoParaEditar?.observacoes ?: "")
    }

    var isProcessingPhoto by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val decodedPreview = remember(fotoBase64) {
        ImageAttachmentHelper.decodeBase64ToImageBitmap(fotoBase64)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            validationError = null
            scope.launch {
                val res = ImageAttachmentHelper.compressUriToBase64(context, uri)
                isProcessingPhoto = false
                res.onSuccess { b64 ->
                    fotoBase64 = b64
                }.onFailure { err ->
                    validationError = err.localizedMessage ?: "Falha ao processar a imagem."
                }
            }
        }
    }

    val grupo = categoria.grupo
    val accent = categoriaAccent(categoria)

    val nomeOk = nomeCompleto.trim().length >= 3
    val endOk = enderecoCompleto.trim().length >= 5
    val telOk = telefone.trim().length >= 8
    val pesoOk = (pesoTexto.trim().replace(',', '.').toDoubleOrNull() ?: 0.0) in 1.0..400.0
    val ampOk = tempoAmputacao.trim().length >= 2
    val fraldaOk = tamanhoFralda != null
    val fotoOk = !fotoBase64.isNullOrBlank()

    val checklistItems: List<Pair<String, Boolean>> = when (grupo) {
        GrupoFormulario.MOBILIDADE_LEITO -> listOf(
            "Nome" to nomeOk,
            "Endereço" to endOk,
            "Telefone" to telOk,
            "Peso" to pesoOk,
            "RG Frente" to fotoOk
        )
        GrupoFormulario.PROTESE_PERNA -> listOf(
            "Nome" to nomeOk,
            "Telefone" to telOk,
            "Tempo amputação" to ampOk
        )
        GrupoFormulario.FRALDAS_GERIATRICAS -> listOf(
            "Nome" to nomeOk,
            "Endereço" to endOk,
            "Telefone" to telOk,
            "Tamanho" to fraldaOk
        )
        GrupoFormulario.MEDICACOES -> listOf(
            "Nome" to nomeOk,
            "Endereço" to endOk,
            "Receita" to fotoOk
        )
    }
    val concluidos = checklistItems.count { it.second }
    val progresso = if (checklistItems.isEmpty()) 0f else concluidos.toFloat() / checklistItems.size

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (emEdicao) "Editar Solicitação" else "Solicitar Auxílio",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("form_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!emEdicao) {
                    Text(
                        text = "Tipo de auxílio desejado",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoriaAjuda.entries.forEach { item ->
                            val selected = item == categoria
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    categoria = item
                                    validationError = null
                                },
                                label = { Text(item.tituloCurto) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("chip_cat_${item.name.lowercase()}")
                            )
                        }
                    }
                }

                // Category Summary & Live Progress Checklist Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(accent.containerColor)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = accent.icon,
                                    contentDescription = null,
                                    tint = accent.contentColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = categoria.titulo,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accent.contentColor
                                )
                                Text(
                                    text = categoria.subtitulo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.contentColor.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Requisitos preenchidos",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$concluidos de ${checklistItems.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (concluidos == checklistItems.size) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progresso },
                                strokeCap = StrokeCap.Round,
                                color = if (concluidos == checklistItems.size) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                checklistItems.forEach { (label, done) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Required Common Field: Nome completo
                OutlinedTextField(
                    value = nomeCompleto,
                    onValueChange = {
                        nomeCompleto = it
                        validationError = null
                    },
                    label = { Text("Nome completo do beneficiário *") },
                    placeholder = { Text("Ex: Maria Aparecida da Silva") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_nome_completo")
                )

                // Endereço completo
                if (grupo != GrupoFormulario.PROTESE_PERNA) {
                    OutlinedTextField(
                        value = enderecoCompleto,
                        onValueChange = {
                            enderecoCompleto = it
                            validationError = null
                        },
                        label = { Text("Endereço completo *") },
                        placeholder = { Text("Rua, número, complemento, bairro, cidade/UF e CEP") },
                        leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        minLines = 2,
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_endereco")
                    )
                }

                // Telefone
                val telefoneObrigatorio = grupo != GrupoFormulario.MEDICACOES
                OutlinedTextField(
                    value = telefone,
                    onValueChange = {
                        telefone = it
                        validationError = null
                    },
                    label = {
                        Text(
                            if (telefoneObrigatorio) "Telefone / WhatsApp *"
                            else "Telefone / WhatsApp (opcional)"
                        )
                    },
                    placeholder = { Text("Ex: (11) 99999-9999") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_telefone")
                )

                // Group-specific fields
                when (grupo) {
                    GrupoFormulario.MOBILIDADE_LEITO -> {
                        OutlinedTextField(
                            value = pesoTexto,
                            onValueChange = { raw ->
                                val sanitized = raw.replace(',', '.')
                                if (sanitized.isEmpty() || sanitized.matches(Regex("^\\d{0,3}(\\.\\d{0,1})?$"))) {
                                    pesoTexto = raw
                                    validationError = null
                                }
                            },
                            label = { Text("Peso da pessoa (kg) *") },
                            placeholder = { Text("Ex: 72") },
                            leadingIcon = { Icon(Icons.Filled.MonitorWeight, contentDescription = null) },
                            suffix = { Text("kg") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_peso")
                        )

                        DocumentoFotoCard(
                            titulo = "Foto do RG (Frente) *",
                            subtitulo = "Fotografe em local iluminado e sem cortes a frente do RG.",
                            buttonTag = "pick_rg_button",
                            isDocumentRg = true,
                            isProcessing = isProcessingPhoto,
                            hasPhoto = !fotoBase64.isNullOrBlank(),
                            previewBitmap = decodedPreview,
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }

                    GrupoFormulario.PROTESE_PERNA -> {
                        OutlinedTextField(
                            value = tempoAmputacao,
                            onValueChange = {
                                tempoAmputacao = it
                                validationError = null
                            },
                            label = { Text("Tempo de amputação *") },
                            placeholder = { Text("Ex: 1 ano e 6 meses") },
                            leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_tempo_amputacao")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Menos de 6 meses",
                                "6 meses a 1 ano",
                                "1 a 3 anos",
                                "Mais de 3 anos"
                            ).forEach { sugestao ->
                                FilterChip(
                                    selected = tempoAmputacao == sugestao,
                                    onClick = {
                                        tempoAmputacao = sugestao
                                        validationError = null
                                    },
                                    label = { Text(sugestao) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = detalheProtese,
                            onValueChange = { detalheProtese = it },
                            label = { Text("Lado / Nível ou medidas (opcional)") },
                            placeholder = { Text("Ex: Perna direita, abaixo do joelho (transtibial)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_detalhe_protese")
                        )
                    }

                    GrupoFormulario.FRALDAS_GERIATRICAS -> {
                        Text(
                            text = "Tamanho da fralda geriátrica *",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TamanhoFralda.entries.forEach { tam ->
                                val selected = tamanhoFralda == tam
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        tamanhoFralda = tam
                                        validationError = null
                                    },
                                    label = { Text(tam.descricao) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("size_chip_${tam.codigo.lowercase()}")
                                )
                            }
                        }
                    }

                    GrupoFormulario.MEDICACOES -> {
                        DocumentoFotoCard(
                            titulo = "Foto da Receita Atualizada *",
                            subtitulo = "Selecione uma foto nítida e legível da receita médica atualizada.",
                            buttonTag = "pick_receita_button",
                            isDocumentRg = false,
                            isProcessing = isProcessingPhoto,
                            hasPhoto = !fotoBase64.isNullOrBlank(),
                            previewBitmap = decodedPreview,
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )

                        OutlinedTextField(
                            value = nomeMedicacao,
                            onValueChange = { nomeMedicacao = it },
                            label = { Text("Nome da medicação / dosagem (opcional)") },
                            placeholder = { Text("Ex: Losartana 50mg ou Insulina") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_nome_medicacao")
                        )
                    }
                }

                // Observações adicionais (opcional)
                OutlinedTextField(
                    value = observacoes,
                    onValueChange = {
                        if (it.length <= 500) observacoes = it
                    },
                    label = { Text("Observações adicionais (opcional)") },
                    placeholder = { Text("Ponto de referência, melhor horário para contato ou urgência") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_observacoes")
                )

                if (!validationError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val nomeTrim = nomeCompleto.trim()
                        val endTrim = enderecoCompleto.trim()
                        val telTrim = telefone.trim()
                        val pesoVal = pesoTexto.trim().replace(',', '.').toDoubleOrNull()

                        val erro = when {
                            nomeTrim.length < 3 -> "Informe o nome completo (mínimo 3 caracteres)."
                            grupo == GrupoFormulario.MOBILIDADE_LEITO && endTrim.length < 5 ->
                                "Informe o endereço completo para triagem e entrega."
                            grupo == GrupoFormulario.MOBILIDADE_LEITO && telTrim.length < 8 ->
                                "Informe um telefone ou WhatsApp válido."
                            grupo == GrupoFormulario.MOBILIDADE_LEITO && (pesoVal == null || pesoVal <= 0.0 || pesoVal > 400.0) ->
                                "Informe o peso da pessoa em kg (ex: 70)."
                            grupo == GrupoFormulario.MOBILIDADE_LEITO && fotoBase64.isNullOrBlank() ->
                                "Anexe a foto da frente do RG para concluir este pedido."
                            grupo == GrupoFormulario.PROTESE_PERNA && telTrim.length < 8 ->
                                "Informe um telefone ou WhatsApp válido."
                            grupo == GrupoFormulario.PROTESE_PERNA && tempoAmputacao.trim().length < 2 ->
                                "Informe o tempo de amputação."
                            grupo == GrupoFormulario.FRALDAS_GERIATRICAS && endTrim.length < 5 ->
                                "Informe o endereço completo."
                            grupo == GrupoFormulario.FRALDAS_GERIATRICAS && telTrim.length < 8 ->
                                "Informe um telefone ou WhatsApp válido."
                            grupo == GrupoFormulario.FRALDAS_GERIATRICAS && tamanhoFralda == null ->
                                "Selecione o tamanho da fralda geriátrica."
                            grupo == GrupoFormulario.MEDICACOES && endTrim.length < 5 ->
                                "Informe o endereço completo."
                            grupo == GrupoFormulario.MEDICACOES && fotoBase64.isNullOrBlank() ->
                                "Anexe a foto da receita médica atualizada."
                            else -> null
                        }

                        if (erro != null) {
                            validationError = erro
                        } else {
                            validationError = null
                            onSubmit(
                                categoria,
                                nomeTrim,
                                if (grupo == GrupoFormulario.PROTESE_PERNA) null else endTrim,
                                telTrim.takeIf { it.isNotBlank() },
                                if (grupo == GrupoFormulario.MOBILIDADE_LEITO) pesoVal else null,
                                if (grupo == GrupoFormulario.PROTESE_PERNA) tempoAmputacao.trim() else null,
                                if (grupo == GrupoFormulario.PROTESE_PERNA) detalheProtese.trim().takeIf { it.isNotBlank() } else null,
                                if (grupo == GrupoFormulario.FRALDAS_GERIATRICAS) tamanhoFralda else null,
                                if (grupo == GrupoFormulario.MEDICACOES) nomeMedicacao.trim().takeIf { it.isNotBlank() } else null,
                                if (grupo == GrupoFormulario.MOBILIDADE_LEITO || grupo == GrupoFormulario.MEDICACOES) fotoBase64 else null,
                                observacoes.trim().takeIf { it.isNotBlank() }
                            )
                        }
                    },
                    enabled = !isSubmitting && !isProcessingPhoto,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_pedido_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (emEdicao) "Salvar Alterações" else "Enviar Pedido de Ajuda",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun DocumentoFotoCard(
    titulo: String,
    subtitulo: String,
    buttonTag: String,
    isDocumentRg: Boolean,
    isProcessing: Boolean,
    hasPhoto: Boolean,
    previewBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    onPickPhoto: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (hasPhoto) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (hasPhoto) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hasPhoto) Icons.Filled.CheckCircle
                        else if (isDocumentRg) Icons.Filled.Badge
                        else Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = if (hasPhoto) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (previewBitmap != null) {
                Box {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = "Pré-visualização do documento anexado",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Anexado ✓",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onPickPhoto,
                enabled = !isProcessing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(buttonTag)
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Otimizando imagem...")
                } else {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasPhoto) "Trocar foto selecionada" else "Selecionar foto da galeria"
                    )
                }
            }
        }
    }
}
