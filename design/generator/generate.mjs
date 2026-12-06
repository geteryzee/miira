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
  if (!/^#[0-9a-fA-F]{6}$/.test(hex)) {
    throw new Error(`Warna harus format #RRGGBB: ${hex}`);
  }
  return `Color(0xFF${hex.slice(1).toUpperCase()})`;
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
  blocks.push("    object Typography {");
  for (const [key, value] of Object.entries(tokens.typography)) {
    blocks.push(
      `        val ${key} = TextStyle(` +
        `fontSize = ${value.size}.sp, ` +
        `lineHeight = ${value.lineHeight}.sp, ` +
        `fontWeight = FontWeight.W${value.weight})`,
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

  return `${HEADER_KOTLIN}
package com.eryzee.ruviia.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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

function renderCss() {
  const lines = [HEADER_CSS, ":root {", "  color-scheme: light dark;"];
  lines.push(renderCssVariables(tokens.colors.light));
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
  }
  lines.push("}");
  lines.push("");
  lines.push("@media (prefers-color-scheme: dark) {");
  lines.push("  :root {");
  lines.push(renderCssVariables(tokens.colors.dark).replace(/^/gm, "  "));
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
