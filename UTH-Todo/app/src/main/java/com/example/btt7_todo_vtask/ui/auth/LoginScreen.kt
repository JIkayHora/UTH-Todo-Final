package com.example.btt7_todo_vtask.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.btt7_todo_vtask.R
import com.example.btt7_todo_vtask.di.AppViewModelProvider
import com.example.btt7_todo_vtask.model.AppDefaults
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    accentColor: Color = AppDefaults.DEFAULT_ACCENT_COLOR,
    onLoginSuccess: () -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: AuthViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val webClientId = stringResource(id = R.string.default_web_client_id)
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthUiEvent.ShowMessage -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                AuthUiEvent.NavigateHome -> onLoginSuccess()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        IconButton(
            onClick = { onBack?.invoke() },
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Quay lại",
                tint = Color(0xFF1C1C1E)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .size(88.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(26.dp),
                    spotColor = accentColor.copy(alpha = 0.4f),
                    ambientColor = accentColor.copy(alpha = 0.25f)
                )
                .background(accentColor, RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_uth_todo_logo_inner),
                contentDescription = "UTH Todo Logo",
                modifier = Modifier.size(88.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Chào mừng đến với\nUTH Todo",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1C1C1E),
            lineHeight = 38.sp,
            letterSpacing = (-0.4).sp
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Đăng nhập để lưu công việc và đồng bộ trên mọi thiết bị của bạn.",
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF5C5C62),
            lineHeight = 24.sp
        )

        Spacer(modifier = Modifier.height(26.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_feature_sync),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Tự động sao lưu, không lo mất dữ liệu",
                fontSize = 14.sp,
                color = Color(0xFF3A3A3C)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_feature_devices),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Dùng trên nhiều thiết bị, hỗ trợ ngoại tuyến",
                fontSize = 14.sp,
                color = Color(0xFF3A3A3C)
            )
        }

        Spacer(modifier = Modifier.weight(1f).defaultMinSize(minHeight = 36.dp))

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = accentColor, modifier = Modifier.size(28.dp))
            }
        }

        OutlinedButton(
            enabled = !uiState.isLoading,
            onClick = {
                val credentialManager = CredentialManager.create(context)
                val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInWithGoogleOption)
                    .build()

                coroutineScope.launch {
                    try {
                        var activityContext: Context = context
                        while (activityContext is ContextWrapper) {
                            if (activityContext is Activity) break
                            activityContext = activityContext.baseContext
                        }
                        val activity = activityContext as? Activity

                        val result = credentialManager.getCredential(
                            request = request,
                            context = activity ?: context
                        )
                        val credential = result.credential
                        if (credential is CustomCredential &&
                            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                        ) {
                            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                            viewModel.signInWithGoogleCredential(
                                context = context,
                                firebaseCredential = firebaseCredential,
                                googleEmail = googleIdTokenCredential.id,
                                googleDisplayName = googleIdTokenCredential.displayName.orEmpty()
                            )
                        } else {
                            Log.e("GoogleSignIn", "Loại credential không được hỗ trợ: ${credential::class.java.name}")
                        }
                    } catch (_: NoCredentialException) {
                        viewModel.emitMessage("Không tìm thấy tài khoản Google phù hợp")
                    } catch (_: GetCredentialCancellationException) {
                        Log.d("GoogleSignIn", "Người dùng đóng hộp thoại đăng nhập")
                    } catch (e: Exception) {
                        Log.e("GoogleSignIn", "Đăng nhập Google thất bại", e)
                        viewModel.emitMessage("Đăng nhập Google thất bại: ${e.message}")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFFDADCE0)),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .border(1.dp, Color(0xFFC7C7CC), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "G",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color(0xFF5C5C62)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Tiếp tục với Google",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1C1C1E)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 1.dp,
                color = Color(0xFFE5E5EA)
            )
            Text(
                text = "hoặc",
                fontSize = 13.sp,
                color = Color(0xFF6B6B70),
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 1.dp,
                color = Color(0xFFE5E5EA)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clickable(enabled = !uiState.isLoading) {
                    viewModel.signInAsGuest(context)
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Dùng thử không cần tài khoản",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val termsAnnotatedString = buildAnnotatedString {
            append("Khi tiếp tục, bạn đồng ý với ")
            withStyle(style = SpanStyle(textDecoration = TextDecoration.Underline, color = Color(0xFF3A3A3C))) {
                append("Điều khoản sử dụng")
            }
            append(" và ")
            withStyle(style = SpanStyle(textDecoration = TextDecoration.Underline, color = Color(0xFF3A3A3C))) {
                append("Chính sách quyền riêng tư")
            }
            append(" của UTH Todo.")
        }
        Text(
            text = termsAnnotatedString,
            fontSize = 12.sp,
            color = Color(0xFF6B6B70),
            textAlign = TextAlign.Center,
            lineHeight = 18.sp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

