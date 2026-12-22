package com.chori503.netpilot.domain.router

import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.MacAddress

/**
 * Outcome of any router operation. Adapters never throw for expected failures and never
 * fake success for operations they cannot perform.
 */
sealed interface RouterResult<out T> {
    data class Success<T>(val value: T) : RouterResult<T>
    data class Failure(val error: RouterError) : RouterResult<Nothing>
}

sealed interface RouterError {
    data class Unsupported(val capabilities: Set<RouterCapability>) : RouterError

    data object NotAuthenticated : RouterError
    data object InvalidCredentials : RouterError

    /** Account authenticated but lacks the privilege level the operation needs. */
    data object InsufficientPrivileges : RouterError

    /** Many ISP ONTs allow a single admin session; another client is logged in. */
    data object SessionInUse : RouterError

    /** Router locked the login after repeated failures. */
    data class LockedOut(val retryAfterSeconds: Long?) : RouterError

    data object Unreachable : RouterError

    /** Response did not match what the adapter expects: likely an unsupported firmware. */
    data class ProtocolMismatch(val detail: String) : RouterError

    /** Router accepted the request but its state does not reflect the change. */
    data class NotConfirmed(val expected: AccessRule, val present: Boolean) : RouterError

    data class InvalidArgument(val detail: String) : RouterError

    /** Target is the device running NetPilot; applying the rule would cut off its own access. */
    data class WouldLockOutSelf(val target: MacAddress) : RouterError

    /** Target is the LAN gateway (the router or an upstream device); blocking it cuts everyone off. */
    data class TargetIsGateway(val target: MacAddress) : RouterError

    /** Target is on the user's "never block" list. */
    data class ProtectedDevice(val target: MacAddress) : RouterError

    /** This phone could not be matched in the router's device table, so blocking is unsafe. */
    data object SelfIdentityUnknown : RouterError

    data class Unexpected(val cause: Throwable) : RouterError
}

/**
 * Stable identifier persisted in the activity log and mapped to UI messages. Written out
 * explicitly because class names are obfuscated by R8 in release builds.
 */
val RouterError.code: String
    get() = when (this) {
        is RouterError.Unsupported -> "Unsupported"
        RouterError.NotAuthenticated -> "NotAuthenticated"
        RouterError.InvalidCredentials -> "InvalidCredentials"
        RouterError.InsufficientPrivileges -> "InsufficientPrivileges"
        RouterError.SessionInUse -> "SessionInUse"
        is RouterError.LockedOut -> "LockedOut"
        RouterError.Unreachable -> "Unreachable"
        is RouterError.ProtocolMismatch -> "ProtocolMismatch"
        is RouterError.NotConfirmed -> "NotConfirmed"
        is RouterError.InvalidArgument -> "InvalidArgument"
        is RouterError.WouldLockOutSelf -> "WouldLockOutSelf"
        is RouterError.TargetIsGateway -> "TargetIsGateway"
        is RouterError.ProtectedDevice -> "ProtectedDevice"
        RouterError.SelfIdentityUnknown -> "SelfIdentityUnknown"
        is RouterError.Unexpected -> "Unexpected"
    }

inline fun <T, R> RouterResult<T>.flatMap(transform: (T) -> RouterResult<R>): RouterResult<R> =
    when (this) {
        is RouterResult.Success -> transform(value)
        is RouterResult.Failure -> this
    }
