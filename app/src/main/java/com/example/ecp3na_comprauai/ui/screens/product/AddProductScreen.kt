package com.example.ecp3na_comprauai.ui.screens.product

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ecp3na_comprauai.data.model.Product
import com.example.ecp3na_comprauai.data.repository.AuthRepository
import com.example.ecp3na_comprauai.data.repository.ProductRepository
import com.example.ecp3na_comprauai.utils.ImageUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductScreen(
    onProductAdded: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val productRepository = remember { ProductRepository() }
    val authRepository = remember { AuthRepository() }
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var imageBase64 by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Launcher para selecionar imagem
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            imageUri = it
            // Converter para Base64
            scope.launch {
                val base64 = ImageUtils.uriToBase64(context, it)
                if (base64 != null) {
                    imageBase64 = base64
                } else {
                    errorMessage = "Erro ao processar imagem"
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Adicionar Produto") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Preview da imagem
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (imageBase64.isNotEmpty()) {
                        val bitmap = remember(imageBase64) {
                            ImageUtils.base64ToBitmap(imageBase64)
                        }
                        bitmap?.let {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = "Imagem selecionada",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.AddAPhoto,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Toque para adicionar foto",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Botão selecionar imagem
            Button(
                onClick = { imagePickerLauncher.launch("image/*") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                Icon(Icons.Default.Image, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (imageBase64.isEmpty()) "Selecionar Foto" else "Trocar Foto")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Campo Título
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMessage = null
                },
                label = { Text("Título do produto") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !isLoading
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Campo Descrição
            OutlinedTextField(
                value = description,
                onValueChange = {
                    description = it
                    errorMessage = null
                },
                label = { Text("Descrição") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                maxLines = 5,
                enabled = !isLoading
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Campo Preço
            OutlinedTextField(
                value = price,
                onValueChange = {
                    // Permitir apenas números e ponto/vírgula
                    if (it.isEmpty() || it.matches(Regex("^\\d*[.,]?\\d*$"))) {
                        price = it
                        errorMessage = null
                    }
                },
                label = { Text("Preço (R$)") },
                leadingIcon = { Text("R$") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !isLoading
            )

            // Mensagem de erro
            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Botão Publicar
            Button(
                onClick = {
                    when {
                        title.isBlank() -> {
                            errorMessage = "Digite o título do produto"
                        }
                        description.isBlank() -> {
                            errorMessage = "Digite a descrição"
                        }
                        price.isBlank() -> {
                            errorMessage = "Digite o preço"
                        }
                        imageBase64.isEmpty() -> {
                            errorMessage = "Selecione uma foto"
                        }
                        else -> {
                            isLoading = true
                            scope.launch {
                                try {
                                    val currentUser = authRepository.getCurrentUser()
                                    if (currentUser == null) {
                                        errorMessage = "Erro: usuário não encontrado"
                                        isLoading = false
                                        return@launch
                                    }

                                    val priceValue = price.replace(",", ".").toDoubleOrNull()
                                    if (priceValue == null || priceValue <= 0) {
                                        errorMessage = "Preço inválido"
                                        isLoading = false
                                        return@launch
                                    }

                                    val product = Product(
                                        title = title.trim(),
                                        description = description.trim(),
                                        price = priceValue,
                                        imageBase64 = imageBase64,
                                        sellerId = currentUser.id,
                                        sellerName = currentUser.name
                                    )

                                    val result = productRepository.createProduct(product)
                                    isLoading = false

                                    result.onSuccess {
                                        onProductAdded()
                                    }.onFailure { error ->
                                        errorMessage = "Erro ao publicar: ${error.message}"
                                    }
                                } catch (e: Exception) {
                                    isLoading = false
                                    errorMessage = "Erro inesperado: ${e.message}"
                                }
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Publicar")
                }
            }
        }
    }
}