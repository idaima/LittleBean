package app.idaima.littlebean.ui.login

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import app.idaima.littlebean.R
import app.idaima.littlebean.mvi.UiState
import kotlinx.coroutines.delay

/**
 * 登录方式枚举
 */
enum class LoginType {
    PASSWORD,       // 账号密码登录
    VERIFICATION_CODE   // 验证码登录
}

/** 用户协议 URL */
private const val USER_AGREEMENT_URL = "https://amb.baobaobooks.com/u/articles/1108/pure"

/** 隐私政策 URL */
private const val PRIVACY_POLICY_URL = "https://amb.baobaobooks.com/u/articles/1109/pure"

/**
 * 登录页面
 */
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToWebView: (title: String, url: String) -> Unit
) {
    val viewModel = hiltViewModel<LoginViewModel>()

    val context = LocalContext.current

    // 当前登录方式
    var loginType by remember { mutableStateOf(LoginType.PASSWORD) }

    // 手机号码
    var phoneNumber by remember { mutableStateOf("") }

    // 密码
    var password by remember { mutableStateOf("") }

    // 验证码
    var verificationCode by remember { mutableStateOf("") }

    // 密码可见性
    var passwordVisible by remember { mutableStateOf(false) }

    // 是否同意协议
    var isAgreed by remember { mutableStateOf(false) }

    // 验证码发送倒计时
    var countDown by remember { mutableIntStateOf(0) }

    // Tab 索引
    val tabIndex = if (loginType == LoginType.PASSWORD) 0 else 1

    // 收集 ViewModel 状态
    val uiState by viewModel.uiState.collectAsState()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrollState = rememberScrollState()

    // 从 UiState 中提取状态
    val loginData = (uiState as? UiState.Success)?.data
    val isLoading = loginData?.isLogging ?: false
    val isSendingCode = loginData?.isSendingCode ?: false

    // 验证码倒计时逻辑
    LaunchedEffect(countDown) {
        if (countDown > 0) {
            delay(1000)
            countDown--
        }
    }

    // 监听副作用
    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is LoginEffect.NavigateToMain -> {
                    onLoginSuccess()
                }

                is LoginEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }

                is LoginEffect.StartCountdown -> {
                    countDown = effect.ttl
                }
            }
        }
    }

    // 验证手机号格式
    val isPhoneValid = phoneNumber.length == 11 && phoneNumber.startsWith("1")

    // 登录按钮是否可用
    val isLoginEnabled = when (loginType) {
        LoginType.PASSWORD -> isPhoneValid && password.isNotBlank() && isAgreed && !isLoading
        LoginType.VERIFICATION_CODE -> isPhoneValid && verificationCode.length == 6 && isAgreed && !isLoading
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    // 点击空白处隐藏键盘
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(60.dp))

                // Logo 和应用名称
                LogoSection()

                Spacer(modifier = Modifier.height(40.dp))

                // 登录卡片
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        // Tab 切换
                        LoginTabRow(
                            selectedTabIndex = tabIndex,
                            onTabSelected = { index ->
                                loginType =
                                    if (index == 0) LoginType.PASSWORD else LoginType.VERIFICATION_CODE
                            }
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // 登录表单
                        AnimatedContent(
                            targetState = loginType,
                            transitionSpec = {
                                if (targetState == LoginType.VERIFICATION_CODE) {
                                    slideInHorizontally { it } + fadeIn() togetherWith
                                            slideOutHorizontally { -it } + fadeOut()
                                } else {
                                    slideInHorizontally { -it } + fadeIn() togetherWith
                                            slideOutHorizontally { it } + fadeOut()
                                }.using(SizeTransform(clip = false))
                            },
                            label = "LoginFormAnimation"
                        ) { type ->
                            when (type) {
                                LoginType.PASSWORD -> {
                                    PasswordLoginForm(
                                        phoneNumber = phoneNumber,
                                        onPhoneNumberChange = {
                                            if (it.length <= 11 && it.all { char -> char.isDigit() }) {
                                                phoneNumber = it
                                            }
                                        },
                                        password = password,
                                        onPasswordChange = { password = it },
                                        passwordVisible = passwordVisible,
                                        onPasswordVisibilityChange = { passwordVisible = it },
                                        onNextFocus = { focusManager.moveFocus(FocusDirection.Down) },
                                        onDone = { keyboardController?.hide() }
                                    )
                                }

                                LoginType.VERIFICATION_CODE -> {
                                    VerificationCodeLoginForm(
                                        phoneNumber = phoneNumber,
                                        onPhoneNumberChange = {
                                            if (it.length <= 11 && it.all { char -> char.isDigit() }) {
                                                phoneNumber = it
                                            }
                                        },
                                        verificationCode = verificationCode,
                                        onVerificationCodeChange = {
                                            if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                                verificationCode = it
                                            }
                                        },
                                        countDown = countDown,
                                        isPhoneValid = isPhoneValid,
                                        isSendingCode = isSendingCode,
                                        onSendCode = {
                                            // 发送验证码
                                            viewModel.onEvent(
                                                LoginEvent.SendVerificationCode(
                                                    phoneNumber
                                                )
                                            )
                                        },
                                        onNextFocus = { focusManager.moveFocus(FocusDirection.Down) },
                                        onDone = { keyboardController?.hide() }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // 登录按钮
                        LoginButton(
                            isEnabled = isLoginEnabled,
                            isLoading = isLoading,
                            onClick = {
                                keyboardController?.hide()
                                when (loginType) {
                                    LoginType.PASSWORD -> {
                                        // 密码登录
                                        viewModel.onEvent(
                                            LoginEvent.LoginWithPassword(
                                                phoneNumber,
                                                password
                                            )
                                        )
                                    }

                                    LoginType.VERIFICATION_CODE -> {
                                        // 验证码登录
                                        viewModel.onEvent(
                                            LoginEvent.LoginWithCode(
                                                phoneNumber,
                                                verificationCode
                                            )
                                        )
                                    }
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // 用户协议
                        AgreementSection(
                            isAgreed = isAgreed,
                            onAgreedChange = { isAgreed = it },
                            onUserAgreementClick = {
                                onNavigateToWebView("用户协议", USER_AGREEMENT_URL)
                            },
                            onPrivacyPolicyClick = {
                                onNavigateToWebView("隐私政策", PRIVACY_POLICY_URL)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 提示信息
                TipSection()

                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

/**
 * Logo 区域
 */
@Composable
private fun LogoSection() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Logo 图标
        Image(
            painter = painterResource(id = R.drawable.ic_app_logo),
            contentDescription = "App Logo",
            modifier = Modifier.size(48.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // 应用名称
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

/**
 * 登录方式 Tab
 */
@Composable
private fun LoginTabRow(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf("账号登录", "验证码登录")

    SecondaryTabRow(
        selectedTabIndex = selectedTabIndex,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.primary,
        divider = {}
    ) {
        tabs.forEachIndexed { index, title ->
            Tab(
                selected = selectedTabIndex == index,
                onClick = { onTabSelected(index) },
                text = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal
                    )
                },
                selectedContentColor = MaterialTheme.colorScheme.onSurface,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 账号密码登录表单
 */
@Composable
private fun PasswordLoginForm(
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onPasswordVisibilityChange: (Boolean) -> Unit,
    onNextFocus: () -> Unit,
    onDone: () -> Unit
) {
    Column {
        // 手机号输入框
        PhoneNumberTextField(
            phoneNumber = phoneNumber,
            onPhoneNumberChange = onPhoneNumberChange,
            onNext = onNextFocus
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 密码输入框
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    "请输入登录密码",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { onPasswordVisibilityChange(!passwordVisible) }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (passwordVisible) "隐藏密码" else "显示密码",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onDone() }
            ),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
        )
    }
}

/**
 * 验证码登录表单
 */
@Composable
private fun VerificationCodeLoginForm(
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    verificationCode: String,
    onVerificationCodeChange: (String) -> Unit,
    countDown: Int,
    isPhoneValid: Boolean,
    isSendingCode: Boolean,
    onSendCode: () -> Unit,
    onNextFocus: () -> Unit,
    onDone: () -> Unit
) {
    Column {
        // 手机号输入框
        PhoneNumberTextField(
            phoneNumber = phoneNumber,
            onPhoneNumberChange = onPhoneNumberChange,
            onNext = onNextFocus
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 验证码输入框
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = verificationCode,
                onValueChange = onVerificationCodeChange,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        "请输入短信验证码",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onDone() }
                ),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )
            )

            Spacer(modifier = Modifier.width(12.dp))

            // 发送验证码按钮
            OutlinedButton(
                onClick = onSendCode,
                enabled = isPhoneValid && countDown == 0 && !isSendingCode,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(56.dp)
            ) {
                Text(
                    text = when {
                        isSendingCode -> "发送中..."
                        countDown > 0 -> "${countDown}s"
                        else -> "发送验证码"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/**
 * 手机号输入框
 */
@Composable
private fun PhoneNumberTextField(
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    onNext: () -> Unit
) {
    OutlinedTextField(
        value = phoneNumber,
        onValueChange = onPhoneNumberChange,
        modifier = Modifier.fillMaxWidth(),
        placeholder = {
            Text(
                "请输入手机号",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        },
        leadingIcon = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 12.dp)
            ) {
                Text(
                    text = "+86",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(8.dp))
                HorizontalDivider(
                    modifier = Modifier
                        .height(24.dp)
                        .width(1.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(
            onNext = { onNext() }
        ),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    )
}

/**
 * 登录按钮
 */
@Composable
private fun LoginButton(
    isEnabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)
        )
    ) {
        Text(
            text = if (isLoading) "登录中..." else "登 录",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp
        )
    }
}

/**
 * 用户协议区域
 */
@Composable
private fun AgreementSection(
    isAgreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
    onUserAgreementClick: () -> Unit,
    onPrivacyPolicyClick: () -> Unit
) {
    // 定义注解标签
    val userAgreementTag = "USER_AGREEMENT"
    val privacyPolicyTag = "PRIVACY_POLICY"

    // 构建带注解的文本
    val annotatedText = buildAnnotatedString {
        append("我已阅读并同意")
        pushStringAnnotation(tag = userAgreementTag, annotation = userAgreementTag)
        withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.primary)) {
            append("《用户协议》")
        }
        pop()
        append("和")
        pushStringAnnotation(tag = privacyPolicyTag, annotation = privacyPolicyTag)
        withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.primary)) {
            append("《隐私政策》")
        }
        pop()
    }

    // 用于存储文本布局结果
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Checkbox(
            checked = isAgreed,
            onCheckedChange = onAgreedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                uncheckedColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.width(4.dp))

        Text(
            text = annotatedText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            onTextLayout = { textLayoutResult = it },
            modifier = Modifier.pointerInput(Unit) {
                detectTapGestures { offset ->
                    textLayoutResult?.let { layoutResult ->
                        val position = layoutResult.getOffsetForPosition(offset)
                        annotatedText.getStringAnnotations(
                            tag = userAgreementTag,
                            start = position,
                            end = position
                        ).firstOrNull()?.let {
                            onUserAgreementClick()
                        }
                        annotatedText.getStringAnnotations(
                            tag = privacyPolicyTag,
                            start = position,
                            end = position
                        ).firstOrNull()?.let {
                            onPrivacyPolicyClick()
                        }
                    }
                }
            }
        )
    }
}

/**
 * 提示信息区域
 */
@Composable
private fun TipSection() {
    Text(
        text = "温馨提示：如忘记密码，请前往[小彼恩]APP修改密码",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}