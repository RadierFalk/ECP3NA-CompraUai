package com.example.ecp3na_comprauai.ui.screens.product

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.ecp3na_comprauai.data.model.Offer
import com.example.ecp3na_comprauai.data.model.Product
import com.example.ecp3na_comprauai.data.repository.AuthRepository
import com.example.ecp3na_comprauai.data.repository.ProductRepository
import com.example.ecp3na_comprauai.utils.ImageUtils
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.NumberFormat
import java.util.*
import com.example.ecp3na_comprauai.data.repository.ChatRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (String, String) -> Unit // (sellerId, productId)
) {
    val productRepository = remember { ProductRepository() }
    val authRepository = remember { AuthRepository() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()

    var product by remember { mutableStateOf<Product?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showOfferDialog by remember { mutableStateOf(false) }
    var offerPrice by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Carregar produto
    LaunchedEffect(productId) {
        product = productRepository.getProductById(productId)
        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalhes do Produto") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (product == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Produto não encontrado")
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
            ) {
                // Imagem do produto
                if (product!!.imageBase64.isNotEmpty()) {
                    val bitmap = remember(product!!.imageBase64) {
                        ImageUtils.base64ToBitmap(product!!.imageBase64)
                    }

                    bitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = product!!.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                // Informações do produto
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = product!!.title,
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
                            .format(product!!.price),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Divider()

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Descrição",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = product!!.description,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Divider()

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Vendedor",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = product!!.sellerName,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Botões de ação (apenas se não for o vendedor)
                    val currentUserId = authRepository.currentUserId
                    if (currentUserId != product!!.sellerId) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Botão Fazer Oferta
                            OutlinedButton(
                                onClick = { showOfferDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.LocalOffer, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Fazer Oferta")
                            }

                            // Botão Chat
                            Button(
                                onClick = {
                                    scope.launch {
                                        val currentUser = authRepository.getCurrentUser()
                                        if (currentUser != null && product != null) {
                                            // Criar ou obter sala de chat
                                            val chatRepository = ChatRepository()
                                            val result = chatRepository.getOrCreateChatRoom(
                                                currentUserId = currentUser.id,
                                                otherUserId = product!!.sellerId,
                                                productId = productId,
                                                currentUserName = currentUser.name,
                                                otherUserName = product!!.sellerName
                                            )

                                            result.onSuccess { chatId ->
                                                onNavigateToChat(chatId, product!!.sellerName)
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Conversar")
                            }
                        }
                    } else {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Este é seu produto",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog de fazer oferta
    if (showOfferDialog) {
        AlertDialog(
            onDismissRequest = { showOfferDialog = false },
            title = { Text("Fazer Oferta") },
            text = {
                Column {
                    Text("Digite o valor da sua oferta:")
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = offerPrice,
                        onValueChange = {
                            if (it.isEmpty() || it.matches(Regex("^\\d*[.,]?\\d*$"))) {
                                offerPrice = it
                            }
                        },
                        label = { Text("Valor (R$)") },
                        leadingIcon = { Text("R$") },
                        singleLine = true
                    )
                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val priceValue = offerPrice.replace(",", ".").toDoubleOrNull()
                        if (priceValue == null || priceValue <= 0) {
                            errorMessage = "Digite um valor válido"
                            return@Button
                        }

                        scope.launch {
                            try {
                                val currentUser = authRepository.getCurrentUser()
                                if (currentUser == null) {
                                    errorMessage = "Erro: usuário não encontrado"
                                    return@launch
                                }

                                val offer = Offer(
                                    productId = productId,
                                    buyerId = currentUser.id,
                                    buyerName = currentUser.name,
                                    offerPrice = priceValue
                                )

                                firestore.collection("offers")
                                    .add(offer)
                                    .await()

                                showOfferDialog = false
                                offerPrice = ""
                                errorMessage = null
                                // Aqui você pode mostrar um Snackbar de sucesso
                            } catch (e: Exception) {
                                errorMessage = "Erro ao enviar oferta"
                            }
                        }
                    }
                ) {
                    Text("Enviar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOfferDialog = false
                        offerPrice = ""
                        errorMessage = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}