package dev.kevin.kevblast

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId

/**
 * Le jeu sur Android. Les étiquettes de test sont exposées comme identifiants de ressource : le parcours
 * instrumenté (UI Automator) touche les éléments comme un doigt, sans dépendre de l'attente de Compose.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AndroidApp() {
    Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) { App() }
}
