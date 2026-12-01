const fs = require("fs");

// 1. Ganho com map (função pura)
const aplicarGanho = (fatorGanho) => (samples) =>
  samples.map((amostra) => amostra * fatorGanho);

// 2. Pico com reduce (função pura)
const encontrarPico = (samples) =>
  samples.reduce((pico, amostra) => Math.max(pico, Math.abs(amostra)), 0);

// 3. Normalização usando o pico encontrado via reduce
const normalizar = (picoAlvo = 0.95) => (samples) => {
  const pico = encontrarPico(samples);
  if (pico === 0) return [...samples];
  return aplicarGanho(picoAlvo / pico)(samples);
};

// 4. Delay (eco) puro
const aplicarDelay = (atrasoAmostras, feedback = 0.35, mix = 0.35) => (samples) => {
  const eco = new Array(samples.length).fill(0);
  for (let i = 0; i < samples.length; i++) {
    const atrasada = i >= atrasoAmostras ? samples[i - atrasoAmostras] : 0;
    const ecoAnt = i >= atrasoAmostras ? eco[i - atrasoAmostras] : 0;
    eco[i] = atrasada + ecoAnt * feedback;
  }
  return samples.map((amostra, i) => amostra * (1 - mix * 0.5) + eco[i] * mix);
};

// 5. Fade-in e fade-out com map (função pura)
const aplicarFade = (fadeInAmostras, fadeOutAmostras) => (samples) => {
  const total = samples.length;
  return samples.map((amostra, i) => {
    let env = 1;
    if (fadeInAmostras > 0 && i < fadeInAmostras) env *= i / fadeInAmostras;
    if (fadeOutAmostras > 0 && i >= total - fadeOutAmostras) {
      env *= Math.max(0, (total - i) / fadeOutAmostras);
    }
    return amostra * env;
  });
};

// 6. Compose (executa da direita para a esquerda: ganho -> delay -> fade)
const compose = (...fns) => (valorInicial) =>
  fns.reduceRight((acc, fn) => fn(acc), valorInicial);

// Leitura simples de WAV PCM 16-bit
function lerWav(caminhoArquivo) {
  const buffer = fs.readFileSync(caminhoArquivo);
  const numChannels = buffer.readUInt16LE(22);
  const sampleRate = buffer.readUInt32LE(24);
  const bitsPerSample = buffer.readUInt16LE(34);

  let offset = 12;
  while (offset < buffer.length) {
    const chunkId = buffer.toString("ascii", offset, offset + 4);
    const chunkSize = buffer.readUInt32LE(offset + 4);
    if (chunkId === "data") {
      offset += 8;
      const bytesPerSample = bitsPerSample / 8;
      const totalSamplesPorCanal = Math.floor(chunkSize / (numChannels * bytesPerSample));
      const canais = Array.from({ length: numChannels }, () => new Array(totalSamplesPorCanal));

      for (let i = 0; i < totalSamplesPorCanal; i++) {
        for (let ch = 0; ch < numChannels; ch++) {
          const pos = offset + (i * numChannels + ch) * bytesPerSample;
          canais[ch][i] = buffer.readInt16LE(pos) / 32768;
        }
      }
      return { sampleRate, numChannels, canais };
    }
    offset += 8 + chunkSize;
  }
  throw new Error("Chunk 'data' não encontrado.");
}

// Gravação simples de WAV PCM 16-bit
function salvarWav(caminhoSaida, { sampleRate, canais }) {
  const numChannels = canais.length;
  const numSamples = canais[0].length;
  const bytesPerSample = 2;
  const blockAlign = numChannels * bytesPerSample;
  const dataSize = numSamples * blockAlign;
  const buffer = Buffer.alloc(44 + dataSize);

  buffer.write("RIFF", 0);
  buffer.writeUInt32LE(36 + dataSize, 4);
  buffer.write("WAVE", 8);
  buffer.write("fmt ", 12);
  buffer.writeUInt32LE(16, 16);
  buffer.writeUInt16LE(1, 20);
  buffer.writeUInt16LE(numChannels, 22);
  buffer.writeUInt32LE(sampleRate, 24);
  buffer.writeUInt32LE(sampleRate * blockAlign, 28);
  buffer.writeUInt16LE(blockAlign, 32);
  buffer.writeUInt16LE(16, 34);
  buffer.write("data", 36);
  buffer.writeUInt32LE(dataSize, 40);

  let offset = 44;
  for (let i = 0; i < numSamples; i++) {
    for (let ch = 0; ch < numChannels; ch++) {
      const sample = Math.max(-1, Math.min(1, canais[ch][i]));
      buffer.writeInt16LE(Math.round(sample < 0 ? sample * 32768 : sample * 32767), offset);
      offset += 2;
    }
  }
  fs.writeFileSync(caminhoSaida, buffer);
}

// Execução com o áudio enviado
const arquivoEntrada = "sonican-upbeat-corporate-30-sec-music-nova-notes-486572 (converted by happyscribe.com) (1).wav";
const arquivoSaida = "audio_processado.wav";

const audio = lerWav(arquivoEntrada);
const { sampleRate } = audio;

const cadeiaEfeitos = compose(
  aplicarFade(Math.floor(sampleRate * 1.0), Math.floor(sampleRate * 1.5)),
  aplicarDelay(Math.floor(sampleRate * 0.25), 0.35, 0.35),
  aplicarGanho(0.85)
);

const canaisProcessados = audio.canais.map((canal, index) => {
  const picoOriginal = encontrarPico(canal);
  const canalNormalizado = normalizar(0.95)(canal);
  const picoNormalizado = encontrarPico(canalNormalizado);
  const canalFinal = cadeiaEfeitos(canalNormalizado);
  const picoFinal = encontrarPico(canalFinal);

  console.log(`Canal ${index + 1}: pico original=${picoOriginal.toFixed(4)} | normalizado=${picoNormalizado.toFixed(4)} | final=${picoFinal.toFixed(4)}`);
  return canalFinal;
});

salvarWav(arquivoSaida, { sampleRate, canais: canaisProcessados });
console.log("Salvo em:", arquivoSaida);