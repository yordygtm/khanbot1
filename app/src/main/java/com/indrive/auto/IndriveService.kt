package com.indrive.auto

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import kotlin.random.Random

class IndriveService : AccessibilityService() {

    companion object {
        const val PKG = "sinet.startup.inDriver"
        private const val BASE_MS = 90L
        private const val JITTER_MS = 90L
        private const val BLOQUEO_MS = 900L
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private lateinit var logger: Logger
    private var pending = false
    private var lastSig: String? = null
    private var bloqueoHasta = 0L
    private var overlay: TextView? = null

    private class Snapshot {
        val lines = ArrayList<String>(32)
        var acceptNode: AccessibilityNodeInfo? = null
        var omitNode: AccessibilityNodeInfo? = null
        var precioBoton: Int? = null
        var completo = false
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = Prefs(this)
        logger = Logger(this)
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.packageName?.toString() != PKG) return
        if (SystemClock.elapsedRealtime() < bloqueoHasta) return
        schedule(BASE_MS)
    }

    private fun schedule(base: Long) {
        if (pending) return
        pending = true
        val d = base + Random.nextLong(40, 40 + JITTER_MS)
        handler.postDelayed({
            pending = false
            runCatching { procesar(0) }
        }, d)
    }

    private fun procesar(intento: Int) {
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != PKG) return

        val s = Snapshot()
        collect(root, s)
        if (s.lines.none { it.contains("Solicitud de viaje", true) }) {
            lastSig = null
            return
        }

        val an = Parser.analyze(s.lines, prefs.config(), s.precioBoton)
        val sig = "${an.kmA10}|${an.kmB10}|${an.precioOf}"

        if (!an.listo) {
            if (intento < 1) { schedule(50); return }
            if (sig == lastSig) return
        }
        if (sig == lastSig) return
        lastSig = sig

        ejecutar(an, s)
    }

    private fun ejecutar(an: Analysis, s: Snapshot) {
        val cfg = prefs.config()
        var hecho = false
        var color = Color.parseColor("#616161")

        when (an.action) {
            Action.ACEPTAR -> {
                color = Color.parseColor("#1B8E3E")
                if (cfg.autoAceptar) hecho = s.acceptNode?.let { clickNode(it) } ?: clickAccept()
            }
            Action.OMITIR -> {
                if (cfg.autoOmitir) hecho = s.omitNode?.let { clickNode(it) } ?: clickText { Parser.esOmitir(it) }
            }
            Action.CONTRAOFERTA -> {
                color = Color.parseColor("#E65100")
                if (cfg.autoContra) an.clickPrice?.let { p ->
                    hecho = clickText { it.filter { c -> c.isDigit() } == p.toString() }
                }
            }
            Action.ERROR_DIR -> color = Color.parseColor("#B3261E")
            else -> {}
        }

        if (hecho) bloqueoHasta = SystemClock.elapsedRealtime() + BLOQUEO_MS

        logger.add(an, hecho, s.lines)
        showOverlay("${an.action}${if (hecho) " [AUTO]" else ""}\n${an.motivo}\n${an.detail}", color)
    }

    private fun nodeText(n: AccessibilityNodeInfo): String? {
        n.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        if (n.childCount == 0)
            n.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        return null
    }

    private fun collect(n: AccessibilityNodeInfo?, s: Snapshot, depth: Int = 0) {
        if (n == null || depth > 30 || s.completo) return
        nodeText(n)?.let { t ->
            s.lines.add(t)
            if (Parser.esAceptar(t)) {
                val p = Parser.moneyEn(t)
                if (p != null) { s.acceptNode = n; s.precioBoton = p }
                else if (s.acceptNode == null) s.acceptNode = n
            }
            if (s.omitNode == null && Parser.esOmitir(t)) s.omitNode = n
            if (s.acceptNode != null && s.lines.size >= 6 && Parser.km10(s.lines).size >= 2 &&
                (s.precioBoton != null || Parser.precio(s.lines) != null)
            ) s.completo = true
        }
        for (i in 0 until n.childCount) collect(n.getChild(i), s, depth + 1)
    }

    private fun clickAccept(): Boolean {
        for (h in listOf("accept", "btn_accept", "take", "primary", "confirm")) {
            rootInActiveWindow?.findAccessibilityNodeInfosByViewId("$PKG:id/$h")
                ?.firstOrNull()?.let { if (clickNode(it)) return true }
        }
        return clickText { Parser.esAceptar(it) }
    }

    private fun clickText(pred: (String) -> Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        return findNode(root, pred)?.let { clickNode(it) } ?: false
    }

    private fun findNode(n: AccessibilityNodeInfo?, pred: (String) -> Boolean, depth: Int = 0): AccessibilityNodeInfo? {
        if (n == null || depth > 30) return null
        nodeText(n)?.let { if (pred(it)) return n }
        for (i in 0 until n.childCount) findNode(n.getChild(i), pred, depth + 1)?.let { return it }
        return null
    }

    private fun clickNode(n: AccessibilityNodeInfo): Boolean {
        var cur: AccessibilityNodeInfo? = n
        var d = 0
        while (cur != null && d < 6) {
            if (cur.isClickable && cur.isEnabled &&
                cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            cur = cur.parent
            d++
        }
        val r = Rect()
        n.getBoundsInScreen(r)
        if (r.width() > 0 && r.height() > 0) return tap(r.centerX().toFloat(), r.centerY().toFloat())
        return false
    }

    private fun tap(x: Float, y: Float): Boolean {
        val p = Path().apply { moveTo(x, y) }
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, 50)).build()
        return dispatchGesture(g, null, null)
    }

    private fun showOverlay(text: String, color: Int) {
        handler.post {
            runCatching {
                val wm = getSystemService(WINDOW_SERVICE) as WindowManager
                overlay?.let { runCatching { wm.removeView(it) } }
                val tv = TextView(this).apply {
                    this.text = text
                    setTextColor(Color.WHITE)
                    setBackgroundColor(color)
                    setPadding(28, 20, 28, 20)
                    textSize = 13f
                }
                wm.addView(tv, WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT
                ).apply { gravity = Gravity.TOP; y = 180 })
                overlay = tv
                handler.postDelayed({ runCatching { wm.removeView(tv) } }, 3500)
            }
        }
    }
}
