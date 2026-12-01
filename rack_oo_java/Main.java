import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Rack de efeitos (paradigma orientado a objetos) para WAV 16-bit, 44.100 Hz (mono ou estéreo).
// Lê "entrada.wav" (ou gera uma senoide de teste se não existir) e grava um WAV
// por efeito, mais um com a cadeia completa (rack), na pasta "saida_java/".
// Também mede o tempo de execução de cada efeito.

public class Main {
    static final int TAXA = 44100;

    // ---------- Parâmetros (usar os MESMOS valores no Audacity) ----------
    static final double BPM = 120;
    static final double GANHO_FATOR = 1.5;    // fator usado no Python (= +3,52 dB no Audacity)
    static final double GANHO_DB = 20 * Math.log10(GANHO_FATOR);
    static final double FADE_IN_MS = 2000;    // Audacity: Fade In (linear) nos primeiros 2 s
    static final double FADE_OUT_MS = 2000;   // Audacity: Fade Out (linear) nos últimos 2 s
    static final double DELAY_MS = 250;       // calculado no Prolog: delay_ms(120, colcheia, Ms)
    static final double DELAY_FEEDBACK = 0.35;// Audacity: Echo, decay factor 0.35
    static final double DELAY_MIX = 1.0;      // 1.0 = mesmo modelo do Echo (dry + repetições)
    static final double FILTRO_HZ = 3000;     // Audacity: Low-Pass Filter, 3000 Hz, rolloff 6 dB (só no Java)

    public static void main(String[] args) throws IOException {
        // audio[canal][amostra]: 1 canal = mono, 2 canais = estéreo
        double[][] audio = carregarAudio();
        int amostras = audio[0].length;
        System.out.printf("BPM: %.0f | Canais: %d | Duração: %.3f s | Amostras por canal: %d%n",
                BPM, audio.length, (double) amostras / TAXA, amostras);

        double pico = 0;
        for (double[] canal : audio) {
            for (double a : canal) pico = Math.max(pico, Math.abs(a));
        }
        System.out.printf("Pico da entrada: %.3f | com ganho x%.2f: %.3f%s%n", pico, GANHO_FATOR,
                pico * GANHO_FATOR, pico * GANHO_FATOR > 1 ? "  <-- vai cortar (clipping)!" : "");

        // Cada efeito é um objeto; o rack encadeia todos em sequência
        Map<String, Efeito> efeitos = new LinkedHashMap<>();
        efeitos.put("ganho", new Ganho(GANHO_DB));
        efeitos.put("fade", new Fade(FADE_IN_MS, FADE_OUT_MS));
        efeitos.put("delay", new Delay(DELAY_MS, DELAY_FEEDBACK, DELAY_MIX));
        efeitos.put("filtro", new Filtro(FILTRO_HZ));

        // rack: mesma cadeia dos outros paradigmas (ganho -> delay -> fade)
        efeitos.put("rack", new RackEfeitos()
                .adicionar(efeitos.get("ganho"))
                .adicionar(efeitos.get("delay"))
                .adicionar(efeitos.get("fade")));
        // rack_completo: inclui também o filtro (só existe na versão OO)
        efeitos.put("rack_completo", new RackEfeitos()
                .adicionar(efeitos.get("ganho"))
                .adicionar(efeitos.get("filtro"))
                .adicionar(efeitos.get("delay"))
                .adicionar(efeitos.get("fade")));

        Path pasta = Path.of("saida_java");
        Files.createDirectories(pasta);

        System.out.printf("%n%-14s %-12s %s%n", "Efeito", "Tempo (ms)", "Arquivo");
        for (Map.Entry<String, Efeito> e : efeitos.entrySet()) {
            double ms = medirMs(e.getValue(), audio);
            Path destino = pasta.resolve("java_" + e.getKey() + ".wav");
            salvarWav16Bit(destino, aplicar(e.getValue(), audio));
            System.out.printf("%-14s %-12.3f %s%n", e.getKey(), ms, destino);
        }
    }

    // Aplica o efeito em cada canal, de forma independente
    static double[][] aplicar(Efeito efeito, double[][] canais) {
        double[][] saida = new double[canais.length][];
        for (int c = 0; c < canais.length; c++) {
            saida[c] = efeito.processar(canais[c]);
        }
        return saida;
    }

    static double[][] carregarAudio() throws IOException {
        Path entrada = Path.of("entrada.wav");
        if (Files.exists(entrada)) {
            System.out.println("Lendo entrada.wav");
            return lerWav16Bit(entrada);
        }
        System.out.println("entrada.wav não encontrado: gerando senoide de 440 Hz (1 compasso, mono)");
        int n = (int) Math.round(2.0 * TAXA); // 4 batidas a 120 BPM = 2 s
        double[] seno = new double[n];
        for (int i = 0; i < n; i++) {
            seno[i] = 0.4 * Math.sin(2 * Math.PI * 440 * i / TAXA);
        }
        return new double[][] { seno };
    }

    // Média de 10 execuções, depois de 20 de aquecimento (a JVM otimiza o código no início)
    static double medirMs(Efeito efeito, double[][] audio) {
        for (int i = 0; i < 20; i++) {
            aplicar(efeito, audio);
        }
        int repeticoes = 10;
        long inicio = System.nanoTime();
        for (int i = 0; i < repeticoes; i++) {
            aplicar(efeito, audio);
        }
        return (System.nanoTime() - inicio) / 1e6 / repeticoes;
    }

    // ---------- WAV (PCM 16-bit, 44.100 Hz, qualquer número de canais) ----------
    static double[][] lerWav16Bit(Path caminho) throws IOException {
        ByteBuffer buf = ByteBuffer.wrap(Files.readAllBytes(caminho)).order(ByteOrder.LITTLE_ENDIAN);

        if (!texto(buf, 0).equals("RIFF") || !texto(buf, 8).equals("WAVE")) {
            throw new IOException("Arquivo não é um WAV válido.");
        }

        int pos = 12;
        int canais = 0;
        boolean fmtOk = false;
        while (pos + 8 <= buf.limit()) {
            String id = texto(buf, pos);
            int tamanho = buf.getInt(pos + 4);
            int inicio = pos + 8;

            if (id.equals("fmt ")) {
                int formato = buf.getShort(inicio) & 0xFFFF;
                canais = buf.getShort(inicio + 2) & 0xFFFF;
                int taxa = buf.getInt(inicio + 4);
                int bits = buf.getShort(inicio + 14) & 0xFFFF;
                if (formato != 1 || canais < 1 || bits != 16 || taxa != TAXA) {
                    throw new IOException("O WAV precisa ser PCM, 16-bit e 44.100 Hz (este tem formato="
                            + formato + ", canais=" + canais + ", taxa=" + taxa + ", bits=" + bits
                            + "). Converta com: ffmpeg -i original.wav -ar 44100 -c:a pcm_s16le entrada.wav");
                }
                fmtOk = true;
            } else if (id.equals("data")) {
                if (!fmtOk) throw new IOException("Chunk 'fmt ' não encontrado antes dos dados.");
                int frames = Math.min(tamanho, buf.limit() - inicio) / (2 * canais);
                double[][] audio = new double[canais][frames];
                for (int i = 0; i < frames; i++) {
                    for (int c = 0; c < canais; c++) {
                        audio[c][i] = buf.getShort(inicio + (i * canais + c) * 2) / 32768.0;
                    }
                }
                return audio;
            }
            pos = inicio + tamanho + (tamanho % 2); // chunks são alinhados em 2 bytes
        }
        throw new IOException("Chunk 'data' não encontrado.");
    }

    static void salvarWav16Bit(Path caminho, double[][] audio) throws IOException {
        int canais = audio.length;
        int frames = audio[0].length;
        int blockAlign = canais * 2;
        int dados = frames * blockAlign;
        ByteBuffer buf = ByteBuffer.allocate(44 + dados).order(ByteOrder.LITTLE_ENDIAN);

        buf.put("RIFF".getBytes(StandardCharsets.US_ASCII));
        buf.putInt(36 + dados);
        buf.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
        buf.putInt(16);                      // tamanho do fmt
        buf.putShort((short) 1);             // PCM
        buf.putShort((short) canais);
        buf.putInt(TAXA);
        buf.putInt(TAXA * blockAlign);       // bytes por segundo
        buf.putShort((short) blockAlign);    // bytes por quadro (todos os canais)
        buf.putShort((short) 16);            // bits
        buf.put("data".getBytes(StandardCharsets.US_ASCII));
        buf.putInt(dados);

        for (int i = 0; i < frames; i++) {
            for (int c = 0; c < canais; c++) {
                double x = Math.max(-1, Math.min(1, audio[c][i])); // evita estourar (clipping)
                buf.putShort((short) Math.round(x * 32767));
            }
        }
        Files.write(caminho, buf.array());
    }

    private static String texto(ByteBuffer buf, int pos) {
        byte[] b = new byte[4];
        for (int i = 0; i < 4; i++) b[i] = buf.get(pos + i);
        return new String(b, StandardCharsets.US_ASCII);
    }
}

// ---------- Efeitos ----------
interface Efeito {
    double[] processar(double[] amostras);
}

// Ganho em decibéis: fator = 10^(dB/20)
class Ganho implements Efeito {
    private final double fator;

    Ganho(double db) {
        this.fator = Math.pow(10, db / 20.0);
    }

    @Override
    public double[] processar(double[] amostras) {
        double[] saida = new double[amostras.length];
        for (int i = 0; i < amostras.length; i++) {
            saida[i] = amostras[i] * fator;
        }
        return saida;
    }
}

// Fade in/out linear (tempos em ms)
class Fade implements Efeito {
    private final int amostrasEntrada;
    private final int amostrasSaida;

    Fade(double entradaMs, double saidaMs) {
        this.amostrasEntrada = (int) Math.round(entradaMs / 1000.0 * Main.TAXA);
        this.amostrasSaida = (int) Math.round(saidaMs / 1000.0 * Main.TAXA);
    }

    @Override
    public double[] processar(double[] amostras) {
        int n = amostras.length;
        double[] saida = new double[n];
        for (int i = 0; i < n; i++) {
            double g = 1.0;
            if (amostrasEntrada > 0 && i < amostrasEntrada) {
                g = (double) i / amostrasEntrada;
            }
            if (amostrasSaida > 0 && i >= n - amostrasSaida) {
                g = Math.min(g, (double) (n - i) / amostrasSaida); // mesma fórmula do Python e do JS
            }
            saida[i] = amostras[i] * g;
        }
        return saida;
    }
}

// Eco: eco[i] = x[i] + feedback * eco[i - atraso]; mix = 1 usa só o sinal com eco
class Delay implements Efeito {
    private final int atraso; // em amostras
    private final double feedback;
    private final double mix;

    Delay(double ms, double feedback, double mix) {
        this.atraso = (int) Math.round(ms / 1000.0 * Main.TAXA);
        this.feedback = feedback;
        this.mix = mix;
    }

    @Override
    public double[] processar(double[] amostras) {
        double[] eco = new double[amostras.length];
        double[] saida = new double[amostras.length];
        for (int i = 0; i < amostras.length; i++) {
            double anterior = i >= atraso ? eco[i - atraso] : 0;
            eco[i] = amostras[i] + anterior * feedback;
            saida[i] = amostras[i] * (1 - mix) + eco[i] * mix;
        }
        return saida;
    }
}

// Passa-baixa simples de 1 polo (6 dB/oitava): corta agudos
class Filtro implements Efeito {
    private final double alfa;

    Filtro(double frequenciaCorte) {
        this.alfa = 1 - Math.exp(-2 * Math.PI * frequenciaCorte / Main.TAXA);
    }

    @Override
    public double[] processar(double[] amostras) {
        double[] saida = new double[amostras.length];
        double y = 0;
        for (int i = 0; i < amostras.length; i++) {
            y += alfa * (amostras[i] - y);
            saida[i] = y;
        }
        return saida;
    }
}

// O rack também é um Efeito: aplica a lista de efeitos em sequência
class RackEfeitos implements Efeito {
    private final List<Efeito> efeitos = new ArrayList<>();

    RackEfeitos adicionar(Efeito efeito) {
        efeitos.add(efeito);
        return this;
    }

    @Override
    public double[] processar(double[] amostras) {
        double[] som = amostras;
        for (Efeito efeito : efeitos) {
            som = efeito.processar(som);
        }
        return som;
    }
}