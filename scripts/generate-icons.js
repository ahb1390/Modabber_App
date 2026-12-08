const fs = require("node:fs");
const path = require("node:path");
const sharp = require("sharp");
const pngToIco = require("png-to-ico");

async function main() {
  const root = path.resolve(__dirname, "..");
  const buildDir = path.join(root, "build");
  const svgPath = path.join(buildDir, "icon.svg");
  fs.mkdirSync(buildDir, { recursive: true });

  const svg = fs.readFileSync(svgPath);
  const png = path.join(buildDir, "icon.png");
  await sharp(svg).resize(512, 512).png().toFile(png);

  const icoSizes = [16, 24, 32, 48, 64, 128, 256];
  const icoBuffers = await Promise.all(
    icoSizes.map((size) => sharp(svg).resize(size, size).png().toBuffer())
  );
  fs.writeFileSync(path.join(buildDir, "icon.ico"), await pngToIco(icoBuffers));
  console.log("Generated build/icon.png and build/icon.ico");
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
