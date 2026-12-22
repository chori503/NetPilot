package com.chori503.netpilot.ui

import androidx.annotation.StringRes
import com.chori503.netpilot.R
import com.chori503.netpilot.domain.router.RouterError
import com.chori503.netpilot.domain.router.code

@StringRes
fun RouterError.messageRes(): Int = errorCodeMessageRes(code)

/**
 * Maps the stable error code stored in the activity log ([RouterError.code]) to a user-facing
 * message, so live errors and history entries read the same.
 */
@StringRes
fun errorCodeMessageRes(code: String): Int = when (code) {
    "WouldLockOutSelf" -> R.string.error_would_lock_out_self
    "TargetIsGateway" -> R.string.error_target_is_gateway
    "ProtectedDevice" -> R.string.error_protected_device
    "SelfIdentityUnknown" -> R.string.error_self_identity_unknown
    "Unsupported" -> R.string.error_unsupported
    "NotAuthenticated" -> R.string.error_not_authenticated
    "InvalidCredentials" -> R.string.error_invalid_credentials
    "InsufficientPrivileges" -> R.string.error_insufficient_privileges
    "SessionInUse" -> R.string.error_session_in_use
    "LockedOut" -> R.string.error_locked_out
    "Unreachable" -> R.string.error_unreachable
    "ProtocolMismatch" -> R.string.error_protocol_mismatch
    "NotConfirmed" -> R.string.error_not_confirmed
    "InvalidArgument" -> R.string.error_invalid_argument
    else -> R.string.error_unexpected
}
