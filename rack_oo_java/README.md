# Rack de efeitos de áudio (paradigma orientado a objetos, Java)

Implementação em Java dos efeitos de áudio do trabalho integrado (Paradigmas da Programação + Sistemas Multimídia). Cada efeito é uma classe que implementa a interface `Efeito`, e um "rack" encadeia os efeitos em sequência.

O programa lê um WAV, aplica os efeitos, grava um WAV por efeito e mede o tempo de execução de cada um.

## Estrutura do código

Tudo está em `Main.java`:

| Elemento | Papel |
|---|---|
| `interface Efeito` | contrato: `double[] processar(double[] amostras)` |
| `Ganho` | multiplica as amostras por `10^(dB/20)` |
| `Fade` | fade in e fade out lineares (tempos em ms) |
| `Delay` | eco: `eco[i] = x[i] + feedback * eco[i - atraso]` |
| `Filtro` | passa-baixa de 1 polo (6 dB/oitava), corta agudos |
| `RackEfeitos` | também é um `Efeito`: aplica uma lista de efeitos em sequência |

Os canais (mono ou estéreo) são processados de forma independente.

## Como rodar

Requisito: JDK 11 ou superior.

```bash
cd rack_oo_java
javac Main.java
java Main
```

O programa procura `entrada.wav` na pasta em que é executado. Se não encontrar, gera uma senoide de 440 Hz de 2 s para teste.

**Formato do áudio:** WAV PCM, 16-bit, 44.100 Hz, mono ou estéreo. Para converter outro arquivo:

```bash
ffmpeg -i original.wav -ar 44100 -c:a pcm_s16le entrada.wav
```

Os arquivos `entrada.wav`, `saida_java/` e `*.class` não ficam no repositório (ver `.gitignore`).

## Parâmetros

Ficam no topo do `Main.java`. São os mesmos usados no Audacity, para permitir a comparação das formas de onda.

| Efeito | Parâmetro no código | Equivalente no Audacity |
|---|---|---|
| Ganho | fator 1,5 (+3,52 dB) | Amplify, +3,52 dB |
| Fade | 2000 ms de entrada e 2000 ms de saída | Fade In e Fade Out (lineares), 2 s |
| Delay | 250 ms, feedback 0,35, mix 1,0 | Echo: delay 0,25 s, decay factor 0,35 |
| Filtro | passa-baixa, 3000 Hz | Low-Pass Filter, 3000 Hz, rolloff 6 dB (só na versão Java) |
| BPM | 120 | (usado para calcular o delay, ver a pasta `prolog_tempo_musical`) |

O valor de 250 ms do delay corresponde a uma colcheia a 120 BPM e foi calculado em Prolog (`delay_ms(120, colcheia, Ms)`).

**Atenção ao clipping:** com ganho 1,5, um áudio com pico 1,0 chega a 1,5 e é cortado na gravação. O programa avisa quando isso acontece. No Audacity, é preciso marcar "Allow clipping" no Amplify para o resultado ser comparável.

## Saída

A pasta `saida_java/` recebe seis arquivos:

| Arquivo | Conteúdo |
|---|---|
| `java_ganho.wav` | só o ganho |
| `java_fade.wav` | só o fade |
| `java_delay.wav` | só o delay |
| `java_filtro.wav` | só o filtro |
| `java_rack.wav` | cadeia ganho → delay → fade (mesma ordem dos outros paradigmas) |
| `java_rack_completo.wav` | cadeia ganho → filtro → delay → fade |

Exemplo de execução (áudio estéreo de 30,668 s):

```
BPM: 120 | Canais: 2 | Duração: 30.668 s | Amostras por canal: 1352448
Pico da entrada: 1.000 | com ganho x1.50: 1.500  <-- vai cortar (clipping)!

Efeito         Tempo (ms)   Arquivo
ganho          4.777        saida_java/java_ganho.wav
fade           7.646        saida_java/java_fade.wav
delay          11.548       saida_java/java_delay.wav
filtro         8.181        saida_java/java_filtro.wav
rack           18.360       saida_java/java_rack.wav
rack_completo  24.937       saida_java/java_rack_completo.wav
```

Os tempos são a média de 10 execuções, depois de 20 execuções de aquecimento (a JVM otimiza o código no início). Variam conforme a máquina: [informar o processador usado].

## Declaração de uso de IA

Este README foi escrito com auxílio do Claude (Anthropic) e revisado por Davy Lucas.
