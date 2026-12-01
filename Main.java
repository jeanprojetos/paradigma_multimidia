import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// Rack de efeitos simples para WAV mono, 16-bit, 44.100 Hz.
// Se existir "entrada.wav" na pasta de execução, ele é usado;
// senão, gera uma senoide de teste. O resultado vai para "saida.wav".

// ---------- Programa principal ----------
public class Main {
    static final int TAXA = 44100;

    public static void main(String[] args) throws IOException {
        RegrasTempoMusical tempo = new RegrasTempoMusical(120, 4);
        System.out.println("BPM: " + tempo.getBpm());
        System.out.println("Batida: " + tempo.duracaoBatida() + " s | Compasso: " + tempo.duracaoCompasso() + " s");

        double fracaoDelay = 0.5; // colcheia (1/8)
        double delaySeg = tempo.tempoDelaySegundos(fracaoDelay);
        System.out.println("Delay (1/8): " + delaySeg + " s = " + tempo.tempoDelayMs(fracaoDelay) + " ms");

        double[] audio;
        Path entrada = Path.of("entrada.wav");
        if (Files.exists(entrada)) {
            System.out.println("Lendo entrada.wav");
            audio = lerWavMono16Bit(entrada);
        } else {
            System.out.println("entrada.wav não encontrado: gerando senoide de 440 Hz (1 compasso)");
            int n = (int) Math.round(tempo.duracaoCompasso() * TAXA);
            audio = new double[n];
            for (int i = 0; i < n; i++) {
                audio[i] = 0.5 * Math.sin(2 * Math.PI * 440 * i / TAXA);
            }
        }

        double duracaoLoop = (double) audio.length / TAXA;
        System.out.printf("Duração: %.3f s | Cabe no compasso? %s%n",
                duracaoLoop, tempo.loopCabeNoCompasso(duracaoLoop) ? "sim" : "não");

        RackEfeitos rack = new RackEfeitos()
                .adicionar(new Ganho(0.8))
                .adicionar(new Filtro(3000))
                .adicionar(new Delay(delaySeg, 0.4, 0.5));

        salvarWavMono16Bit(Path.of("saida.wav"), rack.processar(audio));
        System.out.println("Salvo em saida.wav");
    }

    // ---------- WAV ----------
    static double[] lerWavMono16Bit(Path caminho) throws IOException {
        ByteBuffer buf = ByteBuffer.wrap(Files.readAllBytes(caminho)).order(ByteOrder.LITTLE_ENDIAN);

        if (!texto(buf, 0).equals("RIFF") || !texto(buf, 8).equals("WAVE")) {
            throw new IOException("Arquivo não é um WAV válido.");
        }

        int pos = 12;
        boolean fmtOk = false;
        while (pos + 8 <= buf.limit()) {
            String id = texto(buf, pos);
            int tamanho = buf.getInt(pos + 4);
            int inicio = pos + 8;

            if (id.equals("fmt ")) {
                int formato = buf.getShort(inicio) & 0xFFFF;
                int canais = buf.getShort(inicio + 2) & 0xFFFF;
                int taxa = buf.getInt(inicio + 4);
                int bits = buf.getShort(inicio + 14) & 0xFFFF;
                if (formato != 1 || canais != 1 || bits != 16 || taxa != TAXA) {
                    throw new IOException("O WAV precisa ser PCM, mono, 16-bit e 44.100 Hz.");
                }
                fmtOk = true;
            } else if (id.equals("data")) {
                if (!fmtOk) throw new IOException("Chunk 'fmt ' não encontrado antes dos dados.");
                int n = Math.min(tamanho, buf.limit() - inicio) / 2;
                double[] amostras = new double[n];
                for (int i = 0; i < n; i++) {
                    amostras[i] = buf.getShort(inicio + i * 2) / 32768.0;
                }
                return amostras;
            }
            pos = inicio + tamanho + (tamanho % 2); // chunks são alinhados em 2 bytes
        }
        throw new IOException("Chunk 'data' não encontrado.");
    }

    static void salvarWavMono16Bit(Path caminho, double[] amostras) throws IOException {
        int dados = amostras.length * 2;
        ByteBuffer buf = ByteBuffer.allocate(44 + dados).order(ByteOrder.LITTLE_ENDIAN);

        buf.put("RIFF".getBytes(StandardCharsets.US_ASCII));
        buf.putInt(36 + dados);
        buf.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
        buf.putInt(16);          // tamanho do fmt
        buf.putShort((short) 1); // PCM
        buf.putShort((short) 1); // mono
        buf.putInt(TAXA);
        buf.putInt(TAXA * 2);    // bytes por segundo
        buf.putShort((short) 2); // bytes por amostra
        buf.putShort((short) 16);// bits
        buf.put("data".getBytes(StandardCharsets.US_ASCII));
        buf.putInt(dados);

        for (double a : amostras) {
            double x = Math.max(-1, Math.min(1, a)); // evita estourar
            buf.putShort((short) Math.round(x * 32767));
        }
        Files.write(caminho, buf.array());
    }

    private static String texto(ByteBuffer buf, int pos) {
        byte[] b = new byte[4];
        for (int i = 0; i < 4; i++) b[i] = buf.get(pos + i);
        return new String(b, StandardCharsets.US_ASCII);
    }
}

// ---------- Tempo musical ----------
class RegrasTempoMusical {
    private final double bpm;
    private final int batidasPorCompasso;

    RegrasTempoMusical(double bpm, int batidasPorCompasso) {
        this.bpm = bpm;
        this.batidasPorCompasso = batidasPorCompasso;
    }

    double getBpm() {
        return bpm;
    }

    double duracaoBatida() {
        return 60.0 / bpm; // segundos
    }

    double duracaoCompasso() {
        return duracaoBatida() * batidasPorCompasso;
    }

    // O loop cabe se dura um número inteiro de compassos (tolerância de 10 ms)
    boolean loopCabeNoCompasso(double duracaoLoop) {
        long compassos = Math.round(duracaoLoop / duracaoCompasso());
        return compassos >= 1
                && Math.abs(duracaoLoop - compassos * duracaoCompasso()) < 0.01;
    }

    // fracaoDeBatida: 1 = semínima (1/4), 0.5 = colcheia (1/8), 0.75 = colcheia pontuada...
    double tempoDelaySegundos(double fracaoDeBatida) {
        return duracaoBatida() * fracaoDeBatida;
    }

    double tempoDelayMs(double fracaoDeBatida) {
        return tempoDelaySegundos(fracaoDeBatida) * 1000.0;
    }
}

// ---------- Efeitos ----------
abstract class Efeito {
    abstract double[] processar(double[] amostras);
}

class Ganho extends Efeito {
    private final double fator;

    Ganho(double fator) {
        this.fator = fator;
    }

    @Override
    double[] processar(double[] amostras) {
        double[] saida = new double[amostras.length];
        for (int i = 0; i < amostras.length; i++) {
            saida[i] = amostras[i] * fator;
        }
        return saida;
    }
}

class Delay extends Efeito {
    private final int atraso; // em amostras
    private final double feedback;
    private final double mix;

    Delay(double segundos, double feedback, double mix) {
        this.atraso = (int) Math.round(segundos * Main.TAXA);
        this.feedback = feedback;
        this.mix = mix;
    }

    @Override
    double[] processar(double[] amostras) {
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

// Passa-baixa simples (corta agudos)
class Filtro extends Efeito {
    private final double alfa;

    Filtro(double frequenciaCorte) {
        this.alfa = 1 - Math.exp(-2 * Math.PI * frequenciaCorte / Main.TAXA);
    }

    @Override
    double[] processar(double[] amostras) {
        double[] saida = new double[amostras.length];
        double y = 0;
        for (int i = 0; i < amostras.length; i++) {
            y += alfa * (amostras[i] - y);
            saida[i] = y;
        }
        return saida;
    }
}

class RackEfeitos {
    private final List<Efeito> efeitos = new ArrayList<>();

    RackEfeitos adicionar(Efeito efeito) {
        efeitos.add(efeito);
        return this;
    }

    double[] processar(double[] amostras) {
        double[] som = amostras;
        for (Efeito efeito : efeitos) {
            som = efeito.processar(som);
        }
        return som;
    }
}
