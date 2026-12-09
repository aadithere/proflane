import { inflateSync } from "node:zlib";

/**
 * Real light measurement for an uploaded panel photo.
 *
 * Bun can decode an image but not hand back raw pixels, so the photo is shrunk
 * to 32×32 and re-encoded as PNG. PNG rows are zlib compressed and easy to
 * read, which gives us a true brightness / contrast / glare reading.
 */

export type ImageStats = {
  width: number;
  height: number;
  /** Mean luma, 0–255. */
  brightness: number;
  /** Standard deviation of luma. Low means flat, washed-out light. */
  contrast: number;
  /** Share of pixels almost pure white (glare). 0–1. */
  glare: number;
  /** Share of pixels almost black (crushed shadow). 0–1. */
  shadow: number;
};

type PngHeader = { width: number; height: number; bitDepth: number; colorType: number; interlace: number };

function readHeader(png: Uint8Array): PngHeader | null {
  if (png.length < 33) return null;
  const signature = [137, 80, 78, 71, 13, 10, 26, 10];
  for (let i = 0; i < signature.length; i++) if (png[i] !== signature[i]) return null;
  const view = new DataView(png.buffer, png.byteOffset, png.byteLength);
  if (png[12] !== 0x49 || png[13] !== 0x48 || png[14] !== 0x44 || png[15] !== 0x52) return null;
  return {
    width: view.getUint32(16),
    height: view.getUint32(20),
    bitDepth: png[24],
    colorType: png[25],
    interlace: png[28],
  };
}

function collectIdat(png: Uint8Array): Uint8Array {
  const view = new DataView(png.buffer, png.byteOffset, png.byteLength);
  const parts: Uint8Array[] = [];
  let offset = 8;
  while (offset + 8 <= png.length) {
    const length = view.getUint32(offset);
    const type = String.fromCharCode(png[offset + 4], png[offset + 5], png[offset + 6], png[offset + 7]);
    const start = offset + 8;
    if (type === "IDAT") parts.push(png.subarray(start, start + length));
    if (type === "IEND") break;
    offset = start + length + 4;
  }
  const total = parts.reduce((sum, part) => sum + part.length, 0);
  const out = new Uint8Array(total);
  let at = 0;
  for (const part of parts) {
    out.set(part, at);
    at += part.length;
  }
  return out;
}

function paeth(a: number, b: number, c: number): number {
  const p = a + b - c;
  const pa = Math.abs(p - a);
  const pb = Math.abs(p - b);
  const pc = Math.abs(p - c);
  if (pa <= pb && pa <= pc) return a;
  return pb <= pc ? b : c;
}

function unfilter(raw: Uint8Array, width: number, height: number, bpp: number): Uint8Array {
  const stride = width * bpp;
  const out = new Uint8Array(stride * height);
  let src = 0;
  for (let y = 0; y < height; y++) {
    const filter = raw[src];
    src++;
    const rowStart = y * stride;
    const prevStart = (y - 1) * stride;
    for (let x = 0; x < stride; x++) {
      const value = raw[src + x];
      const left = x >= bpp ? out[rowStart + x - bpp] : 0;
      const up = y > 0 ? out[prevStart + x] : 0;
      const upLeft = y > 0 && x >= bpp ? out[prevStart + x - bpp] : 0;
      let result: number;
      switch (filter) {
        case 0:
          result = value;
          break;
        case 1:
          result = value + left;
          break;
        case 2:
          result = value + up;
          break;
        case 3:
          result = value + ((left + up) >> 1);
          break;
        case 4:
          result = value + paeth(left, up, upLeft);
          break;
        default:
          return out;
      }
      out[rowStart + x] = result & 0xff;
    }
    src += stride;
  }
  return out;
}

/** Shrink, decode and measure. Returns null when the photo cannot be read. */
export async function measureImage(bytes: Uint8Array): Promise<ImageStats | null> {
  try {
    // Bun.Image reads raw bytes as well as paths.
    const source = new Bun.Image(Buffer.from(bytes));
    const png = new Uint8Array(await source.resize(32, 32).png().buffer());
    const header = readHeader(png);
    if (!header || header.bitDepth !== 8 || header.interlace !== 0) return null;
    const bpp = header.colorType === 6 ? 4 : header.colorType === 2 ? 3 : header.colorType === 0 ? 1 : 0;
    if (bpp === 0) return null;

    const pixels = unfilter(inflateSync(collectIdat(png)), header.width, header.height, bpp);
    const total = header.width * header.height;
    const lumas: number[] = [];
    let sum = 0;
    let glare = 0;
    let shadow = 0;

    for (let i = 0; i < total; i++) {
      const at = i * bpp;
      const luma =
        bpp === 1
          ? pixels[at]
          : 0.2126 * pixels[at] + 0.7152 * pixels[at + 1] + 0.0722 * pixels[at + 2];
      lumas.push(luma);
      sum += luma;
      if (luma >= 248) glare++;
      if (luma <= 14) shadow++;
    }

    const brightness = sum / total;
    const variance = lumas.reduce((acc, value) => acc + (value - brightness) ** 2, 0) / total;
    return {
      width: header.width,
      height: header.height,
      brightness: Number(brightness.toFixed(1)),
      contrast: Number(Math.sqrt(variance).toFixed(1)),
      glare: Number((glare / total).toFixed(3)),
      shadow: Number((shadow / total).toFixed(3)),
    };
  } catch {
    return null;
  }
}
