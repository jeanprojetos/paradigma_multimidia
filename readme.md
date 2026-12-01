# Processamento de Áudio com Ganho e Fade (`ganhofade_lacofor`)

Este projeto realiza o processamento programático de áudio em Python utilizando o `ffmpeg` e apenas bibliotecas padrão (`array`, `pathlib`, `shutil`, `subprocess`), dispensando dependências externas como o `numpy`.

## Como funciona

1. **Detecção automática:** O script localiza automaticamente um arquivo de áudio válido dentro da pasta do projeto (`ganhofade_lacofor`), ignorando o arquivo de saída.
2. **Decodificação para PCM:** O `ffmpeg` converte o áudio de entrada para fluxo bruto PCM de 16 bits com sinal (`pcm_s16le`), taxa de amostragem de `44100 Hz` e `1` canal (`mono`).
3. **Manipulação do buffer (`in-place`):** As amostras são carregadas em um `array('h')` e percorridas quadro a quadro por um laço `for`, aplicando:
   * **Fade-in** gradual no início (`FADE_IN_SEC = 2.0`);
   * **Fade-out** gradual no final (`FADE_OUT_SEC = 2.0`);
   * **Ganho de volume** (`GAIN = 1.5`) com proteção contra saturação (*clipping*), limitando os valores entre `-32768` e `32767`.
4. **Exportação em WAV:** O buffer modificado é enviado de volta ao `ffmpeg` via `stdin` e salvo sem compressão com perdas no arquivo `audio_ganhofade.wav` (`44100 Hz`, mono, 16 bits, ~705 kb/s).

## Como executar

1. **Pré-requisitos:**
   * Python 3 instalado;
   * `ffmpeg` disponível no `PATH` do sistema ou na pasta local configurada (`ffmpeg\bin\ffmpeg.exe`).
2. **Preparar o áudio de entrada:**
   * Coloque o arquivo de áudio desejado dentro da pasta do projeto (`ganhofade_lacofor`). Formatos suportados: `.mp3`, `.wav`, `.ogg`, `.m4a`, `.aac`, `.flac`, `.mpeg`, `.mp4`, `.wma`.
3. **Rodar o script:**
   Abra o terminal (PowerShell, CMD ou terminal integrado do VS Code), navegue até a pasta do projeto e execute:
   ```powershell
   cd caminho\para\ganhofade_lacofor
   python ganhofade.py
   ```
4. **Resultado:**
   * Ao finalizar, o terminal exibirá a mensagem de confirmação e o arquivo processado estará disponível na pasta do projeto como `audio_ganhofade.wav`. *
  
     
     # declaração do uso de IA
  * esse código possui  trechos realizados  com o auxílio  de IA gemine revisados e testados por jean withor*
