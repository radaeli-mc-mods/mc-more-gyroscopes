import path from 'node:path';
import { pathToFileURL, fileURLToPath } from 'node:url';

const workspaceKit = fileURLToPath(new URL('../../../media-kit/', import.meta.url));
const kitRoot = process.env.MEDIA_KIT_HOME ? path.resolve(process.env.MEDIA_KIT_HOME) : workspaceKit;
const localPath = name => fileURLToPath(new URL(name, import.meta.url));
const command = process.argv[2];

try {
  if (command === 'prepare-assets') {
    const { prepare } = await import('./prepare-assets.mjs');
    await prepare(kitRoot);
  } else if (!command || command === 'help' || command === '--help') {
    console.log(`Create Aeronautics: More Gyroscopes media kit (Node.js 22+)

  node tools/media-kit/cli.mjs prepare-assets
  node tools/media-kit/cli.mjs render --all
  node tools/media-kit/cli.mjs render --section title

Uses ../media-kit by default. Set MEDIA_KIT_HOME to use another installation.
See tools/media-kit/README.md for setup and output paths.`);
  } else {
    if (!process.argv.includes('--manifest')) process.argv.push('--manifest', localPath('manifests/mod.json'));
    if (!process.argv.includes('--theme')) process.argv.push('--theme', localPath('themes/blueprint'));
    await import(pathToFileURL(path.join(kitRoot, 'cli.mjs')).href);
  }
} catch (error) {
  console.error(`Media kit (${kitRoot}): ${error.message}`);
  process.exitCode = 1;
}
