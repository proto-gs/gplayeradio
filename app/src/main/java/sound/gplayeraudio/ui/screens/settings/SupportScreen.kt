package sound.gplayeraudio.ui.screens.settings

import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sound.gplayeraudio.BuildConfig
import sound.gplayeraudio.R
import sound.gplayeraudio.ui.theme.appString
import androidx.compose.material.icons.automirrored.outlined.ForwardToInbox
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.ui.platform.LocalClipboardManager

@Composable
fun SupportScreen(
    onBack: () -> Unit
) {
    BackHandler(enabled = true) {
        onBack()
    }
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    val copiedTemplate = appString(R.string.support_wallet_copied)
    val openLinkError = appString(R.string.error_open_link)

    val copyWallet: (String, String) -> Unit = { name, address ->
        if (address.isNotBlank()) {
            clipboardManager.setText(AnnotatedString(address))
            val message = runCatching {
                String.format(java.util.Locale.getDefault(), copiedTemplate, name)
            }.getOrDefault(name)
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }


    val openLink: (String) -> Unit = { url ->
        if (url.isNotBlank()) {
            try {
                uriHandler.openUri(url)
            } catch (e: Exception) {
                Log.e("SupportScreen", "Failed to open url: $url", e)
                Toast.makeText(context, openLinkError, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val emailSubject = appString(R.string.support_email_subject)
    val noEmailAppError = appString(R.string.error_no_email_app)

    val sendEmail: () -> Unit = {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = "mailto:".toUri()
            putExtra(Intent.EXTRA_EMAIL, arrayOf(BuildConfig.SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, emailSubject)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e("SupportScreen", "No email app found", e)
            Toast.makeText(context, noEmailAppError, Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = appString(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = appString(R.string.about_support_title),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    bottom = 32.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = appString(R.string.support_thanks_title),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = appString(R.string.support_thanks_description),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = appString(R.string.support_roadmap_header),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            RoadmapCard(
                number = 1,
                title = appString(R.string.support_roadmap_1_title),
                description = appString(R.string.support_roadmap_1_desc)
            )

            Spacer(modifier = Modifier.height(12.dp))

            RoadmapCard(
                number = 2,
                title = appString(R.string.support_roadmap_2_title),
                description = appString(R.string.support_roadmap_2_desc)
            )

            Spacer(modifier = Modifier.height(12.dp))

            RoadmapCard(
                number = 3,
                title = appString(R.string.support_roadmap_3_title),
                description = appString(R.string.support_roadmap_3_desc)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = appString(R.string.support_section_idea),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            SupportVectorActionCard(
                icon = Icons.AutoMirrored.Outlined.ForwardToInbox,
                title = appString(R.string.support_write_email_title),
                subtitle = appString(R.string.support_write_email_subtitle),
                onClick = sendEmail
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = appString(R.string.support_section_russia),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            SupportActionCard(
                icon = painterResource(id = R.drawable.ic_ozon),
                title = appString(R.string.support_ozon_title),
                subtitle = appString(R.string.support_ozon_subtitle),
                onClick = { openLink(BuildConfig.SUPPORT_OZON_URL) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SupportActionCard(
                icon = painterResource(id = R.drawable.ic_cloudtips),
                title = appString(R.string.support_cloudtips_title),
                subtitle = appString(R.string.support_cloudtips_subtitle),
                onClick = { openLink(BuildConfig.SUPPORT_CLOUDTIPS_URL) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SupportActionCard(
                icon = painterResource(id = R.drawable.ic_yookassa),
                title = appString(R.string.support_yookassa_title),
                subtitle = appString(R.string.support_yookassa_subtitle),
                onClick = { openLink(BuildConfig.SUPPORT_YOOKASSA_URL) }
            )


            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = appString(R.string.support_section_global),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            SupportActionCard(
                icon = painterResource(id = R.drawable.ic_usdt),
                title = "USDT (BEP-20)",
                subtitle = appString(R.string.support_usdt_subtitle),
                onClick = { copyWallet("USDT BEP-20", BuildConfig.WALLET_USDT_BEP20) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SupportActionCard(
                icon = painterResource(id = R.drawable.ic_usdt),
                title = "USDT (TRC-20)",
                subtitle = appString(R.string.support_usdt_trc20_subtitle),
                onClick = { copyWallet("USDT TRC-20", BuildConfig.WALLET_USDT_TRC20) }
            )


            Spacer(modifier = Modifier.height(12.dp))

            SupportActionCard(
                icon = painterResource(id = R.drawable.ic_ltc),
                title = "Litecoin (LTC)",
                subtitle = appString(R.string.support_ltc_subtitle),
                onClick = { copyWallet("Litecoin (LTC)", BuildConfig.WALLET_LTC) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SupportActionCard(
                icon = painterResource(id = R.drawable.ic_sol),
                title = "Solana (SOL)",
                subtitle = appString(R.string.support_sol_subtitle),
                onClick = { copyWallet("Solana (SOL)", BuildConfig.WALLET_SOL) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SupportActionCard(
                icon = painterResource(id = R.drawable.ic_ton),
                title = "Toncoin (TON)",
                subtitle = appString(R.string.support_ton_subtitle),
                onClick = { copyWallet("Toncoin (TON)", BuildConfig.WALLET_TON) }
            )

        }
    }
}

@Composable
private fun RoadmapCard(
    number: Int,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.onSurface,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
@Composable
private fun SupportActionCard(
    icon: Painter,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = icon,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
@Composable
private fun SupportVectorActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}
