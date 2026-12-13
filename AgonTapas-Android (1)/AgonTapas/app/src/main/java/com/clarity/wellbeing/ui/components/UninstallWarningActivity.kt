package com.clarity.wellbeing.ui.components

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.LocaleHelper
import com.clarity.wellbeing.data.local.PrefsManager
import com.clarity.wellbeing.data.local.UninstallGuardMode
import com.clarity.wellbeing.ui.theme.AmoledBlack
import com.clarity.wellbeing.ui.theme.ClarityTheme
import com.clarity.wellbeing.ui.theme.HairlineBorder
import com.clarity.wellbeing.ui.theme.TextPrimary
import com.clarity.wellbeing.ui.theme.TextSecondary

class UninstallWarningActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = PrefsManager(this)
        val isPasswordMode =
            prefs.uninstallGuardMode == UninstallGuardMode.PASSWORD && prefs.hasUninstallPassword()
        val remMs = prefs.remainingUninstallLockMs()
        val hrs = remMs / 3_600_000L
        val mins = (remMs % 3_600_000L) / 60_000L

        setContent {
            ClarityTheme {
                var passwordInput by remember { mutableStateOf("") }
                var errorText by remember { mutableStateOf<String?>(null) }
                val wrongPasswordMessage = stringResource(R.string.pw_err_wrong)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AmoledBlack)
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isPasswordMode) {
                            stringResource(R.string.pw_required_title)
                        } else {
                            stringResource(R.string.uninstall_guard_title)
                        },
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (isPasswordMode) {
                            stringResource(R.string.pw_required_desc)
                        } else {
                            stringResource(R.string.uninstall_guard_body_fmt, hrs.toInt(), mins.toInt())
                        },
                        color = TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )

                    if (isPasswordMode) {
                        Spacer(Modifier.height(20.dp))
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                passwordInput = it
                                errorText = null
                            },
                            label = { Text(stringResource(R.string.pw_label)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (errorText != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = errorText!!,
                                color = Color(0xFFF87171),
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = {
                                if (prefs.verifyUninstallPassword(passwordInput)) {
                                    prefs.uninstallProtectionEnabled = false
                                    prefs.uninstallUnlockTimestampMs = 0L
                                    prefs.clearUninstallUnlockDelay()
                                    finish()
                                } else {
                                    errorText = wrongPasswordMessage
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TextPrimary,
                                contentColor = AmoledBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(stringResource(R.string.btn_unlock_disable), fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { finish() },
                            border = BorderStroke(1.dp, HairlineBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(stringResource(R.string.btn_return_app), color = TextPrimary)
                        }
                    } else {
                        Spacer(Modifier.height(28.dp))
                        Button(
                            onClick = { finish() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TextPrimary,
                                contentColor = AmoledBlack
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.btn_return_app))
                        }
                    }
                }
            }
        }
    }
}
