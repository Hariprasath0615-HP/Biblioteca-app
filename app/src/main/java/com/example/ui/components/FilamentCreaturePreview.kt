package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.CreatureSpecies
import io.github.sceneview.SceneView
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size

/**
 * Real-time Filament PBR preview built from procedural 3D geometry.
 * This is a renderer proof-of-integration; final creature models will replace
 * these primitives as GLB assets are authored and optimized.
 */
@Composable
fun FilamentCreaturePreview(
    species: CreatureSpecies?,
    modifier: Modifier = Modifier
) {
    val body = species?.primaryColor ?: Color(0xFF8B72D8)
    val accent = species?.accentColor ?: Color(0xFFFFD36B)
    val belly = species?.secondaryColor ?: Color(0xFFE5C9FF)

    SceneView(
        modifier = modifier
            .fillMaxWidth()
            .height(238.dp)
    ) {
        // The neutral studio IBL and directional key light are supplied by SceneView.
        // Every lit node below uses Filament's metallic-roughness PBR material model.
        SphereNode(
            radius = 0.48f,
            color = body,
            metallic = 0.22f,
            roughness = 0.28f,
            position = Position(y = -0.04f)
        )
        SphereNode(
            radius = 0.27f,
            color = belly,
            metallic = 0.05f,
            roughness = 0.42f,
            position = Position(y = -0.19f, z = 0.34f)
        )
        SphereNode(
            radius = 0.36f,
            color = body,
            metallic = 0.18f,
            roughness = 0.24f,
            position = Position(y = 0.43f)
        )
        // Bright eyes with small glossy pupils.
        SphereNode(radius = 0.075f, color = Color.White, roughness = 0.12f, position = Position(x = -0.145f, y = 0.48f, z = 0.305f))
        SphereNode(radius = 0.075f, color = Color.White, roughness = 0.12f, position = Position(x = 0.145f, y = 0.48f, z = 0.305f))
        SphereNode(radius = 0.035f, color = Color(0xFF28213B), metallic = 0.08f, roughness = 0.12f, position = Position(x = -0.145f, y = 0.48f, z = 0.365f))
        SphereNode(radius = 0.035f, color = Color(0xFF28213B), metallic = 0.08f, roughness = 0.12f, position = Position(x = 0.145f, y = 0.48f, z = 0.365f))
        // Crystal horns and a polished elemental crown.
        ConeNode(radius = 0.12f, height = 0.28f, color = accent, metallic = 0.72f, roughness = 0.18f, position = Position(x = -0.22f, y = 0.77f))
        ConeNode(radius = 0.12f, height = 0.28f, color = accent, metallic = 0.72f, roughness = 0.18f, position = Position(x = 0.22f, y = 0.77f))
        TorusNode(
            majorRadius = 0.53f,
            minorRadius = 0.035f,
            color = accent,
            metallic = 0.92f,
            roughness = 0.16f,
            center = Position(y = 0.94f),
            rotation = Rotation(x = 72f, y = 0f, z = 18f)
        )
        // Reflective floor catches the studio environment; it is not a planar mirror pass.
        PlaneNode(
            size = Size(x = 3.4f, y = 0f, z = 2.6f),
            color = Color(0xFF403653),
            metallic = 0.42f,
            roughness = 0.24f,
            position = Position(y = -0.64f)
        )
    }
}
