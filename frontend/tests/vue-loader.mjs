// Test-only SFC/TypeScript loader, using the project's existing compiler dependencies.
import { readFile } from "node:fs/promises";
import { existsSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { parse, compileScript } from "@vue/compiler-sfc";
import ts from "typescript";
export async function resolve(specifier, context, nextResolve) {
  if (specifier.startsWith(".") && context.parentURL?.startsWith("file:")) {
    const url = new URL(specifier, context.parentURL);
    if (!/\.[a-z]+$/i.test(url.pathname) && existsSync(fileURLToPath(url) + ".ts"))
      return nextResolve(specifier + ".ts", context);
  }
  return nextResolve(specifier, context);
}
export async function load(url, context, nextLoad) {
  if (url.endsWith(".vue") || url.endsWith(".ts")) {
    let source = await readFile(new URL(url), "utf8");
    if (url.endsWith(".vue")) {
      const { descriptor } = parse(source, { filename: fileURLToPath(url) });
      source = compileScript(descriptor, { id: url, inlineTemplate: true }).content;
    }
    return { format: "module", shortCircuit: true, source: ts.transpileModule(source, {
      compilerOptions: { target: ts.ScriptTarget.ES2022, module: ts.ModuleKind.ESNext }
    }).outputText };
  }
  return nextLoad(url, context);
}
