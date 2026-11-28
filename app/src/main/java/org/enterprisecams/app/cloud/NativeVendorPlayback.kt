package org.enterprisecams.app.cloud

import android.content.Context
import android.view.View

/**
 * A single playback instance supplied by an authorized manufacturer SDK.
 *
 * The connector must return a fresh instance for each camera request and defer
 * allocating native decoding/rendering resources until createView. Both methods
 * run on the Android main thread. The returned View belongs to Enterprise Cams
 * and must not already have a parent. The driver owns the real authenticated
 * P2P stream and its SDK callbacks, and must release them even after partial
 * initialization. Neither method may print credentials or signed addresses.
 *
 * This contract is not itself a manufacturer driver or a video transport.
 */
interface NativeVendorPlayback {
    fun createView(context: Context): View
    fun release()
}
