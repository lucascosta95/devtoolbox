package dev.devtoolbox.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import dev.devtoolbox.core.ToolInput
import dev.devtoolbox.core.ToolRegistry
import dev.devtoolbox.core.update.Release
import dev.devtoolbox.ds.AccentColor
import dev.devtoolbox.ds.Palettes
import dev.devtoolbox.ds.ThemeChoice
import dev.devtoolbox.ds.customThemePresets
import dev.devtoolbox.ui.App
import dev.devtoolbox.ui.AppState
import dev.devtoolbox.ui.UpdateNotice
import dev.devtoolbox.ui.panels.MIN_IO_PANEL_HEIGHT
import dev.devtoolbox.ui.panels.PanelStore
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.EncodedImageFormat
import java.io.File

@OptIn(ExperimentalComposeUiApi::class)
fun main(args: Array<String>) {
    val outDir = File(args.getOrElse(0) { "build/screenshots" }).apply { mkdirs() }

    val shots = ToolRegistry.all.map { Shot(it.id, AppState(selectedId = it.id)) } + listOf(
        "tema-light" to AppState(theme = ThemeChoice.Preset(Palettes.NocturneLight)),
        "cnpj-light" to AppState(selectedId = "cnpj", theme = ThemeChoice.Preset(Palettes.NocturneLight)),
        "busca" to AppState(query = "enc"),
        "busca-validadores" to AppState(query = "valida", selectedId = "card"),
        "busca-unidades" to AppState(query = "units", selectedId = "time"),
        "img64-carregado" to AppState(
            selectedId = "img64",
            inputs = mapOf("img64" to dev.devtoolbox.core.ToolInput.Image(sampleImage())),
        ),
        "rodape" to AppState(query = "qr"),
        "img64-transparencia" to AppState(
            selectedId = "img64",
            inputs = mapOf("img64" to dev.devtoolbox.core.ToolInput.Image(sampleImage(alpha = true))),
        ),
        "busca-vazia" to AppState(query = "zzz"),
        "atualizacao-disponivel" to AppState(
            selectedId = "json",
            updateNotice = UpdateNotice.Available(
                Release(
                    tag = "v1.5.0",
                    url = "https://github.com/lucascosta95/devtoolbox/releases/tag/v1.5.0",
                ),
            ),
        ),
        "atualizacao-em-dia" to AppState(
            selectedId = "json",
            theme = ThemeChoice.Preset(Palettes.NocturneLight),
            updateNotice = UpdateNotice.UpToDate,
        ),
        "accent-teal" to AppState(selectedId = "card", accent = dev.devtoolbox.ds.AccentColor.Teal),
        "accent-amber-light" to AppState(
            selectedId = "regex",
            theme = ThemeChoice.Preset(Palettes.NocturneLight),
            accent = dev.devtoolbox.ds.AccentColor.Amber,
        ),
        "erro-json" to AppState(
            selectedId = "json",
            inputs = mapOf("json" to ToolInput.Text("""{"a": 1, "b" 2}""")),
        ),
        "erro-jwt" to AppState(
            selectedId = "jwt",
            inputs = mapOf("jwt" to ToolInput.Text("abc.def")),
        ),
        "erro-cron" to AppState(
            selectedId = "cron",
            inputs = mapOf("cron" to ToolInput.Text("0 9 L * *")),
        ),
        "erro-json-string" to AppState(
            selectedId = "json-string",
            inputs = mapOf("json-string" to ToolInput.Text("\"{\\\"a\\\" 1}\"")),
        ),
        "aparencia" to AppState(appearanceOpen = true),
        "aparencia-personalizado" to AppState(
            appearanceOpen = true,
            theme = ThemeChoice.Custom,
            customTheme = customThemePresets.first().theme,
        ),
        "tema-floresta" to AppState(selectedId = "jwt", theme = ThemeChoice.Preset(Palettes.Forest), accent = AccentColor.Teal),
        "tema-papel" to AppState(selectedId = "jwt", theme = ThemeChoice.Preset(Palettes.Paper), accent = AccentColor.Rose),
        "substring-por-linha" to AppState(
            selectedId = "substring",
            inputs = mapOf(
                "substring" to ToolInput.Slice("a cat\na dog\nfox", "-1", "-3", multiLine = true, reverse = true),
            ),
        ),
        "substring-vazio" to AppState(
            selectedId = "substring",
            inputs = mapOf(
                "substring" to ToolInput.Slice("DevToolbox", "4", "0"),
            ),
        ),
        "time-light" to AppState(
            selectedId = "time",
            theme = ThemeChoice.Preset(Palettes.NocturneLight),
        ),
        "erro-unidade" to AppState(
            selectedId = "time",
            inputs = mapOf("time" to ToolInput.Measure("1500 km", "ms")),
        ),
    ).map { (name, state) -> Shot(name, state) } + listOf(
        Shot(
            name = "painel-redimensionado",
            state = AppState(selectedId = "json"),
            panels = PanelStore().apply {
                block("json-io", 260.dp, MIN_IO_PANEL_HEIGHT).resizeTo(430.dp)
            },
        ),
        Shot(
            name = "divisor-fora-do-centro",
            state = AppState(selectedId = "base64"),
            panels = PanelStore().apply {
                block("base64-io", 260.dp, MIN_IO_PANEL_HEIGHT).splitTo(0.3f)
            },
        ),
        Shot(
            name = "coluna-alargada",
            state = AppState(selectedId = "json"),
            panels = PanelStore().apply { content.resizeTo(2_000.dp) },
        ),
        Shot(
            name = "jwt-divisor-e-altura",
            state = AppState(selectedId = "jwt"),
            panels = PanelStore().apply {
                block("jwt-decoded", 200.dp).apply {
                    resizeTo(300.dp)
                    splitTo(0.68f)
                }
            },
        ),
        Shot(
            name = "diff-redimensionado",
            state = AppState(selectedId = "diff"),
            panels = PanelStore().apply {
                block("diff-pair", 170.dp, minHeight = 120.dp).apply {
                    resizeTo(230.dp)
                    splitTo(0.38f)
                }
            },
        ),
        Shot(
            name = "img64-redimensionado",
            state = AppState(
                selectedId = "img64",
                inputs = mapOf("img64" to ToolInput.Image(sampleImage())),
            ),
            panels = PanelStore().apply {
                block(
                    key = "img64-header",
                    initialHeight = 220.dp,
                    minHeight = 160.dp,
                    initialSplit = 0.28f,
                    minPanelWidth = 168.dp,
                ).apply {
                    resizeTo(250.dp)
                    splitTo(0.38f)
                }
                block("img64-uri", 140.dp).resizeTo(210.dp)
            },
        ),
        Shot(
            name = "qr-redimensionado",
            state = AppState(selectedId = "qr"),
            panels = PanelStore().apply {
                content.resizeTo(900.dp)
                block(
                    key = "qr-qr",
                    initialHeight = 240.dp,
                    minHeight = 160.dp,
                    initialSplit = 0.36f,
                    minPanelWidth = 180.dp,
                ).apply {
                    resizeTo(320.dp)
                    splitTo(0.44f)
                }
            },
        ),
        Shot(
            name = "unidades-alargadas",
            state = AppState(selectedId = "data-size"),
            panels = PanelStore().apply {
                content.resizeTo(900.dp)
                autoBlock("data-size-group-0").resizeTo(160.dp)
            },
        ),
    )

    for (shot in shots) {
        val scene = ImageComposeScene(width = 1180, height = 740, density = Density(1f)) {
            App(initialState = shot.state, panels = shot.panels)
        }
        scene.render(0)
        val image = scene.render(600_000_000L)
        File(outDir, "${shot.name}.png").also { file ->
            image.encodeToData(EncodedImageFormat.PNG)?.bytes?.let(file::writeBytes)
            println("escrito: ${file.name}")
        }
        scene.close()
    }
}

private class Shot(val name: String, val state: AppState, val panels: PanelStore = PanelStore())

internal fun sampleImage(alpha: Boolean = false): dev.devtoolbox.core.ImageSelection {
    val image = java.awt.image.BufferedImage(320, 200, java.awt.image.BufferedImage.TYPE_INT_ARGB)
    val g = image.createGraphics()
    if (alpha) {
        g.color = java.awt.Color(0xD9, 0xA5, 0x44)
        g.fillOval(60, 20, 160, 160)
    } else {
        g.color = java.awt.Color(0x91, 0x84, 0xD9)
        g.fillRect(0, 0, 320, 200)
    }
    g.dispose()
    val bytes = java.io.ByteArrayOutputStream()
        .also { javax.imageio.ImageIO.write(image, "png", it) }
        .toByteArray()

    val result = dev.devtoolbox.core.util.ImageEncoder.encode("logo-devtoolbox.png", bytes)
    return dev.devtoolbox.core.ImageSelection.Loaded(
        (result as dev.devtoolbox.core.util.ImageEncodeResult.Ok).image,
    )
}
