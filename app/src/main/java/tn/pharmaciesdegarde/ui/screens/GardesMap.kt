package tn.pharmaciesdegarde.ui.screens

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import java.time.LocalDateTime
import org.json.JSONArray
import org.json.JSONObject
import tn.pharmaciesdegarde.data.remote.GardeDto
import tn.pharmaciesdegarde.viewmodel.UserLocation
import tn.pharmaciesdegarde.R

private class GardesMapBridge(private val onClick: (Long) -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    // Le pont JS tourne sur un autre thread : la navigation doit se faire sur le thread principal
    @JavascriptInterface
    fun onMarkerClick(id: Long) {
        main.post { onClick(id) }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun GardesMap(
    gardes: List<GardeDto>,
    now: LocalDateTime,
    onPharmacieClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    userLocation: UserLocation? = null,
    focusIds: Set<Long>? = null
) {
    val latestClick by rememberUpdatedState(onPharmacieClick)
    var pageReady by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    val textes = JSONObject().apply {
        listOf(
            "garde" to R.string.legende_garde, "confirmee" to R.string.legende_confirmee,
            "fermee" to R.string.legende_fermee, "tard" to R.string.legende_tard,
            "vous" to R.string.legende_vous, "ici" to R.string.vous_ici, "fiche" to R.string.voir_fiche,
            "DE_GARDE" to R.string.statut_de_garde,
            "CONFIRMEE_PHARMACIE" to R.string.statut_confirme_pharmacie,
            "CONFIRMEE_OUVERTE" to R.string.statut_confirmee_ouverte,
            "SIGNALEE_FERMEE" to R.string.statut_signalee_fermee,
            "CONFIRMEE_FERMEE" to R.string.statut_confirmee_fermee,
            "NON_CONFIRMEE" to R.string.statut_non_confirmee,
            "A_VERIFIER" to R.string.statut_a_verifier
        ).forEach { (cle, id) -> put(cle, stringResource(id)) }
    }.toString()
    // Une pharmacie = un marqueur (vert si au moins une de ses gardes est en cours).
    // Le JSON sert de clé : la carte ne se recentre que si son contenu change vraiment.
    val json = remember(gardes, now, userLocation, focusIds,textes) {        val points = JSONArray()
        gardes.groupBy { it.pharmacie.id }.forEach { (_, list) ->
            val p = list.first().pharmacie
            val lat = p.latitude?.toDouble()
            val lng = p.longitude?.toDouble()
            if (lat == null || lng == null || !lat.isFinite() || !lng.isFinite()) return@forEach
            if (lat == 0.0 && lng == 0.0) return@forEach
            points.put(JSONObject().apply {
                put("id", p.id)
                put("nom", p.nom)
                put("statut", p.statut)
                put("aVerifier", p.verificationRequise)
                put("lat", lat)
                put("lng", lng)
                put("ongoing", list.any { it.isOngoing(now) })
                put("focus", focusIds == null || p.id in focusIds)   // <- ici
                if (userLocation != null) {
                    put("km", haversineKm(userLocation.lat, userLocation.lng, lat, lng))
                }
            })
        }
        JSONObject().apply {
            put("points", points)
            put("textes", JSONObject(textes))
            if (userLocation != null) {
                put("user", JSONObject().put("lat", userLocation.lat).put("lng", userLocation.lng))
            }
        }.toString()
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.javaScriptEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        view?.evaluateJavascript("fixSize()", null)
                        pageReady = true
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                        Log.d("GardesMap", "JS : ${m.message()} (ligne ${m.lineNumber()})")
                        return true
                    }
                }
                addJavascriptInterface(GardesMapBridge { latestClick(it) }, "Android")
                // la carte est dans une LazyColumn : on évite que le scroll vole le glissement
                setOnTouchListener { v, _ ->
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                    false
                }
                runCatching {
                    ctx.assets.open("map_gardes.html").bufferedReader().use { it.readText() }
                }.onSuccess { html ->
                    loadDataWithBaseURL("https://pharmacies-de-garde.local/", html, "text/html", "utf-8", null)
                }.onFailure {
                    Log.e("GardesMap", "map_gardes.html introuvable dans assets", it)
                }
                webView = this
            }
        },
        onRelease = {
            webView = null
            pageReady = false
            it.destroy()
        }
    )

    LaunchedEffect(json, pageReady, webView) {
        val wv = webView
        if (pageReady && wv != null) {
            wv.evaluateJavascript("fixSize(); setData($json)", null)        }
    }
}