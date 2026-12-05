package ir.hsai.app.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import ir.hsai.app.AppContainer
import ir.hsai.app.R
import ir.hsai.app.ui.components.GlassCard
import ir.hsai.app.ui.components.GoldButton
import ir.hsai.app.ui.components.InfoBanner
import ir.hsai.app.ui.components.ScreenColumn
import ir.hsai.app.ui.components.ScreenHeading
import ir.hsai.app.ui.components.SimpleField
import ir.hsai.app.ui.components.toPersianDigits
import ir.hsai.app.ui.navigation.AppNavigationActions
import ir.hsai.app.ui.navigation.Routes
import ir.hsai.app.ui.theme.CardBorder
import ir.hsai.app.ui.theme.GoldSoft
import ir.hsai.app.ui.theme.TextMain
import ir.hsai.app.ui.theme.TextMuted

fun NavGraphBuilder.authNavGraph(
    navActions: AppNavigationActions,
    container: AppContainer,
    onNotify: (String) -> Unit
) {
    composable(Routes.LOGIN) {
        val viewModel: AuthViewModel = viewModel(factory = AuthViewModel.factory(container))
        LoginRouteScreen(
            viewModel = viewModel,
            container = container,
            navActions = navActions,
            onNotify = onNotify
        )
    }

    composable(Routes.REGISTER) {
        val viewModel: AuthViewModel = viewModel(factory = AuthViewModel.factory(container))
        RegisterRouteScreen(
            viewModel = viewModel,
            navActions = navActions,
            onNotify = onNotify
        )
    }

    composable(Routes.OTP) {
        val viewModel: AuthViewModel = viewModel(factory = AuthViewModel.factory(container))
        OtpRouteScreen(
            viewModel = viewModel,
            navActions = navActions,
            onNotify = onNotify
        )
    }

    composable(
        route = Routes.FORGOT_PATTERN,
        arguments = listOf(
            navArgument("email") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val initialEmail = backStackEntry.arguments?.getString("email").orEmpty()
        val viewModel: AuthViewModel = viewModel(factory = AuthViewModel.factory(container))
        ForgotRouteScreen(
            initialEmail = initialEmail,
            viewModel = viewModel,
            container = container,
            onBack = { navActions.popBackOrChat() },
            onNotify = onNotify
        )
    }
}

@Composable
private fun AuthEventCollector(
    viewModel: AuthViewModel,
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.Notify -> onNotify(event.message)
                AuthEvent.AuthSuccess -> navActions.popAuthFlowOrChat()
                is AuthEvent.LaunchExternalUrl -> {
                    container.openCustomTabOrBrowser(context, event.url, onNotify)
                }
            }
        }
    }
}

@Composable
private fun LoginRouteScreen(
    viewModel: AuthViewModel,
    container: AppContainer,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val appConfig by viewModel.appConfig.collectAsState()
    val focusManager = LocalFocusManager.current
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    AuthEventCollector(
        viewModel = viewModel,
        container = container,
        navActions = navActions,
        onNotify = onNotify
    )

    ScreenColumn {
        Row(modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = { navActions.popBackOrChat() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "بازگشت",
                    tint = GoldSoft
                )
            }
        }

        Image(
            painter = painterResource(R.drawable.hsai_logo),
            contentDescription = "لوگوی حق‌سنج",
            modifier = Modifier
                .size(72.dp)
                .align(Alignment.CenterHorizontally)
        )
        Text(
            text = "ورود به میز کار حق‌سنج",
            color = TextMain,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "با ورود، گفتگوها و پرونده‌های شما همگام می‌شوند.",
            color = TextMuted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "ورود با رمز عبور",
                    color = TextMain,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "عضویت جدید",
                    color = GoldSoft,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clickable { navActions.toRegister() }
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                )
            }

            if (!uiState.loginGeneralError.isNullOrBlank()) {
                InfoBanner(
                    text = uiState.loginGeneralError!!,
                    isError = true
                )
            }

            SimpleField(
                value = uiState.loginIdentifier,
                onValueChange = viewModel::onLoginIdentifierChange,
                placeholder = "example@mail.com یا 0912...",
                label = "ایمیل یا شماره موبایل",
                isLtr = true,
                isError = uiState.loginIdentifierError != null,
                supportingText = uiState.loginIdentifierError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            SimpleField(
                value = uiState.loginPassword,
                onValueChange = viewModel::onLoginPasswordChange,
                placeholder = "رمز عبور خود را وارد کنید",
                label = "رمز عبور",
                isLtr = true,
                isError = uiState.loginPasswordError != null,
                supportingText = uiState.loginPasswordError,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        viewModel.submitLogin()
                    }
                ),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (passwordVisible) "پنهان کردن رمز" else "نمایش رمز",
                            tint = TextMuted
                        )
                    }
                }
            )

            Text(
                text = "فراموشی رمز عبور؟",
                color = GoldSoft,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .align(Alignment.Start)
                    .clickable {
                        val typed = uiState.loginIdentifier.trim()
                        navActions.toForgot(typed.takeIf { it.contains("@") })
                    }
                    .padding(vertical = 6.dp)
            )

            GoldButton(
                text = if (uiState.loginLoading) "در حال ورود..." else "ورود به حساب کاربری",
                loading = uiState.loginLoading,
                enabled = !uiState.loginLoading && !uiState.googleLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                focusManager.clearFocus()
                viewModel.submitLogin()
            }

            if (appConfig.smsOtpEnabled) {
                OutlinedButton(
                    onClick = { navActions.toOtp() },
                    enabled = !uiState.loginLoading && !uiState.googleLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sms,
                        contentDescription = null,
                        tint = GoldSoft,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ورود با پیامک (کد تایید)",
                        color = TextMain,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (appConfig.googleSignInEnabled) {
                OutlinedButton(
                    onClick = viewModel::startGoogleSignIn,
                    enabled = !uiState.googleLoading && !uiState.loginLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    if (uiState.googleLoading) {
                        CircularProgressIndicator(
                            color = GoldSoft,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = if (uiState.googleLoading) "در حال تکمیل ورود گوگل..." else "G   ورود با حساب گوگل",
                        color = TextMain,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                if (!appConfig.googleRedirectEnabled) {
                    Text(
                        text = "احراز هویت گوگل از طریق مرورگر امن انجام و به برنامه بازگردانده می‌شود.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        InfoBanner(
            text = "رمز خود را فقط در اپ رسمی وارد کنید؛ پشتیبانی هرگز رمز حساب را درخواست نمی‌کند.",
            icon = Icons.Outlined.Lock
        )
    }
}

@Composable
private fun RegisterRouteScreen(
    viewModel: AuthViewModel,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.Notify -> onNotify(event.message)
                AuthEvent.AuthSuccess -> navActions.popAuthFlowOrChat()
                is AuthEvent.LaunchExternalUrl -> Unit
            }
        }
    }

    ScreenColumn {
        IconButton(onClick = { navActions.popBackOrChat() }) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "بازگشت",
                tint = GoldSoft
            )
        }
        ScreenHeading(
            eyebrow = "ساخت حساب کاربری",
            title = "شروع رایگان با حق‌سنج",
            description = "۳ پیام رایگان ماهانه با ساخت حساب فعال می‌شود."
        )

        if (!uiState.registerGeneralError.isNullOrBlank()) {
            InfoBanner(
                text = uiState.registerGeneralError!!,
                isError = true
            )
        }

        GlassCard {
            SimpleField(
                value = uiState.registerName,
                onValueChange = viewModel::onRegisterNameChange,
                placeholder = "نام و نام خانوادگی",
                label = "نام کامل",
                isLtr = false,
                isError = uiState.registerNameError != null,
                supportingText = uiState.registerNameError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
            SimpleField(
                value = uiState.registerIdentifier,
                onValueChange = viewModel::onRegisterIdentifierChange,
                placeholder = "example@mail.com یا 0912...",
                label = "ایمیل یا شماره موبایل",
                isLtr = true,
                isError = uiState.registerIdentifierError != null,
                supportingText = uiState.registerIdentifierError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )
            SimpleField(
                value = uiState.registerPassword,
                onValueChange = viewModel::onRegisterPasswordChange,
                placeholder = "حداقل ۸ کاراکتر",
                label = "رمز عبور",
                isLtr = true,
                isError = uiState.registerPasswordError != null,
                supportingText = uiState.registerPasswordError,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        viewModel.submitRegister()
                    }
                ),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (passwordVisible) "پنهان کردن رمز" else "نمایش رمز",
                            tint = TextMuted
                        )
                    }
                }
            )
            GoldButton(
                text = if (uiState.registerLoading) "در حال ثبت‌نام..." else "ساخت حساب و شروع رایگان",
                loading = uiState.registerLoading,
                enabled = !uiState.registerLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                focusManager.clearFocus()
                viewModel.submitRegister()
            }
        }
    }
}

@Composable
private fun OtpRouteScreen(
    viewModel: AuthViewModel,
    navActions: AppNavigationActions,
    onNotify: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.Notify -> onNotify(event.message)
                AuthEvent.AuthSuccess -> navActions.popAuthFlowOrChat()
                is AuthEvent.LaunchExternalUrl -> Unit
            }
        }
    }

    ScreenColumn {
        IconButton(onClick = { navActions.popBackOrChat() }) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "بازگشت",
                tint = GoldSoft
            )
        }
        ScreenHeading(
            eyebrow = "ورود سریع",
            title = "ورود با پیامک (کد تایید)",
            description = "شماره موبایل ۱۱ رقمی خود را وارد کنید تا کد تایید ارسال شود."
        )

        if (!uiState.otpGeneralError.isNullOrBlank()) {
            InfoBanner(
                text = uiState.otpGeneralError!!,
                isError = true
            )
        }

        GlassCard {
            SimpleField(
                value = uiState.otpPhone,
                onValueChange = viewModel::onOtpPhoneChange,
                placeholder = "09123456789",
                label = "شماره موبایل",
                isLtr = true,
                enabled = !uiState.otpCodeSent && !uiState.otpLoading,
                isError = uiState.otpPhoneError != null,
                supportingText = uiState.otpPhoneError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = if (uiState.otpCodeSent) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        viewModel.sendOtp()
                    }
                )
            )
            if (uiState.otpCodeSent) {
                SimpleField(
                    value = uiState.otpCode,
                    onValueChange = viewModel::onOtpCodeChange,
                    placeholder = "کد پیامک‌شده",
                    label = "کد تایید",
                    isLtr = true,
                    enabled = !uiState.otpLoading,
                    isError = uiState.otpCodeError != null,
                    supportingText = uiState.otpCodeError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            viewModel.verifyOtp()
                        }
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.otpCountdownSeconds > 0) {
                        Text(
                            text = "ارسال مجدد کد (${toPersianDigits(uiState.otpCountdownSeconds)} ثانیه)",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        TextButton(
                            onClick = viewModel::resendOtp,
                            enabled = !uiState.otpLoading
                        ) {
                            Text(
                                text = "ارسال مجدد کد تایید",
                                color = GoldSoft,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    TextButton(
                        onClick = viewModel::resetOtpPhoneStep,
                        enabled = !uiState.otpLoading
                    ) {
                        Text(
                            text = "تغییر شماره",
                            color = TextMuted,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            GoldButton(
                text = when {
                    uiState.otpLoading -> "لطفاً صبر کنید..."
                    uiState.otpCodeSent -> "تایید و ورود"
                    else -> "ارسال کد تایید"
                },
                loading = uiState.otpLoading,
                enabled = !uiState.otpLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                focusManager.clearFocus()
                if (!uiState.otpCodeSent) {
                    viewModel.sendOtp()
                } else {
                    viewModel.verifyOtp()
                }
            }
        }
    }
}

@Composable
private fun ForgotRouteScreen(
    initialEmail: String,
    viewModel: AuthViewModel,
    container: AppContainer,
    onBack: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(initialEmail) {
        viewModel.initForgotEmailIfNeeded(initialEmail)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AuthEvent.Notify -> onNotify(event.message)
                is AuthEvent.LaunchExternalUrl -> container.openCustomTabOrBrowser(context, event.url, onNotify)
                AuthEvent.AuthSuccess -> Unit
            }
        }
    }

    ScreenColumn {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "بازگشت",
                tint = GoldSoft
            )
        }
        ScreenHeading(
            eyebrow = "بازیابی دسترسی",
            title = "رمز عبورتان را فراموش کردید؟",
            description = "برای بازیابی امن رمز عبور، صفحه رسمی بازیابی در سایت باز می‌شود."
        )
        GlassCard {
            SimpleField(
                value = uiState.forgotEmail,
                onValueChange = viewModel::onForgotEmailChange,
                placeholder = "example@mail.com",
                label = "ایمیل حساب",
                isLtr = true,
                isError = uiState.forgotEmailError != null,
                supportingText = uiState.forgotEmailError,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        viewModel.submitForgotPassword()
                    }
                )
            )
            GoldButton(
                text = "ورود به صفحه بازیابی رمز",
                modifier = Modifier.fillMaxWidth()
            ) {
                focusManager.clearFocus()
                viewModel.submitForgotPassword()
            }
        }
    }
}
