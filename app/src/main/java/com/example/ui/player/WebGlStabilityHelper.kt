package com.example.ui.player

import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/**
 * Prevents Chromium WebGL gles2_cmd_decoder "RENDER WARNING: Render count or primcount is 0"
 * log spam and redundant empty GPU draw submissions by short-circuiting spec-valid 0-count draws
 * at document start across main frames and embedded game iframes.
 */
object WebGlStabilityHelper {

    val WEBGL_ZERO_COUNT_GUARD_SCRIPT: String = """
        (function() {
            if (window.__gvWebglGuardInstalled) return;
            window.__gvWebglGuardInstalled = true;

            var guarded = typeof WeakSet !== 'undefined' ? new WeakSet() : null;

            function wrapProto(proto) {
                if (!proto) return;
                if (guarded) {
                    if (guarded.has(proto)) return;
                    guarded.add(proto);
                }

                if (typeof proto.drawArrays === 'function') {
                    var origDrawArrays = proto.drawArrays;
                    proto.drawArrays = function(mode, first, count) {
                        if (count === 0 || count == null || count !== count) return;
                        return origDrawArrays.call(this, mode, first, count);
                    };
                }
                if (typeof proto.drawElements === 'function') {
                    var origDrawElements = proto.drawElements;
                    proto.drawElements = function(mode, count, type, offset) {
                        if (count === 0 || count == null || count !== count) return;
                        return origDrawElements.call(this, mode, count, type, offset);
                    };
                }
                if (typeof proto.drawArraysInstanced === 'function') {
                    var origDrawArraysInstanced = proto.drawArraysInstanced;
                    proto.drawArraysInstanced = function(mode, first, count, instanceCount) {
                        if (count === 0 || count == null || count !== count ||
                            instanceCount === 0 || instanceCount == null || instanceCount !== instanceCount) return;
                        return origDrawArraysInstanced.call(this, mode, first, count, instanceCount);
                    };
                }
                if (typeof proto.drawElementsInstanced === 'function') {
                    var origDrawElementsInstanced = proto.drawElementsInstanced;
                    proto.drawElementsInstanced = function(mode, count, type, offset, instanceCount) {
                        if (count === 0 || count == null || count !== count ||
                            instanceCount === 0 || instanceCount == null || instanceCount !== instanceCount) return;
                        return origDrawElementsInstanced.call(this, mode, count, type, offset, instanceCount);
                    };
                }
                if (typeof proto.drawRangeElements === 'function') {
                    var origDrawRangeElements = proto.drawRangeElements;
                    proto.drawRangeElements = function(mode, start, end, count, type, offset) {
                        if (count === 0 || count == null || count !== count) return;
                        return origDrawRangeElements.call(this, mode, start, end, count, type, offset);
                    };
                }
                if (typeof proto.getExtension === 'function') {
                    var origGetExtension = proto.getExtension;
                    proto.getExtension = function(name) {
                        var ext = origGetExtension.call(this, name);
                        if (!ext || (guarded && guarded.has(ext))) return ext;
                        if (name === 'ANGLE_instanced_arrays') {
                            if (guarded) guarded.add(ext);
                            if (typeof ext.drawArraysInstancedANGLE === 'function') {
                                var origA = ext.drawArraysInstancedANGLE;
                                ext.drawArraysInstancedANGLE = function(mode, first, count, primcount) {
                                    if (count === 0 || count == null || count !== count ||
                                        primcount === 0 || primcount == null || primcount !== primcount) return;
                                    return origA.call(this, mode, first, count, primcount);
                                };
                            }
                            if (typeof ext.drawElementsInstancedANGLE === 'function') {
                                var origE = ext.drawElementsInstancedANGLE;
                                ext.drawElementsInstancedANGLE = function(mode, count, type, offset, primcount) {
                                    if (count === 0 || count == null || count !== count ||
                                        primcount === 0 || primcount == null || primcount !== primcount) return;
                                    return origE.call(this, mode, count, type, offset, primcount);
                                };
                            }
                        } else if (name === 'WEBGL_multi_draw') {
                            if (guarded) guarded.add(ext);
                            if (typeof ext.multiDrawArraysWEBGL === 'function') {
                                var origMDA = ext.multiDrawArraysWEBGL;
                                ext.multiDrawArraysWEBGL = function(mode, firstsList, firstsOffset, countsList, countsOffset, drawcount) {
                                    if (drawcount === 0 || drawcount == null || drawcount !== drawcount) return;
                                    return origMDA.call(this, mode, firstsList, firstsOffset, countsList, countsOffset, drawcount);
                                };
                            }
                            if (typeof ext.multiDrawElementsWEBGL === 'function') {
                                var origMDE = ext.multiDrawElementsWEBGL;
                                ext.multiDrawElementsWEBGL = function(mode, countsList, countsOffset, type, offsetsList, offsetsOffset, drawcount) {
                                    if (drawcount === 0 || drawcount == null || drawcount !== drawcount) return;
                                    return origMDE.call(this, mode, countsList, countsOffset, type, offsetsList, offsetsOffset, drawcount);
                                };
                            }
                            if (typeof ext.multiDrawArraysInstancedWEBGL === 'function') {
                                var origMDAI = ext.multiDrawArraysInstancedWEBGL;
                                ext.multiDrawArraysInstancedWEBGL = function(mode, firstsList, firstsOffset, countsList, countsOffset, instanceCountsList, instanceCountsOffset, drawcount) {
                                    if (drawcount === 0 || drawcount == null || drawcount !== drawcount) return;
                                    return origMDAI.call(this, mode, firstsList, firstsOffset, countsList, countsOffset, instanceCountsList, instanceCountsOffset, drawcount);
                                };
                            }
                            if (typeof ext.multiDrawElementsInstancedWEBGL === 'function') {
                                var origMDEI = ext.multiDrawElementsInstancedWEBGL;
                                ext.multiDrawElementsInstancedWEBGL = function(mode, countsList, countsOffset, type, offsetsList, offsetsOffset, instanceCountsList, instanceCountsOffset, drawcount) {
                                    if (drawcount === 0 || drawcount == null || drawcount !== drawcount) return;
                                    return origMDEI.call(this, mode, countsList, countsOffset, type, offsetsList, offsetsOffset, instanceCountsList, instanceCountsOffset, drawcount);
                                };
                            }
                        }
                        return ext;
                    };
                }
            }

            if (typeof WebGLRenderingContext !== 'undefined') {
                wrapProto(WebGLRenderingContext.prototype);
            }
            if (typeof WebGL2RenderingContext !== 'undefined') {
                wrapProto(WebGL2RenderingContext.prototype);
            }
        })();
    """.trimIndent()

    fun attachDocumentStartGuard(webView: WebView) {
        runCatching {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                WebViewCompat.addDocumentStartJavaScript(
                    webView,
                    WEBGL_ZERO_COUNT_GUARD_SCRIPT,
                    setOf("*")
                )
            }
        }
    }

    fun injectFallback(webView: WebView?) {
        webView?.evaluateJavascript(WEBGL_ZERO_COUNT_GUARD_SCRIPT, null)
    }
}
