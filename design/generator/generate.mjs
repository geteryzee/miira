#!/usr/bin/env node
// Generator design token ruviia.
//
// Sumber kebenaran: design/tokens.json
// Hasil:
//   - android/src/main/kotlin/com/eryzee/ruviia/theme/Tokens.kt
//   - web/src/styles/tokens.css
//
// Pemakaian:
//   node design/generator/generate.mjs          tulis hasil
//   node design/generator/generate.mjs --check  gagal (exit 1) bila hasil tidak sinkron
//
// Tanpa dependency. File hasil tidak boleh diedit manual.

import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "../..");
const tokensPath = join(root, "design/tokens.json");
const kotlinPath = join(root, "android/src/main/kotlin/com/eryzee/ruviia/theme/Tokens.kt");
const cssPath = join(root, "web/src/styles/tokens.css");

const HEADER_KOTLIN =
  "// AUTO-GENERATED oleh design/generator/generate.mjs dari design/tokens.json.\n" +
  "// Jangan diedit manual. Jalankan: node design/generator/generate.mjs\n";

const HEADER_CSS =
  "/* AUTO-GENERATED oleh design/generator/generate.mjs dari design/tokens.json. */\n" +
  "/* Jangan diedit manual. Jalankan: node design/generator/generate.mjs */\n";

const tokens = JSON.parse(readFileSync(tokensPath, "utf8"));

/** Nama token camelCase -> nama CSS kebab-case. */
function kebab(name) {
  return name.replace(/[A-Z]/g, (m) => `-${m.toLowerCase()}`);
}

function composeColor(hex) {
  if (!/^#(?:[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$/.test(hex)) {
    throw new Error(`Warna harus format #RRGGBB atau #RRGGBBAA: ${hex}`);
  }
  const value = hex.slice(1).toUpperCase();
  return value.length === 6
    ? `Color(0xFF${value})`
    : `Color(0x${value.slice(6)}${value.slice(0, 6)})`;
}

function composeColorFromRgba(rgba) {
  const m = rgba.match(/rgba\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*\)/);
  if (!m) {
    throw new Error(`Warna rgba tidak valid: ${rgba}`);
  }
  return `Color(red = ${m[1]}/255f, green = ${m[2]}/255f, blue = ${m[3]}/255f, alpha = ${m[4]}f)`;
}

function renderColorsBlock(name, colors) {
  const lines = [`        object ${name} {`];
  for (const [key, value] of Object.entries(colors)) {
    lines.push(`            val ${key} = ${composeColor(value)}`);
  }
  lines.push("        }");
  return lines.join("\n");
}

function renderKotlin() {
  const blocks = [];

  blocks.push("    object Colors {");
  blocks.push(renderColorsBlock("Light", tokens.colors.light));
  blocks.push(renderColorsBlock("Dark", tokens.colors.dark));
  blocks.push("    }");

  blocks.push("");
  blocks.push("    object FontFamilies {");
  for (const [name, font] of Object.entries(tokens.fonts)) {
    blocks.push(`        val ${name} = FontFamily(`);
    const definitions = font.variable
      ? font.weights.map((weight) =>
        `            Font(R.font.${font.resource}, FontWeight.W${weight}, ` +
        `variationSettings = FontVariation.Settings(weight(${weight})))`,
      )
      : Object.entries(font.staticResources).map(([weight, resource]) =>
        `            Font(R.font.${resource}, FontWeight.W${weight})`,
      );
    blocks.push(definitions.join(",\n"));
    blocks.push("        )");
  }
  blocks.push("    }");

  blocks.push("");
  blocks.push("    object Typography {");
  for (const [key, value] of Object.entries(tokens.typography)) {
    const tracking = Number.isInteger(value.tracking)
      ? `${value.tracking}.0f`
      : `${value.tracking}f`;
    blocks.push(
      `        val ${key} = TextStyle(` +
        `fontSize = ${value.size}.sp, ` +
        `lineHeight = ${value.lineHeight}.sp, ` +
        `fontWeight = FontWeight.W${value.weight}, ` +
        `fontFamily = FontFamilies.${value.family}, ` +
        `letterSpacing = ${tracking}.em)`,
    );
  }
  blocks.push("    }");

  blocks.push("");
  blocks.push("    object Spacing {");
  for (const [key, value] of Object.entries(tokens.spacing)) {
    blocks.push(`        val ${key} = ${value}.dp`);
  }
  blocks.push("    }");

  blocks.push("");
  blocks.push("    object Radius {");
  for (const [key, value] of Object.entries(tokens.radius)) {
    blocks.push(`        val ${key} = ${value}.dp`);
  }
  blocks.push("    }");

  blocks.push("");
  blocks.push("    object Elevation {");
  for (const [key, value] of Object.entries(tokens.elevation)) {
    blocks.push(`        val ${key} = ${value}.dp`);
  }
  blocks.push("    }");

  blocks.push("");
  blocks.push("    object Shadow {");
  blocks.push("        object Light {");
  for (const [key, layers] of Object.entries(tokens.shadow.light)) {
    blocks.push(`            val ${key} = listOf(`);
    for (const layer of layers) {
      blocks.push(
        `                ShadowLayer(${layer.inset}, ${layer.x}.dp, ${layer.y}.dp, ` +
          `${layer.blur}.dp, ${layer.spread}.dp, ${composeColorFromRgba(layer.color)}),`,
      );
    }
    blocks.push("            )");
  }
  blocks.push("        }");
  blocks.push("        object Dark {");
  for (const [key, layers] of Object.entries(tokens.shadow.dark)) {
    blocks.push(`            val ${key} = listOf(`);
    for (const layer of layers) {
      blocks.push(
        `                ShadowLayer(${layer.inset}, ${layer.x}.dp, ${layer.y}.dp, ` +
          `${layer.blur}.dp, ${layer.spread}.dp, ${composeColorFromRgba(layer.color)}),`,
      );
    }
    blocks.push("            )");
  }
  blocks.push("        }");
  blocks.push("    }");

  blocks.push("");
  blocks.push("    object Interaction {");
  for (const [key, value] of Object.entries(tokens.interaction)) {
    blocks.push(`        val ${key} = ${value}.dp`);
  }
  blocks.push("    }");

  blocks.push("");
  blocks.push("    data class EasingCurve(val x1: Float, val y1: Float, val x2: Float, val y2: Float)");
  blocks.push("");
  blocks.push("    object Motion {");
  for (const [key, value] of Object.entries(tokens.motion.durations)) {
    blocks.push(`        const val ${key}Millis = ${value}`);
  }
  for (const [key, values] of Object.entries(tokens.motion.easing)) {
    blocks.push(`        val ${key} = EasingCurve(${values.map((value) => `${value}f`).join(", ")})`);
  }
  for (const [key, value] of Object.entries(tokens.motion.distances)) {
    blocks.push(`        val ${key} = ${value}.dp`);
  }
  blocks.push("    }");

  return `${HEADER_KOTLIN}

package com.eryzee.ruviia.theme

import com.eryzee.ruviia.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation.weight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Tokens {
${blocks.join("\n")}
}
`;
}

function renderCssVariables(colors) {
  const lines = [];
  for (const [key, value] of Object.entries(colors)) {
    lines.push(`  --color-${kebab(key)}: ${value};`);
  }
  return lines.join("\n");
}

function numCss(v) {
  return v === 0 ? "0" : `${v}px`;
}

function renderCssShadowLayer(layer) {
  const parts = [];
  if (layer.inset) parts.push("inset");
  parts.push(numCss(layer.x), numCss(layer.y), numCss(layer.blur));
  if (layer.spread !== 0) parts.push(numCss(layer.spread));
  parts.push(layer.color);
  return parts.join(" ");
}

function renderCssShadowVariables(shadows) {
  return Object.entries(shadows)
    .map(([key, layers]) => `  --shadow-${kebab(key)}: ${layers.map(renderCssShadowLayer).join(", ")};`)
    .join("\n");
}

function renderCss() {
  const lines = [HEADER_CSS, ":root {", "  color-scheme: light dark;"];
  lines.push(renderCssVariables(tokens.colors.light));
  for (const [key, value] of Object.entries(tokens.fonts)) {
    lines.push(`  --font-family-${kebab(key)}: ${value.css};`);
  }
  for (const [key, value] of Object.entries(tokens.spacing)) {
    lines.push(`  --space-${kebab(key)}: ${value}px;`);
  }
  for (const [key, value] of Object.entries(tokens.radius)) {
    lines.push(`  --radius-${kebab(key)}: ${value}px;`);
  }
  for (const [key, value] of Object.entries(tokens.elevation)) {
    lines.push(`  --elevation-${kebab(key)}: ${value};`);
  }
  for (const [key, value] of Object.entries(tokens.typography)) {
    lines.push(`  --font-${kebab(key)}-size: ${value.size}px;`);
    lines.push(`  --font-${kebab(key)}-line-height: ${value.lineHeight}px;`);
    lines.push(`  --font-${kebab(key)}-weight: ${value.weight};`);
    lines.push(`  --font-${kebab(key)}-family: var(--font-family-${kebab(value.family)});`);
    lines.push(`  --font-${kebab(key)}-tracking: ${value.tracking}em;`);
  }
  for (const [key, value] of Object.entries(tokens.interaction)) {
    lines.push(`  --size-${kebab(key)}: ${value}px;`);
  }
  for (const [key, value] of Object.entries(tokens.motion.durations)) {
    lines.push(`  --duration-${kebab(key)}: ${value}ms;`);
  }
  for (const [key, values] of Object.entries(tokens.motion.easing)) {
    lines.push(`  --ease-${kebab(key)}: cubic-bezier(${values.join(", ")});`);
  }
  for (const [key, value] of Object.entries(tokens.motion.distances)) {
    lines.push(`  --motion-${kebab(key)}: ${value}px;`);
  }
  lines.push(renderCssShadowVariables(tokens.shadow.light));
  lines.push("}");
  lines.push("");
  lines.push("@media (prefers-color-scheme: dark) {");
  lines.push("  :root {");
  lines.push(renderCssVariables(tokens.colors.dark).replace(/^/gm, "  "));
  lines.push(renderCssShadowVariables(tokens.shadow.dark).replace(/^/gm, "  "));
  lines.push("  }");
  lines.push("}");
  lines.push("");
  return lines.join("\n");
}

const outputs = [
  { path: kotlinPath, content: renderKotlin() },
  { path: cssPath, content: renderCss() },
];

const check = process.argv.includes("--check");
let failed = false;

for (const output of outputs) {
  const relative = output.path.slice(root.length + 1);
  let current = null;
  try {
    current = readFileSync(output.path, "utf8");
  } catch {
    current = null;
  }

  if (check) {
    if (current !== output.content) {
      console.error(`Tidak sinkron: ${relative}`);
      failed = true;
    } else {
      console.log(`Sinkron: ${relative}`);
    }
  } else {
    mkdirSync(dirname(output.path), { recursive: true });
    writeFileSync(output.path, output.content);
    console.log(`Ditulis: ${relative}`);
  }
}

if (check && failed) {
  console.error("Jalankan: node design/generator/generate.mjs");
  process.exit(1);
}
