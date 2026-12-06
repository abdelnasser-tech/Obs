package com.obsidian.keyboardresume

import android.content.Context
import android.os.Build
import android.view.WindowInsets
import android.view.inputmethod.InputMethodManager
import android.webkit.WebView
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class HookEntry : IXposedHookLoadPackage {

    @Volatile
    private var wasKeyboardOpen = false

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "md.obsidian") return

        XposedHelpers.findAndHookMethod(
            WebView::class.java,
            "onWindowFocusChanged",
            Boolean::class.javaPrimitiveType,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val webView = param.thisObject as? WebView ?: return
                    val hasFocus = param.args[0] as Boolean
                    if (!hasFocus) {
                        wasKeyboardOpen = isKeyboardVisible(webView)
                    }
                }

                override fun afterHookedMethod(param: MethodHookParam) {
                    val webView = param.thisObject as? WebView ?: return
                    val hasFocus = param.args[0] as Boolean
                    if (hasFocus && wasKeyboardOpen) {
                        wasKeyboardOpen = false
                        webView.postDelayed({
                            webView.requestFocus()
                            val imm = webView.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                            imm?.showSoftInput(webView, InputMethodManager.SHOW_IMPLICIT)
                        }, 120L)
                    }
                }
            }
        )
    }

    private fun isKeyboardVisible(webView: WebView): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            webView.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
        } else {
            val imm = webView.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.isActive(webView) == true
        }
    }
}
