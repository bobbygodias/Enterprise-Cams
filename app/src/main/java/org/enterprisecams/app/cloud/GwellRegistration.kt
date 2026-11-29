package org.enterprisecams.app.cloud

import java.lang.reflect.Method

/** Resolve the registration signature from the supplied SDK before authenticating.
 * Yoosee 6.48 exposes register(long,String,DevIdType); older distributions
 * may expose register(long,String). Do not guess enum ordinals. */
internal object GwellRegistration {
    internal class Call(private val method: Method, private val deviceType: Any?) {
        fun invoke(initializer: Any, accessId: Long, token: String) {
            if (deviceType == null) method.invoke(initializer, accessId, token)
            else method.invoke(initializer, accessId, token, deviceType)
        }
    }

    fun resolve(initializer: Class<*>): Call {
        val longType = Long::class.javaPrimitiveType!!
        val stringType = String::class.java
        val modern = initializer.methods.firstOrNull {
            it.name == "register" && it.parameterTypes.size == 3 &&
                it.parameterTypes[0] == longType && it.parameterTypes[1] == stringType &&
                it.parameterTypes[2].isEnum && it.parameterTypes[2].simpleName == "DevIdType"
        }
        if (modern != null) {
            val did = modern.parameterTypes[2].enumConstants?.firstOrNull { (it as Enum<*>).name == "DID" }
                ?: error("O SDK Gwell não oferece o tipo DID.")
            return Call(modern, did)
        }
        return Call(initializer.getMethod("register", longType, stringType), null)
    }
}
