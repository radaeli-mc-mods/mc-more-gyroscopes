# Create Aeronautics: More Gyroscopes media kit

Install Node.js 22 or newer. Run the shared renderer setup once from the sibling `media-kit` directory.

```powershell
npm ci
npx playwright install chromium
```

From the mod root, prepare the renders after changing the exported block models. Render the kit after changing the images or the manifest.

```powershell
node tools/media-kit/cli.mjs prepare-assets
node tools/media-kit/cli.mjs render --all
```

VS Code exposes **Prepare Media Kit Renders** and **Regenerate Media Kit**. The regenerate task prepares the renders first. The launcher uses `../media-kit` or `MEDIA_KIT_HOME`. Set `PLAYWRIGHT_BROWSERS_PATH` if Chromium is installed in a custom location. Use `render --section title` to export a single section, or `render --all --width 800 --output-dir <folder>` for a reduced set.

The blueprint theme comes from `flight-safety-instruments`. The four transparent block renders are in `docs/gallery/renders/`. They use the mod's exported models and the Create shaft model and textures from the ignored `reference/` folder. The script extracts missing shaft references from the local Create JAR configured in `gradle.properties`. Set `CREATE_JAR` to point to a different local JAR when those references are missing.

The panels and offline HTML preview are in `docs/gallery/media-kit/`. The gallery renders, panels, placeholder logo and lineup are local generated files because they show the Create textures.

To use the final logo, add the PNG and update `sections.title.image` and `sections.title.alt` in `manifests/mod.json`. Image paths resolve relative to the manifest. Then regenerate the kit.
