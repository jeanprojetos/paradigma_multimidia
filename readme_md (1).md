# Processamento de Áudio no Paradigma Funcional (JavaScript)

Implementação de efeitos de áudio digital (DSP) utilizando **JavaScript puro (Node.js)** com foco em **programação funcional**, funções puras e composição de funções (`map`, `reduce` e `compose`), sem dependências externas.

## Visão Geral

O script lê um arquivo de áudio no formato **WAV PCM 16-bit**, realiza a análise de amplitude máxima (pico), normaliza o sinal e aplica uma cadeia encadeada de efeitos de áudio, exportando o resultado para um novo arquivo `.wav`.

## Arquitetura e Funções Puras

Todas as transformações de sinal são implementadas como funções puras (não modificam os arrays de amostras originais):

1. **Ganho (`aplicarGanho`)**
   * Utiliza `Array.prototype.map` para multiplicar cada amostra por um fator linear (`0.85`).
2. **Detecção de Pico (`encontrarPico`)**
   * Utiliza `Array.prototype.reduce` para percorre o sinal e identificar o maior valor absoluto de amplitude.
3. **Normalização (`normalizar`)**
   * Calcula o fator de escala necessário a partir do pico encontrado via `reduce` para ajustar o volume máximo do áudio ao pico alvo (`0.95` / ~`-0.45 dBFS`), evitando saturação (*clipping*).
4. **Delay / Eco (`aplicarDelay`)**
   * Gera um sinal atrasado com realimentação (`feedback = 0.35`) e mistura (`mix = 0.35`) combinando-o de forma imutável com o sinal original.
5. **Fade-in e Fade-out (`aplicarFade`)**
   * Utiliza `Array.prototype.map` para aplicar rampas lineares de entrada (`1,0 s`) e saída (`1,5 s`).
6. **Composição (`compose`)**
   * Encadeia as funções da direita para a esquerda (`reduceRight`), executando a ordem: **Ganho $\rightarrow$ Delay $\rightarrow$ Fade**.

## Leitura e Gravação WAV Nativa

* **`lerWav(caminhoArquivo)`**: Faz o *parsing* binário do cabeçalho `RIFF`/`WAVE` e do chunk `data` usando o módulo nativo `fs` e `Buffer`, convertendo amostras PCM de 16 bits para ponto flutuante no intervalo $[-1.0, 1.0]$.
* **`salvarWav(caminhoSaida, dados)`**: Reconstrói o cabeçalho WAV PCM 16-bit e converte as amostras processadas de volta para inteiros assinados com proteção contra estouro de faixa.

## Pré-requisitos

* **Node.js** (versão 14 ou superior).
* Arquivo de áudio de entrada no formato **WAV PCM 16-bit** na mesma pasta do script.

## Como Executar

1. Salve o código principal como `processar_audio.js` na mesma pasta do arquivo `.wav` de entrada.
2. No terminal, execute:

```bash
node processar_audio.js
```

### Saída Esperada

O terminal exibirá os valores de pico por canal antes da normalização, após a normalização e após a cadeia `compose`, gerando o arquivo `audio_processado.wav` no mesmo diretório:

```text
Canal 1: pico original=0.9854 | normalizado=0.9500 | final=0.8075
Canal 2: pico original=0.9812 | normalizado=0.9500 | final=0.8075
Salvo em: audio_processado.wav
```

## Parâmetros Configurados

| Etapa | Parâmetro | Valor |
| :--- | :--- | :--- |
| **Normalização** | Pico alvo | `0.95` |
| **Ganho** | Fator multiplicador | `0.85` |
| **Delay** | Tempo de atraso | `250 ms` (`sampleRate * 0.25`) |
| **Delay** | Feedback / Mix | `0.35` / `0.35` |
| **Fade-in** | Duração | `1,0 s` (curva linear) |
| **Fade-out** | Duração | `1,5 s` (curva linear) |

# declaração do uso de IA
  * esse código possui  trechos realizados  com o auxílio  de IA gemine revisados e testados por jean withor*
