# Os mesmos efeitos de áudio em vários paradigmas

Trabalho integrado de **Paradigmas da Programação** + **Sistemas Multimídia** (Prof. Filipe Araujo, UNINASSAU).
Cada paradigma implementa efeitos sobre o mesmo áudio, e o resultado é comparado com o Audacity.

## Estrutura do repositório

```
├── README.md
├── imperativo/      # Python (laço for): ganho e fade
├── funcional/       # [PREENCHER: Python ou JavaScript - map/reduce/compose]
├── oo/Main.java     # Java: rack de efeitos (interface Efeito)
├── logico/tempo_musical.pl   # Prolog: regras de tempo musical
└── audios/
    ├── entrada.wav          # áudio original (mono, 16-bit, 44.100 Hz)
    ├── imperativo/ funcional/ java/ audacity/   # um WAV por efeito e por paradigma
```

## Áudio de entrada

WAV PCM, **mono, 16-bit, 44.100 Hz**, 10 a 30 s. Todos os códigos e o Audacity partem do mesmo arquivo `entrada.wav`.
Para converter de outro formato: `ffmpeg -i original.mp3 -ar 44100 -ac 1 -c:a pcm_s16le entrada.wav`

## Parâmetros usados (iguais em todos os paradigmas e no Audacity)

| Efeito | Parâmetros | Equivalente no Audacity |
| --- | --- | --- |
| Ganho | +6 dB (fator 10^(6/20) ≈ 1,995) | Amplify, +6 dB |
| Fade in / out | 500 ms cada, curva linear | Fade In / Fade Out, selecionando os 500 ms |
| Delay (eco) | 250 ms (colcheia a 120 BPM), feedback 0,4 | Echo, delay 0,25 s, decay 0,4 |
| Filtro passa-baixa | 3000 Hz, 6 dB/oitava | Low-Pass Filter, 3000 Hz, rolloff 6 dB |
| Tempo musical | 120 BPM, compasso 4/4 (batida 0,5 s, compasso 2 s) | — |

> O pico pode passar de 1,0 com +6 dB em áudios altos. O código limita (clipping) ao salvar;
> no Audacity, confira se a opção de permitir clipping está igual.

## Como rodar

**Java (OO)**: precisa de JDK 17+. Coloque `entrada.wav` na pasta de execução (raiz do projeto no IntelliJ).
Sem `entrada.wav`, o programa gera uma senoide de teste.
```
javac Main.java
java Main
```
Gera `saida_java/java_ganho.wav`, `java_fade.wav`, `java_delay.wav`, `java_filtro.wav` e `java_rack.wav`
(cadeia completa: ganho → filtro → delay → fade) e imprime o tempo de execução de cada um.

**Prolog (lógico)**: precisa do SWI-Prolog.
```
swipl -q -g demo -t halt tempo_musical.pl
```
O Prolog **não gera áudio**: ele calcula valores de tempo (batida, compasso, se o loop cabe, delay em s/ms/amostras).
O delay de 250 ms usado pelo Java vem de `delay_ms(120, colcheia, Ms)`.
Consulta interativa: `swipl tempo_musical.pl` e depois `?- delay_segundos(120, colcheia, S).`

**Imperativo**: [PREENCHER: comando, ex.: `python ganhofade.py`]
**Funcional**: [PREENCHER]

## Comparação com o Audacity

1. Abrir `entrada.wav` no Audacity.
2. Aplicar cada efeito com os parâmetros da tabela acima e exportar como WAV (16-bit PCM).
3. Abrir lado a lado a forma de onda do Audacity e a de cada paradigma, e tirar os prints.
4. Pequenas diferenças são esperadas (arredondamento, forma de implementação do eco/filtro); documentar no paper.

## Tempos de execução

Medição no Java: média de 10 execuções após 20 de aquecimento. Preencher com os valores reais obtidos na máquina do grupo:

| Efeito | Imperativo | Funcional | Java (OO) |
| --- | --- | --- | --- |
| Ganho | [ ] ms | [ ] ms | [ ] ms |
| Fade | [ ] ms | [ ] ms | [ ] ms |
| Delay | [ ] ms | [ ] ms | [ ] ms |
| Filtro | — | — | [ ] ms |

## Declaração de uso de IA

Partes do código em Java e Prolog foram geradas com auxílio do assistente de IA **Claude (Anthropic)**.
O código foi executado, testado e revisado por [Davy Lucas], que responde pelo conteúdo entregue.

