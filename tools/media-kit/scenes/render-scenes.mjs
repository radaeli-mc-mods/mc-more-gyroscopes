import { createHash } from 'node:crypto';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { createRequire } from 'node:module';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { modelQuads, render, texture, toPng } from '../../../blockbench/_tools/render-scene.mjs';
import { findKitRoot } from '../shared.mjs';

const root = new URL('../../../', import.meta.url);
const assets = new URL('src/main/resources/assets/create_more_gyroscopes/', root);
const output = new URL('../.cache/scenes/', import.meta.url);
const requireKit = createRequire(path.join(findKitRoot(), 'package.json'));
const sharp = requireKit('sharp');
const { unzipSync } = requireKit('fflate');
const size = 1024;
const visibleSize = Math.round(size * 0.88);

// Floor mounts at rest, matching the offsets and shaft lengths in GyroscopePose.
// The inline gyroscope is installed horizontally to show both ends of its shaft.
const gyroscopes = [
  { id: 'gyroscope', rotor: 'flywheel', lift: 2, shaftLength: 8 },
  { id: 'gyroscope_slab', lift: -2, shaftLength: 4 },
  { id: 'inline_gyroscope', horizontal: true, shaftLength: 8, yaw: 234 },
  { id: 'mini_gyroscope', shaftLength: 6 },
  { id: 'electric_gyroscope', lift: 2, powered: true },
  { id: 'mini_battery_gyroscope', lift: 2, charged: true },
  { id: 'passive_gyroscope' },
];

const redstoneOff = { width: 1, height: 1, data: [86, 0, 1, 255] };
const ledGreen = { width: 1, height: 1, data: [107, 224, 107, 255] };

async function loadShaft() {
  const props = await readFile(new URL('gradle.properties', root), 'utf8');
  const configuredJar = props.match(/^create_jar\s*=\s*(.+)$/m)?.[1].trim();
  const jar = process.env.CREATE_JAR || (configuredJar && path.resolve(fileURLToPath(root), configuredJar));
  if (!jar) throw Error('Set create_jar in gradle.properties or set CREATE_JAR.');
  const modelFile = 'assets/create/models/block/shaft_half.json';
  const textureIds = ['create:block/axis', 'create:block/axis_top'];
  const textureFile = id => 'assets/' + id.replace(':', '/textures/') + '.png';
  const needed = [modelFile, ...textureIds.map(textureFile)];
  const archive = unzipSync(await readFile(jar), { filter: entry => needed.includes(entry.name) });
  for (const file of needed) {
    if (!archive[file]) throw Error('Create JAR is missing ' + file);
  }
  const textures = new Map();
  for (const id of textureIds) {
    const { data, info } = await sharp(archive[textureFile(id)]).ensureAlpha().raw()
      .toBuffer({ resolveWithObject: true });
    textures.set(id, { width: info.width, height: info.height, data });
  }
  const json = JSON.parse(Buffer.from(archive[modelFile]));
  return x => modelQuads({ json, x, lookup: id => {
    const image = textures.get(id);
    if (!image) throw Error('Missing Create shaft texture ' + id);
    return image;
  } });
}

function requiredTexture(id) {
  const image = texture(id);
  if (!image) throw Error('Missing model texture ' + id);
  return image;
}

function shaftQuads(shaft, horizontal, length) {
  if (horizontal) return [...shaft(0), ...shaft(180)];
  return shaft(-90).map(quad => ({
    ...quad,
    corners: quad.corners.map(([x, y, z]) => [x, y * length / 8, z]),
  }));
}

async function renderGyroscope({ id, rotor = 'rotor', lift = 0, shaftLength, horizontal = false, yaw, powered, charged }, shaft) {
  const item = JSON.parse(await readFile(new URL(`models/item/${id}.json`, assets), 'utf8'));
  const [pitch, guiYaw] = item.display?.gui?.rotation ?? [30, 225, 0];
  const x = horizontal ? 90 : 0;
  const part = (name, pose = {}) => modelQuads({ model: id + '/' + name, x, lookup: requiredTexture, ...pose });
  const quads = [...part('base'), ...part(rotor, { offset: [0, lift / 16, 0] })];
  if (shaftLength) {
    quads.push(...shaftQuads(shaft, horizontal, shaftLength),
      ...part('indicator', { lookup: () => redstoneOff }),
      ...part('indicator', { lookup: () => redstoneOff, yaw: 90 }));
  }
  if (powered) quads.push(...part('led', { lookup: () => ledGreen, glow: 1 }));
  if (charged) {
    const bar = JSON.parse(await readFile(new URL(`models/block/${id}/battery_segment.json`, assets), 'utf8'));
    // Full charge shows six green segments per face, as in PoweredGyroRenderer.
    for (let segment = 0; segment < 6; segment++) {
      const elements = bar.elements.map(element => ({
        ...element,
        from: [element.from[0] + 5 - segment, ...element.from.slice(1)],
        to: [element.to[0] + 5 - segment, ...element.to.slice(1)],
      }));
      for (const face of [0, 90, 180, 270]) {
        quads.push(...modelQuads({ json: { ...bar, elements }, yaw: face, lookup: () => ledGreen, glow: 1 }));
      }
    }
  }

  const raw = toPng(render(quads, { scale: 800, margin: 4, yaw: yaw ?? guiYaw, pitch }));
  const framed = await sharp(raw).trim({ background: '#00000000', threshold: 0 })
    .resize(visibleSize, visibleSize, { fit: 'inside', kernel: 'nearest' })
    .png().toBuffer({ resolveWithObject: true });
  const horizontalPadding = size - framed.info.width;
  const verticalPadding = size - framed.info.height;
  const left = Math.floor(horizontalPadding / 2);
  const top = Math.floor(verticalPadding / 2);
  const png = await sharp(framed.data).extend({
    left, right: horizontalPadding - left,
    top, bottom: verticalPadding - top,
    background: '#00000000',
  }).png().toBuffer();
  await writeFile(new URL(id + '.png', output), png);
  return { id, size, sha256: createHash('sha256').update(png).digest('hex') };
}

const shaft = await loadShaft();
await mkdir(output, { recursive: true });
const scenes = [];
for (const gyro of gyroscopes) scenes.push(await renderGyroscope(gyro, shaft));
await writeFile(new URL('gyroscopes.provenance.json', output), JSON.stringify({ scenes }, null, 2) + '\n');
console.log('Rendered ' + scenes.length + ' gyroscopes with their installed rotors.');
