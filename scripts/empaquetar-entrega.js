#!/usr/bin/env node
// Arma ExplorePuno_Equipo09.zip para la entrega (paso 1.18 del esqueleto).
//
// Uso, desde la raíz del repositorio:
//   node scripts/empaquetar-entrega.js
//   node scripts/empaquetar-entrega.js --apk ruta\al\app-debug.apk
//
// Solo empaqueta archivos que están en git (con `git archive`), así que nunca entran .env,
// node_modules, build/ ni local.properties: el .gitignore ya los excluye. Además revisa que no
// se haya subido por error ningún archivo con secretos y agrega el APK como ExplorePuno.apk.
// Requiere Git 2.35 o superior (por --add-file).
const { execFileSync } = require('node:child_process');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');

const NOMBRE = 'ExplorePuno_Equipo09';
const APK_POR_DEFECTO = path.join('app', 'app', 'build', 'outputs', 'apk', 'debug', 'app-debug.apk');

// Archivos que nunca deben ir en la entrega.
const PROHIBIDOS = [
  { patron: /(^|\/)\.env$/, motivo: 'tiene las claves de la base y de JWT' },
  { patron: /(^|\/)local\.properties$/, motivo: 'tiene rutas e IP de una PC' },
  { patron: /\.(jks|keystore|p12|pem|key)$/i, motivo: 'es una clave de firma o privada' },
  { patron: /(^|\/)node_modules\//, motivo: 'son dependencias que se instalan con npm install' },
  { patron: /(^|\/)build\//, motivo: 'es salida de compilación' },
];

function git(...args) {
  return execFileSync('git', args, { encoding: 'utf8' }).trim();
}

function leerOpcion(nombre) {
  const i = process.argv.indexOf(nombre);
  return i === -1 ? null : process.argv[i + 1];
}

function main() {
  const raiz = git('rev-parse', '--show-toplevel');
  process.chdir(raiz);

  const pendientes = git('status', '--porcelain');
  if (pendientes) {
    console.warn('Aviso: hay cambios sin confirmar (commit). El ZIP lleva solo lo confirmado:\n' + pendientes + '\n');
  }

  const archivos = git('ls-tree', '-r', '--name-only', 'HEAD').split('\n');
  const problemas = [];
  for (const archivo of archivos) {
    const prohibido = PROHIBIDOS.find((p) => p.patron.test(archivo));
    if (prohibido) problemas.push(`${archivo}: ${prohibido.motivo}`);
  }
  if (problemas.length) {
    console.error('No se arma el ZIP: estos archivos están en git y no deben entregarse.');
    console.error('Quítalos con "git rm --cached <archivo>", haz commit y vuelve a intentar:');
    for (const p of problemas) console.error('  - ' + p);
    process.exit(1);
  }

  for (const necesario of ['README.md', 'app/settings.gradle.kts', 'backend/package.json', 'backend/.env.example', 'backend/docs/openapi.yaml']) {
    if (!archivos.includes(necesario)) {
      console.error(`Falta ${necesario} en el repositorio.`);
      process.exit(1);
    }
  }

  const argumentos = ['archive', '--format=zip', `--prefix=${NOMBRE}/`, '-o', `${NOMBRE}.zip`];
  const rutaApk = leerOpcion('--apk') || APK_POR_DEFECTO;
  let temporal = null;
  if (fs.existsSync(rutaApk)) {
    temporal = fs.mkdtempSync(path.join(os.tmpdir(), 'explorepuno-'));
    const apk = path.join(temporal, 'ExplorePuno.apk');
    fs.copyFileSync(rutaApk, apk);
    argumentos.push(`--add-file=${apk}`);
  } else {
    console.warn(`Aviso: no se encontró el APK en ${rutaApk}. Genera el APK (Build > Generate APKs) o pasa --apk <ruta>.`);
  }
  argumentos.push('HEAD');

  try {
    execFileSync('git', argumentos, { stdio: 'inherit' });
  } finally {
    if (temporal) fs.rmSync(temporal, { recursive: true, force: true });
  }

  const tamano = (fs.statSync(`${NOMBRE}.zip`).size / (1024 * 1024)).toFixed(1);
  console.log(`Listo: ${path.join(raiz, NOMBRE + '.zip')} (${tamano} MB, ${archivos.length} archivos del repositorio${temporal ? ' + ExplorePuno.apk' : ''}).`);
  console.log(`Commit empaquetado: ${git('rev-parse', '--short', 'HEAD')}`);
}

main();
