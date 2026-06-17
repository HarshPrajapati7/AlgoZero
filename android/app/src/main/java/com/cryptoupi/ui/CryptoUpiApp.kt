package com.cryptoupi.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cryptoupi.ui.screens.PaymentScreen
import com.cryptoupi.ui.screens.SwiftPayGetStartedScreen
import com.cryptoupi.ui.screens.SwiftPayOnboardingScreen
import com.cryptoupi.ui.screens.SwiftPaySignInScreen
import com.cryptoupi.ui.screens.SwiftPaySplashScreen
import com.cryptoupi.viewmodel.PaymentViewModel

private enum class AppStage {
    Splash,
    Onboarding,
    GetStarted,
    SignIn,
    Home,
}

@Composable
fun CryptoUpiApp(viewModel: PaymentViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val stageState = rememberSaveable { mutableStateOf(AppStage.Splash) }
    val goToStage = remember {
        { nextStage: AppStage ->
            stageState.value = nextStage
        }
    }

    when (stageState.value) {
        AppStage.Splash -> SwiftPaySplashScreen { goToStage(AppStage.Onboarding) }
        AppStage.Onboarding -> SwiftPayOnboardingScreen { goToStage(AppStage.GetStarted) }
        AppStage.GetStarted -> SwiftPayGetStartedScreen(
            onSignIn = { goToStage(AppStage.SignIn) },
            onSignUp = { goToStage(AppStage.SignIn) },
        )
        AppStage.SignIn -> SwiftPaySignInScreen { goToStage(AppStage.Home) }
        AppStage.Home -> {
            LaunchedEffect(Unit) {
                viewModel.fetchOnChainStatus()
            }
            PaymentScreen(
                state = uiState,
                onPayeeAddressChange = viewModel::updatePayeeAddressInput,
                onAmountChange = viewModel::updateAmountInput,
                onTargetDeviceAddressChange = viewModel::updateTargetDeviceAddressInput,
                onStartReceiver = viewModel::startReceiving,
                onScanForReceivers = viewModel::scanForReceivers,
                onSendPayment = viewModel::transmitOfflinePayment,
                onSyncPendingClaims = viewModel::syncPendingTransactions,
                onStopBle = viewModel::stopBle,
                onRefreshOnChain = viewModel::fetchOnChainStatus,
            )
        }
    }
}
