package com.autopoke.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.*
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var overlayPanel: ConstraintLayout
    private lateinit var tvTotal: TextView
    private lateinit var tvSelected: TextView
    private lateinit var tvPoked: TextView
    private lateinit var tvStatus: TextView
    private lateinit var btnTogglePanel: View
    private lateinit var btnLoad: View
    private lateinit var btnSelectAll: View
    private lateinit var btnClear: View
    private lateinit var btnPoke: View
    private lateinit var btnLogout: View

    private val handler = Handler(Looper.getMainLooper())
    private var pokedTotal = 0
    private var isPanelVisible = true
    private var isLoggedIn = false
    private var isOnPokesPage = false

    companion object {
        const val FB_LOGIN_URL  = "https://www.facebook.com/login"
        const val FB_POKES_URL  = "https://www.facebook.com/pokes"
        const val FB_HOME_URL   = "https://www.facebook.com"
    }

    private val POKE_JS = """
(function () {
  if (window.__pokeSelectableLoaded) return;
  window.__pokeSelectableLoaded = true;

  const SELECTED = new Set();
  const ALL = new Set();

  function injectCheckboxes() {
    const buttons = Array.from(
      document.querySelectorAll('div[role="button"]')
    ).filter(function(btn) {
      const t = (btn.innerText || '').toLowerCase().trim();
      return t === 'poke' || t === 'poke back';
    });

    buttons.forEach(function(btn) {
      if (btn.dataset.checkboxAdded) return;
      btn.dataset.checkboxAdded = 'true';

      const checkbox = document.createElement('input');
      checkbox.type = 'checkbox';
      checkbox.style.cssText = 'width:22px;height:22px;margin-right:10px;cursor:pointer;accent-color:#1D4ED8;flex-shrink:0;';

      checkbox.addEventListener('change', function() {
        if (checkbox.checked) { SELECTED.add(btn); }
        else { SELECTED.delete(btn); }
        Android.onCountsChanged(ALL.size, SELECTED.size);
      });

      const wrapper = document.createElement('div');
      wrapper.style.cssText = 'display:flex;align-items:center;margin:4px 0;';

      btn.parentNode.insertBefore(wrapper, btn);
      wrapper.appendChild(checkbox);
      wrapper.appendChild(btn);

      btn.__checkbox = checkbox;
      ALL.add(btn);
    });

    Android.onCountsChanged(ALL.size, SELECTED.size);
  }

  window.pokeSelected = function () {
    const count = SELECTED.size;
    const toClick = Array.from(SELECTED);
    toClick.forEach(function(btn, index) {
      setTimeout(function() {
        btn.click();
        SELECTED.delete(btn);
        if (btn.__checkbox) btn.__checkbox.checked = false;
        Android.onCountsChanged(ALL.size, SELECTED.size);
      }, index * (700 + Math.random() * 500));
    });
    return count;
  };

  window.selectAllPokes = function () {
    ALL.forEach(function(btn) {
      btn.__checkbox.checked = true;
      SELECTED.add(btn);
    });
    Android.onCountsChanged(ALL.size, SELECTED.size);
    return SELECTED.size;
  };

  window.deselectAllPokes = function () {
    ALL.forEach(function(btn) { btn.__checkbox.checked = false; });
    SELECTED.clear();
    Android.onCountsChanged(ALL.size, SELECTED.size);
    return 0;
  };

  let runs = 0;
  const interval = setInterval(function() {
    injectCheckboxes();
    window.scrollBy(0, 400);
    runs++;
    if (runs > 10) clearInterval(interval);
  }, 1500);
})();
"""

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView        = findViewById(R.id.webView)
        overlayPanel   = findViewById(R.id.overlayPanel)
        tvTotal        = findViewById(R.id.tvTotal)
        tvSelected     = findViewById(R.id.tvSelected)
        tvPoked        = findViewById(R.id.tvPoked)
        tvStatus       = findViewById(R.id.tvStatus)
        btnTogglePanel = findViewById(R.id.btnTogglePanel)
        btnLoad        = findViewById(R.id.btnLoad)
        btnSelectAll   = findViewById(R.id.btnSelectAll)
        btnClear       = findViewById(R.id.btnClear)
        btnPoke        = findViewById(R.id.btnPoke)
        btnLogout      = findViewById(R.id.btnLogout)

        setupWebView()
        setupButtons()

        // Start: load Facebook — if already logged in cookies will auto-login
        webView.loadUrl(FB_HOME_URL)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        // Enable persistent cookie storage
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            // Use a real mobile Chrome UA so Facebook loads properly
            userAgentString = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.6099.144 Mobile Safari/537.36"
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }

        webView.addJavascriptInterface(JsBridge(), "Android")

        webView.webViewClient = object : WebViewClient() {

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (url == null) return

                val cleanUrl = url.lowercase()

                when {
                    // ── Still on login page → show login state ──
                    cleanUrl.contains("login") || cleanUrl.contains("checkpoint") -> {
                        isLoggedIn = false
                        isOnPokesPage = false
                        updateUiForState()
                    }

                    // ── Landed on pokes page → auto-inject ──
                    cleanUrl.contains("/pokes") -> {
                        isLoggedIn = true
                        isOnPokesPage = true
                        updateUiForState()
                        // Small delay so page content renders first
                        handler.postDelayed({
                            webView.evaluateJavascript(POKE_JS, null)
                        }, 800)
                    }

                    // ── Logged in but on another FB page → go to pokes ──
                    cleanUrl.contains("facebook.com") &&
                    !cleanUrl.contains("login") -> {
                        isLoggedIn = true
                        isOnPokesPage = false
                        updateUiForState()
                        // Redirect to pokes page automatically
                        handler.postDelayed({
                            view?.loadUrl(FB_POKES_URL)
                        }, 500)
                    }
                }
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                // Keep all navigation inside WebView
                return false
            }
        }
    }

    private fun updateUiForState() {
        runOnUiThread {
            when {
                !isLoggedIn -> {
                    // Login screen showing — hide control panel
                    overlayPanel.visibility = View.GONE
                    btnTogglePanel.visibility = View.GONE
                    tvStatus.text = "🔐 Login karein"
                }
                isLoggedIn && !isOnPokesPage -> {
                    overlayPanel.visibility = View.GONE
                    btnTogglePanel.visibility = View.GONE
                    tvStatus.text = "⏳ Pokes page load ho raha hai..."
                }
                isLoggedIn && isOnPokesPage -> {
                    overlayPanel.visibility = View.VISIBLE
                    btnTogglePanel.visibility = View.VISIBLE
                    tvStatus.text = "✅ Pokes page ready"
                    isPanelVisible = true
                }
            }
        }
    }

    private fun setupButtons() {
        // Toggle overlay panel show/hide
        btnTogglePanel.setOnClickListener {
            isPanelVisible = !isPanelVisible
            overlayPanel.visibility = if (isPanelVisible) View.VISIBLE else View.GONE
        }

        // Load / Re-inject poke JS
        btnLoad.setOnClickListener {
            // Reset state so JS re-injects fresh
            webView.evaluateJavascript("window.__pokeSelectableLoaded = false;", null)
            handler.postDelayed({
                webView.evaluateJavascript(POKE_JS, null)
            }, 200)
        }

        // Select All
        btnSelectAll.setOnClickListener {
            webView.evaluateJavascript("window.selectAllPokes && window.selectAllPokes();", null)
        }

        // Clear selection
        btnClear.setOnClickListener {
            webView.evaluateJavascript("window.deselectAllPokes && window.deselectAllPokes();", null)
        }

        // Poke selected
        btnPoke.setOnClickListener {
            webView.evaluateJavascript("window.pokeSelected && window.pokeSelected();") { result ->
                val count = result?.trim()?.toIntOrNull() ?: 0
                if (count > 0) {
                    pokedTotal += count
                    runOnUiThread { tvPoked.text = pokedTotal.toString() }
                }
            }
        }

        // Logout — clear cookies and reload login page
        btnLogout.setOnClickListener {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            webView.clearCache(true)
            webView.clearHistory()
            pokedTotal = 0
            isLoggedIn = false
            isOnPokesPage = false
            runOnUiThread {
                tvTotal.text = "0"
                tvSelected.text = "0"
                tvPoked.text = "0"
                overlayPanel.visibility = View.GONE
                btnTogglePanel.visibility = View.GONE
            }
            webView.loadUrl(FB_LOGIN_URL)
        }
    }

    inner class JsBridge {
        @JavascriptInterface
        fun onCountsChanged(total: Int, selected: Int) {
            handler.post {
                tvTotal.text = total.toString()
                tvSelected.text = selected.toString()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack()
        else super.onBackPressed()
    }
}
