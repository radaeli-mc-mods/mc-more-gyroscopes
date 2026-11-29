import { access, mkdir, readFile, writeFile } from 'node:fs/promises';
import { createRequire } from 'node:module';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { modelQuads, render, texture, toPng } from '../../blockbench/_tools/render-scene.mjs';

const root = new URL('../../', import.meta.url);
const gallery = fileURLToPath(new URL('../../docs/gallery/renders/', import.meta.url));
const assets = fileURLToPath(new URL('assets/', import.meta.url));
const shaftFiles = {
  'models/block/shaft_half.json': new URL('reference/create-models/shaft_half.json', root),
  'textures/block/axis.png': new URL('reference/create-textures/axis.png', root),
  'textures/block/axis_top.png': new URL('reference/create-textures/axis_top.png', root),
};
const variants = [
  { id: 'gyroscope', rotor: 'flywheel', lift: 2, shaftLength: 8, pitch: 35 },
  { id: 'gyroscope_slab', lift: -2, shaftLength: 4, pitch: 35 },
  { id: 'inline_gyroscope', horizontal: true, pitch: 32, yaw: 234 },
  { id: 'mini_gyroscope', lift: -2, shaftLength: 4, pitch: 35 },
];

const redstoneOff = { width: 1, height: 1, data: [86, 0, 1, 255] };

function requiredTexture(id) {
  const image = texture(id);
  if (!image) throw Error(`Missing model texture ${id}`);
  return image;
}

async function loadShaft(requireKit) {
  try {
    await Promise.all(Object.values(shaftFiles).map(file => access(file)));
  } catch (error) {
    if (error.code !== 'ENOENT') throw error;
    const { unzipSync } = requireKit('fflate');
    const props = await readFile(new URL('gradle.properties', root), 'utf8');
    const configuredJar = props.match(/^create_jar\s*=\s*(.+)$/m)?.[1].trim();
    const jar = process.env.CREATE_JAR || (configuredJar && path.resolve(fileURLToPath(root), configuredJar));
    if (!jar) throw Error('Set CREATE_JAR to your local Create JAR to prepare the shaft images.');
    const bytes = await readFile(jar).catch(error => {
      if (error.code !== 'ENOENT') throw error;
      throw Error(`Create JAR not found at ${jar}. Set CREATE_JAR to its local path.`);
    });
    const prefix = 'assets/create/';
    const entries = Object.keys(shaftFiles).map(name => `${prefix}${name}`);
    const archive = unzipSync(bytes, { filter: entry => entries.includes(entry.name) });
    for (const entry of entries) {
      if (!archive[entry]) throw Error(`Create JAR is missing ${entry}`);
    }
    for (const [name, file] of Object.entries(shaftFiles)) {
      await mkdir(new URL('.', file), { recursive: true });
      await writeFile(file, archive[`${prefix}${name}`], { flag: 'wx' }).catch(error => {
        if (error.code !== 'EEXIST') throw error;
      });
    }
  }
  return JSON.parse(await readFile(shaftFiles['models/block/shaft_half.json'], 'utf8'));
}

function shaftQuads(json, horizontal, length) {
  const half = x => modelQuads({ json, x, lookup: requiredTexture });
  if (horizontal) return [...half(0), ...half(180)];
  return half(-90).map(quad => ({
    ...quad,
    corners: quad.corners.map(([x, y, z]) => [x, y * length / 8, z]),
  }));
}

function renderGyroscope({ id, rotor = 'rotor', lift = 0, shaftLength, horizontal = false, pitch, yaw = 225 }, shaft) {
  const x = horizontal ? 90 : 0;
  const part = (name, pose = {}) => modelQuads({ model: `${id}/${name}`, x, lookup: requiredTexture, ...pose });
  const quads = [
    ...part('base'),
    ...part(rotor, { offset: [0, lift / 16, 0] }),
    ...shaftQuads(shaft, horizontal, shaftLength),
    ...part('indicator', { lookup: () => redstoneOff }),
    ...part('indicator', { lookup: () => redstoneOff, yaw: 90 }),
  ];
  return toPng(render(quads, { scale: 320, margin: 12, yaw, pitch }));
}

const svg = (width, height, content) => Buffer.from(
  `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}" viewBox="0 0 ${width} ${height}">${content}</svg>`,
);

const emblem = svg(520, 520, `
  <defs>
    <radialGradient id="light"><stop stop-color="#4794ba"/><stop offset="1" stop-color="#17466d"/></radialGradient>
    <pattern id="grid" width="40" height="40" patternUnits="userSpaceOnUse">
      <path d="M40 0H0V40" fill="none" stroke="#b8dce5" stroke-opacity=".24" stroke-width="2"/>
    </pattern>
  </defs>
  <circle cx="260" cy="260" r="250" fill="url(#light)"/>
  <circle cx="260" cy="260" r="250" fill="url(#grid)" stroke="#fff4dc" stroke-width="8"/>
  <circle cx="260" cy="260" r="229" fill="none" stroke="#b8dce5" stroke-opacity=".55" stroke-width="2" stroke-dasharray="4 12"/>
`);

const lineupCells = [[27, 17], [387, 17], [27, 317], [387, 317]];
const lineupBackground = svg(760, 620, lineupCells.map(([x, y]) => `
  <g transform="translate(${x} ${y})" fill="none" stroke="#a3d4e2">
    <rect width="346" height="286" rx="12" fill="#0b2b4a" fill-opacity=".46" stroke-opacity=".45" stroke-width="2"/>
    <path d="M12 38V12h26m270 0h26v26M12 248v26h26m270 0h26v-26" stroke-opacity=".7" stroke-width="2"/>
    <path d="M173 23v240M40 143h266" stroke-opacity=".25" stroke-width="2" stroke-dasharray="5 9"/>
  </g>
`).join(''));

function milestoneCheckbox(active) {
  const edge = active ? '#f2ca7b' : '#a3c4d2';
  return svg(48, 48, `
    <rect width="48" height="48" fill="${edge}"/>
    <rect x="4" y="4" width="40" height="40" fill="#0b2b4a"/>
    ${active ? '<rect x="12" y="22" width="24" height="4" fill="#f2ca7b"/>' : ''}
  `);
}

export async function prepare(kitRoot) {
  const requireKit = createRequire(path.join(kitRoot, 'package.json'));
  const sharp = requireKit('sharp');
  const shaft = await loadShaft(requireKit);
  await Promise.all([mkdir(gallery, { recursive: true }), mkdir(assets, { recursive: true })]);

  const renders = variants.map(variant => ({ variant, png: renderGyroscope(variant, shaft) }));
  const lineup = await Promise.all(renders.map(async ({ png }, index) => {
    const { width } = await sharp(png).metadata();
    const { data, info } = await sharp(png).resize({ width: Math.round(width * .49), kernel: 'nearest' })
      .png().toBuffer({ resolveWithObject: true });
    const [left, top] = lineupCells[index];
    return { input: data, left: left + Math.round((346 - info.width) / 2), top: top + Math.round((286 - info.height) / 2) };
  }));
  const logoBlock = await sharp(renders[0].png).resize(384, 384, { fit: 'inside', kernel: 'nearest' }).png().toBuffer();
  await Promise.all([
    ...renders.map(({ variant, png }) => writeFile(path.join(gallery, `${variant.id.replaceAll('_', '-')}.png`), png)),
    sharp(lineupBackground).composite(lineup).png().toFile(path.join(assets, 'gyroscope-lineup.png')),
    sharp(emblem).composite([{ input: logoBlock, gravity: 'centre' }]).png().toFile(path.join(assets, 'logo-placeholder.png')),
    sharp(milestoneCheckbox(true)).png().toFile(path.join(assets, 'milestone-active.png')),
    sharp(milestoneCheckbox(false)).png().toFile(path.join(assets, 'milestone-planned.png')),
  ]);
  console.log('Wrote four transparent gyroscope renders to docs/gallery/renders and supporting art to tools/media-kit/assets.');
}
