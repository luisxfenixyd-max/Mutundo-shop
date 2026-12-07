package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MutundoLogo
import com.example.util.AngolaUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoPageScreen(
  pageType: String,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val title = when (pageType) {
    "about" -> "Sobre Nós"
    "contact" -> "Contacto"
    "terms" -> "Termos e Condições"
    "privacy" -> "Política de Privacidade"
    else -> "Informação"
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(title) },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("info_back"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
          }
        },
      )
    },
  ) { padding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      MutundoLogo()

      when (pageType) {
        "about" -> {
          Text("O melhor mercado digital angolano.", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
          Text(
            "O Mutundo Shop nasceu para digitalizar a Praça do Mutundo, no Lubango, Huíla, dando a cada comerciante uma montra digital simples, gratuita e otimizada para telemóveis e baixo consumo de dados.",
            style = MaterialTheme.typography.bodyLarge,
          )
          Text(
            "Os compradores podem pesquisar produtos reais, comparar preços em Kwanzas (Kz), localizar a banca ou estabelecimento e falar diretamente com o vendedor pelo WhatsApp.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        "contact" -> {
          Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("Atendimento Mutundo Shop", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("Localização: Praça do Mutundo, Lubango, Huíla, Angola", style = MaterialTheme.typography.bodyMedium)
              Text("Email: suporte@mutundoshop.ao", style = MaterialTheme.typography.bodyMedium)
              Text("WhatsApp Suporte: +244 923 000 111", style = MaterialTheme.typography.bodyMedium)
              Button(
                onClick = { AngolaUtils.openWhatsApp(context, "923000111") },
                modifier = Modifier.fillMaxWidth().testTag("contact_whatsapp_button"),
              ) {
                Icon(Icons.Filled.Chat, contentDescription = null)
                Spacer(Modifier.padding(4.dp))
                Text("Falar com o suporte no WhatsApp")
              }
            }
          }
        }
        "terms" -> {
          Text("Regras Comerciais (MVP 1.0)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "1. O Mutundo Shop é uma plataforma de anúncios e contacto direto entre compradores e comerciantes.\n\n" +
              "2. Não cobramos comissões nem processamos pagamentos na plataforma nesta fase. Toda a negociação, confirmação de disponibilidade, pagamento e entrega ocorrem diretamente entre comprador e vendedor.\n\n" +
              "3. É proibido publicar produtos ilegais, enganosos ou ofensivos. A administração reserva-se o direito de suspender anúncios ou contas que violem as regras.",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        "privacy" -> {
          Text("Privacidade e Proteção de Dados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "1. Os teus dados de conta (email e UID) são protegidos por regras de segurança no Firebase e não são partilhados publicamente.\n\n" +
              "2. Apenas os dados comerciais que escolheres publicar na tua loja (nome da loja, localização da banca, telefone comercial e WhatsApp) ficam visíveis para compradores interessados.\n\n" +
              "3. Podes editar o teu perfil ou terminar sessão a qualquer momento.",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }
  }
}

@Composable
fun NotFoundScreen(onGoHome: () -> Unit) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = "404",
      style = MaterialTheme.typography.displaySmall,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(8.dp))
    EmptyStateView(
      title = "Página não encontrada",
      subtitle = "O endereço que procuras não existe ou foi movido.",
      actionLabel = "Voltar ao Início",
      onAction = onGoHome,
    )
  }
}
